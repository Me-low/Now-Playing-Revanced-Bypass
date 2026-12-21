package com.melow.tidalbridge

import android.content.Context

object Settings {
    const val MODE_RESOLVE = 0   // résout l'ID du 1er résultat puis ouvre music.youtube.com/watch?v=ID
    const val MODE_NATIVE = 1    // envoie MEDIA_PLAY_FROM_SEARCH directement à l'app
    const val MODE_SEARCH = 2    // ouvre la page de recherche (ancien comportement)

    private const val PREFS = "tidal_bridge_settings"

    fun mode(c: Context): Int = c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getInt("mode", MODE_RESOLVE)
    fun setMode(c: Context, m: Int) {
        c.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putInt("mode", m).apply()
    }
}
