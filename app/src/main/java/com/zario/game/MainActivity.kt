package com.zario.game

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.Toast

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)
        Toast.makeText(this, "تم تطويره بواسطة إدريس", Toast.LENGTH_SHORT).show()
        findViewById<Button>(R.id.btnPlay).setOnClickListener {
            startActivity(Intent(this, EpisodeActivity::class.java))
        }
        findViewById<Button>(R.id.btnReset).setOnClickListener {
            SaveManager(this).reset()
            Toast.makeText(this, "Progression réinitialisée", Toast.LENGTH_SHORT).show()
        }
        findViewById<Button>(R.id.btnQuit).setOnClickListener { finish() }
    }
}
