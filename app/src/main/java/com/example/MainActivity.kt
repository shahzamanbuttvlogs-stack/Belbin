package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.School
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.firebase.configureAppCheck
import com.example.notifications.NotificationHelper
import com.example.ui.GrowthTeamViewModel
import com.example.ui.StudyAndAutomationViewModel
import com.example.ui.components.CalculatorSheet
import com.example.ui.components.ImageStudioSheet
import com.example.ui.screens.AutomationHubScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.StudyHubScreen
import com.example.ui.screens.TeamMeetingScreen
import com.example.ui.theme.MeriGrowthTeamTheme

private const val ROUTE_DASHBOARD = "dashboard"
private const val ROUTE_STUDY = "study_hub"
private const val ROUTE_AUTOMATE = "automation_hub"
private const val ROUTE_CHAT = "chat"
private const val ROUTE_MEETING = "team_meeting"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI or ViewModels
        configureAppCheck(this, intent)
        NotificationHelper.ensureChannels(this)

        enableEdgeToEdge()
        setContent {
            val studyVm: StudyAndAutomationViewModel = viewModel()
            val visualTheme by studyVm.visualTheme.collectAsStateWithLifecycle()

            MeriGrowthTeamTheme(visualTheme = visualTheme) {
                MeriGrowthTeamApp(studyVm = studyVm)
            }
        }
    }
}

@Composable
fun MeriGrowthTeamApp(
    teamVm: GrowthTeamViewModel = viewModel(),
    studyVm: StudyAndAutomationViewModel = viewModel()
) {
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: ROUTE_DASHBOARD

    val selectedRole by teamVm.selectedRole.collectAsStateWithLifecycle()
    val capabilities by teamVm.capabilities.collectAsStateWithLifecycle()
    val messageCounts by teamVm.messageCounts.collectAsStateWithLifecycle()
    val bookmarkedMessages by teamVm.bookmarkedMessages.collectAsStateWithLifecycle()
    val chatMessages by teamVm.activeChatMessages.collectAsStateWithLifecycle()
    val chatUiState by teamVm.chatUiState.collectAsStateWithLifecycle()
    val voiceUiState by teamVm.voiceUiState.collectAsStateWithLifecycle()
    val speakingKey by teamVm.speakingMessageKey.collectAsStateWithLifecycle()
    val pendingImageBitmap by teamVm.pendingImageBitmap.collectAsStateWithLifecycle()
    val pendingDocument by teamVm.pendingDocument.collectAsStateWithLifecycle()
    val meetingEntries by teamVm.meetingEntries.collectAsStateWithLifecycle()
    val meetingUiState by teamVm.meetingUiState.collectAsStateWithLifecycle()
    val liveCallState by teamVm.liveCallState.collectAsStateWithLifecycle()

    val visualTheme by studyVm.visualTheme.collectAsStateWithLifecycle()
    val isNightTheme by studyVm.isNightStudyTheme.collectAsStateWithLifecycle()
    val dailyReminderConfig by studyVm.dailyReminderConfig.collectAsStateWithLifecycle()
    val selectedSubject by studyVm.selectedSubject.collectAsStateWithLifecycle()
    val studyLiveWeb by studyVm.studyLiveWeb.collectAsStateWithLifecycle()
    val studyCodeMath by studyVm.studyCodeMath.collectAsStateWithLifecycle()
    val studyNotes by studyVm.studyNotes.collectAsStateWithLifecycle()
    val flashcards by studyVm.flashcards.collectAsStateWithLifecycle()
    val studySessions by studyVm.studySessions.collectAsStateWithLifecycle()
    val tutorState by studyVm.studyTutorState.collectAsStateWithLifecycle()
    val flashcardLoading by studyVm.flashcardLoading.collectAsStateWithLifecycle()
    val quizState by studyVm.quizState.collectAsStateWithLifecycle()
    val studyImageBitmap by studyVm.studyImageBitmap.collectAsStateWithLifecycle()
    val studyDocument by studyVm.studyDocument.collectAsStateWithLifecycle()
    val imageGenState by studyVm.imageGenState.collectAsStateWithLifecycle()
    val imageRefBitmap by studyVm.imageRefBitmap.collectAsStateWithLifecycle()
    val timerSeconds by studyVm.timerSecondsRemaining.collectAsStateWithLifecycle()
    val isTimerRunning by studyVm.isTimerRunning.collectAsStateWithLifecycle()
    val isBreakMode by studyVm.isBreakMode.collectAsStateWithLifecycle()
    val connectedApps by studyVm.connectedApps.collectAsStateWithLifecycle()
    val emailDraftState by studyVm.emailDraftState.collectAsStateWithLifecycle()
    val routineState by studyVm.routineState.collectAsStateWithLifecycle()

    var launchVoiceTalkOnOpen by rememberSaveable { mutableStateOf(false) }
    var showImageStudioSheet by rememberSaveable { mutableStateOf(false) }
    var showCalculatorSheet by rememberSaveable { mutableStateOf(false) }

    val topLevelRoutes = setOf(ROUTE_DASHBOARD, ROUTE_STUDY, ROUTE_AUTOMATE)
    val showTopLevelNav = currentRoute in topLevelRoutes

    fun navigateTopLevel(route: String) {
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) {
                saveState = true
            }
            launchSingleTop = true
            restoreState = true
        }
    }

    if (showImageStudioSheet) {
        ImageStudioSheet(
            imageGenState = imageGenState,
            referenceBitmap = imageRefBitmap,
            onAttachReferenceUri = studyVm::attachImageGenReferenceUri,
            onClearReference = studyVm::clearImageGenReference,
            onGenerateImage = studyVm::generateAiImage,
            onReset = studyVm::resetImageGenState,
            onDismiss = { showImageStudioSheet = false }
        )
    }

    if (showCalculatorSheet) {
        CalculatorSheet(
            onAskMunshiAi = { calcPrompt ->
                teamVm.askMunshiWithVerifiedMath(calcPrompt)
                if (currentRoute != ROUTE_CHAT) {
                    navController.navigate(ROUTE_CHAT) {
                        launchSingleTop = true
                    }
                }
            },
            onDismiss = { showCalculatorSheet = false }
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (showTopLevelNav && !useRail) {
                    NavigationBar {
                        NavigationBarItem(
                            selected = currentRoute == ROUTE_DASHBOARD,
                            onClick = { navigateTopLevel(ROUTE_DASHBOARD) },
                            icon = { Icon(Icons.Rounded.Groups, contentDescription = null) },
                            label = { Text(stringResource(R.string.nav_team)) },
                            modifier = Modifier.testTag("nav_tab_team")
                        )
                        NavigationBarItem(
                            selected = currentRoute == ROUTE_STUDY,
                            onClick = { navigateTopLevel(ROUTE_STUDY) },
                            icon = { Icon(Icons.Rounded.School, contentDescription = null) },
                            label = { Text(stringResource(R.string.nav_study)) },
                            modifier = Modifier.testTag("nav_tab_study")
                        )
                        NavigationBarItem(
                            selected = currentRoute == ROUTE_AUTOMATE,
                            onClick = { navigateTopLevel(ROUTE_AUTOMATE) },
                            icon = { Icon(Icons.Rounded.Bolt, contentDescription = null) },
                            label = { Text(stringResource(R.string.nav_automate)) },
                            modifier = Modifier.testTag("nav_tab_automate")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showTopLevelNav && useRail) {
                    NavigationRail {
                        NavigationRailItem(
                            selected = currentRoute == ROUTE_DASHBOARD,
                            onClick = { navigateTopLevel(ROUTE_DASHBOARD) },
                            icon = { Icon(Icons.Rounded.Groups, contentDescription = null) },
                            label = { Text(stringResource(R.string.nav_team)) }
                        )
                        NavigationRailItem(
                            selected = currentRoute == ROUTE_STUDY,
                            onClick = { navigateTopLevel(ROUTE_STUDY) },
                            icon = { Icon(Icons.Rounded.School, contentDescription = null) },
                            label = { Text(stringResource(R.string.nav_study)) }
                        )
                        NavigationRailItem(
                            selected = currentRoute == ROUTE_AUTOMATE,
                            onClick = { navigateTopLevel(ROUTE_AUTOMATE) },
                            icon = { Icon(Icons.Rounded.Bolt, contentDescription = null) },
                            label = { Text(stringResource(R.string.nav_automate)) }
                        )
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = ROUTE_DASHBOARD,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(ROUTE_DASHBOARD) {
                        DashboardScreen(
                            messageCounts = messageCounts,
                            bookmarkedMessages = bookmarkedMessages,
                            speakingKey = speakingKey,
                            hasSavedMeeting = meetingEntries.isNotEmpty(),
                            visualTheme = visualTheme,
                            onSelectVisualTheme = studyVm::setVisualTheme,
                            onToggleTheme = studyVm::toggleNightStudyTheme,
                            onOpenRoleChat = { role ->
                                launchVoiceTalkOnOpen = false
                                teamVm.selectRole(role)
                                navController.navigate(ROUTE_CHAT) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenRoleVoiceTalk = { role ->
                                launchVoiceTalkOnOpen = true
                                teamVm.selectRole(role)
                                navController.navigate(ROUTE_CHAT) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenVoiceTalk = {
                                launchVoiceTalkOnOpen = true
                                navController.navigate(ROUTE_CHAT) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenTeamMeeting = {
                                navController.navigate(ROUTE_MEETING) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenLiveVoiceMeeting = {
                                teamVm.openLiveCallStage()
                                navController.navigate(ROUTE_MEETING) {
                                    launchSingleTop = true
                                }
                            },
                            onOpenStudyHub = { navigateTopLevel(ROUTE_STUDY) },
                            onOpenAlertsHub = { navigateTopLevel(ROUTE_AUTOMATE) },
                            onOpenImageStudio = { showImageStudioSheet = true },
                            onOpenCalculator = { showCalculatorSheet = true },
                            onToggleSpeak = teamVm::toggleSpeak,
                            onRemoveBookmark = { msgId -> teamVm.toggleBookmark(msgId, true) }
                        )
                    }

                    composable(ROUTE_STUDY) {
                        StudyHubScreen(
                            subjects = studyVm.studySubjects,
                            selectedSubject = selectedSubject,
                            studyNotes = studyNotes,
                            flashcards = flashcards,
                            studySessions = studySessions,
                            tutorState = tutorState,
                            flashcardLoading = flashcardLoading,
                            quizState = quizState,
                            studyImageBitmap = studyImageBitmap,
                            studyDocument = studyDocument,
                            studyLiveWeb = studyLiveWeb,
                            studyCodeMath = studyCodeMath,
                            timerSecondsRemaining = timerSeconds,
                            isTimerRunning = isTimerRunning,
                            isBreakMode = isBreakMode,
                            speakingKey = speakingKey,
                            isNightTheme = isNightTheme,
                            onToggleTheme = studyVm::toggleNightStudyTheme,
                            onSelectSubject = studyVm::selectSubject,
                            onToggleStudyLiveWeb = studyVm::toggleStudyLiveWeb,
                            onToggleStudyCodeMath = studyVm::toggleStudyCodeMath,
                            onAttachImageUri = studyVm::attachStudyImageUri,
                            onClearImage = studyVm::clearStudyImage,
                            onAttachDocumentUri = studyVm::attachStudyDocumentUri,
                            onClearDocument = studyVm::clearStudyDocument,
                            onExplainTopic = studyVm::explainStudyTopic,
                            onDeleteNote = studyVm::deleteStudyNote,
                            onGenerateFlashcards = studyVm::generateFlashcards,
                            onToggleFlashcardMastered = studyVm::toggleFlashcardMastered,
                            onClearFlashcards = studyVm::clearAllFlashcards,
                            onGenerateQuiz = studyVm::generateQuiz,
                            onSelectQuizOption = studyVm::selectQuizAnswer,
                            onNextQuizQuestion = studyVm::nextQuizQuestion,
                            onResetQuiz = studyVm::resetQuiz,
                            onToggleTimer = studyVm::toggleTimer,
                            onResetTimer = studyVm::resetTimer,
                            onSwitchTimerMode = studyVm::switchTimerMode,
                            onLogQuickSession = studyVm::logQuickStudySession,
                            onToggleSpeak = teamVm::toggleSpeak
                        )
                    }

                    composable(ROUTE_AUTOMATE) {
                        AutomationHubScreen(
                            selectedSubject = selectedSubject,
                            connectedApps = connectedApps,
                            emailDraftState = emailDraftState,
                            routineState = routineState,
                            reminderConfig = dailyReminderConfig,
                            isNightTheme = isNightTheme,
                            onToggleTheme = studyVm::toggleNightStudyTheme,
                            onSendInstantNotification = studyVm::sendInstantTeamNotification,
                            onScheduleDailyReminder = studyVm::scheduleDailyReminder,
                            onCancelDailyReminder = studyVm::cancelDailyReminder,
                            onToggleAppConnection = studyVm::toggleAppConnection,
                            onUpdateAppConfig = studyVm::updateAppConfigValue,
                            onDraftGmail = studyVm::draftGmailWithAi,
                            onBuildRoutine = studyVm::buildAutomatedRoutine
                        )
                    }

                    composable(ROUTE_CHAT) {
                        ChatScreen(
                            activeRole = selectedRole,
                            messages = chatMessages,
                            chatUiState = chatUiState,
                            voiceUiState = voiceUiState,
                            capabilities = capabilities,
                            speakingKey = speakingKey,
                            pendingImageBitmap = pendingImageBitmap,
                            pendingDocument = pendingDocument,
                            openVoiceTalkInitially = launchVoiceTalkOnOpen,
                            onVoiceTalkInitialConsumed = { launchVoiceTalkOnOpen = false },
                            onSelectRole = teamVm::selectRole,
                            onToggleLiveWeb = teamVm::toggleLiveWeb,
                            onToggleCodeMath = teamVm::toggleCodeMath,
                            onToggleDeepThink = teamVm::toggleDeepThink,
                            onOpenImageStudio = { showImageStudioSheet = true },
                            onOpenCalculator = { showCalculatorSheet = true },
                            onSendMessage = teamVm::sendChatMessage,
                            onAttachImageUri = teamVm::attachImageUri,
                            onClearPendingImage = teamVm::clearPendingImage,
                            onAttachDocumentUri = teamVm::attachDocumentUri,
                            onClearPendingDocument = teamVm::clearPendingDocument,
                            onStartVoiceRecording = teamVm::startVoiceRecording,
                            onStopAndSendVoice = teamVm::stopAndSendVoiceRecording,
                            onCancelVoiceRecording = teamVm::cancelVoiceRecording,
                            onClearVoiceError = teamVm::clearVoiceError,
                            onToggleSpeak = teamVm::toggleSpeak,
                            onStopSpeaking = teamVm::stopSpeaking,
                            onToggleBookmark = teamVm::toggleBookmark,
                            onRegenerateLast = teamVm::regenerateLastReply,
                            onResetChat = teamVm::resetRoleChat,
                            onDismissError = teamVm::dismissChatError,
                            onBack = {
                                teamVm.stopSpeaking()
                                navController.popBackStack()
                            }
                        )
                    }

                    composable(ROUTE_MEETING) {
                        TeamMeetingScreen(
                            entries = meetingEntries,
                            meetingUiState = meetingUiState,
                            liveCallState = liveCallState,
                            speakingKey = speakingKey,
                            onToggleSpeak = teamVm::toggleSpeak,
                            onStartTextMeeting = { decision ->
                                teamVm.startTeamMeeting(decision, liveVoiceCall = false)
                            },
                            onStartLiveVoiceMeeting = { decision ->
                                teamVm.startTeamMeeting(decision, liveVoiceCall = true)
                            },
                            onOpenLiveCallStage = teamVm::openLiveCallStage,
                            onToggleLiveCallMute = teamVm::toggleLiveCallMute,
                            onStartLiveMic = teamVm::startLiveCallMicInterrupt,
                            onStopLiveMic = teamVm::stopLiveCallMicAndDiscuss,
                            onTerminateLiveCall = teamVm::terminateLiveCall,
                            onResetMeeting = teamVm::resetTeamMeeting,
                            onBack = {
                                teamVm.terminateLiveCall()
                                teamVm.stopSpeaking()
                                navController.popBackStack()
                            }
                        )
                    }
                }
            }
        }
    }
}
