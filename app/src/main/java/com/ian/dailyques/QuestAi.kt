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
    val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main)
}

@Composable
fun QuestAi(store: QuestStore, keAtur: () -> Unit, ubah: () -> Unit) {
    val context = LocalContext.current
    var siap by remember { mutableStateOf(false) }
    var buka by SesiAi::buka
    var cerita by SesiAi::cerita
    var usul by SesiAi::usul
    var pesan by SesiAi::pesan
    var sibuk by SesiAi::sibuk

    LaunchedEffect(Unit) {
        Model.kemajuan(context) // memindahkan unduhan yang sudah selesai
        siap = Model.file(context).exists()
    }

    Kartu {
        KepalaBaris("✨", "Quest dari ceritamu", "Gemma, jalan di HP tanpa internet", Color(0xFF7C3AED))
        when {
            store.sudahPakaiAi -> Text("Quest AI hari ini sudah ditambahkan ✓")
            !siap -> {
                Text("Unduh model Gemma dulu (sekali saja).")
                FilledTonalButton(onClick = keAtur) { Text("Buka menu Atur") }
            }
            !buka -> FilledTonalButton(onClick = { buka = true }, modifier = Modifier.fillMaxWidth()) {
                Text("Ceritakan harimu")
            }
            else -> {
                OutlinedTextField(value = cerita, onValueChange = { cerita = it.take(300) },
                    modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), minLines = 2,
                    label = { Text("Ceritakan harimu") })
                Button(enabled = !sibuk && cerita.isNotBlank(), modifier = Modifier.fillMaxWidth(), onClick = {
                    usul = emptyList()
                    if (BAHAYA.any { it in cerita.lowercase() }) {
                        pesan = "Kamu tidak harus menghadapinya sendirian. Hubungi orang yang kamu percaya sekarang. Kalau kamu dalam bahaya, telepon 112 atau datang ke IGD terdekat."
                    } else {
                        sibuk = true
                        pesan = "Gemma sedang menyusun quest, bisa sampai satu menit..."
                        val batasan = if (store.tujuan == "fit" && store.terbatas == "ya") "Jangan sarankan olahraga. " else ""
                        SesiAi.scope.launch {
                            try {
                                usul = urai(Gemma.tanya(context.applicationContext,
                                    "Buat 3 quest harian ringan dan aman dalam bahasa Indonesia, masing-masing maksimal 15 menit. " +
                                    "Jangan sarankan diet, puasa, obat, olahraga berat, atau hal berisiko. " + batasan +
                                    "Format tiap baris: judul|stat. Stat hanya salah satu: disiplin, fokus, percaya diri, kesehatan. " +
                                    "Tanpa teks lain. Cerita pengguna: " + cerita))
                                pesan = if (usul.isEmpty()) "Belum ada quest yang cocok, coba tulis ulang." else "Cek dulu sebelum ditambahkan:"
                            } catch (e: CancellationException) {
                                throw e
                            } catch (e: Throwable) {
                                pesan = "Gemma gagal jalan. Tutup aplikasi lain, atau hapus lalu unduh ulang modelnya di menu Atur."
                            } finally {
                                sibuk = false
                            }
                        }
                    }
                }) { Text("Buat quest") }
            }
        }
        if (sibuk) LinearProgressIndicator(Modifier.fillMaxWidth())
        if (pesan.isNotEmpty()) Text(pesan)
        if (usul.isNotEmpty() && !store.sudahPakaiAi) {
            usul.forEach { Text("${IKON[it.stat]}  ${it.judul}") }
            Button(onClick = {
                store.tambahQuestAi(usul)
                // Bersihkan isian supaya besok mulai dari kosong.
                usul = emptyList(); cerita = ""; pesan = ""; buka = false
                ubah()
            }) { Text("Tambahkan ke hari ini") }
        }
    }
}
