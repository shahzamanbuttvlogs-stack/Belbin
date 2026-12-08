package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.data.local.ChatMessageEntity
import com.example.model.AiChatResult
import com.example.model.ChatCapabilitiesConfig
import com.example.model.MeetingStep
import com.example.model.TeamRole
import com.example.model.WebSource
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.CodeExecutionResultPart
import com.google.firebase.ai.type.ExecutableCodePart
import com.google.firebase.ai.type.FirebaseAIException
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ServerException
import com.google.firebase.ai.type.ThinkingLevel
import com.google.firebase.ai.type.Tool
import com.google.firebase.ai.type.content
import com.google.firebase.ai.type.generationConfig
import com.google.firebase.ai.type.thinkingConfig
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.delay
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withTimeout
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

private const val TAG = "GrowthTeamAiRepo"
private const val PRIMARY_MODEL_NAME = "gemini-3.5-flash-lite"
private const val FALLBACK_MODEL_NAME = "gemini-3.8-flash"
private const val TERTIARY_MODEL_NAME = "gemini-4-hydrogen"
private const val PRIMARY_TIMEOUT_MS = 20_000L
private const val FALLBACK_TIMEOUT_MS = 20_000L
private const val TERTIARY_TIMEOUT_MS = 18_000L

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
    "rate_limit",
    "limit exceed",
    "too many requests",
    "deadline exceeded",
    "try again",
    "busy"
)

data class MeetingTurnContext(
    val speakerName: String,
    val belbinRole: String,
    val content: String
)

class GrowthTeamAiRepository {

    private data class ModelCacheKey(
        val roleId: String,
        val modelName: String,
        val liveWeb: Boolean,
        val codeMath: Boolean,
        val deepThink: Boolean
    )

    private val modelCache = ConcurrentHashMap<ModelCacheKey, GenerativeModel>()

    private fun currentDateFormatted(): String =
        SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    private fun getOrCreateModel(
        role: TeamRole,
        modelName: String,
        capabilities: ChatCapabilitiesConfig
    ): GenerativeModel {
        val key = ModelCacheKey(
            roleId = role.id,
            modelName = modelName,
            liveWeb = capabilities.liveWeb,
            codeMath = capabilities.codeMath,
            deepThink = capabilities.deepThink
        )
        return modelCache.getOrPut(key) {
            val toolsList = buildList {
                if (capabilities.liveWeb) {
                    add(Tool.googleSearch())
                    add(Tool.urlContext())
                }
                if (capabilities.codeMath) {
                    add(Tool.codeExecution())
                }
            }

            val liveAddendum = buildString {
                append("\n\nSYSTEM CONTEXT & CAPABILITIES (Current Date: ${currentDateFormatted()}):")
                if (capabilities.liveWeb) {
                    append("\n- Live Google Search & URL Context are ACTIVE. Use live web search whenever the user asks about current prices, USD/PKR rates, news, 2025/2026 schemes, courses, stats, or any link/URL.")
                }
                if (capabilities.codeMath) {
                    append("\n- Code Execution tool is ACTIVE. For ANY math, PKR profit/loss calculation, percentages, conversions, or programming logic, execute Python code via the code execution tool to get 100% verified numbers.")
                }
            }

            Firebase.ai.generativeModel(
                modelName = modelName,
                tools = toolsList.ifEmpty { null },
                generationConfig = generationConfig {
                    thinkingConfig = thinkingConfig {
                        this.thinkingLevel = when {
                            modelName == PRIMARY_MODEL_NAME && capabilities.deepThink -> ThinkingLevel.HIGH
                            modelName == PRIMARY_MODEL_NAME -> ThinkingLevel.MINIMAL
                            capabilities.deepThink -> ThinkingLevel.HIGH
                            else -> ThinkingLevel.LOW
                        }
                        if (capabilities.deepThink) {
                            this.includeThoughts = true
                        }
                    }
                    maxOutputTokens = 8192
                },
                systemInstruction = content {
                    text(role.systemInstruction + liveAddendum)
                }
            )
        }
    }

    private fun isTransientAiFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) {
            return true
        }
        val message = e.message.orEmpty().lowercase()
        if ("app check" in message || NON_TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message)) {
            return false
        }
        if (e is ServerException || e is FirebaseAIException) {
            return TRANSIENT_HTTP_STATUS_REGEX.containsMatchIn(message) ||
                TRANSIENT_SERVER_ERROR_PHRASES.any { phrase -> phrase in message }
        }
        return false
    }

    private fun isToolCombinationError(e: Exception): Boolean {
        val msg = e.message.orEmpty().lowercase()
        return ("400" in msg || "invalid" in msg || "support" in msg) &&
            ("tool" in msg || "code_execution" in msg || "search" in msg || "url_context" in msg)
    }

    private suspend fun <T> runWithFallback(
        role: TeamRole,
        capabilities: ChatCapabilitiesConfig,
        block: suspend (GenerativeModel) -> T
    ): T {
        val modelTiers = listOf(
            PRIMARY_MODEL_NAME to PRIMARY_TIMEOUT_MS,
            FALLBACK_MODEL_NAME to FALLBACK_TIMEOUT_MS,
            TERTIARY_MODEL_NAME to TERTIARY_TIMEOUT_MS
        )

        var lastError: Exception? = null
        for ((index, tier) in modelTiers.withIndex()) {
            val (modelName, timeoutMs) = tier
            val tierCaps = if (index > 0 && capabilities.liveWeb && capabilities.codeMath) {
                capabilities.copy(codeMath = false)
            } else {
                capabilities
            }
            val model = getOrCreateModel(role, modelName, tierCaps)
            try {
                return withTimeout(timeoutMs) { block(model) }
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                lastError = e
                Log.w(TAG, "$modelName timed out after ${timeoutMs}ms; trying next model tier", e)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (tierCaps.liveWeb && tierCaps.codeMath && isToolCombinationError(e)) {
                    Log.w(TAG, "Combined tools rejected by endpoint; retrying with codeMath priority", e)
                    val codeOnlyCaps = tierCaps.copy(liveWeb = false, codeMath = true)
                    val retryPrimary = getOrCreateModel(role, modelName, codeOnlyCaps)
                    try {
                        return withTimeout(timeoutMs) { block(retryPrimary) }
                    } catch (retryEx: Exception) {
                        if (retryEx is CancellationException && retryEx !is TimeoutCancellationException) {
                            throw retryEx
                        }
                        if (!isTransientAiFailure(retryEx) && retryEx !is TimeoutCancellationException) {
                            throw retryEx
                        }
                        lastError = retryEx
                    }
                } else if (!isTransientAiFailure(e)) {
                    throw e
                } else {
                    lastError = e
                    Log.w(TAG, "$modelName hit transient quota/rate error; rotating to next model", e)
                }
            }
            if (index < modelTiers.lastIndex) {
                delay(900L)
            }
        }
        throw lastError ?: IllegalStateException("All AI model tiers were busy. Thori dair baad dobara try karein.")
    }

    suspend fun streamRoleChatReply(
        role: TeamRole,
        history: List<ChatMessageEntity>,
        userMessage: String,
        attachedImage: Bitmap? = null,
        attachedAudioBytes: ByteArray? = null,
        attachedDocBytes: ByteArray? = null,
        attachedDocMimeType: String? = null,
        attachedDocName: String? = null,
        capabilities: ChatCapabilitiesConfig = ChatCapabilitiesConfig(),
        onPartialUpdate: (text: String, thinking: String?) -> Unit
    ): AiChatResult {
        val sdkHistory = history.takeLast(50).map { msg ->
            content(if (msg.isUser) "user" else "model") {
                text(msg.text)
            }
        }

        val promptContent = content("user") {
            if (attachedImage != null) {
                image(attachedImage)
            }
            if (attachedAudioBytes != null) {
                inlineData(attachedAudioBytes, "audio/mp4")
            }
            if (attachedDocBytes != null && !attachedDocMimeType.isNullOrBlank()) {
                inlineData(attachedDocBytes, attachedDocMimeType)
            }
            val promptText = when {
                userMessage.isNotBlank() && attachedDocName != null ->
                    "Attached document: $attachedDocName.\n$userMessage"
                userMessage.isNotBlank() -> userMessage
                attachedAudioBytes != null ->
                    "Listen carefully to this voice message (in Urdu, Roman Urdu, or English). First briefly note in 1 short line what you heard if helpful, then answer directly in character."
                attachedDocBytes != null ->
                    "Carefully read the attached document ($attachedDocName) and explain/analyze its key points for the Boss in your Belbin role."
                attachedImage != null ->
                    "Analyze this image carefully and guide the Boss in your Belbin team role."
                else -> userMessage
            }
            text(promptText)
        }

        return runWithFallback(role, capabilities) { model ->
            val chat = model.startChat(history = sdkHistory)
            val textAcc = StringBuilder()
            val thoughtAcc = StringBuilder()
            val codeBlocks = mutableListOf<String>()
            val resultBlocks = mutableListOf<String>()
            val sourcesMap = linkedMapOf<String, WebSource>()

            chat.sendMessageStream(promptContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    textAcc.append(delta)
                }
                val thoughtDelta = chunk.thoughtSummary
                if (!thoughtDelta.isNullOrBlank()) {
                    thoughtAcc.append(thoughtDelta)
                }

                chunk.candidates.forEach { candidate ->
                    candidate.content.parts.forEach { part ->
                        when (part) {
                            is ExecutableCodePart -> {
                                val code = part.code.trim()
                                if (code.isNotEmpty()) {
                                    codeBlocks.add("# ${part.language}\n$code")
                                }
                            }
                            is CodeExecutionResultPart -> {
                                val output = part.output.trim()
                                if (output.isNotEmpty()) {
                                    resultBlocks.add("Output (${part.outcome}):\n$output")
                                }
                            }
                        }
                    }

                    candidate.groundingMetadata?.groundingChunks?.forEach { groundingChunk ->
                        val web = groundingChunk.web
                        val uri = web?.uri
                        if (!uri.isNullOrBlank()) {
                            val domain = web.domain.orEmpty()
                            val title = web.title.orEmpty().ifBlank { domain.ifBlank { uri } }
                            sourcesMap.putIfAbsent(
                                uri,
                                WebSource(
                                    title = title,
                                    url = uri,
                                    domain = domain
                                )
                            )
                        }
                    }
                }

                if (textAcc.isNotEmpty() || thoughtAcc.isNotEmpty()) {
                    onPartialUpdate(
                        textAcc.toString(),
                        thoughtAcc.toString().trim().takeIf { it.isNotEmpty() }
                    )
                }
            }

            val combinedCode = buildString {
                if (codeBlocks.isNotEmpty()) {
                    append(codeBlocks.joinToString("\n\n"))
                }
                if (resultBlocks.isNotEmpty()) {
                    if (isNotEmpty()) append("\n\n")
                    append(resultBlocks.joinToString("\n\n"))
                }
            }.trim().takeIf { it.isNotEmpty() }

            AiChatResult(
                text = textAcc.toString().trim(),
                sources = sourcesMap.values.toList(),
                thinkingSummary = thoughtAcc.toString().trim().takeIf { it.isNotEmpty() },
                codeOutput = combinedCode
            )
        }
    }

    suspend fun streamMeetingTurn(
        step: MeetingStep,
        decisionTopic: String,
        priorTurns: List<MeetingTurnContext>,
        onPartialText: (String) -> Unit
    ): String {
        val meetingCaps = ChatCapabilitiesConfig(
            liveWeb = step.role == TeamRole.SARA || step.role == TeamRole.BILAL,
            codeMath = step.role == TeamRole.MUNSHI,
            deepThink = false
        )
        val prompt = buildMeetingPrompt(step, decisionTopic, priorTurns)

        return runWithFallback(step.role, meetingCaps) { model ->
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
                
                Now it's your turn, Sara (Resource Investigator). Use live web info if relevant and give concise, high-value Pakistan-specific options & free resources (5-8 lines max) and end with your signature line.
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
                
                Now it's your turn, Munshi (Monitor Evaluator). Do simple, exact PKR/time math on what Sara & Zara suggested, point out any risk of waste (5-8 lines max), and end with your signature line.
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

    suspend fun streamLiveVoiceMeetingReply(
        role: TeamRole,
        decisionTopic: String,
        priorTurns: List<MeetingTurnContext>,
        bossFollowUpText: String? = null,
        bossAudioBytes: ByteArray? = null,
        onPartialText: (String) -> Unit
    ): String {
        val caps = ChatCapabilitiesConfig(
            liveWeb = role == TeamRole.SARA || role == TeamRole.BILAL,
            codeMath = role == TeamRole.MUNSHI,
            deepThink = false
        )
        val historySummary = if (priorTurns.isEmpty()) {
            "Meeting abhi shuru ho rahi hai."
        } else {
            priorTurns.takeLast(14).joinToString("\n\n") {
                "[${it.speakerName}]: ${it.content}"
            }
        }
        val promptContent = content("user") {
            if (bossAudioBytes != null) {
                inlineData(bossAudioBytes, "audio/mp4")
            }
            text(
                """
                We are on a LIVE VOICE TEAM CALL with the Boss (like a phone call).
                Keep your reply conversational, natural to hear aloud, and concise (3 to 5 crisp sentences max) while staying in your Belbin role & signature ending.
                Topic: "$decisionTopic"
                Recent live discussion:
                $historySummary
                
                ${
                    when {
                        bossAudioBytes != null ->
                            "Listen to what the Boss just spoke on the live call and reply directly to them in character."
                        !bossFollowUpText.isNullOrBlank() ->
                            "Boss just asked live: \"$bossFollowUpText\". Respond directly to them."
                        else ->
                            "Give your live voice perspective now."
                    }
                }
                """.trimIndent()
            )
        }

        return runWithFallback(role, caps) { model ->
            val accumulated = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    accumulated.append(delta)
                    onPartialText(accumulated.toString())
                }
            }
            accumulated.toString().trim()
        }
    }
}
