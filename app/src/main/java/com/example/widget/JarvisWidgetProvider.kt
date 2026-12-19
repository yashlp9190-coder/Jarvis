package com.example.widget

import android.app.PendingIntent
import android.appwidget.AppWidgetManager
import android.appwidget.AppWidgetProvider
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.hardware.camera2.CameraCharacteristics
import android.hardware.camera2.CameraManager
import android.util.Log
import android.widget.RemoteViews
import com.example.MainActivity
import com.example.R
import com.example.device.JarvisWakeService

private const val TAG = "JarvisWidgetProvider"
private const val PREFS_NAME = "jarvis_widget_prefs"
private const val KEY_TORCH_ON = "torch_on"

class JarvisWidgetProvider : AppWidgetProvider() {

    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
        val torchOn = prefs.getBoolean(KEY_TORCH_ON, false)
        appWidgetIds.forEach { id ->
            appWidgetManager.updateAppWidget(id, buildViews(context, torchOn))
        }
    }

    override fun onReceive(context: Context, intent: Intent) {
        super.onReceive(context, intent)
        if (intent.action == ACTION_TOGGLE_TORCH) {
            val prefs = context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            val next = !prefs.getBoolean(KEY_TORCH_ON, false)
            val toggled = setRearTorch(context, next)
            val actualState = if (toggled) next else false
            prefs.edit().putBoolean(KEY_TORCH_ON, actualState).apply()

            val manager = AppWidgetManager.getInstance(context)
            val ids = manager.getAppWidgetIds(ComponentName(context, JarvisWidgetProvider::class.java))
            ids.forEach { id ->
                manager.updateAppWidget(id, buildViews(context, actualState))
            }
        }
    }

    private fun setRearTorch(context: Context, enabled: Boolean): Boolean {
        return try {
            val cm = context.getSystemService(Context.CAMERA_SERVICE) as? CameraManager ?: return false
            val backId = cm.cameraIdList.firstOrNull { id ->
                val chars = cm.getCameraCharacteristics(id)
                chars.get(CameraCharacteristics.FLASH_INFO_AVAILABLE) == true &&
                    chars.get(CameraCharacteristics.LENS_FACING) == CameraCharacteristics.LENS_FACING_BACK
            } ?: return false
            cm.setTorchMode(backId, enabled)
            true
        } catch (e: Exception) {
            Log.w(TAG, "Widget torch toggle failed", e)
            false
        }
    }

    private fun buildViews(context: Context, torchOn: Boolean): RemoteViews {
        val views = RemoteViews(context.packageName, R.layout.jarvis_widget)

        val micIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(JarvisWakeService.EXTRA_WIDGET_ACTION, "mic")
        }
        val micPi = PendingIntent.getActivity(
            context,
            201,
            micIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_btn_mic, micPi)

        val torchIntent = Intent(context, JarvisWidgetProvider::class.java).apply {
            action = ACTION_TOGGLE_TORCH
        }
        val torchPi = PendingIntent.getBroadcast(
            context,
            202,
            torchIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setTextViewText(R.id.widget_btn_torch, if (torchOn) "Torch ON" else "Torch")
        views.setOnClickPendingIntent(R.id.widget_btn_torch, torchPi)

        val expenseIntent = Intent(context, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            putExtra(JarvisWakeService.EXTRA_WIDGET_ACTION, "expenses")
        }
        val expensePi = PendingIntent.getActivity(
            context,
            203,
            expenseIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
        views.setOnClickPendingIntent(R.id.widget_btn_expense, expensePi)

        return views
    }

    companion object {
        const val ACTION_TOGGLE_TORCH = "com.example.widget.ACTION_TOGGLE_TORCH"
    }
}
