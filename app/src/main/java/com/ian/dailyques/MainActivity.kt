package com.ian.dailyques

import androidx.core.splashscreen.SplashScreen.Companion.installSplashScreen
import android.os.Build
import android.os.Bundle
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.SystemBarStyle
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import java.time.LocalDate

class MainActivity : ComponentActivity() {
    private val store by lazy { QuestStore(applicationContext) }
    private var today by mutableStateOf(LocalDate.now())

    override fun onResume() {
        super.onResume()
        today = LocalDate.now()
        perbaruiWidget(this)
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        installSplashScreen()
        super.onCreate(savedInstanceState)
        // Ikon status bar tetap terang karena latar aplikasi selalu gelap.
        val bar = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT)
        enableEdgeToEdge(bar, bar)
        if (store.hasProfile && store.pengingat) jadwalkanDadakan(applicationContext)
        if (Build.VERSION.SDK_INT >= 33) requestPermissions(arrayOf("android.permission.POST_NOTIFICATIONS"), 1)
        setContent {
            QuestTheme {
                Latar { Surface(Modifier.fillMaxSize(), color = Color.Transparent, contentColor = Teks) {
                    var versi by remember { mutableIntStateOf(0) }
                    var tab by rememberSaveable { mutableIntStateOf(0) }
                    key(versi, today) {
                        if (store.hasProfile) Game(store, tab, { tab = it }) { versi++ }
                        else Onboarding(store) { versi++ }
                    }
                } }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
fun Pilihan(opsi: List<Pair<String, String>>, dipilih: String, pilih: (String) -> Unit) {
    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        opsi.forEach { (id, label) ->
            FilterChip(selected = id == dipilih, onClick = { pilih(id) }, label = { Text(label) })
        }
    }
}
