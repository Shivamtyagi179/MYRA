package com.myra.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.view.View

/** Small, dependency-free vector icon system for the MYRA dashboard. */
class MyraIconView(context: Context, private val glyph: Glyph, private val tint: Int = MyraColors.Cyan) : View(context) {
    enum class Glyph { MIC, SEND, BELL, ACCOUNT, WEATHER, MAP, BATTERY, PHONE, MESSAGE, CAMERA, WHATSAPP, GRID, BRAIN, DEVICE, SHIELD, ACTIVITY, HOME, TOOLS, ALERTS, ARROW, DROPLET, WIND, REFRESH }
    private val fill = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.FILL; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND; strokeJoin = Paint.Join.ROUND }
    override fun onDraw(c: Canvas) {
        val s = width.coerceAtMost(height).toFloat(); val k = s / 24f; val cx = width / 2f; val cy = height / 2f
        line.color = tint; line.strokeWidth = 1.85f * k; fill.color = tint
        fun l(x1: Float, y1: Float, x2: Float, y2: Float) = c.drawLine(x1*k, y1*k, x2*k, y2*k, line)
        fun o(a: Float,b: Float,d: Float,e: Float) = c.drawOval(RectF(a*k,b*k,d*k,e*k), line)
        fun r(a: Float,b: Float,d: Float,e: Float, rad: Float = 2f) = c.drawRoundRect(RectF(a*k,b*k,d*k,e*k),rad*k,rad*k,line)
        when (glyph) {
            Glyph.MIC -> { r(8f,3f,16f,14f,4f); l(5f,12f,5f,12f); c.drawArc(RectF(5*k,8*k,19*k,19*k),0f,180f,false,line); l(12f,19f,12f,22f); l(8f,22f,16f,22f) }
            Glyph.SEND -> { val p = android.graphics.Path().apply { moveTo(3*k,3*k); lineTo(21*k,12*k); lineTo(3*k,21*k); lineTo(7*k,13*k); close() }; c.drawPath(p, fill); line.color = MyraColors.Background; l(7f,12f,16f,12f) }
            Glyph.BELL -> { c.drawArc(RectF(6*k,4*k,18*k,19*k),185f,170f,false,line); l(6f,16f,18f,16f); l(9f,20f,15f,20f); c.drawCircle(12*k,3*k,1.3f*k,fill) }
            Glyph.ACCOUNT -> { c.drawCircle(12*k,8*k,4*k,line); c.drawArc(RectF(4*k,12*k,20*k,24*k),190f,160f,false,line) }
            Glyph.WEATHER -> { c.drawCircle(8*k,8*k,3.4f*k,line); for (i in 0..7) { val a = Math.PI * i / 4; c.drawLine(((8+Math.cos(a)*5)*k).toFloat(),((8+Math.sin(a)*5)*k).toFloat(),((8+Math.cos(a)*7)*k).toFloat(),((8+Math.sin(a)*7)*k).toFloat(),line) }; c.drawArc(RectF(5*k,11*k,19*k,20*k),180f,180f,false,line); l(7f,20f,18f,20f) }
            Glyph.MAP -> { val p = android.graphics.Path().apply { moveTo(12*k,22*k); cubicTo(7*k,16*k,5*k,13*k,5*k,9*k); cubicTo(5*k,3*k,19*k,3*k,19*k,9*k); cubicTo(19*k,13*k,17*k,16*k,12*k,22*k) }; c.drawPath(p,line); c.drawCircle(12*k,9*k,2.2f*k,line) }
            Glyph.BATTERY -> { r(5f,4f,18f,21f,2f); r(18f,9f,20f,15f,1f); c.drawRect(8*k,8*k,15*k,17*k,fill) }
            Glyph.PHONE, Glyph.WHATSAPP -> { c.drawArc(RectF(3*k,3*k,21*k,21*k),120f,120f,false,line); c.drawArc(RectF(3*k,3*k,21*k,21*k),300f,120f,false,line); l(7f,17f,10f,14f); l(14f,10f,17f,7f); if (glyph == Glyph.WHATSAPP) c.drawCircle(12*k,12*k,10*k,line) }
            Glyph.MESSAGE -> { r(3f,4f,21f,18f,3f); l(8f,18f,6f,21f); l(7f,9f,17f,9f); l(7f,13f,14f,13f) }
            Glyph.CAMERA -> { r(3f,7f,21f,19f,3f); r(7f,4f,12f,7f,1f); c.drawCircle(12*k,13*k,3.5f*k,line) }
            Glyph.GRID -> { for (x in 0..1) for (y in 0..1) r((5+x*8).toFloat(),(5+y*8).toFloat(),(11+x*8).toFloat(),(11+y*8).toFloat(),1f) }
            Glyph.BRAIN -> { o(4f,5f,20f,19f); l(12f,5f,12f,19f); l(8f,9f,10f,11f); l(16f,9f,14f,11f); l(8f,15f,10f,13f); l(16f,15f,14f,13f) }
            Glyph.DEVICE -> { r(7f,2f,17f,22f,2f); l(10f,18f,14f,18f); c.drawCircle(12*k,5*k,1*k,fill) }
            Glyph.SHIELD -> { val p = android.graphics.Path().apply { moveTo(12*k,2*k); lineTo(20*k,5*k); lineTo(19*k,13*k); cubicTo(18*k,18*k,15*k,21*k,12*k,22*k); cubicTo(9*k,21*k,6*k,18*k,5*k,13*k); lineTo(4*k,5*k); close() }; c.drawPath(p,line); l(8f,12f,11f,15f); l(11f,15f,16f,9f) }
            Glyph.ACTIVITY -> { val p = android.graphics.Path(); p.moveTo(2*k,13*k); p.lineTo(6*k,13*k); p.lineTo(9*k,5*k); p.lineTo(13*k,20*k); p.lineTo(16*k,11*k); p.lineTo(22*k,11*k); c.drawPath(p,line) }
            Glyph.HOME -> { val p = android.graphics.Path().apply { moveTo(3*k,11*k); lineTo(12*k,3*k); lineTo(21*k,11*k); lineTo(19*k,11*k); lineTo(19*k,21*k); lineTo(5*k,21*k); lineTo(5*k,11*k); close() }; c.drawPath(p,line) }
            Glyph.TOOLS -> { r(4f,4f,10f,10f); r(14f,4f,20f,10f); r(4f,14f,10f,20f); r(14f,14f,20f,20f) }
            Glyph.ALERTS -> { c.drawCircle(12*k,12*k,9*k,line); l(12f,7f,12f,13f); c.drawCircle(12*k,17*k,1.1f*k,fill) }
            Glyph.ARROW -> { l(5f,12f,19f,12f); l(14f,7f,19f,12f); l(14f,17f,19f,12f) }
            Glyph.DROPLET -> { val p=android.graphics.Path().apply{moveTo(12*k,2*k); cubicTo(7*k,9*k,5*k,12*k,5*k,16*k); cubicTo(5*k,23*k,19*k,23*k,19*k,16*k); cubicTo(19*k,12*k,17*k,9*k,12*k,2*k)};c.drawPath(p,line) }
            Glyph.WIND -> { c.drawArc(RectF(2*k,5*k,17*k,12*k),190f,170f,false,line); c.drawArc(RectF(6*k,11*k,22*k,18*k),10f,170f,false,line); l(3f,19f,14f,19f) }
            Glyph.REFRESH -> { c.drawArc(RectF(4*k,4*k,20*k,20*k),40f,280f,false,line); l(17f,3f,20f,7f); l(17f,3f,14f,7f) }
        }
    }
}
