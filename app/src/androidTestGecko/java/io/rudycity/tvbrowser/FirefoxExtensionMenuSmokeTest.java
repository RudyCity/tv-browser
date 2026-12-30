package io.rudycity.tvbrowser;

import android.content.SharedPreferences;
import androidx.test.core.app.ActivityScenario;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;
import androidx.test.uiautomator.By;
import androidx.test.uiautomator.BySelector;
import androidx.test.uiautomator.UiDevice;
import androidx.test.uiautomator.UiObject2;
import androidx.test.uiautomator.Until;
import org.junit.Test;
import org.junit.runner.RunWith;
import java.lang.reflect.Field;
import java.io.File;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import static org.junit.Assert.*;

/** Owned offline fixture only; no external XPI, real account, or webpage. */
@RunWith(AndroidJUnit4.class)
public final class FirefoxExtensionMenuSmokeTest {
    private static final String ID = "rudy-page-marker@rudycity.browser";
    private static final long TIMEOUT = 15000L;

    private static UiObject2 waitFor(UiDevice device, BySelector selector) {
        UiObject2 found = device.wait(Until.findObject(selector), TIMEOUT);
        assertNotNull("Could not find user-visible control " + selector, found);
        return found;
    }
    private static void click(UiDevice device, BySelector selector) {
        waitFor(device, selector).click();
    }
    private static BrowserExtensions provider(MainActivity activity) {
        try {
            Field field = MainActivity.class.getDeclaredField("engine");
            field.setAccessible(true);
            Object engine = field.get(activity);
            assertTrue(engine instanceof BrowserExtensions);
            return (BrowserExtensions) engine;
        } catch (Exception failure) {
            throw new AssertionError(failure);
        }
    }
    private static void checkFixture(ActivityScenario<MainActivity> scenario,
                                     boolean expectedPresent, boolean expectedEnabled) throws Exception {
        CountDownLatch done = new CountDownLatch(1);
        AtomicBoolean consistent = new AtomicBoolean(false);
        scenario.onActivity(host -> provider(host).listAddons((addons, error) -> {
            if (error == null) {
                BrowserExtensions.AddonInfo fixture = null;
                for (BrowserExtensions.AddonInfo addon : addons) {
                    if (ID.equals(addon.id)) { fixture = addon; break; }
                }
                consistent.set(expectedPresent
                        ? fixture != null && fixture.builtIn && fixture.enabled == expectedEnabled
                        : fixture == null);
            }
            done.countDown();
        }));
        assertTrue("Mozilla list callback timed out", done.await(10, TimeUnit.SECONDS));
        assertTrue("Bundled fixture state differs from visible action", consistent.get());
    }
    private static void capture(UiDevice device, String name) {
        File folder = InstrumentationRegistry.getInstrumentation().getTargetContext()
                .getExternalFilesDir(null);
        if (folder != null) device.takeScreenshot(new File(folder, name));
    }
    private static void openExtensions(UiDevice device) {
        click(device, By.desc("Browser options"));
        click(device, By.text("Extensions & add-ons"));
        waitFor(device, By.text("Firefox WebExtensions"));
    }
    @Test public void composeMenuInstallsListsDisablesEnablesAndUninstallsBundledOnly() throws Exception {
        UiDevice device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation());
        try (ActivityScenario<MainActivity> app = ActivityScenario.launch(MainActivity.class)) {
            openExtensions(device);
            checkFixture(app, false, false);

            click(device, By.text("Install bundled Firefox test extension"));
            waitFor(device, By.text("Install bundled extension?"));
            capture(device, "qa-firefox-install-confirm.png");
            click(device, By.text("Cancel"));
            checkFixture(app, false, false);

            openExtensions(device);
            click(device, By.text("Install bundled Firefox test extension"));
            click(device, By.text("Install"));
            waitFor(device, By.textContains("[ON] Rudy Page Marker"));
            checkFixture(app, true, true);
            capture(device, "qa-firefox-installed.png");

            click(device, By.textContains("[ON] Rudy Page Marker"));
            waitFor(device, By.text("Rudy Page Marker"));
            click(device, By.text("Disable"));
            waitFor(device, By.textContains("[OFF] Rudy Page Marker"));
            checkFixture(app, true, false);

            click(device, By.textContains("[OFF] Rudy Page Marker"));
            click(device, By.text("Enable"));
            waitFor(device, By.textContains("[ON] Rudy Page Marker"));
            checkFixture(app, true, true);
            capture(device, "qa-firefox-installed.png");

            click(device, By.textContains("[ON] Rudy Page Marker"));
            click(device, By.text("Uninstall"));
            waitFor(device, By.text("Uninstall Firefox extension?"));
            click(device, By.text("Cancel"));
            checkFixture(app, true, true);

            openExtensions(device);
            click(device, By.textContains("[ON] Rudy Page Marker"));
            click(device, By.text("Uninstall"));
            waitFor(device, By.text("Uninstall Firefox extension?"));
            click(device, By.text("Uninstall"));
            waitFor(device, By.text("Firefox WebExtensions"));
            checkFixture(app, false, false);
            assertNull(device.findObject(By.textContains("Rudy Page Marker")));
        }
    }
}