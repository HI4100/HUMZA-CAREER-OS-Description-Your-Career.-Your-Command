package com.krypticslade.humzacareer.ui

import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val Ink = Color(0xFF080B0A)
val Panel = Color(0xFF111715)
val PanelSoft = Color(0xFF17211D)
val Emerald = Color(0xFF20D98A)
val EmeraldDeep = Color(0xFF0F9E63)
val TextPrimary = Color(0xFFF1F6F3)
val TextMuted = Color(0xFF9BAAA2)
val Line = Color(0xFF26332D)
val Amber = Color(0xFFFFC46B)
val RedSoft = Color(0xFFFF7777)
val BlueSoft = Color(0xFF86B9FF)

private val CareerColors = darkColorScheme(
    primary = Emerald,
    onPrimary = Color(0xFF062014),
    secondary = Color(0xFF8BE7BC),
    background = Ink,
    onBackground = TextPrimary,
    surface = Panel,
    onSurface = TextPrimary,
    surfaceVariant = PanelSoft,
    onSurfaceVariant = TextMuted,
    outline = Line,
    error = RedSoft
)

@Composable
fun HumzaTheme(content: @Composable () -> Unit) {
    MaterialTheme(colorScheme = CareerColors, content = content)
}
