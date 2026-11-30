package io.rudycity.tvbrowser;

import org.junit.Test;
import static org.junit.Assert.*;

/** Regression: closing the active tab returns to the tab used before it. */
public final class TabClosePolicyTest {
    @Test public void closingANewTabReturnsToThePreviousActiveTab() {
        // Tabs A B C, then a new tab D opened from B: previous active is index 1.
        assertEquals(1, TabClosePolicy.targetIndex(3, 3, 1));
        assertEquals(0, TabClosePolicy.targetIndex(1, 1, 0));
    }

    @Test public void missingPreviousActiveFallsBackToTheTabInTheClosedSlot() {
        assertEquals(2, TabClosePolicy.targetIndex(2, 3, -1));
        assertEquals(2, TabClosePolicy.targetIndex(2, 3, 3));
        assertEquals(2, TabClosePolicy.targetIndex(2, 3, -5));
    }

    @Test public void closingTheLastTabSelectsThePreviousOne() {
        assertEquals(1, TabClosePolicy.targetIndex(2, 2, -1));
        assertEquals(0, TabClosePolicy.targetIndex(0, 1, -1));
    }

    @Test public void noTabsRemainingReportsNoTarget() {
        assertEquals(-1, TabClosePolicy.targetIndex(0, 0, -1));
        assertEquals(-1, TabClosePolicy.targetIndex(3, 0, 2));
    }
}
