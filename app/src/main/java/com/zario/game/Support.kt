package com.zario.game

import android.content.Context
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.ToneGenerator
import kotlin.math.min

object Characters {
    val names = listOf(
        "Zario", "Yazir", "X", "Le Boxeur", "La Vache",
        "Nahla", "Amine", "Samira", "Rayan"
    )
    val unlockAt = listOf(1, 3, 6, 9, 12, 14, 16, 18, 20)
    val actionLabel = listOf(
        "Pierre", "Bond", "Dash", "Poing", "Solide",
        "Flamme", "Bouclier", "Marteau", "Éclair"
    )
    val skills = listOf(
        "Zario : lance des pierres",
        "Yazir : double saut + super bond",
        "X (masque bleu) : rapide + dash invincible",
        "Le Boxeur : poing qui tue et brise les briques",
        "La Vache : solidification (invincible 2 s, bloque les tirs)",
        "Nahla : tire des flammes rapides",
        "Amine : bouclier temporel contre les ennemis",
        "Samira : marteau puissant qui brise les blocs",
        "Rayan : éclair avant rapide et très mobile"
    )
    fun available(unlocked: Int) = names.indices.filter { unlocked >= unlockAt[it] }
}

object Story {
    private val lines = listOf(
        "Matmata, village sous la terre. Les soldats du Mauvais Empereur ont enlevé la Princesse. Zario part à sa recherche.",
        "Les collines d'ocre cachent des scorpions. Avance avec prudence.",
        "Yazir, le frère de Zario, te rejoint ! Il saute plus haut et peut faire un double saut.",
        "Les maisons troglodytes forment un labyrinthe. Cherche les pièces d'or.",
        "BOSS : le Scorpion Géant garde la sortie de Matmata.",
        "X, le mystérieux masque bleu au visage caché, se joint à l'aventure.",
        "Le désert de Zraoua brûle sous le soleil. Les gouffres sont plus larges.",
        "Des dunes à perte de vue... et des serpents.",
        "Le Boxeur rejoint l'équipe : son poing brise les briques !",
        "BOSS : la Sorcière du Sel ! Si elle te touche, tu deviens statue de sel.",
        "Les lacs de sel scintillent. Attention aux chauves-souris des grottes.",
        "La Vache aux pouvoirs de solidification arrive. Transforme-toi en pierre pour te protéger !",
        "Le sel brûle les yeux. Garde ton sang-froid.",
        "Les grottes de sel résonnent des tambours de l'Empereur.",
        "BOSS : la Sorcière du Sel revient, plus puissante !",
        "La forteresse de l'Empereur se dresse devant toi.",
        "Les soldats de l'ombre patrouillent partout.",
        "Les pièges se multiplient. La Princesse est proche.",
        "Dernière ligne droite avant la salle du trône.",
        "BOSS FINAL : le Mauvais Empereur ! Sauve la Princesse !"
    )
    fun intro(ep: Int) = lines[(ep - 1).coerceIn(0, 19)]
}

class SaveManager(ctx: Context) {
    private val sp = ctx.getSharedPreferences("zario", Context.MODE_PRIVATE)
    var unlocked: Int
        get() = sp.getInt("unlocked", 1)
        set(v) { sp.edit().putInt("unlocked", v).apply() }
    var coins: Int
        get() = sp.getInt("coins", 0)
        set(v) { sp.edit().putInt("coins", v).apply() }
    fun stars(ep: Int) = sp.getInt("stars_$ep", 0)
    fun finishEpisode(ep: Int, stars: Int, gained: Int) {
        if (stars > stars(ep)) sp.edit().putInt("stars_$ep", stars).apply()
        if (ep + 1 > unlocked) unlocked = min(20, ep + 1)
        coins += gained
    }
    fun reset() { sp.edit().clear().apply() }
}

/** Effets simples (ToneGenerator) + musique optionnelle depuis res/raw. */
object GameAudio {
    private var tone: ToneGenerator? = null
    private var music: MediaPlayer? = null
    var enabled = true

    fun beep(kind: Int) {
        if (!enabled) return
        try {
            if (tone == null) tone = ToneGenerator(AudioManager.STREAM_MUSIC, 50)
            val t = when (kind) {
                0 -> ToneGenerator.TONE_DTMF_5
                1 -> ToneGenerator.TONE_DTMF_9
                else -> ToneGenerator.TONE_DTMF_0
            }
            tone?.startTone(t, 70)
        } catch (_: Exception) { }
    }

    /** Mets music_theme_1 ... music_theme_4 (.mp3/.ogg) dans res/raw pour la musique amazighe. */
    fun playMusic(ctx: Context, episode: Int) {
        stopMusic()
        if (!enabled) return
        val theme = (episode - 1) / 5 + 1
        val id = ctx.resources.getIdentifier("music_theme_$theme", "raw", ctx.packageName)
        if (id == 0) return
        try {
            music = MediaPlayer.create(ctx, id)?.apply { isLooping = true; start() }
        } catch (_: Exception) { }
    }

    fun stopMusic() {
        try { music?.stop(); music?.release() } catch (_: Exception) { }
        music = null
    }
}
