package com.myra.app

import android.app.Activity
import android.content.Intent
import android.net.Uri
import android.provider.ContactsContract
import android.provider.MediaStore
import android.provider.Settings
import android.provider.AlarmClock
import com.myra.domain.ExecutionResult
import com.myra.domain.ExecutionStatus
import com.myra.domain.ToolRequest

/** The sole Android-Intent gateway for MYRA's allowlisted device actions. */
class AndroidActionExecutor(private val activity: Activity) {
    fun execute(request: ToolRequest): ExecutionResult<String> {
        val intent = intentFor(request) ?: return ExecutionResult(
            ExecutionStatus.VALIDATION_ERROR,
            message = "Unsupported or incomplete device action.",
            operationId = request.operationId,
        )
        if (intent.resolveActivity(activity.packageManager) == null) return ExecutionResult(
            ExecutionStatus.NOT_SUPPORTED,
            message = "No compatible app is installed for this action.",
            operationId = request.operationId,
        )
        return try {
            activity.startActivity(intent)
            ExecutionResult(ExecutionStatus.SUCCESS, successMessage(request.toolName), operationId = request.operationId)
        } catch (_: SecurityException) {
            ExecutionResult(ExecutionStatus.PERMISSION_DENIED, message = "Android denied this action.", operationId = request.operationId)
        } catch (_: Exception) {
            ExecutionResult(ExecutionStatus.EXECUTION_FAILED, message = "Android could not open the requested action.", operationId = request.operationId)
        }
    }

    private fun intentFor(request: ToolRequest): Intent? = when (request.toolName) {
        "open_camera" -> Intent(MediaStore.ACTION_IMAGE_CAPTURE)
        "open_maps" -> Intent(Intent.ACTION_VIEW, Uri.parse("geo:0,0?q=${Uri.encode(request.arguments["query"].orEmpty())}"))
        "open_browser" -> Intent(Intent.ACTION_VIEW, Uri.parse("https://www.google.com/search?q=${Uri.encode(request.arguments["query"].orEmpty())}"))
        "open_phone" -> Intent(Intent.ACTION_DIAL, Uri.parse("tel:${request.arguments["number"].orEmpty()}"))
        "open_contacts" -> Intent(Intent.ACTION_VIEW, ContactsContract.Contacts.CONTENT_URI)
        "compose_message" -> Intent(Intent.ACTION_SENDTO, Uri.parse("smsto:${request.arguments["number"].orEmpty()}"))
        "open_settings" -> Intent(Settings.ACTION_SETTINGS)
        "open_wifi_settings" -> Intent(Settings.ACTION_WIFI_SETTINGS)
        "open_bluetooth_settings" -> Intent(Settings.ACTION_BLUETOOTH_SETTINGS)
        "open_battery_settings" -> Intent(Settings.ACTION_BATTERY_SAVER_SETTINGS)
        "open_storage_settings" -> Intent(Settings.ACTION_INTERNAL_STORAGE_SETTINGS)
        "set_timer" -> request.arguments["seconds"]?.toIntOrNull()?.takeIf { it in 1..86_400 }?.let { seconds ->
            Intent(AlarmClock.ACTION_SET_TIMER).putExtra(AlarmClock.EXTRA_LENGTH, seconds).putExtra(AlarmClock.EXTRA_MESSAGE, "MYRA timer").putExtra(AlarmClock.EXTRA_SKIP_UI, false)
        }
        "open_whatsapp" -> activity.packageManager.getLaunchIntentForPackage("com.whatsapp")
        "open_instagram" -> activity.packageManager.getLaunchIntentForPackage("com.instagram.android")
        else -> null
    }

    private fun successMessage(toolName: String) = when (toolName) {
        "open_camera" -> "Opening camera."
        "open_maps" -> "Opening Maps."
        "open_whatsapp" -> "Opening WhatsApp."
        "open_instagram" -> "Opening Instagram."
        "open_phone" -> "Opening the dialer for your review."
        "compose_message" -> "Opening a message draft for your review."
        "set_timer" -> "Opening the system timer for your review."
        else -> "Opening the requested Android screen."
    }
}
