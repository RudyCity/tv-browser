package io.rudycity.tvbrowser;

import org.junit.Test;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class BrowserDialogGesturesTest {
    @Test
    public void matchesRightRevealRejectsLeftVerticalAndDiagonalDrags() {
        assertTrue(BrowserDialogGestures.matchesRightReveal(70f, 4f, 64f));
        assertFalse(BrowserDialogGestures.matchesRightReveal(-70f, 4f, 64f));
        assertFalse(BrowserDialogGestures.matchesRightReveal(40f, 0f, 64f));
        assertFalse(BrowserDialogGestures.matchesRightReveal(80f, 70f, 64f));
        assertFalse(BrowserDialogGestures.matchesRightReveal(4f, 80f, 64f));
        assertFalse(BrowserDialogGestures.matchesRightReveal(Float.NaN, 0f, 64f));
    }

    @Test
    public void dragTranslationClampsLeftAndDampsOverdrag() {
        float maxReveal = 104f;
        assertEquals(0f, BrowserDialogGestures.dragTranslation(-20f, maxReveal), 0.001f);
        assertEquals(64f, BrowserDialogGestures.dragTranslation(64f, maxReveal), 0.001f);
        assertEquals(maxReveal + 50f * 0.22f, BrowserDialogGestures.dragTranslation(154f, maxReveal), 0.001f);
        assertEquals(maxReveal * 1.30f, BrowserDialogGestures.dragTranslation(999f, maxReveal), 0.001f);
        assertEquals(0f, BrowserDialogGestures.dragTranslation(Float.POSITIVE_INFINITY, maxReveal), 0.001f);
        assertEquals(0f, BrowserDialogGestures.dragTranslation(40f, 0f), 0.001f);
    }
}
