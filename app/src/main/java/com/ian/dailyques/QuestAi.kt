package com.ian.dailyques

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch
import android.content.Context
import java.time.LocalDate

private val BAHAYA = listOf("bunuh diri", "ingin mati", "mau mati", "akhiri hidup", "menyakiti diri", "lukai diri")

// Keluaran model tidak dipercaya begitu saja: format, stat, panjang, dan jumlah diperiksa.
private fun urai(teks: String): List<Quest> = teks.lines().mapNotNull { baris ->
    val bagian = baris.replace("**", "").split("|").map { it.trim() }
    if (bagian.size != 2) return@mapNotNull null
    val judul = bagian[0].trimStart('-', '*', ' ', '1', '2', '3', '.', ')')
    val stat = bagian[1].lowercase().trimEnd('.')
    if (judul.length in 5..80 && stat in STATS) Quest(judul, stat, 10, kategori = "ai") else null
}.take(3)

// Disimpan di luar layar supaya tidak hilang saat pindah tab atau layar dibangun ulang.
private object SesiAi {
    var buka by mutableStateOf(false)
    var cerita by mutableStateOf("")
    var usul by mutableStateOf(emptyList<Quest>())
    var pesan by mutableStateOf("")
    var sibuk by mutableStateOf(false)
    var selesai by mutableIntStateOf(0) // naik tiap Gemma selesai, supaya layar diperbarui
    var dicoba = "" // tanggal percobaan otomatis terakhir
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)

    // otomatis = quest harian dari tujuan aktif, langsung ditambahkan.
    fun buat(c: Context, store: QuestStore, teks: String, otomatis: Boolean) {
        if (sibuk) return
        sibuk = true
        usul = emptyList()
        pesan = "Gemma sedang menyusun quest, bisa sampai satu menit..."
        val batasan = if (store.tujuan == "fit" && store.terbatas == "ya") "Jangan sarankan olahraga. " else ""
        val sudah = store.riwayatAi.joinToString("; ")
        scope.launch {
            try {
                val hasil = urai(Gemma.tanya(c,
                    "Buat 3 quest harian ringan dan aman dalam bahasa Indonesia, masing-masing maksimal 15 menit. " +
                    "Jangan sarankan diet, puasa, obat, olahraga berat, atau hal berisiko. " + batasan +
                    "Quest harus membantu tujuan pengguna selangkah demi selangkah. " +
                    (if (sudah.isEmpty()) "" else "Jangan ulangi: $sudah. ") +
                    "Format tiap baris: judul|stat. Stat hanya salah satu: disiplin, fokus, percaya diri, kesehatan. " +
                    "Tanpa teks lain. Cerita pengguna: " + teks))
                if (hasil.isEmpty()) pesan = "Belum ada quest yang cocok, coba lagi."
                else if (otomatis) {
                    // Tujuan bisa saja diganti atau diakhiri selagi Gemma bekerja.
                    if (store.ceritaAktif == teks) store.tambahQuestAi(hasil)
                    pesan = ""
                } else {
                    usul = hasil
                    pesan = "Cek dulu sebelum ditambahkan:"
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Throwable) {
                pesan = "Gemma gagal jalan. Tutup aplikasi lain, atau hapus lalu unduh ulang modelnya di menu Atur."
            } finally {
                sibuk = false
                selesai++
            }
        }
    }
}

@Composable
fun QuestAi(store: QuestStore, keAtur: () -> Unit, ubah: () -> Unit) {
    val context = LocalContext.current.applicationContext
    var siap by remember { mutableStateOf(false) }
    val awal = remember { SesiAi.selesai }

    LaunchedEffect(Unit) {
        Model.kemajuan(context) // memindahkan unduhan yang sudah selesai
        siap = Model.file(context).exists()
        val hari = LocalDate.now().toString()
        if (siap && store.ceritaAktif.isNotEmpty() && !store.sudahPakaiAi && SesiAi.dicoba != hari && !SesiAi.sibuk) {
            SesiAi.dicoba = hari
            SesiAi.buat(context, store, store.ceritaAktif, otomatis = true)
        }
    }
    // Muat ulang daftar quest begitu quest otomatis masuk.
    LaunchedEffect(SesiAi.selesai) { if (SesiAi.selesai != awal && SesiAi.usul.isEmpty() && SesiAi.pesan.isEmpty()) ubah() }

    Kartu {
        KepalaBaris("✨", "Quest dari ceritamu", "Gemma, jalan di HP tanpa internet", Color(0xFF7C3AED))
        val tujuan = store.ceritaAktif
        when {
            !siap -> {
                Text("Unduh model Gemma dulu (sekali saja).")
                FilledTonalButton(onClick = keAtur) { Text("Buka menu Atur") }
            }
            SesiAi.buka -> {
                OutlinedTextField(value = SesiAi.cerita, onValueChange = { SesiAi.cerita = it.take(300) },
                    modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), minLines = 2,
                    label = { Text("Ceritakan tujuanmu") })
                Button(enabled = !SesiAi.sibuk && SesiAi.cerita.isNotBlank(), modifier = Modifier.fillMaxWidth(), onClick = {
                    if (BAHAYA.any { it in SesiAi.cerita.lowercase() }) {
                        SesiAi.usul = emptyList()
                        SesiAi.pesan = "Kamu tidak harus menghadapinya sendirian. Hubungi orang yang kamu percaya sekarang. Kalau kamu dalam bahaya, telepon 112 atau datang ke IGD terdekat."
                    } else SesiAi.buat(context, store, SesiAi.cerita.trim(), otomatis = false)
                }) { Text("Buat quest") }
                TextButton(onClick = { SesiAi.buka = false; SesiAi.usul = emptyList(); SesiAi.pesan = "" }) { Text("Batal") }
            }
            tujuan.isNotEmpty() -> {
                Text("Tujuan aktif: $tujuan")
                if (store.sudahPakaiAi) Text("Quest hari ini sudah masuk. Besok ada yang baru ✓")
                else if (!SesiAi.sibuk) Button(onClick = { SesiAi.buat(context, store, tujuan, otomatis = true) },
                    modifier = Modifier.fillMaxWidth()) { Text("Buat quest hari ini") }
                Row {
                    TextButton(onClick = { SesiAi.cerita = ""; SesiAi.pesan = ""; SesiAi.buka = true }) { Text("Ganti cerita") }
                    TextButton(onClick = { store.ceritaAktif = ""; SesiAi.pesan = ""; ubah() }) { Text("Tujuan tercapai") }
                }
            }
            else -> FilledTonalButton(onClick = { SesiAi.buka = true }, modifier = Modifier.fillMaxWidth()) {
                Text("Ceritakan tujuanmu")
            }
        }
        if (SesiAi.sibuk) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (SesiAi.pesan.isNotEmpty()) Text(SesiAi.pesan)
        if (SesiAi.buka && SesiAi.usul.isNotEmpty()) {
            SesiAi.usul.forEach { Text("${IKON[it.stat]}  ${it.judul}") }
            Button(onClick = {
                store.ceritaAktif = SesiAi.cerita
                store.tambahQuestAi(SesiAi.usul)
                SesiAi.usul = emptyList(); SesiAi.cerita = ""; SesiAi.pesan = ""; SesiAi.buka = false
                ubah()
            }) { Text("Tambahkan dan jadikan tujuan") }
        }
    }
}
