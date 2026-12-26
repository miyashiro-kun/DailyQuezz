package com.ian.dailyques

import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.withContext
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

private fun tanya(c: android.content.Context, perintah: String): String =
    Engine(EngineConfig(modelPath = Model.file(c).path, backend = Backend.CPU(), cacheDir = c.cacheDir.path)).use { mesin ->
        mesin.initialize()
        mesin.createConversation().use { it.sendMessage(perintah).toString() }
    }

@Composable
fun QuestAi(store: QuestStore, ubah: () -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var ada by remember { mutableStateOf(Model.file(context).exists()) }
    var unduhan by remember { mutableStateOf<String?>(null) }
    var putaran by remember { mutableIntStateOf(0) }
    var cerita by remember { mutableStateOf("") }
    var usul by remember { mutableStateOf(emptyList<Quest>()) }
    var pesan by remember { mutableStateOf("") }
    var sibuk by remember { mutableStateOf(false) }

    LaunchedEffect(putaran) {
        do {
            unduhan = Model.kemajuan(context)
            ada = Model.file(context).exists()
            if (unduhan != null) delay(2000)
        } while (unduhan != null)
    }

    Text("Quest dari ceritamu (AI offline)", style = MaterialTheme.typography.titleMedium)
    when {
        unduhan != null -> {
            Text(unduhan!!)
            TextButton(onClick = { Model.hapus(context); putaran++ }) { Text("Batalkan") }
        }
        !ada -> {
            Text("Model Gemma berukuran sekitar 2,6 GB. Diunduh sekali, lalu jalan tanpa internet.")
            Button(onClick = {
                val halangan = Model.halangan(context)
                if (halangan != null) pesan = halangan
                else { pesan = ""; runCatching { Model.unduh(context) }.onFailure { pesan = "Unduhan tidak bisa dimulai." }; putaran++ }
            }) { Text("Unduh model AI") }
        }
        store.sudahPakaiAi -> Text("Quest AI hari ini sudah ditambahkan.")
        else -> {
            OutlinedTextField(value = cerita, onValueChange = { cerita = it.take(300) }, modifier = Modifier.fillMaxWidth(),
                label = { Text("Ceritakan harimu") })
            Button(enabled = !sibuk && cerita.isNotBlank(), onClick = {
                usul = emptyList()
                if (BAHAYA.any { it in cerita.lowercase() }) {
                    pesan = "Kamu tidak harus menghadapinya sendirian. Hubungi orang yang kamu percaya sekarang. Kalau kamu dalam bahaya, telepon 112 atau datang ke IGD terdekat."
                } else {
                    pesan = "Menyusun quest, bisa agak lama..."
                    sibuk = true
                    val batasan = if (store.tujuan == "fit" && store.terbatas == "ya") "Jangan sarankan olahraga. " else ""
                    val perintah = "Buat 3 quest harian ringan dan aman dalam bahasa Indonesia, masing-masing maksimal 15 menit. " +
                            "Jangan sarankan diet, puasa, obat, olahraga berat, atau hal berisiko. " + batasan +
                            "Format tiap baris: judul|stat. Stat hanya salah satu: disiplin, fokus, percaya diri, kesehatan. " +
                            "Tanpa teks lain. Cerita pengguna: " + cerita
                    scope.launch {
                        try {
                            usul = urai(withContext(Dispatchers.Default) { tanya(context.applicationContext, perintah) })
                            pesan = if (usul.isEmpty()) "Belum ada quest yang cocok, coba tulis ulang." else "Cek dulu sebelum ditambahkan:"
                        } catch (e: CancellationException) { throw e }
                        catch (e: Throwable) { pesan = "Model gagal dijalankan. Coba hapus lalu unduh ulang." }
                        finally { sibuk = false }
                    }
                }
            }) { Text("Buat quest") }
        }
    }
    if (ada) TextButton(enabled = !sibuk, onClick = { Model.hapus(context); ada = false }) { Text("Hapus model (2,6 GB)") }
    if (pesan.isNotEmpty()) Text(pesan)
    if (usul.isNotEmpty() && !store.sudahPakaiAi) {
        usul.forEach { Text("• ${it.judul} (${it.stat})") }
        Button(onClick = { store.tambahQuestAi(usul); ubah() }) { Text("Tambahkan ke hari ini") }
    }
}
