package com.myra.app

import android.Manifest
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.content.pm.ServiceInfo
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import ai.picovoice.porcupine.PorcupineManager
import java.util.concurrent.atomic.AtomicBoolean

/**
 * User-opted-in, disclosed ambient detector. This owns only keyword spotting;
 * it never performs STT or executes commands. On a genuine callback it releases
 * the microphone before asking the selected Assistant service to show a session.
 */
class WakeWordService : Service() {
    private var manager: PorcupineManager? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private val handlingWake = AtomicBoolean(false)

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (!WakeWordConfiguration.isEnabledByUser(this)) {
            stopSelf()
            return START_NOT_STICKY
        }
        startDisclosedForeground()
        startDetector()
        return START_NOT_STICKY // Android must never resurrect microphone capture without a fresh opt-in.
    }

    private fun startDetector() {
        if (manager != null || handlingWake.get()) return
        when (val readiness = WakeWordConfiguration.readiness(this)) {
            is WakeReadiness.Ready -> Unit
            is WakeReadiness.Blocked -> {
                WakeWordConfiguration.recordProblem(this, readiness.reason)
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return
            }
        }
        if (checkSelfPermission(Manifest.permission.RECORD_AUDIO) != PackageManager.PERMISSION_GRANTED) {
            WakeWordConfiguration.recordProblem(this, "Microphone permission is not granted.")
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return
        }
        runCatching {
            PorcupineManager.Builder()
                .setAccessKey(WakeWordCredentialStore(this).read() ?: error("Client Picovoice AccessKey is not configured."))
                .setKeywordPath(WakeWordConfiguration.KEYWORD_ASSET_PATH)
                .setSensitivity(WakeWordConfiguration.SENSITIVITY)
                .build(applicationContext) { _ -> onWakeDetected() }
                .also { created -> manager = created; created.start() }
        }.onFailure { failure ->
            WakeWordConfiguration.recordProblem(this, "Wake engine failed: ${failure.message?.take(160) ?: failure.javaClass.simpleName}")
            releaseDetector()
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
        }
    }

    private fun onWakeDetected() {
        if (!handlingWake.compareAndSet(false, true)) return
        releaseDetector() // SpeechRecognizer gets exclusive microphone access next.
        mainHandler.post {
            val shown = MyraVoiceInteractionService.showWakeSession()
            if (!shown) {
                WakeWordConfiguration.recordProblem(this, "MYRA is no longer the active Android Assistant; wake session was not shown.")
                handlingWake.set(false)
                scheduleRearm()
            }
        }
    }

    private fun scheduleRearm() {
        if (!WakeWordConfiguration.isEnabledByUser(this)) return
        mainHandler.postDelayed({
            handlingWake.set(false)
            startDetector()
        }, REARM_DELAY_MS)
    }

    private fun releaseDetector() {
        val active = manager ?: return
        manager = null
        runCatching { active.stop() }
        runCatching { active.delete() }
    }

    private fun startDisclosedForeground() {
        val notification = ambientNotification()
        // The microphone foreground-service type constant is available from
        // Android 11. Android 10 still receives a disclosed foreground service
        // through the two-argument API below.
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            startForeground(NOTIFICATION_ID, notification, ServiceInfo.FOREGROUND_SERVICE_TYPE_MICROPHONE)
        } else startForeground(NOTIFICATION_ID, notification)
    }

    private fun ambientNotification(): Notification {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(NotificationChannel(CHANNEL_ID, "MYRA ambient listening", NotificationManager.IMPORTANCE_LOW).apply {
            description = "Visible while MYRA listens locally for the user-enabled Hey MYRA wake word."
        })
        val pending = PendingIntent.getActivity(this, 0, Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_CLEAR_TOP or Intent.FLAG_ACTIVITY_SINGLE_TOP
        }, PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE)
        return Notification.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.myra_icon_legacy)
            .setContentTitle("MYRA ambient listening")
            .setContentText("Listening locally for “Hey MYRA”")
            .setContentIntent(pending)
            .setOngoing(true)
            .build()
    }

    override fun onDestroy() {
        mainHandler.removeCallbacksAndMessages(null)
        releaseDetector()
        super.onDestroy()
    }

    companion object {
        private const val CHANNEL_ID = "myra_ambient_wake"
        private const val NOTIFICATION_ID = 4107
        private const val REARM_DELAY_MS = 1_200L

        fun start(context: Context) {
            context.startForegroundService(Intent(context, WakeWordService::class.java))
        }

        fun pause(context: Context) {
            context.stopService(Intent(context, WakeWordService::class.java))
        }

        fun rearmAfterVoice(context: Context) {
            if (WakeWordConfiguration.isEnabledByUser(context)) start(context)
        }
    }
}

sealed interface WakeReadiness {
    data object Ready : WakeReadiness
    data class Blocked(val reason: String) : WakeReadiness
}

object WakeWordConfiguration {
    const val KEYWORD_ASSET_PATH = "wakeword/hey_myra.ppn"
    const val SENSITIVITY = 0.62f
    private const val PREFS = "myra"
    private const val ENABLED = "ambient_wake_enabled"
    private const val LAST_PROBLEM = "ambient_wake_problem"

    fun readiness(context: Context): WakeReadiness = when {
        WakeWordCredentialStore(context).read().isNullOrBlank() -> WakeReadiness.Blocked("Client Picovoice AccessKey is not configured.")
        !hasKeywordAsset(context) -> WakeReadiness.Blocked("Client Hey MYRA keyword model is missing: $KEYWORD_ASSET_PATH")
        else -> WakeReadiness.Ready
    }

    fun hasKeywordAsset(context: Context) = runCatching { context.assets.open(KEYWORD_ASSET_PATH).close(); true }.getOrDefault(false)
    fun isEnabledByUser(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(ENABLED, false)
    fun setEnabledByUser(context: Context, enabled: Boolean) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putBoolean(ENABLED, enabled).apply()
    fun lastProblem(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(LAST_PROBLEM, null)
    fun recordProblem(context: Context, problem: String) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(LAST_PROBLEM, problem).apply()
    fun clearProblem(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().remove(LAST_PROBLEM).apply()
}
