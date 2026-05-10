package com.example.myapplication.ui.theme

import android.graphics.Color as AndroidColor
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
import com.example.myapplication.data.RemoteColorManager
import com.example.myapplication.data.ThemeManager

internal val LocalIsDark = compositionLocalOf { false }
internal val LocalRemoteColors = compositionLocalOf<Map<String, String>> { emptyMap() }

private val Brand400 = Color(0xFF60A5FA)

/** 从远程颜色配置中获取颜色，不存在则返回默认值 */
@Composable
private fun remoteColor(key: String, default: Color): Color {
    val hex = LocalRemoteColors.current[key] ?: return default
    return try {
        Color(AndroidColor.parseColor(hex))
    } catch (_: Exception) {
        default
    }
}

// ====== ColorScheme 扩展属性 ======

public val ColorScheme.chipUnselectedBackground: Color
    @Composable get() = remoteColor("chipUnselectedBg", if (LocalIsDark.current) Slate700 else Slate100)

public val ColorScheme.chipUnselectedText: Color
    @Composable get() = remoteColor("chipUnselectedText", if (LocalIsDark.current) Slate400 else Slate500)

public val ColorScheme.accountCardBackground: Color
    @Composable get() = remoteColor("cardBackground", if (LocalIsDark.current) SearchBarDarkBg else White)

public val ColorScheme.screenBackground: Color
    @Composable get() = remoteColor("screenBackground", if (LocalIsDark.current) Color(0xFF293A4C) else Color(0xFFEEF4F7))

public val ColorScheme.searchBarBackground: Color
    @Composable get() = remoteColor("searchBarBackground", if (LocalIsDark.current) SearchBarDarkBg else White)

public val ColorScheme.formCardBackground: Color
    @Composable get() = remoteColor("cardBackground", if (LocalIsDark.current) SearchBarDarkBg else White)

public val ColorScheme.formInputBackground: Color
    @Composable get() = remoteColor("cardBackground", if (LocalIsDark.current) SearchBarDarkBg else White)

public val ColorScheme.formInputText: Color
    @Composable get() = remoteColor("formInputText", if (LocalIsDark.current) White else Color(0xFF333333))

public val ColorScheme.formPlaceholder: Color
    @Composable get() = remoteColor("formPlaceholder", if (LocalIsDark.current) Slate400 else Color(0xFFCCCCCC))

public val ColorScheme.formLabel: Color
    @Composable get() = remoteColor("formLabel", if (LocalIsDark.current) Slate400 else Color(0xFF666666))

public val ColorScheme.formBorder: Color
    @Composable get() = remoteColor("formBorder", if (LocalIsDark.current) Slate600 else Color(0xFFF0F0F0))

// ====== 传统函数（兼容旧调用） ======

@Composable
fun searchBarBg(): Color = remoteColor("searchBarBackground", if (LocalIsDark.current) SearchBarDarkBg else White)

@Composable
fun formInputTextColor(): Color = MaterialTheme.colorScheme.formInputText

@Composable
fun formPlaceholderColor(): Color = MaterialTheme.colorScheme.formPlaceholder

// ====== 构建动态 ColorScheme ======

@Composable
private fun buildColorScheme(isDark: Boolean): ColorScheme {
    val remoteMap = LocalRemoteColors.current

    fun c(key: String, default: Color): Color {
        val hex = remoteMap[key] ?: return default
        return try {
            Color(AndroidColor.parseColor(hex))
        } catch (_: Exception) {
            default
        }
    }

    return if (isDark) {
        darkColorScheme(
            primary = c("primary", Brand400),
            onPrimary = c("onPrimary", Slate900),
            primaryContainer = c("primaryContainer", Brand700),
            onPrimaryContainer = c("onPrimaryContainer", Brand100),
            secondary = c("secondary", Slate400),
            onSecondary = c("onSecondary", Slate900),
            background = c("background", Color(0xFF293A4C)),
            onBackground = c("onBackground", Slate100),
            surface = c("surface", Color.Transparent),
            onSurface = c("onSurface", Slate100),
            surfaceVariant = c("surfaceVariant", Slate700),
            onSurfaceVariant = c("onSurfaceVariant", Slate400),
            outline = c("outline", Slate600),
            outlineVariant = c("outlineVariant", Slate500),
            error = c("error", Color(0xFFFF6B6B)),
            onError = c("onError", Slate900),
            errorContainer = c("errorContainer", Color(0xFF7F1D1D)),
            onErrorContainer = c("onErrorContainer", Color(0xFFFEE2E2)),
            tertiary = c("tertiary", Color(0xFF34D399)),
            onTertiary = c("onTertiary", Slate900),
            tertiaryContainer = c("tertiaryContainer", Color(0xFF064E3B)),
            onTertiaryContainer = c("onTertiaryContainer", Color(0xFFA7F3D0)),
            inverseSurface = c("inverseSurface", Slate100),
            inverseOnSurface = c("inverseOnSurface", Slate800),
            inversePrimary = c("inversePrimary", Brand600),
            surfaceTint = c("surfaceTint", Brand400),
        )
    } else {
        lightColorScheme(
            primary = c("primary", Brand600),
            onPrimary = c("onPrimary", White),
            primaryContainer = c("primaryContainer", Brand100),
            onPrimaryContainer = c("onPrimaryContainer", Brand700),
            secondary = c("secondary", Slate400),
            onSecondary = c("onSecondary", White),
            background = c("background", Color(0xFFEEF4F7)),
            onBackground = c("onBackground", Slate800),
            surface = c("surface", Color.Transparent),
            onSurface = c("onSurface", Slate800),
            surfaceVariant = c("surfaceVariant", Slate100),
            onSurfaceVariant = c("onSurfaceVariant", Slate500),
            outline = c("outline", Slate200),
            outlineVariant = c("outlineVariant", Slate300),
            error = c("error", Color(0xFFFF4B4B)),
            onError = c("onError", White),
            errorContainer = c("errorContainer", Color(0xFFFFE5E5)),
            onErrorContainer = c("onErrorContainer", Color(0xFFB91C1C)),
            tertiary = c("tertiary", BrandGreen500),
            onTertiary = c("onTertiary", White),
            tertiaryContainer = c("tertiaryContainer", BrandGreen50),
            onTertiaryContainer = c("onTertiaryContainer", Color(0xFF064E3B)),
            inverseSurface = c("inverseSurface", Slate800),
            inverseOnSurface = c("inverseOnSurface", Slate100),
            inversePrimary = c("inversePrimary", Brand400),
            surfaceTint = c("surfaceTint", Brand500),
        )
    }
}

// ====== 主题入口 ======

@Composable
fun MyApplicationTheme(
    content: @Composable () -> Unit
) {
    val isDarkTheme by ThemeManager.isDarkThemeFlow().collectAsState()
    val remoteConfig by RemoteColorManager.config.collectAsState()
    val effectiveDark = when {
        isDarkTheme != null -> isDarkTheme!!
        else -> isSystemInDarkTheme()
    }
    val remoteMap = if (effectiveDark) remoteConfig.dark else remoteConfig.light

    CompositionLocalProvider(
        LocalIsDark provides effectiveDark,
        LocalRemoteColors provides remoteMap,
    ) {
        val colorScheme = buildColorScheme(effectiveDark)
        MaterialTheme(
            colorScheme = colorScheme,
            typography = Typography,
            content = content,
        )
    }
}
