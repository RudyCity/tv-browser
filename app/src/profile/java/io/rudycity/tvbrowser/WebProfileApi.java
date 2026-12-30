package io.rudycity.tvbrowser;

import android.webkit.CookieManager;
import android.webkit.WebStorage;
import android.webkit.WebView;
import androidx.webkit.ProfileStore;
import androidx.webkit.WebViewCompat;
import androidx.webkit.WebViewFeature;

/** Only a provider with the real multi-profile feature may open a named profile. */
final class WebProfileApi {
    private WebProfileApi() {}
    static boolean supported() {
        try { return WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE); }
        catch (RuntimeException | LinkageError unavailable) { return false; }
    }
    static void bind(WebView view, String id) {
        if (BrowserProfile.DEFAULT.equals(id)) return;
        if (WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)) {
            WebViewCompat.setProfile(view, BrowserProfile.rendererName(id));
            return;
        }
        throw new IllegalStateException("WebView profiles unavailable");
    }
    static CookieManager cookies(WebView view, String id) {
        if (BrowserProfile.DEFAULT.equals(id)) return CookieManager.getInstance();
        if (WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE))
            return WebViewCompat.getProfile(view).getCookieManager();
        throw new IllegalStateException("WebView profiles unavailable");
    }
    static WebStorage storage(WebView view, String id) {
        if (BrowserProfile.DEFAULT.equals(id)) return WebStorage.getInstance();
        if (WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE))
            return WebViewCompat.getProfile(view).getWebStorage();
        throw new IllegalStateException("WebView profiles unavailable");
    }
    static boolean delete(String id) {
        if (BrowserProfile.DEFAULT.equals(id)) return false;
        try {
            if (WebViewFeature.isFeatureSupported(WebViewFeature.MULTI_PROFILE)) {
                ProfileStore store = ProfileStore.getInstance();
                String name = BrowserProfile.rendererName(id);
                return !store.getAllProfileNames().contains(name) || store.deleteProfile(name);
            }
            return false;
        } catch (RuntimeException | LinkageError loadedOrUnavailable) {
            // Loaded profiles cannot be deleted by the provider until the process restarts.
            return false;
        }
    }
}