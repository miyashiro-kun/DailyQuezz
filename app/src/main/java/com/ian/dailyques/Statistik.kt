package com.ian.dailyques

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.time.LocalDate
import java.time.format.TextStyle
import java.util.Locale

@Composable
fun Statistik(store: QuestStore) {
    val logs = store.logs()
    JudulHalaman("Statistik")
    KharismaMeter(store)

    STATS.chunked(2).forEach { baris ->
        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
            baris.forEach { stat ->
                val poin = store.poin(stat)
                KartuGradasi(warnaStat(stat), Modifier.weight(1f)) {
                    Text(IKON.getValue(stat), fontSize = 26.sp)
                    Text(stat.replaceFirstChar { it.uppercase() }, style = MaterialTheme.typography.titleSmall)
                    Text("Lv ${poin / 100 + 1}", style = MaterialTheme.typography.headlineMedium, fontWeight = FontWeight.SemiBold)
                    Bar(poin % 100 / 100f, Color.White, Color.White.copy(alpha = 0.25f))
                }
            }
        }
    }

    val tujuhHari = (6 downTo 0).map { LocalDate.now().minusDays(it.toLong()) }
    val xp = tujuhHari.map { tgl -> logs.filter { it.tanggal == tgl.toString() }.sumOf { it.poin } }
    val maks = maxOf(xp.max(), 1)
    Kartu {
        Text("XP 7 hari terakhir", style = MaterialTheme.typography.titleMedium)
        Row(Modifier.fillMaxWidth().height(150.dp), horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Bottom) {
            tujuhHari.forEachIndexed { i, tgl ->
                Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                    Text("${xp[i]}", style = MaterialTheme.typography.labelSmall)
                    Box(Modifier.fillMaxWidth().height((100 * xp[i] / maks + 4).dp).clip(RoundedCornerShape(8.dp))
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = if (i == 6) 1f else 0.5f)))
                    Text(tgl.dayOfWeek.getDisplayName(TextStyle.SHORT, Locale("id", "ID")),
                        style = MaterialTheme.typography.labelSmall)
                }
            }
        }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Angka("${logs.size}", "Quest selesai", Modifier.weight(1f))
        Angka(store.jamAktif()?.let { "$it.00" } ?: "–", "Jam teraktif", Modifier.weight(1f))
    }

    Kartu {
        Text("Pencapaian", style = MaterialTheme.typography.titleMedium)
        store.daftarKunci().forEach { k ->
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(if (k.terbuka) "🏅" else "🔒", fontSize = 22.sp)
                Column(Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(k.nama)
                    if (!k.terbuka) {
                        Text("${k.syarat} (${k.kini}/${k.target})", style = MaterialTheme.typography.bodySmall)
                        Bar(k.kini.toFloat() / k.target)
                    }
                }
            }
        }
    }
}

// Tiap stat menyumbang maksimal 25%, jadi meter penuh butuh stat yang seimbang (300 poin per stat).
@Composable
private fun KharismaMeter(store: QuestStore) {
    val nilai = STATS.sumOf { minOf(store.poin(it), 300) } * 100 / (STATS.size * 300)
    val gelar = when {
        nilai >= 75 -> "Memikat"
        nilai >= 50 -> "Berkharisma"
        nilai >= 25 -> "Mulai bersinar"
        else -> "Pemula"
    }
    KartuGradasi(listOf(Color(0xFF1B2130), Color(0xFF3B4A6B))) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(18.dp)) {
            Box(contentAlignment = Alignment.Center) {
                CircularProgressIndicator(progress = { nilai / 100f }, modifier = Modifier.size(104.dp),
                    strokeWidth = 10.dp, color = Lime, trackColor = Color.White.copy(alpha = 0.15f))
                Text("$nilai%", style = MaterialTheme.typography.titleLarge)
            }
            Column {
                Text("Kharisma Meter", style = MaterialTheme.typography.labelLarge)
                Text(gelar, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.SemiBold)
            }
        }
    }
}
