package com.ian.dailyques

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.ui.graphics.lerp
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val IKON = mapOf("disiplin" to "🛡️", "fokus" to "🎯", "percaya diri" to "🔥", "kesehatan" to "💚")

// Pasangan [latar kartu, warna aksen]. Latarnya panel dengan sedikit semburat aksen.
fun warnaStat(stat: String): List<Color> {
    val aksen = when (stat) {
        "disiplin" -> Color(0xFF6FA8FF)
        "fokus" -> Ungu
        "percaya diri" -> Color(0xFFFF9B73)
        else -> Toska
    }
    return listOf(lerp(Panel, aksen, 0.16f), aksen)
}

@Composable
fun Kartu(modifier: Modifier = Modifier.fillMaxWidth(), isi: @Composable ColumnScope.() -> Unit) {
    Surface(modifier, shape = RoundedCornerShape(20.dp), border = BorderStroke(2.dp, Tepi), color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurface) {
        Column(Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp), content = isi)
    }
}

// Kartu berwarna. Teks di dalamnya selalu putih, di tema terang maupun gelap.
@Composable
fun KartuGradasi(warna: List<Color>, modifier: Modifier = Modifier.fillMaxWidth(), isi: @Composable ColumnScope.() -> Unit) {
    CompositionLocalProvider(LocalContentColor provides Color.White) {
        Column(modifier.clip(RoundedCornerShape(20.dp)).background(Panel)
            .border(2.dp, warna.last(), RoundedCornerShape(20.dp)).padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp), content = isi)
    }
}

@Composable
fun KepalaBaris(ikon: String, judul: String, info: String, warna: Color) {
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Box(Modifier.size(46.dp).clip(RoundedCornerShape(14.dp)).background(Ungu.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center) { Text(ikon, fontSize = 22.sp) }
        Column(Modifier.weight(1f)) {
            Text(judul, style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.SemiBold)
            Text(info, style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
fun Lencana(teks: String, warna: Color = Color.White.copy(alpha = 0.18f), isi: Color = Color.White) {
    Surface(shape = RoundedCornerShape(50), color = warna, contentColor = isi) {
        Text(teks, Modifier.padding(horizontal = 10.dp, vertical = 5.dp), style = MaterialTheme.typography.labelMedium)
    }
}

@Composable
fun Angka(nilai: String, label: String, modifier: Modifier) {
    Kartu(modifier) {
        Column {
            Text(nilai, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
            Text(label, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
fun JudulHalaman(judul: String) {
    Text(judul, style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
}

@Composable
fun Bar(nilai: Float, warna: Color = MaterialTheme.colorScheme.primary, jalur: Color = warna.copy(alpha = 0.2f)) {
    var target by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(nilai) { target = nilai }
    val animasi by androidx.compose.animation.core.animateFloatAsState(target,
        androidx.compose.animation.core.tween(700), label = "bar")
    LinearProgressIndicator(progress = { animasi }, modifier = Modifier.fillMaxWidth().height(8.dp),
        color = warna, trackColor = jalur, gapSize = 0.dp, drawStopIndicator = {})
}
