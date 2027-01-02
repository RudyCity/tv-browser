package io.rudycity.tvbrowser;

import java.security.SecureRandom;
import java.util.Locale;

/** Validation and generation rules for user-configured MCP bearer secrets. */
final class McpConfigPolicy {
    static final int MIN_TOKEN_LENGTH = 32;
    static final int MAX_TOKEN_LENGTH = 256;

    private McpConfigPolicy() {}

    static String generateHexToken() {
        byte[] secret = new byte[32];
        new SecureRandom().nextBytes(secret);
        StringBuilder hex = new StringBuilder(64);
        for (byte b : secret) hex.append(String.format(Locale.ROOT, "%02x", b & 255));
        return hex.toString();
    }

    /**
     * Normalizes a user-supplied bearer secret.
     * Returns "" for blank input (use ephemeral generated token), the trimmed secret when valid,
     * or null when length or character constraints fail.
     */
    static String normalizeToken(String input) {
        if (input == null) return "";
        String trimmed = input.trim();
        if (trimmed.isEmpty()) return "";
        if (trimmed.length() < MIN_TOKEN_LENGTH || trimmed.length() > MAX_TOKEN_LENGTH) return null;
        for (int i = 0; i < trimmed.length(); i++) {
            char c = trimmed.charAt(i);
            if (c < 0x21 || c > 0x7E) return null;
        }
        return trimmed;
    }

    static boolean isValidToken(String input) {
        return normalizeToken(input) != null;
    }

    static String tokenSummary(boolean hasCustomToken) {
        return hasCustomToken
                ? "Custom key saved (encrypted)"
                : "Ephemeral 256-bit key per session";
    }
}
