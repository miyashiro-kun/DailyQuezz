package com.ian.dailyques

import android.content.Context
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.action.actionStartActivity
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.provideContent
import androidx.glance.appwidget.updateAll
import androidx.glance.background
import androidx.glance.layout.Column
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.padding
import androidx.glance.text.Text
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch

class QuestWidget : GlanceAppWidget() {
    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val store = QuestStore(context.applicationContext)
        var judul = "Buka app untuk mulai"
        var info = ""
        if (store.hasProfile && store.hariKe <= 30) {
            judul = store.questHariIni().getOrNull(store.index)?.judul ?: "Semua quest tuntas"
            val (streak, nyawa) = store.streak()
            info = "Streak $streak 🔥   Nyawa $nyawa ❤️"
        }
        provideContent {
            Column(GlanceModifier.fillMaxSize().background(Arang).padding(14.dp)
                .clickable(actionStartActivity<MainActivity>())) {
                Text(judul, style = TextStyle(color = ColorProvider(Color.White), fontSize = 16.sp), maxLines = 3)
                Text(info, style = TextStyle(color = ColorProvider(Lime), fontSize = 13.sp))
            }
        }
    }
}

class QuestWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = QuestWidget()
}

fun perbaruiWidget(c: Context) {
    val app = c.applicationContext
    MainScope().launch { QuestWidget().updateAll(app) }
}
