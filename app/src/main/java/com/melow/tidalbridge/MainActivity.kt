package com.melow.tidalbridge

import android.app.Activity
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.graphics.Typeface
import android.os.Bundle
import android.util.TypedValue
import android.view.ViewGroup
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
            setPadding(pad, pad * 2, pad, pad)
        }

        root.addView(TextView(this).apply {
            text = "Plateforme émulée : " + getString(R.string.app_name) + "\n(" + packageName + ")"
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
        buttons.addView(copy)
        buttons.addView(clear)
        buttons.addView(refreshBtn)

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
        refresh()
    }

    private fun refresh() {
        val entries = IntentLog.all(this)
        logView.text = if (entries.isEmpty()) "Aucun intent reçu pour l'instant."
        else entries.joinToString("\n\n----------------\n\n")
    }
}
