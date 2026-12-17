package com.medicare.android.core.designsystem

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

object MedicareColors {
    val Primary = Color(0xFF237D6C)
    val PrimaryDark = Color(0xFF145D50)
    val Mint = Color(0xFFDCEFE8)
    val MintSoft = Color(0xFFEAF6F0)
    val Background = Color(0xFFF7F9F7)
    val Surface = Color.White
    val DeepInk = Color(0xFF23443C)
    val Ink = Color(0xFF253532)
    val Muted = Color(0xFF72837E)
    val Line = Color(0xFFE4EBE7)
    val Peach = Color(0xFFFBE7D5)
    val Lilac = Color(0xFFE9E5F6)
    val SuccessSoft = Color(0xFFE6F4ED)
    val WarnSoft = Color(0xFFFBF0DD)
    val Warn = Color(0xFF9F6F28)
    val DangerSoft = Color(0xFFFFF0EC)
    val Danger = Color(0xFF9C3B2F)
}

private val LightScheme = lightColorScheme(
    primary = MedicareColors.Primary,
    onPrimary = Color.White,
    primaryContainer = MedicareColors.Mint,
    onPrimaryContainer = MedicareColors.DeepInk,
    secondary = MedicareColors.PrimaryDark,
    onSecondary = Color.White,
    secondaryContainer = MedicareColors.Mint,
    onSecondaryContainer = MedicareColors.PrimaryDark,
    background = MedicareColors.Background,
    onBackground = MedicareColors.Ink,
    surface = MedicareColors.Surface,
    onSurface = MedicareColors.Ink,
    surfaceVariant = MedicareColors.MintSoft,
    onSurfaceVariant = MedicareColors.Muted,
    outline = MedicareColors.Line,
)

@Composable
fun MedicareTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = LightScheme,
        typography = Typography(),
        content = content,
    )
}
