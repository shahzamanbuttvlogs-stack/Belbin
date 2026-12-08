package com.example.data.ai

import android.graphics.Bitmap
import android.util.Log
import com.example.model.AiChatResult
import com.example.model.WebSource
import com.google.firebase.Firebase
import com.google.firebase.ai.GenerativeModel
import com.google.firebase.ai.ai
import com.google.firebase.ai.type.CodeExecutionResultPart
import com.google.firebase.ai.type.ExecutableCodePart
import com.google.firebase.ai.type.FirebaseAIException
import com.google.firebase.ai.type.ImagePart
import com.google.firebase.ai.type.QuotaExceededException
import com.google.firebase.ai.type.RequestTimeoutException
import com.google.firebase.ai.type.ResponseModality
import com.google.firebase.ai.type.Schema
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
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private const val TAG = "StudyAutomationAiRepo"
private const val PRIMARY_MODEL = "gemini-3.5-flash-lite"
private const val FALLBACK_MODEL = "gemini-3.8-flash"
private const val TERTIARY_MODEL = "gemini-4-hydrogen"
private const val IMAGE_GEN_MODEL = "gemini-nano-banana-2.1"
private const val PRIMARY_TIMEOUT_MS = 20_000L
private const val FALLBACK_TIMEOUT_MS = 20_000L
private const val TERTIARY_TIMEOUT_MS = 18_000L
private const val IMAGE_GEN_TIMEOUT_MS = 60_000L

private val TRANSIENT_HTTP_REGEX = Regex("\\b(?:429|503|504)\\b")
private val NON_TRANSIENT_HTTP_REGEX = Regex("\\b(?:400|401|403)\\b")
private val TRANSIENT_PHRASES = listOf(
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

data class GeneratedFlashcard(
    val frontQuestion: String,
    val backAnswer: String
)

data class QuizQuestion(
    val question: String,
    val options: List<String>,
    val correctIndex: Int,
    val explanation: String
)

data class GeneratedEmailDraft(
    val subject: String,
    val body: String
)

data class GeneratedDailyRoutine(
    val summaryTitle: String,
    val calendarEventTitle: String,
    val calendarNotes: String,
    val alarmHour: Int,
    val alarmMinute: Int,
    val emailSubject: String,
    val emailBody: String
)

class StudyAutomationAiRepository {

    private val studySystemPrompt = """
        You are an expert Pakistani Study Coach & Tutor inside "Meri Growth Team".
        Teach clearly in simple Roman Urdu mixed with clean English academic/technical terms.
        Always give relatable Pakistani examples, clear bullet points, and practical memory tricks so a student can master their complete study on mobile.
    """.trimIndent()

    private val flashcardsSchema = Schema.obj(
        properties = mapOf(
            "cards" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "front" to Schema.string(description = "Short clear question or concept prompt"),
                        "back" to Schema.string(description = "Concise answer in simple Roman Urdu + English")
                    )
                ),
                description = "List of 5 study flashcards"
            )
        )
    )

    private val quizSchema = Schema.obj(
        properties = mapOf(
            "questions" to Schema.array(
                items = Schema.obj(
                    properties = mapOf(
                        "question" to Schema.string(description = "MCQ question in Roman Urdu + English"),
                        "options" to Schema.array(
                            items = Schema.string(),
                            description = "Exactly 4 answer choices"
                        ),
                        "correctIndex" to Schema.integer(description = "0-based index (0 to 3) of the right option"),
                        "explanation" to Schema.string(description = "Short 1-2 line Roman Urdu + English explanation")
                    )
                ),
                description = "List of 5 multiple-choice questions"
            )
        )
    )

    private val emailDraftSchema = Schema.obj(
        properties = mapOf(
            "subject" to Schema.string(description = "Clear professional email subject line"),
            "body" to Schema.string(description = "Complete ready-to-send email body")
        )
    )

    private val routineSchema = Schema.obj(
        properties = mapOf(
            "summaryTitle" to Schema.string(description = "Short encouraging routine headline"),
            "calendarEventTitle" to Schema.string(description = "Calendar study event title"),
            "calendarNotes" to Schema.string(description = "Actionable study checklist for Calendar description"),
            "alarmHour" to Schema.integer(description = "24-hour clock hour (0-23) for study alarm"),
            "alarmMinute" to Schema.integer(description = "Minute (0-59) for study alarm"),
            "emailSubject" to Schema.string(description = "Daily study progress email subject"),
            "emailBody" to Schema.string(description = "Short study accountability email body")
        )
    )

    private fun createTutorModel(
        modelName: String,
        level: ThinkingLevel,
        liveWeb: Boolean,
        codeMath: Boolean
    ): GenerativeModel {
        val today = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val toolsList = buildList {
            if (liveWeb) {
                add(Tool.googleSearch())
                add(Tool.urlContext())
            }
            if (codeMath) {
                add(Tool.codeExecution())
            }
        }
        val extraHint = buildString {
            append("\nCurrent Date: $today.")
            if (liveWeb) append(" Use Google Search for latest syllabus, exam news, coding docs, or current facts.")
            if (codeMath) append(" Use Python Code Execution to verify math, accounting, physics, or programming steps.")
        }
        return Firebase.ai.generativeModel(
            modelName = modelName,
            tools = toolsList.ifEmpty { null },
            generationConfig = generationConfig {
                thinkingConfig = thinkingConfig { thinkingLevel = level }
                maxOutputTokens = 8192
            },
            systemInstruction = content { text(studySystemPrompt + extraHint) }
        )
    }

    private fun createJsonModel(
        modelName: String,
        level: ThinkingLevel,
        schema: Schema,
        instruction: String
    ): GenerativeModel = Firebase.ai.generativeModel(
        modelName = modelName,
        generationConfig = generationConfig {
            responseMimeType = "application/json"
            responseSchema = schema
            maxOutputTokens = 8192
            thinkingConfig = thinkingConfig { thinkingLevel = level }
        },
        systemInstruction = content { text(instruction) }
    )

    private val imageGenerationModel: GenerativeModel by lazy {
        Firebase.ai.generativeModel(
            modelName = IMAGE_GEN_MODEL,
            generationConfig = generationConfig {
                responseModalities = listOf(ResponseModality.IMAGE)
            }
        )
    }

    private val primaryFlashcardModel by lazy {
        createJsonModel(PRIMARY_MODEL, ThinkingLevel.MINIMAL, flashcardsSchema, studySystemPrompt)
    }
    private val fallbackFlashcardModel by lazy {
        createJsonModel(FALLBACK_MODEL, ThinkingLevel.LOW, flashcardsSchema, studySystemPrompt)
    }
    private val tertiaryFlashcardModel by lazy {
        createJsonModel(TERTIARY_MODEL, ThinkingLevel.LOW, flashcardsSchema, studySystemPrompt)
    }

    private val primaryQuizModel by lazy {
        createJsonModel(PRIMARY_MODEL, ThinkingLevel.MINIMAL, quizSchema, studySystemPrompt)
    }
    private val fallbackQuizModel by lazy {
        createJsonModel(FALLBACK_MODEL, ThinkingLevel.LOW, quizSchema, studySystemPrompt)
    }
    private val tertiaryQuizModel by lazy {
        createJsonModel(TERTIARY_MODEL, ThinkingLevel.LOW, quizSchema, studySystemPrompt)
    }

    private val emailSystemPrompt =
        "You are an executive assistant helping a Pakistani student & beginner entrepreneur draft crisp, polite, effective emails."

    private val primaryEmailModel by lazy {
        createJsonModel(PRIMARY_MODEL, ThinkingLevel.MINIMAL, emailDraftSchema, emailSystemPrompt)
    }
    private val fallbackEmailModel by lazy {
        createJsonModel(FALLBACK_MODEL, ThinkingLevel.LOW, emailDraftSchema, emailSystemPrompt)
    }
    private val tertiaryEmailModel by lazy {
        createJsonModel(TERTIARY_MODEL, ThinkingLevel.LOW, emailDraftSchema, emailSystemPrompt)
    }

    private val primaryRoutineModel by lazy {
        createJsonModel(PRIMARY_MODEL, ThinkingLevel.MINIMAL, routineSchema, studySystemPrompt)
    }
    private val fallbackRoutineModel by lazy {
        createJsonModel(FALLBACK_MODEL, ThinkingLevel.LOW, routineSchema, studySystemPrompt)
    }
    private val tertiaryRoutineModel by lazy {
        createJsonModel(TERTIARY_MODEL, ThinkingLevel.LOW, routineSchema, studySystemPrompt)
    }

    private fun isTransientFailure(e: Exception): Boolean {
        if (e is RequestTimeoutException || e is QuotaExceededException) return true
        val msg = e.message.orEmpty().lowercase()
        if ("app check" in msg || NON_TRANSIENT_HTTP_REGEX.containsMatchIn(msg)) return false
        if (e is ServerException || e is FirebaseAIException) {
            return TRANSIENT_HTTP_REGEX.containsMatchIn(msg) || TRANSIENT_PHRASES.any { it in msg }
        }
        return false
    }

    private suspend fun <T> runWithFallback(
        primary: GenerativeModel,
        fallback: GenerativeModel,
        tertiary: GenerativeModel? = null,
        block: suspend (GenerativeModel) -> T
    ): T {
        val tiers = buildList {
            add(primary to PRIMARY_TIMEOUT_MS)
            add(fallback to FALLBACK_TIMEOUT_MS)
            if (tertiary != null) add(tertiary to TERTIARY_TIMEOUT_MS)
        }
        var lastError: Exception? = null
        for ((idx, pair) in tiers.withIndex()) {
            val (model, timeoutMs) = pair
            try {
                return withTimeout(timeoutMs) { block(model) }
            } catch (e: TimeoutCancellationException) {
                currentCoroutineContext().ensureActive()
                lastError = e
                Log.w(TAG, "Study model tier $idx timed out; trying next tier", e)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                if (!isTransientFailure(e)) throw e
                lastError = e
                Log.w(TAG, "Study model tier $idx hit transient limit; rotating", e)
            }
            if (idx < tiers.lastIndex) {
                delay(900L)
            }
        }
        throw lastError ?: IllegalStateException("AI quota busy hai, thori dair baad dobara try karein.")
    }

    suspend fun streamStudyExplanation(
        subject: String,
        topic: String,
        image: Bitmap?,
        docBytes: ByteArray? = null,
        docMimeType: String? = null,
        docName: String? = null,
        liveWeb: Boolean = true,
        codeMath: Boolean = false,
        onPartialText: (String) -> Unit
    ): AiChatResult {
        val promptContent = content("user") {
            if (image != null) {
                image(image)
            }
            if (docBytes != null && !docMimeType.isNullOrBlank()) {
                inlineData(docBytes, docMimeType)
            }
            val topicDesc = topic.ifBlank {
                when {
                    docName != null -> "Explain the attached document ($docName) clearly."
                    image != null -> "Explain the textbook/notes page in this image clearly."
                    else -> subject
                }
            }
            text(
                """
                Subject: $subject
                Topic / Question: $topicDesc
                ${if (docName != null) "Attached Document: $docName" else ""}
                
                Teach this thoroughly in simple Roman Urdu + English so a student can understand everything on mobile:
                1. Aasan Definition (Simple Overview)
                2. Key Points (3-5 clear bullets)
                3. Real-Life Pakistani Example (or solved calculation/code if math/coding)
                4. Quick Revision Tip / Yaad Rakhne ki Trick
                """.trimIndent()
            )
        }

        val primary = createTutorModel(PRIMARY_MODEL, ThinkingLevel.MINIMAL, liveWeb, codeMath)
        val fallback = createTutorModel(
            FALLBACK_MODEL,
            ThinkingLevel.LOW,
            liveWeb = liveWeb && !codeMath,
            codeMath = codeMath && !liveWeb
        )
        val tertiary = createTutorModel(
            TERTIARY_MODEL,
            ThinkingLevel.LOW,
            liveWeb = liveWeb && !codeMath,
            codeMath = codeMath && !liveWeb
        )

        return runWithFallback(primary, fallback, tertiary) { model ->
            val buffer = StringBuilder()
            val codeBlocks = mutableListOf<String>()
            val resultBlocks = mutableListOf<String>()
            val sourcesMap = linkedMapOf<String, WebSource>()

            model.generateContentStream(promptContent).collect { chunk ->
                val delta = chunk.text
                if (!delta.isNullOrEmpty()) {
                    buffer.append(delta)
                    onPartialText(buffer.toString())
                }
                chunk.candidates.forEach { candidate ->
                    candidate.content.parts.forEach { part ->
                        when (part) {
                            is ExecutableCodePart -> {
                                val code = part.code.trim()
                                if (code.isNotEmpty()) codeBlocks.add("# ${part.language}\n$code")
                            }
                            is CodeExecutionResultPart -> {
                                val out = part.output.trim()
                                if (out.isNotEmpty()) resultBlocks.add("Output (${part.outcome}):\n$out")
                            }
                        }
                    }
                    candidate.groundingMetadata?.groundingChunks?.forEach { gc ->
                        val web = gc.web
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
            }

            val combinedCode = buildString {
                if (codeBlocks.isNotEmpty()) append(codeBlocks.joinToString("\n\n"))
                if (resultBlocks.isNotEmpty()) {
                    if (isNotEmpty()) append("\n\n")
                    append(resultBlocks.joinToString("\n\n"))
                }
            }.trim().takeIf { it.isNotEmpty() }

            AiChatResult(
                text = buffer.toString().trim(),
                sources = sourcesMap.values.toList(),
                codeOutput = combinedCode
            )
        }
    }

    suspend fun generateFlashcards(
        subject: String,
        topic: String,
        image: Bitmap?,
        docBytes: ByteArray? = null,
        docMimeType: String? = null
    ): List<GeneratedFlashcard> {
        val promptContent = content("user") {
            if (image != null) {
                image(image)
            }
            if (docBytes != null && !docMimeType.isNullOrBlank()) {
                inlineData(docBytes, docMimeType)
            }
            text(
                "Create 5 crisp, high-yield study flashcards for Subject: '$subject', Topic: '${topic.ifBlank { "attached notes or document" }}' in simple Roman Urdu + English."
            )
        }

        val jsonStr = runWithFallback(primaryFlashcardModel, fallbackFlashcardModel, tertiaryFlashcardModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        val root = JSONObject(jsonStr)
        val array = root.getJSONArray("cards")
        return (0 until array.length()).map { i ->
            val item = array.getJSONObject(i)
            GeneratedFlashcard(
                frontQuestion = item.getString("front"),
                backAnswer = item.getString("back")
            )
        }
    }

    suspend fun generateQuiz(
        subject: String,
        topic: String,
        image: Bitmap?,
        docBytes: ByteArray? = null,
        docMimeType: String? = null
    ): List<QuizQuestion> {
        val promptContent = content("user") {
            if (image != null) {
                image(image)
            }
            if (docBytes != null && !docMimeType.isNullOrBlank()) {
                inlineData(docBytes, docMimeType)
            }
            text(
                "Create a 5-question multiple choice practice quiz for Subject: '$subject', Topic: '${topic.ifBlank { "attached notes or document" }}'. Keep questions clear and explanations in Roman Urdu + English."
            )
        }

        val jsonStr = runWithFallback(primaryQuizModel, fallbackQuizModel, tertiaryQuizModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(promptContent).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        val root = JSONObject(jsonStr)
        val array = root.getJSONArray("questions")
        return (0 until array.length()).map { i ->
            val item = array.getJSONObject(i)
            val optsArr = item.getJSONArray("options")
            val opts = (0 until optsArr.length()).map { j -> optsArr.getString(j) }
            val safeIdx = item.optInt("correctIndex", 0).coerceIn(0, (opts.size - 1).coerceAtLeast(0))
            QuizQuestion(
                question = item.getString("question"),
                options = opts,
                correctIndex = safeIdx,
                explanation = item.optString("explanation", "")
            )
        }
    }

    suspend fun generateAiImage(
        prompt: String,
        referenceBitmap: Bitmap? = null
    ): Bitmap? = withTimeout(IMAGE_GEN_TIMEOUT_MS) {
        val response = if (referenceBitmap != null) {
            imageGenerationModel.generateContent(
                content {
                    image(referenceBitmap)
                    text(prompt)
                }
            )
        } else {
            imageGenerationModel.generateContent(prompt)
        }
        response.candidates.firstOrNull()
            ?.content?.parts?.filterIsInstance<ImagePart>()
            ?.firstOrNull()?.image
    }

    suspend fun generateGmailDraft(
        templateType: String,
        userGoal: String,
        subjectContext: String
    ): GeneratedEmailDraft {
        val prompt = """
            Email Type: $templateType
            Study / Growth Subject: $subjectContext
            User's Request / Details: $userGoal
            
            Write a polished, natural email ready to send via Gmail. Keep it concise, respectful, and effective.
        """.trimIndent()

        val jsonStr = runWithFallback(primaryEmailModel, fallbackEmailModel, tertiaryEmailModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        val root = JSONObject(jsonStr)
        return GeneratedEmailDraft(
            subject = root.getString("subject"),
            body = root.getString("body")
        )
    }

    suspend fun generateAutomatedStudyRoutine(
        subject: String,
        preferredTime: String,
        goal: String
    ): GeneratedDailyRoutine {
        val prompt = """
            Create an automated daily study bundle for a Pakistani student:
            Subject: $subject
            Preferred Alarm/Start Time (24h or text): $preferredTime
            Goal: $goal
            
            Return:
            - summaryTitle: motivating Roman Urdu + English title
            - calendarEventTitle: crisp title for Google Calendar
            - calendarNotes: 3-bullet study plan for Calendar description
            - alarmHour & alarmMinute: matching the preferred start time (default 8 and 0 if unclear)
            - emailSubject & emailBody: a short daily study commitment/check-in email the user can send to themselves or their mentor via Gmail.
        """.trimIndent()

        val jsonStr = runWithFallback(primaryRoutineModel, fallbackRoutineModel, tertiaryRoutineModel) { model ->
            val buffer = StringBuilder()
            model.generateContentStream(prompt).collect { chunk ->
                buffer.append(chunk.text.orEmpty())
            }
            buffer.toString()
        }

        val root = JSONObject(jsonStr)
        return GeneratedDailyRoutine(
            summaryTitle = root.getString("summaryTitle"),
            calendarEventTitle = root.getString("calendarEventTitle"),
            calendarNotes = root.getString("calendarNotes"),
            alarmHour = root.optInt("alarmHour", 8).coerceIn(0, 23),
            alarmMinute = root.optInt("alarmMinute", 0).coerceIn(0, 59),
            emailSubject = root.getString("emailSubject"),
            emailBody = root.getString("emailBody")
        )
    }
}
