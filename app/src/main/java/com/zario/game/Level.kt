package com.zario.game

import java.util.Random

class Spawn(val col: Int, val row: Int, val kind: Int)

class Level(
    val ep: Int, val cols: Int, val grid: Array<CharArray>,
    val spawns: List<Spawn>, val bossKind: Int, val arenaStart: Int
) {
    val rows = grid.size
    /** 0 Matmata, 1 désert, 2 lac de sel, 3 forteresse */
    val theme get() = (ep - 1) / 5
    val flagCol get() = cols - 3

    fun at(c: Int, r: Int): Char = when {
        c < 0 || c >= cols -> if (r in 0 until rows) '#' else ' '
        r < 0 || r >= rows -> ' '
        else -> grid[r][c]
    }
    fun solid(c: Int, r: Int): Boolean { val t = at(c, r); return t == '#' || t == 'B' || t == 'P' }
    fun set(c: Int, r: Int, ch: Char) { if (c in 0 until cols && r in 0 until rows) grid[r][c] = ch }

    companion object {
        /** # sol, B brique, P plateforme, ^ pics, c pièce */
        fun generate(ep: Int): Level {
            val rnd = Random(ep * 7919L)
            val rows = 12
            val bossKind = when (ep) { 5 -> 10; 10, 15 -> 11; 20 -> 12; else -> 0 }
            val body = 90 + ep * 6
            val arena = if (bossKind > 0) 22 else 6
            val cols = body + arena
            val g = Array(rows) { CharArray(cols) { ' ' } }
            for (c in 0 until cols) { g[10][c] = '#'; g[11][c] = '#' }
            val spawns = ArrayList<Spawn>()
            val gapExtra = 1 + ep / 10
            fun enemyKind(): Int {
                val o = mutableListOf(0, 1)
                if (ep >= 11) o.add(3)
                if (ep >= 16) o.add(2)
                return o[rnd.nextInt(o.size)]
            }
            var x = 10
            while (x < body) {
                when (rnd.nextInt(7)) {
                    0 -> { // gouffre
                        val w = 2 + rnd.nextInt(gapExtra)
                        for (i in 0 until w) if (x + i < body) { g[10][x + i] = ' '; g[11][x + i] = ' ' }
                        for (i in 0 until w) g[7][x + i] = 'c'
                        x += w + 3
                    }
                    1 -> { g[9][x] = '^'; x += 4 }
                    2 -> { // plateforme flottante
                        val len = 3 + rnd.nextInt(3)
                        for (i in 0 until len) { g[7][x + i] = 'P'; g[6][x + i] = 'c' }
                        x += len + 3
                    }
                    3, 4 -> { spawns.add(Spawn(x, 9, enemyKind())); x += 5 }
                    5 -> { // escalier de briques
                        for (i in 0 until 3) for (j in 0..i) g[9 - j][x + i] = 'B'
                        x += 6
                    }
                    else -> { for (i in 0 until 3) g[9][x + i] = 'c'; x += 5 }
                }
            }
            return Level(ep, cols, g, spawns, bossKind, body)
        }
    }
}
