package io.rudycity.tvbrowser.compose

import org.junit.Assert.*
import org.junit.Test

class ChromeHeaderLayoutTest {
    @Test fun compactPortraitKeepsOnlyEssentialToolbarActions() {
        for (width in listOf(320, 360, 390, 419)) {
            val layout = ChromeHeaderLayout.forViewport(width, 800)
            assertTrue(layout.compact)
            assertFalse(layout.showForward)
            assertFalse(layout.showReload)
            assertFalse(layout.showHome)
            assertFalse(layout.showTabStrip)
        }
    }

    @Test fun shortLandscapePreservesWebViewportAndTabManager() {
        val layout = ChromeHeaderLayout.forViewport(740, 350)
        assertTrue(layout.showForward)
        assertTrue(layout.showReload)
        assertTrue(layout.showHome)
        assertFalse(layout.showTabStrip)
    }

    @Test fun tabletUsesTabStripWithoutHidingNavigation() {
        val layout = ChromeHeaderLayout.forViewport(840, 640)
        assertTrue(layout.showForward && layout.showReload && layout.showHome && layout.showTabStrip)
    }
}
