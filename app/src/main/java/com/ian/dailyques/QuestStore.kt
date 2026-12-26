package com.ian.dailyques

import android.content.Context
import kotlinx.serialization.Serializable
import kotlinx.serialization.decodeFromString
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.time.LocalDate
import java.time.temporal.ChronoUnit

@Serializable
data class Quest(val judul: String, val stat: String, val poin: Int, val sensor: String = "", val kategori: String = "")

data class Kunci(val id: String, val nama: String, val syarat: String, val kini: Int, val target: Int) {
    val terbuka get() = kini >= target
}

@Serializable
data class Template(val tujuan: String, val judul: String, val stat: String, val poin: Int,
    val nilai: List<Int> = emptyList(), val untuk: List<String> = emptyList(),
    val jenis: String = "biasa", val sensor: String = "",
    val kategori: String = "", val energi: Int = 1)

val STATS = listOf("disiplin", "fokus", "percaya diri", "kesehatan")

class QuestStore(private val context: Context) {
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
        if (aktif) {
            jadwalkan(context, p.getString("bangun", "6")!!.toInt(), p.getString("tidur", "22")!!.toInt())
            jamAktif()?.let { jadwalkanAktif(context, it) }
        } else batalkan(context)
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
        val level = (((hariKe - 1) / 7).coerceIn(0, batas) - if (energi == "rendah") 1 else 0).coerceAtLeast(0)
        var (nUmum, nTujuan) = when (waktu) { "15" -> 1 to 2; "60" -> 2 to 5; else -> 2 to 3 }
        if (energi == "rendah") { nUmum = 1; nTujuan = 1 }
        if (energi == "tinggi") nTujuan++
        if (hariBerat()) nTujuan = (nTujuan - 1).coerceAtLeast(1)
        val terbuka = daftarKunci().filter { it.terbuka }.map { it.id }.toSet()
        val selesai = logs().size

        fun ambil(t: String, n: Int, jenis: String = "biasa"): List<Template> {
            var pool = bank.filter { it.tujuan == t && it.jenis == jenis && it.cocok(aktivitas) }
            if (jenis == "biasa") {
                val (baru, dasar) = pool.partition { it.kategori.isNotEmpty() }
                val maksEnergi = when { terbatas || energi == "rendah" -> 1; energi == "tinggi" -> 3; else -> 2 }
                pool = dasar.filterIndexed { i, _ -> selesai >= syaratQuest(i) } + baru.filter { it.energi <= maksEnergi && !(terbatas && it.tujuan == "fit") }
            }
            val hariIni = LocalDate.now().toEpochDay().toInt()
            // Skor kecil menang: acak + sering dilewati + baru saja muncul.
            fun skor(q: Template): Double {
                if (q.kategori.isEmpty()) return Math.random() + q.judul.split("||").sumOf { p.getInt(kunciLewat(it), 0) } * 0.3
                val jeda = hariIni - p.getInt("muncul_" + q.kategori, 0)
                return Math.random() - sukaDurasi(q.judul) * 0.3 + p.getInt("lewat_" + q.kategori, 0) * 0.3 + if (jeda in 1..4) (5 - jeda) * 0.25 else 0.0
            }
            // Satu quest per kategori dalam sekali ambil.
            val pilih = pool.map { it to skor(it) }.sortedBy { it.second }.map { it.first }
                .distinctBy { it.kategori.ifEmpty { it.judul } }.take(n)
            val e = p.edit()
            pilih.filter { it.kategori.isNotEmpty() }.forEach { e.putInt("muncul_" + it.kategori, hariIni) }
            e.apply()
            return pilih
        }
        fun jadi(q: Template, awalan: String = ""): List<Quest> {
            val n = q.nilai.getOrNull(level)?.toString() ?: ""
            return q.judul.replace("{n}", n).split("||").map { Quest(awalan + it, q.stat, q.poin, q.sensor, q.kategori) }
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
        if ("boss" in terbuka && hariKe % 7 == 0 && !terbatas && energi != "rendah") ambil(tujuan, 1, "boss").forEach { hasil += jadi(it, "BOSS: ") }
        return hasil.sortedBy { urutanWaktu(it.judul) }
    }

    private fun kunciLewat(judul: String) =
        "lewat_" + judul.substringAfter(": ").replace("{n}", "#").replace(Regex("\\d+"), "#")

    private fun urutanWaktu(judul: String): Int {
        val j = judul.lowercase()
        return when {
            "setelah bangun" in j || "tempat tidur" in j || "pagi" in j -> 0
            "tidur" in j || "besok" in j || "malam" in j -> 2
            else -> 1
        }
    }

    val energi: String
        get() = if (p.getString("energiTgl", "") == LocalDate.now().toString()) p.getString("energi", "")!! else ""

    fun aturEnergi(nilai: String) {
        p.edit().putString("energi", nilai).putString("energiTgl", LocalDate.now().toString())
            .putString("tanggal", "").apply()
    }

    val tujuan get() = p.getString("tujuan", "disiplin")!!
    val terbatas get() = p.getString("terbatas", "ya")!!

    // Poin dan streak tetap. Daftar hari ini hanya diganti kalau belum ada quest yang diproses.
    fun gantiTujuan(baru: String) {
        val e = p.edit().putString("tujuan", baru)
        if (baru == "fit" && !p.contains("terbatas")) e.putString("terbatas", "ya")
        if (index == 0) e.putString("tanggal", "")
        e.apply()
    }

    fun aturTerbatas(nilai: String) {
        val e = p.edit().putString("terbatas", nilai)
        if (index == 0) e.putString("tanggal", "")
        e.apply()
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

    private fun menit(judul: String) = Regex("(\\d+) menit").find(judul)?.groupValues?.get(1)?.toInt()

    private fun catatPola(q: Quest, selesai: Boolean) {
        val hari = LocalDate.now().dayOfWeek.value
        val e = p.edit()
        val kunciHari = (if (selesai) "hariSelesai_" else "hariLewat_") + hari
        e.putInt(kunciHari, p.getInt(kunciHari, 0) + 1)
        menit(q.judul)?.let { e.putInt("durasi_$it", (p.getInt("durasi_$it", 0) + if (selesai) 1 else -1).coerceIn(0, 20)) }
        if (selesai) {
            val jam = java.time.LocalTime.now().hour
            e.putInt("jam_$jam", p.getInt("jam_$jam", 0) + 1)
        }
        e.apply()
        // Pengingat tambahan dipasang ulang hanya kalau jam aktifnya berubah.
        val baru = jamAktif() ?: return
        if (pengingat && p.getInt("jamAktif", -1) != baru) {
            p.edit().putInt("jamAktif", baru).apply()
            jadwalkanAktif(context, baru)
        }
    }

    // Baru dipakai setelah minimal 10 quest selesai.
    fun jamAktif(): Int? {
        val hitung = (0..23).map { p.getInt("jam_$it", 0) }
        return if (hitung.sum() < 10) null else hitung.indices.maxByOrNull { hitung[it] }
    }

    private fun hariBerat(): Boolean {
        val hari = LocalDate.now().dayOfWeek.value
        val lewat = p.getInt("hariLewat_$hari", 0)
        val selesai = p.getInt("hariSelesai_$hari", 0)
        return lewat + selesai >= 8 && lewat > selesai
    }

    private fun sukaDurasi(judul: String): Double {
        val m = menit(judul) ?: return 0.0
        val maks = listOf(3, 5, 10, 15).maxOf { p.getInt("durasi_$it", 0) }
        return if (maks == 0) 0.0 else p.getInt("durasi_$m", 0).toDouble() / maks
    }

    val sudahPakaiAi get() = p.getString("aiTgl", "") == LocalDate.now().toString()

    // Cerita yang jadi tujuan aktif. Kosong berarti tidak ada.
    var ceritaAktif: String
        get() = p.getString("aiCerita", "")!!
        set(v) = p.edit().putString("aiCerita", v.trim()).apply()

    // Judul quest AI terakhir, supaya Gemma tidak mengulanginya.
    val riwayatAi get() = p.getString("aiRiwayat", "")!!.lines().filter { it.isNotBlank() }

    // Paling banyak 3 quest AI per hari. Yang belum dikerjakan diganti, yang sudah lewat tetap dihitung.
    fun tambahQuestAi(baru: List<Quest>) {
        val lama = questHariIni()
        val tetap = lama.filterIndexed { i, q -> i < index || q.kategori != "ai" }
        val tambah = baru.take((3 - tetap.count { it.kategori == "ai" }).coerceAtLeast(0))
        p.edit().putString("quests", Json.encodeToString(tetap + tambah))
            .putString("aiTgl", LocalDate.now().toString())
            .putString("aiRiwayat", (riwayatAi + tambah.map { it.judul }).takeLast(15).joinToString("\n")).apply()
    }

    var pribadi: String
        get() = p.getString("pribadi", "")!!
        set(v) = p.edit().putString("pribadi", v.trim()).apply()

    fun lanjut(q: Quest, selesai: Boolean) {
        if (selesai) dao.tambah(Log(tanggal = LocalDate.now().toString(), stat = q.stat, poin = q.poin))
        val kunci = if (q.kategori.isEmpty()) kunciLewat(q.judul) else "lewat_" + q.kategori
        val skor = (p.getInt(kunci, 0) + if (selesai) -1 else 1).coerceIn(0, 4)
        p.edit().putInt(kunci, skor).putInt("index", index + 1).apply()
        catatPola(q, selesai)
    }
}
