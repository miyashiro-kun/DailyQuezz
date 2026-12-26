package com.ian.dailyques

import android.app.Activity
import android.os.Bundle
import android.widget.TextView
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.health.connect.client.HealthConnectClient
import androidx.health.connect.client.PermissionController
import androidx.health.connect.client.permission.HealthPermission
import androidx.health.connect.client.records.StepsRecord
import androidx.health.connect.client.request.AggregateRequest
import androidx.health.connect.client.time.TimeRangeFilter
import kotlinx.coroutines.launch
import java.time.LocalDate
import java.time.LocalDateTime

class IzinActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(TextView(this).apply {
            setPadding(48, 96, 48, 48)
            text = "Daily Quest hanya membaca jumlah langkah hari ini untuk memeriksa quest jalan kaki. Data tidak disimpan atau dikirim."
        })
    }
}

// Target: 100 langkah per menit quest. Tombol manual tetap ada di layar utama.
@Composable
fun CekLangkah(judul: String, tuntas: () -> Unit) {
    val context = LocalContext.current
    if (HealthConnectClient.getSdkStatus(context) != HealthConnectClient.SDK_AVAILABLE) return
    val menit = Regex("(\\d+) menit").find(judul)?.groupValues?.get(1)?.toInt() ?: return
    val target = menit * 100L
    val client = remember { HealthConnectClient.getOrCreate(context) }
    val izinBaca = HealthPermission.getReadPermission(StepsRecord::class)
    val scope = rememberCoroutineScope()
    var status by remember { mutableStateOf("Target $target langkah hari ini") }

    fun periksa() {
        scope.launch {
            runCatching {
                val hasil = client.aggregate(AggregateRequest(setOf(StepsRecord.COUNT_TOTAL),
                    TimeRangeFilter.between(LocalDate.now().atStartOfDay(), LocalDateTime.now())))
                hasil[StepsRecord.COUNT_TOTAL] ?: 0L
            }.onSuccess { if (it >= target) tuntas() else status = "$it / $target langkah" }
                .onFailure { status = "Langkah belum bisa dibaca" }
        }
    }

    val minta = rememberLauncherForActivityResult(PermissionController.createRequestPermissionResultContract()) {
        if (izinBaca in it) periksa() else status = "Izin langkah ditolak"
    }
    Text(status)
    OutlinedButton(onClick = {
        scope.launch {
            if (izinBaca in client.permissionController.getGrantedPermissions()) periksa()
            else minta.launch(setOf(izinBaca))
        }
    }) { Text("Cek langkah") }
}
