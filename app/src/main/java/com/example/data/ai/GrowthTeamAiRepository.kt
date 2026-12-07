package com.example.data.ai

import android.util.Log
import com.example.data.local.ChatMessageEntity
import com.example.model.MeetingStep
import com.example.model.TeamRole
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout

private const val TAG = "GrowthTeamAiRepo"
private const val PRIMARY_MODEL_NAME = "gemini-4-hydrogen"
private const val FALLBACK_MODEL_NAME = "gemini-3.5-flash-lite"
private const val PRIMARY_TIMEOUT_MS = 25_000L
private const val FALLBACK_TIMEOUT_MS = 35_000L

private val TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_STATUS_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_SERVER_ERROR_PHRASES = listOf(
    "unavailable",
    "overloaded",
    "high demand",
    "resource exhausted",
    "resource_exhausted",
    "quota",
    "rate limit",
    "too many requests",
    "deadline exceeded"
)

data class MeetingTurnContext(
    val speakerName: String,
    val belbinRole: String,
    val content: String
)

class GrowthTeamAiRepository {

    private data class ModelPair(
        val primary: GenerativeModel,
        val fallback: GenerativeModel
    )

    private fun createModel(
        modelName: String,
        thinkingLevel: ThinkingLevel,
        systemPrompt: String
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            thinkingConfig = thinkingConfig {
                this.thinkingLevel = thinkingLevel
            }
            maxOutputTokens = 2048
        },
        systemInstruction = content {
            text(systemPrompt)
        }
    )

    // Single AI agent configuration switching systemInstruction dynamically per Belbin role
    private val roleModels: Map<TeamRole, ModelPair> by lazy {
        TeamRole.entries.associateWith { role ->
            ModelPair(
                primary = createModel(
                    modelName = PRIMARY_MODEL_NAME,
                    thinkingLevel = ThinkingLevel.LOW,
                    systemPrompt = role.systemInstruction
                ),
                fallback = createModel(
                    modelName = FALLBACK_MODEL_NAME,
                    thinkingLevel = ThinkingLevel.MINIMAL,
                    systemPrompt = role.systemInstruction
                )
            )
        }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        if (e is ServerException) {
            val message = e.message.orEmpty().lowercase()
            if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
                return false
            }
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        pair: ModelPair,
        block: suspend (GenerativeModel) -> T
    ): T {
        try {
            return withTimeout(PRIMARY_TIMEOUT_MS) { block(pair.primary) }
        } catch (e: TimeoutCancellationException) {
            currentCoroutineContext().ensureActive()
            Log.w(TAG, "Primary model timed out after ${PRIMARY_TIMEOUT_MS}ms; falling back", e)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            if (!isTransientAiFailure(e)) {
                throw e
            }
            Log.w(TAG, "Primary model hit transient error; falling back", e)
        }
        return withTimeout(FALLBACK_TIMEOUT_MS) { block(pair.fallback) }
    }

    suspend fun streamRoleChatReply(
        role: TeamRole,
        history: List<ChatMessageEntity>,
        userMessage: String,
        onPartialText: (String) -> Unit
    ): String {
        val pair = roleModels.getValue(role)
        val sdkHistory = history.takeLast(20).map { msg ->
            content(if (msg.isUser) "user" else "model") {
                text(msg.text)
            }
        }

        return runWithFallback(pair) { model ->
            val chat = model.startChat(history = sdkHistory)
            val accumulated = StringBuilder()
            chat.sendMessageStream(userMessage).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onPartialText(accumulated.toString())
                }
            }
            accumulated.toString().trim()
        }
    }

    suspend fun streamMeetingTurn(
        step: MeetingStep,
        decisionTopic: String,
        priorTurns: List<MeetingTurnContext>,
        onPartialText: (String) -> Unit
    ): String {
        val pair = roleModels.getValue(step.role)
        val prompt = buildMeetingPrompt(step, decisionTopic, priorTurns)

        return runWithFallback(pair) { model ->
            val accumulated = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onPartialText(accumulated.toString())
                }
            }
            accumulated.toString().trim()
        }
    }

    private fun buildMeetingPrompt(
        step: MeetingStep,
        decisionTopic: String,
        priorTurns: List<MeetingTurnContext>
    ): String {
        val priorSummary = if (priorTurns.isEmpty()) {
            "Abhi koi teammate nahi bola."
        } else {
            priorTurns.joinToString("\n\n") { turn ->
                "[${turn.speakerName} - ${turn.belbinRole}]:\n${turn.content}"
            }
        }

        return when (step) {
            MeetingStep.BILAL_OPENING -> """
                We are in a "Team Meeting" for Meri Growth Team.
                The Boss (beginner entrepreneur in Pakistan with no business yet) wants the team's input on this decision:
                "$decisionTopic"
                
                As Bilal (Coordinator), open the meeting concisely (5-7 lines max):
                - Frame the core decision clearly.
                - Mention what you want Sara, Zara, Munshi, Ali, and Ustad to address in this meeting.
                - Keep it crisp using your Decision / Kis se poochhein / Mera pehla mashwara / Risk / Deadline style (brief opening version).
            """.trimIndent()

            MeetingStep.SARA_RESEARCH -> """
                We are in a "Team Meeting" moderated by Bilal.
                Boss's Decision: "$decisionTopic"
                Discussion so far:
                $priorSummary
                
                Now it's your turn, Sara (Resource Investigator). Give concise, high-value Pakistan-specific options & free resources (5-8 lines max) and end with your signature line.
            """.trimIndent()

            MeetingStep.ZARA_IDEAS -> """
                We are in a "Team Meeting" moderated by Bilal.
                Boss's Decision: "$decisionTopic"
                Discussion so far:
                $priorSummary
                
                Now it's your turn, Zara (Plant). Pitch 1-2 fresh creative ideas or free marketing angles for Pakistan (5-8 lines max) and end with your signature line.
            """.trimIndent()

            MeetingStep.MUNSHI_EVAL -> """
                We are in a "Team Meeting" moderated by Bilal.
                Boss's Decision: "$decisionTopic"
                Discussion so far:
                $priorSummary
                
                Now it's your turn, Munshi (Monitor Evaluator). Do simple PKR/time math on what Sara & Zara suggested, point out any risk of waste (5-8 lines max), and end with your signature line.
            """.trimIndent()

            MeetingStep.ALI_ACTION -> """
                We are in a "Team Meeting" moderated by Bilal.
                Boss's Decision: "$decisionTopic"
                Discussion so far:
                $priorSummary
                
                Now it's your turn, Ali (Implementer). Convert the team's ideas into today's practical top 3 time-boxed tasks (5-8 lines max) and end with your signature line.
            """.trimIndent()

            MeetingStep.USTAD_MENTOR -> """
                We are in a "Team Meeting" moderated by Bilal.
                Boss's Decision: "$decisionTopic"
                Discussion so far:
                $priorSummary
                
                Now it's your turn, Ustad (Teamworker + Specialist). Give your concise mentor wrap-up strictly under 10 lines using Shabash / Galti / Kal ka target / Ustad ki baat and ending with "Chalo, kaam par lago."
            """.trimIndent()

            MeetingStep.BILAL_SUMMARY -> """
                We are wrapping up the "Team Meeting" for Meri Growth Team.
                Boss's Decision: "$decisionTopic"
                All teammates have spoken:
                $priorSummary
                
                Now as Bilal (Coordinator + Shaper + Completer Finisher), moderate and deliver the FINAL SUMMARY & QUALITY CHECK so the Boss walks away with total clarity.
                Synthesize the best points from Sara, Zara, Munshi, Ali, and Ustad, push for immediate execution speed (Shaper), and state 1 quality check (Completer Finisher).
                Follow your exact 5-part format:
                Decision: ...
                Kis se poochhein: ...
                Mera pehla mashwara: ...
                Risk: ...
                Deadline: ...
            """.trimIndent()
        }
    }
}
