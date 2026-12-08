package com.example.ui.screens

import android.content.Intent
import android.graphics.Bitmap
import android.net.Uri
import android.provider.AlarmClock
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Code
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.MenuBook
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.School
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material.icons.rounded.Style
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.VolumeUp
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.PrimaryTabRow
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.local.FlashcardEntity
import com.example.data.local.StudyNoteEntity
import com.example.data.local.StudySessionEntity
import com.example.model.PendingDocumentAttachment
import com.example.model.WebSource
import com.example.model.WebSourceSerializer
import com.example.ui.QuizUiState
import com.example.ui.StudyTutorUiState
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun StudyHubScreen(
    subjects: List<String>,
    selectedSubject: String,
    studyNotes: List<StudyNoteEntity>,
    flashcards: List<FlashcardEntity>,
    studySessions: List<StudySessionEntity>,
    tutorState: StudyTutorUiState,
    flashcardLoading: Boolean,
    quizState: QuizUiState,
    studyImageBitmap: Bitmap?,
    studyDocument: PendingDocumentAttachment?,
    studyLiveWeb: Boolean,
    studyCodeMath: Boolean,
    timerSecondsRemaining: Int,
    isTimerRunning: Boolean,
    isBreakMode: Boolean,
    speakingKey: String?,
    isNightTheme: Boolean,
    onToggleTheme: () -> Unit,
    onSelectSubject: (String) -> Unit,
    onToggleStudyLiveWeb: () -> Unit,
    onToggleStudyCodeMath: () -> Unit,
    onAttachImageUri: (Uri) -> Unit,
    onClearImage: () -> Unit,
    onAttachDocumentUri: (Uri) -> Unit,
    onClearDocument: () -> Unit,
    onExplainTopic: (String) -> Unit,
    onDeleteNote: (Long) -> Unit,
    onGenerateFlashcards: (String) -> Unit,
    onToggleFlashcardMastered: (FlashcardEntity) -> Unit,
    onClearFlashcards: () -> Unit,
    onGenerateQuiz: (String) -> Unit,
    onSelectQuizOption: (Int) -> Unit,
    onNextQuizQuestion: () -> Unit,
    onResetQuiz: () -> Unit,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onSwitchTimerMode: (Boolean) -> Unit,
    onLogQuickSession: () -> Unit,
    onToggleSpeak: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var selectedTab by rememberSaveable { mutableIntStateOf(0) }
    var topicInput by rememberSaveable { mutableStateOf("") }

    val photoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> uri?.let(onAttachImageUri) }

    val docLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let(onAttachDocumentUri) }

    val totalFocusMinutes = remember(studySessions) { studySessions.sumOf { it.minutesFocused } }
    val masteredCount = remember(flashcards) { flashcards.count { it.isMastered } }
    val quizzesDone = remember(studySessions) { studySessions.count { it.quizTotal > 0 } }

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
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 820.dp)
            ) {
                // Header + Theme Toggle + Stats
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = stringResource(R.string.study_hub_title),
                                style = MaterialTheme.typography.headlineSmall,
                                fontWeight = FontWeight.Bold
                            )
                            Text(
                                text = stringResource(R.string.study_hub_subtitle),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = onToggleTheme,
                            modifier = Modifier.testTag("study_theme_toggle")
                        ) {
                            Icon(
                                imageVector = if (isNightTheme) Icons.Rounded.LightMode else Icons.Rounded.DarkMode,
                                contentDescription = stringResource(R.string.toggle_theme_cd),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Stats Strip
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        StudyStatPill(
                            label = "Focus",
                            value = "${totalFocusMinutes}m",
                            modifier = Modifier.weight(1f)
                        )
                        StudyStatPill(
                            label = "Cards",
                            value = "$masteredCount/${flashcards.size}",
                            modifier = Modifier.weight(1f)
                        )
                        StudyStatPill(
                            label = "Quizzes",
                            value = "$quizzesDone",
                            modifier = Modifier.weight(1f)
                        )
                    }

                    Spacer(modifier = Modifier.height(10.dp))

                    // Subject Picker
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        items(subjects) { subject ->
                            FilterChip(
                                selected = subject == selectedSubject,
                                onClick = { onSelectSubject(subject) },
                                label = { Text(subject, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }

                // 4-Mode Tab Row
                PrimaryTabRow(
                    selectedTabIndex = selectedTab,
                    containerColor = MaterialTheme.colorScheme.surface
                ) {
                    Tab(
                        selected = selectedTab == 0,
                        onClick = { selectedTab = 0 },
                        text = { Text("Notes", maxLines = 1) },
                        icon = { Icon(Icons.Rounded.MenuBook, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )
                    Tab(
                        selected = selectedTab == 1,
                        onClick = { selectedTab = 1 },
                        text = { Text("Cards", maxLines = 1) },
                        icon = { Icon(Icons.Rounded.Style, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )
                    Tab(
                        selected = selectedTab == 2,
                        onClick = { selectedTab = 2 },
                        text = { Text("Quiz", maxLines = 1) },
                        icon = { Icon(Icons.Rounded.Quiz, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )
                    Tab(
                        selected = selectedTab == 3,
                        onClick = { selectedTab = 3 },
                        text = { Text("Timer", maxLines = 1) },
                        icon = { Icon(Icons.Rounded.Timer, contentDescription = null, modifier = Modifier.size(18.dp)) }
                    )
                }

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    // Topic + Book Photo Card for Notes / Flashcards / Quiz tabs
                    if (selectedTab in 0..2) {
                        item(key = "study_input_card") {
                            StudyTopicInputCard(
                                selectedSubject = selectedSubject,
                                topicInput = topicInput,
                                onTopicChange = { topicInput = it },
                                studyImageBitmap = studyImageBitmap,
                                studyDocument = studyDocument,
                                liveWeb = studyLiveWeb,
                                codeMath = studyCodeMath,
                                onToggleLiveWeb = onToggleStudyLiveWeb,
                                onToggleCodeMath = onToggleStudyCodeMath,
                                onPickPhoto = {
                                    photoLauncher.launch(
                                        PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                    )
                                },
                                onClearPhoto = onClearImage,
                                onPickDocument = {
                                    docLauncher.launch(arrayOf("application/pdf", "text/plain", "text/csv"))
                                },
                                onClearDocument = onClearDocument,
                                activeTab = selectedTab,
                                isBusy = tutorState is StudyTutorUiState.Loading ||
                                    tutorState is StudyTutorUiState.Streaming ||
                                    flashcardLoading ||
                                    quizState is QuizUiState.Loading,
                                onRunAction = {
                                    when (selectedTab) {
                                        0 -> onExplainTopic(topicInput)
                                        1 -> onGenerateFlashcards(topicInput)
                                        2 -> onGenerateQuiz(topicInput)
                                    }
                                }
                            )
                        }
                    }

                    when (selectedTab) {
                        0 -> {
                            if (tutorState is StudyTutorUiState.Loading) {
                                item(key = "tutor_loading") {
                                    LoadingBannerCard("AI Tutor aapke liye notes likh raha hai…")
                                }
                            } else if (tutorState is StudyTutorUiState.Streaming) {
                                item(key = "tutor_streaming") {
                                    StudyNoteCard(
                                        subject = selectedSubject,
                                        topic = topicInput.ifBlank { "Live Explanation" },
                                        body = tutorState.text,
                                        sources = emptyList(),
                                        isSpeaking = false,
                                        isStreaming = true,
                                        onToggleSpeak = {},
                                        onDelete = null
                                    )
                                }
                            } else if (tutorState is StudyTutorUiState.Error) {
                                item(key = "tutor_error") {
                                    StudyErrorCard(tutorState.message)
                                }
                            }

                            if (studyNotes.isEmpty() && tutorState is StudyTutorUiState.Idle) {
                                item(key = "notes_empty") {
                                    EmptyStudyCard(
                                        icon = Icons.Rounded.School,
                                        title = "Aaj Kya Seekhna Hai?",
                                        body = "Upar topic likhein, book photo lagayein, ya PDF notes upload karein — Live Web ke sath AI aapko Roman Urdu + English mein samjha kar save karega."
                                    )
                                }
                            } else {
                                items(studyNotes, key = { it.id }) { note ->
                                    val key = "note_${note.id}"
                                    val noteSources = remember(note.sourcesData) {
                                        WebSourceSerializer.decode(note.sourcesData)
                                    }
                                    StudyNoteCard(
                                        subject = note.subject,
                                        topic = note.topic,
                                        body = note.summaryText,
                                        sources = noteSources,
                                        isSpeaking = speakingKey == key,
                                        isStreaming = false,
                                        onToggleSpeak = { onToggleSpeak(key, note.summaryText) },
                                        onDelete = { onDeleteNote(note.id) }
                                    )
                                }
                            }
                        }

                        1 -> {
                            if (flashcardLoading) {
                                item(key = "fc_loading") {
                                    LoadingBannerCard("5 smart flashcards ban rahe hain…")
                                }
                            }
                            if (flashcards.isNotEmpty()) {
                                item(key = "fc_header") {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Tap any card to flip (${flashcards.size})",
                                            style = MaterialTheme.typography.titleSmall
                                        )
                                        OutlinedButton(onClick = onClearFlashcards) {
                                            Text("Clear All")
                                        }
                                    }
                                }
                                items(flashcards, key = { it.id }) { card ->
                                    FlipFlashcardItem(
                                        card = card,
                                        onToggleMastered = { onToggleFlashcardMastered(card) }
                                    )
                                }
                            } else if (!flashcardLoading) {
                                item(key = "fc_empty") {
                                    EmptyStudyCard(
                                        icon = Icons.Rounded.Style,
                                        title = "Flashcards Ready Nahi Hain",
                                        body = "Topic likh kar '5 Flashcards Banao' dabayein — quick revision ke liye flip cards milenge."
                                    )
                                }
                            }
                        }

                        2 -> {
                            when (quizState) {
                                is QuizUiState.Idle -> {
                                    item(key = "quiz_empty") {
                                        EmptyStudyCard(
                                            icon = Icons.Rounded.Quiz,
                                            title = "Practice Quiz (MCQs)",
                                            body = "Apna topic ya notes photo select karein aur 5-question interactive test dein."
                                        )
                                    }
                                }

                                is QuizUiState.Loading -> {
                                    item(key = "quiz_loading") {
                                        LoadingBannerCard("5 practice MCQs tayyar ho rahe hain…")
                                    }
                                }

                                is QuizUiState.Error -> {
                                    item(key = "quiz_error") {
                                        StudyErrorCard(quizState.message)
                                    }
                                }

                                is QuizUiState.Active -> {
                                    item(key = "quiz_active") {
                                        InteractiveQuizCard(
                                            state = quizState,
                                            onSelectOption = onSelectQuizOption,
                                            onNext = onNextQuizQuestion,
                                            onReset = onResetQuiz
                                        )
                                    }
                                }
                            }
                        }

                        3 -> {
                            item(key = "pomodoro_timer") {
                                FocusTimerCard(
                                    selectedSubject = selectedSubject,
                                    secondsRemaining = timerSecondsRemaining,
                                    isRunning = isTimerRunning,
                                    isBreakMode = isBreakMode,
                                    onToggleTimer = onToggleTimer,
                                    onResetTimer = onResetTimer,
                                    onSwitchMode = onSwitchTimerMode,
                                    onLogQuickSession = {
                                        onLogQuickSession()
                                        scope.launch {
                                            snackbarHostState.showSnackbar("25 min study session logged!")
                                        }
                                    },
                                    onSetAlarm = {
                                        val alarmIntent = Intent(AlarmClock.ACTION_SET_ALARM).apply {
                                            putExtra(AlarmClock.EXTRA_MESSAGE, "Study: $selectedSubject")
                                            putExtra(AlarmClock.EXTRA_HOUR, 8)
                                            putExtra(AlarmClock.EXTRA_MINUTES, 0)
                                        }
                                        try {
                                            context.startActivity(alarmIntent)
                                        } catch (_: Exception) {
                                            scope.launch {
                                                snackbarHostState.showSnackbar("Clock app open nahi ho saki.")
                                            }
                                        }
                                    }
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
private fun StudyStatPill(
    label: String,
    value: String,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        modifier = modifier
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = value,
                style = MaterialTheme.typography.titleSmall,
                fontWeight = FontWeight.Bold,
                color = MaterialTheme.colorScheme.primary
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun StudyTopicInputCard(
    selectedSubject: String,
    topicInput: String,
    onTopicChange: (String) -> Unit,
    studyImageBitmap: Bitmap?,
    studyDocument: PendingDocumentAttachment?,
    liveWeb: Boolean,
    codeMath: Boolean,
    onToggleLiveWeb: () -> Unit,
    onToggleCodeMath: () -> Unit,
    onPickPhoto: () -> Unit,
    onClearPhoto: () -> Unit,
    onPickDocument: () -> Unit,
    onClearDocument: () -> Unit,
    activeTab: Int,
    isBusy: Boolean,
    onRunAction: () -> Unit
) {
    val actionTitle = when (activeTab) {
        0 -> "Samjhao & Save"
        1 -> "5 Flashcards"
        else -> "5-MCQ Quiz"
    }

    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Text(
                text = "$selectedSubject • Topic, Photo ya PDF Notes",
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(6.dp))

            if (activeTab == 0) {
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FilterChip(
                        selected = liveWeb,
                        onClick = onToggleLiveWeb,
                        label = { Text("Live Web", style = MaterialTheme.typography.labelSmall) },
                        leadingIcon = { Icon(Icons.Rounded.Public, contentDescription = null, modifier = Modifier.size(15.dp)) }
                    )
                    FilterChip(
                        selected = codeMath,
                        onClick = onToggleCodeMath,
                        label = { Text("Calc / Code", style = MaterialTheme.typography.labelSmall) },
                        leadingIcon = { Icon(Icons.Rounded.Code, contentDescription = null, modifier = Modifier.size(15.dp)) }
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
            }

            OutlinedTextField(
                value = topicInput,
                onValueChange = onTopicChange,
                placeholder = { Text("Maslan: HTML Flexbox, Accounting Ratio, Quadratic Equation…") },
                shape = RoundedCornerShape(14.dp),
                minLines = 2,
                maxLines = 3,
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("study_topic_input")
            )

            if (studyImageBitmap != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Image(
                        bitmap = studyImageBitmap.asImageBitmap(),
                        contentDescription = "Book page photo",
                        contentScale = ContentScale.Crop,
                        modifier = Modifier
                            .size(56.dp)
                            .clip(RoundedCornerShape(10.dp))
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Text(
                        text = "Book/Notes photo attached",
                        style = MaterialTheme.typography.bodySmall,
                        modifier = Modifier.weight(1f)
                    )
                    IconButton(onClick = onClearPhoto) {
                        Icon(Icons.Rounded.Close, contentDescription = "Remove photo")
                    }
                }
            }

            if (studyDocument != null) {
                Spacer(modifier = Modifier.height(8.dp))
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.primaryContainer,
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            Icons.Rounded.Description,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(8.dp))
                        Text(
                            text = "${studyDocument.fileName} (${studyDocument.sizeKb} KB)",
                            style = MaterialTheme.typography.bodySmall,
                            modifier = Modifier.weight(1f)
                        )
                        IconButton(onClick = onClearDocument, modifier = Modifier.size(28.dp)) {
                            Icon(Icons.Rounded.Close, contentDescription = "Remove PDF", modifier = Modifier.size(16.dp))
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedButton(
                    onClick = onPickPhoto,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Photo", style = MaterialTheme.typography.labelMedium)
                }

                OutlinedButton(
                    onClick = onPickDocument,
                    enabled = !isBusy,
                    shape = RoundedCornerShape(12.dp),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 8.dp)
                ) {
                    Icon(Icons.Rounded.Description, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("PDF", style = MaterialTheme.typography.labelMedium)
                }

                Button(
                    onClick = onRunAction,
                    enabled = (topicInput.isNotBlank() || studyImageBitmap != null || studyDocument != null) && !isBusy,
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("study_action_button")
                ) {
                    Icon(Icons.Rounded.AutoAwesome, contentDescription = null, modifier = Modifier.size(17.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text(actionTitle, maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun StudyNoteCard(
    subject: String,
    topic: String,
    body: String,
    sources: List<WebSource>,
    isSpeaking: Boolean,
    isStreaming: Boolean,
    onToggleSpeak: () -> Unit,
    onDelete: (() -> Unit)?
) {
    val context = LocalContext.current
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = subject,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = topic,
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                }
                if (isStreaming) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else {
                    Row {
                        IconButton(onClick = onToggleSpeak, modifier = Modifier.size(36.dp)) {
                            Icon(
                                imageVector = if (isSpeaking) Icons.Rounded.Stop else Icons.Rounded.VolumeUp,
                                contentDescription = "Listen",
                                tint = MaterialTheme.colorScheme.primary,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                        if (onDelete != null) {
                            IconButton(onClick = onDelete, modifier = Modifier.size(36.dp)) {
                                Icon(
                                    imageVector = Icons.Rounded.DeleteOutline,
                                    contentDescription = "Delete note",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }
            }
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (sources.isNotEmpty() && !isStreaming) {
                Spacer(modifier = Modifier.height(8.dp))
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(sources) { src ->
                        AssistChip(
                            onClick = {
                                try {
                                    context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(src.url)))
                                } catch (_: Exception) {
                                }
                            },
                            label = {
                                Text(
                                    text = src.domain.ifBlank { src.title }.take(26),
                                    style = MaterialTheme.typography.labelSmall
                                )
                            }
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FlipFlashcardItem(
    card: FlashcardEntity,
    onToggleMastered: () -> Unit
) {
    var flipped by rememberSaveable(card.id) { mutableStateOf(false) }

    Card(
        onClick = { flipped = !flipped },
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(
            containerColor = if (flipped) {
                MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
            } else {
                MaterialTheme.colorScheme.surface
            }
        ),
        border = BorderStroke(
            1.dp,
            if (card.isMastered) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
        ),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Surface(
                    shape = RoundedCornerShape(50),
                    color = MaterialTheme.colorScheme.surfaceVariant
                ) {
                    Text(
                        text = if (flipped) "ANSWER • ${card.topic}" else "QUESTION • Tap to Flip",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                    )
                }

                IconButton(onClick = onToggleMastered, modifier = Modifier.size(34.dp)) {
                    Icon(
                        imageVector = Icons.Rounded.CheckCircle,
                        contentDescription = "Mark mastered",
                        tint = if (card.isMastered) {
                            MaterialTheme.colorScheme.primary
                        } else {
                            MaterialTheme.colorScheme.outline
                        }
                    )
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Text(
                text = if (flipped) card.backAnswer else card.frontQuestion,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }
    }
}

@Composable
private fun InteractiveQuizCard(
    state: QuizUiState.Active,
    onSelectOption: (Int) -> Unit,
    onNext: () -> Unit,
    onReset: () -> Unit
) {
    Card(
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(modifier = Modifier.padding(16.dp)) {
            if (state.isFinished) {
                Text(
                    text = "Quiz Complete! 🎉",
                    style = MaterialTheme.typography.headlineSmall,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = "Aapka Score: ${state.score} / ${state.questions.size}",
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(12.dp))
                Button(onClick = onReset, modifier = Modifier.fillMaxWidth()) {
                    Text("Naya Quiz Banayein")
                }
            } else {
                val q = state.questions[state.currentIndex]
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "Question ${state.currentIndex + 1} / ${state.questions.size}",
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.primary,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Score: ${state.score}",
                        style = MaterialTheme.typography.labelMedium
                    )
                }
                Spacer(modifier = Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { (state.currentIndex + 1).toFloat() / state.questions.size.toFloat() },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(6.dp)
                        .clip(RoundedCornerShape(50))
                )
                Spacer(modifier = Modifier.height(12.dp))
                Text(
                    text = q.question,
                    style = MaterialTheme.typography.titleMedium
                )
                Spacer(modifier = Modifier.height(12.dp))

                q.options.forEachIndexed { idx, opt ->
                    val answered = state.selectedOptionIndex != null
                    val isSelected = state.selectedOptionIndex == idx
                    val isCorrect = idx == q.correctIndex

                    val bg = when {
                        !answered -> MaterialTheme.colorScheme.surfaceVariant
                        isCorrect -> MaterialTheme.colorScheme.primaryContainer
                        isSelected -> MaterialTheme.colorScheme.errorContainer
                        else -> MaterialTheme.colorScheme.surfaceVariant
                    }

                    Surface(
                        onClick = { onSelectOption(idx) },
                        enabled = !answered,
                        shape = RoundedCornerShape(14.dp),
                        color = bg,
                        border = BorderStroke(
                            1.dp,
                            if (answered && isCorrect) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.outlineVariant
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 4.dp)
                    ) {
                        Text(
                            text = opt,
                            style = MaterialTheme.typography.bodyMedium,
                            modifier = Modifier.padding(12.dp)
                        )
                    }
                }

                if (state.selectedOptionIndex != null) {
                    Spacer(modifier = Modifier.height(10.dp))
                    if (q.explanation.isNotBlank()) {
                        Surface(
                            color = MaterialTheme.colorScheme.tertiaryContainer,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = q.explanation,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onTertiaryContainer,
                                modifier = Modifier.padding(10.dp)
                            )
                        }
                    }
                    Spacer(modifier = Modifier.height(10.dp))
                    Button(
                        onClick = onNext,
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            if (state.currentIndex + 1 >= state.questions.size) "Finish Quiz" else "Next Question"
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FocusTimerCard(
    selectedSubject: String,
    secondsRemaining: Int,
    isRunning: Boolean,
    isBreakMode: Boolean,
    onToggleTimer: () -> Unit,
    onResetTimer: () -> Unit,
    onSwitchMode: (Boolean) -> Unit,
    onLogQuickSession: () -> Unit,
    onSetAlarm: () -> Unit
) {
    val mins = secondsRemaining / 60
    val secs = secondsRemaining % 60
    val timeFormatted = "%02d:%02d".format(mins, secs)

    Card(
        shape = RoundedCornerShape(24.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                FilterChip(
                    selected = !isBreakMode,
                    onClick = { onSwitchMode(false) },
                    label = { Text("25m Study Focus") }
                )
                FilterChip(
                    selected = isBreakMode,
                    onClick = { onSwitchMode(true) },
                    label = { Text("5m Break") }
                )
            }

            Spacer(modifier = Modifier.height(16.dp))

            Box(
                modifier = Modifier
                    .size(164.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = timeFormatted,
                        style = MaterialTheme.typography.displaySmall,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = selectedSubject,
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary,
                        textAlign = TextAlign.Center,
                        maxLines = 1
                    )
                }
            }

            Spacer(modifier = Modifier.height(18.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Button(
                    onClick = onToggleTimer,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(
                        imageVector = if (isRunning) Icons.Rounded.Pause else Icons.Rounded.PlayArrow,
                        contentDescription = null
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(if (isRunning) "Pause" else "Start Focus")
                }

                OutlinedButton(onClick = onResetTimer) {
                    Icon(Icons.Rounded.Refresh, contentDescription = "Reset Timer")
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onLogQuickSession,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Log +25m", maxLines = 1)
                }
                OutlinedButton(
                    onClick = onSetAlarm,
                    modifier = Modifier.weight(1f)
                ) {
                    Icon(Icons.Rounded.Alarm, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Study Alarm", maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun LoadingBannerCard(text: String) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(14.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
            Text(text = text, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
private fun StudyErrorCard(message: String) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = MaterialTheme.colorScheme.errorContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(14.dp)
        )
    }
}

@Composable
private fun EmptyStudyCard(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    body: String
) {
    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(20.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Icon(icon, contentDescription = null, tint = MaterialTheme.colorScheme.primary, modifier = Modifier.size(36.dp))
            Spacer(modifier = Modifier.height(8.dp))
            Text(title, style = MaterialTheme.typography.titleMedium)
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                body,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
        }
    }
}
