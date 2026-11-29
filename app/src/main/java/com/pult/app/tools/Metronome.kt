package com.pult.app.tools

import android.media.AudioManager
import android.media.ToneGenerator
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Button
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
import com.pult.app.ui.ToolTopBar
import kotlinx.coroutines.delay

@Composable
fun MetronomeScreen(onBack: () -> Unit) {
    var bpm by remember { mutableStateOf("100") }
    var running by remember { mutableStateOf(false) }
    LaunchedEffect(running, bpm) {
        val tone = try { ToneGenerator(AudioManager.STREAM_MUSIC, 80) } catch (e: Exception) { null }
        while (running) {
            tone?.startTone(ToneGenerator.TONE_CDMA_ABBR_ALERT, 60)
            delay(60000L / (bpm.toIntOrNull()?.coerceIn(20, 300) ?: 100))
        }
        tone?.release()
    }
    Scaffold(topBar = { ToolTopBar("Метроном", onBack) }) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).padding(16.dp)) {
            PultCard {
                Column(Modifier.padding(16.dp)) {
                    OutlinedTextField(
                        value = bpm, onValueChange = { bpm = it }, label = { Text("Ударов в минуту") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        modifier = Modifier.fillMaxWidth()
                    )
                    androidx.compose.foundation.layout.Spacer(Modifier.padding(10.dp))
                    Button(onClick = { running = !running }, modifier = Modifier.fillMaxWidth()) {
                        Text(if (running) "ОСТАНОВИТЬ" else "ЗАПУСТИТЬ")
                    }
                    InfoRow("Темп", "${bpm} BPM")
                }
            }
        }
    }
}
