package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import android.provider.AlarmClock
import android.provider.CalendarContract
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.PlayCircle
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.ConnectedAppEntity
import com.example.notifications.NotificationHelper
import com.example.ui.EmailDraftUiState
import com.example.ui.RoutineUiState
import com.example.ui.components.SmartNotificationsCard
import kotlinx.coroutines.launch

private val EMAIL_TEMPLATES = listOf(
    "Study Check-in to Myself",
    "Teacher / Mentor Question",
    "Freelance Client Pitch",
    "Course / Internship Inquiry"
)

@Composable
fun AutomationHubScreen(
    selectedSubject: String,
    connectedApps: List<ConnectedAppEntity>,
    emailDraftState: EmailDraftUiState,
    routineState: RoutineUiState,
    reminderConfig: NotificationHelper.DailyReminderConfig,
    isNightTheme: Boolean,
    onToggleTheme: () -> Unit,
    onSendInstantNotification: (title: String, message: String) -> Boolean,
    onScheduleDailyReminder: (hour: Int, minute: Int, message: String) -> Unit,
    onCancelDailyReminder: () -> Unit,
    onToggleAppConnection: (ConnectedAppEntity) -> Unit,
    onUpdateAppConfig: (ConnectedAppEntity, String) -> Unit,
    onDraftGmail: (templateType: String, goal: String) -> Unit,
    onBuildRoutine: (preferredTime: String, goal: String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()

    val savedGmail = connectedApps.firstOrNull { it.appId == "gmail" }?.configValue.orEmpty()
    var recipientEmail by rememberSaveable(savedGmail) { mutableStateOf(savedGmail) }
    var selectedTemplate by rememberSaveable { mutableStateOf(EMAIL_TEMPLATES.first()) }
    var emailGoal by rememberSaveable { mutableStateOf("") }

    var routineGoal by rememberSaveable { mutableStateOf("Daily 1 hour $selectedSubject practice") }
    var routineTime by rememberSaveable { mutableStateOf("08:00") }

    fun launchGmailCompose(to: String, subject: String, body: String) {
        val intent = Intent(Intent.ACTION_SENDTO).apply {
            data = Uri.parse("mailto:${Uri.encode(to.trim())}")
            putExtra(Intent.EXTRA_SUBJECT, subject)
            putExtra(Intent.EXTRA_TEXT, body)
        }
        try {
            context.startActivity(Intent.createChooser(intent, "Open Gmail"))
        } catch (_: Exception) {
            scope.launch { snackbarHostState.showSnackbar("Phone par Email / Gmail app nahi mili.") }
        }
    }

    fun launchCalendarEvent(title: String, notes: String) {
        val now = System.currentTimeMillis()
        val intent = Intent(Intent.ACTION_INSERT).apply {
            data = CalendarContract.Events.CONTENT_URI
            putExtra(CalendarContract.Events.TITLE, title)
            putExtra(CalendarContract.Events.DESCRIPTION, notes)
            putExtra(CalendarContract.EXTRA_EVENT_BEGIN_TIME, now + 3_600_000L)
            putExtra(CalendarContract.EXTRA_EVENT_END_TIME, now + 7_200_000L)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            scope.launch { snackbarHostState.showSnackbar("Calendar app open nahi ho saki.") }
        }
    }

    fun launchStudyAlarm(hour: Int, minute: Int, label: String) {
        val intent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
            putExtra(AlarmClock.EXTRA_HOUR, hour)
            putExtra(AlarmClock.EXTRA_MINUTES, minute)
            putExtra(AlarmClock.EXTRA_MESSAGE, label)
        }
        try {
            context.startActivity(intent)
        } catch (_: Exception) {
            scope.launch { snackbarHostState.showSnackbar("Alarm / Clock app open nahi ho saki.") }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 820.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                item(key = "auto_header") {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.automation_hub_title),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stringResource(R.string.automation_hub_subtitle),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(onClick = onToggleTheme) {
                            Icon(
                                imageVector = if (isNightTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                contentDescription = stringResource(R.string.toggle_theme_cd),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }

                // 0. Smart Notifications & Daily Reminders
                item(key = "smart_notifications_card") {
                    SmartNotificationsCard(
                        reminderConfig = reminderConfig,
                        onSendInstantNotification = onSendInstantNotification,
                        onScheduleDailyReminder = onScheduleDailyReminder,
                        onCancelDailyReminder = onCancelDailyReminder,
                        onShowMessage = { msg ->
                            scope.launch { snackbarHostState.showSnackbar(msg) }
                        }
                    )
                }

                // 1. Connected Apps Strip
                item(key = "connected_apps_card") {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Attached Apps (One-Tap Bridges)",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold
                            )
                            Spacer(modifier = Modifier.height(4.dp))
                            Text(
                                text = "In apps ko connect rakh kar Gmail, Calendar, Alarms aur YouTube study automate karein:",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Spacer(modifier = Modifier.height(10.dp))

                            connectedApps.forEach { app ->
                                val icon = when (app.appId) {
                                    "gmail" -> Icons.Rounded.Email
                                    "calendar" -> Icons.Rounded.CalendarMonth
                                    "alarm" -> Icons.Rounded.Alarm
                                    "whatsapp" -> Icons.Rounded.Share
                                    else -> Icons.Rounded.PlayCircle
                                }
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 6.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        modifier = Modifier.weight(1f)
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .size(36.dp)
                                                .clip(RoundedCornerShape(10.dp))
                                                .background(MaterialTheme.colorScheme.primaryContainer),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Icon(
                                                imageVector = icon,
                                                contentDescription = app.displayName,
                                                tint = MaterialTheme.colorScheme.primary,
                                                modifier = Modifier.size(19.dp)
                                            )
                                        }
                                        Spacer(modifier = Modifier.width(10.dp))
                                        Column {
                                            Text(
                                                text = app.displayName,
                                                style = MaterialTheme.typography.titleSmall
                                            )
                                            Text(
                                                text = if (app.isConnected) "Attached & Ready" else "Paused",
                                                style = MaterialTheme.typography.labelSmall,
                                                color = if (app.isConnected) {
                                                    MaterialTheme.colorScheme.primary
                                                } else {
                                                    MaterialTheme.colorScheme.onSurfaceVariant
                                                }
                                            )
                                        }
                                    }

                                    Switch(
                                        checked = app.isConnected,
                                        onCheckedChange = { onToggleAppConnection(app) }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))
                            OutlinedButton(
                                onClick = {
                                    val query = Uri.encode("$selectedSubject beginner tutorial urdu")
                                    val ytIntent = Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse("https://www.youtube.com/results?search_query=$query")
                                    )
                                    try {
                                        context.startActivity(ytIntent)
                                    } catch (_: Exception) {
                                        scope.launch { snackbarHostState.showSnackbar("Browser / YouTube nahi khul saka.") }
                                    }
                                },
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Rounded.PlayCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("YouTube Par '$selectedSubject' Lessons Kholo")
                            }
                        }
                    }
                }

                // 2. Gmail AI Auto-Drafter
                item(key = "gmail_drafter_card") {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    Icons.Rounded.Email,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Gmail AI Auto-Drafter",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))

                            OutlinedTextField(
                                value = recipientEmail,
                                onValueChange = {
                                    recipientEmail = it
                                    connectedApps.firstOrNull { app -> app.appId == "gmail" }?.let { gmailApp ->
                                        onUpdateAppConfig(gmailApp, it)
                                    }
                                },
                                label = { Text("Default Gmail / Recipient (Optional)") },
                                placeholder = { Text("example@gmail.com") },
                                singleLine = true,
                                shape = RoundedCornerShape(14.dp),
                                modifier = Modifier.fillMaxWidth()
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                items(EMAIL_TEMPLATES) { template ->
                                    FilterChip(
                                        selected = template == selectedTemplate,
                                        onClick = { selectedTemplate = template },
                                        label = { Text(template, style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            OutlinedTextField(
                                value = emailGoal,
                                onValueChange = { emailGoal = it },
                                placeholder = { Text("Email ka maqsad likhein (e.g. Teacher se assignment extension ya client ko proposal)…") },
                                shape = RoundedCornerShape(14.dp),
                                minLines = 2,
                                maxLines = 3,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("gmail_goal_input")
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            Button(
                                onClick = { onDraftGmail(selectedTemplate, emailGoal) },
                                enabled = emailGoal.isNotBlank() && emailDraftState !is EmailDraftUiState.Loading,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("draft_gmail_button")
                            ) {
                                if (emailDraftState is EmailDraftUiState.Loading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = Color.White
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Email likhi ja rahi hai…")
                                } else {
                                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("AI Se Gmail Draft Banao")
                                }
                            }

                            if (emailDraftState is EmailDraftUiState.Ready) {
                                Spacer(modifier = Modifier.height(12.dp))
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.background,
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = "Subject: ${emailDraftState.subject}",
                                            style = MaterialTheme.typography.titleSmall,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Spacer(modifier = Modifier.height(6.dp))
                                        Text(
                                            text = emailDraftState.body,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))
                                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                            Button(
                                                onClick = {
                                                    launchGmailCompose(
                                                        recipientEmail,
                                                        emailDraftState.subject,
                                                        emailDraftState.body
                                                    )
                                                },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                                                Spacer(modifier = Modifier.width(6.dp))
                                                Text("Open in Gmail")
                                            }
                                            OutlinedButton(
                                                onClick = {
                                                    clipboard.setText(
                                                        AnnotatedString("${emailDraftState.subject}\n\n${emailDraftState.body}")
                                                    )
                                                    scope.launch { snackbarHostState.showSnackbar("Email copied!") }
                                                }
                                            ) {
                                                Icon(Icons.Rounded.ContentCopy, contentDescription = "Copy", modifier = Modifier.size(16.dp))
                                            }
                                        }
                                    }
                                }
                            } else if (emailDraftState is EmailDraftUiState.Error) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = emailDraftState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }

                // 3. One-Tap Study Routine Automator (Calendar + Alarm + Gmail)
                item(key = "study_routine_automator") {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Rounded.Bolt, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Study Auto-Pilot (Calendar + Alarm + Gmail)",
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                            }
                            Spacer(modifier = Modifier.height(8.dp))

                            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = routineGoal,
                                    onValueChange = { routineGoal = it },
                                    label = { Text("Study Goal") },
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(1.7f)
                                )
                                OutlinedTextField(
                                    value = routineTime,
                                    onValueChange = { routineTime = it },
                                    label = { Text("Time") },
                                    singleLine = true,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier.weight(0.9f)
                                )
                            }

                            Spacer(modifier = Modifier.height(10.dp))

                            Button(
                                onClick = { onBuildRoutine(routineTime, routineGoal) },
                                enabled = routineGoal.isNotBlank() && routineState !is RoutineUiState.Loading,
                                shape = RoundedCornerShape(12.dp),
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                if (routineState is RoutineUiState.Loading) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(18.dp),
                                        strokeWidth = 2.dp,
                                        color = Color.White
                                    )
                                    Spacer(modifier = Modifier.width(8.dp))
                                    Text("Routine ban rahi hai…")
                                } else {
                                    Icon(Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                                    Spacer(modifier = Modifier.width(6.dp))
                                    Text("Generate Automated Routine")
                                }
                            }

                            if (routineState is RoutineUiState.Ready) {
                                val r = routineState.routine
                                Spacer(modifier = Modifier.height(12.dp))
                                Surface(
                                    shape = RoundedCornerShape(14.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                                ) {
                                    Column(modifier = Modifier.padding(12.dp)) {
                                        Text(
                                            text = r.summaryTitle,
                                            style = MaterialTheme.typography.titleSmall,
                                            fontWeight = FontWeight.Bold
                                        )
                                        Spacer(modifier = Modifier.height(4.dp))
                                        Text(
                                            text = r.calendarNotes,
                                            style = MaterialTheme.typography.bodySmall
                                        )
                                        Spacer(modifier = Modifier.height(10.dp))

                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                                        ) {
                                            OutlinedButton(
                                                onClick = { launchCalendarEvent(r.calendarEventTitle, r.calendarNotes) },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Rounded.CalendarMonth, contentDescription = null, modifier = Modifier.size(15.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Calendar", maxLines = 1)
                                            }
                                            OutlinedButton(
                                                onClick = { launchStudyAlarm(r.alarmHour, r.alarmMinute, r.calendarEventTitle) },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Rounded.Alarm, contentDescription = null, modifier = Modifier.size(15.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Alarm", maxLines = 1)
                                            }
                                            OutlinedButton(
                                                onClick = { launchGmailCompose(recipientEmail, r.emailSubject, r.emailBody) },
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Icon(Icons.Rounded.Email, contentDescription = null, modifier = Modifier.size(15.dp))
                                                Spacer(modifier = Modifier.width(4.dp))
                                                Text("Gmail", maxLines = 1)
                                            }
                                        }
                                    }
                                }
                            } else if (routineState is RoutineUiState.Error) {
                                Spacer(modifier = Modifier.height(8.dp))
                                Text(
                                    text = routineState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
