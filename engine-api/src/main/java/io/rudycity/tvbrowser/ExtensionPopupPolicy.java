package io.rudycity.tvbrowser;

import java.net.URI;

/** Restrict popup top-level navigation to the installed extension's exact origin. */
public final class ExtensionPopupPolicy {
    private ExtensionPopupPolicy() {}
    public static boolean sameExtensionOrigin(String base, String destination) {
        try {
            URI a = URI.create(base == null ? "" : base);
            URI b = URI.create(destination == null ? "" : destination);
            return "moz-extension".equals(a.getScheme()) && "moz-extension".equals(b.getScheme())
                    && a.getHost() != null && a.getHost().equalsIgnoreCase(b.getHost())
                    && a.getRawUserInfo() == null && a.getPort() == -1
                    && b.getRawUserInfo() == null && b.getPort() == -1;
        } catch (IllegalArgumentException invalid) { return false; }
    }
}
