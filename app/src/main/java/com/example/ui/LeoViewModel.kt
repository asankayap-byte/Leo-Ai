package com.example.ui

import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.LeoRepository
import com.example.data.ai.LeoAiRepository
import com.example.data.ai.LeoWebsiteDefaults
import com.example.data.ai.VideoProductionPlan
import com.example.data.local.ConversationEntity
import com.example.data.local.LeoPersona
import com.example.data.local.MemoryCategory
import com.example.data.local.MemoryNoteEntity
import com.example.data.local.MessageEntity
import com.example.data.local.StorageStats
import com.example.data.local.UserPreferences
import com.example.ui.theme.ThemeMode
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "LeoViewModel"

sealed interface GenerationUiState {
    data object Idle : GenerationUiState
    data object Loading : GenerationUiState
    data class Streaming(val text: String) : GenerationUiState
    data class Error(
        val message: String,
        val lastPrompt: String,
        val lastAttachmentPath: String?
    ) : GenerationUiState
}

sealed interface VideoStudioUiState {
    data object Idle : VideoStudioUiState
    data object Loading : VideoStudioUiState
    data class Success(val plan: VideoProductionPlan) : VideoStudioUiState
    data class Error(val message: String) : VideoStudioUiState
}

sealed interface WebStudioUiState {
    data class Ready(val title: String, val html: String, val isCustom: Boolean = false) : WebStudioUiState
    data class Loading(val previousHtml: String) : WebStudioUiState
    data class Error(val message: String, val fallbackHtml: String) : WebStudioUiState
}

enum class LiveCallPhase {
    LISTENING,
    THINKING,
    SPEAKING,
    MUTED
}

@OptIn(ExperimentalCoroutinesApi::class)
class LeoViewModel(
    private val repository: LeoRepository,
    private val aiRepository: LeoAiRepository
) : ViewModel() {

    private val _activeConversationId = MutableStateFlow<Long?>(null)
    val activeConversationId: StateFlow<Long?> = _activeConversationId.asStateFlow()

    private val _draftVaultEnabled = MutableStateFlow(true)
    val draftVaultEnabled: StateFlow<Boolean> = _draftVaultEnabled.asStateFlow()

    private val _generationState = MutableStateFlow<GenerationUiState>(GenerationUiState.Idle)
    val generationState: StateFlow<GenerationUiState> = _generationState.asStateFlow()

    private val _videoStudioState = MutableStateFlow<VideoStudioUiState>(VideoStudioUiState.Idle)
    val videoStudioState: StateFlow<VideoStudioUiState> = _videoStudioState.asStateFlow()

    private val _webStudioState = MutableStateFlow<WebStudioUiState>(
        WebStudioUiState.Ready(
            title = LeoWebsiteDefaults.DEFAULT_TITLE,
            html = LeoWebsiteDefaults.DEFAULT_LEO_WEBSITE_HTML,
            isCustom = false
        )
    )
    val webStudioState: StateFlow<WebStudioUiState> = _webStudioState.asStateFlow()

    private val _liveCallPhase = MutableStateFlow(LiveCallPhase.LISTENING)
    val liveCallPhase: StateFlow<LiveCallPhase> = _liveCallPhase.asStateFlow()

    private val _liveUserTranscript = MutableStateFlow("")
    val liveUserTranscript: StateFlow<String> = _liveUserTranscript.asStateFlow()

    private val _liveLeoTranscript = MutableStateFlow("")
    val liveLeoTranscript: StateFlow<String> = _liveLeoTranscript.asStateFlow()

    private val _liveCallError = MutableStateFlow<String?>(null)
    val liveCallError: StateFlow<String?> = _liveCallError.asStateFlow()

    private val _pendingAttachmentPath = MutableStateFlow<String?>(null)
    val pendingAttachmentPath: StateFlow<String?> = _pendingAttachmentPath.asStateFlow()

    private val _isAttachingImage = MutableStateFlow(false)
    val isAttachingImage: StateFlow<Boolean> = _isAttachingImage.asStateFlow()

    private val _attachmentBytes = MutableStateFlow(0L)
    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    private val _lastStreamedText = MutableStateFlow("")
    private var generationJob: Job? = null
    private var liveJob: Job? = null
    private var videoJob: Job? = null
    private var webJob: Job? = null

    val preferences: StateFlow<UserPreferences> = repository.preferences.preferences
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), UserPreferences())

    val conversations: StateFlow<List<ConversationEntity>> = repository.conversations
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val activeConversation: StateFlow<ConversationEntity?> = _activeConversationId
        .flatMapLatest { id -> if (id == null) flowOf(null) else repository.observeConversation(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), null)

    val messages: StateFlow<List<MessageEntity>> = _activeConversationId
        .flatMapLatest { id -> if (id == null) flowOf(emptyList()) else repository.observeMessages(id) }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val memories: StateFlow<List<MemoryNoteEntity>> = repository.memories
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), emptyList())

    val activeMemoryCount: StateFlow<Int> = repository.activeMemoryCount
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), 0)

    val storageStats: StateFlow<StorageStats> = combine(
        repository.conversationCount,
        repository.messageCount,
        repository.memoryCount,
        repository.activeMemoryCount,
        _attachmentBytes
    ) { convCount, msgCount, memCount, activeMemCount, bytes ->
        StorageStats(
            conversationCount = convCount,
            messageCount = msgCount,
            memoryCount = memCount,
            activeMemoryCount = activeMemCount,
            attachmentBytes = bytes
        )
    }.stateIn(viewModelScope, SharingStarted.WhileSubscribed(5_000), StorageStats())

    init {
        refreshStorageBytes()
        viewModelScope.launch {
            repository.preferences.preferences.collect { prefs ->
                if (_activeConversationId.value == null) {
                    _draftVaultEnabled.value = prefs.defaultVaultEnabled
                }
            }
        }
    }

    fun refreshStorageBytes() {
        viewModelScope.launch {
            _attachmentBytes.value = repository.attachments.totalBytes()
        }
    }

    fun clearSnackbar() {
        _snackbarMessage.value = null
    }

    fun showMessage(msg: String) {
        _snackbarMessage.value = msg
    }

    fun setLiveCallPhase(phase: LiveCallPhase) {
        _liveCallPhase.value = phase
    }

    fun resetLiveCallState() {
        liveJob?.cancel()
        liveJob = null
        _liveCallError.value = null
        _liveUserTranscript.value = ""
        _liveLeoTranscript.value = ""
        _liveCallPhase.value = LiveCallPhase.LISTENING
    }

    fun sendLiveUtterance(rawText: String, onReplyReady: (String) -> Unit) {
        val utterance = rawText.trim()
        if (utterance.isEmpty()) return
        liveJob?.cancel()
        _liveCallError.value = null
        _liveUserTranscript.value = utterance
        _liveLeoTranscript.value = ""
        _liveCallPhase.value = LiveCallPhase.THINKING

        liveJob = viewModelScope.launch {
            var convId = _activeConversationId.value
            val useVault = if (convId == null) {
                _draftVaultEnabled.value
            } else {
                activeConversation.value?.useVaultContext ?: true
            }
            if (convId == null) {
                convId = repository.createConversation(
                    title = buildConversationTitle(utterance),
                    useVaultContext = useVault
                )
                _activeConversationId.value = convId
            }

            val historyBefore = repository.getMessagesOnce(convId)
            repository.addMessage(conversationId = convId, role = "user", content = utterance)

            try {
                val prefs = preferences.value
                val vaultNotes = if (useVault) repository.getActiveMemoriesOnce() else emptyList()
                val reply = aiRepository.streamReply(
                    historyMessages = historyBefore,
                    userPrompt = utterance,
                    attachedBitmap = null,
                    userName = prefs.userName,
                    persona = prefs.persona,
                    language = prefs.responseLanguage,
                    vaultMemories = vaultNotes,
                    useVaultContext = useVault,
                    isLiveVoice = true,
                    onPartialText = { partial ->
                        _liveLeoTranscript.value = partial
                    }
                )
                if (reply.isNotBlank()) {
                    val clean = reply.trim()
                    repository.addMessage(conversationId = convId, role = "model", content = clean)
                    _liveLeoTranscript.value = clean
                    _liveCallPhase.value = LiveCallPhase.SPEAKING
                    onReplyReady(clean)
                } else {
                    _liveCallError.value = "Leo returned an empty reply."
                    _liveCallPhase.value = LiveCallPhase.LISTENING
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Live call timed out", e)
                _liveCallError.value = "Connection timed out. Please try again."
                _liveCallPhase.value = LiveCallPhase.LISTENING
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Live call reply failed", e)
                _liveCallError.value = e.localizedMessage ?: "Couldn't reach Leo right now."
                _liveCallPhase.value = LiveCallPhase.LISTENING
            }
        }
    }

    fun generateVideoPlan(
        idea: String,
        style: String,
        aspectRatio: String,
        durationSeconds: Int
    ) {
        val cleanIdea = idea.trim()
        if (cleanIdea.isEmpty()) return
        videoJob?.cancel()
        _videoStudioState.value = VideoStudioUiState.Loading
        videoJob = viewModelScope.launch {
            try {
                val plan = aiRepository.generateVideoPlan(
                    idea = cleanIdea,
                    style = style,
                    aspectRatio = aspectRatio,
                    durationSeconds = durationSeconds
                )
                _videoStudioState.value = VideoStudioUiState.Success(plan)
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Video plan generation timed out", e)
                _videoStudioState.value = VideoStudioUiState.Error(
                    "Storyboard generation timed out. Please try again."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Video plan generation failed", e)
                _videoStudioState.value = VideoStudioUiState.Error(
                    e.localizedMessage ?: "Unable to generate video plan."
                )
            }
        }
    }

    fun resetVideoStudio() {
        videoJob?.cancel()
        videoJob = null
        _videoStudioState.value = VideoStudioUiState.Idle
    }

    fun generateWebsite(description: String, style: String, language: String = "Auto") {
        val clean = description.trim()
        if (clean.isEmpty()) return
        val fallbackHtml = when (val current = _webStudioState.value) {
            is WebStudioUiState.Ready -> current.html
            is WebStudioUiState.Loading -> current.previousHtml
            is WebStudioUiState.Error -> current.fallbackHtml
        }
        webJob?.cancel()
        _webStudioState.value = WebStudioUiState.Loading(previousHtml = fallbackHtml)
        webJob = viewModelScope.launch {
            try {
                val html = aiRepository.generateWebsiteHtml(
                    description = clean,
                    style = style,
                    language = language
                )
                if (html.contains("<html", ignoreCase = true) || html.contains("<body", ignoreCase = true)) {
                    _webStudioState.value = WebStudioUiState.Ready(
                        title = buildConversationTitle(clean),
                        html = html,
                        isCustom = true
                    )
                } else {
                    _webStudioState.value = WebStudioUiState.Error(
                        message = "Received incomplete website markup. Please try again.",
                        fallbackHtml = fallbackHtml
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Website generation timed out", e)
                _webStudioState.value = WebStudioUiState.Error(
                    message = "Website generation timed out. Please try again.",
                    fallbackHtml = fallbackHtml
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Website generation failed", e)
                _webStudioState.value = WebStudioUiState.Error(
                    message = e.localizedMessage ?: "Unable to generate website right now.",
                    fallbackHtml = fallbackHtml
                )
            }
        }
    }

    fun resetToDefaultWebsite() {
        webJob?.cancel()
        webJob = null
        _webStudioState.value = WebStudioUiState.Ready(
            title = LeoWebsiteDefaults.DEFAULT_TITLE,
            html = LeoWebsiteDefaults.DEFAULT_LEO_WEBSITE_HTML,
            isCustom = false
        )
    }

    fun attachImage(uri: Uri) {
        viewModelScope.launch {
            _isAttachingImage.value = true
            val previous = _pendingAttachmentPath.value
            val savedPath = repository.attachments.saveResizedImage(uri)
            if (savedPath != null) {
                if (previous != null) repository.attachments.deleteAttachment(previous)
                _pendingAttachmentPath.value = savedPath
                refreshStorageBytes()
            } else {
                _snackbarMessage.value = "Could not attach image. Try another photo."
            }
            _isAttachingImage.value = false
        }
    }

    fun removePendingAttachment() {
        val path = _pendingAttachmentPath.value ?: return
        _pendingAttachmentPath.value = null
        viewModelScope.launch {
            repository.attachments.deleteAttachment(path)
            refreshStorageBytes()
        }
    }

    fun startNewChat() {
        generationJob?.cancel()
        generationJob = null
        _generationState.value = GenerationUiState.Idle
        _lastStreamedText.value = ""
        _activeConversationId.value = null
        _draftVaultEnabled.value = preferences.value.defaultVaultEnabled
    }

    fun selectConversation(conversationId: Long) {
        if (_activeConversationId.value == conversationId) return
        generationJob?.cancel()
        generationJob = null
        _generationState.value = GenerationUiState.Idle
        _lastStreamedText.value = ""
        _activeConversationId.value = conversationId
    }

    fun toggleVaultContext() {
        val convId = _activeConversationId.value
        if (convId == null) {
            _draftVaultEnabled.value = !_draftVaultEnabled.value
        } else {
            val current = activeConversation.value?.useVaultContext ?: _draftVaultEnabled.value
            viewModelScope.launch {
                repository.setConversationVaultContext(convId, !current)
            }
        }
    }

    fun sendMessage(rawText: String) {
        val prompt = rawText.trim()
        val attachmentPath = _pendingAttachmentPath.value
        if (prompt.isEmpty() && attachmentPath == null) return
        if (_generationState.value is GenerationUiState.Loading ||
            _generationState.value is GenerationUiState.Streaming
        ) {
            return
        }

        _pendingAttachmentPath.value = null
        val displayPrompt = prompt.ifEmpty { "Analyze this photo" }

        generationJob = viewModelScope.launch {
            var convId = _activeConversationId.value
            val useVault = if (convId == null) {
                _draftVaultEnabled.value
            } else {
                activeConversation.value?.useVaultContext ?: true
            }

            if (convId == null) {
                val title = buildConversationTitle(displayPrompt)
                convId = repository.createConversation(title = title, useVaultContext = useVault)
                _activeConversationId.value = convId
            }

            val historyBeforeSend = repository.getMessagesOnce(convId)
            repository.addMessage(
                conversationId = convId,
                role = "user",
                content = displayPrompt,
                attachmentPath = attachmentPath
            )
            refreshStorageBytes()

            executeStreamingReply(
                conversationId = convId,
                historyBeforeSend = historyBeforeSend,
                prompt = displayPrompt,
                attachmentPath = attachmentPath,
                useVaultContext = useVault
            )
        }
    }

    fun retryLastFailed() {
        val err = _generationState.value as? GenerationUiState.Error ?: return
        val convId = _activeConversationId.value ?: return
        generationJob = viewModelScope.launch {
            val history = repository.getMessagesOnce(convId)
            val withoutLastUser = if (history.lastOrNull()?.role == "user") {
                history.dropLast(1)
            } else {
                history
            }
            val useVault = activeConversation.value?.useVaultContext ?: _draftVaultEnabled.value
            executeStreamingReply(
                conversationId = convId,
                historyBeforeSend = withoutLastUser,
                prompt = err.lastPrompt,
                attachmentPath = err.lastAttachmentPath,
                useVaultContext = useVault
            )
        }
    }

    fun dismissError() {
        if (_generationState.value is GenerationUiState.Error) {
            _generationState.value = GenerationUiState.Idle
        }
    }

    fun stopGenerating() {
        val partial = _lastStreamedText.value.trim()
        val convId = _activeConversationId.value
        generationJob?.cancel()
        generationJob = null
        _lastStreamedText.value = ""
        _generationState.value = GenerationUiState.Idle
        if (partial.isNotEmpty() && convId != null) {
            viewModelScope.launch {
                repository.addMessage(conversationId = convId, role = "model", content = partial)
            }
        }
    }

    private suspend fun executeStreamingReply(
        conversationId: Long,
        historyBeforeSend: List<MessageEntity>,
        prompt: String,
        attachmentPath: String?,
        useVaultContext: Boolean
    ) {
        _generationState.value = GenerationUiState.Loading
        _lastStreamedText.value = ""
        try {
            val prefs = preferences.value
            val vaultNotes = if (useVaultContext) repository.getActiveMemoriesOnce() else emptyList()
            val bitmap = attachmentPath?.let { repository.attachments.loadBitmap(it) }

            val reply = aiRepository.streamReply(
                historyMessages = historyBeforeSend,
                userPrompt = prompt,
                attachedBitmap = bitmap,
                userName = prefs.userName,
                persona = prefs.persona,
                language = prefs.responseLanguage,
                vaultMemories = vaultNotes,
                useVaultContext = useVaultContext,
                onPartialText = { partial ->
                    _lastStreamedText.value = partial
                    _generationState.value = GenerationUiState.Streaming(partial)
                }
            )
            bitmap?.recycle()

            if (reply.isNotBlank()) {
                repository.addMessage(
                    conversationId = conversationId,
                    role = "model",
                    content = reply.trim()
                )
                _lastStreamedText.value = ""
                _generationState.value = GenerationUiState.Idle
            } else {
                _generationState.value = GenerationUiState.Error(
                    message = "Leo returned an empty response. Please try again.",
                    lastPrompt = prompt,
                    lastAttachmentPath = attachmentPath
                )
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Leo AI request timed out after fallback", e)
            _generationState.value = GenerationUiState.Error(
                message = "Response timed out. Check your connection and try again.",
                lastPrompt = prompt,
                lastAttachmentPath = attachmentPath
            )
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Leo AI streaming failed", e)
            _generationState.value = GenerationUiState.Error(
                message = e.localizedMessage ?: "Unable to reach Leo AI right now.",
                lastPrompt = prompt,
                lastAttachmentPath = attachmentPath
            )
        }
    }

    fun togglePin(conversation: ConversationEntity) {
        viewModelScope.launch {
            repository.setConversationPinned(conversation.id, !conversation.isPinned)
        }
    }

    fun renameConversation(id: Long, newTitle: String) {
        viewModelScope.launch {
            repository.renameConversation(id, newTitle)
        }
    }

    fun deleteConversation(id: Long) {
        viewModelScope.launch {
            if (_activeConversationId.value == id) {
                startNewChat()
            }
            repository.deleteConversation(id)
            refreshStorageBytes()
            _snackbarMessage.value = "Conversation deleted"
        }
    }

    fun deleteMessage(message: MessageEntity) {
        viewModelScope.launch {
            repository.deleteMessage(message)
            refreshStorageBytes()
        }
    }

    fun saveMemory(
        id: Long = 0L,
        title: String,
        content: String,
        category: MemoryCategory,
        isActive: Boolean = true
    ) {
        val cleanTitle = title.trim()
        val cleanContent = content.trim()
        if (cleanTitle.isEmpty() || cleanContent.isEmpty()) return
        viewModelScope.launch {
            repository.saveMemory(
                MemoryNoteEntity(
                    id = id,
                    title = cleanTitle,
                    content = cleanContent,
                    category = category.name,
                    isActive = isActive
                )
            )
            _snackbarMessage.value = if (id == 0L) "Saved to Memory" else "Memory updated"
        }
    }

    fun saveExcerptToVault(excerpt: String) {
        val clean = excerpt.trim().replace(Regex("\\s+"), " ")
        if (clean.isEmpty()) return
        val title = clean.split(" ").take(5).joinToString(" ").take(36)
        saveMemory(
            title = title,
            content = excerpt.trim().take(600),
            category = MemoryCategory.FACT,
            isActive = true
        )
    }

    fun toggleMemoryActive(note: MemoryNoteEntity) {
        viewModelScope.launch {
            repository.setMemoryActive(note.id, !note.isActive)
        }
    }

    fun deleteMemory(id: Long) {
        viewModelScope.launch {
            repository.deleteMemory(id)
            _snackbarMessage.value = "Memory removed"
        }
    }

    fun updateUserName(name: String) {
        viewModelScope.launch { repository.preferences.setUserName(name) }
    }

    fun updatePersona(persona: LeoPersona) {
        viewModelScope.launch { repository.preferences.setPersona(persona) }
    }

    fun updateThemeMode(mode: ThemeMode) {
        viewModelScope.launch { repository.preferences.setThemeMode(mode) }
    }

    fun updateDefaultVaultEnabled(enabled: Boolean) {
        viewModelScope.launch { repository.preferences.setDefaultVaultEnabled(enabled) }
    }

    fun updateResponseLanguage(language: String) {
        viewModelScope.launch { repository.preferences.setResponseLanguage(language) }
    }

    fun exportAllData(onReady: (String) -> Unit) {
        viewModelScope.launch {
            val json = repository.exportLocalDataJson()
            onReady(json)
        }
    }

    fun purgeAllLocalData() {
        viewModelScope.launch {
            generationJob?.cancel()
            generationJob = null
            liveJob?.cancel()
            liveJob = null
            videoJob?.cancel()
            videoJob = null
            webJob?.cancel()
            webJob = null
            _generationState.value = GenerationUiState.Idle
            _videoStudioState.value = VideoStudioUiState.Idle
            resetToDefaultWebsite()
            _lastStreamedText.value = ""
            _pendingAttachmentPath.value = null
            _activeConversationId.value = null
            repository.purgeAllLocalData()
            repository.preferences.clearAll()
            refreshStorageBytes()
            _snackbarMessage.value = "All data cleared"
        }
    }

    private fun buildConversationTitle(prompt: String): String {
        val cleaned = prompt.replace(Regex("\\s+"), " ").trim()
        return if (cleaned.length <= 42) cleaned else cleaned.take(39).trimEnd() + "…"
    }

    class Factory(
        private val repository: LeoRepository,
        private val aiRepository: LeoAiRepository
    ) : ViewModelProvider.Factory {
        @Suppress("UNCHECKED_CAST")
        override fun <T : ViewModel> create(modelClass: Class<T>): T {
            return LeoViewModel(repository, aiRepository) as T
        }
    }
}
