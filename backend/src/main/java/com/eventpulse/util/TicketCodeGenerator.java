package com.eventpulse.util;

import java.security.SecureRandom;
import java.util.Base64;

public final class TicketCodeGenerator {

    private static final SecureRandom RANDOM = new SecureRandom();
    private static final Base64.Encoder URL_ENCODER = Base64.getUrlEncoder().withoutPadding();

    private TicketCodeGenerator() {}

    /**
     * Generates an opaque, cryptographically random, unguessable ticket identifier.
     * Contains zero personal information.
     */
    public static String generate() {
        byte[] bytes = new byte[18];
        RANDOM.nextBytes(bytes);
        return "EP-" + URL_ENCODER.encodeToString(bytes);
    }
}
