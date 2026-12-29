package io.rudycity.tvbrowser;

import org.junit.Test;
import java.util.concurrent.atomic.AtomicInteger;
import static org.junit.Assert.*;

public class FullscreenSessionTest {
    @Test public void exitClearsBeforeCallbackAndNotifiesExactlyOnce() {
        FullscreenSession<String> session = new FullscreenSession<>();
        AtomicInteger calls = new AtomicInteger();
        assertTrue(session.begin("video", () -> {
            assertFalse(session.active());
            assertNull(session.take());
            calls.incrementAndGet();
        }));
        assertTrue(session.active());
        FullscreenSession.Entry<String> closing = session.take();
        assertEquals("video", closing.view);
        closing.finish();
        closing.finish();
        assertEquals(1, calls.get());
    }

    @Test public void duplicateRequestRejectedWithoutReplacingOwner() {
        FullscreenSession<String> session = new FullscreenSession<>();
        AtomicInteger original = new AtomicInteger(), rejected = new AtomicInteger();
        assertTrue(session.begin("first", original::incrementAndGet));
        assertFalse(session.begin("second", rejected::incrementAndGet));
        assertEquals(1, rejected.get());
        assertEquals(0, original.get());
        FullscreenSession.Entry<String> closing = session.take();
        assertEquals("first", closing.view);
        closing.finish();
        assertEquals(1, original.get());
    }

    @Test public void newSessionCanEnterAfterExitAndEmptyExitIsSafe() {
        FullscreenSession<String> session = new FullscreenSession<>();
        assertNull(session.take());
        assertTrue(session.begin("one", null));
        session.take().finish();
        assertTrue(session.begin("two", null));
        assertEquals("two", session.take().view);
        assertFalse(session.active());
    }
}
