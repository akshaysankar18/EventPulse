package com.eventpulse.security;

import com.eventpulse.exception.UnauthorizedException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import io.jsonwebtoken.Jwts;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.math.BigInteger;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.security.AlgorithmParameters;
import java.security.KeyFactory;
import java.security.PublicKey;
import java.security.spec.ECGenParameterSpec;
import java.security.spec.ECParameterSpec;
import java.security.spec.ECPoint;
import java.security.spec.ECPublicKeySpec;
import java.security.spec.RSAPublicKeySpec;
import java.time.Duration;
import java.util.Base64;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class JwksSupabaseTokenVerifier implements SupabaseTokenVerifier {

    private static final Logger log = LoggerFactory.getLogger(JwksSupabaseTokenVerifier.class);
    private static final Pattern SUPABASE_DB_USER_REF = Pattern.compile("postgres\\.([a-z0-9]{15,30})");

    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;
    private final String supabaseUrl;
    private final String supabaseAnonKey;
    private final Map<String, PublicKey> jwkCache = new ConcurrentHashMap<>();

    public JwksSupabaseTokenVerifier(
        ObjectMapper objectMapper,
        @Value("${app.supabase.url:}") String configuredSupabaseUrl,
        @Value("${app.supabase.anon-key:}") String configuredAnonKey,
        @Value("${spring.datasource.url:}") String datasourceUrl,
        @Value("${spring.datasource.username:}") String datasourceUsername
    ) {
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofSeconds(10))
            .build();
        this.supabaseUrl = resolveSupabaseUrl(configuredSupabaseUrl, datasourceUrl, datasourceUsername);
        this.supabaseAnonKey = configuredAnonKey != null ? configuredAnonKey.trim() : "";
    }

    @Override
    public SupabaseTokenClaims verify(String accessToken) {
        if (accessToken == null || accessToken.isBlank()) {
            throw new UnauthorizedException("Supabase access token is required.");
        }
        if (supabaseUrl.isBlank()) {
            throw new UnauthorizedException("Supabase URL is not configured on the backend.");
        }

        JwtHeader header = parseHeader(accessToken);
        if (header.alg() != null && header.alg().startsWith("HS")) {
            return verifyViaAuthUserEndpoint(accessToken);
        }

        PublicKey signingKey = resolvePublicKey(header.kid());
        return verifyWithPublicKey(accessToken, signingKey, supabaseUrl + "/auth/v1");
    }

    SupabaseTokenClaims verifyWithPublicKey(String accessToken, PublicKey signingKey, String expectedIssuer) {
        try {
            Claims claims = Jwts.parser()
                .verifyWith(signingKey)
                .requireIssuer(expectedIssuer)
                .build()
                .parseSignedClaims(accessToken)
                .getPayload();

            String supabaseRole = claims.get("role", String.class);
            if ("anon".equalsIgnoreCase(supabaseRole) || "service_role".equalsIgnoreCase(supabaseRole)) {
                throw new UnauthorizedException("Invalid Supabase user session token.");
            }

            String email = claims.get("email", String.class);
            if (email == null || email.isBlank()) {
                throw new UnauthorizedException("Google account email is missing from session.");
            }

            Map<?, ?> userMeta = claims.get("user_metadata", Map.class);
            Map<?, ?> appMeta = claims.get("app_metadata", Map.class);

            boolean emailVerified = extractEmailVerified(claims, userMeta);
            String fullName = extractFullName(userMeta, email);
            String provider = appMeta != null && appMeta.get("provider") != null
                ? String.valueOf(appMeta.get("provider"))
                : "oauth";

            return new SupabaseTokenClaims(
                claims.getSubject(),
                email.trim().toLowerCase(),
                emailVerified,
                fullName,
                provider
            );
        } catch (UnauthorizedException ex) {
            throw ex;
        } catch (JwtException | IllegalArgumentException ex) {
            log.warn("Supabase JWT verification failed: {}", ex.getMessage());
            throw new UnauthorizedException("Invalid or expired Google sign-in session. Please sign in again.");
        }
    }

    private SupabaseTokenClaims verifyViaAuthUserEndpoint(String accessToken) {
        if (supabaseAnonKey.isBlank()) {
            throw new UnauthorizedException("Supabase verification endpoint requires SUPABASE_ANON_KEY for HMAC tokens.");
        }
        try {
            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(supabaseUrl + "/auth/v1/user"))
                .timeout(Duration.ofSeconds(10))
                .header("Authorization", "Bearer " + accessToken)
                .header("apikey", supabaseAnonKey)
                .GET()
                .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new UnauthorizedException("Invalid or expired Google sign-in session.");
            }

            JsonNode root = objectMapper.readTree(response.body());
            String id = root.path("id").asText("");
            String email = root.path("email").asText("");
            if (email.isBlank()) {
                throw new UnauthorizedException("Google account email is missing from session.");
            }

            JsonNode userMeta = root.path("user_metadata");
            JsonNode appMeta = root.path("app_metadata");
            boolean emailVerified = !userMeta.path("email_verified").isBoolean()
                || userMeta.path("email_verified").asBoolean(true);

            String fullName = firstNonBlank(
                userMeta.path("full_name").asText(null),
                userMeta.path("name").asText(null),
                deriveNameFromEmail(email)
            );
            String provider = appMeta.path("provider").asText("google");

            return new SupabaseTokenClaims(id, email.trim().toLowerCase(), emailVerified, fullName, provider);
        } catch (UnauthorizedException ex) {
            throw ex;
        } catch (Exception ex) {
            log.warn("Supabase /auth/v1/user verification failed: {}", ex.getMessage());
            throw new UnauthorizedException("Unable to verify Google sign-in session.");
        }
    }

    private PublicKey resolvePublicKey(String kid) {
        if (kid != null && !kid.isBlank()) {
            PublicKey cached = jwkCache.get(kid);
            if (cached != null) {
                return cached;
            }
        }

        refreshJwks();

        if (kid != null && !kid.isBlank()) {
            PublicKey refreshed = jwkCache.get(kid);
            if (refreshed != null) {
                return refreshed;
            }
        } else if (jwkCache.size() == 1) {
            return jwkCache.values().iterator().next();
        }

        throw new UnauthorizedException("Unable to match Supabase signing key for session verification.");
    }

    private synchronized void refreshJwks() {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                .uri(URI.create(supabaseUrl + "/auth/v1/.well-known/jwks.json"))
                .timeout(Duration.ofSeconds(10))
                .GET()
                .build();

            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            if (response.statusCode() != 200) {
                throw new UnauthorizedException("Failed to fetch Supabase verification keys.");
            }

            JsonNode keys = objectMapper.readTree(response.body()).path("keys");
            if (!keys.isArray()) {
                throw new UnauthorizedException("Invalid Supabase JWKS response.");
            }

            jwkCache.clear();
            for (JsonNode keyNode : keys) {
                String kid = keyNode.path("kid").asText("");
                String kty = keyNode.path("kty").asText("");
                if (kid.isBlank()) continue;

                if ("EC".equalsIgnoreCase(kty)) {
                    PublicKey ecKey = parseEcKey(
                        keyNode.path("crv").asText("P-256"),
                        keyNode.path("x").asText(""),
                        keyNode.path("y").asText("")
                    );
                    jwkCache.put(kid, ecKey);
                } else if ("RSA".equalsIgnoreCase(kty)) {
                    PublicKey rsaKey = parseRsaKey(
                        keyNode.path("n").asText(""),
                        keyNode.path("e").asText("")
                    );
                    jwkCache.put(kid, rsaKey);
                }
            }
        } catch (UnauthorizedException ex) {
            throw ex;
        } catch (Exception ex) {
            log.warn("Failed to refresh Supabase JWKS: {}", ex.getMessage());
            throw new UnauthorizedException("Unable to verify Google sign-in session with Supabase.");
        }
    }

    private PublicKey parseEcKey(String crv, String xBase64, String yBase64) throws Exception {
        String curveName = switch (crv) {
            case "P-256" -> "secp256r1";
            case "P-384" -> "secp384r1";
            case "P-521" -> "secp521r1";
            default -> throw new IllegalArgumentException("Unsupported EC curve: " + crv);
        };
        AlgorithmParameters parameters = AlgorithmParameters.getInstance("EC");
        parameters.init(new ECGenParameterSpec(curveName));
        ECParameterSpec ecSpec = parameters.getParameterSpec(ECParameterSpec.class);

        BigInteger x = new BigInteger(1, Base64.getUrlDecoder().decode(xBase64));
        BigInteger y = new BigInteger(1, Base64.getUrlDecoder().decode(yBase64));
        ECPoint point = new ECPoint(x, y);
        return KeyFactory.getInstance("EC").generatePublic(new ECPublicKeySpec(point, ecSpec));
    }

    private PublicKey parseRsaKey(String nBase64, String eBase64) throws Exception {
        BigInteger modulus = new BigInteger(1, Base64.getUrlDecoder().decode(nBase64));
        BigInteger exponent = new BigInteger(1, Base64.getUrlDecoder().decode(eBase64));
        return KeyFactory.getInstance("RSA").generatePublic(new RSAPublicKeySpec(modulus, exponent));
    }

    private JwtHeader parseHeader(String token) {
        try {
            int dotIndex = token.indexOf('.');
            if (dotIndex <= 0) {
                throw new UnauthorizedException("Malformed authentication token.");
            }
            String headerJson = new String(
                Base64.getUrlDecoder().decode(token.substring(0, dotIndex)),
                StandardCharsets.UTF_8
            );
            JsonNode node = objectMapper.readTree(headerJson);
            return new JwtHeader(node.path("alg").asText(null), node.path("kid").asText(null));
        } catch (UnauthorizedException ex) {
            throw ex;
        } catch (Exception ex) {
            throw new UnauthorizedException("Malformed authentication token.");
        }
    }

    private static boolean extractEmailVerified(Claims claims, Map<?, ?> userMeta) {
        Object topLevel = claims.get("email_verified");
        if (topLevel instanceof Boolean bool) {
            return bool;
        }
        if (userMeta != null && userMeta.get("email_verified") instanceof Boolean bool) {
            return bool;
        }
        return true;
    }

    private static String extractFullName(Map<?, ?> userMeta, String email) {
        if (userMeta != null) {
            String fullName = firstNonBlank(
                asString(userMeta.get("full_name")),
                asString(userMeta.get("name")),
                null
            );
            if (fullName != null) {
                return fullName;
            }
        }
        return deriveNameFromEmail(email);
    }

    private static String deriveNameFromEmail(String email) {
        int at = email.indexOf('@');
        String prefix = at > 0 ? email.substring(0, at) : email;
        String cleaned = prefix.replace('.', ' ').replace('_', ' ').trim();
        return cleaned.length() >= 2 ? cleaned : "EventPulse User";
    }

    private static String asString(Object val) {
        return val != null ? String.valueOf(val) : null;
    }

    private static String firstNonBlank(String a, String b, String fallback) {
        if (a != null && !a.isBlank()) return a.trim();
        if (b != null && !b.isBlank()) return b.trim();
        return fallback;
    }

    private static String resolveSupabaseUrl(String configuredUrl, String datasourceUrl, String datasourceUsername) {
        if (configuredUrl != null && !configuredUrl.isBlank()) {
            return configuredUrl.trim().replaceAll("/+$", "");
        }
        String fromUrl = extractProjectUrlFromText(datasourceUrl);
        if (!fromUrl.isBlank()) {
            return fromUrl;
        }
        return extractProjectUrlFromText(datasourceUsername);
    }

    private static String extractProjectUrlFromText(String text) {
        if (text == null || text.isBlank()) {
            return "";
        }
        Matcher matcher = SUPABASE_DB_USER_REF.matcher(text);
        if (matcher.find()) {
            return "https://" + matcher.group(1) + ".supabase.co";
        }
        return "";
    }

    private record JwtHeader(String alg, String kid) {}
}
