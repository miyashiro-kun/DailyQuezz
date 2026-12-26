package com.ian.dailyques

import androidx.compose.animation.core.*
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.*
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

val BentukKartu = CutCornerShape(topStart = 26.dp, topEnd = 6.dp, bottomEnd = 26.dp, bottomStart = 6.dp)

// Wajah kartu: gradasi, garis miring, cincin di pojok, dan bingkai. hidup = ada kilau yang bergerak.
@Composable
fun Modifier.hiasKartu(aksen: Color, hidup: Boolean): Modifier {
    val gerak = if (hidup) rememberInfiniteTransition(label = "kilau").animateFloat(
        0f, 1f, infiniteRepeatable(tween(3200, easing = LinearEasing)), label = "kilau") else null
    return drawWithCache {
        val garis = BentukKartu.createOutline(size, layoutDirection, this)
        val jalur = Path().apply { addOutline(garis) }
        val latar = Brush.linearGradient(
            listOf(lerp(Panel, aksen, 0.42f), Panel, lerp(Panel, Malam, 0.6f)), Offset.Zero, Offset(size.width, size.height))
        onDrawWithContent {
            val t = gerak?.value ?: 0.3f
            clipPath(jalur) {
                drawRect(latar)
                var x = -size.height
                while (x < size.width) {
                    drawLine(Color.White.copy(alpha = 0.035f), Offset(x, size.height), Offset(x + size.height, 0f), 6.dp.toPx())
                    x += 22.dp.toPx()
                }
                repeat(3) { i ->
                    drawCircle(aksen.copy(alpha = 0.16f - i * 0.04f), (44 + i * 26).dp.toPx(),
                        Offset(size.width, 0f), style = Stroke(10.dp.toPx()))
                }
                if (hidup) {
                    val posisi = -size.width + t * size.width * 3
                    drawRect(Brush.linearGradient(
                        listOf(Color.Transparent, Color.White.copy(alpha = 0.13f), Color.Transparent),
                        Offset(posisi, 0f), Offset(posisi + size.width * 0.35f, size.height * 0.35f)))
                }
            }
            drawContent()
            val geser = t * size.width * 2
            drawOutline(garis, Brush.linearGradient(listOf(aksen, aksen.copy(alpha = 0.2f), Color.White, aksen.copy(alpha = 0.2f), aksen),
                Offset(geser, 0f), Offset(geser + size.width, size.height), TileMode.Mirror), style = Stroke(3.dp.toPx()))
        }
    }
}

// Lambang quest: sinar berputar, segi enam, dan ikon yang mengambang.
@Composable
fun Lambang(ikon: String, aksen: Color) {
    val ulang = rememberInfiniteTransition(label = "lambang")
    val putar by ulang.animateFloat(0f, 360f, infiniteRepeatable(tween(16000, easing = LinearEasing)), label = "putar")
    val apung by ulang.animateFloat(-4f, 4f, infiniteRepeatable(tween(1400), RepeatMode.Reverse), label = "apung")
    Box(Modifier.fillMaxWidth().height(136.dp), contentAlignment = Alignment.Center) {
        Canvas(Modifier.size(136.dp)) {
            rotate(putar) {
                repeat(12) { i ->
                    drawArc(aksen.copy(alpha = 0.22f), i * 30f, 12f, useCenter = true)
                }
            }
            val r = size.minDimension * 0.32f
            val segi = Path().apply {
                moveTo(center.x, center.y - r)
                listOf(0.87f to -0.5f, 0.87f to 0.5f, 0f to 1f, -0.87f to 0.5f, -0.87f to -0.5f)
                    .forEach { (x, y) -> lineTo(center.x + x * r, center.y + y * r) }
                close()
            }
            drawPath(segi, Panel)
            drawPath(segi, aksen, style = Stroke(3.dp.toPx()))
        }
        Text(ikon, fontSize = 38.sp, modifier = Modifier.offset(y = apung.dp))
    }
}
