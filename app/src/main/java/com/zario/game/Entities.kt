package com.zario.game

/** kind: 0 scorpion, 1 serpent, 2 soldat de l'Empereur, 3 chauve-souris,
 *  10 Scorpion Géant (boss), 11 Sorcière du Sel (boss), 12 Mauvais Empereur (boss) */
class Enemy(x: Float, y: Float, w: Float, h: Float, val kind: Int) : Body(x, y, w, h) {
    var dir = -1
    var alive = true
    var hp = 1
    var maxHp = 1
    val originX = x
    val baseY = y
    var hurtT = 0f
    var jumpT = 2f
    var shootT = 2f
    val isBoss get() = kind >= 10

    companion object {
        fun make(col: Int, row: Int, kind: Int): Enemy =
            if (kind == 3) Enemy(col.toFloat(), 6f, 0.8f, 0.6f, 3)
            else Enemy(col.toFloat(), row + 1f - 0.75f, 0.9f, 0.75f, kind)

        fun boss(col: Float, kind: Int, hp: Int): Enemy =
            Enemy(col, 8f, 2f, 2f, kind).also { it.hp = hp; it.maxHp = hp }
    }
}

class Proj(var x: Float, var y: Float, val vx: Float, val friendly: Boolean, val salt: Boolean = false) {
    var life = 2.5f
}
