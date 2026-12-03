package com.example.winecard

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.Path
import android.graphics.PathMeasure
import android.graphics.Shader
import android.view.View
import android.view.ViewGroup
import android.view.animation.LinearInterpolator
import androidx.activity.ComponentActivity
import androidx.core.animation.doOnEnd
import androidx.core.graphics.PathParser
import androidx.core.splashscreen.SplashScreen
import androidx.core.view.doOnLayout
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin

private const val CRACK_MS = 1400
private const val SHARD_LEAD_MS = 650
private const val POUR_MS = 1000
private const val COVERED_MS = 200
private const val DRAIN_MS = 2750
private const val POUR_START_MS = CRACK_MS + SHARD_LEAD_MS
private const val COVERED_START_MS = POUR_START_MS + POUR_MS
private const val DRAIN_START_MS = COVERED_START_MS + COVERED_MS
private const val TOTAL_MS = DRAIN_START_MS + DRAIN_MS
private val backdrop = Color.rgb(118, 40, 59) // Starting theme and ic_wine_brand background.

/** The first catalog result and Android's splash handoff may arrive in either order. */
internal fun ComponentActivity.attachWineSplash(systemSplash: SplashScreen): () -> Unit {
    var catalogReady = false
    var overlay: WineSplashView? = null
    val decor = window.decorView as ViewGroup
    systemSplash.setOnExitAnimationListener { splash ->
        val icon = splash.iconView
        val offset = IntArray(2)
        val origin = IntArray(2)
        icon.getLocationOnScreen(offset)
        decor.getLocationOnScreen(origin)
        val side = min(icon.width, icon.height).toFloat()
        val intro = WineSplashView(
            this,
            if (side > 0f) offset[0] - origin[0] + icon.width / 2f else decor.width / 2f,
            if (side > 0f) offset[1] - origin[1] + icon.height / 2f else decor.height / 2f,
            if (side > 0f) side else 288f * resources.displayMetrics.density
        )
        decor.addView(intro, ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT))
        splash.remove()
        if (catalogReady) intro.start() else overlay = intro
    }
    return {
        catalogReady = true
        overlay?.start()
        overlay = null
    }
}

internal class WineSplashView(
    context: Context,
    private val iconX: Float,
    private val iconY: Float,
    private val iconSide: Float
) : View(context) {
    private val logo = requireNotNull(context.getDrawable(R.drawable.ic_wine_brand)).mutate().apply { setBounds(0, 0, 108, 108) }
    private val ink = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        strokeCap = Paint.Cap.ROUND
        strokeJoin = Paint.Join.ROUND
    }
    private val shape = Path()
    private val segment = Path()
    private val bottle = PathParser.createPathFromPathData("M47,23 H61 V40 Q61,45 68,51 Q72,55 72,62 V82 Q72,86 68,86 H40 Q36,86 36,82 V62 Q36,55 40,51 Q47,45 47,40 Z")!!
    private var elapsed = 0f
    private var animator: ValueAnimator? = null
    private var started = false
    private lateinit var wine: LinearGradient
    private val impactY get() = iconY + (65f - 54f) * iconSide / 108f

    init {
        isClickable = true
        contentDescription = context.getString(R.string.app_name)
    }

    fun start() {
        if (started || !isAttachedToWindow) return
        started = true
        doOnLayout {
            animator = ValueAnimator.ofFloat(0f, TOTAL_MS.toFloat()).apply {
                duration = TOTAL_MS.toLong()
                interpolator = LinearInterpolator()
                addUpdateListener {
                    elapsed = it.animatedValue as Float
                    invalidate()
                }
                doOnEnd { (parent as? ViewGroup)?.removeView(this@WineSplashView) }
                start()
            }
        }
    }

    override fun onDetachedFromWindow() {
        animator?.removeAllListeners()
        animator?.cancel()
        super.onDetachedFromWindow()
    }

    override fun onSizeChanged(w: Int, h: Int, oldw: Int, oldh: Int) {
        wine = LinearGradient(0f, 0f, w * 0.35f, max(h, 1).toFloat(),
            intArrayOf(0xFFAD2045.toInt(), 0xFF8E1336.toInt(), 0xFF520F2B.toInt()),
            floatArrayOf(0f, 0.48f, 1f), Shader.TileMode.CLAMP)
    }

    override fun onDraw(canvas: Canvas) {
        drawFrame(canvas, elapsed)
    }

    internal fun drawFrame(canvas: Canvas, elapsedMs: Float) {
        when {
            elapsedMs < COVERED_START_MS -> {
                canvas.drawColor(backdrop)
                val cracks = (elapsedMs / CRACK_MS).coerceIn(0f, 1f)
                // Keep the fragments moving as the wine catches up with them.
                val spread = ((elapsedMs - CRACK_MS) / (SHARD_LEAD_MS + POUR_MS)).coerceIn(0f, 1f)
                drawBottle(canvas, cracks, spread)
                if (elapsedMs > POUR_START_MS) drawBurst(canvas, (elapsedMs - POUR_START_MS) / POUR_MS)
            }
            elapsedMs < DRAIN_START_MS -> {
                liquidPaint()
                canvas.drawPaint(ink)
            }
            else -> drawDrain(canvas, ((elapsedMs - DRAIN_START_MS) / DRAIN_MS).coerceIn(0f, 1f))
        }
    }

    private fun drawBottle(canvas: Canvas, progress: Float, spread: Float) {
        canvas.save()
        canvas.translate(iconX - iconSide / 2f, iconY - iconSide / 2f)
        canvas.scale(iconSide / 108f, iconSide / 108f)
        if (spread == 0f) {
            logo.draw(canvas)
            canvas.clipPath(bottle)
            drawCracks(canvas, progress)
        } else {
            for (i in shards.indices) {
                val angle = shardAngles[i]
                val distance = (32f + i % 3 * 5f) * spread
                canvas.save()
                canvas.translate(cos(angle) * distance, sin(angle) * distance + 6f * spread * spread)
                canvas.rotate((if (i % 2 == 0) 1f else -1f) * 26f * spread, 54f, 65f)
                canvas.clipPath(shards[i])
                canvas.clipPath(bottle)
                logo.draw(canvas)
                drawCracks(canvas, 1f)
                canvas.restore()
            }
        }
        canvas.restore()
    }

    private fun drawCracks(canvas: Canvas, progress: Float) {
        ink.shader = null
        ink.style = Paint.Style.STROKE
        for (crack in fractures) {
            if (progress <= crack.start) continue
            val line = if (progress >= crack.end) crack.path else {
                val amount = (progress - crack.start) / (crack.end - crack.start)
                segment.rewind()
                crack.measure.getSegment(0f, crack.measure.length * amount, segment, true)
                segment
            }
            ink.color = 0xFF592D30.toInt()
            ink.strokeWidth = crack.weight
            canvas.drawPath(line, ink)
            ink.color = 0xFFFFEEE1.toInt()
            ink.strokeWidth = crack.weight * 0.42f
            canvas.drawPath(line, ink)
        }
    }

    private fun liquidPaint() {
        ink.style = Paint.Style.FILL
        ink.color = Color.WHITE
        ink.shader = wine
    }

    private fun drawBurst(canvas: Canvas, expansion: Float) {
        val reach = hypot(max(iconX, width - iconX), max(impactY, height - impactY))
        // Every lobe passes the farthest corner before the drain starts.
        val r = reach * (0.09f * expansion + 1.55f * expansion * expansion)
        liquidPaint()
        for (i in 0 until 11) {
            val angle = i * 2.39996f
            val distance = r * (1.14f + 0.19f * sin(i.toFloat()))
            canvas.drawCircle(iconX + cos(angle) * distance, impactY + sin(angle) * distance,
                r * (0.025f + 0.006f * (i % 4)), ink)
        }
        shape.rewind()
        for (i in 0 until splashX.size) {
            val x = iconX + r * splashX[i]
            val y = impactY + r * splashY[i]
            if (i == 0) shape.moveTo(x, y) else shape.lineTo(x, y)
        }
        shape.close()
        canvas.drawPath(shape, ink)
    }

    private fun drawDrain(canvas: Canvas, t: Float) {
        val w = width.toFloat()
        val h = height.toFloat()
        val variation = sin(PI.toFloat() * t)
        val front = h * (0.76f * t + 0.52f * t * t)
        fun edge(x: Float): Float {
            val ripple = 0.095f * sin(9f * x + 2f * t) + 0.049f * sin(24f * x - 2f * t)
            return front + h * variation * ripple
        }
        liquidPaint()
        shape.rewind()
        shape.moveTo(0f, edge(0f))
        for (i in 1..96) {
            val x = i / 96f
            shape.lineTo(w * x, edge(x))
        }
        shape.lineTo(w, h + 1f)
        shape.lineTo(0f, h + 1f)
        shape.close()
        canvas.drawPath(shape, ink)
        // Each streak has its own trailing thread, rounded head and fall speed.
        for (i in dripXs.indices) {
            val x = w * dripXs[i]
            val unit = min(w, h)
            val radius = unit * (0.009f + 0.003f * (i % 3))
            val length = h * variation * (0.07f + 0.032f * (i % 4))
            // The droplets cling to the glass after the main sheet has passed.
            val lag = variation * (0.13f + 0.046f * (i % 3)) + t * t * (0.11f + 0.05f * (i % 4))
            val head = edge(dripXs[i]) - h * lag
            val top = head - length
            shape.rewind()
            shape.moveTo(x, top)
            shape.cubicTo(x + radius * 0.2f, head - 2f * radius, x + radius, head - radius, x + radius, head)
            shape.cubicTo(x + radius, head + radius * 1.5f, x - radius, head + radius * 1.5f, x - radius, head)
            shape.cubicTo(x - radius, head - radius, x - radius * 0.18f, head - 2f * radius, x, top)
            shape.close()
            canvas.drawPath(shape, ink)
        }
    }
}

// Coordinates share the launcher's 108-unit viewport. The six primary fissures also bound the shards.
private val seams = listOf(
    floatArrayOf(54f,65f, 56f,59f, 53f,54f, 55f,47f, 52f,43f, 54f,38f, 52f,34f, 53f,19f),
    floatArrayOf(54f,65f, 61f,60f, 63f,61f, 66f,56f, 76f,47f),
    floatArrayOf(54f,65f, 59f,68f, 65f,67f, 68f,71f, 79f,73f),
    floatArrayOf(54f,65f, 52f,71f, 55f,75f, 54f,80f, 59f,91f),
    floatArrayOf(54f,65f, 48f,68f, 46f,74f, 42f,73f, 32f,89f),
    floatArrayOf(54f,65f, 49f,62f, 46f,63f, 43f,58f, 30f,53f)
)
private val branches = listOf(
    floatArrayOf(53f,54f, 49f,52f, 49f,48f, 46f,45f),
    floatArrayOf(63f,61f, 65f,63f, 69f,61f, 73f,62f),
    floatArrayOf(55f,75f, 59f,75f, 62f,80f, 67f,82f),
    floatArrayOf(46f,74f, 47f,79f, 43f,84f),
    floatArrayOf(43f,58f, 42f,61f, 38f,62f)
)
private fun trace(points: FloatArray) = Path().apply {
    moveTo(points[0], points[1])
    for (i in 2 until points.size step 2) lineTo(points[i], points[i + 1])
}
private class Crack(points: FloatArray, val start: Float, val end: Float, val weight: Float) {
    val path = trace(points)
    val measure = PathMeasure(path, false)
}
private val fractures = seams.mapIndexed { i, p -> Crack(p, i * 0.042f, 0.68f + i * 0.032f, 0.85f) } +
    branches.mapIndexed { i, p -> Crack(p, 0.52f + i * 0.047f, 0.82f + i * 0.045f, 0.53f) }
private val shardAngles = FloatArray(seams.size) { i ->
    val a = seams[i]
    val b = seams[(i + 1) % seams.size]
    kotlin.math.atan2((a.last() + b.last()) / 2f - 65f, (a[a.size - 2] + b[b.size - 2]) / 2f - 54f)
}
private val shards = seams.mapIndexed { i, a ->
    val b = seams[(i + 1) % seams.size]
    trace(a).apply {
        // An outer arc stays beyond the silhouette, including its neck and shoulders.
        val angle = shardAngles[i]
        lineTo(54f + 100f * cos(angle), 65f + 100f * sin(angle))
        for (j in b.size - 2 downTo 0 step 2) lineTo(b[j], b[j + 1])
        close()
    }
}
private val dripXs = floatArrayOf(0.065f, 0.21f, 0.37f, 0.53f, 0.66f, 0.83f, 0.95f)
private val splashAngles = FloatArray(160) { i -> i * (2f * PI.toFloat() / 160) }
private val splashRadii = splashAngles.map { angle ->
    val peak = sin(4f * angle + 0.7f)
    val square = peak * peak
    0.87f + 0.09f * sin(5f * angle) + 0.08f * cos(3f * angle) + 0.27f * square * square * square
}
private val splashX = FloatArray(splashAngles.size) { i -> cos(splashAngles[i]) * splashRadii[i] }
private val splashY = FloatArray(splashAngles.size) { i -> sin(splashAngles[i]) * splashRadii[i] }
