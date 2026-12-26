package com.ian.dailyques

import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight

// Palet papan quest: ungu malam, emas untuk XP, hijau zamrud untuk progres.
private val Terang = lightColorScheme(
    primary = Color(0xFF4B3A9B), onPrimary = Color.White,
    primaryContainer = Color(0xFFE4DEFF), onPrimaryContainer = Color(0xFF17005C),
    secondaryContainer = Color(0xFFC9F2DD), onSecondaryContainer = Color(0xFF00210F),
    tertiaryContainer = Color(0xFFFFDF8E), onTertiaryContainer = Color(0xFF261A00),
    background = Color(0xFFF6F4FF), surface = Color(0xFFF6F4FF))
private val Gelap = darkColorScheme(
    primary = Color(0xFFC8BFFF), onPrimary = Color(0xFF231066),
    primaryContainer = Color(0xFF372785), onPrimaryContainer = Color(0xFFE4DEFF),
    secondaryContainer = Color(0xFF135238), onSecondaryContainer = Color(0xFFC9F2DD),
    tertiaryContainer = Color(0xFF5C4300), onTertiaryContainer = Color(0xFFFFDF8E),
    background = Color(0xFF151229), surface = Color(0xFF151229))

@Composable
fun QuestTheme(content: @Composable () -> Unit) {
    val dasar = Typography()
    val judul = { s: androidx.compose.ui.text.TextStyle -> s.copy(fontFamily = FontFamily.Serif, fontWeight = FontWeight.Bold) }
    MaterialTheme(
        colorScheme = if (isSystemInDarkTheme()) Gelap else Terang,
        typography = dasar.copy(headlineMedium = judul(dasar.headlineMedium), titleLarge = judul(dasar.titleLarge)),
        content = content)
}
