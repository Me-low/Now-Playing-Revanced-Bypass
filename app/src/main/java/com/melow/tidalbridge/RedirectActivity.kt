package com.melow.tidalbridge

import android.app.Activity
import android.app.SearchManager
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.MediaStore
import android.util.Log
import android.widget.Toast
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

/**
 * Activité transparente (aucune UI). Elle doit rester vivante le temps de la requête réseau,
 * car Android interdit de lancer une activité depuis l'arrière-plan.
 */
class RedirectActivity : Activity() {

    companion object {
        private const val TAG = "TidalBridge"
        private val REVANCED_PACKAGES = listOf(
            "com.revanced.android.apps.youtube.music",
            "app.revanced.android.apps.youtube.music"
        )
        private val QUERY_PARAMS = listOf("q", "query", "search", "term")
        private val VIDEO_ID = Regex("\"videoId\"\\s*:\\s*\"([A-Za-z0-9_-]{11})\"")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        val src = intent
        Thread {
            var note = ""
            try {
                note = handle(src)
            } catch (t: Throwable) {
                Log.e(TAG, "Erreur", t)
                note = "ERREUR: $t"
            } finally {
                try { IntentLog.add(this, IntentLog.describe(src, note)) } catch (_: Throwable) {}
                try { Updater.checkAsync(applicationContext, false) } catch (_: Throwable) {}
                runOnUiThread { finish() }
            }
        }.start()
    }

    /** Retourne une note décrivant ce qui a été fait (pour l'écran de debug). */
    private fun handle(intent: Intent): String {
        val query = extractQuery(intent)
        Log.d(TAG, "action=${intent.action} data=${intent.dataString} query=$query")

        if (query.isNullOrBlank()) {
            runOnUiThread {
                Toast.makeText(this, "Tidal bridge: ${intent.dataString ?: intent.action}", Toast.LENGTH_LONG).show()
            }
            return "requête: (aucune)"
        }

        val mode = Settings.mode(this)
        var note = "requête: $query | mode=$mode"

        if (mode == Settings.MODE_NATIVE) {
            if (launchNative(query)) return "$note | lancé: MEDIA_PLAY_FROM_SEARCH"
            note += " | native indisponible"
        }

        if (mode == Settings.MODE_RESOLVE || mode == Settings.MODE_NATIVE) {
            val id = try { resolveVideoId(query) } catch (t: Throwable) {
                Log.w(TAG, "Résolution impossible", t); note += " | résolution KO: $t"; null
            }
            if (id != null) {
                launchView(Uri.parse("https://music.youtube.com/watch?v=$id"))
                return "$note | videoId=$id"
            }
            note += " | pas de videoId -> recherche"
        }

        launchView(Uri.parse("https://music.youtube.com/search?q=" + Uri.encode(query)))
        return "$note | recherche"
    }

    private fun launchNative(query: String): Boolean {
        for (pkg in REVANCED_PACKAGES) {
            try {
                val i = Intent(MediaStore.INTENT_ACTION_MEDIA_PLAY_FROM_SEARCH).apply {
                    setPackage(pkg)
                    putExtra(SearchManager.QUERY, query)
                    putExtra(MediaStore.EXTRA_MEDIA_FOCUS, "vnd.android.cursor.item/*")
                    addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
                }
                startActivity(i)
                return true
            } catch (e: ActivityNotFoundException) {
                Log.w(TAG, "native: package/intent introuvable: $pkg")
            }
        }
        return false
    }

    private fun launchView(uri: Uri) {
        for (pkg in REVANCED_PACKAGES) {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, uri).setPackage(pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return
            } catch (e: ActivityNotFoundException) {
                Log.w(TAG, "Package introuvable: $pkg")
            }
        }
        try {
            startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: ActivityNotFoundException) {
            runOnUiThread { Toast.makeText(this, "Aucune app pour ouvrir YouTube Music", Toast.LENGTH_LONG).show() }
        }
    }

    /** Interroge la recherche YouTube Music (filtre "Titres") et renvoie l'ID du premier résultat. */
    private fun resolveVideoId(query: String): String? {
        val body = JSONObject()
            .put("context", JSONObject().put("client", JSONObject()
                .put("clientName", "WEB_REMIX")
                .put("clientVersion", "1.20241127.01.00")
                .put("hl", "fr")))
            .put("query", query)
            .put("params", "EgWKAQIIAWoKEAkQBRAKEAMQBA==")
            .toString()

        val conn = URL("https://music.youtube.com/youtubei/v1/search?prettyPrint=false")
            .openConnection() as HttpURLConnection
        try {
            conn.requestMethod = "POST"
            conn.connectTimeout = 4000
            conn.readTimeout = 4000
            conn.doOutput = true
            conn.setRequestProperty("Content-Type", "application/json")
            conn.setRequestProperty("Origin", "https://music.youtube.com")
            conn.setRequestProperty("User-Agent", "Mozilla/5.0 (Linux; Android 14) AppleWebKit/537.36 Chrome/124 Mobile Safari/537.36")
            conn.outputStream.use { it.write(body.toByteArray()) }
            val text = conn.inputStream.bufferedReader().use { it.readText() }
            return VIDEO_ID.find(text)?.groupValues?.get(1)
        } finally {
            conn.disconnect()
        }
    }

    private fun extractQuery(intent: Intent): String? {
        val title = intent.getStringExtra("android.intent.extra.title")
        val artist = intent.getStringExtra("android.intent.extra.artist")
        val fromTitleArtist = listOfNotNull(artist, title).filter { it.isNotBlank() }.joinToString(" ")
        val q = intent.getStringExtra(SearchManager.QUERY)
        if (!q.isNullOrBlank()) return q
        if (fromTitleArtist.isNotBlank()) return fromTitleArtist

        val data = intent.data ?: return null
        for (p in QUERY_PARAMS) {
            val v = try { data.getQueryParameter(p) } catch (e: Exception) { null }
            if (!v.isNullOrBlank()) return v
        }
        val segs = data.pathSegments
        val host = data.host
        if (data.scheme == "tidal" && host == "search" && !segs.isNullOrEmpty()) return segs.joinToString(" ")
        if (!segs.isNullOrEmpty() && segs[0] == "search" && segs.size > 1) return segs.drop(1).joinToString(" ")
        return null
    }
}
