package com.pult.app.tools

import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pult.app.ui.InfoRow
import com.pult.app.ui.Mint
import com.pult.app.ui.PultCard
import com.pult.app.ui.SectionTitle
import com.pult.app.ui.Surface2
import com.pult.app.ui.ToolTopBar

private class ExpressionParser(private val src: String) {
    private var pos = 0

    fun parse(): Double {
        val value = sum()
        skip()
        require(pos == src.length) { "лишние символы" }
        return value
    }

    private fun skip() {
        while (pos < src.length && src[pos].isWhitespace()) pos++
    }

    private fun sum(): Double {
        var value = product()
        while (true) {
            skip()
            if (pos >= src.length) return value
            val op = src[pos]
            if (op != '+' && op != '-') return value
            pos++
            val right = product()
            value = if (op == '+') value + right else value - right
        }
    }

    private fun product(): Double {
        var value = unary()
        while (true) {
            skip()
            if (pos >= src.length) return value
            val op = src[pos]
            if (op != '*' && op != '/' && op != '%') return value
            pos++
            val right = unary()
            value = when (op) {
                '*' -> value * right
                '/' -> value / right
                else -> value % right
            }
        }
    }

    private fun unary(): Double {
        skip()
        if (pos < src.length && src[pos] == '-') {
            pos++
            return -unary()
        }
        if (pos < src.length && src[pos] == '+') {
            pos++
            return unary()
        }
        return primary()
    }

    private fun primary(): Double {
        skip()
        if (pos < src.length && src[pos] == '(') {
            pos++
            val value = sum()
            skip()
            require(pos < src.length && src[pos] == ')') { "нет скобки" }
            pos++
            return value
        }
        val start = pos
        while (pos < src.length && (src[pos].isDigit() || src[pos] == '.' || src[pos] == ',')) pos++
        require(pos > start) { "ожидалось число" }
        return src.substring(start, pos).replace(',', '.').toDouble()
    }
}

private fun evalExpression(expr: String): String = try {
    val v = ExpressionParser(expr).parse()
    if (v.isNaN() || v.isInfinite()) "ошибка" else if (v % 1.0 == 0.0) v.toLong().toString() else String.format("%.6f", v).trimEnd('0').trimEnd('.')
} catch (e: Exception) {
    "ошибка"
}

private fun num(value: String): Double = value.replace(',', '.').toDoubleOrNull() ?: 0.0

@Composable
private fun NumberField(label: String, value: String, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = value,
        onValueChange = onChange,
        label = { Text(label) },
        singleLine = true,
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
        modifier = Modifier.fillMaxWidth(),
        textStyle = TextStyle(fontSize = 16.sp)
    )
}

@Composable
fun CalculatorScreen(onBack: () -> Unit) {
    var expr by remember { mutableStateOf("") }
    var history by remember { mutableStateOf(listOf<String>()) }
    val keys = listOf("7", "8", "9", "/", "4", "5", "6", "*", "1", "2", "3", "-", "0", ".", "(", ")", "%", "+", "C", "⌫", "=")
    Scaffold(topBar = { ToolTopBar("Калькулятор", onBack) }) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).padding(16.dp).verticalScroll(rememberScrollState())) {
            PultCard {
                Column(Modifier.padding(16.dp)) {
                    Text("=" + evalExpression(expr), color = Mint, fontSize = 30.sp, fontWeight = FontWeight.Bold)
                    Text(expr.ifBlank { "введите выражение" }, color = Color(0xFF8FB5A6), fontSize = 15.sp)
                }
            }
            Spacer8()
            keys.chunked(4).forEach { row ->
                Row(Modifier.fillMaxWidth().padding(vertical = 3.dp), horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    for (key in row) {
                        Button(
                            onClick = {
                                when (key) {
                                    "C" -> expr = ""
                                    "⌫" -> expr = expr.dropLast(1)
                                    "=" -> {
                                        val result = evalExpression(expr)
                                        if (result != "ошибка") {
                                            history = (listOf("$expr = $result") + history).take(12)
                                            expr = result
                                        }
                                    }
                                    "" -> {}
                                    else -> expr += key
                                }
                            },
                            modifier = Modifier.weight(1f),
                            colors = ButtonDefaults.buttonColors(containerColor = Surface2)
                        ) { Text(key, fontSize = 15.sp) }
                    }
                }
            }
            if (history.isNotEmpty()) {
                Spacer8()
                SectionTitle("ИСТОРИЯ")
                PultCard {
                    Column(Modifier.padding(12.dp)) {
                        history.forEach { Text(it, color = Color(0xFF8FB5A6), fontSize = 12.sp) }
                    }
                }
            }
        }
    }
}

@Composable
private fun Spacer8() = androidx.compose.foundation.layout.Spacer(Modifier.padding(8.dp))

@Composable
fun TipScreen(onBack: () -> Unit) {
    var amount by remember { mutableStateOf("1000") }
    var percent by remember { mutableStateOf("10") }
    var people by remember { mutableStateOf("1") }
    Scaffold(topBar = { ToolTopBar("Чаевые и счёт", onBack) }) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).padding(16.dp).verticalScroll(rememberScrollState())) {
            NumberField("Сумма счёта", amount) { amount = it }
            Spacer8()
            NumberField("Чаевые, %", percent) { percent = it }
            Spacer8()
            NumberField("Человек", people) { people = it }
            Spacer8()
            val base = num(amount)
            val tips = base * num(percent) / 100.0
            val total = base + tips
            val per = total / (num(people).takeIf { it > 0 } ?: 1.0)
            PultCard {
                Column(Modifier.padding(16.dp)) {
                    InfoRow("Чаевые", String.format("%.2f", tips))
                    InfoRow("Итого", String.format("%.2f", total))
                    InfoRow("На человека", String.format("%.2f", per))
                }
            }
        }
    }
}

@Composable
fun PercentScreen(onBack: () -> Unit) {
    var a by remember { mutableStateOf("200") }
    var b by remember { mutableStateOf("15") }
    Scaffold(topBar = { ToolTopBar("Проценты", onBack) }) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).padding(16.dp).verticalScroll(rememberScrollState())) {
            NumberField("Число", a) { a = it }
            Spacer8()
            NumberField("Процент", b) { b = it }
            Spacer8()
            val x = num(a)
            val p = num(b)
            PultCard {
                Column(Modifier.padding(16.dp)) {
                    InfoRow("$p% от $x", String.format("%.4f", x * p / 100.0))
                    InfoRow("$x + $p%", String.format("%.4f", x * (1 + p / 100.0)))
                    InfoRow("$x − $p%", String.format("%.4f", x * (1 - p / 100.0)))
                    InfoRow("$x — это % от $p", if (p != 0.0) String.format("%.2f%%", x / p * 100.0) else "—")
                }
            }
        }
    }
}

@Composable
fun BmiScreen(onBack: () -> Unit) {
    var height by remember { mutableStateOf("175") }
    var weight by remember { mutableStateOf("70") }
    Scaffold(topBar = { ToolTopBar("ИМТ", onBack) }) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).padding(16.dp).verticalScroll(rememberScrollState())) {
            NumberField("Рост, см", height) { height = it }
            Spacer8()
            NumberField("Вес, кг", weight) { weight = it }
            Spacer8()
            val h = num(height) / 100.0
            val bmi = if (h > 0) num(weight) / (h * h) else 0.0
            val category = when {
                bmi < 18.5 -> "недостаток веса"
                bmi < 25 -> "норма"
                bmi < 30 -> "избыток"
                else -> "ожирение"
            }
            PultCard {
                Column(Modifier.padding(16.dp)) {
                    InfoRow("ИМТ", String.format("%.1f", bmi))
                    InfoRow("Категория", category)
                    InfoRow("Нормальный вес", if (h > 0) "${String.format("%.0f", 18.5 * h * h)}–${String.format("%.0f", 24.9 * h * h)} кг" else "—")
                }
            }
        }
    }
}
