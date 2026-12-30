package io.rudycity.tvbrowser;

import android.webkit.CookieManager;
import android.webkit.WebStorage;
import android.webkit.WebView;

/** The legacy API-19 build preserves default browsing without loading AndroidX WebKit. */
final class WebProfileApi {
    private WebProfileApi() {}
    static boolean supported() { return false; }
    static void bind(WebView view, String id) {
        if (!BrowserProfile.DEFAULT.equals(id)) throw new IllegalStateException("Named profiles unavailable");
    }
    static CookieManager cookies(WebView view, String id) { return CookieManager.getInstance(); }
    static WebStorage storage(WebView view, String id) { return WebStorage.getInstance(); }
    static boolean delete(String id) { return false; }
}