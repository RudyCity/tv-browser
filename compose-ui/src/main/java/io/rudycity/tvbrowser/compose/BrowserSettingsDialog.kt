package io.rudycity.tvbrowser.compose

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import io.rudycity.tvbrowser.BrowserChrome

@Composable
internal fun BrowserSettingsDialog(
    state: BrowserChrome.SettingsState,
    handler: BrowserChrome.SettingsHandler,
    onDismiss: () -> Unit
) {
    val palette = RudyTheme.palette

    RudyBottomSheet(
        title = "Settings",
        subtitle = "Preferences, engine & data management",
        icon = { RudyIcons.Settings(tint = palette.accent, size = 20.dp) },
        onDismiss = onDismiss,
        swipeDismissEnabled = true
    ) {
        // Section 1: Appearance & Theme
        SettingsSectionTitle("APPEARANCE & THEME")
        Surface(
            color = palette.surfaceContainerLow,
            shape = RudyCorners.tile,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Segmented Theme Mode Selector (System, Dark, Light)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = RudySpacing.md, vertical = RudySpacing.sm)
                ) {
                    Text(
                        text = "Theme Appearance",
                        style = RudyTypography.titleSmall,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.foreground
                    )
                    Text(
                        text = "Choose System adaptive, Dark obsidian, or Light porcelain",
                        style = RudyTypography.bodySmall,
                        color = palette.muted
                    )
                    Spacer(Modifier.height(RudySpacing.sm))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RudyCorners.control)
                            .background(palette.omnibox)
                            .padding(4.dp),
                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        val activeMode = state.themeMode ?: if (state.darkMode) "dark" else "light"
                        ThemeSegmentButton(
                            label = "System",
                            selected = activeMode.equals("system", ignoreCase = true),
                            icon = { RudyIcons.Monitor(tint = it, size = 16.dp) },
                            modifier = Modifier.weight(1f),
                            onClick = { handler.onSetThemeMode("system") }
                        )
                        ThemeSegmentButton(
                            label = "Dark",
                            selected = activeMode.equals("dark", ignoreCase = true),
                            icon = { RudyIcons.Moon(tint = it, size = 16.dp) },
                            modifier = Modifier.weight(1f),
                            onClick = { handler.onSetThemeMode("dark") }
                        )
                        ThemeSegmentButton(
                            label = "Light",
                            selected = activeMode.equals("light", ignoreCase = true),
                            icon = { RudyIcons.Sun(tint = it, size = 16.dp) },
                            modifier = Modifier.weight(1f),
                            onClick = { handler.onSetThemeMode("light") }
                        )
                    }
                }
            }
        }

        // Section 2: Engine & Performance
        SettingsSectionTitle("BROWSER ENGINE & RUNTIME")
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
                    Column(modifier = Modifier.weight(1f).padding(end = RudySpacing.sm)) {
                        Text(
                            "Rendering Engine",
                            style = RudyTypography.titleSmall,
                            color = palette.foreground,
                            fontWeight = FontWeight.SemiBold
                        )
                        Text(
                            "${state.activeEngineName} (${state.engineMode})",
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
                                "Change",
                                style = RudyEmphasizedTypography.labelMedium,
                                color = palette.onPrimaryContainer
                            )
                        }
                    }
                }

                if (state.tvDevice) {
                    SettingsDivider()
                    SettingsSwitchRow(
                        title = "TV Remote Pointer",
                        subtitle = "Virtual cursor for Android TV remote",
                        checked = state.pointerMode,
                        onCheckedChange = { handler.onTogglePointerMode() }
                    )
                }
            }
        }

        // Section 3: MCP & RTunnel Secrets
        SettingsSectionTitle("MCP & TUNNEL")
        Surface(
            color = palette.surfaceContainerLow,
            shape = RudyCorners.tile,
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                SettingsNavRow(
                    title = "MCP Secret Key",
                    subtitle = if (state.mcpHasCustomToken) {
                        "Custom key saved (Keystore encrypted)"
                    } else {
                        "Ephemeral 256-bit key per session"
                    },
                    icon = { RudyIcons.Lock(size = 18.dp, tint = palette.onSecondaryContainer) },
                    onClick = {
                        onDismiss()
                        handler.onConfigureMcpSecrets()
                    }
                )
                SettingsDivider()
                SettingsSwitchRow(
                    title = "Keep MCP Alive in Background",
                    subtitle = "Stay running when switching apps until stopped",
                    checked = state.mcpKeepAlive,
                    onCheckedChange = { handler.onToggleMcpKeepAlive(it) }
                )
                if (state.mcpTunnelAvailable) {
                    SettingsDivider()
                    SettingsSwitchRow(
                        title = "Auto-Start Cloudflare Tunnel",
                        subtitle = "Credential-free trycloudflare.com quick tunnel via RTunnel",
                        checked = state.mcpAutoStartTunnel,
                        onCheckedChange = { handler.onToggleMcpAutoTunnel(it) }
                    )
                }
            }
        }

        // Section 4: Privacy & About
        SettingsSectionTitle("PRIVACY & ABOUT")
        Surface(
            color = palette.dangerContainer,
            shape = RudyCorners.tile,
            modifier = Modifier.fillMaxWidth()
        ) {
            SettingsNavRow(
                title = "Clear Browsing Data",
                subtitle = "History, cache, cookies and storage",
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
        Surface(
            color = palette.surfaceContainerLow,
            shape = RudyCorners.tile,
            modifier = Modifier.fillMaxWidth()
        ) {
            SettingsNavRow(
                title = "About Rudy Browser",
                subtitle = "Architecture, renderers & licenses",
                icon = { RudyIcons.Info(size = 18.dp, tint = palette.accent) },
                onClick = {
                    onDismiss()
                    handler.onShowAbout()
                }
            )
        }

        Spacer(modifier = Modifier.height(RudySpacing.md))
    }
}

@Composable
private fun SettingsSectionTitle(title: String) {
    val palette = RudyTheme.palette
    Text(
        text = title,
        style = RudyTypography.labelMedium,
        color = palette.muted.copy(alpha = 0.85f),
        fontWeight = FontWeight.Bold,
        modifier = Modifier.padding(start = RudySpacing.xs, top = RudySpacing.xs)
    )
}

@Composable
private fun SettingsDivider() {
    val palette = RudyTheme.palette
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = RudySpacing.md)
            .height(RudyDimensions.hairline)
            .background(palette.outlineSubtle.copy(alpha = 0.35f))
    )
}

@Composable
private fun SettingsSwitchRow(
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
        Column(modifier = Modifier.weight(1f).padding(end = RudySpacing.md)) {
            Text(title, style = RudyTypography.titleSmall, color = palette.foreground, fontWeight = FontWeight.SemiBold)
            Text(subtitle, style = RudyTypography.bodySmall, color = palette.muted)
        }

        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = palette.onAccent,
                checkedTrackColor = palette.accent,
                uncheckedThumbColor = palette.muted,
                uncheckedTrackColor = palette.surfaceElevated,
                uncheckedBorderColor = palette.outline
            )
        )
    }
}

@Composable
private fun SettingsNavRow(
    title: String,
    subtitle: String,
    icon: @Composable () -> Unit,
    titleColor: Color? = null,
    subtitleColor: Color? = null,
    iconContainerColor: Color? = null,
    onClick: () -> Unit
) {
    val palette = RudyTheme.palette

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RudyCorners.tile)
            .clickable(onClick = onClick)
            .padding(horizontal = RudySpacing.md, vertical = RudySpacing.md),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f).padding(end = RudySpacing.sm),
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
                    color = titleColor ?: palette.foreground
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
private fun ThemeSegmentButton(
    label: String,
    selected: Boolean,
    icon: @Composable (Color) -> Unit,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    val palette = RudyTheme.palette
    val tint = if (selected) palette.onAccent else palette.muted
    val textCol = if (selected) palette.onAccent else palette.foreground
    val bg = if (selected) palette.accent else Color.Transparent

    Surface(
        color = bg,
        shape = RudyCorners.control,
        modifier = modifier
            .height(RudyDimensions.touchTarget)
            .clickable(onClick = onClick)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            icon(tint)
            Spacer(Modifier.width(6.dp))
            Text(
                text = label,
                style = RudyTypography.labelMedium,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                color = textCol
            )
        }
    }
}
