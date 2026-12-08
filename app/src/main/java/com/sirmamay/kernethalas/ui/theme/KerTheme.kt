package com.sirmamay.kernethalas.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color

val ObsidianBg = Color(0xFF0E1014)
val CryptSurface = Color(0xFF171A21)
val CryptVariant = Color(0xFF222732)
val CrimsonAccent = Color(0xFFC83E4D)
val AmberToughness = Color(0xFFD99B26)
val VioletAether = Color(0xFF8E6CEF)
val CyanSanity = Color(0xFF4CA8C2)
val BoneText = Color(0xFFE6E1D6)

private val KerColorScheme = darkColorScheme(
    primary = CrimsonAccent,
    secondary = AmberToughness,
    tertiary = VioletAether,
    background = ObsidianBg,
    surface = CryptSurface,
    surfaceVariant = CryptVariant,
    onBackground = BoneText,
    onSurface = BoneText,
    onPrimary = Color.White
)

@Composable
fun KerNethalasTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = KerColorScheme,
        content = content
    )
}