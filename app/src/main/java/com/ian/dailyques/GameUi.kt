package com.ian.dailyques

import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import java.time.LocalDate

@Composable
fun Game(store: QuestStore, tab: Int, pilihTab: (Int) -> Unit, ubah: () -> Unit) {
    val menu = listOf("🏠" to "Beranda", "🗓️" to "Kalender", "📊" to "Statistik", "⚙️" to "Atur")
    Box(Modifier.fillMaxSize()) {
        Scaffold(containerColor = Color.Transparent, contentColor = Teks, bottomBar = {
            NavigationBar(containerColor = MaterialTheme.colorScheme.surfaceVariant) {
                menu.forEachIndexed { i, (ikon, nama) ->
                    NavigationBarItem(selected = tab == i, onClick = { pilihTab(i) },
                        icon = { Text(ikon) }, label = { Text(nama) })
                }
            }
        }) { jarak ->
            AnimatedContent(targetState = tab, label = "tab", transitionSpec = {
                val arah = if (targetState > initialState) 1 else -1
                (slideInHorizontally { it / 3 * arah } + fadeIn()) togetherWith
                    (slideOutHorizontally { -it / 3 * arah } + fadeOut())
            }) { halaman ->
                Column(Modifier.fillMaxSize().padding(jarak).verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    when (halaman) {
                        0 -> if (store.hariKe > 30) Tamat(store, ubah) else Beranda(store, { pilihTab(3) }, ubah)
                        1 -> Kalender(store)
                        2 -> Statistik(store)
                        else -> Atur(store, ubah)
                    }
                }
            }
        }
        Perayaan()
        PopupQuest(store, { pilihTab(0) }, Modifier.align(Alignment.TopCenter))
    }
}

@Composable
private fun Tamat(store: QuestStore, ubah: () -> Unit) {
    Selesai("🏆 Season 1 selesai!", "Kamu aktif ${store.hariAktif()} dari 30 hari.")
    Button(onClick = { store.reset(); ubah() }, modifier = Modifier.fillMaxWidth()) { Text("Mulai lagi (poin direset)") }
}

@Composable
private fun Selesai(judul: String, info: String) {
    KartuGradasi(listOf(Color(0xFF1B2130), Color(0xFF3B4A6B))) {
        Column(Modifier.fillMaxWidth(), horizontalAlignment = Alignment.CenterHorizontally) {
            Animasi()
            Text(judul, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
            Text(info, textAlign = TextAlign.Center)
        }
    }
}

@Composable
private fun Beranda(store: QuestStore, keAtur: () -> Unit, ubah: () -> Unit) {
    val context = LocalContext.current
    val xp = STATS.sumOf { store.poin(it) }
    val (streak, nyawa) = store.streak()
    val quests = store.questHariIni()
    val q = quests.getOrNull(store.index)

    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))) {
        Adegan(q?.judul ?: "Tidur")
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(0.5f to Color.Transparent, 1f to Color(0xE6000000))))
        Column(Modifier.align(Alignment.BottomStart).padding(16.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Text("Hari ${store.hariKe} dari 30", color = Color.White, style = MaterialTheme.typography.titleLarge,
                fontWeight = FontWeight.SemiBold)
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                Lencana("Level ${xp / 100 + 1}")
                Lencana("🔥 $streak")
                Lencana("❤️ $nyawa")
            }
        }
    }

    val hariIni = LocalDate.now()
    val aktif = store.logs().map { it.tanggal }.toSet()
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        (-3..3).forEach { geser ->
            val tgl = hariIni.plusDays(geser.toLong())
            Surface(Modifier.size(40.dp), shape = CircleShape,
                color = if (geser == 0) Emas else MaterialTheme.colorScheme.surfaceVariant,
                contentColor = if (geser == 0) Malam else MaterialTheme.colorScheme.onSurface) {
                Box(contentAlignment = Alignment.Center) {
                    Text(if (tgl.toString() in aktif) "✓" else "${tgl.dayOfMonth}")
                }
            }
        }
    }

    if (store.index == 0) {
        Text("Energimu hari ini?", style = MaterialTheme.typography.titleMedium)
        Pilihan(listOf("rendah" to "Lagi capek", "biasa" to "Biasa", "tinggi" to "Semangat"), store.energi) {
            store.aturEnergi(it); notifQuest(context, bunyi = false); ubah()
        }
    }

    if (q == null) Selesai("Semua quest hari ini tuntas", "Sampai besok!")
    else KartuQuest(store, q, quests.size, ubah)
    SideQuest(ubah)
    QuestAi(store, keAtur, ubah)
}

// Nomor quest yang terakhir tampil, supaya animasi hanya jalan saat quest berganti.
private var kartuTerakhir = -1

@Composable
private fun KartuQuest(store: QuestStore, q: Quest, total: Int, ubah: () -> Unit) {
    val context = LocalContext.current
    val getar = LocalHapticFeedback.current
    val masuk = remember { Animatable(if (kartuTerakhir == store.index) 1f else 0f) }
    LaunchedEffect(Unit) {
        kartuTerakhir = store.index
        masuk.animateTo(1f, spring(dampingRatio = 0.65f, stiffness = 200f))
    }
    val tuntas = {
        getar.performHapticFeedback(HapticFeedbackType.LongPress)
        store.lanjut(q, true)
        perayaan++
        notifQuest(context, bunyi = false)
        Toast.makeText(context, "+${q.poin} XP ${q.stat}", Toast.LENGTH_SHORT).show()
        ubah()
    }
    Surface(Modifier.fillMaxWidth().graphicsLayer {
        alpha = masuk.value.coerceIn(0f, 1f)
        translationX = (1f - masuk.value) * size.width * 0.5f
    }, shape = RoundedCornerShape(24.dp), color = MaterialTheme.colorScheme.surfaceVariant,
        contentColor = MaterialTheme.colorScheme.onSurface, shadowElevation = 6.dp) {
        Column {
            CompositionLocalProvider(LocalContentColor provides Color.White) {
                Column(Modifier.fillMaxWidth().background(warnaStat(q.stat).first()).padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Lencana("QUEST ${store.index + 1}/$total")
                        Lencana("+${q.poin} XP", Lime, Arang)
                    }
                    Text(IKON[q.stat] ?: "⭐", style = MaterialTheme.typography.displaySmall)
                    Text(q.judul, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.SemiBold)
                    Bar(store.index.toFloat() / total, Color.White, Color.White.copy(alpha = 0.25f))
                }
            }
            Column(Modifier.fillMaxWidth().padding(14.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                if (q.sensor.isEmpty()) Button(onClick = tuntas, modifier = Modifier.fillMaxWidth().height(52.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = Emas, contentColor = Malam)) {
                    Text("Quest selesai")
                } else key(store.index) { SensorQuest(q.sensor, q.judul, tuntas) }
                if (q.sensor.isEmpty() && "jalan" in q.judul.lowercase()) key(store.index) { CekLangkah(q.judul, tuntas) }
                TextButton(onClick = { store.lanjut(q, false); notifQuest(context, bunyi = false); ubah() }) {
                    Text("Lewati")
                }
            }
        }
    }
}
