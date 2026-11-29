package com.pult.app.tools

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.CheckboxDefaults
import androidx.compose.material3.IconButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.pult.app.system.Store
import com.pult.app.ui.InfoRow
import com.pult.app.ui.Mint
import com.pult.app.ui.PultCard
import com.pult.app.ui.SectionTitle
import com.pult.app.ui.Surface2
import com.pult.app.ui.ToolTopBar
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.util.Date
import java.util.Locale
import java.util.UUID

private fun loadArray(ctx: android.content.Context, key: String): JSONArray = try {
    JSONArray(Store.get(ctx, key, "[]"))
} catch (e: Exception) {
    JSONArray()
}

private fun saveArray(ctx: android.content.Context, key: String, arr: JSONArray) =
    Store.put(ctx, key, arr.toString())

@Composable
fun NotesScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var arr by remember { mutableStateOf(loadArray(context, "notes")) }
    var title by remember { mutableStateOf("") }
    var body by remember { mutableStateOf("") }
    var editing by remember { mutableStateOf(-1) }
    Scaffold(topBar = { ToolTopBar("Заметки", onBack) }) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).padding(16.dp)) {
            PultCard {
                Column(Modifier.padding(16.dp)) {
                    OutlinedTextField(value = title, onValueChange = { title = it }, label = { Text("Заголовок") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    androidx.compose.foundation.layout.Spacer(Modifier.padding(6.dp))
                    OutlinedTextField(value = body, onValueChange = { body = it }, label = { Text("Текст") }, modifier = Modifier.fillMaxWidth(), maxLines = 4)
                    androidx.compose.foundation.layout.Spacer(Modifier.padding(6.dp))
                    Row {
                        Button(onClick = {
                            if (title.isBlank() && body.isBlank()) return@Button
                            val item = JSONObject()
                                .put("id", if (editing >= 0) arr.getJSONObject(editing).getString("id") else UUID.randomUUID().toString())
                                .put("title", title)
                                .put("body", body)
                                .put("ts", System.currentTimeMillis())
                            if (editing >= 0) arr.put(editing, item) else arr.put(item)
                            saveArray(context, "notes", arr)
                            title = ""; body = ""; editing = -1
                        }, modifier = Modifier.weight(1f)) { Text(if (editing >= 0) "СОХРАНИТЬ" else "ДОБАВИТЬ") }
                        if (editing >= 0) {
                            Button(onClick = { editing = -1; title = ""; body = "" }, modifier = Modifier.weight(1f).padding(start = 8.dp), colors = ButtonDefaults.buttonColors(containerColor = Surface2)) { Text("ОТМЕНА") }
                        }
                    }
                }
            }
            androidx.compose.foundation.layout.Spacer(Modifier.padding(10.dp))
            LazyColumn {
                itemsIndexed((0 until arr.length()).toList()) { _, i ->
                    val note = arr.getJSONObject(i)
                    PultCard(Modifier.padding(bottom = 8.dp)) {
                        Column(Modifier.padding(12.dp)) {
                            Text(note.optString("title").ifBlank { "Без заголовка" }, color = Mint, fontSize = 15.sp)
                            Text(note.optString("body"), color = Color.White, fontSize = 13.sp)
                            Text(SimpleDateFormat("d MMM HH:mm", Locale("ru")).format(Date(note.optLong("ts"))), color = Color(0xFF8FB5A6), fontSize = 10.sp)
                            Row {
                                Button(onClick = {
                                    editing = i
                                    title = note.optString("title")
                                    body = note.optString("body")
                                }, colors = ButtonDefaults.buttonColors(containerColor = Surface2)) { Text("Изменить") }
                                IconButton(onClick = {
                                    arr.remove(i)
                                    saveArray(context, "notes", arr)
                                    editing = -1
                                }) { Text("✕", color = Color(0xFFFF7B7B)) }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun TodoScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var arr by remember { mutableStateOf(loadArray(context, "todo")) }
    var text by remember { mutableStateOf("") }
    Scaffold(topBar = { ToolTopBar("Список дел", onBack) }) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).padding(16.dp)) {
            PultCard {
                Column(Modifier.padding(16.dp)) {
                    OutlinedTextField(value = text, onValueChange = { text = it }, label = { Text("Новое дело") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    androidx.compose.foundation.layout.Spacer(Modifier.padding(6.dp))
                    Button(onClick = {
                        if (text.isBlank()) return@Button
                        arr.put(JSONObject().put("id", UUID.randomUUID().toString()).put("text", text).put("done", false))
                        saveArray(context, "todo", arr)
                        text = ""
                    }, modifier = Modifier.fillMaxWidth()) { Text("ДОБАВИТЬ") }
                }
            }
            androidx.compose.foundation.layout.Spacer(Modifier.padding(10.dp))
            LazyColumn {
                itemsIndexed((0 until arr.length()).toList()) { _, i ->
                    val item = arr.getJSONObject(i)
                    PultCard(Modifier.padding(bottom = 6.dp)) {
                        Row(Modifier.fillMaxWidth().padding(8.dp)) {
                            Checkbox(
                                checked = item.optBoolean("done"),
                                onCheckedChange = {
                                    item.put("done", it)
                                    arr.put(i, item)
                                    saveArray(context, "todo", arr)
                                },
                                colors = CheckboxDefaults.colors(checkedColor = Mint)
                            )
                            Text(
                                item.optString("text"),
                                color = if (item.optBoolean("done")) Color(0xFF8FB5A6) else Color.White,
                                fontSize = 14.sp,
                                modifier = Modifier.weight(1f).padding(top = 12.dp)
                            )
                            IconButton(onClick = { arr.remove(i); saveArray(context, "todo", arr) }) {
                                Text("✕", color = Color(0xFFFF7B7B))
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun HabitsScreen(onBack: () -> Unit) {
    val context = LocalContext.current
    var arr by remember { mutableStateOf(loadArray(context, "habits")) }
    var name by remember { mutableStateOf("") }
    val today = LocalDate.now().toString()
    val yesterday = LocalDate.now().minusDays(1).toString()
    Scaffold(topBar = { ToolTopBar("Привычки", onBack) }) { pad ->
        Column(Modifier.fillMaxSize().padding(pad).padding(16.dp)) {
            PultCard {
                Column(Modifier.padding(16.dp)) {
                    OutlinedTextField(value = name, onValueChange = { name = it }, label = { Text("Новая привычка") }, modifier = Modifier.fillMaxWidth(), singleLine = true)
                    androidx.compose.foundation.layout.Spacer(Modifier.padding(6.dp))
                    Button(onClick = {
                        if (name.isBlank()) return@Button
                        arr.put(JSONObject().put("id", UUID.randomUUID().toString()).put("name", name).put("streak", 0).put("last", ""))
                        saveArray(context, "habits", arr)
                        name = ""
                    }, modifier = Modifier.fillMaxWidth()) { Text("ДОБАВИТЬ") }
                }
            }
            androidx.compose.foundation.layout.Spacer(Modifier.padding(10.dp))
            LazyColumn {
                itemsIndexed((0 until arr.length()).toList()) { _, i ->
                    val habit = arr.getJSONObject(i)
                    PultCard(Modifier.padding(bottom = 8.dp)) {
                        Column(Modifier.padding(12.dp)) {
                            Text(habit.optString("name"), color = Mint, fontSize = 15.sp)
                            InfoRow("Серия", "${habit.optInt("streak")} дн.")
                            InfoRow("Последний раз", habit.optString("last").ifBlank { "никогда" })
                            Row {
                                Button(onClick = {
                                    val last = habit.optString("last")
                                    if (last != today) {
                                        val streak = if (last == yesterday) habit.optInt("streak") + 1 else 1
                                        habit.put("streak", streak).put("last", today)
                                        arr.put(i, habit)
                                        saveArray(context, "habits", arr)
                                    }
                                }) { Text("✓ ВЫПОЛНИЛ") }
                                IconButton(onClick = { arr.remove(i); saveArray(context, "habits", arr) }) {
                                    Text("✕", color = Color(0xFFFF7B7B))
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
