package com.eventpulse;

import com.eventpulse.dto.request.SupabaseOAuthRequest;
import com.eventpulse.entity.User;
import com.eventpulse.enums.UserRole;
import com.eventpulse.exception.UnauthorizedException;
import com.eventpulse.repository.AnnouncementRepository;
import com.eventpulse.repository.EventRepository;
import com.eventpulse.repository.EventSessionRepository;
import com.eventpulse.repository.NotificationRepository;
import com.eventpulse.repository.PaymentRepository;
import com.eventpulse.repository.RegistrationRepository;
import com.eventpulse.repository.UserRepository;
import com.eventpulse.security.SupabaseTokenClaims;
import com.eventpulse.security.SupabaseTokenVerifier;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.hamcrest.Matchers.is;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class SupabaseOAuthIntegrationTest {

    @Autowired private MockMvc mockMvc;
    @Autowired private ObjectMapper objectMapper;
    @Autowired private UserRepository userRepository;
    @Autowired private EventRepository eventRepository;
    @Autowired private RegistrationRepository registrationRepository;
    @Autowired private PaymentRepository paymentRepository;
    @Autowired private NotificationRepository notificationRepository;
    @Autowired private AnnouncementRepository announcementRepository;
    @Autowired private EventSessionRepository eventSessionRepository;
    @Autowired private PasswordEncoder passwordEncoder;

    @MockBean
    private SupabaseTokenVerifier supabaseTokenVerifier;

    @BeforeEach
    void setup() {
        notificationRepository.deleteAll();
        paymentRepository.deleteAll();
        registrationRepository.deleteAll();
        announcementRepository.deleteAll();
        eventSessionRepository.deleteAll();
        eventRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void googleSignUpParticipantAndOrganizerAndPreventPrivilegeEscalation() throws Exception {
        // 1. New Google user signing in defaults to PARTICIPANT
        when(supabaseTokenVerifier.verify("valid-participant-token")).thenReturn(
            new SupabaseTokenClaims("sub-1", "priya.google@test.io", true, "Priya Google", "google")
        );

        mockMvc.perform(post("/api/auth/oauth/supabase")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                    new SupabaseOAuthRequest("valid-participant-token", UserRole.PARTICIPANT, null)
                )))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.user.email", is("priya.google@test.io")))
            .andExpect(jsonPath("$.user.role", is("PARTICIPANT")))
            .andExpect(jsonPath("$.accessToken").isNotEmpty());

        // 2. Existing PARTICIPANT attempting to pass role=ORGANIZER keeps PARTICIPANT role
        mockMvc.perform(post("/api/auth/oauth/supabase")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                    new SupabaseOAuthRequest("valid-participant-token", UserRole.ORGANIZER, "Attempted Club")
                )))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.user.role", is("PARTICIPANT")));

        // 3. New Google organizer without organization -> 400
        when(supabaseTokenVerifier.verify("valid-organizer-token")).thenReturn(
            new SupabaseTokenClaims("sub-2", "lead.google@test.io", true, "Rohan Lead", "google")
        );

        mockMvc.perform(post("/api/auth/oauth/supabase")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                    new SupabaseOAuthRequest("valid-organizer-token", UserRole.ORGANIZER, "  ")
                )))
            .andExpect(status().isBadRequest());

        // 4. New Google organizer with organization -> 200 ORGANIZER + can access organizer API
        MvcResult orgResult = mockMvc.perform(post("/api/auth/oauth/supabase")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                    new SupabaseOAuthRequest("valid-organizer-token", UserRole.ORGANIZER, "Google Tech Society")
                )))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.user.role", is("ORGANIZER")))
            .andExpect(jsonPath("$.user.organization", is("Google Tech Society")))
            .andReturn();

        String orgJwt = objectMapper.readTree(orgResult.getResponse().getContentAsString())
            .get("accessToken").asText();

        mockMvc.perform(get("/api/organizer/overview")
                .header("Authorization", "Bearer " + orgJwt))
            .andExpect(status().isOk());

        // 5. Invalid Supabase token -> 401
        when(supabaseTokenVerifier.verify("bad-token"))
            .thenThrow(new UnauthorizedException("Invalid token"));

        mockMvc.perform(post("/api/auth/oauth/supabase")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                    new SupabaseOAuthRequest("bad-token", UserRole.PARTICIPANT, null)
                )))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void existingOrganizerSignsInWithGoogleAndKeepsOrganizerRole() throws Exception {
        User existing = new User();
        existing.setFullName("Existing Lead");
        existing.setEmail("existing.org@test.io");
        existing.setPasswordHash(passwordEncoder.encode("StrongPass@123"));
        existing.setRole(UserRole.ORGANIZER);
        existing.setOrganization("IEEE Chapter");
        userRepository.save(existing);

        when(supabaseTokenVerifier.verify("existing-org-token")).thenReturn(
            new SupabaseTokenClaims("sub-3", "existing.org@test.io", true, "Existing Lead", "google")
        );

        mockMvc.perform(post("/api/auth/oauth/supabase")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                    new SupabaseOAuthRequest("existing-org-token", null, null)
                )))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.user.role", is("ORGANIZER")))
            .andExpect(jsonPath("$.user.organization", is("IEEE Chapter")));
    }

    @Test
    void allowsCorsPreflightFromNetlifyAndLocalhost() throws Exception {
        mockMvc.perform(options("/api/auth/oauth/supabase")
                .header("Origin", "https://eventpulse12.netlify.app")
                .header("Access-Control-Request-Method", "POST")
                .header("Access-Control-Request-Headers", "Content-Type,Authorization"))
            .andExpect(status().isOk())
            .andExpect(header().string("Access-Control-Allow-Origin", "https://eventpulse12.netlify.app"))
            .andExpect(header().string("Access-Control-Allow-Credentials", "true"));

        mockMvc.perform(options("/api/auth/oauth/supabase")
                .header("Origin", "http://localhost:5173")
                .header("Access-Control-Request-Method", "POST"))
            .andExpect(status().isOk())
            .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:5173"));
    }
}
