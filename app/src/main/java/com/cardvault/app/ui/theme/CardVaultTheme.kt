package com.cardvault.app.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import com.cardvault.app.data.preferences.AppTheme

@Immutable
data class CardVaultColors(
    val background: Color,
    val surface: Color,
    val primaryText: Color,
    val secondaryText: Color,
    val border: Color,
    val mutedSurface: Color
)

val LocalCardVaultColors = staticCompositionLocalOf {
    CardVaultColors(
        background = LightBackground,
        surface = LightSurface,
        primaryText = LightPrimaryText,
        secondaryText = LightSecondaryText,
        border = LightBorder,
        mutedSurface = LightMutedSurface
    )
}

private val LightColorScheme = lightColorScheme(
    primary = LightPrimaryText,
    onPrimary = LightSurface,
    background = LightBackground,
    onBackground = LightPrimaryText,
    surface = LightSurface,
    onSurface = LightPrimaryText,
    surfaceVariant = LightMutedSurface,
    onSurfaceVariant = LightSecondaryText,
    outline = LightBorder,
    outlineVariant = LightBorder
)

private val DarkColorScheme = darkColorScheme(
    primary = DarkPrimaryText,
    onPrimary = DarkSurface,
    background = DarkBackground,
    onBackground = DarkPrimaryText,
    surface = DarkSurface,
    onSurface = DarkPrimaryText,
    surfaceVariant = DarkMutedSurface,
    onSurfaceVariant = DarkSecondaryText,
    outline = DarkBorder,
    outlineVariant = DarkBorder
)

@Composable
fun CardVaultTheme(
    appTheme: AppTheme = AppTheme.SYSTEM,
    content: @Composable () -> Unit
) {
    val darkTheme = when (appTheme) {
        AppTheme.SYSTEM -> isSystemInDarkTheme()
        AppTheme.LIGHT -> false
        AppTheme.DARK -> true
    }

    val colorScheme = if (darkTheme) DarkColorScheme else LightColorScheme
    val customColors = if (darkTheme) {
        CardVaultColors(
            background = DarkBackground,
            surface = DarkSurface,
            primaryText = DarkPrimaryText,
            secondaryText = DarkSecondaryText,
            border = DarkBorder,
            mutedSurface = DarkMutedSurface
        )
    } else {
        CardVaultColors(
            background = LightBackground,
            surface = LightSurface,
            primaryText = LightPrimaryText,
            secondaryText = LightSecondaryText,
            border = LightBorder,
            mutedSurface = LightMutedSurface
        )
    }

    CompositionLocalProvider(LocalCardVaultColors provides customColors) {
        MaterialTheme(
            colorScheme = colorScheme,
            content = content
        )
    }
}
