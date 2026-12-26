package com.ian.dailyques

import android.content.Intent
import android.net.Uri
import android.provider.Settings
import android.widget.Toast
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.workDataOf
import java.util.concurrent.TimeUnit
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import kotlinx.coroutines.delay

private val TUJUAN = listOf("fit" to "Badan fit", "fokus" to "Lebih fokus", "pede" to "Percaya diri",
    "disiplin" to "Disiplin", "mental" to "Kesehatan mental", "hemat" to "Hemat uang", "sosial" to "Hubungan sosial",
    "digital" to "Digital detox", "skill" to "Keterampilan", "keluarga" to "Keharmonisan keluarga")

@Composable
fun Atur(store: QuestStore, ubah: () -> Unit) {
    val context = LocalContext.current
    JudulHalaman("Atur")

    Kartu {
        KepalaBaris("🎯", "Fokus quest", "Berlaku hari ini jika belum ada yang dikerjakan", Color(0xFF7C3AED))
        Pilihan(TUJUAN, store.tujuan) {
            store.gantiTujuan(it); notifQuest(context, bunyi = false); ubah()
        }
        if (store.tujuan == "fit") {
            Text("Ada cedera atau kondisi yang membatasi olahraga? Jika ada, konsultasikan ke dokter.")
            Pilihan(listOf("ya" to "Ya", "tidak" to "Tidak"), store.terbatas) {
                store.aturTerbatas(it); notifQuest(context, bunyi = false); ubah()
            }
        }
    }

    Kartu {
        KepalaBaris("📝", "Quest pribadi", "Misalnya ibadah. Opsional", Color(0xFF2563EB))
        var teks by remember { mutableStateOf(store.pribadi) }
        var tersimpan by remember { mutableStateOf(false) }
        OutlinedTextField(value = teks, onValueChange = { teks = it; tersimpan = false },
            modifier = Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), label = { Text("Tulis quest") })
        FilledTonalButton(onClick = { store.pribadi = teks; tersimpan = true }) {
            Text(if (tersimpan) "Tersimpan ✓" else "Simpan")
        }
        if (tersimpan) Text("Muncul di daftar berikutnya.", style = MaterialTheme.typography.bodySmall)
    }

    Kartu {
        var aktif by remember { mutableStateOf(store.pengingat) }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.weight(1f)) {
                KepalaBaris("🔔", "Pengingat", "Menyesuaikan jam aktifmu", Color(0xFFDB5A0B))
            }
            Switch(checked = aktif, onCheckedChange = { aktif = it; store.aturPengingat(it) })
        }
        TombolPopup()
        TombolRumah()
    }

    KartuModel()
}

@Composable
private fun TombolPopup() {
    val context = LocalContext.current
    FilledTonalButton(modifier = Modifier.fillMaxWidth(), onClick = {
        if (!Settings.canDrawOverlays(context)) {
            context.startActivity(Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + context.packageName)))
        } else {
            WorkManager.getInstance(context).enqueue(OneTimeWorkRequestBuilder<Reminder>()
                .setInitialDelay(5, TimeUnit.SECONDS).setInputData(workDataOf("tes" to true)).build())
            Toast.makeText(context, "Tekan home, popup muncul sebentar lagi", Toast.LENGTH_LONG).show()
        }
    }) { Text("Coba popup di home screen") }
}

@Composable
private fun TombolRumah() {
    val context = LocalContext.current
    val p = remember { Prefs(context) }
    var ada by remember { mutableStateOf(p.getString("rumahLat", null) != null) }
    if (ada) TextButton(onClick = {
        p.hapus("rumahLat", "rumahLon", "rumahNegara")
        ada = false
        Toast.makeText(context, "Buka Beranda saat di rumah, lalu tandai lagi", Toast.LENGTH_LONG).show()
    }) { Text("Atur ulang lokasi rumah") }
}

@Composable
private fun KartuModel() {
    val context = LocalContext.current
    var ada by remember { mutableStateOf(Model.file(context).exists()) }
    var kemajuan by remember { mutableStateOf<String?>(null) }
    var putaran by remember { mutableIntStateOf(0) }
    var pesan by remember { mutableStateOf("") }

    LaunchedEffect(putaran) {
        do {
            kemajuan = Model.kemajuan(context)
            ada = Model.file(context).exists()
            if (kemajuan != null) delay(1000)
        } while (kemajuan != null)
        if (putaran > 0 && !ada && pesan.isEmpty()) pesan = "Unduhan gagal. Coba lagi."
    }

    Kartu {
        KepalaBaris("✨", "Model AI Gemma", "Gemma 4 E2B, sekitar 2,6 GB", Color(0xFF7C3AED))
        val halangan = if (ada) null else Model.halangan(context)
        val jalan = kemajuan
        when {
            jalan != null -> {
                Text(jalan, style = MaterialTheme.typography.bodySmall)
                LinearProgressIndicator(Modifier.fillMaxWidth())
                TextButton(onClick = { Model.hapus(context); pesan = "Unduhan dibatalkan."; putaran++ }) { Text("Batalkan") }
            }
            ada -> {
                Text("Siap dipakai ✓")
                TextButton(onClick = { Model.hapus(context); pesan = ""; ada = false }) { Text("Hapus model") }
            }
            halangan != null -> Text(halangan)
            else -> Button(onClick = {
                pesan = ""
                runCatching { Model.unduh(context) }.onSuccess { putaran++ }
                    .onFailure { pesan = "Unduhan tidak bisa dimulai." }
            }) { Text("Unduh lewat Wi-Fi") }
        }
        if (pesan.isNotEmpty()) Text(pesan, style = MaterialTheme.typography.bodySmall)
    }
}
