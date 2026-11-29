package com.pult.app.ui

import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pult.app.system.Torch
import com.pult.app.system.WeatherRepo
import com.pult.app.tools.TOOLS
import com.pult.app.widget.PultWidget
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun Dashboard(onPick: (String) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) {
            now = System.currentTimeMillis()
            delay(1000)
        }
    }
    var weather by remember { mutableStateOf(WeatherRepo.cached(context)) }
    val battery = remember {
        context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    }
    val level = battery?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
    val scale = battery?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
    val pct = if (level >= 0 && scale > 0) level * 100 / scale else 0

    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(16.dp)) {
        Text("ПУЛЬТ", color = Mint, fontSize = 13.sp, fontWeight = FontWeight.Bold)
        Text(SimpleDateFormat("HH:mm", Locale.getDefault()).format(Date(now)), color = Color.White, fontSize = 52.sp, fontWeight = FontWeight.Bold)
        Text(SimpleDateFormat("d MMMM, EEEE", Locale("ru")).format(Date(now)), color = Muted, fontSize = 14.sp)
        Spacer(Modifier.height(16.dp))

        PultCard {
            Column(Modifier.padding(16.dp)) {
                SectionTitle("ПОГОДА · АЛМАТЫ")
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text(
                        if (weather?.temp != null) "${weather!!.temp.toInt()}°" else "—°",
                        color = Mint, fontSize = 38.sp, fontWeight = FontWeight.Bold
                    )
                    Column {
                        Text(weather?.description ?: "нет данных", color = Color.White, fontSize = 14.sp)
                        Text("ветер ${weather?.wind ?: "—"} м/с", color = Muted, fontSize = 12.sp)
                    }
                }
                Spacer(Modifier.height(10.dp))
                Button(
                    onClick = {
                        scope.launch {
                            try {
                                val fresh = WeatherRepo.fetch()
                                WeatherRepo.save(context, fresh)
                                weather = fresh
                                PultWidget.update(context)
                            } catch (e: Exception) { }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = Surface2)
                ) { Text("ОБНОВИТЬ", fontSize = 11.sp) }
            }
        }
        Spacer(Modifier.height(10.dp))

        PultCard {
            Column(Modifier.padding(16.dp)) {
                SectionTitle("БАТАРЕЯ")
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                    Text("$pct%", color = Amber, fontSize = 24.sp, fontWeight = FontWeight.Bold)
                    Text(
                        if ((battery?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0) != 0) "заряжается" else "автономно",
                        color = Muted, fontSize = 12.sp
                    )
                }
                LinearProgressIndicator(progress = pct / 100f, color = Mint, modifier = Modifier.fillMaxWidth().padding(top = 8.dp))
            }
        }
        Spacer(Modifier.height(10.dp))

        SectionTitle("БЫСТРЫЕ ДЕЙСТВИЯ")
        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            listOf(
                "🔦" to "flash", "🔳" to "scanner", "📝" to "notes", "⏰" to "timer"
            ).forEach { (emoji, id) ->
                Card(
                    modifier = Modifier.weight(1f).clickable { onPick(id) },
                    shape = RoundedCornerShape(14.dp),
                    colors = CardDefaults.cardColors(containerColor = Surface)
                ) {
                    Column(Modifier.padding(12.dp), horizontalAlignment = androidx.compose.ui.Alignment.CenterHorizontally) {
                        Text(emoji, fontSize = 22.sp)
                        Text(id, color = Muted, fontSize = 9.sp)
                    }
                }
            }
        }
        Spacer(Modifier.height(14.dp))

        SectionTitle("ЧАСТО ИСПОЛЬЗУЕМОЕ")
        val popular = TOOLS.take(8)
        Column {
            popular.chunked(2).forEach { pair ->
                Row(Modifier.fillMaxWidth().padding(bottom = 6.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    pair.forEach { tool ->
                        Card(
                            modifier = Modifier.weight(1f).clickable { onPick(tool.id) },
                            shape = RoundedCornerShape(14.dp),
                            colors = CardDefaults.cardColors(containerColor = Surface)
                        ) {
                            Row(Modifier.padding(12.dp)) {
                                Text(tool.emoji, fontSize = 18.sp, modifier = Modifier.size(28.dp))
                                Text(tool.title, color = Color.White, fontSize = 12.sp)
                            }
                        }
                    }
                }
            }
        }
        Spacer(Modifier.height(12.dp))
        Button(onClick = { onPick("tools") }, modifier = Modifier.fillMaxWidth()) {
            Text("ВСЕ ${TOOLS.size} ИНСТРУМЕНТОВ")
        }
        Spacer(Modifier.height(20.dp))
    }
}
