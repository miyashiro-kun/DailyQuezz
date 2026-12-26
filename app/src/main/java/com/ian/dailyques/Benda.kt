package com.ian.dailyques

import androidx.compose.foundation.Canvas
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color

private class Benda(val kata: String, val warna: Color, val peta: String)

private val BENDA = listOf(
    Benda("baca,buku,artikel,materi,belajar,tutorial", Color(0xFF7A4FB5), "........###..######################################..###........"),
    Benda("minum,air", Color(0xFF3A9BD9), "........######..##############.###############...####..........."),
    Benda("makan,masak,sayur,bekal,menu,camilan", Color(0xFFE0563F), "....##.....#.....##.##..########################.######...#..#.."),
    Benda("hp,notifikasi,layar,aplikasi,telepon", Color(0xFF3D4257), ".######..#....#..#....#..#....#..#....#..######..##..##..######."),
    Benda("uang,pengeluaran,belanja,langganan,keinginan", Color(0xFFC8901A), "..####...######.###..#####.########..########.##.#...##...####.."),
    Benda("alam,pohon,napas,jendela,sayuran", Color(0xFF2F8F55), "......##...#####..###.##.###.###.##.###..#.###...####...#......."),
    Benda("tulis,catat,susun,daftar,jurnal,rencana", Color(0xFFD9771E), "......##.....###....###....###....###....###....###.....#......."),
    Benda("musik,lagu,suara,bicara,obrol", Color(0xFFC2458F), "...#####...#...#...#####...#...#...#...#.###.#######.###.##...#."),
    Benda("keluarga,syukur,terima kasih,teman,cerita,kabar,pesan", Color(0xFFE0475B), ".........##..##.########################.######...####.....##..."),
    Benda("jalan,tangga,sepatu", Color(0xFF8A5A34), "..........##......###.....####....#####.################........"),
    Benda("rumah,rapikan,bereskan,lemari,laci,meja", Color(0xFF4A7C8C), "...##.....####...######.########.######..##..##..##..##........."),
    Benda("gambar,karya,keterampilan,kosakata,latih", Color(0xFFE0A81E), "...##......##...########.######...####...######..##..##.##....##")
)

private fun cocokKata(teks: String, kata: String) = Regex("\\b" + Regex.escape(kata)).containsMatchIn(teks)

// Gelembung berisi maksimal 2 benda dari judul, plus titik sesuai durasi.
@Composable
fun GelembungQuest(judul: String, frame: Int, modifier: Modifier) {
    val teks = judul.lowercase()
    val pilih = BENDA.mapNotNull { b ->
        val posisi = b.kata.split(",").filter { cocokKata(teks, it) }.minOfOrNull { teks.indexOf(it) }
        posisi?.let { b to it }
    }.sortedBy { it.second }.take(2).map { it.first }.ifEmpty { listOf(BENDA.last()) }
    val menit = Regex("(\\d+) menit").find(teks)?.groupValues?.get(1)?.toInt() ?: 0
    Canvas(modifier) {
        val u = size.width / 96f
        val naik = if (frame < 4) 0f else 1f
        fun kotak(x: Float, y: Float, w: Float, h: Float, c: Color) =
            drawRect(c, Offset(x * u, (y + naik) * u), Size(w * u + 0.5f, h * u + 0.5f))
        val lebar = pilih.size * 10f + 2f
        kotak(3f, 13f, lebar + 2f, 12f, Arang)
        kotak(4f, 12f, lebar, 14f, Arang)
        kotak(4f, 13f, lebar, 12f, Color.White)
        kotak(lebar, 26f, 3f, 2f, Color.White)
        pilih.forEachIndexed { i, b ->
            b.peta.forEachIndexed { n, c ->
                if (c == '#') kotak(6f + i * 10 + n % 8, 15f + n / 8, 1f, 1f, b.warna)
            }
        }
        repeat((menit / 5).coerceAtMost(3)) { kotak(5f + it * 4, 30f, 2f, 2f, Lime) }
    }
}
