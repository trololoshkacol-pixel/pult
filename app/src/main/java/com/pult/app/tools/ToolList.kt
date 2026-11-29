package com.pult.app.tools

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pult.app.system.Torch
import com.pult.app.ui.Mint
import com.pult.app.ui.Surface
import com.pult.app.ui.Surface2
import com.pult.app.ui.ToolTopBar

data class Tool(val id: String, val title: String, val subtitle: String, val emoji: String)

val TOOLS = listOf(
    Tool("calculator", "Калькулятор", "выражения, история", "🧮"),
    Tool("tip", "Чаевые", "счёт и компания", "💸"),
    Tool("percent", "Проценты", "быстрые расчёты", "％"),
    Tool("bmi", "ИМТ", "вес и рост", "⚖️"),
    Tool("units", "Единицы", "8 категорий", "📏"),
    Tool("currency", "Курсы валют", "онлайн-конвертер", "💱"),
    Tool("weather", "Погода", "сейчас и восход", "🌤️"),
    Tool("sun", "Солнце", "восход и закат", "🌅"),
    Tool("flash", "Фонарик", "кнопка и плитка", "🔦"),
    Tool("compass", "Компас", "магнитный", "🧭"),
    Tool("level", "Уровень", "пузырёк", "📐"),
    Tool("sensors", "Датчики", "все сенсоры", "📡"),
    Tool("device", "Устройство", "железо и память", "📱"),
    Tool("battery", "Батарея", "здоровье и ток", "🔋"),
    Tool("network", "Сеть", "Wi-Fi и IP", "🌐"),
    Tool("qrgen", "QR-код", "генератор", "🔳"),
    Tool("scanner", "Сканер", "QR и штрихкоды", "📷"),
    Tool("hash", "Хэши", "MD5 / SHA", "🔐"),
    Tool("base64", "Base64", "кодировать/декодировать", "🗜️"),
    Tool("password", "Пароли", "генератор стойких", "🔑"),
    Tool("random", "Случайности", "кубик, монета, выбор", "🎲"),
    Tool("speech", "Озвучка", "текст в речь", "🔊"),
    Tool("stopwatch", "Секундомер", "точный счёт", "⏱️"),
    Tool("timer", "Таймер", "с вибрацией", "⏰"),
    Tool("world", "Мировое время", "6 городов", "🌍"),
    Tool("countdown", "Отсчёт", "дни до события", "📅"),
    Tool("metronome", "Метроном", "20–300 BPM", "🥁"),
    Tool("notes", "Заметки", "сохранение на телефоне", "📝"),
    Tool("todo", "Дела", "чек-лист", "✅"),
    Tool("habits", "Привычки", "серии дней", "🔥")
)

@Composable
fun ToolGrid(onPick: (String) -> Unit, modifier: Modifier = Modifier) {
    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = modifier.fillMaxSize(),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(12.dp)
    ) {
        items(TOOLS) { tool ->
            Card(
                modifier = Modifier.padding(4.dp).clickable { onPick(tool.id) },
                shape = RoundedCornerShape(16.dp),
                colors = CardDefaults.cardColors(containerColor = Surface)
            ) {
                Column(Modifier.padding(12.dp)) {
                    Text(tool.emoji, fontSize = 24.sp)
                    Text(tool.title, color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.SemiBold)
                    Text(tool.subtitle, color = Color(0xFF8FB5A6), fontSize = 10.sp)
                }
            }
        }
    }
}

@Composable
fun ToolsScreen(onBack: () -> Unit, onPick: (String) -> Unit) {
    Scaffold(topBar = { ToolTopBar("Все инструменты — ${TOOLS.size}", onBack) }) { pad ->
        ToolGrid(onPick, Modifier.padding(pad))
    }
}

@Composable
fun FlashlightScreen(onBack: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var on by remember { mutableStateOf(Torch.enabled) }
    Scaffold(topBar = { ToolTopBar("Фонарик", onBack) }) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).padding(16.dp)) {
            androidx.compose.material3.Button(
                onClick = { on = Torch.toggle(context) },
                modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
                colors = androidx.compose.material3.ButtonDefaults.buttonColors(
                    containerColor = if (on) Mint else Surface2
                )
            ) {
                Text(
                    if (on) "ВЫКЛЮЧИТЬ" else "ВКЛЮЧИТЬ",
                    color = if (on) com.pult.app.ui.Deep else Color.White,
                    fontSize = 20.sp
                )
            }
            Text(
                "Дублируется плиткой быстрых настроек и кнопкой на виджете.",
                color = Color(0xFF8FB5A6), fontSize = 12.sp
            )
        }
    }
}
