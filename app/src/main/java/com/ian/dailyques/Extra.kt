package com.ian.dailyques

import android.app.Application
import android.content.Context
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.tween
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.datastore.preferences.SharedPreferencesMigration
import androidx.datastore.preferences.core.*
import androidx.datastore.preferences.preferencesDataStore
import com.airbnb.lottie.compose.*
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import nl.dionsegijn.konfetti.compose.KonfettiView
import nl.dionsegijn.konfetti.core.Party
import nl.dionsegijn.konfetti.core.Position
import nl.dionsegijn.konfetti.core.emitter.Emitter
import java.util.concurrent.TimeUnit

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
    fun hapus(vararg kunci: String) {
        runBlocking { c.data.edit { p -> kunci.forEach { p.remove(stringPreferencesKey(it)) } } }
    }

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

var teksXp by mutableStateOf("")

// Angka XP yang melayang naik lalu memudar.
@Composable
private fun XpMelayang() {
    if (teksXp.isEmpty()) return
    val naik = remember(teksXp, perayaan) { Animatable(0f) }
    LaunchedEffect(naik) { naik.animateTo(1f, tween(1500)); teksXp = "" }
    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        Text(teksXp, color = Emas, fontWeight = FontWeight.ExtraBold, style = MaterialTheme.typography.displaySmall,
            modifier = Modifier.graphicsLayer {
                translationY = -200 * density * naik.value
                alpha = 1f - naik.value * naik.value
                scaleX = 0.8f + naik.value * 0.4f; scaleY = scaleX
            })
    }
}

@Composable
fun Perayaan() {
    XpMelayang()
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
    LottieAnimation(komposisi, iterations = LottieConstants.IterateForever, modifier = Modifier.size(120.dp))
}
