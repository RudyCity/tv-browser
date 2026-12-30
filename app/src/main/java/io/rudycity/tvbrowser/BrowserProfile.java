package io.rudycity.tvbrowser;

import java.util.Locale;
import java.util.UUID;

/** Stable app-owned identity. Display names never become storage paths. */
final class BrowserProfile {
    static final String DEFAULT = "default";
    static final int MAX_PROFILES = 8;
    static final int[] COLORS = {0xFF9DC6FC, 0xFF7AD894, 0xFFFFC36A, 0xFFF48B82};
    final String id;
    final String name;
    final int colorIndex;

    BrowserProfile(String id, String name, int colorIndex) {
        if (!validId(id)) throw new IllegalArgumentException("Invalid profile identity");
        this.id = id;
        this.name = cleanName(name);
        if (colorIndex < 0 || colorIndex >= COLORS.length)
            throw new IllegalArgumentException("Invalid profile color");
        this.colorIndex = colorIndex;
    }

    static BrowserProfile create(String name, int colorIndex) {
        return new BrowserProfile(UUID.randomUUID().toString(), name, colorIndex);
    }

    static boolean validId(String id) {
        if (DEFAULT.equals(id)) return true;
        if (id == null || id.length() != 36) return false;
        try { return UUID.fromString(id).toString().equals(id); }
        catch (IllegalArgumentException invalid) { return false; }
    }

    static String cleanName(String input) {
        String value = input == null ? "" : input.trim();
        if (value.isEmpty() || value.length() > 32)
            throw new IllegalArgumentException("Profile names must contain 1–32 characters");
        for (int i = 0; i < value.length(); i++) {
            if (Character.isISOControl(value.charAt(i)))
                throw new IllegalArgumentException("Invalid profile name");
        }
        return value;
    }

    static String preferencesName(String id) {
        if (!validId(id)) throw new IllegalArgumentException("Invalid profile identity");
        return DEFAULT.equals(id) ? "tv_browser" : "tv_browser_profile_" + id;
    }

    static String rendererName(String id) {
        if (!validId(id) || DEFAULT.equals(id))
            throw new IllegalArgumentException("Named profile required");
        return "rudy_" + id;
    }

    boolean isDefault() { return DEFAULT.equals(id); }
    String initials() {
        int end = name.offsetByCodePoints(0, 1);
        return name.substring(0, end).toUpperCase(Locale.ROOT);
    }
}