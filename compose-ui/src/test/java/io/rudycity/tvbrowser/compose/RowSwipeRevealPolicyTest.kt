package io.rudycity.tvbrowser.compose

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class RowSwipeRevealPolicyTest {

    @Test
    fun claimOpenRequiresRightHorizontalSwipeBeyondSlop() {
        assertTrue(RowSwipeRevealPolicy.shouldClaimOpen(dx = 24f, dy = 4f, touchSlop = 16f))
        assertFalse(RowSwipeRevealPolicy.shouldClaimOpen(dx = 15f, dy = 0f, touchSlop = 16f))
        assertFalse(RowSwipeRevealPolicy.shouldClaimOpen(dx = -24f, dy = 0f, touchSlop = 16f))
        assertFalse(RowSwipeRevealPolicy.shouldClaimOpen(dx = 24f, dy = 20f, touchSlop = 16f))
        assertFalse(RowSwipeRevealPolicy.shouldClaimOpen(dx = 4f, dy = 32f, touchSlop = 16f))
        assertFalse(RowSwipeRevealPolicy.shouldClaimOpen(dx = Float.NaN, dy = 0f, touchSlop = 16f))
    }

    @Test
    fun claimCloseRequiresLeftHorizontalSwipeBeyondSlop() {
        assertTrue(RowSwipeRevealPolicy.shouldClaimClose(dx = -24f, dy = 4f, touchSlop = 16f))
        assertFalse(RowSwipeRevealPolicy.shouldClaimClose(dx = -15f, dy = 0f, touchSlop = 16f))
        assertFalse(RowSwipeRevealPolicy.shouldClaimClose(dx = 24f, dy = 0f, touchSlop = 16f))
        assertFalse(RowSwipeRevealPolicy.shouldClaimClose(dx = -24f, dy = 20f, touchSlop = 16f))
    }

    @Test
    fun dragOffsetClampsLeftAndAppliesRubberBandPastRevealWidth() {
        val maxReveal = 104f
        assertEquals(0f, RowSwipeRevealPolicy.dragOffset(0f, -40f, maxReveal), 0.001f)
        assertEquals(64f, RowSwipeRevealPolicy.dragOffset(0f, 64f, maxReveal), 0.001f)
        assertEquals(maxReveal, RowSwipeRevealPolicy.dragOffset(0f, maxReveal, maxReveal), 0.001f)
        val overdrag = RowSwipeRevealPolicy.dragOffset(0f, 154f, maxReveal)
        assertTrue(overdrag > maxReveal)
        assertEquals(maxReveal + 50f * 0.22f, overdrag, 0.001f)
        assertEquals(maxReveal * 1.30f, RowSwipeRevealPolicy.dragOffset(0f, 999f, maxReveal), 0.001f)
        assertEquals(60f, RowSwipeRevealPolicy.dragOffset(maxReveal, -44f, maxReveal), 0.001f)
        assertEquals(0f, RowSwipeRevealPolicy.dragOffset(maxReveal, -200f, maxReveal), 0.001f)
        assertEquals(0f, RowSwipeRevealPolicy.dragOffset(0f, Float.POSITIVE_INFINITY, maxReveal), 0.001f)
        assertEquals(0f, RowSwipeRevealPolicy.dragOffset(0f, 50f, 0f), 0.001f)
    }

    @Test
    fun settleOpenRequiresRightSwipePastThresholdAndSupportsLeftDismiss() {
        assertTrue(RowSwipeRevealPolicy.shouldSettleOpen(false, dx = 70f, dy = 4f, openThresholdPx = 64f, closeThresholdPx = 28f))
        assertFalse(RowSwipeRevealPolicy.shouldSettleOpen(false, dx = -70f, dy = 4f, openThresholdPx = 64f, closeThresholdPx = 28f))
        assertFalse(RowSwipeRevealPolicy.shouldSettleOpen(false, dx = 40f, dy = 0f, openThresholdPx = 64f, closeThresholdPx = 28f))
        assertFalse(RowSwipeRevealPolicy.shouldSettleOpen(false, dx = 80f, dy = 70f, openThresholdPx = 64f, closeThresholdPx = 28f))
        assertFalse(RowSwipeRevealPolicy.shouldSettleOpen(true, dx = -30f, dy = 4f, openThresholdPx = 64f, closeThresholdPx = 28f))
        assertTrue(RowSwipeRevealPolicy.shouldSettleOpen(true, dx = -16f, dy = 0f, openThresholdPx = 64f, closeThresholdPx = 28f))
        assertTrue(RowSwipeRevealPolicy.shouldSettleOpen(true, dx = -40f, dy = 40f, openThresholdPx = 64f, closeThresholdPx = 28f))
        assertTrue(RowSwipeRevealPolicy.shouldSettleOpen(true, dx = 40f, dy = 0f, openThresholdPx = 64f, closeThresholdPx = 28f))
    }

    @Test
    fun settleOpenPreservesStateOnInvalidCoordinates() {
        assertFalse(RowSwipeRevealPolicy.shouldSettleOpen(false, Float.NaN, 0f, 64f, 28f))
        assertTrue(RowSwipeRevealPolicy.shouldSettleOpen(true, Float.NaN, 0f, 64f, 28f))
        assertFalse(RowSwipeRevealPolicy.shouldSettleOpen(false, 80f, Float.POSITIVE_INFINITY, 64f, 28f))
    }

    @Test
    fun sheetDismissPolicyRequiresDownwardVerticalDragAndFadesScrim() {
        assertTrue(SheetDismissPolicy.shouldClaimDown(dx = 4f, dy = 24f, touchSlop = 16f))
        assertFalse(SheetDismissPolicy.shouldClaimDown(dx = 4f, dy = -24f, touchSlop = 16f))
        assertFalse(SheetDismissPolicy.shouldClaimDown(dx = 24f, dy = 24f, touchSlop = 16f))
        assertFalse(SheetDismissPolicy.shouldClaimDown(dx = 0f, dy = 10f, touchSlop = 16f))
        assertFalse(SheetDismissPolicy.shouldClaimDown(dx = Float.NaN, dy = 40f, touchSlop = 16f))

        assertEquals(0f, SheetDismissPolicy.dragOffset(-50f), 0.001f)
        assertEquals(120f, SheetDismissPolicy.dragOffset(120f), 0.001f)
        assertEquals(0f, SheetDismissPolicy.dragOffset(Float.POSITIVE_INFINITY), 0.001f)

        assertEquals(1f, SheetDismissPolicy.scrimFactor(0f, 260f), 0.001f)
        assertEquals(0.5f, SheetDismissPolicy.scrimFactor(130f, 260f), 0.001f)
        assertEquals(0.25f, SheetDismissPolicy.scrimFactor(500f, 260f), 0.001f)

        assertTrue(SheetDismissPolicy.shouldDismiss(dx = 6f, dy = 96f, dismissThresholdPx = 88f))
        assertFalse(SheetDismissPolicy.shouldDismiss(dx = 6f, dy = 60f, dismissThresholdPx = 88f))
        assertFalse(SheetDismissPolicy.shouldDismiss(dx = 80f, dy = 96f, dismissThresholdPx = 88f))
        assertFalse(SheetDismissPolicy.shouldDismiss(dx = 0f, dy = -96f, dismissThresholdPx = 88f))
    }
}
