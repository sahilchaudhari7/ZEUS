package com.zeus.tracker.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp

object ZeusColors {
    val Obsidian = Color(0xFF08090C)
    val Charcoal = Color(0xFF14161C)
    val CharcoalLight = Color(0xFF1D2028)
    val Gold = Color(0xFFD8B97A)
    val GoldSoft = Color(0xFFEAD4A6)
    val IceBlue = Color(0xFF8BC9E8)
    val Ivory = Color(0xFFF2EFE9)
    val Muted = Color(0xFF8F95A4)
    val Danger = Color(0xFFE07A7A)
    val Hairline = Color(0x26D8B97A)
    val IceHairline = Color(0x338BC9E8)
}

private val ZeusTypography = Typography(
    displayLarge = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 40.sp,
        letterSpacing = 1.2.sp,
        color = ZeusColors.Ivory
    ),
    headlineMedium = TextStyle(
        fontFamily = FontFamily.Serif,
        fontWeight = FontWeight.Medium,
        fontSize = 26.sp,
        color = ZeusColors.Ivory
    ),
    titleLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 20.sp,
        color = ZeusColors.Ivory
    ),
    titleMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 16.sp,
        color = ZeusColors.Ivory
    ),
    bodyLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 16.sp,
        color = ZeusColors.Ivory
    ),
    bodyMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 14.sp,
        color = ZeusColors.Muted
    ),
    labelLarge = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontWeight = FontWeight.SemiBold,
        fontSize = 14.sp,
        letterSpacing = 0.4.sp
    ),
    labelMedium = TextStyle(
        fontFamily = FontFamily.SansSerif,
        fontSize = 12.sp,
        letterSpacing = 0.8.sp,
        color = ZeusColors.Muted
    )
)

@Composable
fun ZeusTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = darkColorScheme(
            primary = ZeusColors.Gold,
            onPrimary = ZeusColors.Obsidian,
            secondary = ZeusColors.IceBlue,
            onSecondary = ZeusColors.Obsidian,
            background = ZeusColors.Obsidian,
            onBackground = ZeusColors.Ivory,
            surface = ZeusColors.Charcoal,
            onSurface = ZeusColors.Ivory,
            surfaceVariant = ZeusColors.CharcoalLight,
            onSurfaceVariant = ZeusColors.Muted,
            error = ZeusColors.Danger,
            onError = ZeusColors.Obsidian,
            outline = ZeusColors.Hairline
        ),
        typography = ZeusTypography,
        content = content
    )
}
