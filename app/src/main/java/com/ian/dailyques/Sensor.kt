package com.ian.dailyques

import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.label.ImageLabeling
import com.google.mlkit.vision.label.defaults.ImageLabelerOptions
import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.hardware.*
import android.media.*
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import kotlinx.coroutines.*
import kotlin.math.sqrt

// Foto, suara, dan data gyro hanya diperiksa di HP, tidak disimpan atau dikirim.
@Composable
fun SensorQuest(jenis: String, judul: String, tuntas: () -> Unit) {
    when (jenis) {
        "kamera" -> Kamera(judul, tuntas)
        "mic" -> Mic(tuntas)
        else -> Gyro(tuntas)
    }
}

// Label bawaan ML Kit bersifat umum, jadi daftar cocoknya dibuat longgar.
private fun labelCocok(judul: String): Set<String> = when {
    "tempat tidur" in judul -> setOf("Bed", "Desk", "Table", "Room", "Furniture", "Pillow", "Chair", "Computer")
    "makanan" in judul -> setOf("Food", "Fruit", "Vegetable", "Cup", "Drink", "Juice", "Coffee", "Cuisine", "Tableware", "Bread")
    else -> emptySet()
}

@Composable
private fun Kamera(judul: String, tuntas: () -> Unit) {
    var pesan by remember { mutableStateOf("") }
    val labeler = remember { ImageLabeling.getClient(ImageLabelerOptions.DEFAULT_OPTIONS) }
    DisposableEffect(Unit) { onDispose { labeler.close() } }
    val ambil = rememberLauncherForActivityResult(ActivityResultContracts.TakePicturePreview()) { foto ->
        if (foto != null) {
            val cocok = labelCocok(judul)
            if (cocok.isEmpty()) tuntas()
            else labeler.process(InputImage.fromBitmap(foto, 0))
                .addOnSuccessListener { hasil ->
                    if (hasil.any { it.text in cocok }) tuntas() else pesan = "Fotonya belum cocok, coba lagi."
                }
                .addOnFailureListener { pesan = "Foto tidak bisa diperiksa. Coba lagi atau Lewati." }
        }
    }
    Button(onClick = { runCatching { ambil.launch(null) }.onFailure { pesan = "Kamera tidak bisa dibuka. Gunakan tombol Lewati." } }) { Text("Buka kamera") }
    if (pesan.isNotEmpty()) Text(pesan)
}

@Composable
private fun Mic(tuntas: () -> Unit) {
    var status by remember { mutableStateOf("Bicara minimal 3 detik") }
    var merekam by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val izin = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { ok ->
        if (!ok) status = "Izin mic ditolak. Gunakan tombol Lewati."
        else {
            merekam = true
            status = "Mendengarkan..."
            scope.launch {
                val berhasil = withContext(Dispatchers.IO) { runCatching { dengar() }.getOrDefault(false) }
                merekam = false
                if (berhasil) tuntas() else status = "Suara belum cukup terdengar, coba lagi"
            }
        }
    }
    Text(status)
    Button(enabled = !merekam, onClick = { izin.launch(Manifest.permission.RECORD_AUDIO) }) { Text("Mulai bicara") }
}

// Membaca mic maksimal 10 detik (potongan 0,1 detik), butuh 30 potongan bersuara.
@SuppressLint("MissingPermission")
private suspend fun dengar(): Boolean {
    val rate = 16000
    val min = AudioRecord.getMinBufferSize(rate, AudioFormat.CHANNEL_IN_MONO, AudioFormat.ENCODING_PCM_16BIT)
    val rec = AudioRecord(MediaRecorder.AudioSource.MIC, rate, AudioFormat.CHANNEL_IN_MONO,
        AudioFormat.ENCODING_PCM_16BIT, maxOf(min, rate))
    val buf = ShortArray(rate / 10)
    var keras = 0
    try {
        rec.startRecording()
        repeat(100) {
            currentCoroutineContext().ensureActive()
            val n = rec.read(buf, 0, buf.size)
            if (n > 0) {
                var total = 0.0
                for (i in 0 until n) total += buf[i].toDouble() * buf[i]
                if (sqrt(total / n) > 1000) keras++
            }
            if (keras >= 30) return true
        }
        return false
    } finally {
        rec.release()
    }
}

@Composable
private fun Gyro(tuntas: () -> Unit) {
    val context = LocalContext.current
    val view = LocalView.current
    val manager = remember { context.getSystemService(Context.SENSOR_SERVICE) as SensorManager }
    val sensor = remember { manager.getDefaultSensor(Sensor.TYPE_GYROSCOPE) }
    var mulai by remember { mutableStateOf(false) }
    var detik by remember { mutableIntStateOf(0) }
    val selesai by rememberUpdatedState(tuntas)

    if (sensor == null) {
        Text("HP ini tidak punya gyroscope.")
        Button(onClick = tuntas) { Text("Selesai manual") }
        return
    }
    if (mulai) DisposableEffect(Unit) {
        var awal = 0L
        var beres = false
        val listener = object : SensorEventListener {
            override fun onSensorChanged(e: SensorEvent) {
                val (x, y, z) = e.values
                if (awal == 0L || sqrt(x * x + y * y + z * z) > 0.15f) awal = e.timestamp
                detik = ((e.timestamp - awal) / 1_000_000_000L).toInt()
                if (detik >= 30 && !beres) { beres = true; selesai() }
            }
            override fun onAccuracyChanged(s: Sensor?, a: Int) {}
        }
        manager.registerListener(listener, sensor, SensorManager.SENSOR_DELAY_NORMAL)
        view.keepScreenOn = true
        onDispose { manager.unregisterListener(listener); view.keepScreenOn = false }
    }
    Text(if (mulai) "Diam: $detik / 30 detik" else "Letakkan HP di meja setelah menekan tombol")
    Button(enabled = !mulai, onClick = { mulai = true }) { Text("Mulai") }
}
