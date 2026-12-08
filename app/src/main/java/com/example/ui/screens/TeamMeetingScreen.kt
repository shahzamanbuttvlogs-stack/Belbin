package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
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
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeOff
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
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
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.local.MeetingEntryEntity
import com.example.model.MeetingStep
import com.example.model.TeamRole
import com.example.ui.LiveCallPhase
import com.example.ui.LiveCallUiState
import com.example.ui.MeetingUiState
import com.example.ui.components.CircularHudMicButton
import com.example.ui.components.HolographicParticleCore
import com.example.ui.components.TerminateHudButton
import com.example.ui.components.chamferedHudShape
import com.example.ui.theme.CyberCyanGlow
import com.example.ui.theme.CyberCyanPrimary
import com.example.ui.theme.CyberHudSurface
import com.example.ui.theme.CyberTextPrimary
import com.example.ui.theme.CyberTextSecondary
import kotlinx.coroutines.launch

private val QUICK_MEETING_DECISIONS = listOf(
    "Main 0 investment se kaunsi skill seekh kar pehle mahine kamai shuru karoon?",
    "Mere paas 5,000 PKR hain, chota local ya online kaam kaise start karoon?",
    "Freelancing seekhoon ya WhatsApp par local products sell karoon?"
)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun TeamMeetingScreen(
    entries: List<MeetingEntryEntity>,
    meetingUiState: MeetingUiState,
    liveCallState: LiveCallUiState,
    speakingKey: String?,
    onToggleSpeak: (key: String, text: String) -> Unit,
    onStartTextMeeting: (String) -> Unit,
    onStartLiveVoiceMeeting: (String) -> Unit,
    onOpenLiveCallStage: () -> Unit,
    onToggleLiveCallMute: () -> Unit,
    onStartLiveMic: () -> Unit,
    onStopLiveMic: (String) -> Unit,
    onTerminateLiveCall: () -> Unit,
    onResetMeeting: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var decisionInput by rememberSaveable { mutableStateOf("") }
    val listState = rememberLazyListState()
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val clipboard = LocalClipboardManager.current
    val isRunning = meetingUiState is MeetingUiState.Running

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onStartLiveMic()
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("Live voice baat karne ke liye Mic permission dein.")
            }
        }
    }

    fun handleMicToggle() {
        if (liveCallState.phase == LiveCallPhase.BOSS_RECORDING) {
            onStopLiveMic(decisionInput.ifBlank { "Live Voice Team Discussion" })
        } else {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.RECORD_AUDIO
            ) == PackageManager.PERMISSION_GRANTED
            if (granted) {
                onStartLiveMic()
            } else {
                micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
            }
        }
    }

    LaunchedEffect(entries.size, meetingUiState) {
        if (entries.isNotEmpty() || isRunning) {
            val targetIndex = entries.size + (if (isRunning) 1 else 0)
            if (targetIndex > 0) {
                listState.animateScrollToItem(targetIndex)
            }
        }
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.surface,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                ),
                navigationIcon = {
                    IconButton(
                        onClick = onBack,
                        modifier = Modifier.testTag("meeting_back_button")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                            contentDescription = stringResource(R.string.chat_back_cd)
                        )
                    }
                },
                title = {
                    Column {
                        Text(
                            text = if (liveCallState.isActive) "Live Voice Team Call" else stringResource(R.string.meeting_title),
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = if (liveCallState.isActive) {
                                "${liveCallState.activeRole.displayName} • All 6 Bots Speaking"
                            } else {
                                stringResource(R.string.meeting_subtitle)
                            },
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                },
                actions = {
                    if (!liveCallState.isActive) {
                        IconButton(
                            onClick = onOpenLiveCallStage,
                            modifier = Modifier.testTag("open_live_stage_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Call,
                                contentDescription = "Open Live Voice Stage",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                    if (entries.isNotEmpty() && !isRunning && !liveCallState.isActive) {
                        IconButton(
                            onClick = {
                                decisionInput = ""
                                onResetMeeting()
                            },
                            modifier = Modifier.testTag("meeting_reset_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = stringResource(R.string.meeting_new_btn)
                            )
                        }
                    }
                }
            )
        }
    ) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 780.dp),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                // Live Voice Call HUD Stage when Active
                if (liveCallState.isActive) {
                    item(key = "live_voice_call_stage") {
                        LiveVoiceCallHudStage(
                            liveCallState = liveCallState,
                            onToggleMute = onToggleLiveCallMute,
                            onMicClick = ::handleMicToggle,
                            onTerminate = onTerminateLiveCall
                        )
                    }
                }

                // Decision Input Card
                item(key = "decision_input_card") {
                    Card(
                        shape = RoundedCornerShape(20.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.surface
                        ),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text(
                                text = "Aaj kis decision par team ki live discussion chahiye?",
                                style = MaterialTheme.typography.titleSmall,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(10.dp))

                            OutlinedTextField(
                                value = decisionInput,
                                onValueChange = { decisionInput = it },
                                enabled = !isRunning && !liveCallState.isActive,
                                placeholder = {
                                    Text(
                                        text = stringResource(R.string.meeting_prompt_hint),
                                        style = MaterialTheme.typography.bodySmall
                                    )
                                },
                                shape = RoundedCornerShape(16.dp),
                                minLines = 2,
                                maxLines = 4,
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outline
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("meeting_decision_input")
                            )

                            Spacer(modifier = Modifier.height(10.dp))

                            LazyRow(
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                itemsIndexed(QUICK_MEETING_DECISIONS) { index, suggestion ->
                                    SuggestionChip(
                                        onClick = {
                                            if (!isRunning && !liveCallState.isActive) {
                                                decisionInput = suggestion
                                            }
                                        },
                                        enabled = !isRunning && !liveCallState.isActive,
                                        label = {
                                            Text(
                                                text = suggestion.take(36) + "…",
                                                style = MaterialTheme.typography.labelSmall
                                            )
                                        },
                                        modifier = Modifier.testTag("meeting_preset_$index")
                                    )
                                }
                            }

                            Spacer(modifier = Modifier.height(12.dp))

                            Button(
                                onClick = {
                                    onStartLiveVoiceMeeting(
                                        decisionInput.ifBlank { QUICK_MEETING_DECISIONS.first() }
                                    )
                                },
                                enabled = !isRunning && !liveCallState.isActive,
                                shape = chamferedHudShape(12.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = MaterialTheme.colorScheme.primary
                                ),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp)
                                    .testTag("start_live_voice_meeting_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Call,
                                    contentDescription = null
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "Live Voice Call (Sab Voice Mein Baat Karein)",
                                    fontWeight = FontWeight.Bold
                                )
                            }

                            Spacer(modifier = Modifier.height(8.dp))

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedButton(
                                    onClick = { onStartTextMeeting(decisionInput) },
                                    enabled = decisionInput.isNotBlank() && !isRunning && !liveCallState.isActive,
                                    shape = RoundedCornerShape(14.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(46.dp)
                                        .testTag("start_meeting_button")
                                ) {
                                    if (isRunning && !liveCallState.isActive) {
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp
                                        )
                                        Spacer(modifier = Modifier.width(8.dp))
                                        Text(stringResource(R.string.meeting_running_btn))
                                    } else {
                                        Icon(Icons.Rounded.PlayArrow, contentDescription = null)
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text("Text Meeting")
                                    }
                                }

                                if (!liveCallState.isActive) {
                                    OutlinedButton(
                                        onClick = onOpenLiveCallStage,
                                        shape = RoundedCornerShape(14.dp),
                                        modifier = Modifier
                                            .height(46.dp)
                                            .testTag("voice_interrupt_stage_button")
                                    ) {
                                        Icon(Icons.Rounded.Mic, contentDescription = null, modifier = Modifier.size(18.dp))
                                        Spacer(modifier = Modifier.width(4.dp))
                                        Text("Voice Q&A")
                                    }
                                }
                            }
                        }
                    }
                }

                // Error State
                if (meetingUiState is MeetingUiState.Error) {
                    item(key = "meeting_error") {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(16.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Row(
                                modifier = Modifier.padding(14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.ErrorOutline,
                                    contentDescription = "Error",
                                    tint = MaterialTheme.colorScheme.error
                                )
                                Spacer(modifier = Modifier.width(10.dp))
                                Text(
                                    text = meetingUiState.message,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                            }
                        }
                    }
                }

                // Empty State
                if (entries.isEmpty() && !isRunning && !liveCallState.isActive) {
                    item(key = "meeting_empty") {
                        Card(
                            shape = RoundedCornerShape(20.dp),
                            colors = CardDefaults.cardColors(
                                containerColor = MaterialTheme.colorScheme.surfaceVariant
                            ),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(
                                modifier = Modifier.padding(20.dp),
                                horizontalAlignment = Alignment.CenterHorizontally
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Groups,
                                    contentDescription = null,
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(40.dp)
                                )
                                Spacer(modifier = Modifier.height(10.dp))
                                Text(
                                    text = stringResource(R.string.meeting_empty_title),
                                    style = MaterialTheme.typography.titleMedium,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Spacer(modifier = Modifier.height(6.dp))
                                Text(
                                    text = "Live Voice Call start karne par Bilal, Sara, Zara, Munshi, Ali aur Ustad sab alag awaz mein bolenge — aur aap beech mein Mic dabakar live baat kar sakte hain!",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                    }
                }

                // Completed Speakers in Sequence
                items(entries, key = { it.id }) { entry ->
                    val role = TeamRole.fromId(entry.speakerRoleId)
                    val isFinalVerdict = entry.stepOrder == MeetingStep.BILAL_SUMMARY.stepIndex
                    val speakKey = "meeting_${entry.id}"
                    MeetingSpeakerCard(
                        role = role,
                        title = entry.speakerTitle,
                        subtitle = entry.speakerSubtitle,
                        body = entry.responseText,
                        isFinalVerdict = isFinalVerdict,
                        isStreaming = false,
                        isSpeaking = speakingKey == speakKey,
                        onToggleSpeak = { onToggleSpeak(speakKey, entry.responseText) },
                        onCopy = {
                            clipboard.setText(AnnotatedString(entry.responseText))
                            scope.launch {
                                snackbarHostState.showSnackbar("Copied to clipboard")
                            }
                        }
                    )
                }

                // Active Streaming / Progress Speaker Card
                if (meetingUiState is MeetingUiState.Running) {
                    item(key = "active_meeting_step") {
                        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.primaryContainer,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Column(modifier = Modifier.padding(12.dp)) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Turn ${meetingUiState.stepIndex}/${meetingUiState.totalSteps}: ${meetingUiState.activeStageTitle}",
                                            style = MaterialTheme.typography.labelMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.onPrimaryContainer
                                        )
                                        CircularProgressIndicator(
                                            modifier = Modifier.size(16.dp),
                                            strokeWidth = 2.dp,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                    }
                                    Spacer(modifier = Modifier.height(8.dp))
                                    LinearProgressIndicator(
                                        progress = {
                                            meetingUiState.stepIndex.toFloat() / meetingUiState.totalSteps.toFloat()
                                        },
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .height(6.dp)
                                            .clip(RoundedCornerShape(50))
                                    )
                                }
                            }

                            if (meetingUiState.streamingText.isNotBlank()) {
                                MeetingSpeakerCard(
                                    role = meetingUiState.activeRole,
                                    title = meetingUiState.activeStageTitle,
                                    subtitle = "Abhi bol rahe hain…",
                                    body = meetingUiState.streamingText,
                                    isFinalVerdict = meetingUiState.stepIndex == MeetingStep.BILAL_SUMMARY.stepIndex,
                                    isStreaming = true,
                                    isSpeaking = false
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveVoiceCallHudStage(
    liveCallState: LiveCallUiState,
    onToggleMute: () -> Unit,
    onMicClick: () -> Unit,
    onTerminate: () -> Unit
) {
    val minutes = liveCallState.elapsedSeconds / 60
    val seconds = liveCallState.elapsedSeconds % 60
    val timerText = "%02d:%02d".format(minutes, seconds)
    val isSpeaking = liveCallState.phase == LiveCallPhase.SPEAKING
    val isThinking = liveCallState.phase == LiveCallPhase.THINKING
    val isRecording = liveCallState.phase == LiveCallPhase.BOSS_RECORDING

    Surface(
        shape = chamferedHudShape(16.dp),
        color = CyberHudSurface,
        border = BorderStroke(1.2.dp, CyberCyanPrimary.copy(alpha = 0.55f)),
        modifier = Modifier
            .fillMaxWidth()
            .testTag("live_voice_call_hud")
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Top Live Status Strip
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .size(9.dp)
                            .clip(CircleShape)
                            .background(if (isRecording) Color(0xFFEF4444) else CyberCyanGlow)
                    )
                    Column {
                        Text(
                            text = "${liveCallState.activeRole.displayName} • ${liveCallState.activeRole.belbinTitle}",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold,
                            color = CyberTextPrimary
                        )
                        Text(
                            text = "LIVE AUDIO CONFERENCE",
                            style = MaterialTheme.typography.labelSmall,
                            color = CyberCyanGlow
                        )
                    }
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Surface(
                        color = CyberCyanPrimary.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, CyberCyanPrimary.copy(alpha = 0.4f))
                    ) {
                        Text(
                            text = timerText,
                            style = MaterialTheme.typography.labelMedium,
                            fontWeight = FontWeight.Bold,
                            color = CyberCyanGlow,
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                        )
                    }
                    IconButton(
                        onClick = onToggleMute,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("live_call_mute_button")
                    ) {
                        Icon(
                            imageVector = if (liveCallState.isMuted) Icons.Rounded.VolumeOff else Icons.Rounded.VolumeUp,
                            contentDescription = if (liveCallState.isMuted) "Unmute call" else "Mute call",
                            tint = if (liveCallState.isMuted) Color(0xFFFCA5A5) else CyberTextPrimary
                        )
                    }
                }
            }

            // Central Hologram Core Stage
            HolographicParticleCore(
                accentColor = liveCallState.activeRole.accentColor,
                isSpeaking = isSpeaking,
                isThinking = isThinking,
                isBossRecording = isRecording,
                amplitude = liveCallState.bossAmplitude,
                statusText = liveCallState.statusText,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(250.dp),
                actionButtonRow = {
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(14.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        TerminateHudButton(
                            onClick = onTerminate,
                            modifier = Modifier.testTag("live_call_terminate_button")
                        )
                        CircularHudMicButton(
                            isRecording = isRecording,
                            onClick = onMicClick,
                            modifier = Modifier.testTag("live_call_mic_button")
                        )
                    }
                }
            )

            // Live Subtitles Box
            if (liveCallState.liveCaption.isNotBlank()) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = Color(0xFF040D14),
                    border = BorderStroke(1.dp, CyberCyanPrimary.copy(alpha = 0.25f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = liveCallState.liveCaption,
                        style = MaterialTheme.typography.bodySmall,
                        color = CyberTextPrimary,
                        modifier = Modifier.padding(12.dp)
                    )
                }
            } else {
                Text(
                    text = if (isRecording) {
                        "Bolte rahein — send karne ke liye dubara red Stop button dabayein."
                    } else {
                        "Kisi bhi waqt Mic dabayein aur poori team se live awaz mein sawal karein."
                    },
                    style = MaterialTheme.typography.labelSmall,
                    color = CyberTextSecondary
                )
            }
        }
    }
}

@Composable
private fun MeetingSpeakerCard(
    role: TeamRole,
    title: String,
    subtitle: String,
    body: String,
    isFinalVerdict: Boolean,
    isStreaming: Boolean,
    isSpeaking: Boolean,
    onToggleSpeak: () -> Unit = {},
    onCopy: () -> Unit = {}
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (isFinalVerdict) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = BorderStroke(
            width = if (isFinalVerdict) 1.5.dp else 1.dp,
            color = if (isFinalVerdict) {
                MaterialTheme.colorScheme.primary
            } else {
                MaterialTheme.colorScheme.outlineVariant
            }
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(11.dp))
                        .background(role.tintColor),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = role.icon,
                        contentDescription = title,
                        tint = role.accentColor,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = role.accentColor
                    )
                }
                if (isStreaming) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(16.dp),
                        strokeWidth = 2.dp,
                        color = role.accentColor
                    )
                } else {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(
                            onClick = onToggleSpeak,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.Rounded.VolumeUp,
                                contentDescription = if (isSpeaking) "Stop audio" else "Listen",
                                tint = if (isSpeaking) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = onCopy,
                            modifier = Modifier.size(32.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.ContentCopy,
                                contentDescription = "Copy",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                        if (isFinalVerdict) {
                            Spacer(modifier = Modifier.width(4.dp))
                            Surface(
                                color = MaterialTheme.colorScheme.primary,
                                shape = RoundedCornerShape(50)
                            ) {
                                Text(
                                    text = "Final Plan",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp)
                                )
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = body,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}
