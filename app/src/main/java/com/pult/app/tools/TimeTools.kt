package com.pult.app.tools

import android.content.Context
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pult.app.system.WeatherRepo
import com.pult.app.ui.InfoRow
import com.pult.app.ui.Mint
import com.pult.app.ui.PultCard
import com.pult.app.ui.SectionTitle
import com.pult.app.ui.Surface2
import com.pult.app.ui.ToolTopBar
import kotlinx.coroutines.delay
import java.time.LocalDate
import java.time.ZoneId
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter

private fun fmtTime(ms: Long): String {
    val total = ms / 1000
    val h = total / 3600
    val m = (total % 3600) / 60
    val s = total % 60
    return if (h > 0) String.format("%02d:%02d:%02d", h, m, s) else String.format("%02d:%02d", m, s)
}

@Composable
private fun Spacer8() = androidx.compose.foundation.layout.Spacer(Modifier.padding(8.dp))

@Composable
fun StopwatchScreen(onBack: () -> Unit) {
    var running by remember { mutableStateOf(false) }
    var elapsed by remember { mutableLongStateOf(0L) }
    var startedAt by remember { mutableLongStateOf(0L) }
    var base by remember { mutableLongStateOf(0L) }
    LaunchedEffect(running) {
        while (running) {
            elapsed = base + (android.os.SystemClock.elapsedRealtime() - startedAt)
            delay(50)
        }
    }
    Scaffold(topBar = { ToolTopBar("Секундомер", onBack) }) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).padding(16.dp)) {
            PultCard {
                Column(Modifier.padding(16.dp)) {
                    Text(fmtTime(elapsed), color = Mint, fontSize = 48.sp)
                    Row {
                        Button(onClick = {
                            if (running) {
                                base = elapsed
                                running = false
                            } else {
                                startedAt = android.os.SystemClock.elapsedRealtime()
                                running = true
                            }
                        }, modifier = Modifier.weight(1f)) { Text(if (running) "СТОП" else "СТАРТ") }
                        Button(onClick = { running = false; elapsed = 0; base = 0 }, modifier = Modifier.weight(1f).padding(start = 8.dp), colors = ButtonDefaults.buttonColors(containerColor = Surface2)) { Text("СБРОС") }
                    }
                }
            }
        }
    }
}

@Composable
fun TimerScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var minutes by remember { mutableStateOf("5") }
    var remaining by remember { mutableIntStateOf(0) }
    var running by remember { mutableStateOf(false) }
    LaunchedEffect(running) {
        while (running && remaining > 0) {
            delay(1000)
            remaining -= 1
        }
        if (running && remaining == 0) {
            running = false
            val v = if (android.os.Build.VERSION.SDK_INT >= 31) {
                context.getSystemService(VibratorManager::class.java)?.defaultVibrator
            } else {
                @Suppress("DEPRECATION")
                context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            }
            v?.vibrate(VibrationEffect.createOneShot(700, VibrationEffect.DEFAULT_AMPLITUDE))
        }
    }
    Scaffold(topBar = { ToolTopBar("Таймер", onBack) }) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).padding(16.dp)) {
            PultCard {
                Column(Modifier.padding(16.dp)) {
                    Text(fmtTime(remaining * 1000L), color = Mint, fontSize = 48.sp)
                    OutlinedTextField(
                        value = minutes, onValueChange = { minutes = it }, label = { Text("Минуты") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    Spacer8()
                    Row {
                        Button(onClick = {
                            if (running) running = false
                            else {
                                remaining = (minutes.toIntOrNull() ?: 5) * 60
                                running = true
                            }
                        }, modifier = Modifier.weight(1f)) { Text(if (running) "ПАУЗА" else "СТАРТ") }
                        Button(onClick = { running = false; remaining = 0 }, modifier = Modifier.weight(1f).padding(start = 8.dp), colors = ButtonDefaults.buttonColors(containerColor = Surface2)) { Text("СБРОС") }
                    }
                }
            }
        }
    }
}

private val ZONES = listOf(
    "Europe/Moscow" to "Москва", "Asia/Almaty" to "Алматы", "Europe/London" to "Лондон",
    "America/New_York" to "Нью-Йорк", "Asia/Tokyo" to "Токио", "Australia/Sydney" to "Сидней"
)

@Composable
fun WorldClockScreen(onBack: () -> Unit) {
    var now by remember { mutableLongStateOf(System.currentTimeMillis()) }
    LaunchedEffect(Unit) {
        while (true) { now = System.currentTimeMillis(); delay(1000) }
    }
    val formatter = remember { DateTimeFormatter.ofPattern("HH:mm:ss  dd.MM") }
    Scaffold(topBar = { ToolTopBar("Мировое время", onBack) }) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).padding(16.dp).verticalScroll(rememberScrollState())) {
            PultCard {
                Column(Modifier.padding(16.dp)) {
                    ZONES.forEach { (zone, city) ->
                        val time = ZonedDateTime.now(ZoneId.of(zone)).format(formatter)
                        InfoRow(city, time)
                    }
                }
            }
        }
    }
}

@Composable
fun CountdownScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var target by remember { mutableStateOf(com.pult.app.system.Store.get(context, "countdown_date", "")) }
    val days = try {
        if (target.isBlank()) null else java.time.temporal.ChronoUnit.DAYS.between(LocalDate.now(), LocalDate.parse(target)).toInt()
    } catch (e: Exception) { null }
    Scaffold(topBar = { ToolTopBar("Дни до события", onBack) }) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).padding(16.dp)) {
            PultCard {
                Column(Modifier.padding(16.dp)) {
                    OutlinedTextField(
                        value = target, onValueChange = {
                            target = it
                            com.pult.app.system.Store.put(context, "countdown_date", it)
                        },
                        label = { Text("Дата ГГГГ-ММ-ДД") }, modifier = Modifier.fillMaxWidth()
                    )
                    Spacer8()
                    Text(
                        when {
                            days == null -> "Введи дату"
                            days > 0 -> "Осталось $days дней"
                            days == 0 -> "Сегодня!"
                            else -> "Прошло ${-days} дней"
                        },
                        color = Mint, fontSize = 26.sp
                    )
                }
            }
        }
    }
}

@Composable
fun SunScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val weather = WeatherRepo.cached(context)
    Scaffold(topBar = { ToolTopBar("Солнце", onBack) }) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).padding(16.dp)) {
            PultCard {
                Column(Modifier.padding(16.dp)) {
                    SectionTitle("АЛМАТЫ")
                    InfoRow("Восход", weather?.sunrise?.takeIf { it.isNotBlank() }?.substringAfter('T') ?: "—")
                    InfoRow("Закат", weather?.sunset?.takeIf { it.isNotBlank() }?.substringAfter('T') ?: "—")
                    InfoRow("Обновлено", if (weather?.updated != null) java.text.SimpleDateFormat("HH:mm", java.util.Locale.getDefault()).format(weather.updated) else "—")
                    Spacer8()
                    Text("Данные обновляются фоновой задачей раз в 6 часов.", color = Color(0xFF8FB5A6), fontSize = 12.sp)
                }
            }
        }
    }
}
