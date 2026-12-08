package com.example.ui

import android.app.Application
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.provider.OpenableColumns
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.ai.GeneratedDailyRoutine
import com.example.data.ai.QuizQuestion
import com.example.data.ai.StudyAutomationAiRepository
import com.example.data.local.ConnectedAppEntity
import com.example.data.local.FlashcardEntity
import com.example.data.local.GrowthTeamDatabase
import com.example.data.local.StudyNoteEntity
import com.example.data.local.StudyRepository
import com.example.data.local.StudySessionEntity
import com.example.model.PendingDocumentAttachment
import com.example.model.WebSourceSerializer
import com.example.notifications.NotificationHelper
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "StudyAutomationVM"
private const val FOCUS_DURATION_SECONDS = 25 * 60
private const val BREAK_DURATION_SECONDS = 5 * 60
private const val MAX_STUDY_DOC_BYTES = 18 * 1024 * 1024

sealed interface StudyTutorUiState {
    data object Idle : StudyTutorUiState
    data object Loading : StudyTutorUiState
    data class Streaming(val text: String) : StudyTutorUiState
    data class Success(val topic: String, val text: String) : StudyTutorUiState
    data class Error(val message: String) : StudyTutorUiState
}

sealed interface QuizUiState {
    data object Idle : QuizUiState
    data object Loading : QuizUiState
    data class Active(
        val topic: String,
        val questions: List<QuizQuestion>,
        val currentIndex: Int,
        val selectedOptionIndex: Int?,
        val score: Int,
        val isFinished: Boolean
    ) : QuizUiState

    data class Error(val message: String) : QuizUiState
}

sealed interface EmailDraftUiState {
    data object Idle : EmailDraftUiState
    data object Loading : EmailDraftUiState
    data class Ready(val subject: String, val body: String) : EmailDraftUiState
    data class Error(val message: String) : EmailDraftUiState
}

sealed interface RoutineUiState {
    data object Idle : RoutineUiState
    data object Loading : RoutineUiState
    data class Ready(val routine: GeneratedDailyRoutine) : RoutineUiState
    data class Error(val message: String) : RoutineUiState
}

sealed interface ImageGenUiState {
    data object Idle : ImageGenUiState
    data object Loading : ImageGenUiState
    data class Success(val prompt: String, val bitmap: Bitmap) : ImageGenUiState
    data class Error(val message: String) : ImageGenUiState
}

enum class AppVisualTheme {
    CYBER_CORE,
    CLASSIC_JADE,
    NIGHT_STUDY
}

class StudyAndAutomationViewModel(application: Application) : AndroidViewModel(application) {

    private val studyRepository = StudyRepository(
        GrowthTeamDatabase.getInstance(application).growthTeamDao()
    )
    private val aiRepository = StudyAutomationAiRepository()

    private val _visualTheme = MutableStateFlow(AppVisualTheme.CYBER_CORE)
    val visualTheme: StateFlow<AppVisualTheme> = _visualTheme.asStateFlow()

    private val _isNightStudyTheme = MutableStateFlow(true)
    val isNightStudyTheme: StateFlow<Boolean> = _isNightStudyTheme.asStateFlow()

    private val _dailyReminderConfig = MutableStateFlow(
        NotificationHelper.getDailyReminderConfig(application)
    )
    val dailyReminderConfig: StateFlow<NotificationHelper.DailyReminderConfig> =
        _dailyReminderConfig.asStateFlow()

    val studySubjects = listOf(
        "Freelancing & Skills",
        "English & Communication",
        "Computer & Coding",
        "Matric / Inter / Uni",
        "Math & Accounting",
        "Digital Marketing"
    )

    private val _selectedSubject = MutableStateFlow(studySubjects.first())
    val selectedSubject: StateFlow<String> = _selectedSubject.asStateFlow()

    private val _studyLiveWeb = MutableStateFlow(true)
    val studyLiveWeb: StateFlow<Boolean> = _studyLiveWeb.asStateFlow()

    private val _studyCodeMath = MutableStateFlow(false)
    val studyCodeMath: StateFlow<Boolean> = _studyCodeMath.asStateFlow()

    val studyNotes: StateFlow<List<StudyNoteEntity>> = studyRepository.observeStudyNotes()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val flashcards: StateFlow<List<FlashcardEntity>> = studyRepository.observeFlashcards()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val studySessions: StateFlow<List<StudySessionEntity>> = studyRepository.observeStudySessions()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val connectedApps: StateFlow<List<ConnectedAppEntity>> = studyRepository.observeConnectedApps()
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    private val _studyTutorState = MutableStateFlow<StudyTutorUiState>(StudyTutorUiState.Idle)
    val studyTutorState: StateFlow<StudyTutorUiState> = _studyTutorState.asStateFlow()

    private val _flashcardLoading = MutableStateFlow(false)
    val flashcardLoading: StateFlow<Boolean> = _flashcardLoading.asStateFlow()

    private val _quizState = MutableStateFlow<QuizUiState>(QuizUiState.Idle)
    val quizState: StateFlow<QuizUiState> = _quizState.asStateFlow()

    private val _studyImageBitmap = MutableStateFlow<Bitmap?>(null)
    val studyImageBitmap: StateFlow<Bitmap?> = _studyImageBitmap.asStateFlow()

    private val _studyDocument = MutableStateFlow<PendingDocumentAttachment?>(null)
    val studyDocument: StateFlow<PendingDocumentAttachment?> = _studyDocument.asStateFlow()

    // AI Image Studio state
    private val _imageGenState = MutableStateFlow<ImageGenUiState>(ImageGenUiState.Idle)
    val imageGenState: StateFlow<ImageGenUiState> = _imageGenState.asStateFlow()

    private val _imageRefBitmap = MutableStateFlow<Bitmap?>(null)
    val imageRefBitmap: StateFlow<Bitmap?> = _imageRefBitmap.asStateFlow()

    // Pomodoro Focus Timer
    private val _isBreakMode = MutableStateFlow(false)
    val isBreakMode: StateFlow<Boolean> = _isBreakMode.asStateFlow()

    private val _timerSecondsRemaining = MutableStateFlow(FOCUS_DURATION_SECONDS)
    val timerSecondsRemaining: StateFlow<Int> = _timerSecondsRemaining.asStateFlow()

    private val _isTimerRunning = MutableStateFlow(false)
    val isTimerRunning: StateFlow<Boolean> = _isTimerRunning.asStateFlow()

    private var timerJob: Job? = null

    // Automation Hub State
    private val _emailDraftState = MutableStateFlow<EmailDraftUiState>(EmailDraftUiState.Idle)
    val emailDraftState: StateFlow<EmailDraftUiState> = _emailDraftState.asStateFlow()

    private val _routineState = MutableStateFlow<RoutineUiState>(RoutineUiState.Idle)
    val routineState: StateFlow<RoutineUiState> = _routineState.asStateFlow()

    init {
        viewModelScope.launch {
            studyRepository.observeConnectedApps().collect { list ->
                if (list.size < 5) {
                    studyRepository.ensureDefaultAppsInitialized(list)
                }
            }
        }
    }

    fun setVisualTheme(theme: AppVisualTheme) {
        _visualTheme.value = theme
        _isNightStudyTheme.value = theme != AppVisualTheme.CLASSIC_JADE
    }

    fun toggleNightStudyTheme() {
        val next = when (_visualTheme.value) {
            AppVisualTheme.CYBER_CORE -> AppVisualTheme.CLASSIC_JADE
            AppVisualTheme.CLASSIC_JADE -> AppVisualTheme.NIGHT_STUDY
            AppVisualTheme.NIGHT_STUDY -> AppVisualTheme.CYBER_CORE
        }
        setVisualTheme(next)
    }

    fun sendInstantTeamNotification(title: String, message: String): Boolean {
        return NotificationHelper.showNotification(
            context = getApplication(),
            title = title,
            body = message
        )
    }

    fun scheduleDailyReminder(hour: Int, minute: Int, message: String) {
        NotificationHelper.scheduleDailyReminder(getApplication(), hour, minute, message)
        _dailyReminderConfig.value = NotificationHelper.getDailyReminderConfig(getApplication())
    }

    fun cancelDailyReminder() {
        NotificationHelper.cancelDailyReminder(getApplication())
        _dailyReminderConfig.value = NotificationHelper.getDailyReminderConfig(getApplication())
    }

    fun selectSubject(subject: String) {
        _selectedSubject.value = subject
    }

    fun toggleStudyLiveWeb() {
        _studyLiveWeb.value = !_studyLiveWeb.value
    }

    fun toggleStudyCodeMath() {
        _studyCodeMath.value = !_studyCodeMath.value
    }

    fun attachStudyImageUri(uri: Uri) {
        viewModelScope.launch {
            val decoded = withContext(Dispatchers.IO) { decodeSampledBitmap(uri, 1024) }
            _studyImageBitmap.value = decoded
        }
    }

    fun clearStudyImage() {
        _studyImageBitmap.value = null
    }

    fun attachStudyDocumentUri(uri: Uri) {
        viewModelScope.launch {
            val doc = withContext(Dispatchers.IO) { readDocument(uri) }
            if (doc != null) {
                _studyDocument.value = doc
            } else {
                _studyTutorState.value = StudyTutorUiState.Error(
                    "PDF/File load nahi ho saki (max 18 MB PDF ya text file select karein)."
                )
            }
        }
    }

    fun clearStudyDocument() {
        _studyDocument.value = null
    }

    fun attachImageGenReferenceUri(uri: Uri) {
        viewModelScope.launch {
            val decoded = withContext(Dispatchers.IO) { decodeSampledBitmap(uri, 1024) }
            _imageRefBitmap.value = decoded
        }
    }

    fun clearImageGenReference() {
        _imageRefBitmap.value = null
    }

    fun generateAiImage(rawPrompt: String) {
        val prompt = rawPrompt.trim()
        if (prompt.isEmpty() || _imageGenState.value is ImageGenUiState.Loading) return
        val refBitmap = _imageRefBitmap.value

        viewModelScope.launch {
            _imageGenState.value = ImageGenUiState.Loading
            try {
                val bitmap = aiRepository.generateAiImage(prompt, refBitmap)
                if (bitmap != null) {
                    _imageGenState.value = ImageGenUiState.Success(prompt, bitmap)
                } else {
                    _imageGenState.value = ImageGenUiState.Error("Model ne image return nahi ki. Prompt change karke try karein.")
                }
            } catch (e: TimeoutCancellationException) {
                _imageGenState.value = ImageGenUiState.Error("Image generation 60 seconds mein complete nahi ho saki.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "AI image generation failed", e)
                _imageGenState.value = ImageGenUiState.Error(
                    e.localizedMessage ?: "Image generation fail ho gayi."
                )
            }
        }
    }

    fun resetImageGenState() {
        if (_imageGenState.value !is ImageGenUiState.Loading) {
            _imageGenState.value = ImageGenUiState.Idle
        }
    }

    private fun readDocument(uri: Uri): PendingDocumentAttachment? {
        return try {
            val resolver = getApplication<Application>().contentResolver
            val mimeType = resolver.getType(uri) ?: "application/pdf"
            var fileName = "StudyNotes.pdf"
            resolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val idx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (idx >= 0) fileName = cursor.getString(idx).orEmpty().ifBlank { fileName }
                }
            }
            val bytes = resolver.openInputStream(uri)?.use { it.readBytes() } ?: return null
            if (bytes.isEmpty() || bytes.size > MAX_STUDY_DOC_BYTES) return null
            PendingDocumentAttachment(fileName = fileName, mimeType = mimeType, bytes = bytes)
        } catch (e: Exception) {
            Log.e(TAG, "Failed to read study doc", e)
            null
        }
    }

    private fun decodeSampledBitmap(uri: Uri, maxDim: Int): Bitmap? {
        return try {
            val resolver = getApplication<Application>().contentResolver
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            val maxSrc = maxOf(bounds.outWidth, bounds.outHeight)
            var sampleSize = 1
            while (maxSrc / sampleSize > maxDim) sampleSize *= 2
            val opts = BitmapFactory.Options().apply { inSampleSize = sampleSize }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
        } catch (e: Exception) {
            Log.e(TAG, "Failed to decode study image", e)
            null
        }
    }

    fun explainStudyTopic(rawTopic: String) {
        val topic = rawTopic.trim()
        val image = _studyImageBitmap.value
        val doc = _studyDocument.value
        if (topic.isEmpty() && image == null && doc == null) return
        if (_studyTutorState.value is StudyTutorUiState.Loading ||
            _studyTutorState.value is StudyTutorUiState.Streaming
        ) return

        val subject = _selectedSubject.value
        val resolvedTopic = topic.ifEmpty {
            doc?.fileName ?: "Book / Notes Photo Explanation"
        }

        viewModelScope.launch {
            _studyTutorState.value = StudyTutorUiState.Loading
            try {
                val result = aiRepository.streamStudyExplanation(
                    subject = subject,
                    topic = topic,
                    image = image,
                    docBytes = doc?.bytes,
                    docMimeType = doc?.mimeType,
                    docName = doc?.fileName,
                    liveWeb = _studyLiveWeb.value,
                    codeMath = _studyCodeMath.value,
                    onPartialText = { partial ->
                        if (partial.isNotBlank()) {
                            _studyTutorState.value = StudyTutorUiState.Streaming(partial)
                        }
                    }
                )
                val savedBody = buildString {
                    append(result.text)
                    if (!result.codeOutput.isNullOrBlank()) {
                        append("\n\n--- Verified Calculation / Code ---\n")
                        append(result.codeOutput)
                    }
                }.trim()
                if (savedBody.isNotBlank()) {
                    _studyTutorState.value = StudyTutorUiState.Success(resolvedTopic, savedBody)
                    studyRepository.saveStudyNote(
                        subject = subject,
                        topic = resolvedTopic,
                        summaryText = savedBody,
                        sourcesData = WebSourceSerializer.encode(result.sources)
                    )
                } else {
                    _studyTutorState.value = StudyTutorUiState.Error("Note generate nahi ho saka. Dobara try karein.")
                }
            } catch (e: TimeoutCancellationException) {
                _studyTutorState.value = StudyTutorUiState.Error("Study Tutor timeout ho gaya. Dobara try karein.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Study explanation failed", e)
                _studyTutorState.value = StudyTutorUiState.Error(e.localizedMessage ?: "Study explanation fail ho gayi.")
            }
        }
    }

    fun deleteStudyNote(id: Long) {
        viewModelScope.launch {
            studyRepository.deleteStudyNote(id)
        }
    }

    fun generateFlashcards(rawTopic: String) {
        val topic = rawTopic.trim()
        val image = _studyImageBitmap.value
        val doc = _studyDocument.value
        if (topic.isEmpty() && image == null && doc == null) return
        if (_flashcardLoading.value) return

        val subject = _selectedSubject.value
        val resolvedTopic = topic.ifEmpty { doc?.fileName ?: "Photo Flashcards" }

        viewModelScope.launch {
            _flashcardLoading.value = true
            try {
                val cards = aiRepository.generateFlashcards(
                    subject = subject,
                    topic = topic,
                    image = image,
                    docBytes = doc?.bytes,
                    docMimeType = doc?.mimeType
                )
                if (cards.isNotEmpty()) {
                    studyRepository.saveFlashcards(
                        cards.map {
                            FlashcardEntity(
                                subject = subject,
                                topic = resolvedTopic,
                                frontQuestion = it.frontQuestion,
                                backAnswer = it.backAnswer
                            )
                        }
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Flashcard generation failed", e)
                _studyTutorState.value = StudyTutorUiState.Error(
                    e.localizedMessage ?: "Flashcards banate waqt masla aaya."
                )
            } finally {
                _flashcardLoading.value = false
            }
        }
    }

    fun toggleFlashcardMastered(card: FlashcardEntity) {
        viewModelScope.launch {
            studyRepository.setFlashcardMastered(card.id, !card.isMastered)
        }
    }

    fun clearAllFlashcards() {
        viewModelScope.launch {
            studyRepository.clearFlashcards()
        }
    }

    fun generateQuiz(rawTopic: String) {
        val topic = rawTopic.trim()
        val image = _studyImageBitmap.value
        val doc = _studyDocument.value
        if (topic.isEmpty() && image == null && doc == null) return
        if (_quizState.value is QuizUiState.Loading) return

        val subject = _selectedSubject.value
        val resolvedTopic = topic.ifEmpty { doc?.fileName ?: "Photo Practice Quiz" }

        viewModelScope.launch {
            _quizState.value = QuizUiState.Loading
            try {
                val questions = aiRepository.generateQuiz(
                    subject = subject,
                    topic = topic,
                    image = image,
                    docBytes = doc?.bytes,
                    docMimeType = doc?.mimeType
                )
                if (questions.isNotEmpty()) {
                    _quizState.value = QuizUiState.Active(
                        topic = resolvedTopic,
                        questions = questions,
                        currentIndex = 0,
                        selectedOptionIndex = null,
                        score = 0,
                        isFinished = false
                    )
                } else {
                    _quizState.value = QuizUiState.Error("Quiz questions generate nahi ho sake.")
                }
            } catch (e: TimeoutCancellationException) {
                _quizState.value = QuizUiState.Error("Quiz generation timeout ho gayi. Dobara try karein.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Quiz generation failed", e)
                _quizState.value = QuizUiState.Error(e.localizedMessage ?: "Quiz fail ho gaya.")
            }
        }
    }

    fun selectQuizAnswer(optionIndex: Int) {
        val current = _quizState.value as? QuizUiState.Active ?: return
        if (current.selectedOptionIndex != null || current.isFinished) return
        val q = current.questions[current.currentIndex]
        val newScore = if (optionIndex == q.correctIndex) current.score + 1 else current.score
        _quizState.value = current.copy(
            selectedOptionIndex = optionIndex,
            score = newScore
        )
    }

    fun nextQuizQuestion() {
        val current = _quizState.value as? QuizUiState.Active ?: return
        if (current.currentIndex + 1 >= current.questions.size) {
            _quizState.value = current.copy(isFinished = true)
            viewModelScope.launch {
                studyRepository.recordStudySession(
                    subject = _selectedSubject.value,
                    minutesFocused = 5,
                    quizScore = current.score,
                    quizTotal = current.questions.size
                )
            }
        } else {
            _quizState.value = current.copy(
                currentIndex = current.currentIndex + 1,
                selectedOptionIndex = null
            )
        }
    }

    fun resetQuiz() {
        _quizState.value = QuizUiState.Idle
    }

    // Pomodoro Focus Timer
    fun toggleTimer() {
        if (_isTimerRunning.value) {
            timerJob?.cancel()
            _isTimerRunning.value = false
        } else {
            _isTimerRunning.value = true
            timerJob?.cancel()
            timerJob = viewModelScope.launch {
                while (isActive && _timerSecondsRemaining.value > 0) {
                    delay(1_000L)
                    _timerSecondsRemaining.value = _timerSecondsRemaining.value - 1
                }
                if (_timerSecondsRemaining.value == 0) {
                    _isTimerRunning.value = false
                    if (!_isBreakMode.value) {
                        studyRepository.recordStudySession(
                            subject = _selectedSubject.value,
                            minutesFocused = 25
                        )
                        NotificationHelper.showNotification(
                            context = getApplication(),
                            title = "Study Focus Complete! 🎉",
                            body = "${_selectedSubject.value} ke 25 minutes poore ho gaye. Ab 5 min break lein!",
                            channelId = NotificationHelper.CHANNEL_STUDY_TIMER
                        )
                    } else {
                        NotificationHelper.showNotification(
                            context = getApplication(),
                            title = "Break Khatam! 💪",
                            body = "Chalo Boss, agla ${_selectedSubject.value} focus session shuru karein!",
                            channelId = NotificationHelper.CHANNEL_STUDY_TIMER
                        )
                    }
                    _isBreakMode.value = !_isBreakMode.value
                    _timerSecondsRemaining.value =
                        if (_isBreakMode.value) BREAK_DURATION_SECONDS else FOCUS_DURATION_SECONDS
                }
            }
        }
    }

    fun resetTimer() {
        timerJob?.cancel()
        _isTimerRunning.value = false
        _timerSecondsRemaining.value =
            if (_isBreakMode.value) BREAK_DURATION_SECONDS else FOCUS_DURATION_SECONDS
    }

    fun switchTimerMode(breakMode: Boolean) {
        timerJob?.cancel()
        _isTimerRunning.value = false
        _isBreakMode.value = breakMode
        _timerSecondsRemaining.value =
            if (breakMode) BREAK_DURATION_SECONDS else FOCUS_DURATION_SECONDS
    }

    fun logQuickStudySession() {
        viewModelScope.launch {
            studyRepository.recordStudySession(
                subject = _selectedSubject.value,
                minutesFocused = 25
            )
        }
    }

    // Connected Apps & Automation Hub
    fun toggleAppConnection(app: ConnectedAppEntity) {
        viewModelScope.launch {
            studyRepository.updateConnectedApp(app.copy(isConnected = !app.isConnected))
        }
    }

    fun updateAppConfigValue(app: ConnectedAppEntity, newValue: String) {
        viewModelScope.launch {
            studyRepository.updateConnectedApp(app.copy(configValue = newValue))
        }
    }

    fun draftGmailWithAi(templateType: String, userGoal: String) {
        if (userGoal.isBlank() || _emailDraftState.value is EmailDraftUiState.Loading) return
        viewModelScope.launch {
            _emailDraftState.value = EmailDraftUiState.Loading
            try {
                val draft = aiRepository.generateGmailDraft(
                    templateType = templateType,
                    userGoal = userGoal,
                    subjectContext = _selectedSubject.value
                )
                _emailDraftState.value = EmailDraftUiState.Ready(draft.subject, draft.body)
            } catch (e: TimeoutCancellationException) {
                _emailDraftState.value = EmailDraftUiState.Error("Email draft timeout ho gaya. Dobara try karein.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Gmail draft failed", e)
                _emailDraftState.value = EmailDraftUiState.Error(e.localizedMessage ?: "Email draft fail ho gaya.")
            }
        }
    }

    fun buildAutomatedRoutine(preferredTime: String, goal: String) {
        if (goal.isBlank() || _routineState.value is RoutineUiState.Loading) return
        viewModelScope.launch {
            _routineState.value = RoutineUiState.Loading
            try {
                val routine = aiRepository.generateAutomatedStudyRoutine(
                    subject = _selectedSubject.value,
                    preferredTime = preferredTime,
                    goal = goal
                )
                _routineState.value = RoutineUiState.Ready(routine)
            } catch (e: TimeoutCancellationException) {
                _routineState.value = RoutineUiState.Error("Routine generation timeout ho gayi.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Automated routine failed", e)
                _routineState.value = RoutineUiState.Error(e.localizedMessage ?: "Routine generation fail ho gayi.")
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
    }
}
