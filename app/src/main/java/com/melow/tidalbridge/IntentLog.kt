package com.melow.tidalbridge

import android.content.Context
import android.content.Intent
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Stockage des 10 derniers intents interceptés dans SharedPreferences. */
object IntentLog {
    private const val PREFS = "tidal_bridge_log"
    private const val KEY = "entries"
    private const val MAX = 10

    fun describe(intent: Intent, note: String): String {
        val sb = StringBuilder()
        val date = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(Date())
        sb.append("[").append(date).append("]\n")
        sb.append("action: ").append(intent.action).append('\n')
        sb.append("data: ").append(intent.dataString).append('\n')
        sb.append("type: ").append(intent.type).append('\n')
        val extras = intent.extras
        if (extras == null || extras.isEmpty) {
            sb.append("extras: (aucun)\n")
        } else {
            sb.append("extras:\n")
            for (key in extras.keySet()) {
                @Suppress("DEPRECATION")
                sb.append("  ").append(key).append(" = ").append(extras.get(key)).append('\n')
            }
        }
        sb.append("=> ").append(note)
        return sb.toString()
    }

    fun add(context: Context, entry: String) {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val old = try { JSONArray(prefs.getString(KEY, "[]")) } catch (e: Exception) { JSONArray() }
        val list = ArrayList<String>()
        list.add(entry)
        for (i in 0 until old.length()) list.add(old.getString(i))
        val out = JSONArray()
        list.take(MAX).forEach { out.put(it) }
        prefs.edit().putString(KEY, out.toString()).apply()
    }

    fun all(context: Context): List<String> {
        val prefs = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val arr = try { JSONArray(prefs.getString(KEY, "[]")) } catch (e: Exception) { JSONArray() }
        return (0 until arr.length()).map { arr.getString(it) }
    }

    fun clear(context: Context) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(KEY).apply()
    }
}
