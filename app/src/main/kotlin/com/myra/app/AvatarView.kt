package com.myra.app

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.LinearGradient
import android.graphics.Paint
import android.graphics.RadialGradient
import android.graphics.Shader
import android.os.SystemClock
import android.view.MotionEvent
import android.view.View
import kotlin.math.min
import kotlin.math.sin

/** Lightweight, dependency-free Concept C neural core for the MYRA home screen. */
class AvatarView(context: Context) : View(context) {
    private companion object { const val IDLE=0; const val LISTENING=1; const val THINKING=2; const val SPEAKING=3; const val ATTENTION=4 }
    private val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { isDither = true }
    private val line = Paint(Paint.ANTI_ALIAS_FLAG).apply { style = Paint.Style.STROKE; strokeCap = Paint.Cap.ROUND }
    private var state = IDLE
    private var pressed = false
    private var rippleAt = 0L
    private var startedAt = SystemClock.uptimeMillis()

    init { isClickable = true; contentDescription = "MYRA artificial intelligence core"; setBackgroundColor(Color.TRANSPARENT) }

    fun setCompanionState(status: String) {
        state = when {
            status.contains("LISTENING", true) -> LISTENING
            status.contains("THINKING", true) || status.contains("PROCESSING", true) -> THINKING
            status.contains("SPEAKING", true) || status.contains("RESPONSE", true) -> SPEAKING
            status.contains("ERROR", true) || status.contains("UNAVAILABLE", true) || status.contains("DENIED", true) -> ATTENTION
            else -> IDLE
        }
        invalidate()
    }

    override fun onAttachedToWindow() { super.onAttachedToWindow(); startedAt = SystemClock.uptimeMillis(); postInvalidateOnAnimation() }
    override fun onDetachedFromWindow() { removeCallbacks(null); super.onDetachedFromWindow() }

    override fun onTouchEvent(event: MotionEvent): Boolean {
        when (event.actionMasked) {
            MotionEvent.ACTION_DOWN -> { pressed=true; rippleAt=SystemClock.uptimeMillis(); performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY); invalidate(); return true }
            MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> { pressed=false; invalidate(); performClick(); return true }
        }
        return true
    }
    override fun performClick(): Boolean { super.performClick(); return true }

    override fun onDraw(canvas: Canvas) {
        super.onDraw(canvas)
        val t=(SystemClock.uptimeMillis()-startedAt)/1000f
        val cx=width/2f; val cy=height*.43f; val unit=min(width,height).toFloat(); val base=unit*.225f
        val stateEnergy=when(state){LISTENING->1.22f;THINKING->1.12f;SPEAKING->1.27f;ATTENTION->1.06f;else->1.08f}
        val breathe=1f+.025f*sin(t*if(state==THINKING)1.6f else .8f); val activity=if(state==IDLE).72f else 1f
        paint.shader=RadialGradient(cx,cy,base*2.9f,intArrayOf((72*activity).toInt().let{Color.argb(it,121,225,223)},Color.TRANSPARENT),floatArrayOf(0f,1f),Shader.TileMode.CLAMP); canvas.drawCircle(cx,cy,base*2.9f,paint); paint.shader=null
        drawEnergyField(canvas,cx,cy,base,t,activity); drawNeuralActivity(canvas,cx,cy,base,t,activity); drawCore(canvas,cx,cy,base*stateEnergy*breathe,t); drawRipple(canvas,cx,cy,base)
        postInvalidateOnAnimation()
    }

    private fun drawEnergyField(canvas: Canvas,cx:Float,cy:Float,base:Float,t:Float,activity:Float) {
        val rotations=floatArrayOf(-.24f,.62f,1.31f); val scales=floatArrayOf(1.46f,1.72f,1.94f)
        rotations.forEachIndexed { index,start ->
            val pulse=1f+.018f*sin(t*(.34f+index*.09f)+index); val rx=base*scales[index]*pulse; val ry=base*(if(index==1).43f else .34f)*pulse
            line.strokeWidth=if(index==0)1.5f else 1f; line.color=Color.argb(if(index==0)56 else (30*activity).toInt(),if(index==1)169 else 121,225,223)
            canvas.save(); canvas.rotate(Math.toDegrees((start+t*(.055f+index*.018f)).toDouble()).toFloat(),cx,cy); canvas.drawOval(cx-rx,cy-ry,cx+rx,cy+ry,line); canvas.restore()
        }
        if(state==LISTENING||state==SPEAKING){val wave=(t%2.6f)/2.6f; line.color=Color.argb(((1f-wave)*70f).toInt(),121,225,223); line.strokeWidth=1.2f; canvas.drawCircle(cx,cy,base*(1.25f+wave*1.2f),line)}
    }

    private fun drawNeuralActivity(canvas: Canvas,cx:Float,cy:Float,base:Float,t:Float,activity:Float) {
        val points=arrayOf(floatArrayOf(-1.22f,-.18f),floatArrayOf(-.83f,-.71f),floatArrayOf(.96f,-.57f),floatArrayOf(1.28f,.08f),floatArrayOf(.78f,.82f),floatArrayOf(-.96f,.78f))
        points.forEachIndexed { index,point ->
            val drift=.025f*sin(t*(.5f+index*.07f)+index); val x=cx+base*(point[0]+drift); val y=cy+base*(point[1]+drift*.6f); val next=points[(index+1)%points.size]
            line.color=Color.argb((26f*activity).toInt(),121,225,223); line.strokeWidth=1f; canvas.drawLine(x,y,cx+base*next[0],cy+base*next[1],line)
            val radius=if(state==THINKING)3.2f+1.2f*sin(t*2f+index) else 2.4f; paint.color=Color.argb((100f*activity).toInt(),121,225,223); canvas.drawCircle(x,y,radius,paint)
        }
    }

    private fun drawCore(canvas: Canvas,cx:Float,cy:Float,radius:Float,t:Float) {
        val top=Color.rgb(231,255,255); val mid=if(state==SPEAKING)Color.rgb(157,221,235) else Color.rgb(121,225,223); val deep=when(state){ATTENTION->Color.rgb(99,69,100);THINKING->Color.rgb(45,70,110);else->Color.rgb(27,43,72)}
        val r=radius*(if(pressed)1.06f else 1f); paint.shader=RadialGradient(cx-radius*.28f,cy-radius*.32f,radius*1.22f,intArrayOf(top,mid,deep,Color.rgb(13,20,34)),floatArrayOf(0f,.18f,.58f,1f),Shader.TileMode.CLAMP); canvas.drawCircle(cx,cy,r,paint); paint.shader=null
        paint.shader=LinearGradient(cx-radius,cy-radius,cx+radius,cy+radius,Color.argb(80,255,255,255),Color.TRANSPARENT,Shader.TileMode.CLAMP); canvas.drawCircle(cx,cy,r,paint); paint.shader=null
        line.color=Color.argb(if(state==ATTENTION)95 else 52,if(state==ATTENTION)255 else 121,if(state==ATTENTION)141 else 225,if(state==ATTENTION)156 else 223); line.strokeWidth=1.2f; canvas.drawCircle(cx,cy,r+3f+2f*sin(t),line)
    }

    private fun drawRipple(canvas: Canvas,cx:Float,cy:Float,base:Float) {
        if(rippleAt==0L)return; val age=(SystemClock.uptimeMillis()-rippleAt)/600f; if(age>=1f)return
        line.color=Color.argb(((1f-age)*100f).toInt(),121,225,223); line.strokeWidth=1.5f; canvas.drawCircle(cx,cy,base*(.7f+age*1.35f),line); postInvalidateOnAnimation()
    }
}
