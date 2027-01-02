package io.rudycity.tvbrowser;

import android.content.Context;

/** Safe no-op tunnel bridge for legacy API 19 and builds without :rtunnel. */
final class McpTunnelBridgeFactory {
    private static final McpTunnelBridge UNAVAILABLE = new McpTunnelBridge() {
        @Override public boolean isAvailable(Context context) { return false; }
        @Override public void start(Context context, int localPort) {
            throw new IllegalStateException("RTunnel is not included in this build");
        }
        @Override public void stop(Context context) {}
        @Override public String status() { return "UNAVAILABLE"; }
        @Override public String lastError() { return "RTunnel is not included in this build"; }
        @Override public boolean isActive() { return false; }
        @Override public int activePort() { return 0; }
    };

    private McpTunnelBridgeFactory() {}

    static McpTunnelBridge create() { return UNAVAILABLE; }
}
