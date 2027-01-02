package io.rudycity.tvbrowser;

import android.content.Context;
import android.os.Build;
import io.rudycity.rtunnel.TunnelService;
import java.io.File;

/** Real :rtunnel bridge for gecko and preview (WebView) flavors on API 26+ with bundled binary. */
final class McpTunnelBridgeFactory {
    private McpTunnelBridgeFactory() {}

    static McpTunnelBridge create() {
        return new McpTunnelBridge() {
            @Override public boolean isAvailable(Context context) {
                if (context == null || Build.VERSION.SDK_INT < 26) return false;
                String nativeDir = context.getApplicationInfo().nativeLibraryDir;
                if (nativeDir == null || nativeDir.isEmpty()) return false;
                return new File(nativeDir, "libcloudflared.so").isFile();
            }

            @Override public void start(Context context, int localPort) {
                if (!isAvailable(context)) {
                    throw new IllegalStateException("RTunnel binary unavailable on this device or ABI");
                }
                TunnelService.start(context.getApplicationContext(), localPort);
            }

            @Override public void stop(Context context) {
                if (context == null || Build.VERSION.SDK_INT < 26) return;
                TunnelService.stop(context.getApplicationContext());
            }

            @Override public String status() {
                if (Build.VERSION.SDK_INT < 26) return "UNAVAILABLE";
                return TunnelService.currentStatus();
            }

            @Override public String lastError() {
                if (Build.VERSION.SDK_INT < 26) return "Requires Android 8.0+ (API 26)";
                return TunnelService.lastError();
            }

            @Override public boolean isActive() {
                return Build.VERSION.SDK_INT >= 26 && TunnelService.isTunnelActive();
            }

            @Override public int activePort() {
                return Build.VERSION.SDK_INT >= 26 ? TunnelService.activePort() : 0;
            }
        };
    }
}
