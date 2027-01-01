package com.apptrace.core.ui.theme

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import com.apptrace.domain.model.AppTraceThemeMode
import java.util.Locale

enum class AppTraceTone { SUCCESS, WARNING, INFO, ERROR }

data class AppTracePalette(
    val isDark: Boolean,
    val primary: Color,
    val onPrimary: Color,
    val primaryContainer: Color,
    val background: Color,
    val surface: Color,
    val surfaceContainerLow: Color,
    val surfaceContainer: Color,
    val onSurface: Color,
    val onSurfaceVariant: Color,
    val outlineVariant: Color,
    val disabledContainerColor: Color = if (isDark) Color(0xFF2C303D) else Color(0xFFE2E4EE),
    val disabledContentColor: Color = if (isDark) Color(0xFF8C92A8) else Color(0xFF6B7082),
    val success: Color,
    val successSoft: Color,
    val warning: Color,
    val warningSoft: Color,
    val info: Color,
    val infoSoft: Color,
    val error: Color,
    val errorSoft: Color,
    val primaryTint: Color = if (isDark) Color(0xFF1B2440) else Color(0xFFEFF4FF),
    val onPrimaryTint: Color = primary,
    val onPrimaryContainer: Color = onPrimary,
    val secondary: Color = if (isDark) Color(0xFFFFB599) else Color(0xFF9E3100),
    val onSecondary: Color = if (isDark) Color(0xFF5D1900) else Color(0xFFFFFFFF),
    val secondarySoft: Color = if (isDark) Color(0xFF422114) else Color(0xFFFFEDE7),
    val onErrorSoft: Color = error,
    val surfaceContainerLowest: Color = surface,
    val surfaceContainerHigh: Color = if (isDark) Color(0xFF32343E) else Color(0xFFE1E1EE),
    val inverseSurface: Color = if (isDark) Color(0xFFE1E1EE) else Color(0xFF191B24),
    val inverseOnSurface: Color = if (isDark) Color(0xFF191B24) else Color(0xFFF7F8FC),
) {
    /** Standard foreground tint for icons and text placed on the top app bar header. */
    val headerIconTint: Color
        get() = if (isDark) onSurface else onPrimary

    fun toneFg(tone: AppTraceTone): Color = when (tone) {
        AppTraceTone.SUCCESS -> success
        AppTraceTone.WARNING -> warning
        AppTraceTone.INFO -> info
        AppTraceTone.ERROR -> error
    }

    fun toneBg(tone: AppTraceTone): Color = when (tone) {
        AppTraceTone.SUCCESS -> successSoft
        AppTraceTone.WARNING -> warningSoft
        AppTraceTone.INFO -> infoSoft
        AppTraceTone.ERROR -> errorSoft
    }

    fun methodColor(method: String): Color = when (method.uppercase(Locale.US)) {
        "GET" -> info
        "POST" -> success
        "PUT", "PATCH" -> warning
        "DELETE" -> error
        else -> primary
    }

    companion object {
        val Light = AppTracePalette(
            isDark = false,
            primary = Color(0xFF004CCD),
            onPrimary = Color(0xFFFFFFFF),
            primaryContainer = Color(0xFF0F62FE),
            onPrimaryContainer = Color(0xFFF3F3FF),
            background = Color(0xFFF7F8FC),
            surface = Color(0xFFFFFFFF),
            surfaceContainerLow = Color(0xFFF2F3FF),
            surfaceContainer = Color(0xFFECEDFA),
            onSurface = Color(0xFF191B24),
            onSurfaceVariant = Color(0xFF424656),
            outlineVariant = Color(0xFFC3C6D8),
            success = Color(0xFF047857),
            successSoft = Color(0xFFECFDF5),
            warning = Color(0xFFB45309),
            warningSoft = Color(0xFFFFFBEB),
            info = Color(0xFF0369A1),
            infoSoft = Color(0xFFF0F9FF),
            error = Color(0xFFBA1A1A),
            errorSoft = Color(0xFFFEF2F2),
        )

        val Dark = AppTracePalette(
            isDark = true,
            primary = Color(0xFFB4C5FF),
            onPrimary = Color(0xFF002979),
            primaryContainer = Color(0xFF0F62FE),
            onPrimaryContainer = Color(0xFFF3F3FF),
            background = Color(0xFF11131C),
            surface = Color(0xFF191B24),
            surfaceContainerLow = Color(0xFF1D1F28),
            surfaceContainer = Color(0xFF272A33),
            onSurface = Color(0xFFE1E1EE),
            onSurfaceVariant = Color(0xFFC3C6D8),
            outlineVariant = Color(0xFF424656),
            success = Color(0xFF34D399),
            successSoft = Color(0xFF0F2922),
            warning = Color(0xFFFBBF24),
            warningSoft = Color(0xFF2D220D),
            info = Color(0xFF38BDF8),
            infoSoft = Color(0xFF0F2433),
            error = Color(0xFFFFB4AB),
            errorSoft = Color(0xFF2F171A),
        )
    }
}

val LocalAppTracePalette = staticCompositionLocalOf { AppTracePalette.Light }

@Composable
fun AppTraceTheme(
    themeMode: AppTraceThemeMode = AppTraceThemeMode.SYSTEM,
    lightPalette: AppTracePalette = AppTracePalette.Light,
    darkPalette: AppTracePalette = AppTracePalette.Dark,
    content: @Composable () -> Unit,
) {
    val dark = when (themeMode) {
        AppTraceThemeMode.DARK -> true
        AppTraceThemeMode.LIGHT -> false
        AppTraceThemeMode.SYSTEM -> isSystemInDarkTheme()
    }
    val palette = if (dark) darkPalette else lightPalette
    val colorScheme = if (dark) {
        darkColorScheme(
            primary = palette.primary,
            onPrimary = palette.onPrimary,
            primaryContainer = palette.primaryContainer,
            onPrimaryContainer = palette.onPrimaryContainer,
            secondary = palette.secondary,
            onSecondary = palette.onSecondary,
            background = palette.background,
            surface = palette.surface,
            onSurface = palette.onSurface,
            error = palette.error,
        )
    } else {
        lightColorScheme(
            primary = palette.primary,
            onPrimary = palette.onPrimary,
            primaryContainer = palette.primaryContainer,
            onPrimaryContainer = palette.onPrimaryContainer,
            secondary = palette.secondary,
            onSecondary = palette.onSecondary,
            background = palette.background,
            surface = palette.surface,
            onSurface = palette.onSurface,
            error = palette.error,
        )
    }
    CompositionLocalProvider(value = LocalAppTracePalette provides palette) {
        MaterialTheme(
            colorScheme = colorScheme,
            typography = AppTraceTypography,
            content = content,
        )
    }
}

/**
 * Dynamically updates status bar and navigation bar icon contrast from the actual
 * background colors drawn behind them: light background -> dark icons, dark background -> light icons.
 */
@Composable
fun SyncSystemBarIcons(
    statusBarBackground: Color,
    navigationBarBackground: Color,
) {
    val view = LocalView.current
    if (!view.isInEditMode) {
        val useDarkStatusIcons = statusBarBackground.luminance() > 0.5f
        val useDarkNavIcons = navigationBarBackground.luminance() > 0.5f
        SideEffect {
            val window = view.context.findHostActivity()?.window ?: return@SideEffect
            val controller = WindowCompat.getInsetsController(window, view)
            controller.isAppearanceLightStatusBars = useDarkStatusIcons
            controller.isAppearanceLightNavigationBars = useDarkNavIcons
        }
    }
}

private fun Context.findHostActivity(): Activity? {
    var current: Context? = this
    while (current is ContextWrapper) {
        if (current is Activity) return current
        current = current.baseContext
    }
    return null
}
