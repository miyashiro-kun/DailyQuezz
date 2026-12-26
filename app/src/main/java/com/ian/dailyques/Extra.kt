package com.ian.dailyques

import android.app.Application
import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.airbnb.lottie.compose.*
import com.kizitonwose.calendar.compose.HorizontalCalendar
import com.kizitonwose.calendar.compose.rememberCalendarState
import com.patrykandpatrick.vico.compose.cartesian.CartesianChartHost
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberBottom
import com.patrykandpatrick.vico.compose.cartesian.axis.rememberStart
import com.patrykandpatrick.vico.compose.cartesian.layer.rememberColumnCartesianLayer
import com.patrykandpatrick.vico.compose.cartesian.rememberCartesianChart
import com.patrykandpatrick.vico.core.cartesian.axis.HorizontalAxis
import com.patrykandpatrick.vico.core.cartesian.axis.VerticalAxis
import com.patrykandpatrick.vico.core.cartesian.data.CartesianChartModelProducer
import com.patrykandpatrick.vico.core.cartesian.data.columnSeries
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import nl.dionsegijn.konfetti.compose.KonfettiView
import nl.dionsegijn.konfetti.core.Party
import nl.dionsegijn.konfetti.core.Position
import nl.dionsegijn.konfetti.core.emitter.Emitter
import java.time.YearMonth
import java.time.temporal.ChronoUnit
import java.util.concurrent.TimeUnit

@HiltAndroidApp
class App : Application()

private val Context.data by preferencesDataStore("daily_quest",
    produceMigrations = { listOf(SharedPreferencesMigration(it, "questku")) })

// DataStore dengan bentuk pemakaian seperti SharedPreferences. Datanya kecil, jadi dibaca langsung.
class Prefs(private val c: Context) {
    private fun baca() = runBlocking { c.data.data.first() }
    fun contains(k: String) = baca().asMap().keys.any { it.name == k }
    fun getString(k: String, d: String?): String? = baca()[stringPreferencesKey(k)] ?: d
    fun getInt(k: String, d: Int) = baca()[intPreferencesKey(k)] ?: d
    fun getBoolean(k: String, d: Boolean) = baca()[booleanPreferencesKey(k)] ?: d
    fun edit() = Editor()

    inner class Editor {
        private val aksi = mutableListOf<(MutablePreferences) -> Unit>()
        fun putString(k: String, v: String) = apply { aksi.add { it[stringPreferencesKey(k)] = v } }
        fun putInt(k: String, v: Int) = apply { aksi.add { it[intPreferencesKey(k)] = v } }
        fun putBoolean(k: String, v: Boolean) = apply { aksi.add { it[booleanPreferencesKey(k)] = v } }
        fun clear() = apply { aksi.add { it.clear() } }
        fun apply() { runBlocking { c.data.edit { p -> aksi.forEach { it(p) } } } }
    }
}

var perayaan by mutableIntStateOf(0)

@Composable
fun Perayaan() {
    if (perayaan == 0) return
    key(perayaan) {
        KonfettiView(Modifier.fillMaxSize(), parties = listOf(
            Party(position = Position.Relative(0.5, 0.3), emitter = Emitter(300, TimeUnit.MILLISECONDS).max(80))))
    }
    LaunchedEffect(perayaan) { delay(3000); perayaan = 0 }
}

@Composable
fun Animasi() {
    val komposisi by rememberLottieComposition(LottieCompositionSpec.Asset("bintang.json"))
    LottieAnimation(komposisi, iterations = LottieConstants.IterateForever, modifier = Modifier.size(96.dp))
}

@Composable
fun Kalender(store: QuestStore) {
    val jumlah = store.logs().groupingBy { it.tanggal }.eachCount()
    val akhir = store.mulai.plusDays(29)
    val state = rememberCalendarState(startMonth = YearMonth.from(store.mulai), endMonth = YearMonth.from(akhir),
        firstVisibleMonth = YearMonth.now().coerceIn(YearMonth.from(store.mulai), YearMonth.from(akhir)))
    val bulan = state.firstVisibleMonth.yearMonth
    Text("${bulan.monthValue}/${bulan.year}", style = MaterialTheme.typography.titleLarge)
    Text("Geser untuk ganti bulan. Angka bawah: quest selesai.")
    HorizontalCalendar(state = state, dayContent = { hari ->
        val tgl = hari.date
        val dalam = ChronoUnit.DAYS.between(store.mulai, tgl) in 0..29
        val n = jumlah[tgl.toString()] ?: 0
        val warna = when {
            !dalam -> MaterialTheme.colorScheme.surface
            n > 0 -> MaterialTheme.colorScheme.secondaryContainer
            tgl.isBefore(java.time.LocalDate.now()) -> MaterialTheme.colorScheme.errorContainer
            else -> MaterialTheme.colorScheme.surfaceVariant
        }
        Column(Modifier.aspectRatio(0.8f).padding(2.dp).background(warna), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("${tgl.dayOfMonth}")
            if (dalam) Text("$n", style = MaterialTheme.typography.labelSmall)
        }
    })
}

@Composable
fun GrafikMinggu(store: QuestStore) {
    val logs = store.logs()
    if (logs.isEmpty()) return
    val xp = (0..4).map { m ->
        logs.filter { ChronoUnit.DAYS.between(store.mulai, java.time.LocalDate.parse(it.tanggal)) / 7 == m.toLong() }
            .sumOf { it.poin }
    }
    val model = remember { CartesianChartModelProducer() }
    LaunchedEffect(xp) { model.runTransaction { columnSeries { series(xp) } } }
    Text("XP per minggu (0 = minggu pertama)")
    CartesianChartHost(rememberCartesianChart(rememberColumnCartesianLayer(),
        startAxis = VerticalAxis.rememberStart(), bottomAxis = HorizontalAxis.rememberBottom()), model)
}
