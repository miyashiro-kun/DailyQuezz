package com.ian.dailyques

import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import dev.chrisbanes.haze.HazeState
import dev.chrisbanes.haze.hazeEffect
import dev.chrisbanes.haze.hazeSource
import android.widget.Toast
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import java.time.LocalDate
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

private val IKON = mapOf("disiplin" to "🛡️", "fokus" to "🎯", "percaya diri" to "🔥", "kesehatan" to "💚")

@Composable
fun Bar(nilai: Float) {
    var target by remember { mutableFloatStateOf(0f) }
    LaunchedEffect(nilai) { target = nilai }
    val animasi by animateFloatAsState(target, tween(700), label = "bar")
    LinearProgressIndicator(progress = { animasi }, modifier = Modifier.fillMaxWidth().height(12.dp))
}

@Composable
fun Game(store: QuestStore, ubah: () -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val menu = listOf("🏠" to "Quest", "🗓️" to "Kalender", "📊" to "Rekap")
    val haze = remember { HazeState() }
    val latar = MaterialTheme.colorScheme.background
    val kaca = MaterialTheme.colorScheme.surfaceVariant
    Box(Modifier.fillMaxSize()) {
        Scaffold(bottomBar = {
            Surface(Modifier.navigationBarsPadding().padding(horizontal = 20.dp, vertical = 10.dp).clip(CircleShape)
                .hazeEffect(state = haze) {
                    backgroundColor = latar
                    blurRadius = 20.dp
                }.background(kaca.copy(alpha = 0.6f)),
                color = Color.Transparent, contentColor = MaterialTheme.colorScheme.onSurface) {
                NavigationBar(containerColor = Color.Transparent, windowInsets = WindowInsets(0)) {
                    menu.forEachIndexed { i, (ikon, nama) ->
                        NavigationBarItem(selected = tab == i, onClick = { tab = i },
                            icon = { Text(ikon) }, label = { Text(nama) })
                    }
                }
            }
        }) { jarak ->
            key(tab) {
                Column(Modifier.fillMaxSize().hazeSource(haze).background(latar).verticalScroll(rememberScrollState())
                    .padding(jarak).padding(20.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp)) {
                    when {
                        store.hariKe > 30 -> Tamat(store, ubah)
                        tab == 0 -> Papan(store, ubah)
                        tab == 1 -> Kalender(store)
                        else -> Rekap(store, ubah)
                    }
                }
            }
        }
        Perayaan()
    }
}

@Composable
private fun Tamat(store: QuestStore, ubah: () -> Unit) {
    Animasi()
    Text("🏆 Season 1 selesai!", style = MaterialTheme.typography.headlineMedium)
    Text("Kamu aktif ${store.hariAktif()} dari 30 hari.")
    STATS.forEach { Text("${IKON[it]} $it: ${store.poin(it)} poin") }
    Button(onClick = { store.reset(); ubah() }) { Text("Mulai lagi (poin direset)") }
}

@Composable
private fun Angka(nilai: String, label: String, modifier: Modifier) {
    Surface(modifier, shape = RoundedCornerShape(22.dp), color = MaterialTheme.colorScheme.surfaceVariant) {
        Column(Modifier.padding(14.dp)) {
            Text(nilai, style = MaterialTheme.typography.headlineMedium)
            Text(label, style = MaterialTheme.typography.labelMedium)
        }
    }
}

@Composable
private fun Papan(store: QuestStore, ubah: () -> Unit) {
    val context = LocalContext.current
    val xp = STATS.sumOf { store.poin(it) }
    val (streak, nyawa) = store.streak()
    val quests = store.questHariIni()
    val q = quests.getOrNull(store.index)
    val latar = MaterialTheme.colorScheme.background

    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(28.dp))) {
        Adegan(q?.judul ?: "Tidur")
        Box(Modifier.matchParentSize().background(Brush.verticalGradient(0.55f to Color.Transparent, 1f to latar)))
        Text("HARI ${store.hariKe}\nDARI 30", Modifier.align(Alignment.BottomStart).padding(16.dp),
            style = MaterialTheme.typography.headlineMedium)
    }

    val hariIni = LocalDate.now()
    val aktif = store.logs().map { it.tanggal }.toSet()
    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
        (-3..3).forEach { geser ->
            val tgl = hariIni.plusDays(geser.toLong())
            Surface(Modifier.size(42.dp), shape = CircleShape,
                color = if (geser == 0) Arang else MaterialTheme.colorScheme.surfaceVariant,
                contentColor = if (geser == 0) Lime else MaterialTheme.colorScheme.onSurface) {
                Box(contentAlignment = Alignment.Center) {
                    Text(if (tgl.toString() in aktif) "✓" else "${tgl.dayOfMonth}")
                }
            }
        }
    }

    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Angka("${xp / 100 + 1}", "Level", Modifier.weight(1f))
        Angka("$streak", "Streak 🔥", Modifier.weight(1f))
        Angka("$nyawa", "Nyawa ❤️", Modifier.weight(1f))
    }
    Bar(xp % 100 / 100f)

    if (store.index == 0) {
        Text("Energimu hari ini?", style = MaterialTheme.typography.titleMedium)
        Pilihan(listOf("rendah" to "Lagi capek", "biasa" to "Biasa", "tinggi" to "Semangat"), store.energi) {
            store.aturEnergi(it); notifQuest(context, bunyi = false); ubah()
        }
    }

    if (q == null) {
        Text("Semua quest hari ini tuntas", style = MaterialTheme.typography.titleLarge)
        Animasi()
    } else {
        val getar = LocalHapticFeedback.current
        val tuntas = {
            getar.performHapticFeedback(HapticFeedbackType.LongPress)
            store.lanjut(q, true)
            perayaan++
            notifQuest(context, bunyi = false)
            Toast.makeText(context, "+${q.poin} XP ${q.stat}", Toast.LENGTH_SHORT).show()
            ubah()
        }
        Text("Quest aktif, ${store.index + 1} dari ${quests.size}", style = MaterialTheme.typography.titleMedium)
        Surface(Modifier.fillMaxWidth(), shape = RoundedCornerShape(22.dp),
            color = MaterialTheme.colorScheme.surfaceVariant) {
            Row(Modifier.padding(14.dp), verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(14.dp)) {
                Text(IKON[q.stat] ?: "⭐", style = MaterialTheme.typography.headlineMedium)
                Column {
                    Text(q.judul, style = MaterialTheme.typography.titleMedium)
                    Text("+${q.poin} XP ${q.stat}", color = MaterialTheme.colorScheme.primary)
                }
            }
        }
        if (q.sensor.isEmpty()) Button(onClick = tuntas, modifier = Modifier.fillMaxWidth().height(56.dp),
            colors = ButtonDefaults.buttonColors(containerColor = Arang, contentColor = Lime)) {
            Text("Quest selesai")
        } else key(store.index) { SensorQuest(q.sensor, q.judul, tuntas) }
        if (q.sensor.isEmpty() && "jalan" in q.judul.lowercase()) key(store.index) { CekLangkah(q.judul, tuntas) }
        TextButton(onClick = { store.lanjut(q, false); notifQuest(context, bunyi = false); ubah() },
            modifier = Modifier.fillMaxWidth()) { Text("Lewati") }
    }
    QuestAi(store, ubah)
    SideQuest(ubah)
    KharismaMeter(store)
    STATS.forEach {
        Text("${IKON[it]} $it, level ${store.poin(it) / 100 + 1}")
        Bar(store.poin(it) % 100 / 100f)
    }
}
