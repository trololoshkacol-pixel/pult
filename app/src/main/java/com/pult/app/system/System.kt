package com.pult.app.system

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.NetworkType
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.ListenableWorker.Result
import com.pult.app.widget.PultWidget
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.util.concurrent.TimeUnit

object Store {
    private const val PREFS = "pult_prefs"
    private fun p(ctx: Context) = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun get(ctx: Context, key: String, def: String = ""): String = p(ctx).getString(key, def) ?: def
    fun put(ctx: Context, key: String, value: String) = p(ctx).edit().putString(key, value).apply()
    fun getInt(ctx: Context, key: String, def: Int = 0): Int = p(ctx).getInt(key, def)
    fun putInt(ctx: Context, key: String, value: Int) = p(ctx).edit().putInt(key, value).apply()
    fun getBool(ctx: Context, key: String, def: Boolean = false): Boolean = p(ctx).getBoolean(key, def)
    fun putBool(ctx: Context, key: String, value: Boolean) = p(ctx).edit().putBoolean(key, value).apply()
}

data class WeatherInfo(
    val temp: Double? = null,
    val wind: Double? = null,
    val humidity: Int? = null,
    val code: Int? = null,
    val sunrise: String? = null,
    val sunset: String? = null,
    val updated: Long = 0L
) {
    val description: String
        get() = when (code) {
            0 -> "ясно"
            1, 2 -> "малооблачно"
            3 -> "облачно"
            45, 48 -> "туман"
            51, 53, 55, 56, 57 -> "морось"
            61, 63, 65, 66, 67 -> "дождь"
            71, 73, 75, 77 -> "снег"
            80, 81, 82 -> "ливень"
            85, 86 -> "снегопад"
            95 -> "гроза"
            else -> "неизвестно"
        }
}

object WeatherRepo {
    private const val KEY = "weather_cache"
    private const val ENDPOINT =
        "https://api.open-meteo.com/v1/forecast?latitude=43.24&longitude=76.89" +
            "&current=temperature_2m,relative_humidity_2m,weather_code,wind_speed_10m" +
            "&daily=sunrise,sunset&timezone=auto&forecast_days=2"

    fun save(ctx: Context, info: WeatherInfo) {
        val json = JSONObject()
            .put("temp", info.temp ?: JSONObject.NULL)
            .put("wind", info.wind ?: JSONObject.NULL)
            .put("humidity", info.humidity ?: JSONObject.NULL)
            .put("code", info.code ?: JSONObject.NULL)
            .put("sunrise", info.sunrise ?: "")
            .put("sunset", info.sunset ?: "")
            .put("updated", info.updated)
            .toString()
        Store.put(ctx, KEY, json)
    }

    fun cached(ctx: Context): WeatherInfo? {
        val raw = Store.get(ctx, KEY)
        if (raw.isBlank()) return null
        return try {
            val j = JSONObject(raw)
            WeatherInfo(
                temp = if (j.isNull("temp")) null else j.getDouble("temp"),
                wind = if (j.isNull("wind")) null else j.getDouble("wind"),
                humidity = if (j.isNull("humidity")) null else j.getInt("humidity"),
                code = if (j.isNull("code")) null else j.getInt("code"),
                sunrise = j.optString("sunrise"),
                sunset = j.optString("sunset"),
                updated = j.optLong("updated")
            )
        } catch (e: Exception) {
            null
        }
    }

    suspend fun fetch(): WeatherInfo = withContext(Dispatchers.IO) {
        val conn = URL(ENDPOINT).openConnection() as HttpURLConnection
        conn.connectTimeout = 8000
        conn.readTimeout = 8000
        val text = conn.inputStream.use { it.bufferedReader().readText() }
        val j = JSONObject(text)
        val cur = j.getJSONObject("current")
        val daily = j.optJSONObject("daily")
        WeatherInfo(
            temp = cur.optDouble("temperature_2m"),
            wind = cur.optDouble("wind_speed_10m"),
            humidity = cur.optInt("relative_humidity_2m"),
            code = cur.optInt("weather_code"),
            sunrise = daily?.optJSONArray("sunrise")?.optString(0),
            sunset = daily?.optJSONArray("sunset")?.optString(0),
            updated = System.currentTimeMillis()
        )
    }
}

object Torch {
    @Volatile
    var enabled: Boolean = false
        private set

    private fun manager(ctx: Context): CameraManager =
        ctx.getSystemService(Context.CAMERA_SERVICE) as CameraManager

    private fun cameraWithFlash(cm: CameraManager): String? = try {
        cm.cameraIdList.firstOrNull { id ->
            cm.getCameraCharacteristics(id)
                .get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true
        }
    } catch (e: Exception) {
        null
    }

    fun available(ctx: Context): Boolean = cameraWithFlash(manager(ctx)) != null

    fun toggle(ctx: Context): Boolean {
        val cm = manager(ctx)
        val id = cameraWithFlash(cm) ?: return false
        enabled = !enabled
        try {
            cm.setTorchMode(id, enabled)
        } catch (e: Exception) {
            enabled = false
        }
        return enabled
    }
}

class WidgetWorker(ctx: Context, params: androidx.work.WorkerParameters) :
    androidx.work.CoroutineWorker(ctx, params) {
    override suspend fun doWork(): Result = try {
        WeatherRepo.save(applicationContext, WeatherRepo.fetch())
        PultWidget.update(applicationContext)
        Result.success()
    } catch (e: Exception) {
        Result.success()
    }

    companion object {
        fun schedule(ctx: Context) {
            val req = PeriodicWorkRequestBuilder<WidgetWorker>(6, TimeUnit.HOURS)
                .setConstraints(
                    Constraints.Builder()
                        .setRequiredNetworkType(NetworkType.CONNECTED)
                        .build()
                )
                .build()
            WorkManager.getInstance(ctx)
                .enqueueUniquePeriodicWork("pult-weather", ExistingPeriodicWorkPolicy.KEEP, req)
        }
    }
}

class BatteryReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        PultWidget.update(ctx)
    }
}

class BootReceiver : BroadcastReceiver() {
    override fun onReceive(ctx: Context, intent: Intent) {
        WidgetWorker.schedule(ctx)
        PultWidget.update(ctx)
    }
}

class FlashTile : TileService() {
    override fun onStartListening() {
        super.onStartListening()
        paint()
    }

    override fun onClick() {
        super.onClick()
        val on = Torch.toggle(this)
        paint(on)
    }

    private fun paint(on: Boolean = Torch.enabled) {
        qsTile?.apply {
            state = if (on) Tile.STATE_ACTIVE else Tile.STATE_INACTIVE
            label = "Фонарик"
            if (android.os.Build.VERSION.SDK_INT >= 29) {
                subtitle = if (on) "включён" else "выключен"
            }
            updateTile()
        }
    }
}

class ToolsTile : TileService() {
    override fun onClick() {
        super.onClick()
        unlockAndRun {
            val intent = Intent(this, com.pult.app.MainActivity::class.java)
                .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            startActivity(intent)
        }
    }
}
