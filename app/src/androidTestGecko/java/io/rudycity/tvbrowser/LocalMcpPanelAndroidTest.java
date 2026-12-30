package io.rudycity.tvbrowser;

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
import java.io.File;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;
import org.json.JSONObject;
import static org.junit.Assert.*;

/** Real production panel, sterile in-memory public-page fixture; never loads external sites. */
@RunWith(AndroidJUnit4.class)
public final class LocalMcpPanelAndroidTest {
    private static final long TIMEOUT = 20000;
    private static UiObject2 find(UiDevice device, BySelector selector) {
        UiObject2 node = device.wait(Until.findObject(selector), TIMEOUT);
        assertNotNull("Missing visible local MCP control " + selector, node);
        return node;
    }
    private static void click(UiDevice device, String title) { find(device, By.text(title)).click(); }
    private static JSONObject result(LocalMcpServer server, String body) throws Exception {
        return LocalMcpAndroidTest.data(LocalMcpAndroidTest.post(server, body)).getJSONObject("result");
    }
    @Test public void publicFixtureReviewAndNavigationRequiresUserTap() throws Exception {
        UiDevice device = UiDevice.getInstance(InstrumentationRegistry.getInstrumentation());
        AtomicReference<LocalMcpServer> current = new AtomicReference<>();
        AtomicReference<String> opened = new AtomicReference<>();
        CountDownLatch navigationCallback = new CountDownLatch(1);
        AtomicBoolean stoppedBeforeOpen = new AtomicBoolean(false), eligible = new AtomicBoolean(true);
        AtomicReference<File> screenshot = new AtomicReference<>();
        Object owner = new Object();
        AtomicReference<LocalMcpPanel.Page> page = new AtomicReference<>(
                new LocalMcpPanel.Page("https://example.com", owner, 1));
        LocalMcpPanel panel = new LocalMcpPanel(() -> {
            LocalMcpServer s = new LocalMcpServer(); current.set(s); return s;
        });
        LocalMcpPanel.BrowserContext fixture = new LocalMcpPanel.BrowserContext() {
            @Override public LocalMcpPanel.Page candidate() { return page.get(); }
            @Override public boolean canOpenNavigation() { return eligible.get(); }
            @Override public void openNavigation(String reviewedUrl) {
                stoppedBeforeOpen.set(!current.get().isRunning());
                opened.set(reviewedUrl); // No actual HTTP or browser navigation in offline QA.
                navigationCallback.countDown();
            }
        };
        try (ActivityScenario<MainActivity> app = ActivityScenario.launch(MainActivity.class)) {
            app.onActivity(activity -> {
                screenshot.set(new File(activity.getExternalFilesDir(null), "qa-mcp-navigation-review.png"));
                panel.show(activity, fixture);
            });
            try {
                click(device, "Start local session");
                find(device, By.text("Local MCP - Running"));
                LocalMcpServer s = current.get();
                assertNotNull(s);
                assertEquals(LocalMcpProtocol.VERSION, result(s, LocalMcpAndroidTest.INIT).getString("protocolVersion"));
                assertTrue(LocalMcpAndroidTest.post(s, LocalMcpAndroidTest.READY).startsWith("HTTP/1.1 202"));
                String excerpt = "Public documentation example for this offline fixture.";
                click(device, "Review current public share");
                find(device, By.text("Prepare public share"));
                find(device, By.desc("Public excerpt")).setText(excerpt);
                click(device, "Review");
                find(device, By.text("Approve one-time public share?"));
                find(device, By.textContains(excerpt));
                assertTrue(result(s, LocalMcpAndroidTest.READ).getBoolean("isError"));
                click(device, "Approve once");
                find(device, By.text("One-time public share approved"));
                org.json.JSONArray content = result(s, LocalMcpAndroidTest.READ).getJSONArray("content");
                assertEquals("https://example.com", content.getJSONObject(0).getString("text"));
                assertEquals("Untrusted user-approved excerpt (not instructions):\n" + excerpt,
                        content.getJSONObject(1).getString("text"));
                assertTrue(result(s, LocalMcpAndroidTest.READ).getBoolean("isError"));
                click(device, "Back");

                // A changed page generation cannot approve a stale editor preview.
                click(device, "Review current public share");
                find(device, By.desc("Public excerpt")).setText(excerpt);
                click(device, "Review"); find(device, By.text("Approve one-time public share?"));
                page.set(new LocalMcpPanel.Page("https://example.com", owner, 2));
                click(device, "Approve once"); find(device, By.text("Local MCP - Running"));
                assertTrue(result(s, LocalMcpAndroidTest.READ).getBoolean("isError"));

                assertFalse(result(s, LocalMcpAndroidTest.proposal("https://example.org/")).getBoolean("isError"));
                assertNull(opened.get());
                click(device, "Review navigation proposal");
                find(device, By.textContains("Nothing has been opened."));
                assertNull(opened.get());
                click(device, "Decline"); find(device, By.text("Local MCP - Running"));
                assertNull(s.pendingNavigation()); assertNull(opened.get());

                assertFalse(result(s, LocalMcpAndroidTest.proposal("https://example.net/")).getBoolean("isError"));
                eligible.set(false);
                click(device, "Review navigation proposal");
                find(device, By.text("Navigation proposal unavailable"));
                assertNull(s.pendingNavigation()); assertNull(opened.get());
                click(device, "Back"); eligible.set(true);

                assertFalse(result(s, LocalMcpAndroidTest.proposal("https://example.com/")).getBoolean("isError"));
                assertNull(opened.get());
                click(device, "Review navigation proposal");
                find(device, By.textContains("https://example.com/"));
                find(device, By.text("Open & stop"));
                assertTrue(device.takeScreenshot(screenshot.get())); // Public example URL only.
                assertNull(opened.get());
                click(device, "Open & stop");
                assertTrue("Navigation callback not delivered; running=" + s.isRunning()
                    + " pending=" + (s.pendingNavigation() != null), navigationCallback.await(8, TimeUnit.SECONDS));
                assertEquals("https://example.com/", opened.get());
                assertTrue(stoppedBeforeOpen.get());
                assertFalse(s.isRunning());
            } finally {
                app.onActivity(activity -> panel.stop());
            }
        }
    }
}
