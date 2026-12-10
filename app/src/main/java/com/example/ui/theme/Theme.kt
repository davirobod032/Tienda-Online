package com.example.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.dp
import androidx.core.view.WindowCompat

@Immutable
data class TendenciaExtendedColors(
    val success: Color,
    val successContainer: Color,
    val warning: Color,
    val warningContainer: Color,
    val whatsapp: Color,
    val cardBorder: Color,
    val subtleSurface: Color,
    val heroOverlayStart: Color,
    val heroOverlayEnd: Color
)

val LocalTendenciaColors = staticCompositionLocalOf {
    TendenciaExtendedColors(
        success = SuccessLight,
        successContainer = SuccessContainerLight,
        warning = WarningLight,
        warningContainer = WarningContainerLight,
        whatsapp = WhatsAppGreen,
        cardBorder = WarmBorderLight,
        subtleSurface = SandSurfaceVariant,
        heroOverlayStart = EspressoInk.copy(alpha = 0.78f),
        heroOverlayEnd = TerracottaDark.copy(alpha = 0.35f)
    )
}

private val LightColorScheme = lightColorScheme(
    primary = TerracottaPrimary,
    onPrimary = Color.White,
    primaryContainer = TerracottaContainerLight,
    onPrimaryContainer = OnTerracottaContainerLight,
    secondary = AmberSecondary,
    onSecondary = Color.White,
    secondaryContainer = AmberContainerLight,
    onSecondaryContainer = OnAmberContainerLight,
    tertiary = EspressoInk,
    onTertiary = AlabasterBg,
    background = AlabasterBg,
    onBackground = EspressoInk,
    surface = PorcelainCard,
    onSurface = EspressoInk,
    surfaceVariant = SandSurfaceVariant,
    onSurfaceVariant = WarmTaupe,
    outline = WarmBorderLight,
    outlineVariant = WarmBorderLight.copy(alpha = 0.7f),
    error = ErrorLight,
    onError = Color.White,
    errorContainer = ErrorContainerLight,
    onErrorContainer = ErrorLight
)

private val DarkColorScheme = darkColorScheme(
    primary = CoralPrimaryDark,
    onPrimary = Color.White,
    primaryContainer = CoralContainerDark,
    onPrimaryContainer = OnCoralContainerDark,
    secondary = GoldSecondaryDark,
    onSecondary = Color(0xFF281800),
    secondaryContainer = GoldContainerDark,
    onSecondaryContainer = OnGoldContainerDark,
    tertiary = WarmIvoryText,
    onTertiary = ObsidianBg,
    background = ObsidianBg,
    onBackground = WarmIvoryText,
    surface = SlateCardDark,
    onSurface = WarmIvoryText,
    surfaceVariant = ElevatedDark,
    onSurfaceVariant = WarmStoneText,
    outline = WarmBorderDark,
    outlineVariant = WarmBorderDark.copy(alpha = 0.7f),
    error = ErrorDark,
    onError = Color(0xFF2B0000),
    errorContainer = ErrorContainerDark,
    onErrorContainer = ErrorDark
)

val TendenciaShapes = Shapes(
    extraSmall = RoundedCornerShape(8.dp),
    small = RoundedCornerShape(12.dp),
    medium = RoundedCornerShape(16.dp),
    large = RoundedCornerShape(22.dp),
    extraLarge = RoundedCornerShape(28.dp)
)

enum class ThemePreference(val label: String) {
    SYSTEM("Sistema"),
    LIGHT("Claro"),
    DARK("Oscuro")
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}

@Composable
private fun animatedThemeColor(targetValue: Color, label: String): Color {
    val color by animateColorAsState(
        targetValue = targetValue,
        animationSpec = tween(durationMillis = 240),
        label = label
    )
    return color
}

@Composable
private fun animateColorScheme(target: ColorScheme): ColorScheme {
    return target.copy(
        primary = animatedThemeColor(target.primary, "theme_primary"),
        primaryContainer = animatedThemeColor(target.primaryContainer, "theme_primary_container"),
        onPrimaryContainer = animatedThemeColor(target.onPrimaryContainer, "theme_on_primary_container"),
        secondary = animatedThemeColor(target.secondary, "theme_secondary"),
        secondaryContainer = animatedThemeColor(target.secondaryContainer, "theme_secondary_container"),
        onSecondaryContainer = animatedThemeColor(target.onSecondaryContainer, "theme_on_secondary_container"),
        tertiary = animatedThemeColor(target.tertiary, "theme_tertiary"),
        onTertiary = animatedThemeColor(target.onTertiary, "theme_on_tertiary"),
        background = animatedThemeColor(target.background, "theme_background"),
        onBackground = animatedThemeColor(target.onBackground, "theme_on_background"),
        surface = animatedThemeColor(target.surface, "theme_surface"),
        onSurface = animatedThemeColor(target.onSurface, "theme_on_surface"),
        surfaceVariant = animatedThemeColor(target.surfaceVariant, "theme_surface_variant"),
        onSurfaceVariant = animatedThemeColor(target.onSurfaceVariant, "theme_on_surface_variant"),
        outline = animatedThemeColor(target.outline, "theme_outline"),
        outlineVariant = animatedThemeColor(target.outlineVariant, "theme_outline_variant"),
        error = animatedThemeColor(target.error, "theme_error"),
        errorContainer = animatedThemeColor(target.errorContainer, "theme_error_container"),
        onErrorContainer = animatedThemeColor(target.onErrorContainer, "theme_on_error_container")
    )
}

@Composable
fun TendenciaShopTheme(
    themePreference: ThemePreference = ThemePreference.SYSTEM,
    content: @Composable () -> Unit
) {
    val isDark = when (themePreference) {
        ThemePreference.SYSTEM -> isSystemInDarkTheme()
        ThemePreference.LIGHT -> false
        ThemePreference.DARK -> true
    }

    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val activity = view.context.findActivity()
            if (activity != null) {
                val controller = WindowCompat.getInsetsController(activity.window, view)
                controller.isAppearanceLightStatusBars = !isDark
                controller.isAppearanceLightNavigationBars = !isDark
            }
        }
    }

    val targetScheme = if (isDark) DarkColorScheme else LightColorScheme
    val animatedScheme = animateColorScheme(targetScheme)

    val targetExtended = if (isDark) {
        TendenciaExtendedColors(
            success = SuccessDark,
            successContainer = SuccessContainerDark,
            warning = WarningDark,
            warningContainer = WarningContainerDark,
            whatsapp = WhatsAppGreen,
            cardBorder = WarmBorderDark,
            subtleSurface = ElevatedDark,
            heroOverlayStart = Color(0xFF0B0C0E).copy(alpha = 0.88f),
            heroOverlayEnd = TerracottaDark.copy(alpha = 0.45f)
        )
    } else {
        TendenciaExtendedColors(
            success = SuccessLight,
            successContainer = SuccessContainerLight,
            warning = WarningLight,
            warningContainer = WarningContainerLight,
            whatsapp = WhatsAppGreen,
            cardBorder = WarmBorderLight,
            subtleSurface = SandSurfaceVariant,
            heroOverlayStart = EspressoInk.copy(alpha = 0.80f),
            heroOverlayEnd = TerracottaDark.copy(alpha = 0.38f)
        )
    }

    val animatedExtended = TendenciaExtendedColors(
        success = animatedThemeColor(targetExtended.success, "ext_success"),
        successContainer = animatedThemeColor(targetExtended.successContainer, "ext_success_container"),
        warning = animatedThemeColor(targetExtended.warning, "ext_warning"),
        warningContainer = animatedThemeColor(targetExtended.warningContainer, "ext_warning_container"),
        whatsapp = targetExtended.whatsapp,
        cardBorder = animatedThemeColor(targetExtended.cardBorder, "ext_card_border"),
        subtleSurface = animatedThemeColor(targetExtended.subtleSurface, "ext_subtle_surface"),
        heroOverlayStart = targetExtended.heroOverlayStart,
        heroOverlayEnd = targetExtended.heroOverlayEnd
    )

    CompositionLocalProvider(LocalTendenciaColors provides animatedExtended) {
        MaterialTheme(
            colorScheme = animatedScheme,
            typography = TendenciaTypography,
            shapes = TendenciaShapes,
            content = content
        )
    }
}
