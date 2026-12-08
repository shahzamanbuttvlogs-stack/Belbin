package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.GrowthTeamAiRepository
import com.example.data.ai.MeetingTurnContext
import com.example.data.local.ChatHistoryRepository
import com.example.data.local.ChatMessageEntity
import com.example.data.local.GrowthTeamDatabase
import com.example.data.local.MeetingEntryEntity
import com.example.model.ChatCapabilitiesConfig
import com.example.model.MeetingStep
import com.example.model.PendingDocumentAttachment
import com.example.model.TeamRole
import com.example.model.WebSourceSerializer
import com.example.voice.VoiceRecorder
import com.example.voice.VoiceSpeaker
import com.example.voice.voiceProfile
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.util.UUID

private const val TAG = "GrowthTeamViewModel"
private const val MAX_DOC_BYTES = 18 * 1024 * 1024 // 18 MB safe inline limit under Firebase 20 MB cap

sealed interface BotChatUiState {
    data object Idle : BotChatUiState
    data class Loading(val roleId: String) : BotChatUiState
    data class Streaming(
        val roleId: String,
        val text: String,
        val thinkingSummary: String? = null
    ) : BotChatUiState
    data class Error(val roleId: String, val message: String) : BotChatUiState
}

sealed interface VoiceUiState {
    data object Idle : VoiceUiState
    data class Recording(
        val isVoiceTalkMode: Boolean,
        val elapsedSeconds: Int,
        val amplitude: Float
    ) : VoiceUiState

    data object ProcessingVoiceTalk : VoiceUiState
    data class StreamingVoiceTalk(val text: String) : VoiceUiState
    data class Error(val message: String) : VoiceUiState
}

enum class LiveCallPhase {
    IDLE,
    THINKING,
    SPEAKING,
    BOSS_RECORDING,
    READY_FOR_VOICE
}

data class LiveCallUiState(
    val isActive: Boolean = false,
    val phase: LiveCallPhase = LiveCallPhase.IDLE,
    val activeRole: TeamRole = TeamRole.BILAL,
    val isMuted: Boolean = false,
    val statusText: String = "Core ready",
    val liveCaption: String = "",
    val bossAmplitude: Float = 0f,
    val elapsedSeconds: Int = 0
)

sealed interface MeetingUiState {
    data object Idle : MeetingUiState
    data class Running(
        val stepIndex: Int,
        val totalSteps: Int,
        val activeRole: TeamRole,
        val activeStageTitle: String,
        val streamingText: String
    ) : MeetingUiState

    data object Completed : MeetingUiState
    data class Error(val message: String) : MeetingUiState
}

class GrowthTeamViewModel(application: Application) : AndroidViewModel(application) {

    private val chatRepository: ChatHistoryRepository = ChatHistoryRepository(
        GrowthTeamDatabase.getInstance(application).growthTeamDao()
    )
    private val aiRepository: GrowthTeamAiRepository = GrowthTeamAiRepository()
    private val voiceRecorder = VoiceRecorder(application)
    private val voiceSpeaker = VoiceSpeaker(application)

    private var recordingTickerJob: Job? = null
    private var meetingJob: Job? = null
    private var callTimerJob: Job? = null
    private var liveCallFollowUpIndex = 0

    private val _selectedRole = MutableStateFlow(TeamRole.ALI)
    val selectedRole: StateFlow<TeamRole> = _selectedRole.asStateFlow()

    private val _capabilitiesByRole = MutableStateFlow(
        mapOf(
            TeamRole.ALI.id to ChatCapabilitiesConfig(liveWeb = true, codeMath = false, deepThink = false),
            TeamRole.SARA.id to ChatCapabilitiesConfig(liveWeb = true, codeMath = false, deepThink = false),
            TeamRole.BILAL.id to ChatCapabilitiesConfig(liveWeb = true, codeMath = false, deepThink = true),
            TeamRole.MUNSHI.id to ChatCapabilitiesConfig(liveWeb = true, codeMath = true, deepThink = false),
            TeamRole.ZARA.id to ChatCapabilitiesConfig(liveWeb = true, codeMath = false, deepThink = false),
            TeamRole.USTAD.id to ChatCapabilitiesConfig(liveWeb = true, codeMath = false, deepThink = false)
        )
    )

    val capabilities: StateFlow<ChatCapabilitiesConfig> = combine(_selectedRole, _capabilitiesByRole) { role, map ->
        map[role.id] ?: ChatCapabilitiesConfig()
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = ChatCapabilitiesConfig()
    )

    val messageCounts: StateFlow<Map<String, Int>> = chatRepository.observeMessageCountsByRole()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyMap()
        )

    val bookmarkedMessages: StateFlow<List<ChatMessageEntity>> =
        chatRepository.observeBookmarkedMessages()
            .stateIn(
                scope = viewModelScope,
                started = SharingStarted.WhileSubscribed(5_000),
                initialValue = emptyList()
            )

    @OptIn(ExperimentalCoroutinesApi::class)
    val activeChatMessages: StateFlow<List<ChatMessageEntity>> = _selectedRole
        .flatMapLatest { role -> chatRepository.observeMessages(role.id) }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    private val _chatUiState = MutableStateFlow<BotChatUiState>(BotChatUiState.Idle)
    val chatUiState: StateFlow<BotChatUiState> = _chatUiState.asStateFlow()

    private val _voiceUiState = MutableStateFlow<VoiceUiState>(VoiceUiState.Idle)
    val voiceUiState: StateFlow<VoiceUiState> = _voiceUiState.asStateFlow()

    val speakingMessageKey: StateFlow<String?> = voiceSpeaker.speakingKey

    private val _pendingImagesByRole = MutableStateFlow<Map<String, Bitmap>>(emptyMap())
    val pendingImageBitmap: StateFlow<Bitmap?> = combine(_selectedRole, _pendingImagesByRole) { role, map ->
        map[role.id]
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = null
    )

    private val _pendingDocsByRole = MutableStateFlow<Map<String, PendingDocumentAttachment>>(emptyMap())
    val pendingDocument: StateFlow<PendingDocumentAttachment?> = combine(_selectedRole, _pendingDocsByRole) { role, map ->
        map[role.id]
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.Eagerly,
        initialValue = null
    )

    val meetingEntries: StateFlow<List<MeetingEntryEntity>> = chatRepository.observeMeetingEntries()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    private val _meetingUiState = MutableStateFlow<MeetingUiState>(MeetingUiState.Idle)
    val meetingUiState: StateFlow<MeetingUiState> = _meetingUiState.asStateFlow()

    private val _liveCallState = MutableStateFlow(LiveCallUiState())
    val liveCallState: StateFlow<LiveCallUiState> = _liveCallState.asStateFlow()

    fun selectRole(role: TeamRole) {
        if (_selectedRole.value != role) {
            voiceSpeaker.stop()
            _selectedRole.value = role
            val current = _chatUiState.value
            if (current is BotChatUiState.Error && current.roleId != role.id) {
                _chatUiState.value = BotChatUiState.Idle
            }
        }
    }

    private fun currentRoleCapabilities(roleId: String): ChatCapabilitiesConfig =
        _capabilitiesByRole.value[roleId] ?: ChatCapabilitiesConfig()

    fun toggleLiveWeb() {
        val roleId = _selectedRole.value.id
        val current = currentRoleCapabilities(roleId)
        _capabilitiesByRole.value = _capabilitiesByRole.value + (roleId to current.copy(liveWeb = !current.liveWeb))
    }

    fun toggleCodeMath() {
        val roleId = _selectedRole.value.id
        val current = currentRoleCapabilities(roleId)
        _capabilitiesByRole.value = _capabilitiesByRole.value + (roleId to current.copy(codeMath = !current.codeMath))
    }

    fun toggleDeepThink() {
        val roleId = _selectedRole.value.id
        val current = currentRoleCapabilities(roleId)
        _capabilitiesByRole.value = _capabilitiesByRole.value + (roleId to current.copy(deepThink = !current.deepThink))
    }

    fun askMunshiWithVerifiedMath(promptText: String) {
        selectRole(TeamRole.MUNSHI)
        val munshiCurrent = currentRoleCapabilities(TeamRole.MUNSHI.id)
        _capabilitiesByRole.value = _capabilitiesByRole.value +
            (TeamRole.MUNSHI.id to munshiCurrent.copy(codeMath = true))
        sendChatMessage(promptText)
    }

    fun attachImageUri(uri: Uri) {
        val role = _selectedRole.value
        viewModelScope.launch {
            val decoded = withContext(Dispatchers.IO) {
                decodeSampledBitmap(uri, maxDimension = 1024)
            }
            if (decoded != null) {
                _pendingImagesByRole.value = _pendingImagesByRole.value + (role.id to decoded)
            } else {
                _chatUiState.value = BotChatUiState.Error(
                    roleId = role.id,
                    message = "Image load nahi ho saki. Doosri photo select karein."
                )
            }
        }
    }

    fun clearPendingImage() {
        val roleId = _selectedRole.value.id
        _pendingImagesByRole.value = _pendingImagesByRole.value - roleId
    }

    fun attachDocumentUri(uri: Uri) {
        val role = _selectedRole.value
        viewModelScope.launch {
            val doc = withContext(Dispatchers.IO) { readDocumentAttachment(uri) }
            if (doc != null) {
                _pendingDocsByRole.value = _pendingDocsByRole.value + (role.id to doc)
            } else {
                _chatUiState.value = BotChatUiState.Error(
                    roleId = role.id,
                    message = "File load nahi ho saki (max 18 MB PDF ya Text file select karein)."
                )
            }
        }
    }

    fun clearPendingDocument() {
        val roleId = _selectedRole.value.id
        _pendingDocsByRole.value = _pendingDocsByRole.value - roleId
    }

    private fun readDocumentAttachment(uri: Uri): PendingDocumentAttachment? {
        return try {
            val resolver = getApplication<Application>().contentResolver
            val mimeType = resolver.getType(uri) ?: "application/pdf"
            var fileName = "Document.pdf"
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) {
                        fileName = cursor.getString(idx).orEmpty().ifBlank { fileName }
                    }
                }
            }
            val bytes = resolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
            if (bytes.isEmpty() || bytes.size > MAX_DOC_BYTES) return null
            PendingDocumentAttachment(fileName = fileName, mimeType = mimeType, bytes = bytes)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to read document uri", e)
            null
        }
    }

    private fun decodeSampledBitmap(uri: Uri, maxDimension: Int): Bitmap? {
        return try {
            val resolver = getApplication<Application>().contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            val maxSrc = maxOf(bounds.outWidth, bounds.outHeight)
            var sampleSize = 1
            while (maxSrc / sampleSize > maxDimension) {
                sampleSize *= 2
            }
            val decodeOpts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, decodeOpts) }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decode selected image", e)
            null
        }
    }

    fun sendChatMessage(rawText: String) {
        val role = _selectedRole.value
        val trimmed = rawText.trim()
        val attachedBitmap = _pendingImagesByRole.value[role.id]
        val attachedDoc = _pendingDocsByRole.value[role.id]
        if (trimmed.isEmpty() && attachedBitmap == null && attachedDoc == null) return

        val currentState = _chatUiState.value
        if (currentState is BotChatUiState.Loading || currentState is BotChatUiState.Streaming) {
            return
        }

        _pendingImagesByRole.value = _pendingImagesByRole.value - role.id
        _pendingDocsByRole.value = _pendingDocsByRole.value - role.id

        val displayUserText = trimmed.ifEmpty {
            when {
                attachedDoc != null -> "Is document (${attachedDoc.fileName}) ko samjhao."
                else -> "Is photo ko dekh kar guide karein."
            }
        }
        val attachType = when {
            attachedDoc != null -> "doc"
            attachedBitmap != null -> "image"
            else -> null
        }
        val attachLabel = when {
            attachedDoc != null -> "${attachedDoc.fileName} (${attachedDoc.sizeKb} KB)"
            attachedBitmap != null -> "Photo attached"
            else -> null
        }

        val activeCaps = currentRoleCapabilities(role.id)

        viewModelScope.launch {
            val priorHistory = activeChatMessages.value
            chatRepository.addMessage(
                roleId = role.id,
                isUser = true,
                text = displayUserText,
                attachmentType = attachType,
                attachmentLabel = attachLabel
            )
            _chatUiState.value = BotChatUiState.Loading(role.id)

            try {
                val result = aiRepository.streamRoleChatReply(
                    role = role,
                    history = priorHistory,
                    userMessage = displayUserText,
                    attachedImage = attachedBitmap,
                    attachedDocBytes = attachedDoc?.bytes,
                    attachedDocMimeType = attachedDoc?.mimeType,
                    attachedDocName = attachedDoc?.fileName,
                    capabilities = activeCaps,
                    onPartialUpdate = { partial, thinking ->
                        if (partial.isNotBlank() || !thinking.isNullOrBlank()) {
                            _chatUiState.value = BotChatUiState.Streaming(
                                roleId = role.id,
                                text = partial,
                                thinkingSummary = thinking
                            )
                        }
                    }
                )
                if (result.text.isNotBlank()) {
                    chatRepository.addMessage(
                        roleId = role.id,
                        isUser = false,
                        text = result.text,
                        sourcesData = WebSourceSerializer.encode(result.sources),
                        thinkingSummary = result.thinkingSummary,
                        codeOutput = result.codeOutput
                    )
                    _chatUiState.value = BotChatUiState.Idle
                } else {
                    _chatUiState.value = BotChatUiState.Error(
                        roleId = role.id,
                        message = "Model ne khali jawab diya. Dobara try karein."
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Chat reply timed out for ${role.displayName}", e)
                _chatUiState.value = BotChatUiState.Error(
                    roleId = role.id,
                    message = "Jawab aane mein zyada waqt lag gaya. Dobara try karein."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat reply failed for ${role.displayName}", e)
                _chatUiState.value = BotChatUiState.Error(
                    roleId = role.id,
                    message = e.localizedMessage ?: "AI se rabta nahi ho saka."
                )
            }
        }
    }

    fun regenerateLastReply() {
        val currentState = _chatUiState.value
        if (currentState is BotChatUiState.Loading || currentState is BotChatUiState.Streaming) return

        val role = _selectedRole.value
        val messages = activeChatMessages.value
        val lastBot = messages.lastOrNull { !it.isUser } ?: return
        val lastUser = messages.lastOrNull { it.isUser && it.id < lastBot.id } ?: return
        val activeCaps = currentRoleCapabilities(role.id)

        viewModelScope.launch {
            chatRepository.deleteMessage(lastBot.id)
            val priorHistory = messages.filter { it.id < lastUser.id }
            _chatUiState.value = BotChatUiState.Loading(role.id)

            try {
                val result = aiRepository.streamRoleChatReply(
                    role = role,
                    history = priorHistory,
                    userMessage = lastUser.text,
                    capabilities = activeCaps,
                    onPartialUpdate = { partial, thinking ->
                        if (partial.isNotBlank() || !thinking.isNullOrBlank()) {
                            _chatUiState.value = BotChatUiState.Streaming(
                                roleId = role.id,
                                text = partial,
                                thinkingSummary = thinking
                            )
                        }
                    }
                )
                if (result.text.isNotBlank()) {
                    chatRepository.addMessage(
                        roleId = role.id,
                        isUser = false,
                        text = result.text,
                        sourcesData = WebSourceSerializer.encode(result.sources),
                        thinkingSummary = result.thinkingSummary,
                        codeOutput = result.codeOutput
                    )
                    _chatUiState.value = BotChatUiState.Idle
                } else {
                    _chatUiState.value = BotChatUiState.Error(
                        roleId = role.id,
                        message = "Naya jawab khali tha. Dobara try karein."
                    )
                }
            } catch (e: TimeoutCancellationException) {
                _chatUiState.value = BotChatUiState.Error(
                    roleId = role.id,
                    message = "Regenerate timeout ho gaya. Dobara try karein."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _chatUiState.value = BotChatUiState.Error(
                    roleId = role.id,
                    message = e.localizedMessage ?: "Regenerate fail ho gaya."
                )
            }
        }
    }

    fun startVoiceRecording(isVoiceTalkMode: Boolean) {
        if (_voiceUiState.value is VoiceUiState.Recording) return
        voiceSpeaker.stop()

        val started = voiceRecorder.startRecording()
        if (!started) {
            _voiceUiState.value = VoiceUiState.Error("Mic start nahi ho saka. Permission check karein.")
            return
        }

        val startMs = System.currentTimeMillis()
        _voiceUiState.value = VoiceUiState.Recording(
            isVoiceTalkMode = isVoiceTalkMode,
            elapsedSeconds = 0,
            amplitude = 0.1f
        )

        recordingTickerJob?.cancel()
        recordingTickerJob = viewModelScope.launch {
            while (isActive) {
                val elapsed = ((System.currentTimeMillis() - startMs) / 1000L).toInt()
                val amp = voiceRecorder.currentAmplitudeNormalized()
                _voiceUiState.value = VoiceUiState.Recording(
                    isVoiceTalkMode = isVoiceTalkMode,
                    elapsedSeconds = elapsed,
                    amplitude = amp
                )
                delay(120L)
            }
        }
    }

    fun cancelVoiceRecording() {
        recordingTickerJob?.cancel()
        recordingTickerJob = null
        voiceRecorder.cancelRecording()
        _voiceUiState.value = VoiceUiState.Idle
    }

    fun stopAndSendVoiceRecording(
        isVoiceTalkMode: Boolean,
        autoSpeakReply: Boolean = isVoiceTalkMode
    ) {
        recordingTickerJob?.cancel()
        recordingTickerJob = null
        val recorded = voiceRecorder.stopRecording()
        if (recorded == null || recorded.bytes.isEmpty()) {
            _voiceUiState.value = VoiceUiState.Error("Awaz record nahi hui. Thori der bol kar dobara try karein.")
            return
        }

        val role = _selectedRole.value
        val voiceLabel = "Voice message (${recorded.durationSeconds}s)"
        val savedUserText = "🎙️ $voiceLabel"
        val activeCaps = currentRoleCapabilities(role.id)

        viewModelScope.launch {
            val priorHistory = activeChatMessages.value
            chatRepository.addMessage(
                roleId = role.id,
                isUser = true,
                text = savedUserText,
                attachmentType = "audio",
                attachmentLabel = voiceLabel
            )

            if (isVoiceTalkMode) {
                _voiceUiState.value = VoiceUiState.ProcessingVoiceTalk
            } else {
                _voiceUiState.value = VoiceUiState.Idle
                _chatUiState.value = BotChatUiState.Loading(role.id)
            }

            try {
                val result = aiRepository.streamRoleChatReply(
                    role = role,
                    history = priorHistory,
                    userMessage = "",
                    attachedAudioBytes = recorded.bytes,
                    capabilities = activeCaps,
                    onPartialUpdate = { partial, thinking ->
                        if (partial.isNotBlank()) {
                            if (isVoiceTalkMode) {
                                _voiceUiState.value = VoiceUiState.StreamingVoiceTalk(partial)
                            } else {
                                _chatUiState.value = BotChatUiState.Streaming(role.id, partial, thinking)
                            }
                        }
                    }
                )
                if (result.text.isNotBlank()) {
                    chatRepository.addMessage(
                        roleId = role.id,
                        isUser = false,
                        text = result.text,
                        sourcesData = WebSourceSerializer.encode(result.sources),
                        thinkingSummary = result.thinkingSummary,
                        codeOutput = result.codeOutput
                    )
                    _chatUiState.value = BotChatUiState.Idle
                    _voiceUiState.value = VoiceUiState.Idle
                    if (autoSpeakReply) {
                        val profile = role.voiceProfile()
                        voiceSpeaker.speak(
                            key = "voice_talk_${role.id}_${System.currentTimeMillis()}",
                            rawText = result.text,
                            pitch = profile.pitch,
                            speechRate = profile.speechRate
                        )
                    }
                } else {
                    _chatUiState.value = BotChatUiState.Error(role.id, "Awaz samajh nahi aayi. Dobara bolein.")
                    _voiceUiState.value = if (isVoiceTalkMode) {
                        VoiceUiState.Error("Jawab khali aaya. Dobara bolein.")
                    } else {
                        VoiceUiState.Idle
                    }
                }
            } catch (e: TimeoutCancellationException) {
                _chatUiState.value = BotChatUiState.Error(role.id, "Voice reply timeout ho gaya.")
                _voiceUiState.value = if (isVoiceTalkMode) {
                    VoiceUiState.Error("Timeout ho gaya. Dobara bolein.")
                } else {
                    VoiceUiState.Idle
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Voice AI call failed", e)
                val msg = e.localizedMessage ?: "Voice AI mein masla aaya."
                _chatUiState.value = BotChatUiState.Error(role.id, msg)
                _voiceUiState.value = if (isVoiceTalkMode) VoiceUiState.Error(msg) else VoiceUiState.Idle
            }
        }
    }

    fun clearVoiceError() {
        if (_voiceUiState.value is VoiceUiState.Error) {
            _voiceUiState.value = VoiceUiState.Idle
        }
    }

    fun toggleSpeak(key: String, text: String) {
        if (speakingMessageKey.value == key) {
            voiceSpeaker.stop()
        } else {
            val profile = _selectedRole.value.voiceProfile()
            voiceSpeaker.speak(
                key = key,
                rawText = text,
                pitch = profile.pitch,
                speechRate = profile.speechRate
            )
        }
    }

    fun stopSpeaking() {
        voiceSpeaker.stop()
    }

    fun toggleBookmark(messageId: Long, currentlyBookmarked: Boolean) {
        viewModelScope.launch {
            chatRepository.setBookmark(messageId, !currentlyBookmarked)
        }
    }

    fun resetRoleChat(role: TeamRole) {
        voiceSpeaker.stop()
        viewModelScope.launch {
            chatRepository.resetRoleChat(role.id)
            _chatUiState.value = BotChatUiState.Idle
        }
    }

    fun dismissChatError() {
        if (_chatUiState.value is BotChatUiState.Error) {
            _chatUiState.value = BotChatUiState.Idle
        }
    }

    fun startTeamMeeting(rawDecision: String, liveVoiceCall: Boolean = false) {
        val decision = rawDecision.trim()
        if (decision.isEmpty()) return
        if (meetingJob?.isActive == true && !liveVoiceCall) return

        meetingJob?.cancel()
        voiceSpeaker.stop()

        if (liveVoiceCall) {
            startCallElapsedTimer()
            _liveCallState.value = LiveCallUiState(
                isActive = true,
                phase = LiveCallPhase.THINKING,
                activeRole = TeamRole.BILAL,
                isMuted = _liveCallState.value.isMuted,
                statusText = "Bilal meeting shuru kar raha hai…",
                liveCaption = "",
                elapsedSeconds = _liveCallState.value.elapsedSeconds
            )
        } else {
            _liveCallState.value = LiveCallUiState()
        }

        meetingJob = viewModelScope.launch {
            chatRepository.clearMeeting()
            val meetingId = UUID.randomUUID().toString()
            val steps = MeetingStep.entries
            val priorContexts = mutableListOf<MeetingTurnContext>()

            try {
                for (step in steps) {
                    _meetingUiState.value = MeetingUiState.Running(
                        stepIndex = step.stepIndex,
                        totalSteps = steps.size,
                        activeRole = step.role,
                        activeStageTitle = step.stageTitle,
                        streamingText = ""
                    )

                    if (_liveCallState.value.isActive) {
                        _liveCallState.value = _liveCallState.value.copy(
                            phase = LiveCallPhase.THINKING,
                            activeRole = step.role,
                            statusText = "${step.role.displayName} soch raha hai…",
                            liveCaption = ""
                        )
                    }

                    val reply = aiRepository.streamMeetingTurn(
                        step = step,
                        decisionTopic = decision,
                        priorTurns = priorContexts.toList(),
                        onPartialText = { partial ->
                            if (partial.isNotBlank()) {
                                _meetingUiState.value = MeetingUiState.Running(
                                    stepIndex = step.stepIndex,
                                    totalSteps = steps.size,
                                    activeRole = step.role,
                                    activeStageTitle = step.stageTitle,
                                    streamingText = partial
                                )
                                if (_liveCallState.value.isActive) {
                                    _liveCallState.value = _liveCallState.value.copy(
                                        liveCaption = partial
                                    )
                                }
                            }
                        }
                    )

                    if (reply.isBlank()) {
                        _meetingUiState.value = MeetingUiState.Error(
                            "${step.role.displayName} se jawab nahi aaya. Meeting dobara chalayein."
                        )
                        if (_liveCallState.value.isActive) {
                            _liveCallState.value = _liveCallState.value.copy(
                                phase = LiveCallPhase.READY_FOR_VOICE,
                                statusText = "${step.role.displayName} silent raha • Mic se poochhein"
                            )
                        }
                        return@launch
                    }

                    chatRepository.saveMeetingEntry(
                        MeetingEntryEntity(
                            meetingId = meetingId,
                            decisionTopic = decision,
                            stepOrder = step.stepIndex,
                            speakerRoleId = step.role.id,
                            speakerTitle = step.stageTitle,
                            speakerSubtitle = step.stageSubtitle,
                            responseText = reply
                        )
                    )
                    priorContexts.add(
                        MeetingTurnContext(
                            speakerName = step.role.displayName,
                            belbinRole = step.role.belbinTitle,
                            content = reply
                        )
                    )

                    if (_liveCallState.value.isActive && !_liveCallState.value.isMuted) {
                        val profile = step.role.voiceProfile()
                        _liveCallState.value = _liveCallState.value.copy(
                            phase = LiveCallPhase.SPEAKING,
                            activeRole = step.role,
                            statusText = "${step.role.displayName} bol raha hai…",
                            liveCaption = reply
                        )
                        voiceSpeaker.speakAndAwait(
                            key = "live_call_${step.stepIndex}_${System.currentTimeMillis()}",
                            rawText = reply,
                            pitch = profile.pitch,
                            speechRate = profile.speechRate
                        )
                    } else {
                        delay(350L)
                    }
                }

                _meetingUiState.value = MeetingUiState.Completed
                if (_liveCallState.value.isActive) {
                    _liveCallState.value = _liveCallState.value.copy(
                        phase = LiveCallPhase.READY_FOR_VOICE,
                        activeRole = TeamRole.BILAL,
                        statusText = "Team ready • Mic dabakar sawal ya follow-up karein"
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Team meeting timed out", e)
                _meetingUiState.value = MeetingUiState.Error(
                    "Team meeting timeout ho gayi. Dobara try karein."
                )
                if (_liveCallState.value.isActive) {
                    _liveCallState.value = _liveCallState.value.copy(
                        phase = LiveCallPhase.READY_FOR_VOICE,
                        statusText = "Timeout — Mic se dobara poochhein"
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Team meeting failed", e)
                _meetingUiState.value = MeetingUiState.Error(
                    e.localizedMessage ?: "Team meeting chalane mein masla aaya."
                )
                if (_liveCallState.value.isActive) {
                    _liveCallState.value = _liveCallState.value.copy(
                        phase = LiveCallPhase.READY_FOR_VOICE,
                        statusText = e.localizedMessage ?: "Connection masla"
                    )
                }
            }
        }
    }

    fun openLiveCallStage() {
        startCallElapsedTimer()
        _liveCallState.value = LiveCallUiState(
            isActive = true,
            phase = LiveCallPhase.READY_FOR_VOICE,
            activeRole = TeamRole.BILAL,
            isMuted = false,
            statusText = "Live Voice Core Ready • Mic dabakar bolein",
            liveCaption = meetingEntries.value.lastOrNull()?.responseText.orEmpty()
        )
    }

    fun toggleLiveCallMute() {
        val nextMuted = !_liveCallState.value.isMuted
        if (nextMuted) {
            voiceSpeaker.stop()
        }
        _liveCallState.value = _liveCallState.value.copy(
            isMuted = nextMuted,
            statusText = if (nextMuted) {
                "Audio muted"
            } else if (_liveCallState.value.phase == LiveCallPhase.READY_FOR_VOICE) {
                "Live Voice Ready • Mic dabakar bolein"
            } else {
                _liveCallState.value.statusText
            }
        )
    }

    fun startLiveCallMicInterrupt() {
        meetingJob?.cancel()
        voiceSpeaker.stop()
        recordingTickerJob?.cancel()

        val started = voiceRecorder.startRecording()
        if (!started) {
            _liveCallState.value = _liveCallState.value.copy(
                phase = LiveCallPhase.READY_FOR_VOICE,
                statusText = "Mic start nahi ho saka. Permission check karein."
            )
            return
        }

        startCallElapsedTimer()
        _liveCallState.value = _liveCallState.value.copy(
            isActive = true,
            phase = LiveCallPhase.BOSS_RECORDING,
            statusText = "Aap bol rahe hain… Send dabayein",
            bossAmplitude = 0.2f
        )

        recordingTickerJob = viewModelScope.launch {
            while (isActive && _liveCallState.value.phase == LiveCallPhase.BOSS_RECORDING) {
                val amp = voiceRecorder.currentAmplitudeNormalized()
                _liveCallState.value = _liveCallState.value.copy(bossAmplitude = amp)
                delay(90L)
            }
        }
    }

    fun stopLiveCallMicAndDiscuss(fallbackTopic: String = "Live Voice Team Discussion") {
        recordingTickerJob?.cancel()
        recordingTickerJob = null
        val recorded = voiceRecorder.stopRecording()
        if (recorded == null || recorded.bytes.isEmpty()) {
            _liveCallState.value = _liveCallState.value.copy(
                phase = LiveCallPhase.READY_FOR_VOICE,
                statusText = "Awaz record nahi hui — dobara Mic dabayein"
            )
            return
        }

        meetingJob?.cancel()
        meetingJob = viewModelScope.launch {
            val currentEntries = meetingEntries.value
            val activeTopic = currentEntries.firstOrNull()?.decisionTopic ?: fallbackTopic.ifBlank { "Live Voice Discussion" }
            val meetingId = currentEntries.firstOrNull()?.meetingId ?: UUID.randomUUID().toString()
            var nextStepOrder = (currentEntries.maxOfOrNull { it.stepOrder } ?: 0) + 1

            chatRepository.saveMeetingEntry(
                MeetingEntryEntity(
                    meetingId = meetingId,
                    decisionTopic = activeTopic,
                    stepOrder = nextStepOrder++,
                    speakerRoleId = TeamRole.BILAL.id,
                    speakerTitle = "Boss (Live Voice)",
                    speakerSubtitle = "Spoken ${recorded.durationSeconds}s",
                    responseText = "🎙️ Boss ne live voice mein baat ki (${recorded.durationSeconds}s)"
                )
            )

            val priorContexts = currentEntries.map {
                val role = TeamRole.fromId(it.speakerRoleId)
                MeetingTurnContext(role.displayName, role.belbinTitle, it.responseText)
            }.toMutableList()

            // First Bilal moderates & responds aloud, then specialist teammate responds aloud!
            val specialistPool = listOf(TeamRole.SARA, TeamRole.ZARA, TeamRole.MUNSHI, TeamRole.ALI, TeamRole.USTAD)
            val chosenSpecialist = specialistPool[liveCallFollowUpIndex % specialistPool.size]
            liveCallFollowUpIndex++
            val speakers = listOf(TeamRole.BILAL, chosenSpecialist)

            try {
                speakers.forEachIndexed { idx, speakerRole ->
                    _liveCallState.value = _liveCallState.value.copy(
                        isActive = true,
                        phase = LiveCallPhase.THINKING,
                        activeRole = speakerRole,
                        statusText = "${speakerRole.displayName} is thinking…",
                        liveCaption = ""
                    )

                    val reply = aiRepository.streamLiveVoiceMeetingReply(
                        role = speakerRole,
                        decisionTopic = activeTopic,
                        priorTurns = priorContexts.toList(),
                        bossAudioBytes = if (idx == 0) recorded.bytes else null,
                        bossFollowUpText = if (idx == 1) "Bilal has responded to the Boss's live voice message. Now give your short specialist live reply." else null,
                        onPartialText = { partial ->
                            if (partial.isNotBlank()) {
                                _liveCallState.value = _liveCallState.value.copy(liveCaption = partial)
                            }
                        }
                    )

                    if (reply.isNotBlank()) {
                        chatRepository.saveMeetingEntry(
                            MeetingEntryEntity(
                                meetingId = meetingId,
                                decisionTopic = activeTopic,
                                stepOrder = nextStepOrder++,
                                speakerRoleId = speakerRole.id,
                                speakerTitle = "${speakerRole.displayName} (Live Reply)",
                                speakerSubtitle = speakerRole.belbinTitle,
                                responseText = reply
                            )
                        )
                        priorContexts.add(
                            MeetingTurnContext(speakerRole.displayName, speakerRole.belbinTitle, reply)
                        )

                        if (!_liveCallState.value.isMuted) {
                            val profile = speakerRole.voiceProfile()
                            _liveCallState.value = _liveCallState.value.copy(
                                phase = LiveCallPhase.SPEAKING,
                                activeRole = speakerRole,
                                statusText = "${speakerRole.displayName} bol raha hai…",
                                liveCaption = reply
                            )
                            voiceSpeaker.speakAndAwait(
                                key = "live_followup_${speakerRole.id}_${System.currentTimeMillis()}",
                                rawText = reply,
                                pitch = profile.pitch,
                                speechRate = profile.speechRate
                            )
                        }
                    }
                }
                _liveCallState.value = _liveCallState.value.copy(
                    phase = LiveCallPhase.READY_FOR_VOICE,
                    activeRole = TeamRole.BILAL,
                    statusText = "Live Call Active • Aap aur baat kar sakte hain"
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Live voice follow-up failed", e)
                _liveCallState.value = _liveCallState.value.copy(
                    phase = LiveCallPhase.READY_FOR_VOICE,
                    statusText = e.localizedMessage ?: "Voice reply mein masla aaya."
                )
            }
        }
    }

    fun terminateLiveCall() {
        meetingJob?.cancel()
        meetingJob = null
        callTimerJob?.cancel()
        callTimerJob = null
        recordingTickerJob?.cancel()
        recordingTickerJob = null
        voiceRecorder.cancelRecording()
        voiceSpeaker.stop()
        _liveCallState.value = LiveCallUiState()
        if (_meetingUiState.value is MeetingUiState.Running) {
            _meetingUiState.value = MeetingUiState.Completed
        }
    }

    private fun startCallElapsedTimer() {
        if (callTimerJob?.isActive == true) return
        callTimerJob = viewModelScope.launch {
            while (isActive) {
                delay(1_000L)
                if (_liveCallState.value.isActive) {
                    _liveCallState.value = _liveCallState.value.copy(
                        elapsedSeconds = _liveCallState.value.elapsedSeconds + 1
                    )
                }
            }
        }
    }

    fun resetTeamMeeting() {
        terminateLiveCall()
        viewModelScope.launch {
            chatRepository.clearMeeting()
            _meetingUiState.value = MeetingUiState.Idle
        }
    }

    override fun onCleared() {
        super.onCleared()
        recordingTickerJob?.cancel()
        meetingJob?.cancel()
        callTimerJob?.cancel()
        voiceRecorder.cancelRecording()
        voiceSpeaker.shutdown()
    }
}
