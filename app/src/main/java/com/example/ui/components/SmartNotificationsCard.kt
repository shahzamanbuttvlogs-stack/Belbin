package com.example.ui.components

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Send
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.notifications.NotificationHelper

private data class ReminderTimePreset(
    val label: String,
    val hour: Int,
    val minute: Int
)

private val REMINDER_TIME_PRESETS = listOf(
    ReminderTimePreset("08:00 AM", 8, 0),
    ReminderTimePreset("09:00 AM", 9, 0),
    ReminderTimePreset("06:00 PM", 18, 0),
    ReminderTimePreset("09:00 PM", 21, 0)
)

@Composable
fun SmartNotificationsCard(
    reminderConfig: NotificationHelper.DailyReminderConfig,
    onSendInstantNotification: (title: String, message: String) -> Boolean,
    onScheduleDailyReminder: (hour: Int, minute: Int, message: String) -> Unit,
    onCancelDailyReminder: () -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var hasPermission by remember {
        mutableStateOf(NotificationHelper.hasNotificationPermission(context))
    }
    var selectedHour by rememberSaveable(reminderConfig.hour) { mutableIntStateOf(reminderConfig.hour) }
    var selectedMinute by rememberSaveable(reminderConfig.minute) { mutableIntStateOf(reminderConfig.minute) }
    var reminderMessage by rememberSaveable(reminderConfig.message) {
        mutableStateOf(reminderConfig.message)
    }

    var pendingActionAfterGrant by remember { mutableStateOf<(() -> Unit)?>(null) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasPermission = granted || NotificationHelper.hasNotificationPermission(context)
        if (hasPermission) {
            pendingActionAfterGrant?.invoke()
            pendingActionAfterGrant = null
        } else {
            pendingActionAfterGrant = null
            onShowMessage("Phone settings ya dialog se Notification permission allow karein.")
        }
    }

    fun runWithNotificationPermission(action: () -> Unit) {
        if (NotificationHelper.hasNotificationPermission(context)) {
            hasPermission = true
            action()
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            pendingActionAfterGrant = action
            permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            onShowMessage("System settings mein notifications enable karein.")
        }
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = modifier
            .fillMaxWidth()
            .testTag("notifications_card")
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.NotificationsActive,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.primary
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Column {
                        Text(
                            text = "Smart Growth Notifications",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Daily study alerts, team check-ins & focus alerts",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
                Switch(
                    checked = reminderConfig.enabled,
                    onCheckedChange = { shouldEnable ->
                        if (shouldEnable) {
                            runWithNotificationPermission {
                                onScheduleDailyReminder(
                                    selectedHour,
                                    selectedMinute,
                                    reminderMessage.ifBlank {
                                        "Ali & Ustad: Boss! Aaj ke top 3 kaam aur study session shuru karein."
                                    }
                                )
                                onShowMessage(
                                    "Daily reminder %02d:%02d par set ho gaya!".format(
                                        selectedHour,
                                        selectedMinute
                                    )
                                )
                            }
                        } else {
                            onCancelDailyReminder()
                            onShowMessage("Daily reminder band kar diya gaya.")
                        }
                    },
                    modifier = Modifier.testTag("daily_reminder_switch")
                )
            }

            if (!hasPermission) {
                Spacer(modifier = Modifier.height(10.dp))
                Surface(
                    color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.55f),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(10.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "Notifications allow karein taake team alerts mil sakein.",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        OutlinedButton(
                            onClick = { runWithNotificationPermission {} },
                            modifier = Modifier.testTag("grant_notifications_button")
                        ) {
                            Text("Allow", style = MaterialTheme.typography.labelSmall)
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                items(REMINDER_TIME_PRESETS) { preset ->
                    val isSelected = selectedHour == preset.hour && selectedMinute == preset.minute
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            selectedHour = preset.hour
                            selectedMinute = preset.minute
                            if (reminderConfig.enabled) {
                                runWithNotificationPermission {
                                    onScheduleDailyReminder(
                                        preset.hour,
                                        preset.minute,
                                        reminderMessage
                                    )
                                    onShowMessage("Reminder time ${preset.label} par update ho gaya.")
                                }
                            }
                        },
                        leadingIcon = {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                modifier = Modifier.size(15.dp)
                            )
                        },
                        label = { Text(preset.label, style = MaterialTheme.typography.labelSmall) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            OutlinedTextField(
                value = reminderMessage,
                onValueChange = { reminderMessage = it },
                label = { Text("Reminder Message") },
                shape = RoundedCornerShape(14.dp),
                minLines = 2,
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("reminder_message_input")
            )

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        runWithNotificationPermission {
                            val sent = onSendInstantNotification(
                                "Meri Growth Team • Live Check-In",
                                reminderMessage.ifBlank {
                                    "Bilal & Ali: Boss! Aaj 25 min focus aur ek smart step lena mat bhoolna."
                                }
                            )
                            if (sent) {
                                onShowMessage("Notification phone par bhej diya gaya! Top bar check karein.")
                            } else {
                                onShowMessage("Notification permission allow nahi hai.")
                            }
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("send_test_notification_button")
                ) {
                    Icon(Icons.Rounded.Send, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Send Test Alert")
                }

                OutlinedButton(
                    onClick = {
                        runWithNotificationPermission {
                            onScheduleDailyReminder(
                                selectedHour,
                                selectedMinute,
                                reminderMessage.ifBlank {
                                    "Ali & Ustad: Boss! Aaj ke top 3 kaam aur study block shuru karein."
                                }
                            )
                            onShowMessage(
                                "Daily alert %02d:%02d par active ho gaya!".format(
                                    selectedHour,
                                    selectedMinute
                                )
                            )
                        }
                    },
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.testTag("save_daily_reminder_button")
                ) {
                    Text(if (reminderConfig.enabled) "Update Time" else "Save Daily")
                }
            }
        }
    }
}
