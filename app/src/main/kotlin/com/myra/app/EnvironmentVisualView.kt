package com.myra.app

import android.content.Context
import android.graphics.*
import android.view.View
import kotlin.math.sin

/** Decorative atmosphere graphic; weather values remain sourced from Open-Meteo. */
class EnvironmentVisualView(context: Context) : View(context) {
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG)
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeWidth = 2f }
    override fun onDraw(canvas: Canvas) {
        val cx = width * .72f; val cy = height * .72f; val r = width.coerceAtMost(height) * .42f
        paint.shader = RadialGradient(cx,cy,r*1.7f,intArrayOf(Color.rgb(23,124,218),Color.rgb(8,32,76),Color.TRANSPARENT),floatArrayOf(0f,.58f,1f),Shader.TileMode.CLAMP); canvas.drawCircle(cx,cy,r*1.7f,paint)
        paint.shader = RadialGradient(cx-r*.25f,cy-r*.28f,r,intArrayOf(Color.rgb(105,218,255),Color.rgb(22,92,185),Color.rgb(8,28,76)),floatArrayOf(0f,.25f,1f),Shader.TileMode.CLAMP); canvas.drawCircle(cx,cy,r,paint); paint.shader=null
        line.color=Color.argb(135,93,223,255); line.strokeWidth=1.5f; canvas.drawArc(RectF(cx-r*1.35f,cy-r*.42f,cx+r*1.35f,cy+r*.42f),196f,152f,false,line)
        line.color=Color.argb(72,102,207,255); canvas.drawArc(RectF(cx-r*1.15f,cy-r*.24f,cx+r*1.15f,cy+r*.24f),8f,170f,false,line)
        paint.color=Color.argb(230,235,250,255); canvas.drawCircle(width*.18f,height*.28f,8f,paint); canvas.drawCircle(width*.25f,height*.25f,11f,paint); canvas.drawCircle(width*.33f,height*.3f,8f,paint)
    }
}
