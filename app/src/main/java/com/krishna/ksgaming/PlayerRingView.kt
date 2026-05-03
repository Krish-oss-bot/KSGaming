package com.krishna.ksgaming

import android.animation.ValueAnimator
import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Path
import android.graphics.RectF
import android.util.AttributeSet
import android.view.View
import android.view.animation.AccelerateDecelerateInterpolator
import androidx.core.graphics.ColorUtils
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * Concentric ring divided into N equal slices, one per player.
 * The current player's slice is filled with the category accent color,
 * gently pulses, and gets a small inward-pointing triangle indicator.
 */
class PlayerRingView @JvmOverloads constructor(
    context: Context,
    attrs: AttributeSet? = null,
    defStyleAttr: Int = 0,
) : View(context, attrs, defStyleAttr) {

    private var playerCount: Int = 4
    private var currentIndex: Int = 0
    private var accentColor: Int = Color.WHITE

    private val basePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x22FFFFFF
        style = Paint.Style.FILL
    }
    private val activePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.FILL
    }
    private val strokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = 0x99FFFFFF.toInt()
        style = Paint.Style.STROKE
        strokeWidth = 2f
    }
    private val activeStrokePaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.STROKE
    }
    private val glowPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
    }
    private val indicatorPaint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        color = Color.WHITE
        style = Paint.Style.FILL
    }

    private val outerRect = RectF()
    private val innerRect = RectF()
    private val glowRect = RectF()

    private var pulsePhase: Float = 0f

    private val pulseAnimator: ValueAnimator = ValueAnimator.ofFloat(0f, 1f).apply {
        duration = 1300L
        repeatCount = ValueAnimator.INFINITE
        repeatMode = ValueAnimator.REVERSE
        interpolator = AccelerateDecelerateInterpolator()
        addUpdateListener {
            pulsePhase = it.animatedValue as Float
            invalidate()
        }
    }

    fun setPlayers(count: Int, current: Int) {
        playerCount = count.coerceAtLeast(1)
        currentIndex = current.coerceIn(0, playerCount - 1)
        invalidate()
    }

    fun setCurrentIndex(current: Int) {
        currentIndex = current.coerceIn(0, playerCount - 1)
        invalidate()
    }

    fun setAccentColor(color: Int) {
        accentColor = color
        activePaint.color = ColorUtils.blendARGB(color, Color.BLACK, 0.18f)
        invalidate()
    }

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        if (!pulseAnimator.isStarted) pulseAnimator.start()
    }

    override fun onDetachedFromWindow() {
        pulseAnimator.cancel()
        super.onDetachedFromWindow()
    }

    override fun onMeasure(widthMeasureSpec: Int, heightMeasureSpec: Int) {
        super.onMeasure(widthMeasureSpec, heightMeasureSpec)
        val size = min(measuredWidth, measuredHeight)
        setMeasuredDimension(size, size)
    }

    override fun onDraw(canvas: Canvas) {
        if (playerCount <= 0) return

        val w = width.toFloat()
        val h = height.toFloat()
        val cx = w / 2f
        val cy = h / 2f
        val padding = 14f // leave room for the outer glow halo
        val outerR = min(w, h) / 2f - padding
        val innerR = outerR * 0.62f
        val bandWidth = outerR - innerR

        outerRect.set(cx - outerR, cy - outerR, cx + outerR, cy + outerR)
        innerRect.set(cx - innerR, cy - innerR, cx + innerR, cy + innerR)

        val sliceAngle = 360f / playerCount
        val startOffset = -90f - sliceAngle / 2f

        for (i in 0 until playerCount) {
            val a1 = startOffset + i * sliceAngle
            val isCurrent = i == currentIndex

            val path = Path().apply {
                arcTo(outerRect, a1, sliceAngle, true)
                arcTo(innerRect, a1 + sliceAngle, -sliceAngle, false)
                close()
            }

            canvas.drawPath(path, if (isCurrent) activePaint else basePaint)
            if (isCurrent) {
                activeStrokePaint.strokeWidth = 3.5f + pulsePhase * 3f
                canvas.drawPath(path, activeStrokePaint)
            } else {
                canvas.drawPath(path, strokePaint)
            }

            if (isCurrent) {
                drawGlow(canvas, cx, cy, outerR, a1, sliceAngle)
                val midAngleRad = Math.toRadians((a1 + sliceAngle / 2f).toDouble()).toFloat()
                drawIndicator(canvas, cx, cy, innerR, midAngleRad, bandWidth)
            }
        }
    }

    /** Soft halo arc just outside the active slice, fading in/out with the pulse. */
    private fun drawGlow(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        outerR: Float,
        startAngle: Float,
        sliceAngle: Float,
    ) {
        val glowR = outerR + 4f + pulsePhase * 6f
        glowRect.set(cx - glowR, cy - glowR, cx + glowR, cy + glowR)
        glowPaint.color = activePaint.color
        glowPaint.alpha = ((1f - pulsePhase) * 140f).toInt().coerceIn(0, 255)
        glowPaint.strokeWidth = 4f + pulsePhase * 8f
        canvas.drawArc(glowRect, startAngle, sliceAngle, false, glowPaint)
    }

    /** Small triangle on the inner edge of the active slice, pointing toward the centre. */
    private fun drawIndicator(
        canvas: Canvas,
        cx: Float,
        cy: Float,
        innerR: Float,
        midAngleRad: Float,
        bandWidth: Float,
    ) {
        val tipR = innerR - bandWidth * 0.18f
        val baseR = innerR - 2f
        val halfBaseAngle = (bandWidth * 0.18f / innerR).coerceAtMost(0.35f)

        val tipX = cx + tipR * cos(midAngleRad)
        val tipY = cy + tipR * sin(midAngleRad)
        val baseAx = cx + baseR * cos(midAngleRad - halfBaseAngle)
        val baseAy = cy + baseR * sin(midAngleRad - halfBaseAngle)
        val baseBx = cx + baseR * cos(midAngleRad + halfBaseAngle)
        val baseBy = cy + baseR * sin(midAngleRad + halfBaseAngle)

        val tri = Path().apply {
            moveTo(tipX, tipY)
            lineTo(baseAx, baseAy)
            lineTo(baseBx, baseBy)
            close()
        }
        canvas.drawPath(tri, indicatorPaint)
    }
}
