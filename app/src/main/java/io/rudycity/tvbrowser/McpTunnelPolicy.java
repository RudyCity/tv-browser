package io.rudycity.tvbrowser;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Pure policy rules for binding an ephemeral trycloudflare.com tunnel to LocalMcpServer. */
final class McpTunnelPolicy {
    private static final Pattern TUNNEL_HOST = Pattern.compile("^[a-z0-9-]+\\.trycloudflare\\.com$");
    private static final Pattern RUNNING_URL = Pattern.compile("^RUNNING (https://([a-z0-9-]+\\.trycloudflare\\.com))$");

    private McpTunnelPolicy() {}

    static String sanitizeTunnelHost(String host) {
        if (host == null) return null;
        String normalized = host.trim().toLowerCase(Locale.ROOT);
        if (normalized.isEmpty() || normalized.length() > 253) return null;
        if (normalized.startsWith("-") || normalized.startsWith(".") || normalized.contains("..")) return null;
        return TUNNEL_HOST.matcher(normalized).matches() ? normalized : null;
    }

    static String extractTunnelUrl(String status) {
        if (status == null) return null;
        Matcher matcher = RUNNING_URL.matcher(status.trim());
        return matcher.matches() ? matcher.group(1) : null;
    }

    static String extractTunnelHost(String status) {
        if (status == null) return null;
        Matcher matcher = RUNNING_URL.matcher(status.trim());
        return matcher.matches() ? sanitizeTunnelHost(matcher.group(2)) : null;
    }

    static boolean isAllowedHost(String hostHeader, int localPort, String allowedTunnelHost) {
        if (hostHeader == null || hostHeader.isEmpty()) return false;
        if (("127.0.0.1:" + localPort).equals(hostHeader)) return true;
        String sanitized = sanitizeTunnelHost(allowedTunnelHost);
        if (sanitized == null) return false;
        String normalized = hostHeader.trim().toLowerCase(Locale.ROOT);
        return sanitized.equals(normalized) || (sanitized + ":443").equals(normalized);
    }

    static boolean shouldKeepAliveOnPause(boolean serverRunning, boolean tunnelActive) {
        return serverRunning || tunnelActive;
    }
}
