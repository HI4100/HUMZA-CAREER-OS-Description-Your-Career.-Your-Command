package com.krypticslade.humzacareer.ui

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color

/**
 * Snapshot-backed palette keeps the existing Compose screens in sync when the
 * user changes appearance from Settings.
 */
object HcoPalette {
    var isLight by mutableStateOf(true)
}

private val DeepGreen = Color(0xFF087A49)
private val BrightGreen = Color(0xFF16A765)

val Ink: Color get() = if (HcoPalette.isLight) Color(0xFFF5F8F5) else Color(0xFF080B0A)
val Panel: Color get() = if (HcoPalette.isLight) Color(0xFFFFFFFF) else Color(0xFF111715)
val PanelSoft: Color get() = if (HcoPalette.isLight) Color(0xFFEAF4ED) else Color(0xFF17211D)
val Emerald: Color get() = if (HcoPalette.isLight) DeepGreen else Color(0xFF20D98A)
val EmeraldDeep: Color get() = if (HcoPalette.isLight) Color(0xFF06643D) else Color(0xFF0F9E63)
val TextPrimary: Color get() = if (HcoPalette.isLight) Color(0xFF14231A) else Color(0xFFF1F6F3)
val TextMuted: Color get() = if (HcoPalette.isLight) Color(0xFF52665A) else Color(0xFF9BAAA2)
val Line: Color get() = if (HcoPalette.isLight) Color(0xFFD6E4D9) else Color(0xFF26332D)
val Amber: Color get() = if (HcoPalette.isLight) Color(0xFF8A5900) else Color(0xFFFFC46B)
val RedSoft: Color get() = if (HcoPalette.isLight) Color(0xFFB3261E) else Color(0xFFFF7777)
val BlueSoft: Color get() = if (HcoPalette.isLight) Color(0xFF245FA8) else Color(0xFF86B9FF)
val AccentSurface: Color get() = if (HcoPalette.isLight) Color(0xFFE5F3E9) else Color(0xFF173A28)
val AccentBorder: Color get() = if (HcoPalette.isLight) Color(0xFF9CC9A9) else Color(0xFF286B48)
val NavSurface: Color get() = if (HcoPalette.isLight) Color(0xFFFFFFFF) else Color(0xFF0C110F)
val LogoStart: Color get() = if (HcoPalette.isLight) Color(0xFF0B7043) else Color(0xFF183B2A)
val LogoEnd: Color get() = if (HcoPalette.isLight) Color(0xFF174B31) else Color(0xFF0D1712)
val OnAccent: Color get() = Color(0xFFFFFFFF)
val WarningSurface: Color get() = if (HcoPalette.isLight) Color(0xFFFFF3D9) else Color(0xFF341B1B)

private val DarkCareerColors = darkColorScheme(
    primary = Color(0xFF20D98A),
    onPrimary = Color(0xFF062014),
    secondary = Color(0xFF8BE7BC),
    background = Color(0xFF080B0A),
    onBackground = Color(0xFFF1F6F3),
    surface = Color(0xFF111715),
    onSurface = Color(0xFFF1F6F3),
    surfaceVariant = Color(0xFF17211D),
    onSurfaceVariant = Color(0xFF9BAAA2),
    outline = Color(0xFF26332D),
    error = Color(0xFFFF7777)
)

private val LightCareerColors = lightColorScheme(
    primary = DeepGreen,
    onPrimary = Color.White,
    secondary = BrightGreen,
    onSecondary = Color.White,
    background = Color(0xFFF5F8F5),
    onBackground = Color(0xFF14231A),
    surface = Color.White,
    onSurface = Color(0xFF14231A),
    surfaceVariant = Color(0xFFEAF4ED),
    onSurfaceVariant = Color(0xFF52665A),
    outline = Color(0xFFD6E4D9),
    error = Color(0xFFB3261E)
)

@Composable
fun HumzaTheme(
    isLight: Boolean = true,
    content: @Composable () -> Unit
) {
    SideEffect { HcoPalette.isLight = isLight }
    MaterialTheme(
        colorScheme = if (isLight) LightCareerColors else DarkCareerColors,
        content = content
    )
}
