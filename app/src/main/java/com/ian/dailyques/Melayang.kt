package com.ian.dailyques

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Handler
import android.os.Looper
import android.os.PowerManager
import android.provider.Settings
import android.view.Gravity
import android.view.View
import android.view.WindowManager
import android.view.animation.LinearInterpolator
import android.view.animation.OvershootInterpolator
import android.widget.FrameLayout
import android.widget.LinearLayout
import android.widget.TextView
import androidx.work.*
import java.time.LocalDate
import java.time.LocalTime
import java.util.concurrent.TimeUnit

private const val LAMA = 8000L

// Kartu popup di atas home screen atau aplikasi lain. Dipanggil dari thread latar (Worker),
// dan menunggu sampai popup selesai supaya proses aplikasi tidak dimatikan di tengah jalan.
fun popupMelayang(c: Context, ikon: String, judul: String, isi: String, aksen: Int, paksa: Boolean = false) {
    if (!Settings.canDrawOverlays(c) || !c.getSystemService(PowerManager::class.java).isInteractive) return
    val keadaan = ActivityManager.RunningAppProcessInfo().also { ActivityManager.getMyMemoryState(it) }
    // Saat aplikasi sedang dibuka, popup di dalam aplikasi sudah cukup.
    if (!paksa && keadaan.importance == ActivityManager.RunningAppProcessInfo.IMPORTANCE_FOREGROUND) return

    val utama = Handler(Looper.getMainLooper())
    utama.post {
        val wm = c.getSystemService(WindowManager::class.java)
        val dp = c.resources.displayMetrics.density
        fun px(n: Int) = (n * dp).toInt()
        fun teks(s: String, ukuran: Float, warna: Int, tebal: Boolean = false) = TextView(c).apply {
            text = s; textSize = ukuran; setTextColor(warna)
            if (tebal) typeface = Typeface.DEFAULT_BOLD
        }
        val akar = FrameLayout(c).apply { setPadding(px(12), px(8), px(12), px(12)) }
        fun tutup() { if (akar.isAttachedToWindow) wm.removeView(akar) }

        val kartu = LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(px(16), px(14), px(16), px(10))
            background = GradientDrawable().apply {
                setColor(0xFF191E38.toInt()); cornerRadius = 18 * dp; setStroke(px(2), aksen)
            }
        }
        val atas = LinearLayout(c).apply { gravity = Gravity.CENTER_VERTICAL }
        atas.addView(teks(ikon, 32f, Color.WHITE).apply { setPadding(0, 0, px(12), 0) })
        atas.addView(LinearLayout(c).apply {
            orientation = LinearLayout.VERTICAL
            addView(teks(judul, 16f, aksen, true))
            addView(teks(isi, 14f, 0xFFF1F2FF.toInt()).apply { maxLines = 3 })
        })
        kartu.addView(atas)

        val tombol = LinearLayout(c).apply { gravity = Gravity.END }
        fun aksi(s: String, warna: Int, klik: () -> Unit) = tombol.addView(
            teks(s, 14f, warna, true).apply {
                setPadding(px(14), px(12), px(14), px(12)); setOnClickListener { klik() }
            })
        aksi("Nanti", 0xFFB9BDDD.toInt()) { tutup() }
        aksi("Lihat quest", aksen) {
            tutup()
            c.startActivity(Intent(c, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        }
        kartu.addView(tombol)

        val waktu = View(c).apply { setBackgroundColor(aksen); pivotX = 0f }
        kartu.addView(waktu, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, px(4)))
        akar.addView(kartu)

        wm.addView(akar, WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE, PixelFormat.TRANSLUCENT
        ).apply { gravity = Gravity.TOP })

        kartu.translationY = -300 * dp
        kartu.animate().translationY(0f).setDuration(450).setInterpolator(OvershootInterpolator()).start()
        waktu.animate().scaleX(0f).setDuration(LAMA).setInterpolator(LinearInterpolator()).start()
        utama.postDelayed({ tutup() }, LAMA)
    }
    Thread.sleep(LAMA + 500)
}

// Side quest dadakan: diperiksa tiap 2 jam, peluang muncul 50%, hanya di jam bangun.
class Dadakan(c: Context, w: WorkerParameters) : Worker(c, w) {
    override fun doWork(): Result {
        val c = applicationContext
        val store = QuestStore(c)
        val p = Prefs(c)
        val bangun = p.getString("bangun", "7")!!.toInt()
        val tidur = p.getString("tidur", "22")!!.toInt().let { if (it == 0) 24 else it }
        val hari = LocalDate.now().toString()
        val jumlah = if (p.getString("sideHitungTgl", "") == hari) p.getInt("sideHitung", 0) else 0
        if (!store.hasProfile || !store.pengingat || store.hariKe > 30 || jumlah >= 2) return Result.success()
        if (LocalTime.now().hour !in bangun until tidur || (0..1).random() == 0) return Result.success()
        val aktif = if (p.getString("sideTgl", "") == hari) p.getString("side", "")!! else ""
        popupMelayang(c, "🧭", "Side quest muncul!",
            aktif.split("|", limit = 3).getOrNull(2) ?: "Ada tantangan di sekitarmu. Cari sekarang.",
            0xFF4DE1C1.toInt())
        return Result.success()
    }
}

fun jadwalkanDadakan(c: Context) {
    val req = PeriodicWorkRequestBuilder<Dadakan>(2, TimeUnit.HOURS)
        .setInitialDelay((20L..90L).random(), TimeUnit.MINUTES).build()
    WorkManager.getInstance(c).enqueueUniquePeriodicWork("dadakan", ExistingPeriodicWorkPolicy.KEEP, req)
}
