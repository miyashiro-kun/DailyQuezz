package com.ian.dailyques

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext

// Android 12+ mengikuti warna wallpaper, versi lama memakai palet ungu.
@Composable
fun QuestTheme(content: @Composable () -> Unit) {
    val gelap = isSystemInDarkTheme()
    val context = LocalContext.current
    val warna = when {
        Build.VERSION.SDK_INT >= 31 ->
            if (gelap) dynamicDarkColorScheme(context) else dynamicLightColorScheme(context)
        gelap -> darkColorScheme(primary = Color(0xFFD0BCFF))
        else -> lightColorScheme(primary = Color(0xFF6750A4))
    }
    MaterialTheme(colorScheme = warna, content = content)
}
