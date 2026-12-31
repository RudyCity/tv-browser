package io.rudycity.tvbrowser;

import org.junit.Test;
import static org.junit.Assert.*;

public final class BrowserNetworkPolicyTest {
    @Test public void legacyOnlyCanUseCleartext() {
        assertTrue(BrowserNetworkPolicy.allowHttpForFlavor("legacy"));
        assertFalse(BrowserNetworkPolicy.allowHttpForFlavor("preview"));
        assertFalse(BrowserNetworkPolicy.allowHttpForFlavor("chromium"));
        assertFalse(BrowserNetworkPolicy.allowHttpForFlavor(null));
    }

    @Test public void modernBuildBlocksAllHttpMainFrameDestinations() {
        assertTrue(BrowserNetworkPolicy.blocksCleartext("http://example.com/", false));
        assertTrue(BrowserNetworkPolicy.blocksCleartext("HTTP://example.com/", false));
        assertTrue(BrowserNetworkPolicy.blocksCleartext("  http://192.168.1.1/admin", false));
        assertFalse(BrowserNetworkPolicy.blocksCleartext("https://example.com/", false));
        assertFalse(BrowserNetworkPolicy.blocksCleartext("about:blank", false));
        assertFalse(BrowserNetworkPolicy.blocksCleartext(null, false));
    }

    @Test public void legacyPreservesOldTvHttpCompatibility() {
        assertFalse(BrowserNetworkPolicy.blocksCleartext("http://old-tv.local/", true));
    }

    @Test public void downloadsAlwaysRequireHttps() {
        assertTrue(BrowserNetworkPolicy.blocksCleartextDownload("http://old-tv.local/file.apk"));
        assertTrue(BrowserNetworkPolicy.blocksCleartextDownload("http://example.com/file.zip"));
        assertFalse(BrowserNetworkPolicy.blocksCleartextDownload("https://example.com/file.zip"));
        assertFalse(BrowserNetworkPolicy.blocksCleartextDownload(null));
    }

    @Test public void plainHttpDetectionIsSchemeBased() {
        assertTrue(BrowserNetworkPolicy.isPlainHttp(" HTTP://example.com/"));
        assertFalse(BrowserNetworkPolicy.isPlainHttp("https://example.com/"));
        assertFalse(BrowserNetworkPolicy.isPlainHttp("about:blank"));
        assertFalse(BrowserNetworkPolicy.isPlainHttp(null));
    }
}
