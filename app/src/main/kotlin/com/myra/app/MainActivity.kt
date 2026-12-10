package com.myra.app

import android.os.Bundle
import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import java.text.DateFormat
import java.util.Date

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            val memory = remember { PersonalMemoryStore(this) }
            val scheduler = remember { ReminderScheduler(this) }
            var profile by remember { mutableStateOf(memory.profile()) }
            var reminderInput by remember { mutableStateOf("") }
            var feedback by remember { mutableStateOf("MYRA keeps these details only on this device.") }
            var reminders by remember { mutableStateOf(memory.reminders()) }
            val notificationPermission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
                if (!granted) feedback = "Reminder saved, but notification permission is needed to alert you."
            }
            MaterialTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    LazyColumn(modifier = Modifier.fillMaxSize().padding(20.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        item {
                            Text("MYRA", style = MaterialTheme.typography.displaySmall)
                            Text("Private memory & smart reminders", style = MaterialTheme.typography.titleMedium)
                            Spacer(Modifier.height(8.dp))
                            OutlinedTextField(profile, { profile = it }, modifier = Modifier.fillMaxWidth(), label = { Text("About you / preferences") }, supportingText = { Text("Example: I prefer Hindi replies and study at 8 PM.") })
                            Button(onClick = { memory.saveProfile(profile); feedback = "Your local memory was saved." }) { Text("Save memory") }
                        }
                        item {
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(16.dp)) {
                                    Text("Create a reminder", style = MaterialTheme.typography.titleLarge)
                                    OutlinedTextField(reminderInput, { reminderInput = it }, modifier = Modifier.fillMaxWidth(), label = { Text("Say it naturally") }, supportingText = { Text("Example: Remind me to call Mom in 30 minutes") })
                                    Button(onClick = {
                                        val parsed = ReminderParser.parse(reminderInput)
                                        if (parsed == null) feedback = "Try: Remind me to submit my form in 2 hours."
                                        else {
                                            val reminder = memory.addReminder(parsed.text, parsed.dueAt)
                                            scheduler.schedule(reminder)
                                            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                                            reminders = memory.reminders(); reminderInput = ""; feedback = "Reminder scheduled for ${DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(parsed.dueAt))}."
                                        }
                                    }) { Text("Save reminder") }
                                }
                            }
                            Text(feedback, style = MaterialTheme.typography.bodyMedium)
                        }
                        item { Text("Upcoming reminders", style = MaterialTheme.typography.titleLarge) }
                        if (reminders.isEmpty()) item { Text("No upcoming reminders yet.") }
                        items(reminders, key = { it.id }) { reminder ->
                            Card(modifier = Modifier.fillMaxWidth()) {
                                Column(Modifier.padding(16.dp)) {
                                    Text(reminder.text, style = MaterialTheme.typography.titleMedium)
                                    Text(DateFormat.getDateTimeInstance(DateFormat.SHORT, DateFormat.SHORT).format(Date(reminder.dueAt)))
                                    Button(onClick = { scheduler.cancel(reminder); memory.removeReminder(reminder.id); reminders = memory.reminders() }) { Text("Remove") }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

