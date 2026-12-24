package com.aegiswg.vpn.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object AegisColors {
    val Background = Color(0xFF0A0E17)
    val Surface = Color(0xFF121927)
    val SurfaceElevated = Color(0xFF1A2336)
    val Border = Color(0xFF243049)

    val TextPrimary = Color(0xFFF1F5F9)
    val TextSecondary = Color(0xFF94A3B8)
    val TextMuted = Color(0xFF64748B)

    val Emerald = Color(0xFF10D98A)
    val EmeraldDim = Color(0xFF0B3B2B)
    val Indigo = Color(0xFF5B8CFF)
    val IndigoDim = Color(0xFF17274D)
    val Amber = Color(0xFFF59E0B)
    val AmberDim = Color(0xFF3A290D)
    val Coral = Color(0xFFF87171)
    val CoralDim = Color(0xFF3A161A)
    val Disconnected = Color(0xFF475569)
}

private val AegisColorScheme = darkColorScheme(
    primary = AegisColors.Emerald,
    onPrimary = Color(0xFF041F14),
    primaryContainer = AegisColors.EmeraldDim,
    onPrimaryContainer = AegisColors.Emerald,
    secondary = AegisColors.Indigo,
    onSecondary = Color.White,
    secondaryContainer = AegisColors.IndigoDim,
    onSecondaryContainer = AegisColors.TextPrimary,
    background = AegisColors.Background,
    onBackground = AegisColors.TextPrimary,
    surface = AegisColors.Surface,
    onSurface = AegisColors.TextPrimary,
    surfaceVariant = AegisColors.SurfaceElevated,
    onSurfaceVariant = AegisColors.TextSecondary,
    outline = AegisColors.Border,
    error = AegisColors.Coral,
    onError = Color(0xFF2B070B),
    errorContainer = AegisColors.CoralDim,
    onErrorContainer = AegisColors.Coral
)

private val AegisTypography = Typography(
    headlineMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Bold,
        fontSize = 26.sp,
        lineHeight = 32.sp,
        letterSpacing = (-0.5).sp
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        lineHeight = 26.sp
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        lineHeight = 22.sp
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 14.sp,
        lineHeight = 20.sp
    ),
    bodySmall = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Normal,
        fontSize = 12.sp,
        lineHeight = 16.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.Medium,
        fontSize = 12.sp,
        lineHeight = 16.sp
    )
)

@Composable
fun AegisTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = AegisColorScheme,
        typography = AegisTypography,
        content = content
    )
}
