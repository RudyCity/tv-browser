package io.rudycity.tvbrowser;

import android.webkit.WebView;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.concurrent.atomic.AtomicBoolean;
import org.junit.Test;
import org.junit.runner.RunWith;
import static org.junit.Assert.*;

/** Real renderer switching on the owned, offline Gecko tester installation. */
@RunWith(AndroidJUnit4.class)
public final class EngineSwitchSmokeTest {
    private static BrowserEngine engine(MainActivity host) throws Exception {
        Field field = MainActivity.class.getDeclaredField("engine");
        field.setAccessible(true);
        return (BrowserEngine) field.get(host);
    }
    private static boolean switchTo(MainActivity host, String preference) throws Exception {
        Method method = MainActivity.class.getDeclaredMethod(
                "switchEngineExplicit", String.class, String.class);
        method.setAccessible(true);
        return (Boolean) method.invoke(host, preference, null);
    }

    @Test public void genuineGeckoAndWebViewSwitchBackAndForth() {
        try (ActivityScenario<MainActivity> app = ActivityScenario.launch(MainActivity.class)) {
            app.onActivity(host -> {
                try {
                    assertTrue(EngineFactory.available(host, EnginePolicy.GECKO));
                    assertTrue(switchTo(host, EnginePolicy.GECKO));
                    BrowserEngine gecko = engine(host);
                    assertEquals("Firefox GeckoView", gecko.name());
                    assertFalse(gecko.view() instanceof WebView);
                    assertTrue(switchTo(host, EnginePolicy.WEBVIEW));
                    BrowserEngine web = engine(host);
                    assertEquals("System WebView", web.name());
                    assertTrue(web.view() instanceof WebView);
                    assertNotSame(gecko, web);
                    assertTrue(switchTo(host, EnginePolicy.GECKO));
                    BrowserEngine second = engine(host);
                    assertEquals("Firefox GeckoView", second.name());
                    assertFalse(second.view() instanceof WebView);
                    assertNotSame(web, second);
                    assertFalse(EngineFactory.available(host, EnginePolicy.CHROMIUM));
                    assertFalse(switchTo(host, EnginePolicy.CHROMIUM));
                    assertSame(second, engine(host));
                } catch (Exception failure) {
                    throw new AssertionError("Renderer switch failed", failure);
                }
            });
            AtomicBoolean blank = new AtomicBoolean(false);
            for (int i = 0; i < 40 && !blank.get(); i++) {
                app.onActivity(host -> {
                    try {
                        blank.set("about:blank".equals(engine(host).currentUrl()));
                    } catch (Exception problem) {
                        throw new AssertionError(problem);
                    }
                });
                if (!blank.get()) android.os.SystemClock.sleep(250);
            }
            assertTrue("The shell's exact internal Home reset must reach Gecko", blank.get());
        }
    }
}