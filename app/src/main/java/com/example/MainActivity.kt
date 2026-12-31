package com.example

import android.Manifest
import android.content.pm.PackageManager
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.MovieCreation
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Tune
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.MovieCreation
import androidx.compose.material.icons.outlined.Psychology
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.core.configureAppCheck
import com.example.data.LeoRepository
import com.example.data.ai.LeoAiRepository
import com.example.data.local.AttachmentStorage
import com.example.data.local.LeoDatabase
import com.example.data.local.PreferencesRepository
import com.example.ui.LeoViewModel
import com.example.ui.LiveCallPhase
import com.example.ui.components.rememberLeoSpeechController
import com.example.ui.components.rememberLeoVoiceController
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.LeoLiveCallOverlay
import com.example.ui.screens.PrivacySettingsScreen
import com.example.ui.screens.StudioHubScreen
import com.example.ui.screens.StudioMode
import com.example.ui.screens.VaultScreen
import com.example.ui.theme.LeoAiTheme

private enum class LeoTab(
    val labelRes: Int,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
) {
    CHAT(
        labelRes = R.string.nav_chat,
        selectedIcon = Icons.Filled.AutoAwesome,
        unselectedIcon = Icons.Outlined.AutoAwesome,
        testTag = "nav_chat"
    ),
    STUDIO(
        labelRes = R.string.nav_studio,
        selectedIcon = Icons.Filled.MovieCreation,
        unselectedIcon = Icons.Outlined.MovieCreation,
        testTag = "nav_studio"
    ),
    VAULT(
        labelRes = R.string.nav_vault,
        selectedIcon = Icons.Filled.Psychology,
        unselectedIcon = Icons.Outlined.Psychology,
        testTag = "nav_vault"
    ),
    PRIVACY(
        labelRes = R.string.nav_privacy,
        selectedIcon = Icons.Filled.Tune,
        unselectedIcon = Icons.Outlined.Tune,
        testTag = "nav_privacy"
    )
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // Configure Firebase App Check with launch intent before UI, ViewModels, or AI calls.
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        val db = LeoDatabase.getInstance(applicationContext)
        val repository = LeoRepository(
            conversationDao = db.conversationDao(),
            messageDao = db.messageDao(),
            memoryNoteDao = db.memoryNoteDao(),
            attachments = AttachmentStorage(applicationContext),
            preferences = PreferencesRepository(applicationContext)
        )
        val aiRepository = LeoAiRepository()

        setContent {
            val viewModel: LeoViewModel = viewModel(
                factory = LeoViewModel.Factory(repository, aiRepository)
            )
            LeoApp(viewModel = viewModel)
        }
    }
}

@Composable
private fun LeoApp(viewModel: LeoViewModel) {
    val context = LocalContext.current
    val preferences by viewModel.preferences.collectAsStateWithLifecycle()
    val conversations by viewModel.conversations.collectAsStateWithLifecycle()
    val activeConversation by viewModel.activeConversation.collectAsStateWithLifecycle()
    val messages by viewModel.messages.collectAsStateWithLifecycle()
    val memories by viewModel.memories.collectAsStateWithLifecycle()
    val generationState by viewModel.generationState.collectAsStateWithLifecycle()
    val videoStudioState by viewModel.videoStudioState.collectAsStateWithLifecycle()
    val webStudioState by viewModel.webStudioState.collectAsStateWithLifecycle()
    val liveCallPhase by viewModel.liveCallPhase.collectAsStateWithLifecycle()
    val liveUserTranscript by viewModel.liveUserTranscript.collectAsStateWithLifecycle()
    val liveLeoTranscript by viewModel.liveLeoTranscript.collectAsStateWithLifecycle()
    val liveCallError by viewModel.liveCallError.collectAsStateWithLifecycle()
    val pendingAttachmentPath by viewModel.pendingAttachmentPath.collectAsStateWithLifecycle()
    val isAttachingImage by viewModel.isAttachingImage.collectAsStateWithLifecycle()
    val storageStats by viewModel.storageStats.collectAsStateWithLifecycle()
    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()

    var currentTab by rememberSaveable { mutableStateOf(LeoTab.CHAT) }
    var studioMode by rememberSaveable { mutableStateOf(StudioMode.WEB) }
    var isLiveCallOpen by rememberSaveable { mutableStateOf(false) }
    var isDictatingInChat by rememberSaveable { mutableStateOf(false) }
    var pendingMicAction by remember { mutableStateOf<String?>(null) } // "dictate" or "live"
    var hasMicPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) ==
                PackageManager.PERMISSION_GRANTED
        )
    }

    val voiceController = rememberLeoVoiceController()
    val liveSpeech = rememberLeoSpeechController()
    val snackbarHostState = remember { SnackbarHostState() }

    fun listenForLiveTurn() {
        if (!isLiveCallOpen || !hasMicPermission) return
        viewModel.setLiveCallPhase(LiveCallPhase.LISTENING)
        voiceController.startListening(
            onFinalResult = { spoken ->
                if (!isLiveCallOpen) return@startListening
                viewModel.sendLiveUtterance(spoken) { leoReply ->
                    if (!isLiveCallOpen) return@sendLiveUtterance
                    liveSpeech.speakWithCallback(leoReply, "leo_live_turn") {
                        if (isLiveCallOpen && viewModel.liveCallPhase.value != LiveCallPhase.MUTED) {
                            listenForLiveTurn()
                        }
                    }
                }
            },
            onError = { _ ->
                if (isLiveCallOpen && viewModel.liveCallPhase.value == LiveCallPhase.LISTENING) {
                    viewModel.setLiveCallPhase(LiveCallPhase.MUTED)
                }
            }
        )
    }

    fun startChatDictation() {
        isDictatingInChat = true
        voiceController.startListening(
            onFinalResult = { spoken ->
                isDictatingInChat = false
                viewModel.sendMessage(spoken)
            },
            onError = { msg ->
                isDictatingInChat = false
                viewModel.showMessage(msg)
            }
        )
    }

    val micPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasMicPermission = granted
        val action = pendingMicAction
        pendingMicAction = null
        if (granted) {
            when (action) {
                "dictate" -> startChatDictation()
                "live" -> {
                    viewModel.resetLiveCallState()
                    isLiveCallOpen = true
                    listenForLiveTurn()
                }
            }
        } else {
            viewModel.showMessage("Microphone access is needed for voice features.")
        }
    }

    fun requestOrStartDictation() {
        if (hasMicPermission) {
            startChatDictation()
        } else {
            pendingMicAction = "dictate"
            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }

    fun openLiveCall() {
        voiceController.stopListening()
        isDictatingInChat = false
        viewModel.resetLiveCallState()
        isLiveCallOpen = true
        if (hasMicPermission) {
            listenForLiveTurn()
        } else {
            viewModel.setLiveCallPhase(LiveCallPhase.MUTED)
        }
    }

    fun endLiveCall() {
        voiceController.stopListening()
        liveSpeech.stop()
        isLiveCallOpen = false
        viewModel.resetLiveCallState()
    }

    LaunchedEffect(snackbarMessage) {
        snackbarMessage?.let { msg ->
            snackbarHostState.showSnackbar(msg)
            viewModel.clearSnackbar()
        }
    }

    BackHandler(enabled = isLiveCallOpen) {
        endLiveCall()
    }

    BackHandler(enabled = !isLiveCallOpen && currentTab != LeoTab.CHAT) {
        currentTab = LeoTab.CHAT
    }

    LeoAiTheme(themeMode = preferences.themeMode) {
        Box(modifier = Modifier.fillMaxSize()) {
            BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
                val useNavigationRail = maxWidth >= 600.dp

                Scaffold(
                    containerColor = MaterialTheme.colorScheme.background,
                    contentWindowInsets = WindowInsets.safeDrawing,
                    snackbarHost = { SnackbarHost(snackbarHostState) },
                    bottomBar = {
                        if (!useNavigationRail) {
                            NavigationBar(
                                containerColor = MaterialTheme.colorScheme.background,
                                tonalElevation = 0.dp
                            ) {
                                LeoTab.entries.forEach { tab ->
                                    val selected = currentTab == tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { currentTab = tab },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = stringResource(tab.labelRes)
                                            )
                                        },
                                        label = { Text(stringResource(tab.labelRes)) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        modifier = Modifier.testTag(tab.testTag)
                                    )
                                }
                            }
                        }
                    }
                ) { innerPadding ->
                    Row(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(innerPadding)
                            .imePadding()
                    ) {
                        if (useNavigationRail) {
                            NavigationRail(
                                containerColor = MaterialTheme.colorScheme.background,
                                modifier = Modifier.fillMaxHeight()
                            ) {
                                LeoTab.entries.forEach { tab ->
                                    val selected = currentTab == tab
                                    NavigationRailItem(
                                        selected = selected,
                                        onClick = { currentTab = tab },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = stringResource(tab.labelRes)
                                            )
                                        },
                                        label = { Text(stringResource(tab.labelRes)) },
                                        colors = NavigationRailItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        modifier = Modifier.testTag(tab.testTag)
                                    )
                                }
                            }
                        }

                        Box(
                            modifier = Modifier
                                .weight(1f)
                                .fillMaxHeight()
                        ) {
                            when (currentTab) {
                                LeoTab.CHAT -> ChatScreen(
                                    conversations = conversations,
                                    activeConversation = activeConversation,
                                    messages = messages,
                                    generationState = generationState,
                                    userName = preferences.userName,
                                    pendingAttachmentPath = pendingAttachmentPath,
                                    isAttachingImage = isAttachingImage,
                                    isDictating = isDictatingInChat && voiceController.isListening,
                                    partialDictation = voiceController.partialText,
                                    audioLevel = voiceController.audioLevel,
                                    onStartDictation = ::requestOrStartDictation,
                                    onStopDictation = {
                                        voiceController.stopListening()
                                        isDictatingInChat = false
                                    },
                                    onOpenLiveCall = ::openLiveCall,
                                    onOpenVideoStudio = {
                                        studioMode = StudioMode.VIDEO
                                        currentTab = LeoTab.STUDIO
                                    },
                                    onOpenWebStudio = {
                                        studioMode = StudioMode.WEB
                                        currentTab = LeoTab.STUDIO
                                    },
                                    onSendMessage = viewModel::sendMessage,
                                    onStopGenerating = viewModel::stopGenerating,
                                    onRetry = viewModel::retryLastFailed,
                                    onDismissError = viewModel::dismissError,
                                    onNewChat = viewModel::startNewChat,
                                    onSelectConversation = viewModel::selectConversation,
                                    onTogglePin = viewModel::togglePin,
                                    onRenameConversation = viewModel::renameConversation,
                                    onDeleteConversation = viewModel::deleteConversation,
                                    onDeleteMessage = viewModel::deleteMessage,
                                    onSaveToVault = viewModel::saveExcerptToVault,
                                    onAttachImageUri = viewModel::attachImage,
                                    onRemovePendingAttachment = viewModel::removePendingAttachment,
                                    onNotify = viewModel::showMessage
                                )

                                LeoTab.STUDIO -> StudioHubScreen(
                                    selectedMode = studioMode,
                                    onSelectMode = { studioMode = it },
                                    webStudioState = webStudioState,
                                    videoStudioState = videoStudioState,
                                    onGenerateWebsite = viewModel::generateWebsite,
                                    onResetDefaultWebsite = viewModel::resetToDefaultWebsite,
                                    onGenerateVideoPlan = viewModel::generateVideoPlan,
                                    onResetVideoPlan = viewModel::resetVideoStudio,
                                    onSendToChat = { prompt ->
                                        currentTab = LeoTab.CHAT
                                        viewModel.startNewChat()
                                        viewModel.sendMessage(prompt)
                                    },
                                    onNotify = viewModel::showMessage
                                )

                                LeoTab.VAULT -> VaultScreen(
                                    memories = memories,
                                    onSaveMemory = viewModel::saveMemory,
                                    onToggleActive = viewModel::toggleMemoryActive,
                                    onDeleteMemory = viewModel::deleteMemory
                                )

                                LeoTab.PRIVACY -> PrivacySettingsScreen(
                                    preferences = preferences,
                                    storageStats = storageStats,
                                    onUpdateUserName = viewModel::updateUserName,
                                    onUpdatePersona = viewModel::updatePersona,
                                    onUpdateThemeMode = viewModel::updateThemeMode,
                                    onUpdateDefaultVaultEnabled = viewModel::updateDefaultVaultEnabled,
                                    onUpdateResponseLanguage = viewModel::updateResponseLanguage,
                                    onExportAllData = viewModel::exportAllData,
                                    onPurgeAllData = viewModel::purgeAllLocalData,
                                    onNotify = viewModel::showMessage
                                )
                            }
                        }
                    }
                }
            }

            // Full-screen Leo Live Voice Calling Overlay
            AnimatedVisibility(
                visible = isLiveCallOpen,
                enter = fadeIn() + slideInVertically { it / 6 },
                exit = fadeOut() + slideOutVertically { it / 6 }
            ) {
                LeoLiveCallOverlay(
                    phase = liveCallPhase,
                    audioLevel = voiceController.audioLevel,
                    partialUserSpeech = voiceController.partialText,
                    userTranscript = liveUserTranscript,
                    leoTranscript = liveLeoTranscript,
                    errorMessage = liveCallError ?: voiceController.errorMessage,
                    hasMicPermission = hasMicPermission,
                    onRequestMicPermission = {
                        pendingMicAction = "live"
                        micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    },
                    onToggleMute = {
                        if (!hasMicPermission) {
                            pendingMicAction = "live"
                            micPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        } else if (liveCallPhase == LiveCallPhase.MUTED) {
                            voiceController.clearError()
                            listenForLiveTurn()
                        } else {
                            voiceController.stopListening()
                            viewModel.setLiveCallPhase(LiveCallPhase.MUTED)
                        }
                    },
                    onTapOrb = {
                        if (liveCallPhase == LiveCallPhase.SPEAKING) {
                            liveSpeech.stop()
                            listenForLiveTurn()
                        } else if (hasMicPermission && !voiceController.isListening) {
                            voiceController.clearError()
                            listenForLiveTurn()
                        }
                    },
                    onInterruptSpeaking = {
                        liveSpeech.stop()
                        listenForLiveTurn()
                    },
                    onEndCall = ::endLiveCall
                )
            }
        }
    }
}
