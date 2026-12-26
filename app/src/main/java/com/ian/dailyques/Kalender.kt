package com.ian.dailyques

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.kizitonwose.calendar.compose.HorizontalCalendar
import com.kizitonwose.calendar.compose.rememberCalendarState
import com.kizitonwose.calendar.core.DayPosition
import kotlinx.coroutines.launch
import java.time.DayOfWeek
import java.time.LocalDate
import java.time.YearMonth
import java.time.format.DateTimeFormatter
import java.time.temporal.ChronoUnit
import java.util.Locale

private val ID = Locale("id", "ID")

@Composable
fun Kalender(store: QuestStore) {
    val logs = store.logs()
    val perHari = logs.groupBy { it.tanggal }
    val hariIni = LocalDate.now()
    val akhir = store.mulai.plusDays(29)
    val awalBulan = YearMonth.from(store.mulai)
    val akhirBulan = YearMonth.from(akhir)
    val state = rememberCalendarState(startMonth = awalBulan, endMonth = akhirBulan,
        firstVisibleMonth = YearMonth.from(hariIni).coerceIn(awalBulan, akhirBulan),
        firstDayOfWeek = DayOfWeek.MONDAY)
    val scope = rememberCoroutineScope()
    val bulan = state.firstVisibleMonth.yearMonth
    var teksPilih by rememberSaveable { mutableStateOf(hariIni.toString()) }
    val dipilih = LocalDate.parse(teksPilih)

    JudulHalaman("Kalender")

    Kartu {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            TextButton(enabled = bulan > awalBulan,
                onClick = { scope.launch { state.animateScrollToMonth(bulan.minusMonths(1)) } }) { Text("‹") }
            Text(bulan.format(DateTimeFormatter.ofPattern("MMMM yyyy", ID)), Modifier.weight(1f),
                textAlign = TextAlign.Center, style = MaterialTheme.typography.titleMedium)
            TextButton(enabled = bulan < akhirBulan,
                onClick = { scope.launch { state.animateScrollToMonth(bulan.plusMonths(1)) } }) { Text("›") }
        }
        Row(Modifier.fillMaxWidth()) {
            listOf("Sen", "Sel", "Rab", "Kam", "Jum", "Sab", "Min").forEach {
                Text(it, Modifier.weight(1f), textAlign = TextAlign.Center, style = MaterialTheme.typography.labelSmall)
            }
        }
        HorizontalCalendar(state = state, dayContent = { hari ->
            val tgl = hari.date
            if (hari.position != DayPosition.MonthDate) Box(Modifier.aspectRatio(1f))
            else {
                val dalam = ChronoUnit.DAYS.between(store.mulai, tgl) in 0..29
                val n = perHari[tgl.toString()]?.size ?: 0
                val warna = when {
                    n >= 4 -> Color(0xFF15803D)
                    n > 0 -> Color(0xFF65A30D)
                    dalam && tgl.isBefore(hariIni) -> MaterialTheme.colorScheme.errorContainer
                    dalam -> MaterialTheme.colorScheme.background
                    else -> Color.Transparent
                }
                Box(Modifier.aspectRatio(1f).padding(3.dp).clip(RoundedCornerShape(12.dp)).background(warna)
                    .border(2.dp, if (tgl == dipilih) MaterialTheme.colorScheme.onSurface else Color.Transparent,
                        RoundedCornerShape(12.dp))
                    .clickable { teksPilih = tgl.toString() }, contentAlignment = Alignment.Center) {
                    Text("${tgl.dayOfMonth}",
                        color = if (n > 0) Color.White else MaterialTheme.colorScheme.onSurface.copy(alpha = if (dalam) 1f else 0.3f),
                        fontWeight = if (tgl == hariIni) FontWeight.Bold else FontWeight.Normal)
                }
            }
        })
        Text("🟩 ada quest selesai   🟥 terlewat", style = MaterialTheme.typography.labelSmall)
    }

    val detail = perHari[dipilih.toString()].orEmpty()
    KartuGradasi(listOf(Color(0xFF1B2130), Color(0xFF3B4A6B))) {
        Text(dipilih.format(DateTimeFormatter.ofPattern("EEEE, d MMMM", ID)), style = MaterialTheme.typography.titleMedium)
        if (detail.isEmpty()) Text(if (dipilih.isAfter(hariIni)) "Belum dimulai" else "Belum ada quest selesai")
        else {
            Text("${detail.size} quest · ${detail.sumOf { it.poin }} XP", style = MaterialTheme.typography.headlineMedium)
            detail.groupBy { it.stat }.forEach { (stat, isi) ->
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("${IKON[stat]} $stat")
                    Text("+${isi.sumOf { it.poin }} XP")
                }
            }
        }
    }

    val bulanIni = logs.filter { YearMonth.from(LocalDate.parse(it.tanggal)) == bulan }
    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
        Angka("${bulanIni.map { it.tanggal }.distinct().size}", "Hari aktif", Modifier.weight(1f))
        Angka("${bulanIni.size}", "Quest", Modifier.weight(1f))
        Angka("${bulanIni.sumOf { it.poin }}", "XP", Modifier.weight(1f))
    }

    val hariKe = store.hariKe.coerceIn(1, 30)
    Kartu {
        KepalaBaris("🏁", "Perjalanan season", "Hari $hariKe dari 30, sisa ${30 - hariKe} hari", Color(0xFF15803D))
        Bar(hariKe / 30f)
    }
}
