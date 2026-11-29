package com.pult.app.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.os.BatteryManager
import android.widget.RemoteViews
import com.pult.app.MainActivity
import com.pult.app.R
import com.pult.app.system.Torch
import com.pult.app.system.WeatherRepo
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class PultWidget : AppWidgetProvider() {

    override fun onUpdate(context: Context, manager: AppWidgetManager, ids: IntArray) {
        for (id in ids) render(context, manager, id)
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_TORCH) {
            Torch.toggle(context)
            update(context)
        }
    }

    companion object {
        const val ACTION_TORCH = "com.pult.app.TOGGLE_TORCH"

        fun update(context: Context) {
            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, PultWidget::class.java))
            for (id in ids) render(context, manager, id)
        }

        private fun open(context: Context, screen: String, requestCode: Int): PendingIntent {
            val intent = Intent(context, MainActivity::class.java).apply {
                putExtra("screen", screen)
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
            }
            return PendingIntent.getActivity(
                context, requestCode, intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
        }

        private fun render(context: Context, manager: AppWidgetManager, id: Int) {
            val views = RemoteViews(context.packageName, R.layout.widget_layout)
            val now = Date()
            views.setTextViewText(R.id.widget_time, SimpleDateFormat("HH:mm", Locale.getDefault()).format(now))
            views.setTextViewText(
                R.id.widget_date,
                SimpleDateFormat("d MMMM, EEEE", Locale("ru")).format(now)
            )

            val battery = context.registerReceiver(null, IntentFilter(Intent.ACTION_BATTERY_CHANGED))
            val level = battery?.getIntExtra(BatteryManager.EXTRA_LEVEL, -1) ?: -1
            val scale = battery?.getIntExtra(BatteryManager.EXTRA_SCALE, 100) ?: 100
            val pct = if (level >= 0 && scale > 0) level * 100 / scale else -1
            val plugged = battery?.getIntExtra(BatteryManager.EXTRA_PLUGGED, 0) ?: 0
            views.setTextViewText(
                R.id.widget_battery,
                if (pct >= 0) "$pct%${if (plugged != 0) " ⚡" else ""}" else "—"
            )

            val weather = WeatherRepo.cached(context)
            views.setTextViewText(
                R.id.widget_weather,
                if (weather?.temp != null) "${weather.temp.toInt()}° ${weather.description}" else "погода: —"
            )

            val torchIntent = Intent(context, PultWidget::class.java).setAction(ACTION_TORCH)
            views.setOnClickPendingIntent(
                R.id.btn_flash,
                PendingIntent.getBroadcast(
                    context, 10, torchIntent,
                    PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
                )
            )
            views.setOnClickPendingIntent(R.id.btn_qr, open(context, "scanner", 11))
            views.setOnClickPendingIntent(R.id.btn_notes, open(context, "notes", 12))
            views.setOnClickPendingIntent(R.id.btn_tools, open(context, "tools", 13))
            manager.updateAppWidget(id, views)
        }
    }
}
