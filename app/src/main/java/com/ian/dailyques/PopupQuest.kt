package com.ian.dailyques

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CutCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import java.time.LocalDate

private data class Info(val kunci: String, val ikon: String, val judul: String, val isi: String, val aksen: Color)

// Disimpan selama aplikasi hidup, supaya popup yang sama tidak muncul berulang.
private val sudahMuncul = mutableSetOf<String>()

@Composable
fun PopupQuest(store: QuestStore, lihat: () -> Unit, modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val getar = LocalHapticFeedback.current
    var info by remember { mutableStateOf<Info?>(null) }
    var tampil by remember { mutableStateOf(false) }
    val sisa = remember { Animatable(1f) }

    suspend fun munculkan(i: Info) {
        if (!sudahMuncul.add(i.kunci)) return
        info = i
        sisa.snapTo(1f)
        tampil = true
        getar.performHapticFeedback(HapticFeedbackType.LongPress)
    }

    LaunchedEffect(Unit) {
        val hari = LocalDate.now().toString()
        delay(1200)
        store.questHariIni().getOrNull(store.index)?.let { q ->
            munculkan(Info("main-$hari-${store.index}", IKON[q.stat] ?: "⭐", "Quest baru! +${q.poin} XP", q.judul, Emas))
        }
        // Side quest datang mendadak, 20 sampai 60 detik kemudian.
        delay((20_000L..60_000L).random())
        while (tampil) delay(500)
        val p = Prefs(context)
        val jumlah = if (p.getString("sideHitungTgl", "") == hari) p.getInt("sideHitung", 0) else 0
        if (jumlah < 2) {
            val aktif = if (p.getString("sideTgl", "") == hari) p.getString("side", "")!! else ""
            val judul = aktif.split("|", limit = 3).getOrNull(2)
            munculkan(Info("side-$hari-$jumlah", "🧭", "Side quest muncul!",
                judul ?: "Ada tantangan di sekitarmu. Cari sekarang.", Toska))
        }
    }

    // Hitung mundur, lalu tutup sendiri.
    LaunchedEffect(tampil, info) {
        if (tampil) {
            sisa.animateTo(0f, tween(8000, easing = LinearEasing))
            tampil = false
        }
    }

    AnimatedVisibility(
        visible = tampil, modifier = modifier.statusBarsPadding().padding(12.dp),
        enter = slideInVertically(spring(dampingRatio = 0.6f)) { -it * 2 } + fadeIn(),
        exit = slideOutVertically { -it * 2 } + fadeOut()
    ) {
        val i = info ?: return@AnimatedVisibility
        val bentuk = CutCornerShape(topStart = 18.dp, bottomEnd = 18.dp)
        Surface(Modifier.fillMaxWidth(), shape = bentuk, color = Panel, contentColor = Teks,
            border = BorderStroke(2.dp, i.aksen), shadowElevation = 16.dp) {
            Column {
                Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                    Text(i.ikon, fontSize = 34.sp)
                    Column(Modifier.weight(1f)) {
                        Text(i.judul, color = i.aksen, fontWeight = FontWeight.ExtraBold)
                        Text(i.isi, maxLines = 3, overflow = TextOverflow.Ellipsis,
                            style = MaterialTheme.typography.bodyMedium)
                    }
                }
                Row(Modifier.fillMaxWidth().padding(horizontal = 8.dp),
                    horizontalArrangement = Arrangement.End) {
                    TextButton({ tampil = false }) { Text("Nanti", color = Teks) }
                    TextButton({ tampil = false; lihat() }) {
                        Text("Lihat quest", color = i.aksen, fontWeight = FontWeight.Bold)
                    }
                }
                Box(Modifier.fillMaxWidth(sisa.value).height(4.dp).background(i.aksen))
            }
        }
    }
}
