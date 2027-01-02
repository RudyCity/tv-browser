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
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerType
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Adaptive M3E bottom sheet container for Rudy Browser.
 * Uses surfaceContainerHigh tonal elevation, 28dp top corners, semantic scrim,
 * IME + navigation bar insets, 48dp controls, centered max width on tablets,
 * and header-only spring-driven swipe-down dismissal (never intercepts body scroll).
 */
@Composable
internal fun RudyBottomSheet(
    title: String,
    subtitle: String? = null,
    icon: (@Composable () -> Unit)? = null,
    badgeText: String? = null,
    onDismiss: () -> Unit,
    swipeDismissEnabled: Boolean = false,
    footer: (@Composable () -> Unit)? = null,
    content: @Composable ColumnScope.() -> Unit
) {
    val palette = RudyTheme.palette
    val density = LocalDensity.current
    val dismissThresholdPx = with(density) { SheetDismissPolicy.DISMISS_THRESHOLD_DP.dp.toPx() }
    val scrimFadeDistancePx = with(density) { 260.dp.toPx() }
    val sheetOffsetPx = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()
    val haptic = LocalHapticFeedback.current
    val reducedMotion = LocalReducedMotion.current
    val settleSpec = remember(reducedMotion) { RudyMotion.defaultSpatialOrSnap<Float>(reducedMotion) }
    val currentOnDismiss by rememberUpdatedState(onDismiss)

    val scrimFactor = SheetDismissPolicy.scrimFactor(sheetOffsetPx.value, scrimFadeDistancePx)

    val headerDragModifier = if (swipeDismissEnabled) {
        Modifier.pointerInput(dismissThresholdPx) {
            awaitEachGesture {
                val down = awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                if (down.type != PointerType.Touch) return@awaitEachGesture
                val startScreenY = down.position.y + sheetOffsetPx.value
                val startOffset = sheetOffsetPx.value
                var claimed = false
                while (true) {
                    val event = awaitPointerEvent(pass = PointerEventPass.Initial)
                    if (event.changes.count { it.pressed } > 1) {
                        if (claimed) {
                            scope.launch { sheetOffsetPx.animateTo(0f, settleSpec) }
                        }
                        return@awaitEachGesture
                    }
                    val change = event.changes.firstOrNull { it.id == down.id } ?: run {
                        if (claimed) {
                            scope.launch { sheetOffsetPx.animateTo(0f, settleSpec) }
                        }
                        return@awaitEachGesture
                    }
                    if (change.isConsumed && !claimed) return@awaitEachGesture
                    val dx = change.position.x - down.position.x
                    val dy = (change.position.y + sheetOffsetPx.value) - startScreenY
                    if (!change.pressed) {
                        if (claimed) {
                            change.consume()
                            if (SheetDismissPolicy.shouldDismiss(dx, dy, dismissThresholdPx)) {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                // Invoke dismiss first so draft-guard dialogs keep the sheet anchored if kept open.
                                currentOnDismiss()
                            }
                            scope.launch { sheetOffsetPx.animateTo(0f, settleSpec) }
                        }
                        return@awaitEachGesture
                    }
                    if (!claimed && maxOf(abs(dx), abs(dy)) >= viewConfiguration.touchSlop) {
                        if (!SheetDismissPolicy.shouldClaimDown(dx, dy, viewConfiguration.touchSlop)) {
                            return@awaitEachGesture
                        }
                        claimed = true
                    }
                    if (claimed) {
                        change.consume()
                        val target = SheetDismissPolicy.dragOffset(startOffset + dy)
                        scope.launch { sheetOffsetPx.snapTo(target) }
                    }
                }
            }
        }
    } else {
        Modifier
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(palette.scrim.copy(alpha = palette.scrim.alpha * scrimFactor))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                ),
            contentAlignment = Alignment.BottomCenter
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = RudyDimensions.sheetMaxWidth)
                    .fillMaxHeight(0.88f)
                    .graphicsLayer { translationY = sheetOffsetPx.value }
                    .clickable(
                        interactionSource = remember { MutableInteractionSource() },
                        indication = null,
                        onClick = {}
                    ),
                shape = RudyCorners.sheet,
                color = palette.surfaceContainerHigh,
                tonalElevation = 3.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = RudySpacing.lg)
                        .padding(top = RudySpacing.sm, bottom = RudySpacing.md)
                ) {
                    // Header-only drag region (handle pill + title row) stays in stationary space.
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .then(headerDragModifier)
                    ) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(if (swipeDismissEnabled) 32.dp else 20.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Box(
                                Modifier
                                    .width(36.dp)
                                    .height(4.dp)
                                    .clip(CircleShape)
                                    .background(palette.muted.copy(alpha = 0.45f))
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                modifier = Modifier
                                    .weight(1f)
                                    .padding(end = RudySpacing.md),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(RudySpacing.md)
                            ) {
                                if (icon != null) {
                                    Box(
                                        modifier = Modifier
                                            .size(40.dp)
                                            .clip(RudyCorners.control)
                                            .background(palette.primaryContainer),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        icon()
                                    }
                                }
                                Column {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(RudySpacing.sm)
                                    ) {
                                        Text(
                                            text = title,
                                            style = RudyEmphasizedTypography.titleLarge,
                                            color = palette.foreground,
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis,
                                            modifier = Modifier.weight(1f, fill = false)
                                        )
                                        if (badgeText != null) {
                                            Box(
                                                modifier = Modifier
                                                    .background(palette.secondaryContainer, RudyCorners.badge)
                                                    .padding(horizontal = 8.dp, vertical = 2.dp)
                                            ) {
                                                Text(
                                                    text = badgeText,
                                                    style = RudyEmphasizedTypography.labelMedium,
                                                    color = palette.onSecondaryContainer,
                                                    maxLines = 1
                                                )
                                            }
                                        }
                                    }
                                    if (subtitle != null) {
                                        Text(
                                            text = subtitle,
                                            style = RudyTypography.bodySmall,
                                            color = palette.muted,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }

                            Box(
                                modifier = Modifier
                                    .size(RudyDimensions.touchTarget)
                                    .clip(CircleShape)
                                    .background(palette.surfaceContainerHighest)
                                    .clickable(role = Role.Button, onClick = onDismiss)
                                    .semantics { contentDescription = "Close $title" },
                                contentAlignment = Alignment.Center
                            ) {
                                RudyIcons.Clear(size = 16.dp, tint = palette.foreground)
                            }
                        }

                        Spacer(modifier = Modifier.height(RudySpacing.md))
                    }

                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(RudyDimensions.hairline)
                            .background(palette.outlineSubtle.copy(alpha = 0.55f))
                    )

                    Spacer(modifier = Modifier.height(RudySpacing.md))

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState()),
                        verticalArrangement = Arrangement.spacedBy(RudySpacing.md)
                    ) {
                        content()
                    }

                    if (footer != null) {
                        Spacer(modifier = Modifier.height(RudySpacing.sm))
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(RudyDimensions.hairline)
                                .background(palette.outlineSubtle.copy(alpha = 0.55f))
                        )
                        Spacer(modifier = Modifier.height(RudySpacing.sm))
                        footer()
                    }
                }
            }
        }
    }
}
