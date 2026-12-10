package com.myra.app

import java.util.concurrent.TimeUnit

/** Handles safe, unambiguous relative reminder phrases without sending them to an AI service. */
object ReminderParser {
    data class ParsedReminder(val text: String, val dueAt: Long)

    fun parse(input: String, now: Long = System.currentTimeMillis()): ParsedReminder? {
        val match = Regex("""^\\s*(?:remind me to|remind me)\\s+(.+?)\\s+in\\s+(\\d+)\\s*(minutes?|mins?|hours?|hrs?|days?)\\s*[.!]?\\s*$""", RegexOption.IGNORE_CASE).matchEntire(input)
            ?: return null
        val text = match.groupValues[1].trim()
        val amount = match.groupValues[2].toLongOrNull()?.coerceIn(1, 365) ?: return null
        val unit = match.groupValues[3].lowercase()
        val delay = when {
            unit.startsWith("min") -> TimeUnit.MINUTES.toMillis(amount)
            unit.startsWith("hour") || unit.startsWith("hr") -> TimeUnit.HOURS.toMillis(amount)
            else -> TimeUnit.DAYS.toMillis(amount)
        }
        return text.takeIf { it.isNotBlank() }?.let { ParsedReminder(it, now + delay) }
    }
}
