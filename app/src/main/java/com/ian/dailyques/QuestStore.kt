package com.ian.dailyques

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class Quest(val judul: String, val stat: String, val poin: Int, val sensor: String = "")

data class Kunci(val id: String, val nama: String, val syarat: String, val kini: Int, val target: Int) {
    val terbuka get() = kini >= target
}

val STATS = listOf("disiplin", "fokus", "percaya diri", "kesehatan")

class QuestStore(private val context: Context) {
    private val p = context.getSharedPreferences("questku", Context.MODE_PRIVATE)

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

    // Daftar quest dibuat sekali per hari, lalu disimpan.
    fun questHariIni(): List<Quest> {
        val today = LocalDate.now().toString()
        if (p.getString("tanggal", "") != today) {
            p.edit().putString("tanggal", today).putString("quests", buat().toString())
                .putInt("index", 0).apply()
        }
        val a = JSONArray(p.getString("quests", "[]"))
        return List(a.length()) {
            val q = a.getJSONObject(it)
            Quest(q.getString("judul"), q.getString("stat"), q.getInt("poin"), q.optString("sensor"))
        }
    }

    private fun buat(): JSONArray {
        val a = JSONArray(context.assets.open("quests.json").bufferedReader().use { it.readText() })
        val bank = List(a.length()) { a.getJSONObject(it) }
        val tujuan = p.getString("tujuan", "disiplin")
        val aktivitas = p.getString("aktivitas", "")!!
        // Jika ada cedera atau keterbatasan, quest fit tetap di level ringan.
        val waktu = p.getString("waktu", "30")
        val usia = p.getString("usia", "")
        // Batas level: cedera, waktu sempit, atau usia di bawah 18 / di atas 40 untuk fit.
        val batas = when {
            tujuan == "fit" && p.getString("terbatas", "") == "ya" -> 0
            waktu == "15" -> 1
            tujuan == "fit" && (usia == "<18" || usia == ">40") -> 2
            else -> 3
        }
        val level = ((hariKe - 1) / 7).coerceIn(0, batas)
        val (nUmum, nTujuan) = when (waktu) { "15" -> 1 to 2; "60" -> 2 to 5; else -> 2 to 3 }

        fun cocok(q: JSONObject): Boolean {
            val u = q.getJSONArray("untuk")
            return u.length() == 0 || (0 until u.length()).any { u.getString(it) == aktivitas }
        }
        val terbuka = daftarKunci().filter { it.terbuka }.map { it.id }.toSet()
        fun ambil(t: String?, n: Int, jenis: String = "biasa"): List<JSONObject> {
            var pool = bank.filter {
                it.getString("tujuan") == t && it.optString("jenis", "biasa") == jenis && cocok(it)
            }
            // Quest harian terbuka bertahap sesuai jumlah quest yang sudah diselesaikan.
            if (jenis == "biasa") pool = pool.filterIndexed { i, _ -> logs().size >= syaratQuest(i) }
            return pool.shuffled().take(n)
        }

        fun jadi(q: JSONObject, awalan: String = ""): List<JSONObject> {
            val nilai = q.getJSONArray("nilai")
            val n = if (nilai.length() > 0) nilai.getInt(level).toString() else ""
            return q.getString("judul").replace("{n}", n).split("||").map {
                JSONObject().put("judul", awalan + it).put("stat", q.getString("stat")).put("poin", q.getInt("poin")).put("sensor", q.optString("sensor"))
            }
        }

        // Kemarin tidak ada quest selesai: hari ini cukup quest pemulihan yang ringan.
        val kemarin = LocalDate.now().minusDays(1).toString()
        if (hariKe > 1 && logs().none { it.tanggal == kemarin }) {
            return JSONArray(ambil("umum", 2, "pulih").flatMap { jadi(it, "PEMULIHAN: ") })
        }

        val hasil = (ambil("umum", nUmum) + ambil(tujuan, nTujuan)).flatMap { jadi(it) }.toMutableList()
        p.getString("pribadi", "")!!.takeIf { it.isNotBlank() }?.let {
            hasil += JSONObject().put("judul", it).put("stat", "disiplin").put("poin", 10)
        }
        if ("rantai" in terbuka && waktu != "15" && hariKe % 3 == 0) ambil("umum", 1, "rantai").forEach { hasil += jadi(it, "BERANTAI: ") }
        // Satu quest sensor per hari, dipilih dari jenis yang sudah terbuka.
        listOf("kamera", "mic", "gyro").filter { it in terbuka }.randomOrNull()?.let { jenis ->
            ambil("umum", 1, jenis).forEach { hasil += jadi(it) }
        }
        val akhirPekan = LocalDate.now().dayOfWeek.value >= 6
        if ("akhirpekan" in terbuka && akhirPekan) ambil("umum", 1, "akhirpekan").forEach { hasil += jadi(it, "AKHIR PEKAN: ") }
        if ("bonus" in terbuka && (1..3).random() == 1) ambil("umum", 1, "bonus").forEach { hasil += jadi(it, "BONUS: ") }
        val terbatas = tujuan == "fit" && p.getString("terbatas", "") == "ya"
        if ("boss" in terbuka && hariKe % 7 == 0 && !terbatas) ambil(tujuan, 1, "boss").forEach { hasil += jadi(it, "BOSS: ") }
        return JSONArray(hasil)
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
        val a = JSONArray(context.assets.open("quests.json").bufferedReader().use { it.readText() })
        val bank = List(a.length()) { a.getJSONObject(it) }
        val aktivitas = p.getString("aktivitas", "")
        return listOf("umum", p.getString("tujuan", "disiplin")).flatMap { t ->
            bank.filter { q ->
                val u = q.getJSONArray("untuk")
                q.getString("tujuan") == t && q.optString("jenis", "biasa") == "biasa" &&
                    (u.length() == 0 || (0 until u.length()).any { u.getString(it) == aktivitas })
            }.mapIndexed { i, q -> q.getString("judul").replace("{n}", "…") to syaratQuest(i) }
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
