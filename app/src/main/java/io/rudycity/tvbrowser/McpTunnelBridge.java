package io.rudycity.tvbrowser;

import android.content.Context;

/** Flavor-independent seam over the optional :rtunnel foreground Cloudflare quick tunnel. */
interface McpTunnelBridge {
    boolean isAvailable(Context context);
    void start(Context context, int localPort);
    void stop(Context context);
    String status();
    String lastError();
    boolean isActive();
    int activePort();
}
