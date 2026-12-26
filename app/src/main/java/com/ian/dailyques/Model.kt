package com.ian.dailyques

import android.app.ActivityManager
import android.app.DownloadManager
import android.content.Context
import android.net.Uri
import java.io.File

// Diunduh oleh DownloadManager sistem, jadi tetap berjalan walau app ditutup.
object Model {
    private const val URL = "https://huggingface.co/litert-community/gemma-4-E2B-it-litert-lm/resolve/main/gemma-4-E2B-it.litertlm?download=true"

    private fun folder(c: Context) = c.getExternalFilesDir(null)!!
    fun file(c: Context) = File(folder(c), "gemma.litertlm")
    private fun sementara(c: Context) = File(folder(c), "gemma.part")
    private fun prefs(c: Context) = c.getSharedPreferences("model", Context.MODE_PRIVATE)
    private fun dm(c: Context) = c.getSystemService(DownloadManager::class.java)

    fun halangan(c: Context): String? {
        val mem = ActivityManager.MemoryInfo()
        c.getSystemService(ActivityManager::class.java).getMemoryInfo(mem)
        return when {
            // LiteRT-LM hanya menyediakan pustaka 64-bit.
            android.os.Build.SUPPORTED_64_BIT_ABIS.isEmpty() -> "HP 32-bit belum didukung."
            mem.totalMem < 5_500_000_000L -> "RAM HP kurang (perlu sekitar 6 GB)."
            folder(c).usableSpace < 3_500_000_000L -> "Ruang kosong kurang (perlu 3,5 GB)."
            else -> null
        }
    }

    fun unduh(c: Context) {
        sementara(c).delete()
        val id = dm(c).enqueue(DownloadManager.Request(Uri.parse(URL))
            .setTitle("Model AI Daily Quest")
            .setAllowedOverMetered(false)
            .setDestinationInExternalFilesDir(c, null, "gemma.part"))
        prefs(c).edit().putLong("id", id).apply()
    }

    // null = tidak sedang mengunduh. Kalau selesai, file dipindah ke nama akhirnya.
    fun kemajuan(c: Context): String? {
        val id = prefs(c).getLong("id", -1)
        if (id < 0) return null
        var hasil: String? = null
        dm(c).query(DownloadManager.Query().setFilterById(id))?.use { k ->
            if (!k.moveToFirst()) return@use
            fun angka(n: String) = k.getLong(k.getColumnIndexOrThrow(n))
            when (angka(DownloadManager.COLUMN_STATUS).toInt()) {
                DownloadManager.STATUS_SUCCESSFUL -> sementara(c).renameTo(file(c))
                DownloadManager.STATUS_FAILED -> {}
                else -> {
                    val mb = angka(DownloadManager.COLUMN_BYTES_DOWNLOADED_SO_FAR) / 1_000_000
                    hasil = "Mengunduh: $mb MB dari sekitar 2.600 MB (hanya lewat Wi-Fi)"
                }
            }
        }
        if (hasil == null) prefs(c).edit().remove("id").apply()
        return hasil
    }

    fun hapus(c: Context) {
        val id = prefs(c).getLong("id", -1)
        if (id >= 0) dm(c).remove(id)
        prefs(c).edit().clear().apply()
        file(c).delete()
        sementara(c).delete()
    }
}
