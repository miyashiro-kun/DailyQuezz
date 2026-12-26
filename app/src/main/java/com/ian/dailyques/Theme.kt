package com.ian.dailyques

import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight

// Palet "malam arcade": satu latar gelap, emas untuk aksi dan XP, toska untuk side quest, ungu untuk pendukung.
val Malam = Color(0xFF0E1124)
val Panel = Color(0xFF191E38)
val Tepi = Color(0xFF2E3561)
val Teks = Color(0xFFF1F2FF)
val Emas = Color(0xFFFFC857)
val Toska = Color(0xFF4DE1C1)
val Ungu = Color(0xFF9D8CFF)
val Arang = Malam
val Lime = Emas
private val Skema = darkColorScheme(
    primary = Emas, onPrimary = Malam,
    primaryContainer = Color(0xFF3A3150), onPrimaryContainer = Color(0xFFFFE3A8),
    secondary = Ungu, onSecondary = Malam,
    secondaryContainer = Color(0xFF353268), onSecondaryContainer = Teks,
    tertiary = Toska, onTertiary = Malam,
    background = Malam, onBackground = Teks,
    surface = Malam, onSurface = Teks,
    surfaceVariant = Panel, onSurfaceVariant = Color(0xFFB9BDDD),
    surfaceContainer = Panel, surfaceContainerHigh = Panel, surfaceContainerHighest = Tepi,
    outline = Color(0xFF6D75A8), outlineVariant = Tepi)

@Composable
fun QuestTheme(content: @Composable () -> Unit) {
    val dasar = Typography()
    val judul = { s: androidx.compose.ui.text.TextStyle -> s.copy(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Bold) }
    MaterialTheme(
        colorScheme = Skema,
        typography = dasar.copy(headlineMedium = judul(dasar.headlineMedium), titleLarge = judul(dasar.titleLarge)),
        content = content)
}
