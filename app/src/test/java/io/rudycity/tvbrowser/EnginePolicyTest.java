package io.rudycity.tvbrowser;

import org.junit.Test;
import static org.junit.Assert.*;

public final class EnginePolicyTest {
    @Test public void chooserHidesMissingChromiumButRetainsGeckoAndWebView() {
        assertArrayEquals(new String[]{EnginePolicy.AUTO, EnginePolicy.GECKO, EnginePolicy.WEBVIEW},
                EnginePolicy.visibleChoices(false));
        assertArrayEquals(new String[]{EnginePolicy.AUTO, EnginePolicy.GECKO, EnginePolicy.CHROMIUM, EnginePolicy.WEBVIEW},
                EnginePolicy.visibleChoices(true));
        assertEquals(EnginePolicy.CHROMIUM, EnginePolicy.sanitize(EnginePolicy.CHROMIUM));
        assertFalse(EnginePolicy.available(35, EnginePolicy.CHROMIUM, true, false));
    }
    @Test public void oldAndroidCannotAttemptModernChromium() {
        for (int sdk : new int[]{19, 21, 23, 25, 28}) {
            assertFalse(EnginePolicy.tryChromium(sdk, EnginePolicy.AUTO, true));
            assertFalse(EnginePolicy.tryChromium(sdk, EnginePolicy.CHROMIUM, true));
            assertTrue(EnginePolicy.fallbackReason(sdk, EnginePolicy.AUTO, true).contains("Android 10"));
        }
    }
    @Test public void modernAndroidPrefersPackagedChromium() {
        assertTrue(EnginePolicy.tryChromium(29, EnginePolicy.AUTO, true));
        assertTrue(EnginePolicy.tryChromium(35, EnginePolicy.CHROMIUM, true));
        assertFalse(EnginePolicy.tryChromium(35, EnginePolicy.AUTO, false));
        assertFalse(EnginePolicy.tryChromium(35, EnginePolicy.WEBVIEW, true));
    }
    @Test public void corruptPreferencesNeverEnableChromiumUnexpectedly() {
        assertEquals(EnginePolicy.AUTO, EnginePolicy.sanitize("bogus"));
        assertEquals(EnginePolicy.AUTO, EnginePolicy.sanitize(null));
        assertEquals(EnginePolicy.WEBVIEW, EnginePolicy.sanitize(EnginePolicy.WEBVIEW));
        assertEquals(EnginePolicy.CHROMIUM, EnginePolicy.sanitize(EnginePolicy.CHROMIUM));
    }
    @Test public void geckoRequiresAndroidEightAndActualPackage() {
        assertEquals(EnginePolicy.GECKO, EnginePolicy.sanitize(EnginePolicy.GECKO));
        assertFalse(EnginePolicy.tryGecko(25, EnginePolicy.AUTO, true));
        assertFalse(EnginePolicy.tryGecko(26, EnginePolicy.AUTO, false));
        assertTrue(EnginePolicy.tryGecko(26, EnginePolicy.AUTO, true));
        assertTrue(EnginePolicy.tryGecko(35, EnginePolicy.GECKO, true));
        assertFalse(EnginePolicy.tryGecko(35, EnginePolicy.CHROMIUM, true));
        assertFalse(EnginePolicy.tryGecko(35, EnginePolicy.WEBVIEW, true));
        assertTrue(EnginePolicy.fallbackReason(25, EnginePolicy.GECKO, false).contains("Android 8.0"));
        assertTrue(EnginePolicy.fallbackReason(35, EnginePolicy.GECKO, false).contains("not packaged"));
    }
    @Test public void missingProviderGetsHonestReason() {
        assertTrue(EnginePolicy.fallbackReason(35, EnginePolicy.AUTO, false).contains("not packaged"));
        assertTrue(EnginePolicy.fallbackReason(35, EnginePolicy.WEBVIEW, true).contains("manually"));
    }

    @Test public void explicitProviderMustMatchActualEngine() {
        assertTrue(EnginePolicy.matchesActual("gecko", "Firefox GeckoView"));
        assertTrue(EnginePolicy.matchesActual("chromium", "Embedded Chromium"));
        assertTrue(EnginePolicy.matchesActual("webview", "System WebView"));
        assertFalse(EnginePolicy.matchesActual("gecko", "System WebView"));
        assertFalse(EnginePolicy.matchesActual("chromium", "System WebView"));
        assertTrue(EnginePolicy.matchesActual("auto", "System WebView"));
        assertFalse(EnginePolicy.matchesActual("auto", "unavailable"));
    }

    @Test public void explicitAvailabilityRespectsPackageAndAndroidApi() {
        assertFalse(EnginePolicy.available(35, "gecko", false, false));
        assertFalse(EnginePolicy.available(35, "chromium", true, false));
        assertFalse(EnginePolicy.available(25, "gecko", true, false));
        assertFalse(EnginePolicy.available(28, "chromium", false, true));
        assertTrue(EnginePolicy.available(35, "gecko", true, false));
        assertTrue(EnginePolicy.available(35, "chromium", false, true));
        assertTrue(EnginePolicy.available(19, "webview", false, false));
    }
}
