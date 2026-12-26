package com.ian.dailyques

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

private class Opsi(val id: String, val ikon: String, val label: String)
private class Langkah1(val kunci: String, val ikon: String, val tanya: String, val info: String,
    val opsi: List<Opsi>, val kolom: Int = 1)

private val SOAL = listOf(
    Langkah1("usia", "🧙", "Berapa usiamu?", "Supaya quest sesuai untukmu.", listOf(
        Opsi("<18", "🌱", "Di bawah 18"), Opsi("18-25", "⚡", "18–25"),
        Opsi("26-40", "🔥", "26–40"), Opsi(">40", "🌳", "Di atas 40"))),
    Langkah1("tujuan", "🎯", "Apa tujuanmu?", "Pilih misi utamamu.", listOf(
        Opsi("fit", "💪", "Badan fit"), Opsi("fokus", "🧠", "Lebih fokus"),
        Opsi("pede", "😎", "Percaya diri"), Opsi("disiplin", "⏱️", "Disiplin"),
        Opsi("mental", "🧘", "Kesehatan mental"), Opsi("hemat", "💰", "Hemat uang"),
        Opsi("sosial", "🤝", "Hubungan sosial"), Opsi("digital", "📵", "Digital detox"),
        Opsi("skill", "🛠️", "Keterampilan"), Opsi("keluarga", "🏡", "Keharmonisan keluarga")), kolom = 2),
    Langkah1("aktivitas", "🗺️", "Apa kegiatan utamamu?", "Di sinilah petualanganmu berlangsung.", listOf(
        Opsi("sekolah", "🎒", "Sekolah"), Opsi("kuliah", "🎓", "Kuliah"),
        Opsi("bekerja", "💼", "Bekerja"), Opsi("rumah", "🏠", "Di rumah"))),
    Langkah1("bangun", "🌅", "Jam berapa biasanya bangun?", "Awal harimu.", listOf(
        Opsi("5", "🐓", "05.00"), Opsi("6", "🌄", "06.00"),
        Opsi("7", "☀️", "07.00"), Opsi("8", "😴", "08.00")), kolom = 2),
    Langkah1("tidur", "🌙", "Jam berapa biasanya tidur?", "Akhir harimu.", listOf(
        Opsi("21", "🌆", "21.00"), Opsi("22", "🌃", "22.00"),
        Opsi("23", "🌌", "23.00"), Opsi("0", "🦉", "00.00")), kolom = 2),
    Langkah1("waktu", "⏳", "Berapa waktu luangmu per hari?", "Untuk mengerjakan quest.", listOf(
        Opsi("15", "🐇", "15 menit"), Opsi("30", "🚶", "30 menit"), Opsi("60", "🏕️", "60 menit")))
)

private val CEDERA = Langkah1("terbatas", "🩹", "Ada cedera atau kondisi yang membatasi olahraga?",
    "Jika ada, konsultasikan ke dokter.", listOf(Opsi("ya", "⚠️", "Ya, ada"), Opsi("tidak", "✅", "Tidak ada")))

@Composable
fun Onboarding(store: QuestStore, selesai: () -> Unit) {
    var jawab by rememberSaveable { mutableStateOf(HashMap<String, String>()) }
    var posisi by rememberSaveable { mutableIntStateOf(0) }
    val soal = if (jawab["tujuan"] == "fit") SOAL + CEDERA else SOAL
    val terakhir = posisi == soal.lastIndex
    BackHandler(enabled = posisi > 0) { posisi-- }

    Column(Modifier.fillMaxSize().safeDrawingPadding().padding(20.dp)) {
        Text("Langkah ${posisi + 1} dari ${soal.size}", style = MaterialTheme.typography.labelLarge)
        Spacer(Modifier.height(8.dp))
        Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            soal.indices.forEach { i ->
                Box(Modifier.weight(1f).height(10.dp).clip(RoundedCornerShape(5.dp)).background(
                    MaterialTheme.colorScheme.primary.copy(alpha = if (i <= posisi) 1f else 0.18f)))
            }
        }

        AnimatedContent(
            targetState = posisi, modifier = Modifier.weight(1f), label = "langkah",
            transitionSpec = {
                val arah = if (targetState > initialState) 1 else -1
                (slideInHorizontally { it * arah } + fadeIn()) togetherWith
                    (slideOutHorizontally { -it * arah } + fadeOut())
            }
        ) { i ->
            val s = soal[i.coerceAtMost(soal.lastIndex)]
            Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text(s.ikon, fontSize = 64.sp)
                Text(s.tanya, style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold, textAlign = TextAlign.Center)
                Text(s.info, style = MaterialTheme.typography.bodyMedium, textAlign = TextAlign.Center)
                s.opsi.chunked(s.kolom).forEach { baris ->
                    Row(Modifier.fillMaxWidth().height(IntrinsicSize.Max),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                        baris.forEach { o ->
                            Ubin(o, jawab[s.kunci] == o.id, s.kolom > 1, Modifier.weight(1f).fillMaxHeight()) {
                                jawab = HashMap(jawab).apply { put(s.kunci, o.id) }
                            }
                        }
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
            if (posisi > 0) OutlinedButton({ posisi-- }, Modifier.height(56.dp)) { Text("Kembali") }
            Button(
                enabled = soal[posisi].kunci in jawab,
                modifier = Modifier.weight(1f).height(56.dp),
                onClick = {
                    if (!terakhir) posisi++
                    else {
                        store.simpanProfil(jawab.filterKeys { k -> soal.any { it.kunci == k } })
                        selesai()
                    }
                }
            ) { Text(if (terakhir) "Mulai petualangan" else "Lanjut") }
        }
    }
}

// Ubin pilihan ala tombol game: punya "alas" tebal yang amblas saat ditekan.
@Composable
private fun Ubin(o: Opsi, dipilih: Boolean, tegak: Boolean, modifier: Modifier, klik: () -> Unit) {
    val sentuh = remember { MutableInteractionSource() }
    val ditekan by sentuh.collectIsPressedAsState()
    val turun by animateDpAsState(if (ditekan || dipilih) 4.dp else 0.dp, label = "tekan")
    val warna = MaterialTheme.colorScheme
    val bentuk = RoundedCornerShape(18.dp)
    Box(modifier.selectable(dipilih, sentuh, null, role = Role.RadioButton, onClick = klik)) {
        Box(Modifier.matchParentSize().padding(top = 5.dp).clip(bentuk)
            .background(if (dipilih) warna.primary else warna.outlineVariant))
        Surface(
            Modifier.fillMaxSize().padding(bottom = 5.dp).offset(y = turun),
            shape = bentuk,
            color = if (dipilih) warna.primaryContainer else warna.surfaceVariant,
            contentColor = if (dipilih) warna.onPrimaryContainer else warna.onSurface,
            border = BorderStroke(2.dp, if (dipilih) warna.primary else warna.outlineVariant)
        ) {
            if (tegak) Column(Modifier.padding(12.dp), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.Center) {
                Text(o.ikon, fontSize = 30.sp)
                Text(o.label, fontWeight = FontWeight.SemiBold, textAlign = TextAlign.Center)
            } else Row(Modifier.padding(16.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(o.ikon, fontSize = 28.sp)
                Text(o.label, Modifier.weight(1f), fontWeight = FontWeight.SemiBold)
                if (dipilih) Text("✓", fontSize = 22.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}
