package com.ian.dailyques

import android.os.Build
import android.os.Bundle
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import java.time.LocalDate

class MainActivity : ComponentActivity() {
    private var today by mutableStateOf(LocalDate.now())

    override fun onResume() {
        super.onResume()
        today = LocalDate.now()
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val store = QuestStore(this)
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf("android.permission.POST_NOTIFICATIONS"), 1)
        setContent {
            QuestTheme {
                Surface(Modifier.fillMaxSize()) {
                    var versi by remember { mutableIntStateOf(0) }
                    Column(
                        Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        key(versi, today) {
                            if (store.hasProfile) Game(store) { versi++ }
                            else Onboarding(store) { versi++ }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Onboarding(store: QuestStore, selesai: () -> Unit) {
    val jawab = remember { mutableStateMapOf<String, String>() }
    fun opsi(vararg v: String) = v.map { it to it }
    val tanya = mutableListOf(
        Triple("usia", "Berapa usiamu?", opsi("<18", "18-25", "26-40", ">40")),
        Triple("tujuan", "Apa tujuanmu?", listOf("fit" to "Badan fit", "fokus" to "Lebih fokus",
            "pede" to "Percaya diri", "disiplin" to "Disiplin",
            "mental" to "Kesehatan mental", "hemat" to "Hemat uang", "sosial" to "Hubungan sosial",
            "digital" to "Digital detox", "skill" to "Keterampilan", "keluarga" to "Keharmonisan keluarga")),
        Triple("aktivitas", "Apa kegiatan utamamu?", opsi("sekolah", "kuliah", "bekerja", "rumah")),
        Triple("bangun", "Jam berapa biasanya bangun?", opsi("5", "6", "7", "8")),
        Triple("tidur", "Jam berapa biasanya tidur? (0 = tengah malam)", opsi("21", "22", "23", "0")),
        Triple("waktu", "Waktu luang per hari (menit)?", opsi("15", "30", "60"))
    )
    if (jawab["tujuan"] == "fit") tanya.add(Triple("terbatas",
        "Ada cedera atau kondisi yang membatasi olahraga? Jika ada, konsultasikan ke dokter.", opsi("ya", "tidak")))
    tanya.forEach { (kunci, teks, pilihan) ->
        Text(teks, style = MaterialTheme.typography.titleMedium)
        Pilihan(pilihan, jawab[kunci] ?: "") { jawab[kunci] = it }
    }
    Button(enabled = tanya.all { it.first in jawab },
        onClick = { store.simpanProfil(jawab.toMap()); selesai() }) { Text("Mulai petualangan") }
}

@Composable
fun Pilihan(opsi: List<Pair<String, String>>, dipilih: String, pilih: (String) -> Unit) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        opsi.forEach { (id, label) ->
            FilterChip(selected = id == dipilih, onClick = { pilih(id) }, label = { Text(label) })
        }
    }
}

@Composable
fun Game(store: QuestStore, ubah: () -> Unit) {
    var tab by rememberSaveable { mutableIntStateOf(0) }
    if (store.hariKe > 30) {
        Text("Season 1 selesai!", style = MaterialTheme.typography.headlineMedium)
        Text("Kamu aktif ${store.hariAktif()} dari 30 hari.")
        STATS.forEach { Text("$it: ${store.poin(it)} poin") }
        Button(onClick = { store.reset(); ubah() }) { Text("Mulai lagi (poin direset)") }
        return
    }
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf("Quest", "Kalender", "Rekap", "Unlock").forEachIndexed { i, nama ->
            FilterChip(selected = tab == i, onClick = { tab = i }, label = { Text(nama) })
        }
    }
    if (tab == 3) {
        store.daftarKunci().forEach { k ->
            Card(Modifier.fillMaxWidth()) {
                Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("${if (k.terbuka) "🔓" else "🔒"} ${k.nama}", style = MaterialTheme.typography.titleMedium)
                    Text("${k.syarat} (${minOf(k.kini, k.target)}/${k.target})")
                    LinearProgressIndicator(progress = { minOf(k.kini, k.target) / k.target.toFloat() },
                        modifier = Modifier.fillMaxWidth())
                }
            }
        }
        Text("Quest harian", style = MaterialTheme.typography.titleLarge)
        val selesai = store.logs().size
        store.katalog().forEach { (judul, syarat) ->
            Text(if (selesai >= syarat) "🔓 $judul" else "🔒 $judul (selesaikan $syarat quest, $selesai/$syarat)")
        }
        return
    }
    if (tab == 1) { Kalender(store); return }
    if (tab == 2) { Rekap(store, ubah); return }
    KharismaMeter(store)
    val (streak, nyawa) = store.streak()
    Text("Streak $streak hari, nyawa cadangan $nyawa")
    val quests = store.questHariIni()
    Text("Hari ${store.hariKe} / 30", style = MaterialTheme.typography.headlineMedium)
    val q = quests.getOrNull(store.index)
    if (q == null) {
        Text("Semua quest hari ini sudah dilalui. Sampai besok!")
    } else {
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(20.dp)) {
                Text("Quest ${store.index + 1} dari ${quests.size}")
                Text(q.judul, style = MaterialTheme.typography.titleLarge)
                Text("+${q.poin} ${q.stat}")
            }
        }
        val tuntas = { store.lanjut(q, true); ubah() }
        if (q.sensor.isEmpty()) Button(onClick = tuntas) { Text("Quest selesai") }
        else key(store.index) { SensorQuest(q.sensor, tuntas) }
        TextButton(onClick = { store.lanjut(q, false); ubah() }) { Text("Lewati") }
    }
    HorizontalDivider()
    STATS.forEach {
        Text("$it: level ${store.poin(it) / 100 + 1} (${store.poin(it)} poin)")
        LinearProgressIndicator(progress = { store.poin(it) % 100 / 100f }, modifier = Modifier.fillMaxWidth())
    }
}

@Composable
fun Kalender(store: QuestStore) {
    val jumlah = store.logs().groupingBy { it.tanggal }.eachCount()
    Text("Angka bawah: quest selesai")
    (1..30).chunked(5).forEach { baris ->
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            baris.forEach { h ->
                val n = jumlah[store.mulai.plusDays(h - 1L).toString()] ?: 0
                val warna = when {
                    n > 0 -> MaterialTheme.colorScheme.primaryContainer
                    h < store.hariKe -> MaterialTheme.colorScheme.errorContainer
                    else -> MaterialTheme.colorScheme.surfaceVariant
                }
                Text("H$h\n$n", Modifier.weight(1f).background(warna).padding(8.dp), color = MaterialTheme.colorScheme.contentColorFor(warna))
            }
        }
    }
}

@Composable
fun Rekap(store: QuestStore, ubah: () -> Unit) {
    val minggu = (store.hariKe - 1) / 7
    val awal = store.mulai.plusDays(minggu * 7L).toString()
    val logs = store.logs().filter { it.tanggal >= awal }
    Text("Rekap minggu ${minggu + 1}", style = MaterialTheme.typography.titleLarge)
    Text("Hari aktif: ${logs.map { it.tanggal }.toSet().size}")
    Text("Quest selesai: ${logs.size}")
    val top = logs.groupBy { it.stat }.maxByOrNull { e -> e.value.sumOf { it.poin } }?.key
    Text("Stat paling naik: ${top ?: "belum ada"}")
    var teks by remember { mutableStateOf(store.pribadi) }
    OutlinedTextField(value = teks, onValueChange = { teks = it }, modifier = Modifier.fillMaxWidth(),
        label = { Text("Quest pribadi / ibadah (opsional)") })
    var tersimpan by remember { mutableStateOf(false) }
    Button(onClick = { store.pribadi = teks; tersimpan = true }) {
        Text(if (tersimpan) "Tersimpan, muncul di daftar berikutnya" else "Simpan quest")
    }
    var aktif by remember { mutableStateOf(store.pengingat) }
    Button(onClick = { aktif = !aktif; store.aturPengingat(aktif) }) {
        Text(if (aktif) "Matikan pengingat" else "Nyalakan pengingat")
    }
}

// Tiap stat menyumbang maksimal 25%, jadi meter penuh butuh stat yang seimbang (300 poin per stat).
@Composable
fun KharismaMeter(store: QuestStore) {
    val nilai = STATS.sumOf { minOf(store.poin(it), 300) } * 100 / (STATS.size * 300)
    val gelar = when {
        nilai >= 75 -> "Memikat"
        nilai >= 50 -> "Berkharisma"
        nilai >= 25 -> "Mulai bersinar"
        else -> "Pemula"
    }
    Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(16.dp)) {
        Box(contentAlignment = Alignment.Center) {
            CircularProgressIndicator(progress = { nilai / 100f }, modifier = Modifier.size(88.dp), strokeWidth = 8.dp)
            Text("$nilai%", style = MaterialTheme.typography.titleMedium)
        }
        Column {
            Text("Kharisma Meter", style = MaterialTheme.typography.titleMedium)
            Text(gelar)
        }
    }
}
