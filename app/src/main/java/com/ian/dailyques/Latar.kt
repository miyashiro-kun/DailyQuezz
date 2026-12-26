package com.ian.dailyques

import android.provider.Settings
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.PointerEventType
import androidx.compose.ui.input.pointer.pointerInput
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

private class Partikel(val x: Float, val y: Float, val ukuran: Float, val laju: Float, val fase: Float, val warna: Color)

// Latar malam: gradasi, dua cahaya yang berdenyut pelan, dan serpihan XP yang naik.
@Composable
fun Latar(isi: @Composable () -> Unit) {
    val context = LocalContext.current
    val bergerak = remember {
        Settings.Global.getFloat(context.contentResolver, Settings.Global.ANIMATOR_DURATION_SCALE, 1f) > 0f
    }
    val partikel = remember {
        val acak = Random(7)
        List(45) {
            Partikel(acak.nextFloat(), acak.nextFloat(), 2f + acak.nextFloat() * 4f,
                0.012f + acak.nextFloat() * 0.03f, acak.nextFloat() * 6.28f, listOf(Emas, Toska, Ungu)[it % 3])
        }
    }
    var detik by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(bergerak) {
        if (!bergerak) return@LaunchedEffect
        val mulai = withFrameNanos { it }
        while (true) withFrameNanos { detik = (it - mulai) / 1_000_000_000f }
    }

    // Titik sentuh dan waktunya. Hanya mengamati, jadi tombol dan scroll tetap bekerja.
    val percikan = remember { mutableStateListOf<Pair<Offset, Float>>() }
    val sentuh = Modifier.pointerInput(bergerak) {
        awaitPointerEventScope {
            while (true) {
                val e = awaitPointerEvent(PointerEventPass.Initial)
                if (bergerak && e.type == PointerEventType.Press) {
                    percikan.removeAll { detik - it.second > 0.6f }
                    percikan.add(e.changes.first().position to detik)
                }
            }
        }
    }

    Box(Modifier.fillMaxSize().then(sentuh).background(Brush.verticalGradient(listOf(Color(0xFF1C1645), Malam, Color(0xFF07131C))))) {
        // detik hanya dibaca saat menggambar, jadi layar tidak disusun ulang tiap frame.
        Canvas(Modifier.fillMaxSize()) {
            fun cahaya(warna: Color, pusat: Offset, radius: Float) = drawCircle(
                Brush.radialGradient(listOf(warna.copy(alpha = 0.22f), Color.Transparent), pusat, radius), radius, pusat)
            val denyut = 1f + 0.12f * sin(detik * 0.5f)
            cahaya(Ungu, Offset(size.width * 0.9f, size.height * 0.12f), size.width * 0.8f * denyut)
            cahaya(Toska, Offset(size.width * 0.05f, size.height * 0.8f), size.width * 0.7f * (2f - denyut))

            partikel.forEach { p ->
                val y = ((p.y - detik * p.laju) % 1f + 1f) % 1f
                val pusat = Offset(p.x * size.width + sin(detik * 0.6f + p.fase) * 10 * density, y * size.height)
                val sisi = p.ukuran * density
                val kedip = 0.25f + 0.35f * (0.5f + 0.5f * sin(detik * 2f * PI.toFloat() * p.laju * 8 + p.fase))
                rotate(45f, pusat) {
                    drawRect(p.warna.copy(alpha = kedip), Offset(pusat.x - sisi / 2, pusat.y - sisi / 2), Size(sisi, sisi))
                }
            }
        }
        isi()
        Canvas(Modifier.fillMaxSize()) {
            percikan.forEach { (pusat, lahir) ->
                val t = (detik - lahir) / 0.6f
                if (t in 0f..1f) repeat(8) { i ->
                    val sudut = i * PI.toFloat() / 4
                    val jarak = (8 + 40 * t) * density
                    drawCircle(listOf(Emas, Toska, Ungu)[i % 3].copy(alpha = 1f - t), 4 * density * (1f - t),
                        pusat + Offset(cos(sudut) * jarak, sin(sudut) * jarak))
                }
            }
        }
    }
}
