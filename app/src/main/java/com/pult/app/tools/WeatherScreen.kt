package com.pult.app.tools

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.launch
import com.pult.app.system.WeatherInfo
import com.pult.app.system.WeatherRepo
import com.pult.app.ui.InfoRow
import com.pult.app.ui.Mint
import com.pult.app.ui.PultCard
import com.pult.app.ui.SectionTitle
import com.pult.app.ui.ToolTopBar
import java.text.SimpleDateFormat
import java.util.Locale

@Composable
fun WeatherScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var info by remember { mutableStateOf<WeatherInfo?>(WeatherRepo.cached(context)) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf("") }
    val scope = rememberCoroutineScope()
    LaunchedEffect(Unit) {
        if (info == null) {
            busy = true
            try {
                val fresh = WeatherRepo.fetch()
                WeatherRepo.save(context, fresh)
                info = fresh
            } catch (e: Exception) {
                error = "не удалось обновить: ${e.message}"
            }
            busy = false
        }
    }
    Scaffold(topBar = { ToolTopBar("Погода", onBack) }) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).padding(16.dp).verticalScroll(rememberScrollState())) {
            PultCard {
                Column(Modifier.padding(16.dp)) {
                    SectionTitle("АЛМАТЫ · СЕЙЧАС")
                    Text(
                        if (info?.temp != null) "${info!!.temp.toInt()}°" else "—°",
                        color = Mint, fontSize = 56.sp
                    )
                    InfoRow("Состояние", info?.description ?: "—")
                    InfoRow("Ветер", info?.wind?.let { "$it м/с" } ?: "—")
                    InfoRow("Влажность", info?.humidity?.let { "$it%" } ?: "—")
                    InfoRow("Восход", info?.sunrise?.substringAfter('T') ?: "—")
                    InfoRow("Закат", info?.sunset?.substringAfter('T') ?: "—")
                    InfoRow(
                        "Обновлено",
                        info?.updated?.let { SimpleDateFormat("HH:mm", Locale.getDefault()).format(it) } ?: "—"
                    )
                }
            }
            androidx.compose.foundation.layout.Spacer(Modifier.padding(10.dp))
            Button(
                onClick = {
                    busy = true
                    error = ""
                    scope.launch {
                        try {
                            val fresh = WeatherRepo.fetch()
                            WeatherRepo.save(context, fresh)
                            info = fresh
                            com.pult.app.widget.PultWidget.update(context)
                        } catch (e: Exception) {
                            error = "нет связи"
                        }
                        busy = false
                    }
                },
                modifier = Modifier.fillMaxWidth(),
                enabled = !busy
            ) { Text(if (busy) "ОБНОВЛЯЮ…" else "ОБНОВИТЬ") }
            if (error.isNotBlank()) Text(error, color = Color(0xFFFF7B7B), fontSize = 12.sp)
        }
    }
}
