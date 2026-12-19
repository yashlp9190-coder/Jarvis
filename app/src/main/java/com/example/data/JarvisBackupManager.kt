package com.example.data

import android.content.Context
import android.net.ConnectivityManager
import android.net.NetworkCapabilities
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * Exports & restores ALL device-local Jarvis SharedPreferences stores
 * (Safety/Medical ID, Health, Work, Audio, System Alerts, 19 Trackers, Parking Pin, Pinned/Recent tools)
 * so users can back up to Cloud Notes or export/import JSON across devices.
 */
object JarvisBackupManager {

    private val STORES = listOf(
        "jarvis_toolbox_v1",
        "jarvis_universal_logs_v1",
        "jarvis_catalog_prefs"
    )

    fun isOnline(context: Context): Boolean {
        return try {
            val cm = context.getSystemService(Context.CONNECTIVITY_SERVICE) as? ConnectivityManager
                ?: return false
            val net = cm.activeNetwork ?: return false
            val caps = cm.getNetworkCapabilities(net) ?: return false
            caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
        } catch (_: Exception) {
            false
        }
    }

    fun exportAllJson(context: Context): String {
        val root = JSONObject()
        root.put("app", "Jarvis")
        root.put("schemaVersion", 1)
        root.put("exportedAt", SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date()))

        val storesObj = JSONObject()
        for (name in STORES) {
            val prefs = context.getSharedPreferences(name, Context.MODE_PRIVATE)
            val dataObj = JSONObject()
            prefs.all.forEach { (k, v) ->
                when (v) {
                    is String -> dataObj.put(k, JSONObject().put("t", "s").put("v", v))
                    is Int -> dataObj.put(k, JSONObject().put("t", "i").put("v", v))
                    is Long -> dataObj.put(k, JSONObject().put("t", "l").put("v", v))
                    is Float -> dataObj.put(k, JSONObject().put("t", "f").put("v", v.toDouble()))
                    is Boolean -> dataObj.put(k, JSONObject().put("t", "b").put("v", v))
                }
            }
            storesObj.put(name, dataObj)
        }
        root.put("stores", storesObj)
        return root.toString(2)
    }

    /**
     * Restores all recognized keys safely. Returns count of restored entries or throws on invalid JSON.
     */
    fun importAllJson(context: Context, rawJson: String, toolboxStore: JarvisToolboxStore): Int {
        val trimmed = rawJson.trim()
        require(trimmed.startsWith("{")) { "Invalid backup format (must be JSON object)." }
        val root = JSONObject(trimmed)
        require(root.optString("app") == "Jarvis" && root.has("stores")) {
            "Not a valid Jarvis backup JSON."
        }
        val storesObj = root.getJSONObject("stores")
        var restored = 0
        for (name in STORES) {
            val dataObj = storesObj.optJSONObject(name) ?: continue
            val editor = context.getSharedPreferences(name, Context.MODE_PRIVATE).edit()
            val keys = dataObj.keys()
            while (keys.hasNext()) {
                val k = keys.next()
                val entry = dataObj.optJSONObject(k) ?: continue
                when (entry.optString("t")) {
                    "s" -> { editor.putString(k, entry.optString("v")); restored++ }
                    "i" -> { editor.putInt(k, entry.optInt("v")); restored++ }
                    "l" -> { editor.putLong(k, entry.optLong("v")); restored++ }
                    "f" -> { editor.putFloat(k, entry.optDouble("v").toFloat()); restored++ }
                    "b" -> { editor.putBoolean(k, entry.optBoolean("v")); restored++ }
                }
            }
            editor.apply()
        }
        toolboxStore.reloadAll()
        return restored
    }
}
