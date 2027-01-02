package io.rudycity.tvbrowser.compose

import android.os.Build
import android.provider.Settings
import androidx.compose.animation.core.AnimationSpec
import androidx.compose.animation.core.SpringSpec
import androidx.compose.animation.core.snap
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.border
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsFocusedAsState
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.dynamicDarkColorScheme
import androidx.compose.material3.dynamicLightColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.ReadOnlyComposable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Modifier
import androidx.compose.ui.composed
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * Rudy Design System v3 (Material 3 Expressive + Android 16/17 conventions).
 * Full tonal surfaceContainer hierarchy, Dynamic Color (API 31+) with curated
 * cool-slate fallback, baseline + emphasized typography, spring physics motion,
 * 48dp minimum interactive targets, and WCAG AA verified Light/Dark contrast.
 */
internal object RudyColors {
    val background = Color(0xFF0C131E)
    val toolbar = Color(0xFF131B28)
    val surfaceElevated = Color(0xFF1B2536)
    val surfaceContainerLowest = Color(0xFF090F18)
    val surfaceContainerLow = Color(0xFF101724)
    val surfaceContainer = Color(0xFF151E2E)
    val surfaceContainerHigh = Color(0xFF1C273A)
    val surfaceContainerHighest = Color(0xFF253248)
    val omnibox = Color(0xFF222E42)
    val omniboxFocused = Color(0xFF293850)
    val foreground = Color(0xFFF1F5FB)
    val muted = Color(0xFFB5C3D4)
    val accent = Color(0xFF9DC6FC)
    val onAccent = Color(0xFF071D38)
    val primaryContainer = Color(0xFF1B3A63)
    val onPrimaryContainer = Color(0xFFD6E6FF)
    val secondary = Color(0xFFB8C7DC)
    val onSecondary = Color(0xFF223143)
    val secondaryContainer = Color(0xFF2E3F55)
    val onSecondaryContainer = Color(0xFFDCE7F6)
    val tertiary = Color(0xFFD4BBFF)
    val onTertiary = Color(0xFF2C164D)
    val tertiaryContainer = Color(0xFF453166)
    val onTertiaryContainer = Color(0xFFEFE5FF)
    val outline = Color(0xFF6E89AA)
    val outlineSubtle = Color(0xFF394B63)
    val positive = Color(0xFF7AD894)
    val danger = Color(0xFFF48B82)
    val onDanger = Color(0xFF3A0A07)
    val dangerContainer = Color(0xFF4F1B1A)
    val onDangerContainer = Color(0xFFFFDAD6)
    val scrim = Color(0xB805080D)
}

internal object RudyLightColors {
    val background = Color(0xFFF2F5FA)
    val toolbar = Color(0xFFFFFFFF)
    val surfaceElevated = Color(0xFFF8FAFD)
    val surfaceContainerLowest = Color(0xFFFFFFFF)
    val surfaceContainerLow = Color(0xFFF6F8FC)
    val surfaceContainer = Color(0xFFEEF2F8)
    val surfaceContainerHigh = Color(0xFFE6ECF5)
    val surfaceContainerHighest = Color(0xFFDCE4F0)
    val omnibox = Color(0xFFE7EDF6)
    val omniboxFocused = Color(0xFFDCE5F2)
    val foreground = Color(0xFF142030)
    val muted = Color(0xFF445468)
    val accent = Color(0xFF1E54A8)
    val onAccent = Color(0xFFFFFFFF)
    val primaryContainer = Color(0xFFD8E6FF)
    val onPrimaryContainer = Color(0xFF0A2A5E)
    val secondary = Color(0xFF4E6075)
    val onSecondary = Color(0xFFFFFFFF)
    val secondaryContainer = Color(0xFFDCE5F2)
    val onSecondaryContainer = Color(0xFF16273B)
    val tertiary = Color(0xFF63449C)
    val onTertiary = Color(0xFFFFFFFF)
    val tertiaryContainer = Color(0xFFEADDFF)
    val onTertiaryContainer = Color(0xFF22094A)
    val outline = Color(0xFF708297)
    val outlineSubtle = Color(0xFFCFD8E4)
    val positive = Color(0xFF1A6B35)
    val danger = Color(0xFFB3261E)
    val onDanger = Color(0xFFFFFFFF)
    val dangerContainer = Color(0xFFF9DEDC)
    val onDangerContainer = Color(0xFF410E0B)
    val scrim = Color(0x7A0C131E)
}

@Immutable
internal data class RudyPalette(
    val isDark: Boolean,
    val background: Color,
    val toolbar: Color,
    val surfaceElevated: Color,
    val surfaceContainerLowest: Color,
    val surfaceContainerLow: Color,
    val surfaceContainer: Color,
    val surfaceContainerHigh: Color,
    val surfaceContainerHighest: Color,
    val omnibox: Color,
    val omniboxFocused: Color,
    val foreground: Color,
    val muted: Color,
    val accent: Color,
    val onAccent: Color,
    val primaryContainer: Color,
    val onPrimaryContainer: Color,
    val secondary: Color,
    val onSecondary: Color,
    val secondaryContainer: Color,
    val onSecondaryContainer: Color,
    val tertiary: Color,
    val onTertiary: Color,
    val tertiaryContainer: Color,
    val onTertiaryContainer: Color,
    val outline: Color,
    val outlineSubtle: Color,
    val positive: Color,
    val danger: Color,
    val onDanger: Color,
    val dangerContainer: Color,
    val onDangerContainer: Color,
    val scrim: Color
)

internal val DarkRudyPalette = RudyPalette(
    isDark = true,
    background = RudyColors.background,
    toolbar = RudyColors.toolbar,
    surfaceElevated = RudyColors.surfaceElevated,
    surfaceContainerLowest = RudyColors.surfaceContainerLowest,
    surfaceContainerLow = RudyColors.surfaceContainerLow,
    surfaceContainer = RudyColors.surfaceContainer,
    surfaceContainerHigh = RudyColors.surfaceContainerHigh,
    surfaceContainerHighest = RudyColors.surfaceContainerHighest,
    omnibox = RudyColors.omnibox,
    omniboxFocused = RudyColors.omniboxFocused,
    foreground = RudyColors.foreground,
    muted = RudyColors.muted,
    accent = RudyColors.accent,
    onAccent = RudyColors.onAccent,
    primaryContainer = RudyColors.primaryContainer,
    onPrimaryContainer = RudyColors.onPrimaryContainer,
    secondary = RudyColors.secondary,
    onSecondary = RudyColors.onSecondary,
    secondaryContainer = RudyColors.secondaryContainer,
    onSecondaryContainer = RudyColors.onSecondaryContainer,
    tertiary = RudyColors.tertiary,
    onTertiary = RudyColors.onTertiary,
    tertiaryContainer = RudyColors.tertiaryContainer,
    onTertiaryContainer = RudyColors.onTertiaryContainer,
    outline = RudyColors.outline,
    outlineSubtle = RudyColors.outlineSubtle,
    positive = RudyColors.positive,
    danger = RudyColors.danger,
    onDanger = RudyColors.onDanger,
    dangerContainer = RudyColors.dangerContainer,
    onDangerContainer = RudyColors.onDangerContainer,
    scrim = RudyColors.scrim
)

internal val LightRudyPalette = RudyPalette(
    isDark = false,
    background = RudyLightColors.background,
    toolbar = RudyLightColors.toolbar,
    surfaceElevated = RudyLightColors.surfaceElevated,
    surfaceContainerLowest = RudyLightColors.surfaceContainerLowest,
    surfaceContainerLow = RudyLightColors.surfaceContainerLow,
    surfaceContainer = RudyLightColors.surfaceContainer,
    surfaceContainerHigh = RudyLightColors.surfaceContainerHigh,
    surfaceContainerHighest = RudyLightColors.surfaceContainerHighest,
    omnibox = RudyLightColors.omnibox,
    omniboxFocused = RudyLightColors.omniboxFocused,
    foreground = RudyLightColors.foreground,
    muted = RudyLightColors.muted,
    accent = RudyLightColors.accent,
    onAccent = RudyLightColors.onAccent,
    primaryContainer = RudyLightColors.primaryContainer,
    onPrimaryContainer = RudyLightColors.onPrimaryContainer,
    secondary = RudyLightColors.secondary,
    onSecondary = RudyLightColors.onSecondary,
    secondaryContainer = RudyLightColors.secondaryContainer,
    onSecondaryContainer = RudyLightColors.onSecondaryContainer,
    tertiary = RudyLightColors.tertiary,
    onTertiary = RudyLightColors.onTertiary,
    tertiaryContainer = RudyLightColors.tertiaryContainer,
    onTertiaryContainer = RudyLightColors.onTertiaryContainer,
    outline = RudyLightColors.outline,
    outlineSubtle = RudyLightColors.outlineSubtle,
    positive = RudyLightColors.positive,
    danger = RudyLightColors.danger,
    onDanger = RudyLightColors.onDanger,
    dangerContainer = RudyLightColors.dangerContainer,
    onDangerContainer = RudyLightColors.onDangerContainer,
    scrim = RudyLightColors.scrim
)

private fun ColorScheme.toRudyPalette(isDark: Boolean): RudyPalette {
    val fallback = if (isDark) DarkRudyPalette else LightRudyPalette
    return RudyPalette(
        isDark = isDark,
        background = background,
        toolbar = surfaceContainerLow,
        surfaceElevated = surfaceContainer,
        surfaceContainerLowest = surfaceContainerLowest,
        surfaceContainerLow = surfaceContainerLow,
        surfaceContainer = surfaceContainer,
        surfaceContainerHigh = surfaceContainerHigh,
        surfaceContainerHighest = surfaceContainerHighest,
        omnibox = surfaceContainerHighest,
        omniboxFocused = surfaceContainerHigh,
        foreground = onSurface,
        muted = onSurfaceVariant,
        accent = primary,
        onAccent = onPrimary,
        primaryContainer = primaryContainer,
        onPrimaryContainer = onPrimaryContainer,
        secondary = secondary,
        onSecondary = onSecondary,
        secondaryContainer = secondaryContainer,
        onSecondaryContainer = onSecondaryContainer,
        tertiary = tertiary,
        onTertiary = onTertiary,
        tertiaryContainer = tertiaryContainer,
        onTertiaryContainer = onTertiaryContainer,
        outline = outline,
        outlineSubtle = outlineVariant,
        // Keep semantic security/destructive indicators stable across wallpaper seeds.
        positive = fallback.positive,
        danger = fallback.danger,
        onDanger = fallback.onDanger,
        dangerContainer = fallback.dangerContainer,
        onDangerContainer = fallback.onDangerContainer,
        scrim = fallback.scrim
    )
}

internal val LocalRudyPalette = staticCompositionLocalOf { DarkRudyPalette }
internal val LocalReducedMotion = staticCompositionLocalOf { false }

internal object RudyTheme {
    val palette: RudyPalette
        @Composable
        @ReadOnlyComposable
        get() = LocalRudyPalette.current
}

internal object RudySpacing {
    val compact = 2.dp
    val xs = 4.dp
    val sm = 8.dp
    val md = 12.dp
    val lg = 16.dp
    val xl = 24.dp
    val xxl = 32.dp
    val groupedGap = 3.dp
}

internal object RudyDimensions {
    val toolbarHeight = 58.dp
    val touchTarget = 48.dp
    val omniboxHeight = 48.dp
    val progressHeight = 2.dp
    val iconSize = 20.dp
    val leadingIconSize = 18.dp
    val hairline = 1.dp
    val focusStroke = 2.dp
    val sheetMaxWidth = 640.dp
    val homeMaxWidth = 760.dp
}

internal object RudyCorners {
    val micro = RoundedCornerShape(4.dp)
    val badge = RoundedCornerShape(8.dp)
    val control = RoundedCornerShape(12.dp)
    val tile = RoundedCornerShape(16.dp)
    val hero = RoundedCornerShape(20.dp)
    val modal = RoundedCornerShape(28.dp)
    val sheet = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    val omnibox = CircleShape

    /** M3E connected list corners: outer 16dp edges with tight 4dp inner seams. */
    fun groupedItem(index: Int, count: Int): RoundedCornerShape {
        val outer = 16.dp
        val inner = 4.dp
        return when {
            count <= 1 -> RoundedCornerShape(outer)
            index == 0 -> RoundedCornerShape(topStart = outer, topEnd = outer, bottomStart = inner, bottomEnd = inner)
            index == count - 1 -> RoundedCornerShape(topStart = inner, topEnd = inner, bottomStart = outer, bottomEnd = outer)
            else -> RoundedCornerShape(inner)
        }
    }
}

/**
 * Material 3 Expressive spring physics tokens.
 * Spatial specs may overshoot slightly; effects specs (color/alpha) are critically damped (1.0f).
 */
internal object RudyMotion {
    fun <T> fastSpatial(): SpringSpec<T> = spring(dampingRatio = 0.6f, stiffness = 800f)
    fun <T> defaultSpatial(): SpringSpec<T> = spring(dampingRatio = 0.8f, stiffness = 380f)
    fun <T> slowSpatial(): SpringSpec<T> = spring(dampingRatio = 0.8f, stiffness = 200f)
    fun <T> fastEffects(): SpringSpec<T> = spring(dampingRatio = 1.0f, stiffness = 3800f)
    fun <T> defaultEffects(): SpringSpec<T> = spring(dampingRatio = 1.0f, stiffness = 1600f)
    fun <T> slowEffects(): SpringSpec<T> = spring(dampingRatio = 1.0f, stiffness = 800f)

    fun <T> defaultSpatialOrSnap(reducedMotion: Boolean): AnimationSpec<T> =
        if (reducedMotion) snap() else defaultSpatial()

    fun <T> defaultEffectsOrSnap(reducedMotion: Boolean): AnimationSpec<T> =
        if (reducedMotion) snap() else defaultEffects()
}

internal val RudyMonoStyle = TextStyle(
    fontFamily = FontFamily.Monospace,
    fontSize = 12.sp,
    lineHeight = 16.sp,
    fontWeight = FontWeight.Medium
)

private val RudyDarkScheme = darkColorScheme(
    primary = RudyColors.accent,
    onPrimary = RudyColors.onAccent,
    primaryContainer = RudyColors.primaryContainer,
    onPrimaryContainer = RudyColors.onPrimaryContainer,
    secondary = RudyColors.secondary,
    onSecondary = RudyColors.onSecondary,
    secondaryContainer = RudyColors.secondaryContainer,
    onSecondaryContainer = RudyColors.onSecondaryContainer,
    tertiary = RudyColors.tertiary,
    onTertiary = RudyColors.onTertiary,
    tertiaryContainer = RudyColors.tertiaryContainer,
    onTertiaryContainer = RudyColors.onTertiaryContainer,
    surface = RudyColors.background,
    onSurface = RudyColors.foreground,
    surfaceVariant = RudyColors.omnibox,
    onSurfaceVariant = RudyColors.muted,
    surfaceContainerLowest = RudyColors.surfaceContainerLowest,
    surfaceContainerLow = RudyColors.surfaceContainerLow,
    surfaceContainer = RudyColors.surfaceContainer,
    surfaceContainerHigh = RudyColors.surfaceContainerHigh,
    surfaceContainerHighest = RudyColors.surfaceContainerHighest,
    background = RudyColors.background,
    onBackground = RudyColors.foreground,
    outline = RudyColors.outline,
    outlineVariant = RudyColors.outlineSubtle,
    error = RudyColors.danger,
    onError = RudyColors.onDanger,
    errorContainer = RudyColors.dangerContainer,
    onErrorContainer = RudyColors.onDangerContainer,
    scrim = RudyColors.scrim
)

private val RudyLightScheme = lightColorScheme(
    primary = RudyLightColors.accent,
    onPrimary = RudyLightColors.onAccent,
    primaryContainer = RudyLightColors.primaryContainer,
    onPrimaryContainer = RudyLightColors.onPrimaryContainer,
    secondary = RudyLightColors.secondary,
    onSecondary = RudyLightColors.onSecondary,
    secondaryContainer = RudyLightColors.secondaryContainer,
    onSecondaryContainer = RudyLightColors.onSecondaryContainer,
    tertiary = RudyLightColors.tertiary,
    onTertiary = RudyLightColors.onTertiary,
    tertiaryContainer = RudyLightColors.tertiaryContainer,
    onTertiaryContainer = RudyLightColors.onTertiaryContainer,
    surface = RudyLightColors.background,
    onSurface = RudyLightColors.foreground,
    surfaceVariant = RudyLightColors.omnibox,
    onSurfaceVariant = RudyLightColors.muted,
    surfaceContainerLowest = RudyLightColors.surfaceContainerLowest,
    surfaceContainerLow = RudyLightColors.surfaceContainerLow,
    surfaceContainer = RudyLightColors.surfaceContainer,
    surfaceContainerHigh = RudyLightColors.surfaceContainerHigh,
    surfaceContainerHighest = RudyLightColors.surfaceContainerHighest,
    background = RudyLightColors.background,
    onBackground = RudyLightColors.foreground,
    outline = RudyLightColors.outline,
    outlineVariant = RudyLightColors.outlineSubtle,
    error = RudyLightColors.danger,
    onError = RudyLightColors.onDanger,
    errorContainer = RudyLightColors.dangerContainer,
    onErrorContainer = RudyLightColors.onDangerContainer,
    scrim = RudyLightColors.scrim
)

internal val RudyTypography = Typography(
    displayLarge = TextStyle(fontSize = 57.sp, lineHeight = 64.sp, fontWeight = FontWeight.Normal, letterSpacing = (-0.25).sp),
    displayMedium = TextStyle(fontSize = 45.sp, lineHeight = 52.sp, fontWeight = FontWeight.Normal),
    displaySmall = TextStyle(fontSize = 36.sp, lineHeight = 44.sp, fontWeight = FontWeight.Normal),
    headlineLarge = TextStyle(fontSize = 32.sp, lineHeight = 40.sp, fontWeight = FontWeight.Normal),
    headlineMedium = TextStyle(fontSize = 28.sp, lineHeight = 36.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.3).sp),
    headlineSmall = TextStyle(fontSize = 24.sp, lineHeight = 32.sp, fontWeight = FontWeight.SemiBold, letterSpacing = (-0.2).sp),
    titleLarge = TextStyle(fontSize = 22.sp, lineHeight = 28.sp, fontWeight = FontWeight.SemiBold),
    titleMedium = TextStyle(fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.15.sp),
    titleSmall = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.SemiBold, letterSpacing = 0.1.sp),
    bodyLarge = TextStyle(fontSize = 16.sp, lineHeight = 24.sp, fontWeight = FontWeight.Normal, letterSpacing = 0.25.sp),
    bodyMedium = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Normal, letterSpacing = 0.25.sp),
    bodySmall = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Normal, letterSpacing = 0.35.sp),
    labelLarge = TextStyle(fontSize = 14.sp, lineHeight = 20.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.1.sp),
    labelMedium = TextStyle(fontSize = 12.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.4.sp),
    labelSmall = TextStyle(fontSize = 11.sp, lineHeight = 16.sp, fontWeight = FontWeight.Medium, letterSpacing = 0.4.sp)
)

/** M3E emphasized typography counterparts: same metrics, stepped-up weight for scannable anchors. */
internal object RudyEmphasizedTypography {
    val headlineMedium = RudyTypography.headlineMedium.copy(fontWeight = FontWeight.Bold)
    val headlineSmall = RudyTypography.headlineSmall.copy(fontWeight = FontWeight.Bold)
    val titleLarge = RudyTypography.titleLarge.copy(fontWeight = FontWeight.Bold)
    val titleMedium = RudyTypography.titleMedium.copy(fontWeight = FontWeight.Bold)
    val titleSmall = RudyTypography.titleSmall.copy(fontWeight = FontWeight.Bold)
    val labelLarge = RudyTypography.labelLarge.copy(fontWeight = FontWeight.Bold)
    val labelMedium = RudyTypography.labelMedium.copy(fontWeight = FontWeight.Bold)
    val labelSmall = RudyTypography.labelSmall.copy(fontWeight = FontWeight.Bold)
}

private val RudyShapes = Shapes(
    extraSmall = RudyCorners.micro,
    small = RudyCorners.badge,
    medium = RudyCorners.control,
    large = RudyCorners.tile,
    extraLarge = RudyCorners.modal
)

/**
 * Shared keyboard-focus ring and M3E spatial spring press feedback for interactive chrome.
 * Ensures keyboard and switch users always see a >=3:1 focus boundary in both themes.
 */
internal fun Modifier.rudyInteractiveFeedback(
    interactionSource: MutableInteractionSource,
    shape: Shape = RudyCorners.control,
    restingBorderColor: Color = Color.Transparent
): Modifier = composed {
    val palette = RudyTheme.palette
    val reducedMotion = LocalReducedMotion.current
    val focused by interactionSource.collectIsFocusedAsState()
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed && !reducedMotion) 0.96f else 1f,
        animationSpec = if (reducedMotion) snap() else RudyMotion.fastSpatial(),
        label = "rudyPressScale"
    )
    val borderWidth = if (focused) RudyDimensions.focusStroke else RudyDimensions.hairline
    val borderColor = if (focused) palette.accent else restingBorderColor
    this
        .graphicsLayer {
            scaleX = scale
            scaleY = scale
        }
        .then(
            if (borderColor != Color.Transparent) Modifier.border(borderWidth, borderColor, shape)
            else Modifier
        )
}

@Composable
internal fun RudyBrowserTheme(
    dark: Boolean? = null,
    themeMode: String? = null,
    dynamicColor: Boolean = true,
    content: @Composable () -> Unit
) {
    val systemDark = isSystemInDarkTheme()
    val isDark = when {
        dark != null -> dark
        themeMode == "dark" -> true
        themeMode == "light" -> false
        else -> systemDark
    }
    val context = LocalContext.current
    val useDynamic = dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val colorScheme = when {
        useDynamic && isDark -> dynamicDarkColorScheme(context)
        useDynamic && !isDark -> dynamicLightColorScheme(context)
        isDark -> RudyDarkScheme
        else -> RudyLightScheme
    }
    val palette = if (useDynamic) colorScheme.toRudyPalette(isDark)
    else if (isDark) DarkRudyPalette
    else LightRudyPalette
    val reducedMotion = try {
        Settings.Global.getFloat(
            context.contentResolver,
            Settings.Global.ANIMATOR_DURATION_SCALE,
            1f
        ) == 0f
    } catch (_: Exception) {
        false
    }

    CompositionLocalProvider(
        LocalRudyPalette provides palette,
        LocalReducedMotion provides reducedMotion
    ) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = RudyTypography,
            shapes = RudyShapes,
            content = content
        )
    }
}
