package com.pult.app.tools

import android.app.ActivityManager
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import android.os.BatteryManager
import android.os.Build
import android.os.Environment
import android.os.StatFs
import android.view.WindowManager
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pult.app.ui.InfoRow
import com.pult.app.ui.Line
import com.pult.app.ui.Mint
import com.pult.app.ui.PultCard
import com.pult.app.ui.SectionTitle
import com.pult.app.ui.ToolTopBar
import java.net.NetworkInterface

@Composable
fun DeviceInfoScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val metrics = remember {
        val wm = context.getSystemService(Context.WINDOW_SERVICE) as WindowManager
        val m = android.util.DisplayMetrics()
        @Suppress("DEPRECATION")
        wm.defaultDisplay.getMetrics(m)
        m
    }
    val am = remember { context.getSystemService(Context.ACTIVITY_SERVICE) as ActivityManager }
    val mem = remember {
        val info = ActivityManager.MemoryInfo()
        am.getMemoryInfo(info)
        info
    }
    val stat = remember { StatFs(Environment.getDataDirectory().path) }
    Scaffold(topBar = { ToolTopBar("Об устройстве", onBack) }) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).padding(16.dp).verticalScroll(rememberScrollState())) {
            PultCard {
                Column(Modifier.padding(16.dp)) {
                    InfoRow("Устройство", "${Build.BRAND} ${Build.MODEL}")
                    InfoRow("Android", "${Build.VERSION.RELEASE} (SDK ${Build.VERSION.SDK_INT})")
                    InfoRow("Процессор", Build.HARDWARE)
                    InfoRow("Экран", "${metrics.widthPixels}×${metrics.heightPixels} @ ${metrics.density}dpi")
                    InfoRow("RAM всего", "${mem.totalMem / 1024 / 1024} МБ")
                    InfoRow("RAM свободно", "${mem.availMem / 1024 / 1024} МБ")
                    InfoRow("Хранилище", "${stat.blockCountLong * stat.blockSizeLong / 1024 / 1024 / 1024} ГБ")
                    InfoRow("Свободно", "${stat.availableBlocksLong * stat.blockSizeLong / 1024 / 1024 / 1024} ГБ")
                }
            }
        }
    }
}

@Composable
fun BatteryScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val battery = remember {
        context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
    }
    val level = battery?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
    val scale = battery?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
    val pct = if (level >= 0 && scale > 0) level * 100 / scale else -1
    val plugged = battery?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
    val temp = (battery?.getIntExtra(BatteryManager.EXTRA_TEMPERATURE, 0) ?: 0) / 10.0
    val volts = (battery?.getIntExtra(BatteryManager.EXTRA_VOLTAGE, 0) ?: 0) / 1000.0
    val health = when (battery?.getIntExtra(BatteryManager.EXTRA_HEALTH, 0)) {
        BatteryManager.BATTERY_HEALTH_GOOD -> "хорошее"
        BatteryManager.BATTERY_HEALTH_OVERHEAT -> "перегрев"
        BatteryManager.BATTERY_HEALTH_DEAD -> "мёртвая"
        else -> "неизвестно"
    }
    Scaffold(topBar = { ToolTopBar("Батарея", onBack) }) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).padding(16.dp)) {
            PultCard {
                Column(Modifier.padding(16.dp)) {
                    Text("$pct%", color = Mint, fontSize = 48.sp)
                    InfoRow("Состояние", if (plugged != 0) "заряжается" else "разряжается")
                    InfoRow("Здоровье", health)
                    InfoRow("Температура", "$temp °C")
                    InfoRow("Напряжение", "$volts В")
                }
            }
        }
    }
}

@Composable
fun NetworkScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val cm = remember { context.getSystemService(Context.CONNECTIVITY_SERVICE) as ConnectivityManager }
    val network = cm.activeNetwork
    val caps = network?.let { cm.getNetworkCapabilities(it) }
    val kind = when {
        caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true -> "Wi-Fi"
        caps?.hasTransport(NetworkCapabilities.TRANSPORT_CELLULAR) == true -> "Сотовая сеть"
        caps?.hasTransport(NetworkCapabilities.TRANSPORT_ETHERNET) == true -> "Ethernet"
        else -> "нет сети"
    }
    val ip = remember {
        try {
            NetworkInterface.getNetworkInterfaces().asSequence()
                .flatMap { it.inetAddresses.asSequence() }
                .firstOrNull { !it.isLoopbackAddress && it.hostAddress?.contains(':') == false }
                ?.hostAddress ?: "—"
        } catch (e: Exception) { "—" }
    }
    Scaffold(topBar = { ToolTopBar("Сеть", onBack) }) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).padding(16.dp)) {
            PultCard {
                Column(Modifier.padding(16.dp)) {
                    InfoRow("Тип", kind)
                    InfoRow("IP-адрес", ip)
                    InfoRow("Интернет", if (caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true) "есть" else "нет")
                    InfoRow("Wi-Fi", if (caps?.hasTransport(NetworkCapabilities.TRANSPORT_WIFI) == true) "подключён" else "нет")
                }
            }
        }
    }
}

@Composable
fun SensorsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val manager = remember { context.getSystemService(Context.SENSOR_SERVICE) as SensorManager }
    val sensors = remember { manager.getSensorList(Sensor.TYPE_ALL).map { "${it.name} (${it.type})" } }
    Scaffold(topBar = { ToolTopBar("Датчики (${sensors.size})", onBack) }) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).padding(16.dp)) {
            PultCard {
                Column(Modifier.padding(16.dp)) {
                    sensors.forEach { Text(it, fontSize = 12.sp, color = androidx.compose.ui.graphics.Color.White) }
                }
            }
        }
    }
}

@Composable
fun CompassScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val manager = remember { context.getSystemService(Context.SENSOR_SERVICE) as SensorManager }
    var azimuth by remember { mutableStateOf(0f) }
    var available by remember { mutableStateOf(true) }
    DisposableEffect(Unit) {
        var accel = FloatArray(3)
        var mag = FloatArray(3)
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) accel = event.values.copyOf()
                if (event.sensor.type == Sensor.TYPE_MAGNETIC_FIELD) mag = event.values.copyOf()
                val r = FloatArray(9)
                val i = FloatArray(9)
                if (SensorManager.getRotationMatrix(r, i, accel, mag)) {
                    val orient = SensorManager.getOrientation(r, FloatArray(3))
                    azimuth = Math.toDegrees(orient[0].toDouble()).toFloat()
                }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        val a = manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER)
        val m = manager.getDefaultSensor(Sensor.TYPE_MAGNETIC_FIELD)
        if (a == null || m == null) available = false
        else {
            manager.registerListener(listener, a, SensorManager.SENSOR_DELAY_UI)
            manager.registerListener(listener, m, SensorManager.SENSOR_DELAY_UI)
        }
        onDispose { manager.unregisterListener(listener) }
    }
    val degrees = ((azimuth + 360) % 360).toInt()
    Scaffold(topBar = { ToolTopBar("Компас", onBack) }) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).padding(16.dp)) {
            PultCard {
                Column(Modifier.padding(16.dp)) {
                    if (!available) Text("Нет датчиков компаса", color = androidx.compose.ui.graphics.Color.White)
                    else {
                        Canvas(Modifier.size(240.dp)) {
                            val cx = size.width / 2
                            val cy = size.height / 2
                            drawCircle(color = Line, radius = 110.dp.toPx(), style = Stroke(2.dp.toPx()))
                            rotate(-azimuth) {
                                drawLine(Mint, Offset(cx, cy), Offset(cx, cy - 90.dp.toPx()), 8.dp.toPx(), StrokeCap.Round)
                                drawLine(androidx.compose.ui.graphics.Color.Red, Offset(cx, cy), Offset(cx, cy + 70.dp.toPx()), 6.dp.toPx(), StrokeCap.Round)
                            }
                        }
                        Text("$degrees°", color = Mint, fontSize = 32.sp)
                    }
                }
            }
        }
    }
}

@Composable
fun LevelScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    val manager = remember { context.getSystemService(Context.SENSOR_SERVICE) as SensorManager }
    var x by remember { mutableStateOf(0f) }
    var y by remember { mutableStateOf(0f) }
    DisposableEffect(Unit) {
        val listener = object : SensorEventListener {
            override fun onSensorChanged(event: SensorEvent) {
                if (event.sensor.type == Sensor.TYPE_ACCELEROMETER) {
                    x = event.values[0].coerceIn(-9.8f, 9.8f)
                    y = event.values[1].coerceIn(-9.8f, 9.8f)
                }
            }
            override fun onAccuracyChanged(sensor: Sensor?, accuracy: Int) {}
        }
        manager.registerListener(listener, manager.getDefaultSensor(Sensor.TYPE_ACCELEROMETER), SensorManager.SENSOR_DELAY_UI)
        onDispose { manager.unregisterListener(listener) }
    }
    Scaffold(topBar = { ToolTopBar("Уровень", onBack) }) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).padding(16.dp)) {
            PultCard {
                Column(Modifier.padding(16.dp)) {
                    SectionTitle("ПУЗЫРЁК")
                    Canvas(Modifier.fillMaxWidth().height(220.dp)) {
                        val cx = size.width / 2
                        val cy = size.height / 2
                        drawCircle(Line, radius = 95.dp.toPx(), center = Offset(cx, cy), style = Stroke(2.dp.toPx()))
                        drawLine(Line, Offset(cx - 95.dp.toPx(), cy), Offset(cx + 95.dp.toPx(), cy), 1.dp.toPx())
                        drawLine(Line, Offset(cx, cy - 95.dp.toPx()), Offset(cx, cy + 95.dp.toPx()), 1.dp.toPx())
                        drawCircle(
                            Mint,
                            radius = 16.dp.toPx(),
                            center = Offset(cx + x / 9.8f * 70.dp.toPx(), cy + y / 9.8f * 70.dp.toPx())
                        )
                    }
                    Spacer(Modifier.padding(8.dp))
                    Text("Наклон: X ${String.format("%.1f", x)} / Y ${String.format("%.1f", y)}", color = androidx.compose.ui.graphics.Color.White, fontSize = 13.sp)
                }
            }
        }
    }
}
