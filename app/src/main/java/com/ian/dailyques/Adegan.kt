package com.ian.dailyques

import android.graphics.BitmapFactory
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.painter.BitmapPainter
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import kotlinx.coroutines.delay

// Urutan penting: kelompok pertama yang cocok dengan judul quest dipakai.
private val KATA = listOf(
    "koin" to "pengeluaran|uang|jajan|pembelian|bekal",
    "jalan" to "jalan|tangga|sepatu",
    "sapu" to "rapi|bereskan|kosongkan|siram|lemari|pekerjaan rumah|hapus|siapkan",
    "minum" to "minum|makan|sayur",
    "angkat" to "peregangan|olahraga|bergerak",
    "baca" to "baca|belajar|tulis|susun|catat|kosakata|tutorial|tugas|karya|keterampilan",
    "napas" to "napas|hp|notifikasi|media sosial|fokus|nikmati",
    "sapa" to "sapa|puji|ucapkan|bicara|obrol|hubungi|kabar|cerita|pendapat|dengarkan|senyum|keluarga|terima kasih",
    "tidur" to "tidur|bangun"
)

fun namaAdegan(judul: String): String {
    val teks = judul.substringAfter(": ").lowercase()
    return KATA.firstOrNull { (_, kata) -> kata.split("|").any { it in teks } }?.first ?: "baca"
}

@Composable
fun Adegan(judul: String, modifier: Modifier = Modifier.fillMaxWidth().aspectRatio(1.5f)) {
    val context = LocalContext.current
    val nama = namaAdegan(judul)
    val jam = java.time.LocalTime.now().hour
    val waktu = if (jam in 5..15) "pagi" else if (jam in 16..18) "senja" else "malam"
    val gambar = remember(nama, waktu) {
        context.assets.open("pixel/${nama}_$waktu.png").use { BitmapFactory.decodeStream(it).asImageBitmap() }
    }
    var frame by remember(nama) { mutableIntStateOf(0) }
    LaunchedEffect(nama) {
        while (true) {
            delay(140)
            frame = (frame + 1) % 8
        }
    }
    val lebar = gambar.width / 8
    Box(modifier) {
    Image(
        BitmapPainter(gambar, IntOffset(lebar * frame, 0), IntSize(lebar, gambar.height), FilterQuality.None),
        contentDescription = judul,
        modifier = Modifier.matchParentSize(), contentScale = ContentScale.Crop
    )
    GelembungQuest(judul, frame, Modifier.matchParentSize())
    }
}
