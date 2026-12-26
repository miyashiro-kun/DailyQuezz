package com.ian.dailyques

import android.app.*
import android.content.Context
import android.content.Intent
import androidx.work.*
import java.time.Duration
import java.time.LocalDateTime
import java.util.concurrent.TimeUnit

class Reminder(c: Context, w: WorkerParameters) : Worker(c, w) {
    override fun doWork(): Result {
        val tes = inputData.getBoolean("tes", false)
        if (!tes) notifQuest(applicationContext, bunyi = true)
        val store = QuestStore(applicationContext)
        if (!tes && (!store.hasProfile || !store.pengingat || store.hariKe > 30)) return Result.success()
        val q = store.questHariIni().getOrNull(store.index)
        if (q != null) popupMelayang(applicationContext, IKON[q.stat] ?: "⭐", "Quest baru! +${q.poin} XP",
            q.judul, 0xFFFFC857.toInt(), paksa = tes)
        else if (tes) popupMelayang(applicationContext, "🏆", "Popup berhasil!", "Semua quest hari ini tuntas.",
            0xFFFFC857.toInt(), paksa = true)
        return Result.success()
    }
}

// Menampilkan quest yang sedang aktif. Quest berikutnya tetap tersembunyi.
fun notifQuest(c: Context, bunyi: Boolean) {
    perbaruiWidget(c)
    val store = QuestStore(c.applicationContext)
    if (!store.hasProfile || !store.pengingat || store.hariKe > 30) return
    val q = store.questHariIni().getOrNull(store.index)
    val judul = if (q == null) "Semua quest hari ini tuntas" else "Quest: ${q.judul}"
    val isi = if (q == null) "Sampai besok!" else "+${q.poin} XP ${q.stat}"
    val nm = c.getSystemService(NotificationManager::class.java)
    nm.createNotificationChannel(NotificationChannel("quest_popup", "Pengingat quest", NotificationManager.IMPORTANCE_HIGH))
    val buka = PendingIntent.getActivity(c, 0, Intent(c, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
    nm.notify(1, Notification.Builder(c, "quest_popup")
        .setSmallIcon(R.drawable.ic_mono)
        .setContentTitle(judul).setContentText(isi)
        .setStyle(Notification.BigTextStyle().bigText("$judul\n$isi"))
        .setOnlyAlertOnce(!bunyi)
        .setContentIntent(buka).setAutoCancel(true).build())
}

private fun harian(c: Context, nama: String, jam: Int) {
    val now = LocalDateTime.now()
    var target = now.toLocalDate().atTime(jam, 0)
    if (!target.isAfter(now)) target = target.plusDays(1)
    val req = PeriodicWorkRequestBuilder<Reminder>(24, TimeUnit.HOURS)
        .setInitialDelay(Duration.between(now, target).toMillis(), TimeUnit.MILLISECONDS).build()
    WorkManager.getInstance(c).enqueueUniquePeriodicWork(nama, ExistingPeriodicWorkPolicy.CANCEL_AND_REENQUEUE, req)
}

// Pagi saat jam bangun, malam satu jam sebelum tidur.
fun jadwalkan(c: Context, bangun: Int, tidur: Int) {
    jadwalkanDadakan(c)
    harian(c, "pagi", bangun)
    harian(c, "malam", (tidur + 23) % 24)
}

fun jadwalkanAktif(c: Context, jam: Int) = harian(c, "aktif", jam)

fun batalkan(c: Context) {
    WorkManager.getInstance(c).cancelUniqueWork("dadakan")
    WorkManager.getInstance(c).cancelUniqueWork("aktif")
    WorkManager.getInstance(c).cancelUniqueWork("pagi")
    WorkManager.getInstance(c).cancelUniqueWork("malam")
}
