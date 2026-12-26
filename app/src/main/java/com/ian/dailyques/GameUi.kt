package com.ian.dailyques

import android.widget.Toast
import androidx.compose.animation.core.*
import androidx.compose.foundation.BorderStroke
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
fun Panel(warna: Color, isi: @Composable ColumnScope.() -> Unit) {
    Card(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.large,
        colors = CardDefaults.cardColors(containerColor = warna,
            contentColor = MaterialTheme.colorScheme.contentColorFor(warna))) {
        Column(Modifier.padding(20.dp), verticalArrangement = Arrangement.spacedBy(8.dp), content = isi)
    }
}

@Composable
fun Game(store: QuestStore, ubah: () -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    val menu = listOf("⚔️" to "Quest", "🗓️" to "Kalender", "📜" to "Rekap", "🗝️" to "Unlock")
    Box(Modifier.fillMaxSize()) {
    Scaffold(bottomBar = {
        NavigationBar {
            menu.forEachIndexed { i, (ikon, nama) ->
                NavigationBarItem(selected = tab == i, onClick = { tab = i },
                    icon = { Text(ikon) }, label = { Text(nama) })
            }
        }
    }) { jarak ->
        key(tab) {
            Column(Modifier.padding(jarak).fillMaxSize().verticalScroll(rememberScrollState()).padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)) {
                when {
                    store.hariKe > 30 -> Tamat(store, ubah)
                    tab == 0 -> Papan(store, ubah)
                    tab == 1 -> Kalender(store)
                    tab == 2 -> Rekap(store, ubah)
                    else -> Unlock(store)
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
private fun Papan(store: QuestStore, ubah: () -> Unit) {
    val context = LocalContext.current
    val xp = STATS.sumOf { store.poin(it) }
    val (streak, nyawa) = store.streak()
    Panel(MaterialTheme.colorScheme.primaryContainer) {
        Text("Level ${xp / 100 + 1}", style = MaterialTheme.typography.headlineMedium)
        Bar(xp % 100 / 100f)
        Text("${xp % 100} / 100 XP ke level berikutnya")
        Text("Hari ${store.hariKe} dari 30   🔥 $streak   ❤️ $nyawa")
    }
    val quests = store.questHariIni()
    val q = quests.getOrNull(store.index)
    if (q == null) {
        Panel(MaterialTheme.colorScheme.secondaryContainer) {
            Animasi()
            Text("🎉 Papan quest bersih", style = MaterialTheme.typography.titleLarge)
            Text("Semua quest hari ini sudah dilalui. Sampai besok!")
        }
    } else {
        val tuntas = {
            store.lanjut(q, true)
            perayaan++
            Toast.makeText(context, "+${q.poin} XP ${q.stat}", Toast.LENGTH_SHORT).show()
            ubah()
        }
        OutlinedCard(Modifier.fillMaxWidth(), shape = MaterialTheme.shapes.extraLarge,
            border = BorderStroke(3.dp, Color(0xFFD9A420))) {
            Column(Modifier.fillMaxWidth().padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Quest ${store.index + 1} dari ${quests.size}")
                Text(IKON[q.stat] ?: "⭐", style = MaterialTheme.typography.displayMedium)
                Text(q.judul, style = MaterialTheme.typography.titleLarge, textAlign = TextAlign.Center)
                Surface(color = MaterialTheme.colorScheme.tertiaryContainer, shape = MaterialTheme.shapes.small) {
                    Text("+${q.poin} XP ${q.stat}", Modifier.padding(horizontal = 12.dp, vertical = 6.dp))
                }
                if (q.sensor.isEmpty()) Button(onClick = tuntas, modifier = Modifier.fillMaxWidth().height(52.dp)) {
                    Text("Quest selesai")
                } else key(store.index) { SensorQuest(q.sensor, tuntas) }
                TextButton(onClick = { store.lanjut(q, false); ubah() }) { Text("Lewati") }
            }
        }
    }
    KharismaMeter(store)
    STATS.forEach {
        Text("${IKON[it]} $it, level ${store.poin(it) / 100 + 1}")
        Bar(store.poin(it) % 100 / 100f)
    }
}

@Composable
private fun Unlock(store: QuestStore) {
    store.daftarKunci().forEach { k ->
        val warna = if (k.terbuka) MaterialTheme.colorScheme.secondaryContainer
                    else MaterialTheme.colorScheme.surfaceVariant
        Panel(warna) {
            Text("${if (k.terbuka) "🔓" else "🔒"} ${k.nama}", style = MaterialTheme.typography.titleLarge)
            Text("${k.syarat} (${minOf(k.kini, k.target)}/${k.target})")
            Bar(minOf(k.kini, k.target) / k.target.toFloat())
        }
    }
    Text("Quest harian", style = MaterialTheme.typography.titleLarge)
    val selesai = store.logs().size
    store.katalog().forEach { (judul, syarat) ->
        Text(if (selesai >= syarat) "🔓 $judul" else "🔒 $judul ($selesai/$syarat quest)")
    }
}
