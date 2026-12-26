package com.ian.dailyques

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight

// Palet papan quest: ungu malam, emas untuk XP, hijau zamrud untuk progres.
val Arang = Color(0xFF1B2130)
val Lime = Color(0xFFB8F23C)
private val Terang = lightColorScheme(
    primary = Color(0xFF2F6B3F), onPrimary = Color.White,
    primaryContainer = Color(0xFFDFF5C8), onPrimaryContainer = Color(0xFF10250F),
    secondaryContainer = Color(0xFFD5EFE4), onSecondaryContainer = Color(0xFF0B2419),
    background = Color(0xFFF2F6EF), surface = Color(0xFFF2F6EF), surfaceVariant = Color.White)
private val Gelap = darkColorScheme(
    primary = Lime, onPrimary = Arang,
    primaryContainer = Color(0xFF2E4A24), onPrimaryContainer = Color(0xFFDFF5C8),
    background = Color(0xFF121712), surface = Color(0xFF121712), surfaceVariant = Color(0xFF1F2620))

@Composable
fun QuestTheme(content: @Composable () -> Unit) {
    val dasar = Typography()
    val judul = { s: androidx.compose.ui.text.TextStyle -> s.copy(fontFamily = FontFamily.SansSerif, fontWeight = FontWeight.Light) }
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) Gelap else Terang,
        typography = dasar.copy(headlineMedium = judul(dasar.headlineMedium), titleLarge = judul(dasar.titleLarge)),
        content = content)
}
