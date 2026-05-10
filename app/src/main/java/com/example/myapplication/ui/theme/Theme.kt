package com.example.myapplication.ui.theme

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.ColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.ui.graphics.Color
import com.example.myapplication.data.ThemeManager

internal val LocalIsDark = compositionLocalOf { false }
private val Brand400 = Color(0xFF60A5FA)

public val ColorScheme.chipUnselectedBackground: Color
    @Composable get() = if (LocalIsDark.current) Slate700 else Slate100

public val ColorScheme.chipUnselectedText: Color
    @Composable get() = if (LocalIsDark.current) Slate400 else Slate500

public val ColorScheme.accountCardBackground: Color
    @Composable get() = if (LocalIsDark.current) SearchBarDarkBg else White

public val ColorScheme.screenBackground: Color
    @Composable get() = if (LocalIsDark.current) Color(0xFF293A4C) else Color(0xFFEEF4F7)

public val ColorScheme.searchBarBackground: Color
    @Composable get() = if (LocalIsDark.current) SearchBarDarkBg else White

public val ColorScheme.formCardBackground: Color
    @Composable get() = if (LocalIsDark.current) SearchBarDarkBg else White

public val ColorScheme.formInputBackground: Color
    @Composable get() = if (LocalIsDark.current) SearchBarDarkBg else White

public val ColorScheme.formInputText: Color
    @Composable get() = if (LocalIsDark.current) White else Color(0xFF333333)

public val ColorScheme.formPlaceholder: Color
    @Composable get() = if (LocalIsDark.current) Slate400 else Color(0xFFCCCCCC)

public val ColorScheme.formLabel: Color
    @Composable get() = if (LocalIsDark.current) Slate400 else Color(0xFF666666)

public val ColorScheme.formBorder: Color
    @Composable get() = if (LocalIsDark.current) Slate600 else Color(0xFFF0F0F0)

@Composable
fun searchBarBg(): Color = if (LocalIsDark.current) SearchBarDarkBg else White

@Composable
fun formInputTextColor(): Color = MaterialTheme.colorScheme.formInputText

@Composable
fun formPlaceholderColor(): Color = MaterialTheme.colorScheme.formPlaceholder

private val LightColorScheme = lightColorScheme(
    primary   = Brand600,
    onPrimary = White,
    primaryContainer = Brand100,
    onPrimaryContainer = Brand700,
    secondary = Slate400,
    onSecondary = White,
    background = Color(0xFFEEF4F7),
    onBackground = Slate800,
    surface = Color.Transparent,
    onSurface = Slate800,
    surfaceVariant = Slate100,
    onSurfaceVariant = Slate500,
    outline = Slate200,
    outlineVariant = Slate300,
    error = Color(0xFFFF4B4B),
    onError = White,
    errorContainer = Color(0xFFFFE5E5),
    onErrorContainer = Color(0xFFB91C1C),
    tertiary = BrandGreen500,
    onTertiary = White,
    tertiaryContainer = BrandGreen50,
    onTertiaryContainer = Color(0xFF064E3B),
    inverseSurface = Slate800,
    inverseOnSurface = Slate100,
    inversePrimary = Brand400,
    surfaceTint = Brand500,
)

private val DarkColorScheme = darkColorScheme(
    primary   = Brand400,
    onPrimary = Slate900,
    primaryContainer = Brand700,
    onPrimaryContainer = Brand100,
    secondary = Slate400,
    onSecondary = Slate900,
    background = Color(0xFF293A4C),
    onBackground = Slate100,
    surface = Color.Transparent,
    onSurface = Slate100,
    surfaceVariant = Slate700,
    onSurfaceVariant = Slate400,
    outline = Slate600,
    outlineVariant = Slate500,
    error = Color(0xFFFF6B6B),
    onError = Slate900,
    errorContainer = Color(0xFF7F1D1D),
    onErrorContainer = Color(0xFFFEE2E2),
    tertiary = Color(0xFF34D399),
    onTertiary = Slate900,
    tertiaryContainer = Color(0xFF064E3B),
    onTertiaryContainer = Color(0xFFA7F3D0),
    inverseSurface = Slate100,
    inverseOnSurface = Slate800,
    inversePrimary = Brand600,
    surfaceTint = Brand400,
)

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    val isDarkTheme by ThemeManager.isDarkThemeFlow().collectAsState()
    val effectiveDark = when {
        isDarkTheme != null -> isDarkTheme!!
        else -> isSystemInDarkTheme()
    }
    val colorScheme = if (effectiveDark) DarkColorScheme else LightColorScheme
    CompositionLocalProvider(LocalIsDark provides effectiveDark) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content
        )
    }
}
