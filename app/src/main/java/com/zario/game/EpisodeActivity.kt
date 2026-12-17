package com.zario.game

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.GridLayout
import android.widget.LinearLayout
import android.widget.TextView
import android.graphics.Color

class EpisodeActivity : Activity() {
    private var sel = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_episodes)
    }

    override fun onResume() {
        super.onResume()
        build()
    }

    private fun build() {
        val save = SaveManager(this)
        val unlocked = save.unlocked
        val chars = Characters.available(unlocked)
        if (sel !in chars) sel = 0
        val btnChar = findViewById<Button>(R.id.btnChar)
        btnChar.text = "Personnage : ${Characters.names[sel]}  (toucher pour changer)"
        findViewById<TextView>(R.id.txtInfo).text = Characters.skills[sel]
        val charsGrid = findViewById<GridLayout>(R.id.charsGrid)
        charsGrid.removeAllViews()
        for (index in chars) {
            val card = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(16, 10, 16, 10)
                setBackgroundColor(if (index == sel) Color.parseColor("#F2C14E") else Color.parseColor("#F5DEAF"))
                layoutParams = GridLayout.LayoutParams().apply { setMargins(6, 6, 6, 6) }
                isClickable = true
                isFocusable = true
                setOnClickListener { sel = index; build() }
            }
            card.addView(TextView(this).apply {
                text = listOf("Z", "Y", "X", "P", "V", "N", "A", "S", "R")[index]
                textSize = 28f
                setTextColor(Color.parseColor(if (index == 3) "#B71C1C" else "#3B1F0A"))
                gravity = android.view.Gravity.CENTER
            })
            card.addView(TextView(this).apply {
                text = Characters.names[index]
                textSize = 12f
                setTextColor(Color.parseColor("#3B1F0A"))
                gravity = android.view.Gravity.CENTER
            })
            charsGrid.addView(card)
        }
        btnChar.setOnClickListener {
            sel = chars[(chars.indexOf(sel) + 1) % chars.size]
            build()
        }
        val grid = findViewById<GridLayout>(R.id.grid)
        grid.removeAllViews()
        for (ep in 1..20) {
            val b = Button(this)
            val st = save.stars(ep)
            b.text = if (ep <= unlocked) "$ep\n" + "★".repeat(st) + "☆".repeat(3 - st) else "$ep\n🔒"
            b.isEnabled = ep <= unlocked
            b.layoutParams = GridLayout.LayoutParams().apply {
                width = 0
                columnSpec = GridLayout.spec(GridLayout.UNDEFINED, 1f)
                setMargins(6, 6, 6, 6)
            }
            b.setOnClickListener {
                startActivity(Intent(this, GameActivity::class.java).putExtra("ep", ep).putExtra("char", sel))
            }
            grid.addView(b)
        }
    }
}
