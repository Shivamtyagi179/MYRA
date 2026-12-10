package com.myra.app

import android.content.Context
import android.content.Intent
import android.os.Bundle
import android.service.voice.VoiceInteractionService
import android.service.voice.VoiceInteractionSession
import android.service.voice.VoiceInteractionSessionService

/**
 * Android's assistant-role entry point. The system owns activation and keeps
 * the selected service lightweight. This class deliberately does not create a
 * hidden microphone loop or claim that an OEM will recognize a custom hotword.
 */
class MyraVoiceInteractionService : VoiceInteractionService() {
    override fun onReady() {
        super.onReady()
        active = this
    }

    override fun onShutdown() {
        if (active === this) active = null
        super.onShutdown()
    }

    override fun onLaunchVoiceAssistFromKeyguard() = launchMyraVoiceUi()

    private fun launchMyraVoiceUi() {
        startActivity(Intent(this, MainActivity::class.java).apply {
            action = MainActivity.ACTION_ASSISTANT_VOICE
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP)
        })
    }

    companion object {
        private const val EXTRA_WAKE_DETECTED = "wake_detected"
        @Volatile private var active: MyraVoiceInteractionService? = null

        /** Called only after the on-device detector fires. Returns false when MYRA is not active Assistant. */
        fun showWakeSession(): Boolean {
            val service = active ?: return false
            return runCatching {
                service.showSession(Bundle().apply { putBoolean(EXTRA_WAKE_DETECTED, true) }, VoiceInteractionSession.SHOW_WITH_ASSIST)
                true
            }.getOrDefault(false)
        }

        fun isWakeSession(args: Bundle?) = args?.getBoolean(EXTRA_WAKE_DETECTED, false) == true
    }
}

class MyraVoiceSessionService : VoiceInteractionSessionService() {
    override fun onNewSession(args: Bundle?): VoiceInteractionSession = MyraVoiceSession(this)
}

private class MyraVoiceSession(private val appContext: Context) : VoiceInteractionSession(appContext) {
    override fun onShow(args: Bundle?, showFlags: Int) {
        super.onShow(args, showFlags)
        startAssistantActivity(Intent(appContext, MainActivity::class.java).apply {
            action = if (MyraVoiceInteractionService.isWakeSession(args)) MainActivity.ACTION_ASSISTANT_WAKE else MainActivity.ACTION_ASSISTANT_VOICE
        })
    }
}
