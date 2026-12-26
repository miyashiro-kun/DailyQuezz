package com.ian.dailyques

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.location.Geocoder
import android.location.Location
import android.location.LocationManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.time.LocalDate
import java.util.Locale

private val SIDE = mapOf(
    "rumah" to listOf(
        "Rapikan satu laci yang paling sering diabaikan" to "disiplin",
        "Cari satu barang tak terpakai untuk disumbangkan" to "disiplin",
        "Masak atau siapkan camilan sehat sendiri" to "kesehatan",
        "Buka jendela dan tarik napas 2 menit" to "kesehatan",
        "Tanya anggota rumah satu cerita masa kecilnya" to "percaya diri",
        "Ambil alih satu tugas orang rumah tanpa diminta" to "disiplin",
        "Matikan semua layar 15 menit dan perhatikan suara sekitar" to "fokus"),
    "luar" to listOf(
        "Temukan tiga hal berwarna sama di sekitarmu" to "fokus",
        "Perhatikan satu bangunan dan cari detail yang belum pernah kamu lihat" to "fokus",
        "Ucapkan terima kasih dengan tulus ke orang yang melayanimu" to "percaya diri",
        "Pungut satu sampah dan buang pada tempatnya" to "disiplin",
        "Cari pohon terbesar di dekatmu" to "kesehatan",
        "Jalan 5 menit tanpa melihat HP di tempat yang aman" to "fokus"),
    "negeri" to listOf(
        "Pelajari cara bilang terima kasih dalam bahasa setempat" to "percaya diri",
        "Coba satu makanan atau minuman khas yang belum pernah dicoba" to "percaya diri",
        "Cari tahu satu aturan sopan santun setempat" to "fokus",
        "Catat nomor darurat negara ini" to "disiplin",
        "Temukan satu hal yang berbeda dari kebiasaan di negaramu" to "fokus",
        "Kirim kabar ke orang di rumah tentang hari ini" to "percaya diri"),
    "kejutan" to listOf(
        "Gambar benda terdekat dalam 1 menit" to "fokus",
        "Tulis pesan singkat untuk dirimu bulan depan" to "disiplin",
        "Lakukan satu hal dengan tangan yang jarang kamu pakai, yang aman" to "fokus",
        "Dengarkan satu lagu dari genre yang belum pernah kamu coba" to "percaya diri",
        "Berdiri dengan satu kaki 30 detik di tempat yang aman" to "kesehatan")
)
private val NAMA = mapOf("rumah" to "di rumah", "luar" to "di luar", "negeri" to "di luar negeri", "kejutan" to "kejutan")

@SuppressLint("MissingPermission")
private fun ambilLokasi(c: Context, hasil: (Location?) -> Unit) {
    val lm = c.getSystemService(LocationManager::class.java)
    val sumber = listOf(LocationManager.NETWORK_PROVIDER, LocationManager.GPS_PROVIDER)
        .firstOrNull { lm.isProviderEnabled(it) } ?: return hasil(null)
    runCatching {
        LocationManagerCompat.getCurrentLocation(lm, sumber, null as android.os.CancellationSignal?,
            ContextCompat.getMainExecutor(c)) { hasil(it) }
    }.onFailure { hasil(null) }
}

@Suppress("DEPRECATION")
private suspend fun negara(c: Context, l: Location): String = withContext(Dispatchers.IO) {
    runCatching { Geocoder(c, Locale.US).getFromLocation(l.latitude, l.longitude, 1)?.firstOrNull()?.countryCode }
        .getOrNull() ?: ""
}

// Lokasi hanya dibaca saat tombol ditekan. Maksimal 2 side quest selesai per hari.
@Composable
fun SideQuest(ubah: () -> Unit) {
    val context = LocalContext.current
    val p = remember { Prefs(context) }
    val scope = rememberCoroutineScope()
    val hari = LocalDate.now().toString()
    var pesan by remember { mutableStateOf("") }
    var tandai by remember { mutableStateOf(false) }
    var aktif by remember { mutableStateOf(if (p.getString("sideTgl", "") == hari) p.getString("side", "")!! else "") }
    val jumlah = if (p.getString("sideHitungTgl", "") == hari) p.getInt("sideHitung", 0) else 0

    fun proses(l: Location?) {
        if (l == null || l.accuracy > 200) {
            pesan = "Lokasi belum akurat. Nyalakan GPS dengan lokasi presisi, lalu coba lagi."
            return
        }
        scope.launch {
            val kode = negara(context, l)
            if (tandai) {
                p.edit().putString("rumahLat", l.latitude.toString()).putString("rumahLon", l.longitude.toString())
                    .putString("rumahNegara", kode).apply()
                pesan = "Lokasi rumah disimpan."
                return@launch
            }
            val lat = p.getString("rumahLat", null)?.toDouble()
            val lon = p.getString("rumahLon", null)?.toDouble()
            if (lat == null || lon == null) {
                pesan = "Tandai rumah dulu saat kamu sedang di rumah."
                return@launch
            }
            val jarak = FloatArray(1)
            Location.distanceBetween(lat, lon, l.latitude, l.longitude, jarak)
            val rumahNegara = p.getString("rumahNegara", "")!!
            val tempat = when {
                jarak[0] <= 150 -> "rumah"
                kode.isNotEmpty() && rumahNegara.isNotEmpty() && kode != rumahNegara -> "negeri"
                else -> "luar"
            }
            val jenis = if ((1..5).random() == 1) "kejutan" else tempat
            val (judul, stat) = SIDE.getValue(jenis).random()
            aktif = "$jenis|$stat|$judul"
            p.edit().putString("side", aktif).putString("sideTgl", hari).apply()
            pesan = ""
        }
    }

    val izin = rememberLauncherForActivityResult(ActivityResultContracts.RequestMultiplePermissions()) { ok ->
        if (ok[Manifest.permission.ACCESS_FINE_LOCATION] == true) {
            pesan = "Mencari lokasi..."
            ambilLokasi(context, ::proses)
        } else pesan = "Izin lokasi presisi diperlukan untuk side quest."
    }
    fun minta(rumah: Boolean) {
        tandai = rumah
        izin.launch(arrayOf(Manifest.permission.ACCESS_FINE_LOCATION, Manifest.permission.ACCESS_COARSE_LOCATION))
    }

    val warna = listOf(Panel, Toska)
    KartuGradasi(warna) {
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            Lencana("SIDE QUEST $jumlah/2")
            if (aktif.isNotEmpty() && jumlah < 2) Lencana("+10 XP", Lime, Arang)
        }
        val putih = ButtonDefaults.buttonColors(containerColor = Toska, contentColor = Malam)
        val teksPutih = ButtonDefaults.textButtonColors(contentColor = Color.White)
        if (jumlah >= 2) {
            Text("🎒", style = MaterialTheme.typography.displaySmall)
            Text("Jatah hari ini sudah habis", style = MaterialTheme.typography.titleLarge)
        } else if (aktif.isEmpty()) {
            Text("🧭", style = MaterialTheme.typography.displaySmall)
            Text("Ada tantangan di sekitarmu", style = MaterialTheme.typography.titleLarge)
            Button(onClick = { minta(false) }, modifier = Modifier.fillMaxWidth(), colors = putih) { Text("Cari di sini") }
        } else {
            val (jenis, stat, judul) = aktif.split("|", limit = 3)
            fun tutup(selesai: Boolean) {
                if (selesai) db(context).dao().tambah(Log(tanggal = hari, stat = stat, poin = 10))
                p.edit().putString("side", "").putInt("sideHitung", jumlah + if (selesai) 1 else 0)
                    .putString("sideHitungTgl", hari).apply()
                aktif = ""
                if (selesai) { perayaan++; ubah() }
            }
            Text(IKON[stat] ?: "🧭", style = MaterialTheme.typography.displaySmall)
            Text(judul, style = MaterialTheme.typography.titleLarge)
            Text("${NAMA[jenis]} · $stat", style = MaterialTheme.typography.bodySmall)
            Row(verticalAlignment = Alignment.CenterVertically) {
                Button(onClick = { tutup(true) }, modifier = Modifier.weight(1f), colors = putih) { Text("Selesai") }
                TextButton(onClick = { tutup(false) }, colors = teksPutih) { Text("Ganti") }
            }
        }
        // Hanya tampil selama rumah belum disimpan, supaya tidak tertimpa tanpa sengaja.
        if (p.getString("rumahLat", null) == null)
            TextButton(onClick = { minta(true) }, colors = teksPutih) { Text("📍 Jadikan tempat ini rumah") }
        if (pesan.isNotEmpty()) Text(pesan)
    }
}
