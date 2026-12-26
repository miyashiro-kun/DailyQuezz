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
        val nm = applicationContext.getSystemService(NotificationManager::class.java)
        nm.createNotificationChannel(NotificationChannel("quest", "Pengingat quest", NotificationManager.IMPORTANCE_DEFAULT))
        val buka = PendingIntent.getActivity(applicationContext, 0,
            Intent(applicationContext, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE)
        nm.notify(1, Notification.Builder(applicationContext, "quest")
            .setSmallIcon(R.drawable.ic_fg)
            .setContentTitle("Daily Quest").setContentText("Yuk cek quest hari ini!")
            .setContentIntent(buka).setAutoCancel(true).build())
        return Result.success()
    }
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
    harian(c, "pagi", bangun)
    harian(c, "malam", (tidur + 23) % 24)
}

fun batalkan(c: Context) {
    WorkManager.getInstance(c).cancelUniqueWork("pagi")
    WorkManager.getInstance(c).cancelUniqueWork("malam")
}
