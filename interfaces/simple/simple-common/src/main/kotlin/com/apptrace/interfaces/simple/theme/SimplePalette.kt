package com.apptrace.interfaces.simple.theme

import androidx.compose.ui.graphics.Color
import com.apptrace.core.ui.theme.AppTracePalette

/**
 * Exact Stitch "AppTrace Simple" calm teal palettes for Light and Dark modes.
 * Kept inside the `:interfaces:simple` module so removing this interface leaves zero orphan tokens.
 */
object SimplePalette {
    val Light = AppTracePalette(
        isDark = false,
        primary = Color(0xFF005C55),
        onPrimary = Color(0xFFFFFFFF),
        primaryContainer = Color(0xFF0F766E),
        onPrimaryContainer = Color(0xFFA3FAEF),
        background = Color(0xFFF8FAF9),
        surface = Color(0xFFF8FAF9),
        surfaceContainerLow = Color(0xFFF2F4F3),
        surfaceContainer = Color(0xFFECEEED),
        onSurface = Color(0xFF191C1C),
        onSurfaceVariant = Color(0xFF444747),
        outlineVariant = Color(0xFFD9E5E2),
        disabledContainerColor = Color(0xFFE6E9E8),
        disabledContentColor = Color(0xFF6E7977),
        success = Color(0xFF047857),
        successSoft = Color(0xFFD1FAE5),
        warning = Color(0xFFB45309),
        warningSoft = Color(0xFFFEF3C7),
        info = Color(0xFF005C55),
        infoSoft = Color(0xFFE8F3F0),
        error = Color(0xFFBA1A1A),
        errorSoft = Color(0xFFFFDAD6),
        onErrorSoft = Color(0xFF93000A),
        primaryTint = Color(0xFFE8F3F0),
        onPrimaryTint = Color(0xFF003733),
        secondary = Color(0xFFA73A00),
        onSecondary = Color(0xFFFFFFFF),
        secondarySoft = Color(0xFFFFEDE7),
        surfaceContainerLowest = Color(0xFFFFFFFF),
        surfaceContainerHigh = Color(0xFFE6E9E8),
        inverseSurface = Color(0xFF191C1C),
        inverseOnSurface = Color(0xFFEFF1F0),
    )

    val Dark = AppTracePalette(
        isDark = true,
        primary = Color(0xFF80D5CB),
        onPrimary = Color(0xFF003733),
        primaryContainer = Color(0xFF0F766E),
        onPrimaryContainer = Color(0xFFA3FAEF),
        background = Color(0xFF111414),
        surface = Color(0xFF111414),
        surfaceContainerLow = Color(0xFF1D2020),
        surfaceContainer = Color(0xFF272B2A),
        onSurface = Color(0xFFE1E3E2),
        onSurfaceVariant = Color(0xFFBDC9C6),
        outlineVariant = Color(0xFF3E4947),
        disabledContainerColor = Color(0xFF323535),
        disabledContentColor = Color(0xFF889391),
        success = Color(0xFF6EE7B7),
        successSoft = Color(0xFF064E3B),
        warning = Color(0xFFFCD34D),
        warningSoft = Color(0xFF78350F),
        info = Color(0xFF80D5CB),
        infoSoft = Color(0xFF1E2D2B),
        error = Color(0xFFFFB4AB),
        errorSoft = Color(0xFF93000A),
        onErrorSoft = Color(0xFFFFDAD6),
        primaryTint = Color(0xFF1E2D2B),
        onPrimaryTint = Color(0xFF80D5CB),
        secondary = Color(0xFFFFB599),
        onSecondary = Color(0xFF5A1C00),
        secondarySoft = Color(0xFF5A1C00),
        surfaceContainerLowest = Color(0xFF191C1C),
        surfaceContainerHigh = Color(0xFF323535),
        inverseSurface = Color(0xFFE1E3E2),
        inverseOnSurface = Color(0xFF191C1C),
    )
}
