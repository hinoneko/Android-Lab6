package com.example.lab6

import android.content.Context
import android.graphics.Canvas
import android.graphics.Paint
import android.hardware.Sensor
import android.hardware.SensorEvent
import android.hardware.SensorEventListener
import android.hardware.SensorManager
import android.os.Handler
import android.os.Looper
import android.util.AttributeSet
import android.view.SurfaceHolder
import android.view.SurfaceView
import kotlin.random.Random

class GameView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null
) : SurfaceView(context, attrs), SurfaceHolder.Callback, SensorEventListener {

    interface Listener {
        fun onScoreUpdate(score: Int, best: Int)
        fun onGameOver(score: Int, best: Int)
    }

    private companion object {
        const val FPS      = 60L
        const val GRAVITY  = 0.45f
        const val JUMP     = -22f
        const val SPRING   = -35f
        const val PLT_ROWS = 10
    }

    private enum class State { PLAYING, GAME_OVER }

    var listener: Listener? = null
    private val mainHandler = Handler(Looper.getMainLooper())

    private var sw = 0f
    private var sh = 0f
    private var pltW = 0f

    private var state = State.PLAYING
    private var cam = 0f
    private var score = 0
    private var best = 0

    @Volatile private var restartRequested = false
    @Volatile private var tilt = 0f

    private lateinit var player: Doodler
    private val platforms = mutableListOf<Platform>()

    private val sensorMgr = context.getSystemService(Context.SENSOR_SERVICE) as SensorManager
    private var gameThread: GameThread? = null
    @Volatile var running = false

    private val bgPaint = Paint().also { it.color = context.getColor(R.color.sky_background) }

    init {
        holder.addCallback(this)
        isFocusable = true
    }

    fun restart() {
        restartRequested = true
    }

    private fun initGame() {
        state = State.PLAYING
        score = 0
        cam = 0f
        platforms.clear()
        player = Doodler(context, sw, sh, JUMP)

        platforms += Platform(context, sw / 2f - pltW / 2f, player.y + player.r + 4f, PType.NORMAL, pltW)

        val gap = sh / PLT_ROWS
        repeat(PLT_ROWS + 2) { i ->
            platforms += Platform(
                context,
                Random.nextFloat() * (sw - pltW),
                i * gap + Random.nextFloat() * gap * 0.35f,
                PType.NORMAL,
                pltW
            )
        }
    }

    private fun spawnPlatform(worldY: Float) {
        val type = when (Random.nextInt(10)) {
            in 0..5 -> PType.NORMAL
            in 6..7 -> PType.MOVING
            8       -> PType.BREAKABLE
            else    -> PType.SPRING
        }
        val vx = if (type == PType.MOVING)
            (2.5f + Random.nextFloat() * 2.5f) * if (Random.nextBoolean()) 1f else -1f
        else 0f
        platforms += Platform(context, Random.nextFloat() * (sw - pltW), worldY, type, pltW, vx)
    }

    private fun update() {
        if (restartRequested) {
            restartRequested = false
            initGame()
            mainHandler.post { listener?.onScoreUpdate(0, best) }
            return
        }
        if (state == State.GAME_OVER) return

        player.vx = -tilt * 9f
        player.vy += GRAVITY

        val prevY = player.y
        player.x += player.vx
        player.y += player.vy

        if (player.x + player.r < 0f) player.x = sw + player.r
        if (player.x - player.r > sw) player.x = -player.r

        val targetCam = player.y - sh * 0.38f
        if (targetCam < cam) {
            cam = targetCam
            val newScore = (-cam / 8).toInt()
            if (newScore > score) {
                score = newScore
                best = maxOf(best, score)
                mainHandler.post { listener?.onScoreUpdate(score, best) }
            }
        }

        if (player.vy > 0f) {
            val feet  = player.y + player.r
            val pFeet = prevY  + player.r
            val left  = player.x - player.r * 0.72f
            val right = player.x + player.r * 0.72f

            for (p in platforms) {
                if (p.broken) continue
                if (pFeet <= p.y && feet >= p.y && right > p.x && left < p.x + p.w) {
                    player.y = p.y - player.r
                    when (p.type) {
                        PType.SPRING    -> player.vy = SPRING
                        PType.BREAKABLE -> { p.broken = true; player.vy = JUMP }
                        else            -> player.vy = JUMP
                    }
                    break
                }
            }
        }

        platforms.forEach { it.update(sw) }

        val gap = sh / PLT_ROWS
        while ((platforms.minOfOrNull { it.y } ?: cam) > cam - sh) {
            val topY = platforms.minOfOrNull { it.y } ?: cam
            spawnPlatform(topY - gap * (0.75f + Random.nextFloat() * 0.5f))
        }

        platforms.removeAll { it.y > cam + sh + 200f }

        if (player.y - cam > sh + player.r * 2f) {
            state = State.GAME_OVER
            mainHandler.post { listener?.onGameOver(score, best) }
        }
    }

    private fun render(canvas: Canvas) {
        canvas.drawRect(0f, 0f, sw, sh, bgPaint)
        platforms.forEach { it.draw(canvas, cam) }
        player.draw(canvas, cam)
    }

    override fun surfaceCreated(h: SurfaceHolder) {
        sw = width.toFloat(); sh = height.toFloat(); pltW = sw * 0.22f
        initGame()
        resume()
    }
    override fun surfaceChanged(h: SurfaceHolder, f: Int, w: Int, height: Int) {}
    override fun surfaceDestroyed(h: SurfaceHolder) { pause() }

    fun resume() {
        if (sw == 0f || running) return
        running = true
        sensorMgr.registerListener(this, sensorMgr.getDefaultSensor(Sensor.TYPE_ACCELEROMETER), SensorManager.SENSOR_DELAY_GAME)
        gameThread = GameThread().also { it.start() }
    }

    fun pause() {
        sensorMgr.unregisterListener(this)
        running = false
        gameThread?.join()
        gameThread = null
    }

    override fun onSensorChanged(e: SensorEvent) {
        if (e.sensor.type == Sensor.TYPE_ACCELEROMETER) tilt = e.values[0]
    }
    override fun onAccuracyChanged(s: Sensor?, a: Int) {}

    private inner class GameThread : Thread("GameThread") {
        override fun run() {
            val frameDuration = 1000L / FPS
            while (running) {
                val t0 = System.currentTimeMillis()
                var canvas: Canvas? = null
                try {
                    canvas = holder.lockCanvas() ?: continue
                    synchronized(holder) { update(); render(canvas) }
                } catch (_: Exception) {
                } finally {
                    if (canvas != null) try { holder.unlockCanvasAndPost(canvas) } catch (_: Exception) {}
                }
                val sleep = frameDuration - (System.currentTimeMillis() - t0)
                if (sleep > 0) sleep(sleep)
            }
        }
    }
}
