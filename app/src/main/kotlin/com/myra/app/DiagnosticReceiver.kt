package com.myra.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

/** Receiver performs a small app-accessible health snapshot only; no microphone, location, or file scanning. */
class DiagnosticReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == ACTION_DUE) IntelligenceStore(context).scanPhone()
    }
    companion object { const val ACTION_DUE = "com.myra.app.action.DIAGNOSTIC_DUE" }
}
