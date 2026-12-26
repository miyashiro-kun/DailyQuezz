package com.ian.dailyques

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.google.mlkit.genai.common.DownloadStatus
import com.google.mlkit.genai.common.FeatureStatus
import com.google.mlkit.genai.prompt.Generation
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.launch

private val BAHAYA = listOf("bunuh diri", "ingin mati", "mau mati", "akhiri hidup", "menyakiti diri", "lukai diri")

// Keluaran model tidak dipercaya begitu saja: format, stat, panjang, dan jumlah diperiksa.
private fun urai(teks: String): List<Quest> = teks.lines().mapNotNull { baris ->
    val bagian = baris.split("|").map { it.trim() }
    if (bagian.size != 2) return@mapNotNull null
    val judul = bagian[0].trimStart('-', '*', ' ', '1', '2', '3', '.', ')')
    val stat = bagian[1].lowercase()
    if (judul.length in 5..80 && stat in STATS) Quest(judul, stat, 10, kategori = "ai") else null
}.take(3)

@Composable
fun QuestAi(store: QuestStore, ubah: () -> Unit) {
    val model = remember { Generation.getClient() }
    DisposableEffect(Unit) { onDispose { model.close() } }
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf<Int?>(null) }
    var cerita by remember { mutableStateOf("") }
    var usul by remember { mutableStateOf(emptyList<Quest>()) }
    var pesan by remember { mutableStateOf("") }
    var sibuk by remember { mutableStateOf(false) }

    fun jalankan(aksi: suspend () -> Unit) {
        sibuk = true
        scope.launch {
            try { aksi() }
            catch (e: CancellationException) { throw e }
            catch (e: Exception) { pesan = "AI belum bisa dipakai, coba lagi nanti." }
            finally { sibuk = false }
        }
    }
    LaunchedEffect(Unit) {
        status = try { model.checkStatus() } catch (e: CancellationException) { throw e }
            catch (e: Exception) { FeatureStatus.UNAVAILABLE }
    }

    Text("Quest dari ceritamu (AI offline)", style = MaterialTheme.typography.titleMedium)
    when {
        store.sudahPakaiAi -> Text("Quest AI hari ini sudah ditambahkan.")
        status == null -> Text("Memeriksa dukungan AI...")
        status == FeatureStatus.UNAVAILABLE -> Text("HP ini belum mendukung. Quest biasa tetap jalan.")
        status == FeatureStatus.DOWNLOADING -> Text("Model sedang diunduh sistem, cek lagi nanti.")
        status == FeatureStatus.DOWNLOADABLE -> Button(enabled = !sibuk, onClick = {
            pesan = "Mengunduh model..."
            jalankan {
                model.download().collect {
                    if (it is DownloadStatus.DownloadCompleted) { status = FeatureStatus.AVAILABLE; pesan = "" }
                    if (it is DownloadStatus.DownloadFailed) pesan = "Unduhan gagal."
                }
            }
        }) { Text("Unduh model AI") }
        else -> {
            OutlinedTextField(value = cerita, onValueChange = { cerita = it.take(300) }, modifier = Modifier.fillMaxWidth(),
                label = { Text("Ceritakan harimu") })
            Button(enabled = !sibuk && cerita.isNotBlank(), onClick = {
                usul = emptyList()
                if (BAHAYA.any { it in cerita.lowercase() }) {
                    pesan = "Kamu tidak harus menghadapinya sendirian. Hubungi orang yang kamu percaya sekarang. Kalau kamu dalam bahaya, telepon 112 atau datang ke IGD terdekat."
                } else {
                    pesan = "Menyusun quest..."
                    val batasan = if (store.tujuan == "fit" && store.terbatas == "ya") "Jangan sarankan olahraga. " else ""
                    jalankan {
                        val jawab = model.generateContent(
                            "Buat 3 quest harian ringan dan aman dalam bahasa Indonesia, masing-masing maksimal 15 menit. " +
                            "Jangan sarankan diet, puasa, obat, olahraga berat, atau hal berisiko. " + batasan +
                            "Format tiap baris: judul|stat. Stat hanya salah satu: disiplin, fokus, percaya diri, kesehatan. " +
                            "Tanpa teks lain. Cerita pengguna: " + cerita)
                        usul = urai(jawab.candidates.firstOrNull()?.text ?: "")
                        pesan = if (usul.isEmpty()) "Belum ada quest yang cocok, coba tulis ulang." else "Cek dulu sebelum ditambahkan:"
                    }
                }
            }) { Text("Buat quest") }
        }
    }
    if (pesan.isNotEmpty()) Text(pesan)
    if (usul.isNotEmpty() && !store.sudahPakaiAi) {
        usul.forEach { Text("• ${it.judul} (${it.stat})") }
        Button(onClick = { store.tambahQuestAi(usul); ubah() }) { Text("Tambahkan ke hari ini") }
    }
}
