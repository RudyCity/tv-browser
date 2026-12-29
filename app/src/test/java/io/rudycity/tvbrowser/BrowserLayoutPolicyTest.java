package io.rudycity.tvbrowser;

import org.junit.Test;
import static org.junit.Assert.*;

public final class BrowserLayoutPolicyTest {
    @Test public void phonesHaveOneRowAndNoFooter() {
        for (int width : new int[] {320, 360, 390, 480, 599}) {
            int mode = BrowserLayoutPolicy.toolbarMode(width, false);
            assertEquals(BrowserLayoutPolicy.MOBILE, mode);
            assertFalse(BrowserLayoutPolicy.hasSecondRow(mode));
            assertFalse(BrowserLayoutPolicy.hasStatusFooter(mode));
        }
    }

    @Test public void tabletsUseOneRowWithAdditionalActions() {
        for (int width : new int[] {600, 768, 839, 840, 1280}) {
            int mode = BrowserLayoutPolicy.toolbarMode(width, false);
            assertEquals(BrowserLayoutPolicy.TABLET, mode);
            assertFalse(BrowserLayoutPolicy.hasSecondRow(mode));
            assertFalse(BrowserLayoutPolicy.hasStatusFooter(mode));
        }
    }

    @Test public void tvPreservesLargeRemoteFocusAndCompactTwoRows() {
        for (int width : new int[] {320, 600, 768, 839}) {
            int mode = BrowserLayoutPolicy.toolbarMode(width, true);
            assertEquals(BrowserLayoutPolicy.TV_COMPACT, mode);
            assertTrue(BrowserLayoutPolicy.hasSecondRow(mode));
            assertTrue(BrowserLayoutPolicy.hasStatusFooter(mode));
        }
        assertEquals(BrowserLayoutPolicy.TV_WIDE, BrowserLayoutPolicy.toolbarMode(840, true));
        assertFalse(BrowserLayoutPolicy.hasSecondRow(BrowserLayoutPolicy.TV_WIDE));
        assertTrue(BrowserLayoutPolicy.hasStatusFooter(BrowserLayoutPolicy.TV_WIDE));
    }

    @Test public void touchPhonesAndTabletsAreNotTreatedAsTv() {
        assertFalse(BrowserLayoutPolicy.isTelevision(false, false, false, true));
        assertTrue(BrowserLayoutPolicy.isTelevision(true, false, false, true));
        assertTrue(BrowserLayoutPolicy.isTelevision(false, true, false, true));
        assertTrue(BrowserLayoutPolicy.isTelevision(false, false, true, true));
        assertTrue(BrowserLayoutPolicy.isTelevision(false, false, false, false));
    }

    @Test public void responsiveTabGridPreservesUsableCardWidths() {
        assertEquals(2, BrowserLayoutPolicy.tabGridColumns(320));
        assertEquals(2, BrowserLayoutPolicy.tabGridColumns(390));
        assertEquals(3, BrowserLayoutPolicy.tabGridColumns(600));
        assertEquals(3, BrowserLayoutPolicy.tabGridColumns(768));
        assertEquals(3, BrowserLayoutPolicy.tabGridColumns(1280));
    }

    @Test public void oldCompactHelperOnlyRepresentsTvThreshold() {
        assertTrue(BrowserLayoutPolicy.isCompact(320));
        assertTrue(BrowserLayoutPolicy.isCompact(839));
        assertFalse(BrowserLayoutPolicy.isCompact(840));
    }

    @Test public void tvRowsFitAndAllCriticalActionsRemainReachable() {
        for (int width : new int[] {240, 299, 300, 320, 360, 399, 400, 600, 839, 840, 1280}) {
            java.util.Set<BrowserLayoutPolicy.Control> visible = new java.util.HashSet<>();
            BrowserLayoutPolicy.Control[] primary = BrowserLayoutPolicy.tvPrimaryControls(width);
            BrowserLayoutPolicy.Control[] secondary = BrowserLayoutPolicy.tvSecondaryControls(width);
            int target = BrowserLayoutPolicy.tvControlSize(width);
            for (BrowserLayoutPolicy.Control role : primary) assertTrue("duplicate " + role, visible.add(role));
            for (BrowserLayoutPolicy.Control role : secondary) assertTrue("duplicate " + role, visible.add(role));
            assertTrue(target >= 48);
            // 4dp per fixed control, 12dp toolbar edge margins, weighted address in first row.
            assertTrue("address width " + width, width - 12 - (primary.length - 1) * (target + 4) >= 64);
            assertTrue("secondary overflow " + width, secondary.length * (target + 4) + 12 <= width);
            for (BrowserLayoutPolicy.Control critical : new BrowserLayoutPolicy.Control[]{
                    BrowserLayoutPolicy.Control.BACK, BrowserLayoutPolicy.Control.FORWARD,
                    BrowserLayoutPolicy.Control.ADDRESS, BrowserLayoutPolicy.Control.GO,
                    BrowserLayoutPolicy.Control.TABS, BrowserLayoutPolicy.Control.MENU,
                    BrowserLayoutPolicy.Control.POINTER, BrowserLayoutPolicy.Control.HOME}) {
                assertTrue("missing " + critical, visible.contains(critical));
            }
            if (width >= 400) {
                assertTrue(visible.contains(BrowserLayoutPolicy.Control.RELOAD));
                assertTrue(visible.contains(BrowserLayoutPolicy.Control.BOOKMARK));
                assertTrue(visible.contains(BrowserLayoutPolicy.Control.EXTENSIONS));
            }
            assertEquals(width < 840, secondary.length > 0);
        }
    }

}
