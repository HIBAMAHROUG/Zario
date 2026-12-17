package com.zario.game

import android.content.Context
import android.graphics.*
import android.view.KeyEvent
import android.view.MotionEvent
import android.view.SurfaceHolder
import android.view.SurfaceView
import kotlin.math.*

class GameView(
    ctx: Context, private val episode: Int, private val charKind: Int,
    private val listener: Listener
) : SurfaceView(ctx), SurfaceHolder.Callback, Runnable {

    interface Listener {
        fun onPauseRequest()
        fun onEnd(win: Boolean, coins: Int, stars: Int)
        fun onWorldUpdate(x: Float, y: Float, facing: Int, cameraX: Float)
    }

    companion object {
        const val STEP = 1f / 60f
        const val GRAVITY = 40f
        const val JUMP = 16f
    }

    // ---- état du jeu ----
    private val level = Level.generate(episode)
    private val p = Body(2f, 10f - 0.95f, 0.7f, 0.95f)
    private val enemies = ArrayList<Enemy>()
    private val shots = ArrayList<Proj>()
    private var boss: Enemy? = null
    private var bossDead = false
    private var thread: Thread? = null
    @Volatile private var running = false
    @Volatile var paused = true
    @Volatile private var ended = false

    private var tile = 40f
    private var camX = 0f
    private var time = 0f
    private var facing = 1
    private var jumpsLeft = 0
    private var boost = false
    private var lives = 3
    private var coins = 0
    private var invuln = 0f
    private var saltT = 0f
    private var solidT = 0f
    private var dashT = 0f
    private var punchT = 0f
    private var cd = 0f
    private var safeX = 2f
    private var safeY = 10f - 0.95f

    // ---- entrées ----
    @Volatile private var leftH = false
    @Volatile private var rightH = false
    @Volatile private var jumpH = false
    @Volatile private var jumpE = false
    @Volatile private var actionH = false
    @Volatile private var actionE = false

    // ---- dessin ----
    private val pt = Paint(Paint.ANTI_ALIAS_FLAG)
    private val path = Path()
    private val rf = RectF()
    private var skyShader: Shader? = null
    private val skyTop = arrayOf("#F5D08A", "#7A3E6B", "#9FD3E8", "#1B1030")
    private val skyBot = arrayOf("#FBE9B7", "#F0A06A", "#E6F4F8", "#5A2A3A")
    private val hill1 = arrayOf("#D9A25B", "#B8553A", "#E8F1F5", "#4A2A55")
    private val hill2 = arrayOf("#C08040", "#8E3B2E", "#C9DDE6", "#331F42")
    private val groundC = arrayOf("#B5733A", "#9C4A2F", "#E4ECEF", "#5A3A4A")
    private val topC = arrayOf("#D9A25B", "#D08A4A", "#FFFFFF", "#8A3A3A")
    private val pants = arrayOf(
        "#E8E0C8", "#7A3B1E", "#12306B", "#B01E1E", "#FFFFFF",
        "#4A148C", "#263238", "#00695C", "#FFB300"
    )
    private val tunic = arrayOf(
        "#F5F0E0", "#C0522D", "#0D2A5C", "#C68642", "#FFFFFF",
        "#7B1FA2", "#37474F", "#00897B", "#F9A825"
    )
    private val skin = "#C68642"

    init {
        holder.addCallback(this)
        if (episode == 1) {
            setZOrderMediaOverlay(true)
            holder.setFormat(PixelFormat.TRANSLUCENT)
        }
        isFocusable = true
        isFocusableInTouchMode = true
        requestFocus()
        for (s in level.spawns) enemies.add(Enemy.make(s.col, s.row, s.kind))
        if (level.bossKind > 0) {
            val b = Enemy.boss(level.cols - 8f, level.bossKind, 4 + episode / 5)
            boss = b; enemies.add(b)
        }
    }

    private fun clr(s: String) = Color.parseColor(s)

    // ================= cycle de vie =================
    override fun surfaceCreated(h: SurfaceHolder) {
        running = true
        thread = Thread(this).also { it.start() }
    }

    override fun surfaceChanged(h: SurfaceHolder, f: Int, w: Int, hh: Int) {
        tile = hh / 12f
        val th = level.theme
        skyShader = LinearGradient(0f, 0f, 0f, hh.toFloat(), clr(skyTop[th]), clr(skyBot[th]), Shader.TileMode.CLAMP)
    }

    override fun surfaceDestroyed(h: SurfaceHolder) {
        running = false
        try { thread?.join() } catch (_: InterruptedException) { }
    }

    override fun run() {
        var last = System.nanoTime()
        var acc = 0f
        while (running) {
            val now = System.nanoTime()
            acc += min((now - last) / 1e9f, 0.1f)
            last = now
            while (acc >= STEP) {
                if (!paused && !ended) update(STEP)
                acc -= STEP
            }
            val cv = try { holder.lockCanvas() } catch (_: Exception) { null }
            if (cv != null) {
                try { draw(cv) } finally { holder.unlockCanvasAndPost(cv) }
            }
            try { Thread.sleep(2) } catch (_: InterruptedException) { }
        }
    }

    // ================= entrées tactiles =================
    override fun onKeyDown(keyCode: Int, event: KeyEvent?): Boolean {
        when (keyCode) {
            KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_A -> leftH = true
            KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_D -> rightH = true
            KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_W, KeyEvent.KEYCODE_SPACE -> {
                if (!jumpH) jumpE = true
                jumpH = true
            }
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_X, KeyEvent.KEYCODE_ENTER -> {
                if (!actionH) actionE = true
                actionH = true
            }
            KeyEvent.KEYCODE_P, KeyEvent.KEYCODE_ESCAPE -> {
                listener.onPauseRequest()
                return true
            }
            else -> return super.onKeyDown(keyCode, event)
        }
        return true
    }

    override fun onKeyUp(keyCode: Int, event: KeyEvent?): Boolean {
        when (keyCode) {
            KeyEvent.KEYCODE_DPAD_LEFT, KeyEvent.KEYCODE_A -> leftH = false
            KeyEvent.KEYCODE_DPAD_RIGHT, KeyEvent.KEYCODE_D -> rightH = false
            KeyEvent.KEYCODE_DPAD_UP, KeyEvent.KEYCODE_W, KeyEvent.KEYCODE_SPACE -> jumpH = false
            KeyEvent.KEYCODE_DPAD_CENTER, KeyEvent.KEYCODE_X, KeyEvent.KEYCODE_ENTER -> actionH = false
            else -> return super.onKeyUp(keyCode, event)
        }
        return true
    }

    override fun onTouchEvent(e: MotionEvent): Boolean {
        val r = height * 0.13f
        val cy = height - r * 1.3f
        val w = width.toFloat()
        val act = e.actionMasked
        if (act == MotionEvent.ACTION_DOWN && hypot(e.x - (w - r * 0.7f), e.y - r * 0.7f) < r * 0.7f) {
            listener.onPauseRequest(); return true
        }
        var l = false; var rt = false; var j = false; var a = false
        if (act != MotionEvent.ACTION_UP && act != MotionEvent.ACTION_CANCEL) {
            for (i in 0 until e.pointerCount) {
                if (act == MotionEvent.ACTION_POINTER_UP && i == e.actionIndex) continue
                val x = e.getX(i); val y = e.getY(i)
                if (hypot(x - r * 1.4f, y - cy) < r * 1.3f) l = true
                if (hypot(x - r * 3.8f, y - cy) < r * 1.3f) rt = true
                if (hypot(x - (w - r * 1.4f), y - cy) < r * 1.3f) j = true
                if (hypot(x - (w - r * 3.8f), y - cy) < r * 1.3f) a = true
            }
        }
        leftH = l; rightH = rt
        if (j && !jumpH) jumpE = true
        jumpH = j
        if (a && !actionH) actionE = true
        actionH = a
        return true
    }

    // ================= logique =================
    private fun update(dt: Float) {
        time += dt
        if (invuln > 0) invuln -= dt
        if (saltT > 0) saltT -= dt
        if (solidT > 0) solidT -= dt
        if (dashT > 0) dashT -= dt
        if (punchT > 0) punchT -= dt
        if (cd > 0) cd -= dt
        val frozen = saltT > 0 || solidT > 0

        var dir = 0
        if (leftH) dir--
        if (rightH) dir++
        val speed = if (charKind == 2) 7.5f else 6f
        if (dashT > 0) {
            p.vx = facing * 16f; p.vy = 0f
        } else {
            p.vx = if (frozen) 0f else dir * speed
            if (dir != 0 && !frozen) facing = dir
            p.vy = min(p.vy + GRAVITY * dt, 25f)
        }

        if (jumpE) {
            jumpE = false
            if (!frozen && dashT <= 0) {
                val jv = JUMP * (if (charKind == 1) 1.12f else 1f)
                if (p.onGround) {
                    p.vy = -jv; jumpsLeft = if (charKind == 1) 1 else 0; GameAudio.beep(0)
                } else if (jumpsLeft > 0) {
                    p.vy = -jv; jumpsLeft--; GameAudio.beep(0)
                }
            }
        }
        if (boost && p.vy >= 0) boost = false
        if (!jumpH && p.vy < -6f && dashT <= 0 && !boost) p.vy = -6f

        if (actionE) {
            actionE = false
            if (!frozen && cd <= 0) doAction()
        }

        Physics.move(p, dt, level)
        if (p.onGround) {
            jumpsLeft = if (charKind == 1) 1 else 0
            val fx = floor(p.x).toInt(); val fx2 = floor(p.x + p.w).toInt()
            val fy = floor(p.y + p.h + 0.1f).toInt()
            if (level.solid(fx - 1, fy) && level.solid(fx, fy) && level.solid(fx2, fy) && level.solid(fx2 + 1, fy)) {
                safeX = p.x; safeY = p.y
            }
        }

        // pics
        val mc = floor(p.x + p.w / 2).toInt(); val mr = floor(p.y + p.h - 0.2f).toInt()
        if (level.at(mc, mr) == '^') { hurt(false); p.vy = -10f }

        // pièces
        for (cc in floor(p.x).toInt()..floor(p.x + p.w).toInt())
            for (rr in floor(p.y).toInt()..floor(p.y + p.h).toInt())
                if (level.at(cc, rr) == 'c') { level.set(cc, rr, ' '); coins++; GameAudio.beep(1) }

        // chute dans un gouffre
        if (p.y > 14f) {
            lives--; GameAudio.beep(2)
            if (lives <= 0) { finish(false); return }
            p.x = safeX; p.y = safeY; p.vx = 0f; p.vy = 0f; invuln = 2f
        }

        // ennemis
        for (e in enemies) {
            if (!e.alive) continue
            if (e.hurtT > 0) e.hurtT -= dt
            updateEnemy(e, dt)
            if (overlap(p, e)) {
                if (dashT > 0) damage(e, 1)
                else if (p.vy > 0.5f && p.y + p.h - e.y < 0.7f && saltT <= 0f) {
                    damage(e, 1); p.vy = -11f; GameAudio.beep(1)
                } else hurt(e.kind == 11)
            }
            if (!running) return
        }
        enemies.removeAll { !it.alive }

        // projectiles
        val it = shots.iterator()
        while (it.hasNext()) {
            val s = it.next()
            s.x += s.vx * dt; s.life -= dt
            if (s.life <= 0f || level.solid(floor(s.x).toInt(), floor(s.y).toInt())) { it.remove(); continue }
            if (s.friendly) {
                for (e in enemies) if (e.alive && s.x > e.x && s.x < e.x + e.w && s.y > e.y && s.y < e.y + e.h) {
                    damage(e, 1); s.life = 0f; break
                }
            } else if (s.x > p.x && s.x < p.x + p.w && s.y > p.y && s.y < p.y + p.h) {
                if (solidT <= 0f) hurt(s.salt)
                s.life = 0f
            }
        }

        // drapeau d'arrivée
        if (p.x + p.w > level.flagCol && (level.bossKind == 0 || bossDead)) finish(true)

        val viewW = width / tile
        camX = (p.x - viewW * 0.35f).coerceIn(0f, max(0f, level.cols - viewW))
        listener.onWorldUpdate(p.x, p.y, facing, camX)
    }

    private fun overlap(a: Body, b: Body) =
        a.x < b.x + b.w && a.x + a.w > b.x && a.y < b.y + b.h && a.y + a.h > b.y

    private fun doAction() {
        when (charKind) {
            0 -> { shots.add(Proj(p.x + p.w / 2 + facing * 0.4f, p.y + 0.4f, facing * 12f, true)); cd = 0.45f }
            1 -> { p.vy = -JUMP * 1.5f; boost = true; jumpsLeft = 0; cd = 1.2f }
            2 -> { dashT = 0.2f; invuln = max(invuln, 0.35f); cd = 1f }
            3 -> { punchT = 0.18f; cd = 0.45f; punch() }
            4 -> { solidT = 2f; cd = 3.5f }
            5 -> { shots.add(Proj(p.x + p.w / 2 + facing * 0.4f, p.y + 0.45f, facing * 14f, true)); cd = 0.28f }
            6 -> { solidT = 1.8f; invuln = max(invuln, 1.8f); cd = 3f }
            7 -> { punchT = 0.28f; cd = 0.7f; punch(); punch() }
            8 -> { dashT = 0.32f; invuln = max(invuln, 0.5f); cd = 0.75f }
        }
    }

    private fun punch() {
        val x0 = if (facing > 0) p.x + p.w else p.x - 1.5f
        val x1 = x0 + 1.5f; val y0 = p.y - 0.2f; val y1 = p.y + p.h
        for (e in enemies) if (e.alive && e.x < x1 && e.x + e.w > x0 && e.y < y1 && e.y + e.h > y0) damage(e, 1)
        for (c in floor(x0).toInt()..floor(x1).toInt())
            for (r in floor(y0).toInt()..floor(y1).toInt())
                if (level.at(c, r) == 'B') level.set(c, r, ' ')
    }

    private fun damage(e: Enemy, n: Int) {
        if (e.hurtT > 0f) return
        e.hp -= n
        if (e.isBoss) e.hurtT = 0.9f
        if (e.hp <= 0) {
            e.alive = false
            coins += if (e.isBoss) 50 else 2
            if (e.isBoss) bossDead = true
        }
    }

    private fun hurt(salt: Boolean) {
        if (invuln > 0f || solidT > 0f || ended) return
        lives--; GameAudio.beep(2)
        if (lives <= 0) { finish(false); return }
        invuln = 2.2f
        if (salt) { saltT = 1.3f } else { p.vy = -9f }
    }

    private fun updateEnemy(e: Enemy, dt: Float) {
        when {
            e.kind == 3 -> {
                e.x += e.dir * 2.2f * dt
                e.y = e.baseY + sin(time * 3f + e.originX) * 1.2f
                if (abs(e.x - e.originX) > 4f) e.dir = -e.dir
            }
            e.isBoss -> bossAi(e, dt)
            else -> walk(e, dt, if (e.kind == 2) 2.2f else 1.6f)
        }
    }

    private fun walk(e: Enemy, dt: Float, sp: Float) {
        e.vx = e.dir * sp
        e.vy = min(e.vy + GRAVITY * dt, 25f)
        Physics.move(e, dt, level)
        if (e.hitWall) e.dir = -e.dir
        if (e.onGround) {
            val ahead = floor(if (e.dir > 0) e.x + e.w + 0.1f else e.x - 0.1f).toInt()
            if (!level.solid(ahead, floor(e.y + e.h + 0.1f).toInt())) e.dir = -e.dir
        }
        if (e.y > 14f) e.alive = false
    }

    private fun bossAi(e: Enemy, dt: Float) {
        e.vy = min(e.vy + GRAVITY * dt, 25f)
        if (p.x < level.arenaStart - 3) { e.vx = 0f; Physics.move(e, dt, level); return }
        val d = if (p.x + p.w / 2 > e.x + e.w / 2) 1 else -1
        e.dir = d
        val phase = 1 + ((e.maxHp - e.hp) * 3 / e.maxHp).coerceAtMost(2)
        val sp = (if (e.kind == 10) 2.8f else 2.0f) + phase * 0.4f
        e.vx = d * sp
        e.jumpT -= dt
        if (e.jumpT <= 0f && e.onGround) { e.vy = -15f; e.jumpT = 3f - phase * 0.5f }
        Physics.move(e, dt, level)
        if (e.x < level.arenaStart) e.x = level.arenaStart.toFloat()
        if (e.kind != 10) {
            e.shootT -= dt
            if (e.shootT <= 0f) {
                e.shootT = 2.4f - phase * 0.5f
                shots.add(Proj(e.x + e.w / 2, p.y + 0.4f, d * 7f, false, e.kind == 11))
                if (e.kind == 12 && phase == 3) shots.add(Proj(e.x + e.w / 2, e.y + 0.4f, d * 6f, false, false))
            }
        }
    }

    private fun finish(win: Boolean) {
        if (ended) return
        ended = true
        val stars = if (win) lives.coerceIn(1, 3) else 0
        post { listener.onEnd(win, coins, stars) }
    }

    // ================= dessin =================
    private fun box(c: Canvas, l: Float, t: Float, r: Float, b: Float, col: Int) {
        pt.style = Paint.Style.FILL; pt.color = col; c.drawRect(l, t, r, b, pt)
    }

    override fun draw(c: Canvas) {
        val W = width.toFloat(); val H = height.toFloat(); val th = level.theme
        if (episode == 1) {
            c.drawColor(Color.TRANSPARENT, PorterDuff.Mode.CLEAR)
            drawHud(c, W, H)
            return
        }
        pt.style = Paint.Style.FILL
        pt.shader = skyShader; c.drawRect(0f, 0f, W, H, pt); pt.shader = null
        pt.shader = RadialGradient(W * 0.8f, H * 0.18f, H * 0.10f,
            intArrayOf(Color.WHITE, clr(if (th == 3) "#C7D9FF" else "#FFD36B"), clr("#55FFFFFF")),
            floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP)
        c.drawCircle(W * 0.8f, H * 0.18f, H * 0.10f, pt)
        pt.shader = null
        if (th == 3) {
            pt.color = Color.WHITE
            for (i in 0 until 40) c.drawCircle((i * 97 % 1000) / 1000f * W, (i * 53 % 500) / 1000f * H, 2f, pt)
        }
        // nuages graphiques
        pt.color = if (th == 3) clr("#55FFFFFF") else clr("#CCFFFFFF")
        for (i in 0 until 5) {
            val baseX = ((i * 230f - camX * tile * 0.12f) % (W + 180f)) - 90f
            val baseY = H * (0.12f + (i % 3) * 0.08f)
            c.drawCircle(baseX, baseY, H * 0.025f, pt)
            c.drawCircle(baseX + H * 0.04f, baseY - H * 0.012f, H * 0.035f, pt)
            c.drawCircle(baseX + H * 0.085f, baseY, H * 0.028f, pt)
        }
        // collines parallaxe
        for (layer in 0..1) {
            pt.color = clr(if (layer == 0) hill1[th] else hill2[th])
            val off = camX * tile * (0.2f + layer * 0.2f)
            path.reset(); path.moveTo(0f, H)
            var x = 0f
            while (x <= W + 20f) {
                val y = H * (0.62f + layer * 0.1f) - sin((x + off) / (120f + layer * 60f)) * H * 0.06f
                path.lineTo(x, y); x += 20f
            }
            path.lineTo(W, H); path.close(); c.drawPath(path, pt)
        }
        // maisons troglodytes de Matmata (fosses rondes avec porte)
        if (th == 0) {
            val gap = tile * 9; val off = camX * tile * 0.4f
            var xx = floor(off / gap) * gap - off
            while (xx < W) {
                pt.color = clr("#6B4423")
                rf.set(xx, H * 0.74f, xx + tile * 3f, H * 0.74f + tile * 0.8f); c.drawOval(rf, pt)
                pt.color = clr("#2B1608")
                rf.set(xx + tile * 1.1f, H * 0.74f + tile * 0.15f, xx + tile * 1.9f, H * 0.74f + tile * 0.7f)
                c.drawRoundRect(rf, tile * 0.3f, tile * 0.3f, pt)
                xx += gap
            }
        }
        // tuiles
        val c0 = floor(camX).toInt(); val c1 = c0 + (W / tile).toInt() + 2
        for (col in c0..c1) {
            if (col < 0 || col >= level.cols) continue
            for (row in 0 until 12) {
                val ch = level.at(col, row)
                if (ch == ' ') continue
                val x = (col - camX) * tile; val y = row * tile; val t = tile
                when (ch) {
                    '#' -> {
                        box(c, x + t * 0.08f, y + t * 0.12f, x + t + 1, y + t + 1, clr("#55000000"))
                        pt.shader = LinearGradient(x, y, x + t, y + t,
                            intArrayOf(clr("#FFF3D6"), clr(groundC[th]), clr("#3A2418")),
                            null, Shader.TileMode.CLAMP)
                        rf.set(x, y, x + t + 1, y + t + 1)
                        c.drawRoundRect(rf, t * 0.08f, t * 0.08f, pt)
                        pt.shader = null
                        if (!level.solid(col, row - 1)) {
                            pt.shader = LinearGradient(x, y, x, y + t * 0.25f,
                                clr("#FFF9DF"), clr(topC[th]), Shader.TileMode.CLAMP)
                            box(c, x, y, x + t + 1, y + t * 0.25f, clr(topC[th]))
                            pt.shader = null
                            pt.color = clr("#FFFFFFFF")
                            c.drawRect(x, y, x + t, y + max(2f, t * 0.025f), pt)
                        }
                        pt.color = clr("#22000000")   // motif losange amazigh
                        path.reset()
                        path.moveTo(x + t * 0.5f, y + t * 0.3f); path.lineTo(x + t * 0.7f, y + t * 0.5f)
                        path.lineTo(x + t * 0.5f, y + t * 0.7f); path.lineTo(x + t * 0.3f, y + t * 0.5f)
                        path.close(); c.drawPath(path, pt)
                    }
                    'B' -> {
                        pt.shader = LinearGradient(x, y, x + t, y + t,
                            clr("#FFB74D"), clr("#C4572B"), Shader.TileMode.CLAMP)
                        rf.set(x, y, x + t, y + t)
                        c.drawRoundRect(rf, t * 0.12f, t * 0.12f, pt)
                        pt.shader = null
                        pt.style = Paint.Style.STROKE; pt.strokeWidth = 3f; pt.color = clr("#7A2E14")
                        c.drawRect(x, y, x + t, y + t, pt); c.drawLine(x, y + t / 2, x + t, y + t / 2, pt)
                        pt.style = Paint.Style.FILL
                    }
                    'P' -> {
                        pt.shader = LinearGradient(x, y, x, y + t * 0.5f,
                            clr("#FFE082"), clr("#8B6B3E"), Shader.TileMode.CLAMP)
                        rf.set(x, y, x + t, y + t * 0.5f)
                        c.drawRoundRect(rf, t * 0.08f, t * 0.08f, pt)
                        pt.shader = null
                        box(c, x, y, x + t, y + t * 0.15f, clr("#C9A35C"))
                        pt.color = clr("#55000000")
                        c.drawRect(x + t * 0.12f, y + t * 0.5f, x + t * 0.88f, y + t * 0.58f, pt)
                    }
                    '^' -> {
                        pt.color = clr("#9E9E9E")
                        for (k in 0 until 3) {
                            path.reset(); path.moveTo(x + t * k / 3f, y + t); path.lineTo(x + t * (k + 0.5f) / 3f, y + t * 0.5f)
                            path.lineTo(x + t * (k + 1) / 3f, y + t); path.close(); c.drawPath(path, pt)
                        }
                    }
                    'c' -> {
                        val bob = sin(time * 4f + col) * 0.08f * t
                        val sq = abs(cos(time * 3f + col)) * 0.2f + 0.05f
                        pt.shader = RadialGradient(x + t * 0.45f, y + t * 0.38f + bob, t * 0.22f,
                            intArrayOf(Color.WHITE, clr("#FFC107"), clr("#A67C00")),
                            floatArrayOf(0f, 0.45f, 1f), Shader.TileMode.CLAMP)
                        rf.set(x + t * (0.5f - sq), y + t * 0.5f + bob - t * 0.22f, x + t * (0.5f + sq), y + t * 0.5f + bob + t * 0.22f)
                        c.drawOval(rf, pt)
                        pt.shader = null
                    }
                }
            }
        }
        // drapeau
        val fx = (level.flagCol - camX) * tile
        box(c, fx, 7 * tile, fx + tile * 0.1f, 10 * tile, Color.WHITE)
        val active = level.bossKind == 0 || bossDead
        pt.color = clr(if (active) "#2E7D32" else "#777777")
        path.reset(); path.moveTo(fx + tile * 0.1f, 7 * tile); path.lineTo(fx + tile * 1.1f, 7.4f * tile)
        path.lineTo(fx + tile * 0.1f, 7.8f * tile); path.close(); c.drawPath(path, pt)

        // ennemis
        for (e in enemies) if (e.alive && !(e.hurtT > 0 && (time * 20).toInt() % 2 == 0)) drawEnemy(c, e)

        // projectiles
        for (s in shots) {
            pt.color = if (s.friendly) clr("#9E9E9E") else if (s.salt) Color.WHITE else clr("#B71C1C")
            c.drawCircle((s.x - camX) * tile, s.y * tile, tile * 0.2f, pt)
            if (s.salt) { pt.style = Paint.Style.STROKE; pt.color = clr("#80DEEA"); c.drawCircle((s.x - camX) * tile, s.y * tile, tile * 0.25f, pt); pt.style = Paint.Style.FILL }
        }

        // joueur
        if (!(invuln > 0 && saltT <= 0 && (time * 20).toInt() % 2 == 0)) {
            val px = (p.x - camX) * tile; val py = p.y * tile
            val pw = p.w * tile; val ph = p.h * tile
            drawHero(c, charKind, px, py, pw, ph, facing, abs(p.vx) > 0.1f && p.onGround)
            if (saltT > 0f) { // statue de sel
                pt.color = clr("#D9FFFFFF"); rf.set(px - 3, py - 3, px + pw + 3, py + ph + 3)
                c.drawRoundRect(rf, 8f, 8f, pt)
            }
        }
        drawHud(c, W, H)
    }

    private fun drawHero(c: Canvas, k: Int, x: Float, y: Float, w: Float, h: Float, face: Int, moving: Boolean) {
        c.save()
        if (face < 0) c.scale(-1f, 1f, x + w / 2, y + h / 2)
        if (k == 4) drawCow(c, x, y, w, h) else {
            val leg = if (moving) sin(time * 14f) * w * 0.16f else 0f

            pt.shader = null
            pt.color = clr("#66000000")
            c.drawOval(x - w * 0.12f, y + h * 0.94f, x + w * 1.12f, y + h * 1.09f, pt)

            val pantsBase = clr(pants[k.coerceIn(0, pants.size - 1)])
            pt.shader = LinearGradient(x, y, x + w, y, pantsBase, clr("#1A000000"), Shader.TileMode.CLAMP)
            rf.set(x + w * 0.16f + leg, y + h * 0.66f, x + w * 0.45f + leg, y + h)
            c.drawRoundRect(rf, w * 0.10f, w * 0.10f, pt)
            rf.set(x + w * 0.55f - leg, y + h * 0.66f, x + w * 0.84f - leg, y + h)
            c.drawRoundRect(rf, w * 0.10f, w * 0.10f, pt)

            val tunicBase = clr(tunic[k.coerceIn(0, tunic.size - 1)])
            pt.shader = LinearGradient(x, y + h * 0.34f, x + w, y + h * 0.76f, Color.WHITE, tunicBase, Shader.TileMode.CLAMP)
            rf.set(x + w * 0.08f, y + h * 0.32f, x + w * 0.92f, y + h * 0.78f)
            c.drawRoundRect(rf, w * 0.18f, w * 0.18f, pt)
            pt.shader = null
            pt.style = Paint.Style.STROKE; pt.strokeWidth = max(2f, w * 0.035f); pt.color = clr("#552E1A")
            c.drawRoundRect(rf, w * 0.18f, w * 0.18f, pt); pt.style = Paint.Style.FILL

            pt.shader = RadialGradient(x + w * 0.42f, y + h * 0.12f, w * 0.38f,
                intArrayOf(clr("#FFE0B2"), clr(skin), clr("#8D5524")), null, Shader.TileMode.CLAMP)
            c.drawCircle(x + w / 2, y + h * 0.22f, w * 0.34f, pt)
            pt.shader = null

            when (k) {
                0, 1 -> {
                    pt.color = clr(if (k == 0) "#1F3A8A" else "#F5F0E0")
                    rf.set(x + w * 0.10f, y - h * 0.06f, x + w * 0.90f, y + h * 0.20f)
                    c.drawRoundRect(rf, w * 0.25f, w * 0.25f, pt)
                }
                2 -> {
                    pt.shader = RadialGradient(x + w * 0.5f, y + h * 0.15f, w * 0.34f,
                        intArrayOf(clr("#64B5F6"), clr("#1565C0"), clr("#0D47A1")), null, Shader.TileMode.CLAMP)
                    c.drawCircle(x + w / 2, y + h * 0.22f, w * 0.36f, pt)
                    pt.shader = null
                    pt.color = Color.WHITE; pt.style = Paint.Style.STROKE; pt.strokeWidth = w * 0.07f
                    c.drawLine(x + w * 0.35f, y + h * 0.10f, x + w * 0.65f, y + h * 0.34f, pt)
                    c.drawLine(x + w * 0.65f, y + h * 0.10f, x + w * 0.35f, y + h * 0.34f, pt)
                    pt.style = Paint.Style.FILL
                }
                3 -> box(c, x + w * 0.14f, y + h * 0.08f, x + w * 0.86f, y + h * 0.16f, clr("#D32F2F"))
                5 -> {
                    pt.color = clr("#7B1FA2"); rf.set(x + w * 0.18f, y - h * 0.10f, x + w * 0.82f, y + h * 0.10f)
                    c.drawOval(rf, pt)
                }
                6 -> {
                    pt.color = clr("#90A4AE"); c.drawCircle(x + w * 0.82f, y + h * 0.48f, w * 0.22f, pt)
                    pt.style = Paint.Style.STROKE; pt.strokeWidth = w * 0.06f; pt.color = Color.WHITE
                    c.drawCircle(x + w * 0.82f, y + h * 0.48f, w * 0.16f, pt); pt.style = Paint.Style.FILL
                }
                7 -> {
                    pt.color = clr("#00897B"); box(c, x + w * 0.12f, y + h * 0.40f, x + w * 0.88f, y + h * 0.48f, clr("#00897B"))
                    pt.color = clr("#FFCA28"); c.drawCircle(x + w * 0.25f, y + h * 0.44f, w * 0.08f, pt)
                }
                8 -> {
                    pt.color = clr("#FDD835"); c.drawCircle(x + w * 0.5f, y + h * 0.18f, w * 0.38f, pt)
                    pt.color = clr("#F57F17"); c.drawCircle(x + w * 0.58f, y + h * 0.20f, w * 0.08f, pt)
                }
            }

            pt.shader = null
            pt.color = Color.BLACK
            c.drawCircle(x + w * 0.67f, y + h * 0.22f, w * 0.038f, pt)
            pt.color = clr("#B71C1C")
            c.drawLine(x + w * 0.58f, y + h * 0.29f, x + w * 0.76f, y + h * 0.29f, pt)

            if (k == 3) {
                val ext = punchT > 0
                pt.shader = RadialGradient(x + w * (if (ext) 1.35f else 0.95f), y + h * 0.5f, w * 0.30f,
                    intArrayOf(Color.WHITE, clr("#D32F2F"), clr("#7F0000")), null, Shader.TileMode.CLAMP)
                c.drawCircle(x + w * (if (ext) 1.35f else 0.95f), y + h * 0.5f, w * (if (ext) 0.32f else 0.20f), pt)
            }
            pt.shader = null
        }
        c.restore()
    }

    private fun drawCow(c: Canvas, x: Float, y: Float, w: Float, h: Float) {
        val stone = solidT > 0
        val base = clr(if (stone) "#8E8E8E" else "#FFFFFF")
        val dark = clr(if (stone) "#6E6E6E" else "#222222")
        val bx = x - w * 0.25f; val bw = w * 1.5f
        pt.style = Paint.Style.FILL
        val leg = if (!stone && abs(p.vx) > 0.1f) sin(time * 14f) * w * 0.1f else 0f
        for (i in 0 until 4) {
            val lx = bx + bw * (0.08f + 0.26f * i) + (if (i % 2 == 0) leg else -leg)
            box(c, lx, y + h * 0.72f, lx + bw * 0.12f, y + h, dark)
        }
        pt.color = base; rf.set(bx, y + h * 0.3f, bx + bw, y + h * 0.8f); c.drawRoundRect(rf, w * 0.3f, w * 0.3f, pt)
        if (!stone) {
            pt.color = dark
            c.drawCircle(bx + bw * 0.3f, y + h * 0.5f, w * 0.15f, pt); c.drawCircle(bx + bw * 0.62f, y + h * 0.62f, w * 0.12f, pt)
            pt.color = clr("#F8BBD0"); c.drawOval(bx + bw * 0.4f, y + h * 0.75f, bx + bw * 0.55f, y + h * 0.86f, pt)
        }
        pt.color = base; c.drawCircle(bx + bw, y + h * 0.42f, h * 0.2f, pt)
        pt.color = clr(if (stone) "#757575" else "#F8BBD0"); c.drawCircle(bx + bw + h * 0.12f, y + h * 0.48f, h * 0.09f, pt)
        pt.color = clr("#FFF59D"); c.drawRect(bx + bw - h * 0.1f, y + h * 0.18f, bx + bw - h * 0.05f, y + h * 0.28f, pt)
        pt.color = Color.BLACK; c.drawCircle(bx + bw + h * 0.04f, y + h * 0.38f, h * 0.03f, pt)
        if (stone) { pt.style = Paint.Style.STROKE; pt.strokeWidth = 3f; pt.color = dark
            c.drawLine(bx + bw * 0.3f, y + h * 0.3f, bx + bw * 0.4f, y + h * 0.6f, pt); pt.style = Paint.Style.FILL }
    }

    private fun drawEnemy(c: Canvas, e: Enemy) {
        val x = (e.x - camX) * tile; val y = e.y * tile; val w = e.w * tile; val h = e.h * tile
        c.save()
        if (e.dir < 0) c.scale(-1f, 1f, x + w / 2, y + h / 2)
        pt.style = Paint.Style.FILL
        when (e.kind) {
            0, 10 -> { // scorpion
                val col = clr(if (e.kind == 10) "#B71C1C" else "#7A4A1E")
                pt.color = col; rf.set(x, y + h * 0.45f, x + w * 0.75f, y + h * 0.95f); c.drawOval(rf, pt)
                pt.style = Paint.Style.STROKE; pt.strokeWidth = max(3f, h * 0.1f)
                path.reset(); path.moveTo(x + w * 0.1f, y + h * 0.55f); path.quadTo(x - w * 0.1f, y, x + w * 0.35f, y + h * 0.05f)
                c.drawPath(path, pt); pt.style = Paint.Style.FILL
                c.drawCircle(x + w * 0.35f, y + h * 0.05f, h * 0.08f, pt)
                c.drawCircle(x + w * 0.88f, y + h * 0.7f, h * 0.13f, pt)
            }
            1 -> { // serpent
                pt.style = Paint.Style.STROKE; pt.strokeWidth = h * 0.22f; pt.color = clr("#2E7D32")
                path.reset(); path.moveTo(x, y + h * 0.8f)
                for (i in 1..8) path.lineTo(x + w * i / 8f, y + h * (0.75f + 0.15f * sin(i * 1.6f + time * 6f)))
                c.drawPath(path, pt); pt.style = Paint.Style.FILL
                c.drawCircle(x + w, y + h * 0.7f, h * 0.2f, pt)
            }
            2 -> { // soldat de l'Empereur
                box(c, x + w * 0.2f, y + h * 0.35f, x + w * 0.8f, y + h, clr("#3B2A55"))
                pt.color = clr("#9E9E9E"); rf.set(x + w * 0.15f, y, x + w * 0.85f, y + h * 0.5f); c.drawArc(rf, 180f, 180f, true, pt)
                box(c, x + w * 0.9f, y, x + w * 0.96f, y + h, clr("#CFCFCF"))
            }
            3 -> { // chauve-souris
                val fl = sin(time * 14f) * h * 0.4f
                pt.color = clr("#4A148C"); c.drawCircle(x + w / 2, y + h / 2, h * 0.3f, pt)
                path.reset(); path.moveTo(x + w / 2, y + h / 2); path.lineTo(x, y + fl); path.lineTo(x + w * 0.2f, y + h); path.close(); c.drawPath(path, pt)
                path.reset(); path.moveTo(x + w / 2, y + h / 2); path.lineTo(x + w, y + fl); path.lineTo(x + w * 0.8f, y + h); path.close(); c.drawPath(path, pt)
            }
            11 -> { // Sorcière du Sel
                pt.color = clr("#5B2A86"); path.reset(); path.moveTo(x + w / 2, y + h * 0.3f)
                path.lineTo(x, y + h); path.lineTo(x + w, y + h); path.close(); c.drawPath(path, pt)
                pt.color = clr("#9BC53D"); c.drawCircle(x + w / 2, y + h * 0.27f, h * 0.15f, pt)
                pt.color = clr("#222222"); path.reset(); path.moveTo(x + w * 0.3f, y + h * 0.17f)
                path.lineTo(x + w / 2, y - h * 0.05f); path.lineTo(x + w * 0.7f, y + h * 0.17f); path.close(); c.drawPath(path, pt)
                pt.color = Color.WHITE
                for (i in 0 until 5) {
                    val a = time * 2f + i * 1.25f
                    c.drawCircle(x + w / 2 + cos(a) * w * 0.6f, y + h * 0.55f + sin(a) * h * 0.3f, h * 0.05f, pt)
                }
            }
            12 -> { // Mauvais Empereur
                box(c, x - w * 0.1f, y + h * 0.35f, x + w * 0.3f, y + h, clr("#B71C1C"))
                box(c, x + w * 0.15f, y + h * 0.35f, x + w * 0.85f, y + h, clr("#1A1A1A"))
                pt.color = clr(skin); c.drawCircle(x + w / 2, y + h * 0.25f, h * 0.15f, pt)
                pt.color = clr("#FFC107"); path.reset(); path.moveTo(x + w * 0.3f, y + h * 0.13f)
                path.lineTo(x + w * 0.35f, y - h * 0.05f); path.lineTo(x + w * 0.5f, y + h * 0.08f)
                path.lineTo(x + w * 0.65f, y - h * 0.05f); path.lineTo(x + w * 0.7f, y + h * 0.13f); path.close(); c.drawPath(path, pt)
                pt.color = clr("#F44336"); c.drawCircle(x + w * 0.58f, y + h * 0.25f, h * 0.025f, pt)
            }
        }
        c.restore()
    }

    private fun drawHud(c: Canvas, W: Float, H: Float) {
        pt.style = Paint.Style.FILL; pt.textAlign = Paint.Align.LEFT; pt.textSize = tile * 0.6f
        pt.color = clr("#E53935"); c.drawText("♥".repeat(max(lives, 0)), 16f, tile * 0.8f, pt)
        pt.color = clr("#FFC107"); c.drawText("● $coins", 16f, tile * 1.5f, pt)
        pt.color = Color.WHITE; pt.textAlign = Paint.Align.CENTER
        c.drawText("Épisode $episode · ${Characters.names[charKind]}", W / 2, tile * 0.8f, pt)
        boss?.takeIf { it.alive }?.let { b ->
            val bw = W * 0.3f
            box(c, W / 2 - bw / 2, tile * 1f, W / 2 + bw / 2, tile * 1.3f, clr("#55000000"))
            box(c, W / 2 - bw / 2, tile * 1f, W / 2 - bw / 2 + bw * b.hp / b.maxHp, tile * 1.3f, clr("#E53935"))
        }
        // boutons tactiles
        val r = H * 0.13f; val cy = H - r * 1.3f
        pt.textSize = r * 0.5f
        fun btn(cx: Float, label: String, on: Boolean) {
            pt.color = clr(if (on) "#99FFFFFF" else "#55FFFFFF"); c.drawCircle(cx, cy, r, pt)
            pt.color = clr("#CC000000"); c.drawText(label, cx, cy + r * 0.18f, pt)
        }
        btn(r * 1.4f, "◀", leftH); btn(r * 3.8f, "▶", rightH)
        btn(W - r * 1.4f, "▲", jumpH)
        pt.textSize = r * 0.38f
        btn(W - r * 3.8f, if (cd > 0) "…" else Characters.actionLabel[charKind], actionH)
        pt.color = clr("#88000000"); c.drawCircle(W - r * 0.7f, r * 0.7f, r * 0.5f, pt)
        pt.color = Color.WHITE; pt.textSize = r * 0.5f; c.drawText("II", W - r * 0.7f, r * 0.88f, pt)
        pt.textAlign = Paint.Align.LEFT
    }
}
