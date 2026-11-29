package com.pult.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import com.pult.app.system.WidgetWorker
import com.pult.app.tools.Base64Screen
import com.pult.app.tools.BatteryScreen
import com.pult.app.tools.BmiScreen
import com.pult.app.tools.CalculatorScreen
import com.pult.app.tools.CompassScreen
import com.pult.app.tools.CountdownScreen
import com.pult.app.tools.CurrencyScreen
import com.pult.app.tools.DeviceInfoScreen
import com.pult.app.tools.FlashlightScreen
import com.pult.app.tools.HashScreen
import com.pult.app.tools.HabitsScreen
import com.pult.app.tools.LevelScreen
import com.pult.app.tools.MetronomeScreen
import com.pult.app.tools.NetworkScreen
import com.pult.app.tools.NotesScreen
import com.pult.app.tools.PasswordScreen
import com.pult.app.tools.PercentScreen
import com.pult.app.tools.QrGeneratorScreen
import com.pult.app.tools.RandomScreen
import com.pult.app.tools.ScannerScreen
import com.pult.app.tools.SensorsScreen
import com.pult.app.tools.SpeechScreen
import com.pult.app.tools.StopwatchScreen
import com.pult.app.tools.SunScreen
import com.pult.app.tools.TimerScreen
import com.pult.app.tools.TipScreen
import com.pult.app.tools.TodoScreen
import com.pult.app.tools.ToolsScreen
import com.pult.app.tools.UnitConverterScreen
import com.pult.app.tools.WeatherScreen
import com.pult.app.tools.WorldClockScreen
import com.pult.app.ui.Dashboard
import com.pult.app.ui.PultTheme
import com.pult.app.widget.PultWidget

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        WidgetWorker.schedule(this)
        PultWidget.update(this)
        val initial = intent.getStringExtra("screen") ?: "home"
        setContent {
            PultTheme {
                AppRouter(start = initial)
            }
        }
    }
}

@Composable
private fun AppRouter(start: String) {
    var screen by remember { mutableStateOf(start) }
    val home: () -> Unit = { screen = "home" }
    val open: (String) -> Unit = { screen = it }
    BackHandler(enabled = screen != "home") { screen = "home" }

    when (screen) {
        "home" -> Dashboard(open)
        "tools" -> ToolsScreen(home, open)
        "calculator" -> CalculatorScreen(home)
        "tip" -> TipScreen(home)
        "percent" -> PercentScreen(home)
        "bmi" -> BmiScreen(home)
        "units" -> UnitConverterScreen(home)
        "currency" -> CurrencyScreen(home)
        "weather" -> WeatherScreen(home)
        "sun" -> SunScreen(home)
        "flash" -> FlashlightScreen(home)
        "compass" -> CompassScreen(home)
        "level" -> LevelScreen(home)
        "sensors" -> SensorsScreen(home)
        "device" -> DeviceInfoScreen(home)
        "battery" -> BatteryScreen(home)
        "network" -> NetworkScreen(home)
        "qrgen" -> QrGeneratorScreen(home)
        "scanner" -> ScannerScreen(home)
        "hash" -> HashScreen(home)
        "base64" -> Base64Screen(home)
        "password" -> PasswordScreen(home)
        "random" -> RandomScreen(home)
        "speech" -> SpeechScreen(home)
        "stopwatch" -> StopwatchScreen(home)
        "timer" -> TimerScreen(home)
        "world" -> WorldClockScreen(home)
        "countdown" -> CountdownScreen(home)
        "metronome" -> MetronomeScreen(home)
        "notes" -> NotesScreen(home)
        "todo" -> TodoScreen(home)
        "habits" -> HabitsScreen(home)
        else -> Dashboard(open)
    }
}
