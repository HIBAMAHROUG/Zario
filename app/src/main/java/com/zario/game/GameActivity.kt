package com.zario.game

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.FrameLayout
import android.widget.TextView

class GameActivity : Activity(), GameView.Listener {
    private lateinit var gv: GameView
    private lateinit var save: SaveManager
    private var glView: GameGLView? = null
    private var hasStarted = false
    private var ep = 1
    private var ch = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_game)
        hideSystemUi()
        ep = intent.getIntExtra("ep", 1)
        ch = intent.getIntExtra("char", 0)
        save = SaveManager(this)
        gv = GameView(this, ep, ch, this)
        val root = findViewById<FrameLayout>(R.id.root)
        if (ep == 1) {
            glView = GameGLView(this, ep).also { root.addView(it, 0) }
        }
        root.addView(gv, if (ep == 1) 1 else 0)
        show("Épisode $ep", Story.intro(ep), "Commencer", null, {
            hasStarted = true
            gv.paused = false
            gv.requestFocus()
            glView?.requestFocus()
            GameAudio.playMusic(this, ep)
        })
    }

    private fun show(
        title: String, msg: String, primary: String, secondary: String?,
        onP: () -> Unit, onS: (() -> Unit)? = null
    ) {
        val overlay = findViewById<View>(R.id.overlay)
        findViewById<TextView>(R.id.ovTitle).text = title
        findViewById<TextView>(R.id.ovMsg).text = msg
        findViewById<Button>(R.id.btnPrimary).apply {
            text = primary
            setOnClickListener { overlay.visibility = View.GONE; onP() }
        }
        findViewById<Button>(R.id.btnSecondary).apply {
            if (secondary == null) visibility = View.GONE else {
                visibility = View.VISIBLE; text = secondary
                setOnClickListener { overlay.visibility = View.GONE; onS?.invoke() }
            }
        }
        findViewById<Button>(R.id.btnMenu).setOnClickListener { finish() }
        overlay.visibility = View.VISIBLE
    }

    override fun onPauseRequest() = showPause()

    override fun onWorldUpdate(x: Float, y: Float, facing: Int, cameraX: Float) {
        glView?.setWorldState(x, y, facing, cameraX)
    }

    private fun showPause() {
        gv.paused = true
        show("Pause", "", "Reprendre", "Recommencer", { gv.paused = false }, { recreate() })
    }

    override fun onEnd(win: Boolean, coins: Int, stars: Int) {
        GameAudio.stopMusic()
        if (!win) {
            show("Perdu...", "Le Mauvais Empereur rit. Réessaie !", "Rejouer", null, { recreate() })
            return
        }
        save.finishEpisode(ep, stars, coins)
        val starTxt = "★".repeat(stars) + "☆".repeat(3 - stars)
        if (ep >= 20) {
            show("VICTOIRE ! $starTxt", "Le Mauvais Empereur est vaincu. La Princesse est sauvée, Zario est un héros de Zraoua !",
                "Menu", null, { finish() })
            return
        }
        val idx = Characters.unlockAt.indexOf(ep + 1)
        val unlock = if (idx >= 0) "\nNouveau personnage : ${Characters.names[idx]} !" else ""
        show("Épisode terminé ! $starTxt", "Pièces : $coins$unlock", "Épisode suivant", "Rejouer", {
            startActivity(Intent(this, GameActivity::class.java).putExtra("ep", ep + 1).putExtra("char", ch))
            finish()
        }, { recreate() })
    }

    override fun onPause() {
        super.onPause()
        glView?.onPause()
        gv.paused = true
        GameAudio.stopMusic()
    }

    override fun onResume() {
        super.onResume()
        glView?.onResume()
        if (hasStarted && findViewById<View>(R.id.overlay).visibility == View.GONE) {
            showPause()
        }
    }

    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (hasFocus) hideSystemUi()
    }

    @Suppress("DEPRECATION")
    private fun hideSystemUi() {
        window.decorView.systemUiVisibility = View.SYSTEM_UI_FLAG_FULLSCREEN or
            View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY or
            View.SYSTEM_UI_FLAG_LAYOUT_STABLE or View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN or
            View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
    }
}
