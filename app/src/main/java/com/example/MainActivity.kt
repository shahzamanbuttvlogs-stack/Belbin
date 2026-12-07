package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.example.firebase.configureAppCheck
import com.example.ui.GrowthTeamViewModel
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.TeamMeetingScreen
import com.example.ui.theme.MeriGrowthTeamTheme

private const val ROUTE_DASHBOARD = "dashboard"
private const val ROUTE_CHAT = "chat"
private const val ROUTE_MEETING = "team_meeting"

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure Firebase App Check with launch intent before any UI or ViewModels
        configureAppCheck(this, intent)

        enableEdgeToEdge()
        setContent {
            MeriGrowthTeamTheme {
                MeriGrowthTeamApp()
            }
        }
    }
}

@Composable
fun MeriGrowthTeamApp(
    viewModel: GrowthTeamViewModel = viewModel()
) {
    val navController = rememberNavController()
    val selectedRole by viewModel.selectedRole.collectAsStateWithLifecycle()
    val messageCounts by viewModel.messageCounts.collectAsStateWithLifecycle()
    val chatMessages by viewModel.activeChatMessages.collectAsStateWithLifecycle()
    val chatUiState by viewModel.chatUiState.collectAsStateWithLifecycle()
    val meetingEntries by viewModel.meetingEntries.collectAsStateWithLifecycle()
    val meetingUiState by viewModel.meetingUiState.collectAsStateWithLifecycle()

    NavHost(
        navController = navController,
        startDestination = ROUTE_DASHBOARD
    ) {
        composable(ROUTE_DASHBOARD) {
            DashboardScreen(
                messageCounts = messageCounts,
                hasSavedMeeting = meetingEntries.isNotEmpty(),
                onOpenRoleChat = { role ->
                    viewModel.selectRole(role)
                    navController.navigate(ROUTE_CHAT) {
                        launchSingleTop = true
                    }
                },
                onOpenTeamMeeting = {
                    navController.navigate(ROUTE_MEETING) {
                        launchSingleTop = true
                    }
                }
            )
        }

        composable(ROUTE_CHAT) {
            ChatScreen(
                activeRole = selectedRole,
                messages = chatMessages,
                chatUiState = chatUiState,
                onSelectRole = viewModel::selectRole,
                onSendMessage = viewModel::sendChatMessage,
                onResetChat = viewModel::resetRoleChat,
                onDismissError = viewModel::dismissChatError,
                onBack = { navController.popBackStack() }
            )
        }

        composable(ROUTE_MEETING) {
            TeamMeetingScreen(
                entries = meetingEntries,
                meetingUiState = meetingUiState,
                onStartMeeting = viewModel::startTeamMeeting,
                onResetMeeting = viewModel::resetTeamMeeting,
                onBack = { navController.popBackStack() }
            )
        }
    }
}
