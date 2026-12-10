package com.myra.app

import android.app.Dialog
import android.content.Context
import android.graphics.Color
import android.graphics.drawable.GradientDrawable
import android.view.Gravity
import android.view.Window
import android.view.WindowManager
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView

/** Visible, cancellable foreground voice session UI. It never implies background listening. */
enum class VoiceState { IDLE, WAKE_DETECTED, LISTENING, PROCESSING, EXECUTING, SPEAKING, ERROR }

class VoiceOverlay(context: Context, private val onCancel: () -> Unit) : Dialog(context) {
    private val title = TextView(context)
    private val detail = TextView(context)
    private val wave = TextView(context)

    init {
        requestWindowFeature(Window.FEATURE_NO_TITLE)
        setCancelable(true)
        setOnCancelListener { onCancel() }
        val cyan = Color.rgb(91, 228, 255)
        val violet = Color.rgb(164, 111, 255)
        val panel = LinearLayout(context).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(dp(30), dp(32), dp(30), dp(28))
            background = GradientDrawable().apply {
                setColor(Color.rgb(12, 18, 37))
                cornerRadius = dp(30).toFloat()
                setStroke(dp(2), cyan)
            }
        }
        panel.addView(TextView(context).apply {
            text = "◉"
            textSize = 76f
            gravity = Gravity.CENTER
            setTextColor(violet)
            contentDescription = "MYRA holographic orb"
        })
        panel.addView(title.apply { textSize = 20f; gravity = Gravity.CENTER; setTextColor(Color.WHITE) })
        panel.addView(detail.apply { textSize = 14f; gravity = Gravity.CENTER; setTextColor(Color.rgb(191, 212, 242)); setPadding(0, dp(8), 0, 0) })
        panel.addView(wave.apply { text = "▁▂▃▄▅▆▅▄▃▂▁"; textSize = 28f; gravity = Gravity.CENTER; setTextColor(cyan); setPadding(0, dp(18), 0, dp(10)) })
        panel.addView(Button(context).apply {
            text = "Cancel"
            isAllCaps = false
            contentDescription = "Cancel MYRA voice session"
            setOnClickListener { onCancel() }
        })
        setContentView(panel)
        setOnShowListener {
            window?.apply {
                setBackgroundDrawableResource(android.R.color.transparent)
                setLayout(WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.WRAP_CONTENT)
                attributes = attributes.apply { dimAmount = .72f }
                addFlags(WindowManager.LayoutParams.FLAG_DIM_BEHIND)
            }
        }
    }

    fun render(state: VoiceState, transcript: String? = null) {
        val copy = when (state) {
            VoiceState.IDLE -> "Ready when you are"
            VoiceState.WAKE_DETECTED -> "Hey MYRA detected"
            VoiceState.LISTENING -> "Listening…"
            VoiceState.PROCESSING -> "Understanding your request…"
            VoiceState.EXECUTING -> "Completing that safely…"
            VoiceState.SPEAKING -> "Speaking…"
            VoiceState.ERROR -> "Voice session needs attention"
        }
        title.text = "MYRA"
        detail.text = if (transcript.isNullOrBlank()) "$copy\nSay a command" else "$copy\n$transcript"
        wave.alpha = if (state == VoiceState.ERROR) .45f else 1f
    }

    private fun dp(value: Int) = (value * context.resources.displayMetrics.density).toInt()
}
