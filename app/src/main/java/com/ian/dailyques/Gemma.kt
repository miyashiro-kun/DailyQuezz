package com.ian.dailyques

import android.content.Context
import com.google.ai.edge.litertlm.Backend
import com.google.ai.edge.litertlm.Engine
import com.google.ai.edge.litertlm.EngineConfig
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

// Gemma dijalankan di HP lewat LiteRT-LM. Mesin dibuka saat dipakai lalu ditutup supaya RAM lega.
object Gemma {
    private val kunci = Mutex()

    suspend fun tanya(c: Context, perintah: String): String = kunci.withLock {
        withContext(Dispatchers.IO) {
            // GPU lebih cepat, tapi tidak semua HP mendukung.
            runCatching { jalankan(c, perintah, Backend.GPU()) }
                .getOrElse { jalankan(c, perintah, Backend.CPU()) }
        }
    }

    private fun jalankan(c: Context, perintah: String, backend: Backend): String {
        val config = EngineConfig(modelPath = Model.file(c).absolutePath, backend = backend,
            cacheDir = c.cacheDir.path)
        return Engine(config).use { mesin ->
            mesin.initialize()
            mesin.createConversation().use { it.sendMessage(perintah).toString() }
        }
    }
}
