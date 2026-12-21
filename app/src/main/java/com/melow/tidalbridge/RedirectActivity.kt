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

class RedirectActivity : Activity() {

    companion object {
        private const val TAG = "TidalBridge"

        // Packages YT Music ReVanced à essayer dans l'ordre.
        // 1) celui demandé ; 2) le nom de package ReVanced par défaut.
        private val REVANCED_PACKAGES = listOf(
            "com.revanced.android.apps.youtube.music",
            "app.revanced.android.apps.youtube.music"
        )
        private val QUERY_PARAMS = listOf("q", "query", "search", "term")
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        try {
            handle(intent)
        } catch (t: Throwable) {
            Log.e(TAG, "Erreur dans RedirectActivity", t)
            IntentLog.add(this, "ERREUR: $t")
        } finally {
            finish()
        }
    }

    private fun handle(intent: Intent) {
        val query = extractQuery(intent)

        Log.d(TAG, "action=${intent.action} data=${intent.dataString} query=$query")
        intent.extras?.keySet()?.forEach { k ->
            @Suppress("DEPRECATION")
            Log.d(TAG, "extra $k = ${intent.extras?.get(k)}")
        }
        IntentLog.add(this, IntentLog.describe(intent, "requête extraite: ${query ?: "(aucune)"}"))

        if (query.isNullOrBlank()) {
            // Priorité 3 : probablement un simple ID de piste -> on affiche l'URI brute
            Toast.makeText(this, "Tidal bridge: ${intent.dataString ?: intent.action}", Toast.LENGTH_LONG).show()
            return
        }

        val uri = Uri.parse("https://music.youtube.com/search?q=" + Uri.encode(query))

        for (pkg in REVANCED_PACKAGES) {
            try {
                startActivity(Intent(Intent.ACTION_VIEW, uri).setPackage(pkg).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
                return
            } catch (e: ActivityNotFoundException) {
                Log.w(TAG, "Package introuvable: $pkg")
            }
        }
        // Fallback : sans setPackage
        try {
            startActivity(Intent(Intent.ACTION_VIEW, uri).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, "Aucune app pour ouvrir YouTube Music", Toast.LENGTH_LONG).show()
        }
    }

    private fun extractQuery(intent: Intent): String? {
        // Priorité 1 : extras de recherche média
        val title = intent.getStringExtra("android.intent.extra.title")
        val artist = intent.getStringExtra("android.intent.extra.artist")
        val fromTitleArtist = listOfNotNull(artist, title).filter { it.isNotBlank() }.joinToString(" ")
        val q = intent.getStringExtra(SearchManager.QUERY)
        if (!q.isNullOrBlank()) return q
        if (fromTitleArtist.isNotBlank()) return fromTitleArtist

        // Priorité 2 : paramètre de query dans l'URI
        val data = intent.data ?: return null
        for (p in QUERY_PARAMS) {
            val v = try { data.getQueryParameter(p) } catch (e: Exception) { null }
            if (!v.isNullOrBlank()) return v
        }
        // tidal://search/<texte> ou https://tidal.com/search/<texte>
        val segs = data.pathSegments
        val host = data.host
        if (data.scheme == "tidal" && host == "search" && !segs.isNullOrEmpty()) return segs.joinToString(" ")
        if (!segs.isNullOrEmpty() && segs[0] == "search" && segs.size > 1) return segs.drop(1).joinToString(" ")
        return null
    }
}
