package io.rudycity.tvbrowser.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.rudycity.tvbrowser.BrowserChrome

@Composable
internal fun BrowserToolsManagerDialog(
    state: BrowserChrome.ToolsState,
    handler: BrowserChrome.ToolsHandler,
    onDismiss: () -> Unit
) {
    val palette = RudyTheme.palette

    RudyBottomSheet(
        title = "Browser Tools",
        subtitle = if (state.currentHost.isNotBlank()) "Page controls for ${state.currentHost}" else "Page view, media & engine controls",
        icon = { RudyIcons.Tools(tint = palette.onPrimaryContainer, size = 20.dp) },
        onDismiss = onDismiss,
        swipeDismissEnabled = true
    ) {
        ControlTile(
            modifier = Modifier.fillMaxWidth(),
            title = "Profiles",
            subtitle = state.profileName,
            icon = { RudyIcons.Tools(size = 20.dp, tint = palette.onSecondaryContainer) },
            onClick = {
                onDismiss()
                handler.onManageProfiles()
            }
        )

        ControlTile(
            modifier = Modifier.fillMaxWidth(),
            title = "Local MCP",
            subtitle = "Review local sharing and connection",
            icon = { RudyIcons.Tools(size = 20.dp, tint = palette.onSecondaryContainer) },
            onClick = {
                onDismiss()
                handler.onLocalMcp()
            }
        )

        SectionTitle("PAGE & VIEWPORT")

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(RudySpacing.sm)
        ) {
            Surface(
                color = palette.surfaceContainerLow,
                shape = RudyCorners.tile,
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .size(RudyDimensions.touchTarget)
                            .clip(RudyCorners.control)
                            .clickable { handler.onZoomOut() }
                            .semantics { contentDescription = "Zoom out" },
                        contentAlignment = Alignment.Center
                    ) {
                        RudyIcons.ZoomOut(size = 18.dp, tint = palette.accent)
                    }
                    Text(
                        "Zoom",
                        style = RudyEmphasizedTypography.labelMedium,
                        color = palette.foreground
                    )
                    Box(
                        modifier = Modifier
                            .size(RudyDimensions.touchTarget)
                            .clip(RudyCorners.control)
                            .clickable { handler.onZoomIn() }
                            .semantics { contentDescription = "Zoom in" },
                        contentAlignment = Alignment.Center
                    ) {
                        RudyIcons.ZoomIn(size = 18.dp, tint = palette.accent)
                    }
                }
            }

            Surface(
                color = palette.surfaceContainerLow,
                shape = RudyCorners.tile,
                modifier = Modifier.weight(1f)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Box(
                        modifier = Modifier
                            .size(RudyDimensions.touchTarget)
                            .clip(RudyCorners.control)
                            .clickable { handler.onScrollUp() }
                            .semantics { contentDescription = "Scroll page up" },
                        contentAlignment = Alignment.Center
                    ) {
                        RudyIcons.ArrowUp(size = 18.dp, tint = palette.accent)
                    }
                    Text(
                        "Scroll",
                        style = RudyEmphasizedTypography.labelMedium,
                        color = palette.foreground
                    )
                    Box(
                        modifier = Modifier
                            .size(RudyDimensions.touchTarget)
                            .clip(RudyCorners.control)
                            .clickable { handler.onScrollDown() }
                            .semantics { contentDescription = "Scroll page down" },
                        contentAlignment = Alignment.Center
                    ) {
                        RudyIcons.ArrowDown(size = 18.dp, tint = palette.accent)
                    }
                }
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(RudySpacing.sm)
        ) {
            ControlTile(
                modifier = Modifier.weight(1f),
                title = "Find in Page",
                subtitle = "Search page text",
                icon = { RudyIcons.Search(size = 18.dp, tint = palette.onSecondaryContainer) },
                onClick = {
                    onDismiss()
                    handler.onFindInPage()
                }
            )

            ControlTile(
                modifier = Modifier.weight(1f),
                title = "Save as PDF",
                subtitle = if (state.canSavePdf) "Export document" else (state.pdfUnavailableReason ?: "PDF unavailable"),
                icon = {
                    RudyIcons.Document(
                        size = 18.dp,
                        tint = if (state.canSavePdf) palette.onSecondaryContainer else palette.muted
                    )
                },
                enabled = state.canSavePdf,
                onClick = {
                    onDismiss()
                    handler.onSavePdf()
                }
            )
        }

        SectionTitle("MEDIA & PERMISSIONS")

        Surface(
            color = palette.surfaceContainerLow,
            shape = RudyCorners.tile,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                SettingActionRow(
                    title = "HTML5 Video Controls",
                    subtitle = "Seek, play/pause, playback rate & mute",
                    icon = { RudyIcons.Video(size = 18.dp, tint = palette.onSecondaryContainer) },
                    onClick = {
                        onDismiss()
                        handler.onVideoControls()
                    }
                )
                HairlineDivider()
                SettingActionRow(
                    title = "Site Permissions",
                    subtitle = if (state.currentHost.isNotBlank()) "Origin: ${state.currentHost}" else "Manage active site permissions",
                    icon = { RudyIcons.Lock(size = 18.dp, tint = palette.onSecondaryContainer) },
                    enabled = state.hasSitePermissions || state.currentHost.isNotBlank(),
                    onClick = {
                        onDismiss()
                        handler.onSitePermissions()
                    }
                )
            }
        }

        SectionTitle("ENGINE & PREFERENCES")

        Surface(
            color = palette.surfaceContainerLow,
            shape = RudyCorners.tile,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = RudySpacing.md, vertical = RudySpacing.md),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .padding(end = RudySpacing.sm)
                    ) {
                        Text(
                            "Rendering Engine",
                            style = RudyEmphasizedTypography.titleSmall,
                            color = palette.foreground
                        )
                        Text(
                            state.engineName,
                            style = RudyTypography.bodySmall,
                            color = palette.accent,
                            fontWeight = FontWeight.Medium
                        )
                    }

                    Box(
                        modifier = Modifier
                            .clip(RudyCorners.control)
                            .background(palette.primaryContainer, RudyCorners.control)
                            .clickable {
                                onDismiss()
                                handler.onChangeEngine()
                            }
                            .padding(horizontal = RudySpacing.md, vertical = 12.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(RudySpacing.xs)
                        ) {
                            RudyIcons.Reload(size = 15.dp, tint = palette.onPrimaryContainer)
                            Text(
                                "Switch",
                                style = RudyEmphasizedTypography.labelMedium,
                                color = palette.onPrimaryContainer
                            )
                        }
                    }
                }

                HairlineDivider()

                SettingToggleRow(
                    title = "Desktop Site Mode",
                    subtitle = "Request full desktop web version",
                    checked = state.desktopMode,
                    onCheckedChange = { handler.onToggleDesktop(it) }
                )

                HairlineDivider()

                SettingToggleRow(
                    title = "Dark Browser Chrome",
                    subtitle = "Cool-slate high-contrast palette",
                    checked = state.darkTheme,
                    onCheckedChange = { handler.onToggleDarkMode(it) }
                )

                if (state.tvDevice) {
                    HairlineDivider()
                    SettingToggleRow(
                        title = "TV Remote Pointer",
                        subtitle = "Virtual cursor for Android TV remote",
                        checked = state.cursorMode,
                        onCheckedChange = { handler.onTogglePointerMode() }
                    )
                }

                HairlineDivider()

                SettingActionRow(
                    title = "Memory & Inactive Tabs",
                    subtitle = "Inspect RAM footprint and active tab instances",
                    icon = { RudyIcons.Tabs(size = 18.dp, tint = palette.onSecondaryContainer) },
                    onClick = {
                        onDismiss()
                        handler.onShowMemoryAndTabs()
                    }
                )
            }
        }

        SectionTitle("PRIVACY & DATA")

        Surface(
            color = palette.dangerContainer,
            shape = RudyCorners.tile,
            modifier = Modifier.fillMaxWidth()
        ) {
            SettingActionRow(
                title = "Clear Browsing Data",
                subtitle = "History, cache, cookies and offline storage",
                icon = { RudyIcons.Trash(size = 18.dp, tint = palette.onDangerContainer) },
                titleColor = palette.onDangerContainer,
                subtitleColor = palette.onDangerContainer.copy(alpha = 0.80f),
                iconContainerColor = palette.danger.copy(alpha = 0.18f),
                onClick = {
                    onDismiss()
                    handler.onClearBrowsingData()
                }
            )
        }

        Spacer(modifier = Modifier.height(RudySpacing.md))
    }
}

@Composable
private fun SectionTitle(title: String) {
    val palette = RudyTheme.palette
    Text(
        text = title,
        style = RudyEmphasizedTypography.labelMedium,
        color = palette.muted,
        modifier = Modifier.padding(start = RudySpacing.xs, top = RudySpacing.xs)
    )
}

@Composable
private fun HairlineDivider() {
    val palette = RudyTheme.palette
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = RudySpacing.md)
            .height(RudyDimensions.hairline)
            .background(palette.outlineSubtle.copy(alpha = 0.45f))
    )
}

@Composable
private fun ControlTile(
    modifier: Modifier = Modifier,
    title: String,
    subtitle: String,
    icon: @Composable () -> Unit,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val palette = RudyTheme.palette

    Surface(
        color = palette.surfaceContainerLow.copy(alpha = if (enabled) 1f else 0.50f),
        shape = RudyCorners.tile,
        modifier = modifier
            .clip(RudyCorners.tile)
            .clickable(enabled = enabled, onClick = onClick)
    ) {
        Column(
            modifier = Modifier.padding(RudySpacing.md),
            verticalArrangement = Arrangement.spacedBy(RudySpacing.xs)
        ) {
            Box(
                modifier = Modifier
                    .size(38.dp)
                    .clip(RudyCorners.control)
                    .background(if (enabled) palette.secondaryContainer else palette.surfaceContainerHighest),
                contentAlignment = Alignment.Center
            ) {
                icon()
            }
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                title,
                style = RudyEmphasizedTypography.titleSmall,
                color = if (enabled) palette.foreground else palette.muted
            )
            Text(
                subtitle,
                style = RudyTypography.bodySmall,
                color = palette.muted,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun SettingActionRow(
    title: String,
    subtitle: String,
    icon: @Composable () -> Unit,
    titleColor: Color? = null,
    subtitleColor: Color? = null,
    iconContainerColor: Color? = null,
    enabled: Boolean = true,
    onClick: () -> Unit
) {
    val palette = RudyTheme.palette

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RudyCorners.tile)
            .clickable(enabled = enabled, onClick = onClick)
            .padding(horizontal = RudySpacing.md, vertical = RudySpacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier
                .weight(1f)
                .padding(end = RudySpacing.sm),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(RudySpacing.md)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RudyCorners.control)
                    .background(iconContainerColor ?: palette.secondaryContainer),
                contentAlignment = Alignment.Center
            ) {
                icon()
            }
            Column {
                Text(
                    title,
                    style = RudyEmphasizedTypography.titleSmall,
                    color = if (enabled) (titleColor ?: palette.foreground) else palette.muted
                )
                Text(
                    subtitle,
                    style = RudyTypography.bodySmall,
                    color = subtitleColor ?: palette.muted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Text(
            "›",
            style = RudyTypography.titleMedium,
            color = (titleColor ?: palette.muted).copy(alpha = 0.7f)
        )
    }
}

@Composable
private fun SettingToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val palette = RudyTheme.palette

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = RudySpacing.md, vertical = RudySpacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(
            modifier = Modifier
                .weight(1f)
                .padding(end = RudySpacing.md)
        ) {
            Text(
                title,
                style = RudyEmphasizedTypography.titleSmall,
                color = palette.foreground
            )
            Text(
                subtitle,
                style = RudyTypography.bodySmall,
                color = palette.muted
            )
        }

        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = palette.onAccent,
                checkedTrackColor = palette.accent,
                uncheckedThumbColor = palette.muted,
                uncheckedTrackColor = palette.surfaceContainerHighest,
                uncheckedBorderColor = palette.outline
            )
        )
    }
}
