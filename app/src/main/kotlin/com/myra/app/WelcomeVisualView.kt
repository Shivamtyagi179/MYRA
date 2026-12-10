package com.myra.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.RectF
import android.graphics.Shader
import android.os.SystemClock
import android.view.View
import kotlin.math.min
import kotlin.math.sin

/** Branded, lightweight hero treatment used only by the first-run welcome screen. */
class WelcomeVisualView(context: Context) : View(context) {
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { isDither = true }
    private val stroke = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        style = Paint.Style.STROKE
        strokeCap = Paint.Cap.ROUND
    }
    private val startedAt = SystemClock.uptimeMillis()

    override fun onAttachedToWindow() {
        super.onAttachedToWindow()
        postInvalidateOnAnimation()
    }

    override fun onDraw(canvas: Canvas) {
        val t = (SystemClock.uptimeMillis() - startedAt) / 1000f
        val cx = width / 2f
        val cy = height * .47f
        val unit = min(width, height).toFloat()
        val core = unit * .235f * (1f + .018f * sin(t * .8f))

        fill.shader = RadialGradient(cx, cy, core * 2.75f,
            intArrayOf(Color.argb(92, 0, 200, 255), Color.argb(20, 21, 73, 255), Color.TRANSPARENT),
            floatArrayOf(0f, .45f, 1f), Shader.TileMode.CLAMP)
        canvas.drawCircle(cx, cy, core * 2.75f, fill)
        fill.shader = null

        val orbitAngles = floatArrayOf(-23f, 18f, 73f)
        orbitAngles.forEachIndexed { index, angle ->
            val phase = t * (.055f + index * .015f)
            stroke.color = Color.argb(if (index == 1) 166 else 105, 17, 207, 255)
            stroke.strokeWidth = if (index == 1) 1.65f else 1f
            canvas.save()
            canvas.rotate(angle + phase * 25f, cx, cy)
            canvas.drawOval(RectF(cx - core * (1.55f + index * .14f), cy - core * .38f, cx + core * (1.55f + index * .14f), cy + core * .38f), stroke)
            canvas.restore()
        }

        stroke.color = Color.argb(235, 28, 220, 255)
        stroke.strokeWidth = 2.5f
        canvas.drawCircle(cx, cy, core * 1.08f, stroke)
        fill.shader = RadialGradient(cx - core * .23f, cy - core * .28f, core * 1.25f,
            intArrayOf(Color.rgb(15, 74, 133), Color.rgb(5, 24, 63), Color.rgb(3, 13, 32)),
            floatArrayOf(0f, .5f, 1f), Shader.TileMode.CLAMP)
        canvas.drawCircle(cx, cy, core, fill)
        fill.shader = null
        stroke.color = Color.argb(110, 136, 241, 255)
        stroke.strokeWidth = 1f
        canvas.drawCircle(cx, cy, core * 1.16f, stroke)

        // A small animated beacon makes the orbital treatment feel alive without a heavy animation stack.
        val beacon = t * .75f
        val bx = cx + core * 1.47f * kotlin.math.cos(beacon)
        val by = cy + core * .42f * kotlin.math.sin(beacon)
        fill.color = Color.rgb(91, 239, 255)
        canvas.drawCircle(bx, by, core * .045f, fill)

        fill.shader = LinearGradient(0f, height * .82f, width.toFloat(), height.toFloat(),
            intArrayOf(Color.TRANSPARENT, Color.argb(190, 0, 159, 255), Color.TRANSPARENT), null, Shader.TileMode.CLAMP)
        canvas.drawOval(RectF(cx - core * 1.58f, height * .84f, cx + core * 1.58f, height * .97f), fill)
        fill.shader = null
        stroke.color = Color.argb(210, 23, 205, 255)
        stroke.strokeWidth = 1.6f
        canvas.drawOval(RectF(cx - core * 1.72f, height * .84f, cx + core * 1.72f, height * .97f), stroke)
        postInvalidateOnAnimation()
    }
}
