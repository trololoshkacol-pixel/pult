package com.pult.app.tools

import android.content.Context
import android.speech.tts.TextToSpeech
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pult.app.ui.InfoRow
import com.pult.app.ui.Mint
import com.pult.app.ui.PultCard
import com.pult.app.ui.SectionTitle
import com.pult.app.ui.Surface2
import com.pult.app.ui.ToolTopBar
import java.security.MessageDigest
import java.security.SecureRandom
import java.util.Base64
import java.util.Locale
import kotlin.random.Random

@Composable
private fun Spacer8() = androidx.compose.foundation.layout.Spacer(Modifier.padding(8.dp))

@Composable
fun HashScreen(onBack: () -> Unit) {
    var text by remember { mutableStateOf("frankenstein") }
    var algoIndex by remember { mutableStateOf(2) }
    val algos = listOf("MD5", "SHA-1", "SHA-256", "SHA-512")
    val result = try {
        MessageDigest.getInstance(algos[algoIndex])
            .digest(text.toByteArray(Charsets.UTF_8))
            .joinToString("") { "%02x".format(it) }
    } catch (e: Exception) { "ошибка" }
    Scaffold(topBar = { ToolTopBar("Хэши", onBack) }) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).padding(16.dp).verticalScroll(rememberScrollState())) {
            OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text("Текст") }, modifier = Modifier.fillMaxWidth(), maxLines = 4)
            Spacer8()
            Button(onClick = { algoIndex = (algoIndex + 1) % algos.size }, colors = ButtonDefaults.buttonColors(containerColor = Surface2)) {
                Text("Алгоритм: ${algos[algoIndex]}")
            }
            Spacer8()
            PultCard {
                Column(Modifier.padding(16.dp)) {
                    Text(result, color = Mint, fontSize = 13.sp)
                }
            }
        }
    }
}

@Composable
fun Base64Screen(onBack: () -> Unit) {
    var text by remember { mutableStateOf("Привет, Пульт!") }
    var decode by remember { mutableStateOf(false) }
    val result = try {
        if (decode) String(Base64.getDecoder().decode(text), Charsets.UTF_8)
        else Base64.getEncoder().encodeToString(text.toByteArray(Charsets.UTF_8))
    } catch (e: Exception) { "ошибка: неверный base64" }
    Scaffold(topBar = { ToolTopBar("Base64", onBack) }) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).padding(16.dp).verticalScroll(rememberScrollState())) {
            OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text(if (decode) "Base64" else "Текст") }, modifier = Modifier.fillMaxWidth(), maxLines = 5)
            Spacer8()
            Button(onClick = { decode = !decode }, colors = ButtonDefaults.buttonColors(containerColor = Surface2)) {
                Text(if (decode) "Декодировать → текст" else "Кодировать → Base64")
            }
            Spacer8()
            PultCard {
                Column(Modifier.padding(16.dp)) { Text(result, color = Mint, fontSize = 13.sp) }
            }
        }
    }
}

@Composable
fun PasswordScreen(onBack: () -> Unit) {
    var length by remember { mutableStateOf("16") }
    var symbols by remember { mutableStateOf(true) }
    var digits by remember { mutableStateOf(true) }
    var password by remember { mutableStateOf("") }
    Scaffold(topBar = { ToolTopBar("Генератор паролей", onBack) }) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).padding(16.dp).verticalScroll(rememberScrollState())) {
            OutlinedTextField(
                value = length, onValueChange = { length = it }, label = { Text("Длина") },
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier.fillMaxWidth()
            )
            Spacer8()
            Button(onClick = { digits = !digits }, colors = ButtonDefaults.buttonColors(containerColor = Surface2)) { Text("Цифры: ${if (digits) "да" else "нет"}") }
            Spacer8()
            Button(onClick = { symbols = !symbols }, colors = ButtonDefaults.buttonColors(containerColor = Surface2)) { Text("Символы: ${if (symbols) "да" else "нет"}") }
            Spacer8()
            Button(onClick = {
                val chars = StringBuilder("abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ")
                if (digits) chars.append("0123456789")
                if (symbols) chars.append("!@#$%^&*()-_=+[]{}?")
                val n = (length.toIntOrNull() ?: 16).coerceIn(4, 128)
                val rnd = SecureRandom()
                password = (1..n).map { chars[rnd.nextInt(chars.length)] }.joinToString("")
            }, modifier = Modifier.fillMaxWidth()) { Text("СГЕНЕРИРОВАТЬ") }
            if (password.isNotBlank()) {
                Spacer8()
                PultCard {
                    Column(Modifier.padding(16.dp)) {
                        Text(password, color = Mint, fontSize = 17.sp)
                        val entropy = password.length * kotlin.math.log2(if (symbols) 78.0 else if (digits) 62.0 else 52.0)
                        InfoRow("Энтропия", "${entropy.toInt()} бит")
                        InfoRow("Оценка", when { entropy > 100 -> "отличный"; entropy > 60 -> "хороший"; else -> "слабый" })
                    }
                }
            }
        }
    }
}

@Composable
fun RandomScreen(onBack: () -> Unit) {
    var dice by remember { mutableStateOf(1) }
    var coin by remember { mutableStateOf("Орёл") }
    var number by remember { mutableStateOf("") }
    var from by remember { mutableStateOf("1") }
    var to by remember { mutableStateOf("100") }
    var choices by remember { mutableStateOf("Кофе, Чаф, Сон") }
    var choice by remember { mutableStateOf("") }
    Scaffold(topBar = { ToolTopBar("Случайности", onBack) }) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).padding(16.dp).verticalScroll(rememberScrollState())) {
            PultCard {
                Column(Modifier.padding(16.dp)) {
                    SectionTitle("КУБИК И МОНЕТКА")
                    Row {
                        Button(onClick = { dice = Random.nextInt(1, 7); coin = if (Random.nextBoolean()) "Орёл" else "Решка" }, modifier = Modifier.weight(1f)) { Text("Бросить") }
                    }
                    Text("🎲 $dice   🪙 $coin", color = Mint, fontSize = 26.sp)
                }
            }
            Spacer8()
            PultCard {
                Column(Modifier.padding(16.dp)) {
                    SectionTitle("ЧИСЛО")
                    Row {
                        OutlinedTextField(value = from, onValueChange = { from = it }, label = { Text("от") }, modifier = Modifier.weight(1f).padding(end = 4.dp))
                        OutlinedTextField(value = to, onValueChange = { to = it }, label = { Text("до") }, modifier = Modifier.weight(1f).padding(start = 4.dp))
                    }
                    Button(onClick = {
                        val a = from.toIntOrNull() ?: 0
                        val b = to.toIntOrNull() ?: 100
                        number = if (b > a) Random.nextInt(a, b + 1).toString() else "—"
                    }) { Text("Случайное число") }
                    if (number.isNotBlank()) Text(number, color = Mint, fontSize = 24.sp)
                }
            }
            Spacer8()
            PultCard {
                Column(Modifier.padding(16.dp)) {
                    SectionTitle("ВЫБОР")
                    OutlinedTextField(value = choices, onValueChange = { choices = it }, label = { Text("Варианты через запятую") }, modifier = Modifier.fillMaxWidth())
                    Button(onClick = {
                        val list = choices.split(',').map { it.trim() }.filter { it.isNotBlank() }
                        choice = if (list.isNotEmpty()) list[Random.nextInt(list.size)] else "—"
                    }) { Text("Выбрать за меня") }
                    if (choice.isNotBlank()) Text(choice, color = Mint, fontSize = 22.sp)
                }
            }
        }
    }
}

@Composable
fun SpeechScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var text by remember { mutableStateOf("Привет! Я Пульт. Чем могу помочь?") }
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    var ready by remember { mutableStateOf(false) }
    DisposableEffect(Unit) {
        val engine = TextToSpeech(context) { status -> ready = status == TextToSpeech.SUCCESS }
        tts = engine
        onDispose { engine.shutdown() }
    }
    Scaffold(topBar = { ToolTopBar("Текст в речь", onBack) }) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).padding(16.dp).verticalScroll(rememberScrollState())) {
            OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text("Что сказать") }, modifier = Modifier.fillMaxWidth(), maxLines = 5)
            Spacer8()
            Button(
                onClick = {
                    tts?.let { engine ->
                        if (engine.isLanguageAvailable(Locale("ru")) >= TextToSpeech.LANG_AVAILABLE) engine.language = Locale("ru")
                        engine.speak(text, TextToSpeech.QUEUE_FLUSH, null, "pult")
                    }
                },
                enabled = ready,
                modifier = Modifier.fillMaxWidth()
            ) { Text(if (ready) "ОЗВУЧИТЬ" else "инициализация…") }
            Spacer8()
            Text("Работает офлайн через системный движок TTS.", color = Color(0xFF8FB5A6), fontSize = 12.sp)
        }
    }
}
