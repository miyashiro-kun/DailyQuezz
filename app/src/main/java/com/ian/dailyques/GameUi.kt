package com.ian.dailyques

import androidx.compose.animation.*
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.spring
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.animation.core.animate
import androidx.compose.foundation.gestures.Orientation
import androidx.compose.foundation.gestures.draggable
import androidx.compose.foundation.gestures.rememberDraggableState
import androidx.compose.ui.layout.onSizeChanged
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
        teksXp = "+${q.poin} XP ${q.stat}"
        ubah()
    }
    val lewati = { store.lanjut(q, false); notifQuest(context, bunyi = false); ubah() }
    // Geser kanan untuk selesai, kiri untuk lewati. Quest bersensor tidak bisa diselesaikan lewat geser.
    var geser by remember { mutableFloatStateOf(0f) }
    var lebar by remember { mutableIntStateOf(1) }
    val tarik = rememberDraggableState { geser += it }
    Surface(Modifier.fillMaxWidth().onSizeChanged { lebar = it.width }
        .draggable(tarik, Orientation.Horizontal, onDragStopped = {
            if (geser > lebar * 0.35f && q.sensor.isEmpty()) tuntas()
            else if (geser < -lebar * 0.35f) lewati()
            else animate(geser, 0f, animationSpec = spring(dampingRatio = 0.55f)) { nilai, _ -> geser = nilai }
        })
        .graphicsLayer {
        alpha = masuk.value.coerceIn(0f, 1f)
        translationX = (1f - masuk.value) * size.width * 0.5f + geser
        rotationZ = geser / size.width * 8f
    }, shape = BentukKartu, color = Panel, contentColor = Teks, shadowElevation = 10.dp) {
        Column(Modifier.hiasKartu(warnaStat(q.stat).last(), hidup = true)) {
            CompositionLocalProvider(LocalContentColor provides Color.White) {
                Column(Modifier.fillMaxWidth().padding(18.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Lencana("QUEST ${store.index + 1}/$total")
                        Lencana("+${q.poin} XP", Lime, Arang)
                    }
                    Lambang(IKON[q.stat] ?: "⭐", warnaStat(q.stat).last())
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
                TextButton(onClick = lewati) {
                    Text("Lewati")
                }
                Text(if (q.sensor.isEmpty()) "Geser kartu: kanan selesai, kiri lewati" else "Geser kartu ke kiri untuk lewati",
                    style = MaterialTheme.typography.bodySmall)
            }
        }
    }
}
