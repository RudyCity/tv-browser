package io.rudycity.tvbrowser;

import static org.junit.Assert.*;
import org.junit.Test;

public class McpTunnelPolicyTest {
    @Test public void extractsOnlyExactRunningTryCloudflareUrlAndHost() {
        String status = "RUNNING https://cool-fox-42.trycloudflare.com";
        assertEquals("https://cool-fox-42.trycloudflare.com", McpTunnelPolicy.extractTunnelUrl(status));
        assertEquals("cool-fox-42.trycloudflare.com", McpTunnelPolicy.extractTunnelHost(status));

        assertNull(McpTunnelPolicy.extractTunnelUrl("STARTING"));
        assertNull(McpTunnelPolicy.extractTunnelUrl("NOT RUN"));
        assertNull(McpTunnelPolicy.extractTunnelUrl("STOPPED"));
        assertNull(McpTunnelPolicy.extractTunnelUrl("FAIL"));
        assertNull(McpTunnelPolicy.extractTunnelUrl("RUNNING http://cool-fox-42.trycloudflare.com"));
        assertNull(McpTunnelPolicy.extractTunnelUrl("RUNNING https://evil.example.com"));
        assertNull(McpTunnelPolicy.extractTunnelUrl("RUNNING https://a.trycloudflare.com/path"));
        assertNull(McpTunnelPolicy.extractTunnelHost("RUNNING https://-bad.trycloudflare.com"));
        assertNull(McpTunnelPolicy.extractTunnelHost("RUNNING https://a.b.trycloudflare.com"));
    }

    @Test public void sanitizesTunnelHostStrictly() {
        assertEquals("alpha-1.trycloudflare.com", McpTunnelPolicy.sanitizeTunnelHost(" Alpha-1.TryCloudflare.com "));
        assertNull(McpTunnelPolicy.sanitizeTunnelHost(null));
        assertNull(McpTunnelPolicy.sanitizeTunnelHost(""));
        assertNull(McpTunnelPolicy.sanitizeTunnelHost("127.0.0.1"));
        assertNull(McpTunnelPolicy.sanitizeTunnelHost("example.com"));
        assertNull(McpTunnelPolicy.sanitizeTunnelHost("sub.trycloudflare.com.evil.com"));
        assertNull(McpTunnelPolicy.sanitizeTunnelHost("-leading.trycloudflare.com"));
        assertNull(McpTunnelPolicy.sanitizeTunnelHost("a..trycloudflare.com"));
        assertNull(McpTunnelPolicy.sanitizeTunnelHost("a.trycloudflare.com:443"));
    }

    @Test public void allowsLoopbackOrExactActiveTunnelHostOnly() {
        String allowed = "alpha-1.trycloudflare.com";
        assertTrue(McpTunnelPolicy.isAllowedHost("127.0.0.1:8791", 8791, null));
        assertFalse(McpTunnelPolicy.isAllowedHost(allowed, 8791, null));
        assertTrue(McpTunnelPolicy.isAllowedHost(allowed, 8791, allowed));
        assertTrue(McpTunnelPolicy.isAllowedHost("ALPHA-1.TRYCLOUDFLARE.COM:443", 8791, allowed));
        assertFalse(McpTunnelPolicy.isAllowedHost("other-2.trycloudflare.com", 8791, allowed));
        assertFalse(McpTunnelPolicy.isAllowedHost(allowed + ":80", 8791, allowed));
        assertFalse(McpTunnelPolicy.isAllowedHost("evil.example.com", 8791, allowed));
        assertFalse(McpTunnelPolicy.isAllowedHost("127.0.0.1:9999", 8791, allowed));
        assertFalse(McpTunnelPolicy.isAllowedHost(null, 8791, allowed));
    }

    @Test public void keepAliveTracksRunningServerOrActiveTunnel() {
        assertFalse(McpTunnelPolicy.shouldKeepAliveOnPause(false, false));
        assertTrue(McpTunnelPolicy.shouldKeepAliveOnPause(true, false));
        assertTrue(McpTunnelPolicy.shouldKeepAliveOnPause(false, true));
        assertTrue(McpTunnelPolicy.shouldKeepAliveOnPause(true, true));
    }
}
