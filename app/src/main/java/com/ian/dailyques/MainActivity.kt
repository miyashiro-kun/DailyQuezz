package com.ian.dailyques

import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import android.os.Build
import dagger.hilt.android.AndroidEntryPoint
import javax.inject.Inject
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

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    @Inject lateinit var store: QuestStore
    private var today by mutableStateOf(LocalDate.now())

    override fun onResume() {
        super.onResume()
        today = LocalDate.now()
        perbaruiWidget(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf("android.permission.POST_NOTIFICATIONS"), 1)
        setContent {
            QuestTheme {
                Surface(Modifier.fillMaxSize()) {
                    var versi by remember { mutableIntStateOf(0) }
                    key(versi, today) {
                        if (store.hasProfile) Game(store) { versi++ }
                        else Column(
                            Modifier.safeDrawingPadding().verticalScroll(rememberScrollState()).padding(24.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) { Onboarding(store) { versi++ } }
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
fun Rekap(store: QuestStore, ubah: () -> Unit) {
    val minggu = (store.hariKe - 1) / 7
    val awal = store.mulai.plusDays(minggu * 7L).toString()
    val logs = store.logs().filter { it.tanggal >= awal }
    Text("Rekap minggu ${minggu + 1}", style = MaterialTheme.typography.titleLarge)
    Text("Hari aktif: ${logs.map { it.tanggal }.toSet().size}")
    Text("Quest selesai: ${logs.size}")
    val top = logs.groupBy { it.stat }.maxByOrNull { e -> e.value.sumOf { it.poin } }?.key
    Text("Stat paling naik: ${top ?: "belum ada"}")
    val context = androidx.compose.ui.platform.LocalContext.current
    Text("Fokus quest", style = MaterialTheme.typography.titleMedium)
    Pilihan(listOf("fit" to "Badan fit", "fokus" to "Lebih fokus", "pede" to "Percaya diri", "disiplin" to "Disiplin",
        "mental" to "Kesehatan mental", "hemat" to "Hemat uang", "sosial" to "Hubungan sosial",
        "digital" to "Digital detox", "skill" to "Keterampilan", "keluarga" to "Keharmonisan keluarga"), store.tujuan) {
        store.gantiTujuan(it); notifQuest(context, bunyi = false); ubah()
    }
    if (store.tujuan == "fit") {
        Text("Ada cedera atau kondisi yang membatasi olahraga? Jika ada, konsultasikan ke dokter.")
        Pilihan(listOf("ya" to "Ya", "tidak" to "Tidak"), store.terbatas) {
            store.aturTerbatas(it); notifQuest(context, bunyi = false); ubah()
        }
    }
    Text("Berlaku hari ini kalau belum ada quest yang dikerjakan, selain itu mulai besok.")
    var teks by remember { mutableStateOf(store.pribadi) }
    OutlinedTextField(value = teks, onValueChange = { teks = it }, modifier = Modifier.fillMaxWidth(),
        label = { Text("Quest pribadi / ibadah (opsional)") })
    var tersimpan by remember { mutableStateOf(false) }
    Button(onClick = { store.pribadi = teks; tersimpan = true }) {
        Text(if (tersimpan) "Tersimpan, muncul di daftar berikutnya" else "Simpan quest")
    }
    GrafikMinggu(store)
    Text(store.jamAktif()?.let { "Jam paling aktifmu sekitar $it.00, pengingat ikut menyesuaikan." }
        ?: "Jam aktifmu dipelajari setelah 10 quest selesai.")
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
