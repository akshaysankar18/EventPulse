package com.eventpulse.util;

import java.text.Normalizer;
import java.util.Locale;
import java.util.UUID;

public final class SlugUtil {

    private SlugUtil() {}

    public static String toUniqueSlug(String input) {
        String normalized = Normalizer.normalize(input == null ? "event" : input, Normalizer.Form.NFD)
            .replaceAll("[^\\p{ASCII}]", "")
            .toLowerCase(Locale.ROOT)
            .replaceAll("[^a-z0-9]+", "-")
            .replaceAll("^-+|-+$", "");
        if (normalized.isBlank()) {
            normalized = "event";
        }
        String suffix = UUID.randomUUID().toString().substring(0, 6);
        return normalized + "-" + suffix;
    }
}
