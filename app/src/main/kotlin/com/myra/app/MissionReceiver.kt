package com.myra.app

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent

class MissionReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action != ACTION_MISSION_DUE) return
        val preferences = context.getSharedPreferences("myra", Context.MODE_PRIVATE)
        val missionHistory = (preferences.getString("mission_history", "").orEmpty().split("\\n").filter { it.isNotBlank() } + "${System.currentTimeMillis()}: COMPLETED — scheduled mission reached due time").takeLast(20).joinToString("\\n")
        preferences.edit()
            .putString("mission_state", "COMPLETED")
            .putString("mission_result", "Scheduled mission reached its due time")
            .putString("mission_history", missionHistory)
            .apply()
    }

    companion object { const val ACTION_MISSION_DUE = "com.myra.app.action.MISSION_DUE" }
}
