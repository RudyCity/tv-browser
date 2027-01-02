package io.rudycity.tvbrowser.compose

import androidx.compose.animation.core.Animatable
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.rudycity.tvbrowser.BrowserGesturePolicy
import kotlinx.coroutines.launch
import kotlin.math.abs

private val REVEAL_WIDTH = 104.dp
private val CLOSE_SWIPE_THRESHOLD = 28.dp
private const val HORIZONTAL_DOMINANCE = 1.5f
private const val OVERDRAG_RESISTANCE = 0.22f
private const val MAX_OVERDRAG_RATIO = 1.30f

/** Pure math for right-slide row reveal so touch rules are unit-testable without Compose UI. */
internal object RowSwipeRevealPolicy {
    private fun isFinite(value: Float): Boolean = !value.isNaN() && !value.isInfinite()

    private fun isHorizontalDominant(dx: Float, dy: Float): Boolean =
        isFinite(dx) && isFinite(dy) && abs(dx) >= abs(dy) * HORIZONTAL_DOMINANCE

    fun shouldClaimOpen(dx: Float, dy: Float, touchSlop: Float): Boolean =
        touchSlop > 0f && dx >= touchSlop && isHorizontalDominant(dx, dy)

    fun shouldClaimClose(dx: Float, dy: Float, touchSlop: Float): Boolean =
        touchSlop > 0f && dx <= -touchSlop && isHorizontalDominant(dx, dy)

    fun dragOffset(startOffset: Float, dx: Float, maxRevealPx: Float): Float {
        if (!isFinite(startOffset) || !isFinite(dx) || !(maxRevealPx > 0f)) return 0f
        val raw = startOffset + dx
        return when {
            raw <= 0f -> 0f
            raw <= maxRevealPx -> raw
            else -> {
                val damped = maxRevealPx + (raw - maxRevealPx) * OVERDRAG_RESISTANCE
                damped.coerceAtMost(maxRevealPx * MAX_OVERDRAG_RATIO)
            }
        }
    }

    fun shouldSettleOpen(
        currentlyOpen: Boolean,
        dx: Float,
        dy: Float,
        openThresholdPx: Float,
        closeThresholdPx: Float
    ): Boolean {
        if (!isFinite(dx) || !isFinite(dy)) return currentlyOpen
        return if (!currentlyOpen) {
            dx > 0f && BrowserGesturePolicy.matches(
                BrowserGesturePolicy.Mode.REVEAL,
                dx,
                dy,
                openThresholdPx
            )
        } else {
            val shouldClose = closeThresholdPx > 0f && dx <= -closeThresholdPx && isHorizontalDominant(dx, dy)
            !shouldClose
        }
    }
}

/** Pure math for header-only downward bottom-sheet dismissal (unit-testable without Compose). */
internal object SheetDismissPolicy {
    const val DISMISS_THRESHOLD_DP = 88f
    private const val VERTICAL_DOMINANCE = 1.5f

    private fun isFinite(value: Float): Boolean = !value.isNaN() && !value.isInfinite()

    fun shouldClaimDown(dx: Float, dy: Float, touchSlop: Float): Boolean =
        touchSlop > 0f && isFinite(dx) && isFinite(dy) && dy >= touchSlop && dy >= abs(dx) * VERTICAL_DOMINANCE

    fun dragOffset(dy: Float): Float =
        if (!isFinite(dy) || dy <= 0f) 0f else dy

    fun scrimFactor(dragOffsetPx: Float, fadeDistancePx: Float): Float {
        if (!isFinite(dragOffsetPx) || !(fadeDistancePx > 0f) || dragOffsetPx <= 0f) return 1f
        return (1f - (dragOffsetPx / fadeDistancePx)).coerceIn(0.25f, 1f)
    }

    fun shouldDismiss(dx: Float, dy: Float, dismissThresholdPx: Float): Boolean =
        dy > 0f && BrowserGesturePolicy.matches(
            BrowserGesturePolicy.Mode.DISMISS,
            dx,
            dy,
            dismissThresholdPx
        )
}

/**
 * Right-slide reveals an inline confirm action behind the row without shifting list layout.
 * Swiping never deletes directly; tapping the revealed action or row close control opens
 * the explicit confirmation dialog.
 */
@Composable
internal fun GestureActionRow(
    itemKey: Any,
    actionLabel: String,
    message: String,
    onConfirm: () -> Unit,
    cornerShape: Shape = RudyCorners.tile,
    content: @Composable (() -> Unit) -> Unit
) {
    val palette = RudyTheme.palette
    val density = LocalDensity.current
    val maxRevealPx = with(density) { REVEAL_WIDTH.toPx() }
    val openThresholdPx = with(density) { BrowserGesturePolicy.THRESHOLD_DP.dp.toPx() }
    val closeThresholdPx = with(density) { CLOSE_SWIPE_THRESHOLD.toPx() }

    var revealed by remember(itemKey) { mutableStateOf(false) }
    var confirming by remember(itemKey) { mutableStateOf(false) }
    val offsetPx = remember(itemKey) { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val reducedMotion = LocalReducedMotion.current
    val currentRevealed by rememberUpdatedState(revealed)
    val settleSpec = remember(reducedMotion) { RudyMotion.defaultSpatialOrSnap<Float>(reducedMotion) }

    val requestConfirm: () -> Unit = { confirming = true }
    val closeReveal: () -> Unit = { revealed = false }

    LaunchedEffect(revealed, maxRevealPx) {
        val target = if (revealed) maxRevealPx else 0f
        if (offsetPx.targetValue != target || offsetPx.value != target) {
            offsetPx.animateTo(target, settleSpec)
        }
    }

    val progress = if (maxRevealPx > 0f) (offsetPx.value / maxRevealPx).coerceIn(0f, 1f) else 0f

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(cornerShape)
    ) {
        // Revealed danger track sits strictly behind the sliding card to avoid layout jumps.
        if (offsetPx.value > 1f) {
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(palette.dangerContainer.copy(alpha = 0.55f), cornerShape)
            ) {
                Surface(
                    color = palette.dangerContainer,
                    shape = cornerShape,
                    modifier = Modifier
                        .align(Alignment.CenterStart)
                        .width(REVEAL_WIDTH)
                        .fillMaxHeight()
                        .heightIn(min = RudyDimensions.touchTarget)
                        .graphicsLayer {
                            alpha = (0.35f + 0.65f * progress).coerceIn(0f, 1f)
                            val scale = 0.92f + 0.08f * progress
                            scaleX = scale
                            scaleY = scale
                        }
                        .clip(cornerShape)
                        .then(
                            if (revealed) {
                                Modifier
                                    .clickable(onClick = requestConfirm)
                                    .semantics { contentDescription = actionLabel }
                            } else {
                                Modifier
                            }
                        )
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxHeight()
                            .padding(horizontal = RudySpacing.sm, vertical = RudySpacing.xs),
                        verticalArrangement = Arrangement.spacedBy(2.dp, Alignment.CenterVertically),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        RudyIcons.Trash(size = 18.dp, tint = palette.onDangerContainer)
                        Text(
                            text = actionLabel,
                            style = RudyEmphasizedTypography.labelMedium,
                            color = palette.onDangerContainer,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .pointerInput(itemKey, maxRevealPx, openThresholdPx, closeThresholdPx) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                        if (down.type != PointerType.Touch) return@awaitEachGesture
                        val startRevealed = currentRevealed
                        val startOffset = if (startRevealed) maxRevealPx else 0f
                        var claimed = false
                        while (true) {
                            val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                            if (event.changes.count { it.pressed } > 1) {
                                if (claimed) {
                                    scope.launch { offsetPx.animateTo(startOffset, settleSpec) }
                                }
                                return@awaitEachGesture
                            }
                            val change = event.changes.firstOrNull { it.id == down.id } ?: run {
                                if (claimed) {
                                    scope.launch { offsetPx.animateTo(startOffset, settleSpec) }
                                }
                                return@awaitEachGesture
                            }
                            if (change.isConsumed && !claimed) {
                                return@awaitEachGesture
                            }
                            val dx = change.position.x - down.position.x
                            val dy = change.position.y - down.position.y
                            if (!change.pressed) {
                                if (claimed) {
                                    change.consume()
                                    val nextRevealed = RowSwipeRevealPolicy.shouldSettleOpen(
                                        currentlyOpen = startRevealed,
                                        dx = dx,
                                        dy = dy,
                                        openThresholdPx = openThresholdPx,
                                        closeThresholdPx = closeThresholdPx
                                    )
                                    if (revealed != nextRevealed) {
                                        if (nextRevealed) {
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        }
                                        revealed = nextRevealed
                                    } else {
                                        scope.launch {
                                            offsetPx.animateTo(if (nextRevealed) maxRevealPx else 0f, settleSpec)
                                        }
                                    }
                                }
                                return@awaitEachGesture
                            }
                            if (!claimed && maxOf(abs(dx), abs(dy)) >= viewConfiguration.touchSlop) {
                                val canClaim = if (!startRevealed) {
                                    RowSwipeRevealPolicy.shouldClaimOpen(dx, dy, viewConfiguration.touchSlop)
                                } else {
                                    RowSwipeRevealPolicy.shouldClaimClose(dx, dy, viewConfiguration.touchSlop)
                                }
                                if (!canClaim) return@awaitEachGesture
                                claimed = true
                            }
                            if (claimed) {
                                change.consume()
                                val target = RowSwipeRevealPolicy.dragOffset(startOffset, dx, maxRevealPx)
                                scope.launch { offsetPx.snapTo(target) }
                            }
                        }
                    }
                }
                .graphicsLayer { translationX = offsetPx.value }
        ) {
            content(requestConfirm)
            // When revealed, tapping the displaced card cancels the swipe instead of opening the item.
            if (revealed) {
                Box(
                    modifier = Modifier
                        .matchParentSize()
                        .clickable(
                            interactionSource = remember { MutableInteractionSource() },
                            indication = null,
                            onClick = closeReveal
                        )
                )
            }
        }
    }

    if (confirming) {
        AlertDialog(
            onDismissRequest = { confirming = false },
            title = { Text(actionLabel) },
            text = { Text(message) },
            confirmButton = {
                TextButton(
                    onClick = {
                        if (confirming) {
                            confirming = false
                            revealed = false
                            onConfirm()
                        }
                    },
                    modifier = Modifier.heightIn(min = RudyDimensions.touchTarget)
                ) {
                    Text(actionLabel, color = palette.danger, style = RudyEmphasizedTypography.labelLarge)
                }
            },
            dismissButton = {
                TextButton(
                    onClick = { confirming = false },
                    modifier = Modifier.heightIn(min = RudyDimensions.touchTarget)
                ) {
                    Text(stringResource(R.string.rui_gesture_cancel), color = palette.muted)
                }
            }
        )
    }
}

/** Header-only downward drag; no global dialog pointer interception. */
@Composable
internal fun Modifier.dismissOnHeaderSwipe(enabled: Boolean, onDismiss: () -> Unit): Modifier {
    return if (enabled) browserOwnedSwipe(BrowserGesturePolicy.Mode.DISMISS, Unit, onDismiss)
    else this
}

/** Direction locks only after touch slop. A competing gesture or second pointer cancels. */
@Composable
private fun Modifier.browserOwnedSwipe(
    mode: BrowserGesturePolicy.Mode,
    itemKey: Any,
    onCommit: () -> Unit
): Modifier {
    val currentCommit by rememberUpdatedState(onCommit)
    return pointerInput(mode, itemKey) {
        val threshold = BrowserGesturePolicy.THRESHOLD_DP.dp.toPx()
        awaitEachGesture {
            val down = awaitFirstDown(requireUnconsumed = false)
            if (down.type != PointerType.Touch) return@awaitEachGesture
            var claimed = false
            while (true) {
                val event = awaitPointerEvent()
                if (event.changes.count { it.pressed } > 1) return@awaitEachGesture
                val change = event.changes.firstOrNull { it.id == down.id } ?: return@awaitEachGesture
                if (change.isConsumed) return@awaitEachGesture
                val dx = change.position.x - down.position.x
                val dy = change.position.y - down.position.y
                if (!change.pressed) {
                    if (claimed) {
                        change.consume()
                        if (BrowserGesturePolicy.matches(mode, dx, dy, threshold)) currentCommit()
                    }
                    return@awaitEachGesture
                }
                if (!claimed && maxOf(abs(dx), abs(dy)) >= viewConfiguration.touchSlop) {
                    if (!BrowserGesturePolicy.matches(mode, dx, dy, viewConfiguration.touchSlop))
                        return@awaitEachGesture
                    claimed = true
                }
                if (claimed) change.consume()
            }
        }
    }
}
