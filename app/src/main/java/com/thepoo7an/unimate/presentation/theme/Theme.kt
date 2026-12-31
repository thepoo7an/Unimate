package com.thepoo7an.unimate.presentation.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.thepoo7an.unimate.domain.model.ThemeMode

private val UniMateDarkColorScheme = darkColorScheme(
    primary = SilverPrimary,
    onPrimary = SilverOnPrimary,
    primaryContainer = SilverPrimaryContainer,
    onPrimaryContainer = SilverOnPrimaryContainer,
    secondary = IceBlueSecondary,
    onSecondary = IceBlueOnSecondary,
    secondaryContainer = IceBlueSecondaryContainer,
    onSecondaryContainer = IceBlueOnSecondaryContainer,
    tertiary = EmeraldTertiaryDark,
    onTertiary = EmeraldOnTertiaryDark,
    tertiaryContainer = EmeraldTertiaryContainerDark,
    onTertiaryContainer = EmeraldOnTertiaryContainerDark,
    background = CharcoalBackground,
    onBackground = CharcoalTextPrimary,
    surface = CharcoalSurface,
    onSurface = CharcoalTextPrimary,
    surfaceVariant = CharcoalSurfaceVariant,
    onSurfaceVariant = CharcoalTextSecondary,
    surfaceContainerLowest = CharcoalSurfaceContainerLowest,
    surfaceContainerLow = CharcoalSurfaceContainerLow,
    surfaceContainer = CharcoalSurfaceContainer,
    surfaceContainerHigh = CharcoalSurfaceContainerHigh,
    surfaceContainerHighest = CharcoalSurfaceContainerHighest,
    outline = CharcoalOutline,
    error = DarkError,
    errorContainer = DarkErrorContainer,
    onErrorContainer = DarkOnErrorContainer
)

private val UniMateLightColorScheme = lightColorScheme(
    primary = SoftBluePrimary,
    onPrimary = SoftBlueOnPrimary,
    primaryContainer = SoftBluePrimaryContainer,
    onPrimaryContainer = SoftBlueOnPrimaryContainer,
    secondary = SlateBlueSecondary,
    onSecondary = SlateBlueOnSecondary,
    secondaryContainer = SlateBlueSecondaryContainer,
    onSecondaryContainer = SlateBlueOnSecondaryContainer,
    tertiary = EmeraldTertiaryLight,
    onTertiary = EmeraldOnTertiaryLight,
    tertiaryContainer = EmeraldTertiaryContainerLight,
    onTertiaryContainer = EmeraldOnTertiaryContainerLight,
    background = MistBackground,
    onBackground = LightTextPrimary,
    surface = PureWhiteSurface,
    onSurface = LightTextPrimary,
    surfaceVariant = SoftGraySurfaceVariant,
    onSurfaceVariant = LightTextSecondary,
    surfaceContainerLowest = SoftGrayContainerLowest,
    surfaceContainerLow = SoftGrayContainerLow,
    surfaceContainer = SoftGrayContainer,
    surfaceContainerHigh = SoftGrayContainerHigh,
    surfaceContainerHighest = SoftGrayContainerHighest,
    outline = LightOutline,
    error = LightError,
    errorContainer = LightErrorContainer,
    onErrorContainer = LightOnErrorContainer
)

@Composable
fun UniMateTheme(
    themeMode: ThemeMode = ThemeMode.SYSTEM,
    content: @Composable () -> Unit
) {
    val useDarkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.DARK -> true
        ThemeMode.LIGHT -> false
    }

    val colorScheme = if (useDarkTheme) UniMateDarkColorScheme else UniMateLightColorScheme
    val view = LocalView.current
    if (!view.isInEditMode) {
        SideEffect {
            val window = view.context.findActivity()?.window ?: return@SideEffect
            val insetsController = WindowCompat.getInsetsController(window, view)
            insetsController.isAppearanceLightStatusBars = !useDarkTheme
            insetsController.isAppearanceLightNavigationBars = !useDarkTheme
        }
    }

    MaterialTheme(
        colorScheme = colorScheme,
        typography = UniMateTypography,
        shapes = UniMateShapes,
        content = content
    )
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
