package com.medicare.android.core.designsystem

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Typography
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

private val Green = Color(0xFF237D6C)
private val Ink = Color(0xFF253532)
private val Surface = Color(0xFFF7F9F7)
private val LightScheme = lightColorScheme(
    primary = Green,
    onPrimary = Color.White,
    background = Surface,
    onBackground = Ink,
    surface = Color.White,
    onSurface = Ink,
)

@Composable
fun MedicareTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) darkColorScheme(primary = Color(0xFF8DD5C2)) else LightScheme,
        typography = Typography(),
        content = content,
    )
}
