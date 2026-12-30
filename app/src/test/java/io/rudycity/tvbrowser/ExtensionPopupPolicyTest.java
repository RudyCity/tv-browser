package io.rudycity.tvbrowser;

import org.junit.Test;
import static org.junit.Assert.*;

public class ExtensionPopupPolicyTest {
    private static final String BASE = "moz-extension://01234567-1234-1234-1234-123456789abc/";
    @Test public void allowsOnlyExactExtensionOrigin() {
        assertTrue(ExtensionPopupPolicy.sameExtensionOrigin(BASE, BASE + "popup.html"));
        for (String value : new String[]{null, "https://example.com", "about:blank",
                "file:///popup", "moz-extension://different/popup.html",
                "moz-extension://01234567-1234-1234-1234-123456789abc.evil/popup",
                "moz-extension://user@01234567-1234-1234-1234-123456789abc/popup",
                "moz-extension://01234567-1234-1234-1234-123456789abc:99/popup"})
            assertFalse(ExtensionPopupPolicy.sameExtensionOrigin(BASE, value));
    }
}
