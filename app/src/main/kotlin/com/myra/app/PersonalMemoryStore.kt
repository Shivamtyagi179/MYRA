package com.myra.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

data class Reminder(val id: String, val text: String, val dueAt: Long)

/** Private, device-local profile facts and reminder records. No data leaves the phone. */
class PersonalMemoryStore(context: Context) {
    private val preferences = context.getSharedPreferences("myra_personal_memory", Context.MODE_PRIVATE)

    fun profile(): String = preferences.getString(PROFILE, "").orEmpty()

    fun saveProfile(value: String) = preferences.edit().putString(PROFILE, value.trim().take(280)).apply()

    fun reminders(): List<Reminder> = runCatching {
        val raw = JSONArray(preferences.getString(REMINDERS, "[]"))
        (0 until raw.length()).map { index ->
            raw.getJSONObject(index).let { Reminder(it.getString("id"), it.getString("text"), it.getLong("dueAt")) }
        }.sortedBy { it.dueAt }
    }.getOrDefault(emptyList())

    fun addReminder(text: String, dueAt: Long): Reminder {
        val reminder = Reminder(UUID.randomUUID().toString(), text.trim().take(180), dueAt)
        write(reminders().filter { it.dueAt > System.currentTimeMillis() }.plus(reminder))
        return reminder
    }

    fun removeReminder(id: String) = write(reminders().filterNot { it.id == id })

    private fun write(items: List<Reminder>) {
        val raw = JSONArray()
        items.forEach { item -> raw.put(JSONObject().put("id", item.id).put("text", item.text).put("dueAt", item.dueAt)) }
        preferences.edit().putString(REMINDERS, raw.toString()).apply()
    }

    private companion object { const val PROFILE = "profile"; const val REMINDERS = "reminders" }
}
