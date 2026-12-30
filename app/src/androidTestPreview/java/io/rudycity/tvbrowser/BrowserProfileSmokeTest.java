package io.rudycity.tvbrowser;

import android.app.Activity;
import android.content.SharedPreferences;
import android.webkit.CookieManager;
import android.webkit.WebView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.Assume;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

/** Run only on an owned disposable QA installation; never read real credentials or user sessions. */
@RunWith(AndroidJUnit4.class)
public final class BrowserProfileSmokeTest {
    private static Object field(Activity host, String name) throws Exception {
        Field field = MainActivity.class.getDeclaredField(name);
        field.setAccessible(true);
        return field.get(host);
    }
    private static void change(MainActivity host, BrowserProfile profile) throws Exception {
        Method method = MainActivity.class.getDeclaredMethod("switchProfile", BrowserProfile.class);
        method.setAccessible(true);
        method.invoke(host, profile);
    }

    @Test public void unsupportedProviderCannotOpenNamedRenderer() {
        try (ActivityScenario<MainActivity> app = ActivityScenario.launch(MainActivity.class)) {
            AtomicBoolean support = new AtomicBoolean();
            app.onActivity(host -> support.set(WebProfileApi.supported()));
            Assume.assumeFalse(support.get());
            app.onActivity(host -> {
                WebView view = new WebView(host);
                try {
                    WebProfileApi.bind(view, BrowserProfile.create("QA", 0).id);
                    fail("Unsupported device must refuse named profiles");
                } catch (IllegalStateException expected) {
                    assertNotNull(expected.getMessage());
                } finally {
                    view.destroy();
                }
            });
        }
    }

    @Test public void providerCookiesAndProfilePreferencesStaySeparate() {
        try (ActivityScenario<MainActivity> app = ActivityScenario.launch(MainActivity.class)) {
            AtomicBoolean support = new AtomicBoolean();
            app.onActivity(host -> support.set(WebProfileApi.supported()));
            Assume.assumeTrue("Installed provider lacks MULTI_PROFILE", support.get());
            app.onActivity(host -> {
                BrowserProfileManager manager;
                final String key = "qa_profile_fixture_" + UUID.randomUUID();
                final String syntheticOrigin = "https://profile-fixture.invalid/";
                try {
                    manager = (BrowserProfileManager) field(host, "profiles");
                    // Use only synthetic QA values; no real browsing information is inspected.
                    BrowserProfile original = manager.find(BrowserProfile.DEFAULT);
                    change(host, original);
                    SharedPreferences originalPrefs = manager.preferences(original.id);
                    assertTrue(originalPrefs.edit().putString(key, "original").commit());
                    BrowserProfile a = manager.create("QA work", 1);
                    BrowserProfile b = manager.create("QA personal", 2);
                    try {
                        change(host, a);
                        SharedPreferences aPrefs = (SharedPreferences) field(host, "prefs");
                        assertNull(aPrefs.getString(key, null));
                        assertTrue(aPrefs.edit().putString(key, "work").commit());
                        WebView aView = (WebView) ((BrowserEngine) field(host, "engine")).view();
                        CookieManager aCookies = WebProfileApi.cookies(aView, a.id);
                        aCookies.setCookie(syntheticOrigin, key + "=work; Path=/; Secure");
                        aCookies.flush();
                        assertTrue(aCookies.getCookie(syntheticOrigin).contains(key + "=work"));

                        change(host, b);
                        SharedPreferences bPrefs = (SharedPreferences) field(host, "prefs");
                        assertNull(bPrefs.getString(key, null));
                        WebView bView = (WebView) ((BrowserEngine) field(host, "engine")).view();
                        CookieManager bCookies = WebProfileApi.cookies(bView, b.id);
                        String other = bCookies.getCookie(syntheticOrigin);
                        assertTrue(other == null || !other.contains(key + "=work"));
                        bCookies.setCookie(syntheticOrigin, key + "=personal; Path=/; Secure");
                        bCookies.flush();

                        change(host, a);
                        assertEquals("work", ((SharedPreferences) field(host, "prefs")).getString(key, null));
                        WebView restored = (WebView) ((BrowserEngine) field(host, "engine")).view();
                        assertTrue(WebProfileApi.cookies(restored, a.id).getCookie(syntheticOrigin)
                                .contains(key + "=work"));
                        change(host, original);
                        assertEquals("original", ((SharedPreferences) field(host, "prefs")).getString(key, null));
                    } finally {
                        change(host, original);
                        originalPrefs.edit().remove(key).commit();
                    }
                } catch (Exception failure) {
                    throw new AssertionError("Profile switching and storage fixture failed", failure);
                }
            });
        }
    }
}