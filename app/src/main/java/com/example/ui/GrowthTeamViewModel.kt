package com.example.ui

import android.app.Application
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.GrowthTeamAiRepository
import com.example.data.ai.MeetingTurnContext
import com.example.data.local.ChatHistoryRepository
import com.example.data.local.ChatMessageEntity
import com.example.data.local.GrowthTeamDatabase
import com.example.data.local.MeetingEntryEntity
import com.example.model.MeetingStep
import com.example.model.TeamRole
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.util.UUID

private const val TAG = "GrowthTeamViewModel"

sealed interface BotChatUiState {
    data object Idle : BotChatUiState
    data class Loading(val roleId: String) : BotChatUiState
    data class Streaming(val roleId: String, val text: String) : BotChatUiState
    data class Error(val roleId: String, val message: String) : BotChatUiState
}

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

    private val _selectedRole = MutableStateFlow(TeamRole.ALI)
    val selectedRole: StateFlow<TeamRole> = _selectedRole.asStateFlow()

    val messageCounts: StateFlow<Map<String, Int>> = chatRepository.observeMessageCountsByRole()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyMap()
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

    val meetingEntries: StateFlow<List<MeetingEntryEntity>> = chatRepository.observeMeetingEntries()
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = emptyList()
        )

    private val _meetingUiState = MutableStateFlow<MeetingUiState>(MeetingUiState.Idle)
    val meetingUiState: StateFlow<MeetingUiState> = _meetingUiState.asStateFlow()

    fun selectRole(role: TeamRole) {
        if (_selectedRole.value != role) {
            _selectedRole.value = role
            val current = _chatUiState.value
            if (current is BotChatUiState.Error && current.roleId != role.id) {
                _chatUiState.value = BotChatUiState.Idle
            }
        }
    }

    fun sendChatMessage(rawText: String) {
        val trimmed = rawText.trim()
        if (trimmed.isEmpty()) return

        val role = _selectedRole.value
        val currentState = _chatUiState.value
        if (currentState is BotChatUiState.Loading || currentState is BotChatUiState.Streaming) {
            return
        }

        viewModelScope.launch {
            val priorHistory = activeChatMessages.value
            chatRepository.addMessage(roleId = role.id, isUser = true, text = trimmed)
            _chatUiState.value = BotChatUiState.Loading(role.id)

            try {
                val reply = aiRepository.streamRoleChatReply(
                    role = role,
                    history = priorHistory,
                    userMessage = trimmed,
                    onPartialText = { partial ->
                        if (partial.isNotBlank()) {
                            _chatUiState.value = BotChatUiState.Streaming(role.id, partial)
                        }
                    }
                )
                if (reply.isNotBlank()) {
                    chatRepository.addMessage(roleId = role.id, isUser = false, text = reply)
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
                    message = "Jawab aane mein zyada waqt lag gaya. Internet check kar ke dobara bhejein."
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

    fun resetRoleChat(role: TeamRole) {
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

    fun startTeamMeeting(rawDecision: String) {
        val decision = rawDecision.trim()
        if (decision.isEmpty()) return
        if (_meetingUiState.value is MeetingUiState.Running) return

        viewModelScope.launch {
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
                            }
                        }
                    )

                    if (reply.isBlank()) {
                        _meetingUiState.value = MeetingUiState.Error(
                            "${step.role.displayName} se jawab nahi aaya. Meeting dobara chalayein."
                        )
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
                }

                _meetingUiState.value = MeetingUiState.Completed
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Team meeting timed out", e)
                _meetingUiState.value = MeetingUiState.Error(
                    "Team meeting timeout ho gayi. Dobara try karein."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Team meeting failed", e)
                _meetingUiState.value = MeetingUiState.Error(
                    e.localizedMessage ?: "Team meeting chalane mein masla aaya."
                )
            }
        }
    }

    fun resetTeamMeeting() {
        if (_meetingUiState.value is MeetingUiState.Running) return
        viewModelScope.launch {
            chatRepository.clearMeeting()
            _meetingUiState.value = MeetingUiState.Idle
        }
    }
}
