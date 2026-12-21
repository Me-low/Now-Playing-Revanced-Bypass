package com.melow.tidalbridge

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Typeface
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Bundle
import android.provider.Settings as AndroidSettings
import android.util.TypedValue
import android.view.ViewGroup
import android.view.WindowInsets
import android.widget.Button
import android.widget.LinearLayout
import android.widget.RadioButton
import android.widget.RadioGroup
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast

class MainActivity : Activity() {

    private lateinit var logView: TextView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        val pad = (16 * resources.displayMetrics.density).toInt()
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(pad, pad, pad, pad)
            // Android 15+ dessine sous les barres système : on décale le contenu des marges système.
            setOnApplyWindowInsetsListener { v, insets ->
                val l: Int; val t: Int; val r: Int; val b: Int
                if (Build.VERSION.SDK_INT >= 30) {
                    val i = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.displayCutout())
                    l = i.left; t = i.top; r = i.right; b = i.bottom
                } else {
                    @Suppress("DEPRECATION")
                    run {
                        l = insets.systemWindowInsetLeft; t = insets.systemWindowInsetTop
                        r = insets.systemWindowInsetRight; b = insets.systemWindowInsetBottom
                    }
                }
                v.setPadding(pad + l, pad + t, pad + r, pad + b)
                insets
            }
        }

        root.addView(TextView(this).apply {
            text = "Plateforme émulée : " + getString(R.string.app_name) + "\n(" + packageName + ")  build " +
                packageManager.getPackageInfo(packageName, 0).longVersionCode
        })

        val group = RadioGroup(this).apply { orientation = RadioGroup.VERTICAL }
        listOf(
            "Ouvrir le 1er résultat (ID vidéo)",
            "Lecture native (MEDIA_PLAY_FROM_SEARCH)",
            "Page de recherche"
        ).forEachIndexed { i, label ->
            group.addView(RadioButton(this).apply { text = label; id = 100 + i })
        }
        group.check(100 + Settings.mode(this))
        group.setOnCheckedChangeListener { _, id -> Settings.setMode(this, id - 100) }
        root.addView(group, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)

        val buttons = LinearLayout(this).apply { orientation = LinearLayout.HORIZONTAL }
        val copy = Button(this).apply {
            text = "Copier"
            setOnClickListener {
                val cm = getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                cm.setPrimaryClip(ClipData.newPlainText("TidalBridge", logView.text))
                Toast.makeText(this@MainActivity, "Copié", Toast.LENGTH_SHORT).show()
            }
        }
        val clear = Button(this).apply {
            text = "Vider"
            setOnClickListener { IntentLog.clear(this@MainActivity); refresh() }
        }
        val refreshBtn = Button(this).apply {
            text = "Rafraîchir"
            setOnClickListener { refresh() }
        }
        val update = Button(this).apply {
            text = "Mettre à jour"
            setOnClickListener {
                if (!packageManager.canRequestPackageInstalls()) {
                    Toast.makeText(this@MainActivity, "Autorise « Installer des applications inconnues » pour cette app", Toast.LENGTH_LONG).show()
                    startActivity(Intent(AndroidSettings.ACTION_MANAGE_UNKNOWN_APP_SOURCES, Uri.parse("package:$packageName")))
                } else {
                    Updater.checkAsync(this@MainActivity, true) { msg ->
                        runOnUiThread { Toast.makeText(this@MainActivity, msg, Toast.LENGTH_LONG).show(); refresh() }
                    }
                }
            }
        }
        buttons.addView(copy)
        buttons.addView(clear)
        buttons.addView(refreshBtn)
        buttons.addView(update)

        logView = TextView(this).apply {
            typeface = Typeface.MONOSPACE
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            setTextIsSelectable(true)
        }
        val scroll = ScrollView(this).apply { addView(logView) }

        root.addView(buttons, ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT)
        root.addView(scroll, ViewGroup.LayoutParams.MATCH_PARENT, 0)
        (scroll.layoutParams as LinearLayout.LayoutParams).weight = 1f

        setContentView(root)
    }

    override fun onResume() {
        super.onResume()
        Updater.checkAsync(this, false)
        refresh()
    }

    private fun refresh() {
        val entries = IntentLog.all(this)
        logView.text = if (entries.isEmpty()) "Aucun intent reçu pour l'instant."
        else entries.joinToString("\n\n----------------\n\n")
    }
}
