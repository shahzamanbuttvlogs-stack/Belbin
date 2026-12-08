package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Send
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.AddPhotoAlternate
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Description
import androidx.compose.material.icons.rounded.GraphicEq
import androidx.compose.material.icons.rounded.Image
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilledIconButton
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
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
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.R
import com.example.data.local.ChatMessageEntity
import com.example.model.ChatCapabilitiesConfig
import com.example.model.PendingDocumentAttachment
import com.example.model.TeamRole
import com.example.model.WebSourceSerializer
import com.example.ui.BotChatUiState
import com.example.ui.VoiceUiState
import com.example.ui.components.CanvasEditorSheet
import com.example.ui.components.ChatBubbleItem
import com.example.ui.components.ChatErrorBanner
import com.example.ui.components.EmptyRoleChatState
import com.example.ui.components.PerBotCapabilityStrip
import com.example.ui.components.PromptLibrarySheet
import com.example.ui.components.RoleTypingBubble
import com.example.ui.components.VoiceTalkSheet
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    activeRole: TeamRole,
    messages: List<ChatMessageEntity>,
    chatUiState: BotChatUiState,
    voiceUiState: VoiceUiState,
    capabilities: ChatCapabilitiesConfig,
    speakingKey: String?,
    pendingImageBitmap: Bitmap?,
    pendingDocument: PendingDocumentAttachment?,
    openVoiceTalkInitially: Boolean = false,
    onVoiceTalkInitialConsumed: () -> Unit = {},
    onSelectRole: (TeamRole) -> Unit,
    onToggleLiveWeb: () -> Unit,
    onToggleCodeMath: () -> Unit,
    onToggleDeepThink: () -> Unit,
    onOpenImageStudio: () -> Unit,
    onOpenCalculator: () -> Unit,
    onSendMessage: (String) -> Unit,
    onAttachImageUri: (Uri) -> Unit,
    onClearPendingImage: () -> Unit,
    onAttachDocumentUri: (Uri) -> Unit,
    onClearPendingDocument: () -> Unit,
    onStartVoiceRecording: (isVoiceTalkMode: Boolean) -> Unit,
    onStopAndSendVoice: (isVoiceTalkMode: Boolean, autoSpeakReply: Boolean) -> Unit,
    onCancelVoiceRecording: () -> Unit,
    onClearVoiceError: () -> Unit,
    onToggleSpeak: (key: String, text: String) -> Unit,
    onStopSpeaking: () -> Unit,
    onToggleBookmark: (messageId: Long, currentlyBookmarked: Boolean) -> Unit,
    onRegenerateLast: () -> Unit,
    onResetChat: (TeamRole) -> Unit,
    onDismissError: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    var inputText by rememberSaveable(activeRole.id) { mutableStateOf("") }
    var showResetDialog by remember { mutableStateOf(false) }
    var showVoiceTalkSheet by remember { mutableStateOf(false) }
    var showAttachMenu by remember { mutableStateOf(false) }
    var showPromptLibrary by remember { mutableStateOf(false) }
    var canvasDraftText by remember { mutableStateOf<String?>(null) }
    var searchExpanded by remember { mutableStateOf(false) }
    var searchQuery by rememberSaveable { mutableStateOf("") }

    val listState = rememberLazyListState()

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri -> uri?.let(onAttachImageUri) }

    val docPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri -> uri?.let(onAttachDocumentUri) }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            onStartVoiceRecording(false)
        } else {
            scope.launch {
                snackbarHostState.showSnackbar("Mic permission zaroori hai voice message ke liye.")
            }
        }
    }

    fun launchPhotoPicker() {
        photoPickerLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    fun launchDocPicker() {
        docPickerLauncher.launch(arrayOf("application/pdf", "text/plain", "text/csv"))
    }

    LaunchedEffect(openVoiceTalkInitially) {
        if (openVoiceTalkInitially) {
            showVoiceTalkSheet = true
            onVoiceTalkInitialConsumed()
        }
    }

    val isGeneratingForActiveRole = when (chatUiState) {
        is BotChatUiState.Loading -> chatUiState.roleId == activeRole.id
        is BotChatUiState.Streaming -> chatUiState.roleId == activeRole.id
        else -> false
    }
    val anyGenerating = chatUiState is BotChatUiState.Loading || chatUiState is BotChatUiState.Streaming
    val isInlineRecording = voiceUiState is VoiceUiState.Recording && !voiceUiState.isVoiceTalkMode

    val displayedMessages = remember(messages, searchExpanded, searchQuery) {
        if (searchExpanded && searchQuery.isNotBlank()) {
            messages.filter { it.text.contains(searchQuery, ignoreCase = true) }
        } else {
            messages
        }
    }
    val latestBotMessageId = remember(messages) {
        messages.lastOrNull { !it.isUser }?.id
    }

    LaunchedEffect(displayedMessages.size, chatUiState, activeRole) {
        if (!searchExpanded) {
            val totalItems = displayedMessages.size + if (isGeneratingForActiveRole) 1 else 0
            if (totalItems > 0) {
                listState.animateScrollToItem(totalItems - 1)
            }
        }
    }

    if (showVoiceTalkSheet) {
        val latestBotReply = messages.lastOrNull { !it.isUser }?.text
        VoiceTalkSheet(
            activeRole = activeRole,
            latestBotReply = latestBotReply,
            voiceUiState = voiceUiState,
            isSpeaking = speakingKey != null,
            onSelectRole = onSelectRole,
            onStartRecording = { onStartVoiceRecording(true) },
            onStopAndSend = { autoSpeak -> onStopAndSendVoice(true, autoSpeak) },
            onCancelRecording = onCancelVoiceRecording,
            onStopSpeaking = onStopSpeaking,
            onReplayLatest = { txt -> onToggleSpeak("voice_talk_replay", txt) },
            onClearError = onClearVoiceError,
            onDismiss = { showVoiceTalkSheet = false }
        )
    }

    if (showPromptLibrary) {
        PromptLibrarySheet(
            onPickPrompt = { selectedPrompt ->
                inputText = selectedPrompt
            },
            onDismiss = { showPromptLibrary = false }
        )
    }

    canvasDraftText?.let { draft ->
        CanvasEditorSheet(
            title = "${activeRole.displayName} • Edit & Share Draft",
            initialText = draft,
            onCopied = {
                scope.launch {
                    snackbarHostState.showSnackbar("Canvas draft copied!")
                }
            },
            onDismiss = { canvasDraftText = null }
        )
    }

    if (showResetDialog) {
        AlertDialog(
            onDismissRequest = { showResetDialog = false },
            title = { Text(stringResource(R.string.chat_reset_dialog_title)) },
            text = {
                Text(stringResource(R.string.chat_reset_dialog_body, activeRole.displayName))
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showResetDialog = false
                        onResetChat(activeRole)
                    },
                    modifier = Modifier.testTag("confirm_reset_chat_button")
                ) {
                    Text(
                        text = stringResource(R.string.action_reset),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetDialog = false }) {
                    Text(stringResource(R.string.action_cancel))
                }
            }
        )
    }

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Column(modifier = Modifier.background(MaterialTheme.colorScheme.surface)) {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(
                        containerColor = MaterialTheme.colorScheme.surface,
                        titleContentColor = MaterialTheme.colorScheme.onSurface
                    ),
                    navigationIcon = {
                        IconButton(
                            onClick = onBack,
                            modifier = Modifier.testTag("chat_back_button")
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.chat_back_cd)
                            )
                        }
                    },
                    title = {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(activeRole.tintColor),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = activeRole.icon,
                                    contentDescription = activeRole.displayName,
                                    tint = activeRole.accentColor,
                                    modifier = Modifier.size(20.dp)
                                )
                            }
                            Spacer(modifier = Modifier.width(10.dp))
                            Column {
                                Text(
                                    text = activeRole.displayName,
                                    style = MaterialTheme.typography.titleMedium,
                                    fontWeight = FontWeight.Bold
                                )
                                Text(
                                    text = "${activeRole.belbinTitle} • Voice & Tools",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                    },
                    actions = {
                        IconButton(
                            onClick = {
                                searchExpanded = !searchExpanded
                                if (!searchExpanded) searchQuery = ""
                            },
                            modifier = Modifier.testTag("chat_search_button")
                        ) {
                            Icon(
                                imageVector = if (searchExpanded) Icons.Rounded.Close else Icons.Rounded.Search,
                                contentDescription = "Search chat"
                            )
                        }
                        IconButton(
                            onClick = { showVoiceTalkSheet = true },
                            enabled = !anyGenerating,
                            modifier = Modifier.testTag("voice_talk_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.GraphicEq,
                                contentDescription = stringResource(R.string.voice_talk_cd),
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        IconButton(
                            onClick = { showResetDialog = true },
                            enabled = !anyGenerating && messages.isNotEmpty(),
                            modifier = Modifier.testTag("reset_chat_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = stringResource(R.string.chat_reset_cd)
                            )
                        }
                    }
                )

                if (searchExpanded) {
                    OutlinedTextField(
                        value = searchQuery,
                        onValueChange = { searchQuery = it },
                        placeholder = { Text("Chat mein dhoondein…") },
                        singleLine = true,
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp, vertical = 4.dp)
                    )
                }

                // Horizontal 6-tab role switcher strip
                LazyRow(
                    contentPadding = PaddingValues(horizontal = 14.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    items(TeamRole.entries, key = { it.id }) { role ->
                        val selected = role == activeRole
                        FilterChip(
                            selected = selected,
                            onClick = {
                                if (!anyGenerating) {
                                    onSelectRole(role)
                                }
                            },
                            enabled = !anyGenerating || selected,
                            label = {
                                Text(
                                    text = role.displayName,
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = role.icon,
                                    contentDescription = null,
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                selectedLeadingIconColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.testTag("role_tab_${role.id}")
                        )
                    }
                }
                Surface(
                    color = MaterialTheme.colorScheme.outlineVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(1.dp)
                ) {}
            }
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 3.dp,
                shadowElevation = 6.dp
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .navigationBarsPadding()
                        .imePadding()
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    // Visible Per-Bot Feature Bar (Voice Talk, Photo, PDF, Live Web, Calc/Code, Deep Think, Image, Smart Calc, Prompts)
                    PerBotCapabilityStrip(
                        activeRole = activeRole,
                        capabilities = capabilities,
                        isBusy = anyGenerating,
                        onOpenVoiceTalk = { showVoiceTalkSheet = true },
                        onPickPhoto = ::launchPhotoPicker,
                        onPickDocument = ::launchDocPicker,
                        onToggleLiveWeb = onToggleLiveWeb,
                        onToggleCodeMath = onToggleCodeMath,
                        onToggleDeepThink = onToggleDeepThink,
                        onOpenImageStudio = onOpenImageStudio,
                        onOpenCalculator = onOpenCalculator,
                        onOpenPromptLibrary = { showPromptLibrary = true },
                        modifier = Modifier.widthIn(max = 780.dp)
                    )

                    // Pending Image or Document Preview
                    if (pendingImageBitmap != null || pendingDocument != null) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 780.dp)
                                .padding(horizontal = 4.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (pendingImageBitmap != null) {
                                Box {
                                    Image(
                                        bitmap = pendingImageBitmap.asImageBitmap(),
                                        contentDescription = "Selected photo preview",
                                        contentScale = ContentScale.Crop,
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(RoundedCornerShape(12.dp))
                                    )
                                    Surface(
                                        onClick = onClearPendingImage,
                                        shape = CircleShape,
                                        color = Color(0xCC000000),
                                        modifier = Modifier
                                            .align(Alignment.TopEnd)
                                            .padding(2.dp)
                                            .size(20.dp)
                                    ) {
                                        Box(contentAlignment = Alignment.Center) {
                                            Icon(
                                                imageVector = Icons.Rounded.Close,
                                                contentDescription = "Remove photo",
                                                tint = Color.White,
                                                modifier = Modifier.size(12.dp)
                                            )
                                        }
                                    }
                                }
                            }
                            if (pendingDocument != null) {
                                Surface(
                                    shape = RoundedCornerShape(12.dp),
                                    color = MaterialTheme.colorScheme.primaryContainer,
                                    modifier = Modifier.weight(1f, fill = false)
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
                                        Spacer(modifier = Modifier.width(6.dp))
                                        Text(
                                            text = "${pendingDocument.fileName} (${pendingDocument.sizeKb} KB)",
                                            style = MaterialTheme.typography.labelSmall,
                                            maxLines = 1
                                        )
                                        Spacer(modifier = Modifier.width(4.dp))
                                        IconButton(
                                            onClick = onClearPendingDocument,
                                            modifier = Modifier.size(20.dp)
                                        ) {
                                            Icon(
                                                Icons.Rounded.Close,
                                                contentDescription = "Remove document",
                                                modifier = Modifier.size(14.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }

                    if (isInlineRecording && voiceUiState is VoiceUiState.Recording) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 780.dp)
                                .clip(RoundedCornerShape(24.dp))
                                .background(MaterialTheme.colorScheme.primaryContainer)
                                .padding(horizontal = 12.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = Icons.Rounded.Mic,
                                    contentDescription = null,
                                    tint = Color(0xFFDC2626)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = "${activeRole.displayName} sun raha hai (${voiceUiState.elapsedSeconds}s)…",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onPrimaryContainer
                                )
                            }
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                TextButton(onClick = onCancelVoiceRecording) {
                                    Text("Cancel")
                                }
                                FilledIconButton(
                                    onClick = { onStopAndSendVoice(false, false) },
                                    colors = IconButtonDefaults.filledIconButtonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = Color.White
                                    ),
                                    modifier = Modifier.size(44.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.AutoMirrored.Rounded.Send,
                                        contentDescription = "Send voice message"
                                    )
                                }
                            }
                        }
                    } else {
                        val hasPayload = inputText.isNotBlank() || pendingImageBitmap != null || pendingDocument != null
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 780.dp),
                            verticalAlignment = Alignment.Bottom,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Box {
                                IconButton(
                                    onClick = { showAttachMenu = true },
                                    enabled = !anyGenerating,
                                    modifier = Modifier
                                        .size(44.dp)
                                        .testTag("attach_menu_button")
                                ) {
                                    Icon(
                                        imageVector = Icons.Rounded.Add,
                                        contentDescription = stringResource(R.string.attach_menu_cd),
                                        tint = MaterialTheme.colorScheme.primary
                                    )
                                }

                                DropdownMenu(
                                    expanded = showAttachMenu,
                                    onDismissRequest = { showAttachMenu = false }
                                ) {
                                    DropdownMenuItem(
                                        text = { Text("Photo / Screenshot") },
                                        leadingIcon = { Icon(Icons.Rounded.AddPhotoAlternate, contentDescription = null) },
                                        onClick = {
                                            showAttachMenu = false
                                            launchPhotoPicker()
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("PDF / Document Q&A") },
                                        leadingIcon = { Icon(Icons.Rounded.Description, contentDescription = null) },
                                        onClick = {
                                            showAttachMenu = false
                                            launchDocPicker()
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("Create AI Image") },
                                        leadingIcon = { Icon(Icons.Rounded.Image, contentDescription = null) },
                                        onClick = {
                                            showAttachMenu = false
                                            onOpenImageStudio()
                                        }
                                    )
                                    DropdownMenuItem(
                                        text = { Text("${activeRole.displayName} Voice Talk") },
                                        leadingIcon = { Icon(Icons.Rounded.GraphicEq, contentDescription = null) },
                                        onClick = {
                                            showAttachMenu = false
                                            showVoiceTalkSheet = true
                                        }
                                    )
                                }
                            }

                            IconButton(
                                onClick = ::launchPhotoPicker,
                                enabled = !anyGenerating,
                                modifier = Modifier
                                    .size(44.dp)
                                    .testTag("chat_photo_upload_button")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.AddPhotoAlternate,
                                    contentDescription = stringResource(R.string.attach_photo_cd),
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }

                            OutlinedTextField(
                                value = inputText,
                                onValueChange = { inputText = it },
                                placeholder = {
                                    Text(
                                        text = "${activeRole.displayName} ko sawal ya pic bhejein…",
                                        style = MaterialTheme.typography.bodyMedium,
                                        maxLines = 1
                                    )
                                },
                                shape = RoundedCornerShape(24.dp),
                                maxLines = 4,
                                keyboardOptions = KeyboardOptions(
                                    capitalization = KeyboardCapitalization.Sentences,
                                    imeAction = ImeAction.Send
                                ),
                                keyboardActions = KeyboardActions(
                                    onSend = {
                                        if (hasPayload && !anyGenerating) {
                                            onSendMessage(inputText)
                                            inputText = ""
                                        }
                                    }
                                ),
                                colors = OutlinedTextFieldDefaults.colors(
                                    focusedBorderColor = MaterialTheme.colorScheme.primary,
                                    unfocusedBorderColor = MaterialTheme.colorScheme.outline,
                                    focusedContainerColor = MaterialTheme.colorScheme.background,
                                    unfocusedContainerColor = MaterialTheme.colorScheme.background
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("chat_message_input")
                            )

                            FilledIconButton(
                                onClick = {
                                    if (hasPayload) {
                                        if (!anyGenerating) {
                                            onSendMessage(inputText)
                                            inputText = ""
                                        }
                                    } else if (!anyGenerating) {
                                        val hasPerm = ContextCompat.checkSelfPermission(
                                            context,
                                            Manifest.permission.RECORD_AUDIO
                                        ) == PackageManager.PERMISSION_GRANTED
                                        if (hasPerm) {
                                            onStartVoiceRecording(false)
                                        } else {
                                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                        }
                                    }
                                },
                                enabled = !anyGenerating,
                                colors = IconButtonDefaults.filledIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.primary,
                                    contentColor = MaterialTheme.colorScheme.onPrimary
                                ),
                                modifier = Modifier
                                    .size(48.dp)
                                    .testTag(if (hasPayload) "chat_send_button" else "voice_mic_button")
                            ) {
                                Icon(
                                    imageVector = if (hasPayload) Icons.AutoMirrored.Rounded.Send else Icons.Rounded.Mic,
                                    contentDescription = if (hasPayload) {
                                        stringResource(R.string.chat_send_cd)
                                    } else {
                                        stringResource(R.string.voice_mic_cd)
                                    }
                                )
                            }
                        }
                    }
                }
            }
        }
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
                    .widthIn(max = 780.dp)
            ) {
                if (chatUiState is BotChatUiState.Error && chatUiState.roleId == activeRole.id) {
                    ChatErrorBanner(
                        message = chatUiState.message,
                        onDismiss = onDismissError
                    )
                }

                if (displayedMessages.isEmpty() && !isGeneratingForActiveRole) {
                    EmptyRoleChatState(
                        role = activeRole,
                        isSearching = searchExpanded && searchQuery.isNotBlank(),
                        onPickStarterPrompt = { prompt ->
                            if (!anyGenerating) {
                                onSendMessage(prompt)
                            }
                        },
                        onOpenVoiceTalk = { showVoiceTalkSheet = true },
                        onPickPhoto = ::launchPhotoPicker,
                        onPickDocument = ::launchDocPicker,
                        onOpenImageStudio = onOpenImageStudio,
                        onOpenCalculator = onOpenCalculator
                    )
                } else {
                    LazyColumn(
                        state = listState,
                        modifier = Modifier.fillMaxSize(),
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        items(displayedMessages, key = { it.id }) { msg ->
                            val speakKey = "chat_${msg.id}"
                            val parsedSources = remember(msg.sourcesData) {
                                WebSourceSerializer.decode(msg.sourcesData)
                            }
                            ChatBubbleItem(
                                role = activeRole,
                                isUser = msg.isUser,
                                text = msg.text,
                                attachmentType = msg.attachmentType,
                                attachmentLabel = msg.attachmentLabel,
                                sources = parsedSources,
                                thinkingSummary = msg.thinkingSummary,
                                codeOutput = msg.codeOutput,
                                isBookmarked = msg.isBookmarked,
                                isSpeaking = speakingKey == speakKey,
                                isStreaming = false,
                                isLatestBotMessage = !msg.isUser && msg.id == latestBotMessageId,
                                onToggleSpeak = { onToggleSpeak(speakKey, msg.text) },
                                onToggleBookmark = { onToggleBookmark(msg.id, msg.isBookmarked) },
                                onOpenCanvas = { canvasDraftText = msg.text },
                                onRegenerate = onRegenerateLast,
                                onCopied = {
                                    scope.launch {
                                        snackbarHostState.showSnackbar("Copied to clipboard")
                                    }
                                }
                            )
                        }

                        if (!anyGenerating && !searchExpanded && latestBotMessageId != null) {
                            item(key = "followup_chips") {
                                LazyRow(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    contentPadding = PaddingValues(vertical = 4.dp)
                                ) {
                                    itemsIndexed(activeRole.followUpPrompts) { idx, followUp ->
                                        SuggestionChip(
                                            onClick = { onSendMessage(followUp) },
                                            label = {
                                                Text(
                                                    text = followUp,
                                                    style = MaterialTheme.typography.labelSmall
                                                )
                                            },
                                            modifier = Modifier.testTag("followup_chip_$idx")
                                        )
                                    }
                                }
                            }
                        }

                        if (chatUiState is BotChatUiState.Loading && chatUiState.roleId == activeRole.id) {
                            item(key = "loading_indicator") {
                                RoleTypingBubble(role = activeRole)
                            }
                        } else if (chatUiState is BotChatUiState.Streaming && chatUiState.roleId == activeRole.id) {
                            item(key = "streaming_bubble") {
                                ChatBubbleItem(
                                    role = activeRole,
                                    isUser = false,
                                    text = chatUiState.text,
                                    thinkingSummary = chatUiState.thinkingSummary,
                                    isStreaming = true
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
