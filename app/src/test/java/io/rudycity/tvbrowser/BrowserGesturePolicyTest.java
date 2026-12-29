package io.rudycity.tvbrowser;
import org.junit.Test;
import static org.junit.Assert.*;
import static io.rudycity.tvbrowser.BrowserGesturePolicy.Mode.*;

public class BrowserGesturePolicyTest {
    @Test public void inwardDirectionThresholdAndAxisRequired() {
        assertTrue(BrowserGesturePolicy.matches(BACK, 64, 8, 64));
        assertTrue(BrowserGesturePolicy.matches(FORWARD, -64, 8, 64));
        assertFalse(BrowserGesturePolicy.matches(BACK, -100, 0, 64));
        assertFalse(BrowserGesturePolicy.matches(FORWARD, 100, 0, 64));
        assertFalse(BrowserGesturePolicy.matches(BACK, 63, 0, 64));
        assertFalse(BrowserGesturePolicy.matches(BACK, 90, 80, 64));
        assertFalse(BrowserGesturePolicy.matches(BACK, 12, 100, 64));
    }
    @Test public void dismissOnlyDownRevealOnlyHorizontal() {
        assertTrue(BrowserGesturePolicy.matches(DISMISS, 3, 80, 64));
        assertFalse(BrowserGesturePolicy.matches(DISMISS, 3, -80, 64));
        assertFalse(BrowserGesturePolicy.matches(DISMISS, 70, 80, 64));
        assertTrue(BrowserGesturePolicy.matches(REVEAL, -70, 2, 64));
        assertTrue(BrowserGesturePolicy.matches(REVEAL, 70, 2, 64));
        assertFalse(BrowserGesturePolicy.matches(REVEAL, 60, 80, 64));
    }
    @Test public void cancellationAndDuplicateCompletionCannotNavigate() {
        BrowserGesturePolicy.Session s = new BrowserGesturePolicy.Session(BACK, 64);
        s.begin(false); assertFalse(s.finish(99, 0));
        s.begin(true); s.cancel(); assertFalse(s.finish(99, 0));
        s.begin(true); assertTrue(s.finish(99, 0)); assertFalse(s.finish(99, 0));
        s.begin(true); assertFalse(s.finish(20, 0)); assertFalse(s.finish(100, 0));
    }
    @Test public void invalidCoordinatesNeverCommit() {
        assertFalse(BrowserGesturePolicy.matches(BACK, Float.NaN, 0, 64));
        assertFalse(BrowserGesturePolicy.matches(BACK, Float.POSITIVE_INFINITY, 0, 64));
        assertFalse(BrowserGesturePolicy.matches(BACK, 100, 0, 0));
    }
}
