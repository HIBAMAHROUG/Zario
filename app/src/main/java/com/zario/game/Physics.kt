package com.zario.game

import kotlin.math.floor

open class Body(var x: Float, var y: Float, var w: Float, var h: Float) {
    var vx = 0f
    var vy = 0f
    var onGround = false
    var hitWall = false
}

object Physics {
    fun move(b: Body, dt: Float, lv: Level) {
        // axe X
        b.x += b.vx * dt
        b.hitWall = false
        var hit = false
        val dx = b.vx
        var r0 = floor(b.y).toInt(); var r1 = floor(b.y + b.h - 0.001f).toInt()
        var c0 = floor(b.x).toInt(); var c1 = floor(b.x + b.w - 0.001f).toInt()
        for (r in r0..r1) for (c in c0..c1) {
            if (lv.solid(c, r)) {
                if (dx > 0) b.x = c - b.w else if (dx < 0) b.x = c + 1f
                hit = true
            }
        }
        if (hit) { b.vx = 0f; b.hitWall = true }
        // axe Y
        b.y += b.vy * dt
        b.onGround = false
        hit = false
        val dy = b.vy
        r0 = floor(b.y).toInt(); r1 = floor(b.y + b.h - 0.001f).toInt()
        c0 = floor(b.x).toInt(); c1 = floor(b.x + b.w - 0.001f).toInt()
        for (r in r0..r1) for (c in c0..c1) {
            if (lv.solid(c, r)) {
                if (dy > 0) { b.y = r - b.h; b.onGround = true } else if (dy < 0) b.y = r + 1f
                hit = true
            }
        }
        if (hit) b.vy = 0f
    }
}
