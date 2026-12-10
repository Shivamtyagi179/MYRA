package com.myra.domain

/**
 * Conservative local routing for common device commands. It only recognizes a
 * small allowlist; all other phrasing remains a normal AI request.
 */
class DeviceCommandClassifier {
    fun classify(utterance: String): ClassifiedCommand? {
        val normalized = utterance.trim().lowercase().removePrefix("hey myra").trim(' ', ',', '.')
        return when {
            normalized.matches(Regex("open (the )?camera")) -> ClassifiedCommand("open_camera")
            normalized.matches(Regex("open (google )?maps")) -> ClassifiedCommand("open_maps")
            normalized.matches(Regex("open (the )?browser")) -> ClassifiedCommand("open_browser")
            normalized.matches(Regex("open whatsapp")) -> ClassifiedCommand("open_whatsapp")
            normalized.matches(Regex("open instagram")) -> ClassifiedCommand("open_instagram")
            normalized.matches(Regex("open (wi-?fi|wifi) settings")) -> ClassifiedCommand("open_wifi_settings")
            normalized.matches(Regex("open bluetooth settings")) -> ClassifiedCommand("open_bluetooth_settings")
            normalized.matches(Regex("open (battery|storage) settings")) -> ClassifiedCommand("open_device_settings")
            else -> null
        }
    }
}

data class ClassifiedCommand(val toolName: String)
