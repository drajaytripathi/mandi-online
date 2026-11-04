package com.mandionline.app.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

/** Style "B home + C price board": farm green for actions, mandi brown/amber for the rate board. */
object MandiColors {
    val Green = Color(0xFF3B6D11)
    val GreenDark = Color(0xFF27500A)
    val GreenLight = Color(0xFFEAF3DE)
    val Brown = Color(0xFF633806)
    val Amber = Color(0xFFBA7517)
    val AmberLight = Color(0xFFFAEEDA)
    val AmberMid = Color(0xFFFAC775)
    val Coral = Color(0xFF712B13)
    val CoralLight = Color(0xFFFAECE7)
    val Gray = Color(0xFF5F5E5A)
    val GrayLight = Color(0xFFF1EFE8)
    val Border = Color(0xFFD3D1C7)
}

private val Scheme = lightColorScheme(
    primary = MandiColors.Green,
    onPrimary = Color.White,
    primaryContainer = MandiColors.GreenLight,
    onPrimaryContainer = MandiColors.GreenDark,
    secondary = MandiColors.Brown,
    onSecondary = MandiColors.AmberLight,
    secondaryContainer = MandiColors.AmberLight,
    onSecondaryContainer = MandiColors.Brown,
    background = Color.White,
    surface = Color.White,
    surfaceVariant = MandiColors.GrayLight,
    outline = MandiColors.Border,
)

@Composable
fun MandiTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = Scheme, content = content)
}
