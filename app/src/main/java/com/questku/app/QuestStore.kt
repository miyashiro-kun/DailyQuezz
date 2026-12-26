package com.questku.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.time.LocalDate
import java.time.temporal.ChronoUnit

data class Quest(val judul: String, val stat: String, val poin: Int)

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
            Quest(q.getString("judul"), q.getString("stat"), q.getInt("poin"))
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
        fun ambil(t: String?, n: Int) =
            bank.filter { it.getString("tujuan") == t && cocok(it) }.shuffled().take(n)

        return JSONArray((ambil("umum", nUmum) + ambil(tujuan, nTujuan)).map { q ->
            val nilai = q.getJSONArray("nilai")
            val n = if (nilai.length() > 0) nilai.getInt(level).toString() else ""
            JSONObject().put("judul", q.getString("judul").replace("{n}", n))
                .put("stat", q.getString("stat")).put("poin", q.getInt("poin"))
        })
    }

    fun lanjut(q: Quest, selesai: Boolean) {
        if (selesai) dao.tambah(Log(tanggal = LocalDate.now().toString(), stat = q.stat, poin = q.poin))
        p.edit().putInt("index", index + 1).apply()
    }
}
