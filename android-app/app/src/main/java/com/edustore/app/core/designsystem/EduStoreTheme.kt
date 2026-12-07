package com.edustore.app.core.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object EduColors {
    val PurplePrimary = Color(0xFF5B21B6)
    val PurpleVibrant = Color(0xFF6D28D9)
    val PurpleLight = Color(0xFFEDE9FE)
    val PurpleSurface = Color(0xFFF6F4FD)
    val AccentGold = Color(0xFFFACC15)
    val AccentGoldDark = Color(0xFFCA8A04)
    val PastelBlue = Color(0xFFEEF2FF)
    val PastelPink = Color(0xFFFDF2F8)
    val PastelGreen = Color(0xFFECFDF5)
    val PastelAmber = Color(0xFFFFF7ED)
    val TextDark = Color(0xFF0F172A)
    val TextMuted = Color(0xFF64748B)
    val Emerald = Color(0xFF059669)
    val Crimson = Color(0xFFDC2626)
}

private val EduLightScheme = lightColorScheme(
    primary = EduColors.PurpleVibrant,
    onPrimary = Color.White,
    primaryContainer = EduColors.PurpleLight,
    onPrimaryContainer = EduColors.PurplePrimary,
    secondary = EduColors.Emerald,
    onSecondary = Color.White,
    background = Color(0xFFF8F7FC),
    onBackground = EduColors.TextDark,
    surface = Color.White,
    onSurface = EduColors.TextDark,
    surfaceVariant = Color(0xFFF1EFFA),
    onSurfaceVariant = EduColors.TextMuted,
    outline = Color(0xFFE2E0F0),
    error = EduColors.Crimson
)

private val EduDarkScheme = darkColorScheme(
    primary = Color(0xFFA78BFA),
    onPrimary = Color(0xFF1E1038),
    primaryContainer = Color(0xFF3B1F70),
    onPrimaryContainer = Color(0xFFEDE9FE),
    secondary = Color(0xFF34D399),
    background = Color(0xFF0D0B14),
    onBackground = Color(0xFFF1F5F9),
    surface = Color(0xFF171424),
    onSurface = Color(0xFFF1F5F9),
    surfaceVariant = Color(0xFF231F36),
    onSurfaceVariant = Color(0xFFA1A1AA),
    outline = Color(0xFF332D4D),
    error = Color(0xFFF87171)
)

@Composable
fun EduStoreTheme(
    darkTheme: Boolean = false,
    content: @Composable () -> Unit
) {
    MaterialTheme(
        colorScheme = if (darkTheme) EduDarkScheme else EduLightScheme,
        content = content
    )
}
