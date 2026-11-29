package com.pult.app.tools

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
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
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pult.app.ui.InfoRow
import com.pult.app.ui.Mint
import com.pult.app.ui.PultCard
import com.pult.app.ui.SectionTitle
import com.pult.app.ui.Surface2
import com.pult.app.ui.ToolTopBar
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

private data class UnitSet(val name: String, val units: List<String>)

private val UNIT_SETS = listOf(
    UnitSet("Длина", listOf("м", "км", "см", "мм", "дюйм", "фут", "миля")),
    UnitSet("Масса", listOf("кг", "г", "т", "фунт", "унция")),
    UnitSet("Температура", listOf("°C", "°F", "K")),
    UnitSet("Площадь", listOf("м²", "км²", "см²", "га")),
    UnitSet("Объём", listOf("л", "мл", "м³", "галлон")),
    UnitSet("Скорость", listOf("м/с", "км/ч", "миль/ч", "узел")),
    UnitSet("Данные", listOf("Б", "КБ", "МБ", "ГБ", "ТБ")),
    UnitSet("Время", listOf("с", "мин", "ч", "сут", "нед"))
)

private fun toBase(set: String, unit: String, value: Double): Double = when (set) {
    "Длина" -> value * when (unit) {
        "км" -> 1000.0; "см" -> 0.01; "мм" -> 0.001; "дюйм" -> 0.0254; "фут" -> 0.3048; "миля" -> 1609.344; else -> 1.0
    }
    "Масса" -> value * when (unit) { "г" -> 0.001; "т" -> 1000.0; "фунт" -> 0.453592; "унция" -> 0.0283495; else -> 1.0 }
    "Площадь" -> value * when (unit) { "км²" -> 1_000_000.0; "см²" -> 0.0001; "га" -> 10000.0; else -> 1.0 }
    "Объём" -> value * when (unit) { "мл" -> 0.001; "м³" -> 1000.0; "галлон" -> 3.78541; else -> 1.0 }
    "Скорость" -> value * when (unit) { "км/ч" -> 0.277778; "миль/ч" -> 0.44704; "узел" -> 0.514444; else -> 1.0 }
    "Данные" -> value * when (unit) { "КБ" -> 1024.0; "МБ" -> 1048576.0; "ГБ" -> 1073741824.0; "ТБ" -> 1.0995e12; else -> 1.0 }
    "Время" -> value * when (unit) { "мин" -> 60.0; "ч" -> 3600.0; "сут" -> 86400.0; "нед" -> 604800.0; else -> 1.0 }
    else -> value
}

private fun fromBase(set: String, unit: String, value: Double): Double = when (set) {
    "Длина" -> value / when (unit) { "км" -> 1000.0; "см" -> 0.01; "мм" -> 0.001; "дюйм" -> 0.0254; "фут" -> 0.3048; "миля" -> 1609.344; else -> 1.0 }
    "Масса" -> value / when (unit) { "г" -> 0.001; "т" -> 1000.0; "фунт" -> 0.453592; "унция" -> 0.0283495; else -> 1.0 }
    "Площадь" -> value / when (unit) { "км²" -> 1_000_000.0; "см²" -> 0.0001; "га" -> 10000.0; else -> 1.0 }
    "Объём" -> value / when (unit) { "мл" -> 0.001; "м³" -> 1000.0; "галлон" -> 3.78541; else -> 1.0 }
    "Скорость" -> value / when (unit) { "км/ч" -> 0.277778; "миль/ч" -> 0.44704; "узел" -> 0.514444; else -> 1.0 }
    "Данные" -> value / when (unit) { "КБ" -> 1024.0; "МБ" -> 1048576.0; "ГБ" -> 1073741824.0; "ТБ" -> 1.0995e12; else -> 1.0 }
    "Время" -> value / when (unit) { "мин" -> 60.0; "ч" -> 3600.0; "сут" -> 86400.0; "нед" -> 604800.0; else -> 1.0 }
    else -> value
}

private fun convertTemp(value: Double, from: String, to: String): Double {
    val celsius = when (from) { "°F" -> (value - 32) * 5 / 9; "K" -> value - 273.15; else -> value }
    return when (to) { "°F" -> celsius * 9 / 5 + 32; "K" -> celsius + 273.15; else -> celsius }
}

private fun fmt(v: Double): String = when {
    v == 0.0 -> "0"
    kotlin.math.abs(v) < 0.0001 || kotlin.math.abs(v) >= 1e9 -> String.format("%.4e", v)
    v % 1.0 == 0.0 -> v.toLong().toString()
    else -> String.format("%.6f", v).trimEnd('0').trimEnd('.')
}

@Composable
fun UnitConverterScreen(onBack: () -> Unit) {
    var setIndex by remember { mutableStateOf(0) }
    var value by remember { mutableStateOf("1") }
    var fromIndex by remember { mutableStateOf(0) }
    var toIndex by remember { mutableStateOf(1) }
    val set = UNIT_SETS[setIndex]
    Scaffold(topBar = { ToolTopBar("Конвертер единиц", onBack) }) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).padding(16.dp).verticalScroll(rememberScrollState())) {
            SectionTitle("КАТЕГОРИЯ")
            Row(Modifier.fillMaxWidth()) {
                UNIT_SETS.forEachIndexed { i, s ->
                    Button(
                        onClick = { setIndex = i; fromIndex = 0; toIndex = 1.coerceAtMost(s.units.lastIndex) },
                        modifier = Modifier.weight(1f).padding(2.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = if (i == setIndex) Mint else Surface2)
                    ) { Text(s.name.take(4), fontSize = 10.sp, color = if (i == setIndex) com.pult.app.ui.Deep else androidx.compose.ui.graphics.Color.White) }
                }
            }
            androidx.compose.foundation.layout.Spacer(Modifier.padding(8.dp))
            OutlinedTextField(
                value = value, onValueChange = { value = it }, label = { Text("Значение") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )
            androidx.compose.foundation.layout.Spacer(Modifier.padding(8.dp))
            Row(Modifier.fillMaxWidth()) {
                Button(onClick = { fromIndex = (fromIndex + 1) % set.units.size }, modifier = Modifier.weight(1f).padding(2.dp), colors = ButtonDefaults.buttonColors(containerColor = Surface2)) {
                    Text("Из: ${set.units[fromIndex]}")
                }
                Button(onClick = { toIndex = (toIndex + 1) % set.units.size }, modifier = Modifier.weight(1f).padding(2.dp), colors = ButtonDefaults.buttonColors(containerColor = Surface2)) {
                    Text("В: ${set.units[toIndex]}")
                }
            }
            androidx.compose.foundation.layout.Spacer(Modifier.padding(8.dp))
            val n = value.replace(',', '.').toDoubleOrNull() ?: 0.0
            val result = if (set.name == "Температура") convertTemp(n, set.units[fromIndex], set.units[toIndex])
            else fromBase(set.name, set.units[toIndex], toBase(set.name, set.units[fromIndex], n))
            PultCard {
                Column(Modifier.padding(16.dp)) {
                    Text("${fmt(n)} ${set.units[fromIndex]} =", color = com.pult.app.ui.Muted, fontSize = 13.sp)
                    Text("${fmt(result)} ${set.units[toIndex]}", color = Mint, fontSize = 28.sp)
                }
            }
        }
    }
}

private suspend fun fetchRates(): Map<String, Double> = withContext(Dispatchers.IO) {
    val conn = URL("https://api.frankfurter.app/latest?from=USD").openConnection() as HttpURLConnection
    conn.connectTimeout = 8000
    conn.readTimeout = 8000
    val json = JSONObject(conn.inputStream.bufferedReader().readText())
    val rates = json.getJSONObject("rates")
    rates.keys().asSequence().associateWith { rates.getDouble(it) }
}

@Composable
fun CurrencyScreen(onBack: () -> Unit) {
    var rates by remember { mutableStateOf<Map<String, Double>>(emptyMap()) }
    var amount by remember { mutableStateOf("100") }
    var error by remember { mutableStateOf("") }
    LaunchedEffect(Unit) {
        try { rates = fetchRates() } catch (e: Exception) { error = "нет связи: ${e.message}" }
    }
    Scaffold(topBar = { ToolTopBar("Курсы валют", onBack) }) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).padding(16.dp)) {
            OutlinedTextField(
                value = amount, onValueChange = { amount = it }, label = { Text("USD") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                modifier = Modifier.fillMaxWidth()
            )
            if (error.isNotBlank()) Text(error, color = com.pult.app.ui.Danger, fontSize = 12.sp)
            androidx.compose.foundation.layout.Spacer(Modifier.padding(8.dp))
            val n = amount.replace(',', '.').toDoubleOrNull() ?: 0.0
            LazyColumn(verticalArrangement = androidx.compose.foundation.layout.Arrangement.spacedBy(6.dp)) {
                items(rates.toList().sortedByDescending { it.first }) { (code, rate) ->
                    PultCard {
                        androidx.compose.foundation.layout.Row(Modifier.fillMaxWidth().padding(12.dp)) {
                            Text(code, color = Mint, fontSize = 14.sp, modifier = Modifier.weight(1f))
                            Text(String.format("%.4f", n * rate), color = androidx.compose.ui.graphics.Color.White, fontSize = 14.sp)
                        }
                    }
                }
            }
        }
    }
}
