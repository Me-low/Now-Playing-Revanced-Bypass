package com.melow.tidalbridge

import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageInstaller
import org.json.JSONObject
import java.io.File
import java.net.HttpURLConnection
import java.net.URL

/**
 * Mise à jour auto depuis les GitHub Releases (tags "build-N", N = numéro de run = versionCode).
 * Nécessite que le dépôt soit public (API non authentifiée).
 */
object Updater {
    const val REPO = "Me-low/Now-Playing-Revanced-Bypass"
    const val ACTION_RESULT = "com.melow.tidalbridge.INSTALL_RESULT"
    private const val PREFS = "tidal_bridge_update"
    private const val MIN_INTERVAL_MS = 6 * 60 * 60 * 1000L

    /** Lance la vérification dans un thread. [report] est appelé (hors UI) avec le résultat. */
    fun checkAsync(ctx: Context, force: Boolean, report: (String) -> Unit = {}) {
        val app = ctx.applicationContext
        Thread {
            val msg = try { run(app, force) } catch (t: Throwable) { "MAJ: erreur $t" }
            if (force || !msg.startsWith("MAJ: vérifiée") && !msg.startsWith("MAJ: à jour")) {
                IntentLog.add(app, "[MAJ] $msg")
            }
            report(msg)
        }.start()
    }

    private fun currentBuild(ctx: Context): Long =
        ctx.packageManager.getPackageInfo(ctx.packageName, 0).longVersionCode

    private fun run(ctx: Context, force: Boolean): String {
        val prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
        val now = System.currentTimeMillis()
        if (!force && now - prefs.getLong("last", 0L) < MIN_INTERVAL_MS) return "MAJ: vérifiée récemment"
        prefs.edit().putLong("last", now).apply()

        val json = JSONObject(httpGet("https://api.github.com/repos/$REPO/releases/latest"))
        val tag = json.getString("tag_name")
        val latest = tag.substringAfter("build-", "").toLongOrNull() ?: return "MAJ: tag inconnu ($tag)"
        val current = currentBuild(ctx)
        if (latest <= current) return "MAJ: à jour (build $current)"

        if (!ctx.packageManager.canRequestPackageInstalls()) {
            return "MAJ: build $latest disponible, mais l'autorisation « Installer des applications inconnues » manque pour cette app"
        }

        val wanted = "NowPlayingBypass-${BuildConfig.PLATFORM}.apk"
        val assets = json.getJSONArray("assets")
        var url: String? = null
        for (i in 0 until assets.length()) {
            val a = assets.getJSONObject(i)
            if (a.getString("name") == wanted) url = a.getString("browser_download_url")
        }
        if (url == null) return "MAJ: $wanted introuvable dans la release $tag"

        val file = File(ctx.cacheDir, "update.apk")
        download(url, file)
        install(ctx, file)
        return "MAJ: build $current -> $latest, installation lancée"
    }

    private fun httpGet(u: String): String {
        val c = URL(u).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 8000
            c.readTimeout = 8000
            c.setRequestProperty("Accept", "application/vnd.github+json")
            c.setRequestProperty("User-Agent", "TidalBridge-Updater")
            if (c.responseCode != 200) throw RuntimeException("HTTP ${c.responseCode} (dépôt privé ?)")
            return c.inputStream.bufferedReader().use { it.readText() }
        } finally { c.disconnect() }
    }

    private fun download(u: String, dest: File) {
        val c = URL(u).openConnection() as HttpURLConnection
        try {
            c.connectTimeout = 10000
            c.readTimeout = 30000
            c.instanceFollowRedirects = true
            c.setRequestProperty("User-Agent", "TidalBridge-Updater")
            if (c.responseCode != 200) throw RuntimeException("Téléchargement HTTP ${c.responseCode}")
            c.inputStream.use { inp -> dest.outputStream().use { inp.copyTo(it) } }
        } finally { c.disconnect() }
    }

    private fun install(ctx: Context, file: File) {
        val installer = ctx.packageManager.packageInstaller
        val params = PackageInstaller.SessionParams(PackageInstaller.SessionParams.MODE_FULL_INSTALL)
        // Android 12+ : mise à jour sans confirmation si l'app a installé la version précédente elle-même
        params.setRequireUserAction(PackageInstaller.SessionParams.USER_ACTION_NOT_REQUIRED)
        val id = installer.createSession(params)
        installer.openSession(id).use { s ->
            file.inputStream().use { inp ->
                s.openWrite("update.apk", 0, file.length()).use { out ->
                    inp.copyTo(out)
                    s.fsync(out)
                }
            }
            val i = Intent(ctx, InstallReceiver::class.java).setAction(ACTION_RESULT)
            val pending = PendingIntent.getBroadcast(
                ctx, id, i, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
            )
            s.commit(pending.intentSender)
        }
    }
}
