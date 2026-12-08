package com.example.ui.components

import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.model.TeamRole
import com.example.ui.VoiceUiState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun VoiceTalkSheet(
    activeRole: TeamRole,
    latestBotReply: String?,
    voiceUiState: VoiceUiState,
    isSpeaking: Boolean,
    onSelectRole: (TeamRole) -> Unit,
    onStartRecording: () -> Unit,
    onStopAndSend: (autoSpeakReply: Boolean) -> Unit,
    onCancelRecording: () -> Unit,
    onStopSpeaking: () -> Unit,
    onReplayLatest: (String) -> Unit,
    onClearError: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var autoSpeak by remember { mutableStateOf(true) }
    var permissionDeniedNote by remember { mutableStateOf(false) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            permissionDeniedNote = false
            onStartRecording()
        } else {
            permissionDeniedNote = true
        }
    }

    val isRecording = voiceUiState is VoiceUiState.Recording && voiceUiState.isVoiceTalkMode
    val isProcessing = voiceUiState is VoiceUiState.ProcessingVoiceTalk ||
        voiceUiState is VoiceUiState.StreamingVoiceTalk

    val infiniteTransition = rememberInfiniteTransition(label = "voice_pulse")
    val idlePulse by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.07f,
        animationSpec = infiniteRepeatable(
            animation = tween(1100),
            repeatMode = RepeatMode.Reverse
        ),
        label = "idle_pulse"
    )
    val recordingScale by animateFloatAsState(
        targetValue = if (voiceUiState is VoiceUiState.Recording) {
            1.05f + (voiceUiState.amplitude * 0.35f)
        } else {
            1f
        },
        label = "rec_scale"
    )

    ModalBottomSheet(
        onDismissRequest = {
            if (isRecording) onCancelRecording()
            onStopSpeaking()
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .navigationBarsPadding()
                .padding(horizontal = 20.dp)
                .padding(bottom = 24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Box(
                        modifier = Modifier
                            .size(38.dp)
                            .clip(RoundedCornerShape(11.dp))
                            .background(activeRole.tintColor),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = activeRole.icon,
                            contentDescription = activeRole.displayName,
                            tint = activeRole.accentColor,
                            modifier = Modifier.size(22.dp)
                        )
                    }
                    Spacer(modifier = Modifier.width(10.dp))
                    Column {
                        Text(
                            text = "${activeRole.displayName} • Voice Talk",
                            style = MaterialTheme.typography.titleMedium,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Urdu / Roman Urdu / English bolein",
                            style = MaterialTheme.typography.labelSmall,
                            color = activeRole.accentColor
                        )
                    }
                }
                IconButton(
                    onClick = {
                        if (isRecording) onCancelRecording()
                        onStopSpeaking()
                        onDismiss()
                    },
                    modifier = Modifier.testTag("voice_talk_close")
                ) {
                    Icon(Icons.Rounded.Close, contentDescription = "Close Voice Talk")
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            // Role Switcher inside Voice Talk
            LazyRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                contentPadding = PaddingValues(vertical = 4.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                items(TeamRole.entries, key = { it.id }) { role ->
                    FilterChip(
                        selected = role == activeRole,
                        enabled = !isRecording && !isProcessing,
                        onClick = { onSelectRole(role) },
                        label = { Text(role.displayName) },
                        leadingIcon = {
                            Icon(
                                imageVector = role.icon,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Auto-speak switch
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(14.dp))
                    .background(MaterialTheme.colorScheme.surfaceVariant)
                    .padding(horizontal = 14.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Bot bol kar jawab de (Voice Reply)",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Switch(
                    checked = autoSpeak,
                    onCheckedChange = {
                        autoSpeak = it
                        if (!it) onStopSpeaking()
                    }
                )
            }

            Spacer(modifier = Modifier.height(22.dp))

            // Pulsing Voice Orb
            val orbScale = when {
                isRecording -> recordingScale
                isSpeaking -> idlePulse
                else -> 1f
            }
            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier.size(144.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(132.dp)
                        .scale(orbScale)
                        .clip(CircleShape)
                        .background(
                            if (isRecording) {
                                Color(0x33DC2626)
                            } else {
                                MaterialTheme.colorScheme.primaryContainer
                            }
                        )
                )
                Box(
                    modifier = Modifier
                        .size(96.dp)
                        .clip(CircleShape)
                        .background(
                            Brush.linearGradient(
                                colors = if (isRecording) {
                                    listOf(Color(0xFFDC2626), Color(0xFFB91C1C))
                                } else {
                                    listOf(
                                        MaterialTheme.colorScheme.primary,
                                        MaterialTheme.colorScheme.secondary
                                    )
                                }
                            )
                        )
                        .clickable(enabled = !isProcessing) {
                            onClearError()
                            if (isRecording) {
                                onStopAndSend(autoSpeak)
                            } else {
                                val hasPerm = ContextCompat.checkSelfPermission(
                                    context,
                                    Manifest.permission.RECORD_AUDIO
                                ) == PackageManager.PERMISSION_GRANTED
                                if (hasPerm) {
                                    onStartRecording()
                                } else {
                                    micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            }
                        }
                        .testTag("voice_talk_orb"),
                    contentAlignment = Alignment.Center
                ) {
                    when {
                        isProcessing -> CircularProgressIndicator(
                            color = Color.White,
                            strokeWidth = 3.dp,
                            modifier = Modifier.size(34.dp)
                        )
                        isRecording -> Icon(
                            imageVector = Icons.Rounded.Stop,
                            contentDescription = "Stop and Send Voice",
                            tint = Color.White,
                            modifier = Modifier.size(40.dp)
                        )
                        else -> Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = "Start Speaking",
                            tint = Color.White,
                            modifier = Modifier.size(40.dp)
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            val statusLabel = when {
                permissionDeniedNote -> "Mic permission dein taake aap bol sakein."
                voiceUiState is VoiceUiState.Error -> voiceUiState.message
                isRecording && voiceUiState is VoiceUiState.Recording ->
                    "Sun raha hoon… (${voiceUiState.elapsedSeconds}s) — Tap to Send"
                voiceUiState is VoiceUiState.ProcessingVoiceTalk ->
                    "${activeRole.displayName} aapki baat samajh raha hai…"
                voiceUiState is VoiceUiState.StreamingVoiceTalk ->
                    "${activeRole.displayName} jawab de raha hai…"
                isSpeaking ->
                    "${activeRole.displayName} bol raha hai…"
                else -> "Mic par tap karein aur apna sawal bolein"
            }

            Text(
                text = statusLabel,
                style = MaterialTheme.typography.titleSmall,
                color = if (permissionDeniedNote || voiceUiState is VoiceUiState.Error) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurface
                },
                textAlign = TextAlign.Center
            )

            if (isRecording) {
                Spacer(modifier = Modifier.height(8.dp))
                OutlinedButton(onClick = onCancelRecording) {
                    Text("Cancel Recording")
                }
            }

            // Live streamed text or latest reply transcript
            val transcriptText = when {
                voiceUiState is VoiceUiState.StreamingVoiceTalk -> voiceUiState.text
                !latestBotReply.isNullOrBlank() -> latestBotReply
                else -> null
            }

            if (!transcriptText.isNullOrBlank()) {
                Spacer(modifier = Modifier.height(16.dp))
                Surface(
                    shape = RoundedCornerShape(18.dp),
                    color = MaterialTheme.colorScheme.background,
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(170.dp)
                ) {
                    Column(
                        modifier = Modifier
                            .padding(14.dp)
                            .verticalScroll(rememberScrollState())
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${activeRole.displayName} ka jawab",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = activeRole.accentColor
                            )
                            if (isSpeaking) {
                                IconButton(
                                    onClick = onStopSpeaking,
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.Stop,
                                        contentDescription = "Stop Voice",
                                        tint = MaterialTheme.colorScheme.error,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            } else if (!isProcessing) {
                                IconButton(
                                    onClick = { onReplayLatest(transcriptText) },
                                    modifier = Modifier.size(32.dp)
                                ) {
                                    Icon(
                                        Icons.Rounded.VolumeUp,
                                        contentDescription = "Listen",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                        Spacer(modifier = Modifier.height(6.dp))
                        Text(
                            text = transcriptText,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }
                }
            }
        }
    }
}
