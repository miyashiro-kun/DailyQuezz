package com.ian.dailyques

import android.content.Context
import dagger.hilt.android.qualifiers.ApplicationContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import javax.inject.Inject
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@Serializable
data class Quest(val judul: String, val stat: String, val poin: Int, val sensor: String = "")

data class Kunci(val id: String, val nama: String, val syarat: String, val kini: Int, val target: Int) {
    val terbuka get() = kini >= target
}

@Serializable
data class Template(val tujuan: String, val judul: String, val stat: String, val poin: Int,
    val nilai: List<Int> = emptyList(), val untuk: List<String> = emptyList(),
    val jenis: String = "biasa", val sensor: String = "")

val STATS = listOf("disiplin", "fokus", "percaya diri", "kesehatan")

class QuestStore @Inject constructor(@ApplicationContext private val context: Context) {
    private val p = Prefs(context)

    val hasProfile get() = p.contains("usia")
    private val dao = db(context).dao()
    val hariKe get() = ChronoUnit.DAYS.between(
        LocalDate.parse(p.getString("mulai", LocalDate.now().toString())), LocalDate.now()
    ).toInt() + 1
    val index get() = p.getInt("index", 0)
    val mulai: LocalDate get() = LocalDate.parse(p.getString("mulai", LocalDate.now().toString()))
    val pengingat get() = p.getBoolean("pengingat", true)
    fun logs() = dao.semua()
    fun hariAktif() = logs().map { it.tanggal }.toSet().size
    fun poin(stat: String) = logs().filter { it.stat == stat }.sumOf { it.poin }

    // Streak: satu hari bolong per minggu program dimaafkan. Kedua: streak dan sisa nyawa.
    fun streak(): Pair<Int, Int> {
        val aktif = logs().map { it.tanggal }.toSet()
        var streak = 0
        val terpakai = mutableSetOf<Int>()
        for (i in 0 until hariKe) {
            if (mulai.plusDays(i.toLong()).toString() in aktif) streak++
            else if (i < hariKe - 1 && !terpakai.add(i / 7)) streak = 0
        }
        return streak to if ((hariKe - 1) / 7 in terpakai) 0 else 1
    }

    fun simpanProfil(jawaban: Map<String, String>) {
        val e = p.edit().clear()
        jawaban.forEach { (k, v) -> e.putString(k, v) }
        e.putString("mulai", LocalDate.now().toString()).apply()
        dao.hapus()
        jadwalkan(context, jawaban.getValue("bangun").toInt(), jawaban.getValue("tidur").toInt())
    }

    fun aturPengingat(aktif: Boolean) {
        p.edit().putBoolean("pengingat", aktif).apply()
        if (aktif) jadwalkan(context, p.getString("bangun", "6")!!.toInt(), p.getString("tidur", "22")!!.toInt())
        else batalkan(context)
    }

    fun reset() {
        batalkan(context)
        dao.hapus()
        p.edit().clear().apply()
    }

    fun questHariIni(): List<Quest> {
        val today = LocalDate.now().toString()
        if (p.getString("tanggal", "") != today) {
            p.edit().putString("tanggal", today).putString("quests", Json.encodeToString(buat()))
                .putInt("index", 0).apply()
        }
        return Json.decodeFromString(p.getString("quests", "[]")!!)
    }

    private val bank: List<Template> by lazy {
        Json.decodeFromString(context.assets.open("quests.json").bufferedReader().use { it.readText() })
    }

    private fun Template.cocok(aktivitas: String) = untuk.isEmpty() || aktivitas in untuk

    private fun buat(): List<Quest> {
        val tujuan = p.getString("tujuan", "disiplin")!!
        val aktivitas = p.getString("aktivitas", "")!!
        val waktu = p.getString("waktu", "30")
        val usia = p.getString("usia", "")
        val terbatas = tujuan == "fit" && p.getString("terbatas", "") == "ya"
        val batas = when {
            terbatas -> 0
            waktu == "15" -> 1
            tujuan == "fit" && (usia == "<18" || usia == ">40") -> 2
            else -> 3
        }
        val level = ((hariKe - 1) / 7).coerceIn(0, batas)
        val (nUmum, nTujuan) = when (waktu) { "15" -> 1 to 2; "60" -> 2 to 5; else -> 2 to 3 }
        val terbuka = daftarKunci().filter { it.terbuka }.map { it.id }.toSet()
        val selesai = logs().size

        fun ambil(t: String, n: Int, jenis: String = "biasa"): List<Template> {
            var pool = bank.filter { it.tujuan == t && it.jenis == jenis && it.cocok(aktivitas) }
            if (jenis == "biasa") pool = pool.filterIndexed { i, _ -> selesai >= syaratQuest(i) }
            return pool.shuffled().take(n)
        }
        fun jadi(q: Template, awalan: String = ""): List<Quest> {
            val n = q.nilai.getOrNull(level)?.toString() ?: ""
            return q.judul.replace("{n}", n).split("||").map { Quest(awalan + it, q.stat, q.poin, q.sensor) }
        }

        val kemarin = LocalDate.now().minusDays(1).toString()
        if (hariKe > 1 && logs().none { it.tanggal == kemarin }) {
            return ambil("umum", 2, "pulih").flatMap { jadi(it, "PEMULIHAN: ") }
        }
        val hasil = (ambil("umum", nUmum) + ambil(tujuan, nTujuan)).flatMap { jadi(it) }.toMutableList()
        if (pribadi.isNotBlank()) hasil += Quest(pribadi, "disiplin", 10)
        if ("rantai" in terbuka && waktu != "15" && hariKe % 3 == 0) ambil("umum", 1, "rantai").forEach { hasil += jadi(it, "BERANTAI: ") }
        listOf("kamera", "mic", "gyro").filter { it in terbuka }.randomOrNull()?.let { jenis ->
            ambil("umum", 1, jenis).forEach { hasil += jadi(it) }
        }
        if ("akhirpekan" in terbuka && LocalDate.now().dayOfWeek.value >= 6)
            ambil("umum", 1, "akhirpekan").forEach { hasil += jadi(it, "AKHIR PEKAN: ") }
        if ("bonus" in terbuka && (1..3).random() == 1) ambil("umum", 1, "bonus").forEach { hasil += jadi(it, "BONUS: ") }
        if ("boss" in terbuka && hariKe % 7 == 0 && !terbatas) ambil(tujuan, 1, "boss").forEach { hasil += jadi(it, "BOSS: ") }
        return hasil
    }

    fun daftarKunci(): List<Kunci> {
        val logs = logs()
        return listOf(
            Kunci("kamera", "Quest Kamera", "Selesaikan 3 quest", logs.size, 3),
            Kunci("mic", "Quest Suara", "Selesaikan 8 quest", logs.size, 8),
            Kunci("gyro", "Quest Gerak", "Selesaikan 12 quest", logs.size, 12),
            Kunci("rantai", "Quest Berantai", "Selesaikan 5 quest", logs.size, 5),
            Kunci("bonus", "Quest Bonus", "Capai streak 3 hari", streak().first, 3),
            Kunci("akhirpekan", "Quest Akhir Pekan", "Kumpulkan 100 poin di satu stat", STATS.maxOf { poin(it) }, 100),
            Kunci("boss", "Boss Quest", "Selesaikan 20 quest, muncul tiap hari ke-7", logs.size, 20)
        )
    }

    // 3 quest pertama tiap kelompok langsung terbuka, berikutnya satu per 5 quest selesai.
    private fun syaratQuest(i: Int) = maxOf(0, i - 2) * 5

    // Judul quest harian milik user beserta jumlah quest yang dibutuhkan untuk membukanya.
    fun katalog(): List<Pair<String, Int>> {
        val aktivitas = p.getString("aktivitas", "")!!
        return listOf("umum", p.getString("tujuan", "disiplin")!!).flatMap { t ->
            bank.filter { it.tujuan == t && it.jenis == "biasa" && it.cocok(aktivitas) }
                .mapIndexed { i, q -> q.judul.replace("{n}", "…") to syaratQuest(i) }
        }
    }

    var pribadi: String
        get() = p.getString("pribadi", "")!!
        set(v) = p.edit().putString("pribadi", v.trim()).apply()

    fun lanjut(q: Quest, selesai: Boolean) {
        if (selesai) dao.tambah(Log(tanggal = LocalDate.now().toString(), stat = q.stat, poin = q.poin))
        p.edit().putInt("index", index + 1).apply()
    }
}
