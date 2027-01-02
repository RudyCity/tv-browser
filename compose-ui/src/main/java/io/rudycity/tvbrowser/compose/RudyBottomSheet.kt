package io.rudycity.tvbrowser.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties

/**
 * Adaptive M3E bottom sheet container for Rudy Browser.
 * Uses surfaceContainerHigh tonal elevation, 28dp top corners, semantic scrim,
 * IME + navigation bar insets, 48dp controls, and centered max width on tablets.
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
                .background(palette.scrim)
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
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(if (swipeDismissEnabled) RudyDimensions.touchTarget else 20.dp)
                            .dismissOnHeaderSwipe(swipeDismissEnabled, onDismiss),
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
