package com.example.ui.screens

import android.text.format.DateUtils
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.outlined.AddComment
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.ErrorOutline
import androidx.compose.material.icons.outlined.GraphicEq
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MovieCreation
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.rounded.PushPin
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.data.local.ConversationEntity
import com.example.data.local.MessageEntity
import com.example.ui.GenerationUiState
import com.example.ui.components.MarkdownText
import com.example.ui.components.rememberLeoSpeechController
import com.example.ui.theme.LocalLeoColors
import java.io.File
import java.util.Calendar

private data class StarterPrompt(val title: String, val prompt: String)

private val STARTER_PROMPTS = listOf(
    StarterPrompt("Plan my day", "Help me organize a calm, focused schedule for today with realistic breaks."),
    StarterPrompt("Draft a message", "Help me write a polite, concise message declining a meeting without burning bridges."),
    StarterPrompt("Brainstorm ideas", "Give me 5 fresh creative ideas for a short viral video about morning routines."),
    StarterPrompt("Explain clearly", "Explain quantum computing in simple everyday analogies.")
)

@Suppress("DEPRECATION")
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    conversations: List<ConversationEntity>,
    activeConversation: ConversationEntity?,
    messages: List<MessageEntity>,
    generationState: GenerationUiState,
    userName: String,
    pendingAttachmentPath: String?,
    isAttachingImage: Boolean,
    isDictating: Boolean,
    partialDictation: String,
    audioLevel: Float,
    onStartDictation: () -> Unit,
    onStopDictation: () -> Unit,
    onOpenLiveCall: () -> Unit,
    onOpenVideoStudio: () -> Unit,
    onOpenWebStudio: () -> Unit,
    onSendMessage: (String) -> Unit,
    onStopGenerating: () -> Unit,
    onRetry: () -> Unit,
    onDismissError: () -> Unit,
    onNewChat: () -> Unit,
    onSelectConversation: (Long) -> Unit,
    onTogglePin: (ConversationEntity) -> Unit,
    onRenameConversation: (Long, String) -> Unit,
    onDeleteConversation: (Long) -> Unit,
    onDeleteMessage: (MessageEntity) -> Unit,
    onSaveToVault: (String) -> Unit,
    onAttachImageUri: (android.net.Uri) -> Unit,
    onRemovePendingAttachment: () -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    var inputText by rememberSaveable { mutableStateOf("") }
    var showHistorySheet by rememberSaveable { mutableStateOf(false) }
    var renamingConversation by remember { mutableStateOf<ConversationEntity?>(null) }

    val listState = rememberLazyListState()
    val clipboard = LocalClipboardManager.current
    val speech = rememberLeoSpeechController()
    val copiedLabel = stringResource(R.string.chat_copied)

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri != null) {
            onAttachImageUri(uri)
        }
    }

    val isGenerating = generationState is GenerationUiState.Loading ||
        generationState is GenerationUiState.Streaming

    LaunchedEffect(messages.size, (generationState as? GenerationUiState.Streaming)?.text?.length) {
        val totalItems = messages.size + if (generationState !is GenerationUiState.Idle) 1 else 0
        if (totalItems > 0) {
            listState.animateScrollToItem(totalItems - 1)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
    ) {
        ChatTopBar(
            title = activeConversation?.title,
            onOpenHistory = { showHistorySheet = true },
            onOpenLiveCall = {
                speech.stop()
                onOpenLiveCall()
            },
            onNewChat = {
                speech.stop()
                onNewChat()
            }
        )

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            if (messages.isEmpty() && generationState is GenerationUiState.Idle) {
                EmptyChatWelcome(
                    userName = userName,
                    onStartVoice = onStartDictation,
                    onOpenLiveCall = onOpenLiveCall,
                    onOpenVideoStudio = onOpenVideoStudio,
                    onOpenWebStudio = onOpenWebStudio,
                    onPickPrompt = { prompt -> onSendMessage(prompt) },
                    modifier = Modifier.fillMaxSize()
                )
            } else {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 760.dp)
                        .align(Alignment.TopCenter),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    items(messages, key = { it.id }) { msg ->
                        if (msg.role == "user") {
                            UserMessageBubble(
                                message = msg,
                                onCopy = {
                                    clipboard.setText(AnnotatedString(msg.content))
                                    onNotify(copiedLabel)
                                },
                                onDelete = { onDeleteMessage(msg) }
                            )
                        } else {
                            LeoMessageBubble(
                                content = msg.content,
                                messageId = msg.id,
                                isSpeaking = speech.activeMessageId == msg.id,
                                onCopy = {
                                    clipboard.setText(AnnotatedString(msg.content))
                                    onNotify(copiedLabel)
                                },
                                onToggleSpeak = { speech.toggleSpeak(msg.id, msg.content) },
                                onSaveToVault = { onSaveToVault(msg.content) },
                                onDelete = {
                                    if (speech.activeMessageId == msg.id) speech.stop()
                                    onDeleteMessage(msg)
                                }
                            )
                        }
                    }

                    when (generationState) {
                        is GenerationUiState.Loading -> {
                            item(key = "leo_loading") { LeoThinkingIndicator() }
                        }
                        is GenerationUiState.Streaming -> {
                            item(key = "leo_streaming") {
                                LeoStreamingBubble(
                                    text = generationState.text,
                                    onCopyCode = { onNotify(copiedLabel) }
                                )
                            }
                        }
                        is GenerationUiState.Error -> {
                            item(key = "leo_error") {
                                LeoErrorCard(
                                    message = generationState.message,
                                    onRetry = onRetry,
                                    onDismiss = onDismissError
                                )
                            }
                        }
                        GenerationUiState.Idle -> Unit
                    }
                }
            }
        }

        ChatComposer(
            text = if (isDictating && partialDictation.isNotBlank()) partialDictation else inputText,
            onTextChange = { inputText = it },
            pendingAttachmentPath = pendingAttachmentPath,
            isAttachingImage = isAttachingImage,
            isGenerating = isGenerating,
            isDictating = isDictating,
            audioLevel = audioLevel,
            onAttachClick = {
                photoPickerLauncher.launch(
                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                )
            },
            onRemoveAttachment = onRemovePendingAttachment,
            onVoiceClick = {
                if (isDictating) onStopDictation() else onStartDictation()
            },
            onLiveCallClick = {
                speech.stop()
                onOpenLiveCall()
            },
            onSend = {
                val text = inputText
                inputText = ""
                onSendMessage(text)
            },
            onStop = onStopGenerating
        )
    }

    if (showHistorySheet) {
        ConversationHistorySheet(
            conversations = conversations,
            activeId = activeConversation?.id,
            onDismiss = { showHistorySheet = false },
            onSelect = { id ->
                speech.stop()
                onSelectConversation(id)
                showHistorySheet = false
            },
            onNewChat = {
                speech.stop()
                onNewChat()
                showHistorySheet = false
            },
            onTogglePin = onTogglePin,
            onRename = { conv -> renamingConversation = conv },
            onDelete = onDeleteConversation
        )
    }

    renamingConversation?.let { conv ->
        RenameConversationDialog(
            initialTitle = conv.title,
            onDismiss = { renamingConversation = null },
            onConfirm = { newTitle ->
                onRenameConversation(conv.id, newTitle)
                renamingConversation = null
            }
        )
    }
}

@Composable
private fun ChatTopBar(
    title: String?,
    onOpenHistory: () -> Unit,
    onOpenLiveCall: () -> Unit,
    onNewChat: () -> Unit
) {
    val leoColors = LocalLeoColors.current
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_leo_logo)
    } else {
        null
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onOpenHistory,
                    modifier = Modifier.testTag("history_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.History,
                        contentDescription = stringResource(R.string.cd_chat_history),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }

                Row(
                    modifier = Modifier
                        .weight(1f)
                        .padding(horizontal = 4.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(Color.White)
                    ) {
                        AsyncImage(
                            model = R.drawable.img_leo_logo,
                            contentDescription = stringResource(R.string.cd_leo_avatar),
                            placeholder = previewPainter,
                            error = previewPainter,
                            contentScale = ContentScale.Crop,
                            modifier = Modifier.fillMaxSize()
                        )
                    }
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = title ?: "Leo AI",
                        style = if (title == null) MaterialTheme.typography.titleLarge else MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                IconButton(
                    onClick = onOpenLiveCall,
                    modifier = Modifier.testTag("topbar_live_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.GraphicEq,
                        contentDescription = stringResource(R.string.cd_live_call),
                        tint = leoColors.accentSapphire
                    )
                }
                IconButton(
                    onClick = onNewChat,
                    modifier = Modifier.testTag("new_chat_button")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.AddComment,
                        contentDescription = stringResource(R.string.cd_new_chat),
                        tint = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
            HorizontalDivider(color = leoColors.subtleDivider, thickness = 1.dp)
        }
    }
}

@Composable
private fun EmptyChatWelcome(
    userName: String,
    onStartVoice: () -> Unit,
    onOpenLiveCall: () -> Unit,
    onOpenVideoStudio: () -> Unit,
    onOpenWebStudio: () -> Unit,
    onPickPrompt: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val leoColors = LocalLeoColors.current
    val greeting = remember(userName) {
        val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
        val timeGreeting = when (hour) {
            in 5..11 -> "Good morning"
            in 12..17 -> "Good afternoon"
            else -> "Good evening"
        }
        if (userName.isNotBlank()) "$timeGreeting, $userName" else timeGreeting
    }
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_leo_logo)
    } else {
        null
    }

    val transition = rememberInfiniteTransition(label = "logo_halo")
    val haloAlpha by transition.animateFloat(
        initialValue = 0.25f,
        targetValue = 0.55f,
        animationSpec = infiniteRepeatable(tween(2200), RepeatMode.Reverse),
        label = "halo_alpha"
    )

    Column(
        modifier = modifier
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.Center
    ) {
        // Custom Leo Logo with luminous halo on clean white
        Box(
            modifier = Modifier.size(134.dp),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(134.dp)
                    .clip(CircleShape)
                    .background(
                        Brush.radialGradient(
                            listOf(
                                leoColors.accentSapphire.copy(alpha = haloAlpha * 0.45f),
                                leoColors.accentIris.copy(alpha = haloAlpha * 0.30f),
                                leoColors.accentAmber.copy(alpha = haloAlpha * 0.25f),
                                Color.Transparent
                            )
                        )
                    )
            )
            Surface(
                color = Color.White,
                shape = CircleShape,
                shadowElevation = 6.dp,
                border = BorderStroke(
                    width = 1.5.dp,
                    brush = Brush.linearGradient(
                        listOf(
                            leoColors.accentSapphire.copy(alpha = 0.55f),
                            leoColors.accentIris.copy(alpha = 0.45f),
                            leoColors.accentAmber.copy(alpha = 0.55f)
                        )
                    )
                ),
                modifier = Modifier.size(102.dp)
            ) {
                AsyncImage(
                    model = R.drawable.img_leo_logo,
                    contentDescription = stringResource(R.string.cd_leo_avatar),
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
        }

        Spacer(Modifier.height(16.dp))

        Text(
            text = greeting,
            style = MaterialTheme.typography.headlineMedium,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = stringResource(R.string.chat_empty_subtitle),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center,
            modifier = Modifier.widthIn(max = 310.dp)
        )

        Spacer(Modifier.height(22.dp))

        // Direct Interactive Feature Cards on Main Screen: Voice, Leo Live, Video, Website
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionTile(
                    icon = Icons.Outlined.Mic,
                    label = "Voice",
                    sublabel = "Speak now",
                    accent = leoColors.accentSapphire,
                    onClick = onStartVoice,
                    testTag = "quick_voice_button",
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    icon = Icons.Outlined.GraphicEq,
                    label = "Leo Live",
                    sublabel = "Live call",
                    accent = leoColors.accentIris,
                    onClick = onOpenLiveCall,
                    testTag = "quick_live_button",
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionTile(
                    icon = Icons.Outlined.MovieCreation,
                    label = "Video",
                    sublabel = "Studio",
                    accent = leoColors.accentAmber,
                    onClick = onOpenVideoStudio,
                    testTag = "quick_video_button",
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    icon = Icons.Outlined.Language,
                    label = "Website",
                    sublabel = "Web Studio",
                    accent = leoColors.accentSapphire,
                    onClick = onOpenWebStudio,
                    testTag = "quick_web_button",
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(Modifier.height(20.dp))

        // Starter Prompt Grid
        Column(
            modifier = Modifier.widthIn(max = 520.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            STARTER_PROMPTS.chunked(2).forEach { pair ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    pair.forEach { starter ->
                        Surface(
                            color = MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(18.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(18.dp))
                                .clickable { onPickPrompt(starter.prompt) }
                                .testTag("starter_${starter.title.lowercase().replace(' ', '_')}")
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = starter.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = starter.prompt,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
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
private fun QuickActionTile(
    icon: ImageVector,
    label: String,
    sublabel: String,
    accent: Color,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = accent.copy(alpha = 0.08f),
        shape = RoundedCornerShape(20.dp),
        border = BorderStroke(1.dp, accent.copy(alpha = 0.28f)),
        modifier = modifier
            .clip(RoundedCornerShape(20.dp))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(vertical = 14.dp, horizontal = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .background(accent.copy(alpha = 0.16f)),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = label,
                    tint = accent,
                    modifier = Modifier.size(21.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(fontWeight = FontWeight.SemiBold),
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = sublabel,
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun UserMessageBubble(
    message: MessageEntity,
    onCopy: () -> Unit,
    onDelete: () -> Unit
) {
    val leoColors = LocalLeoColors.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = Alignment.End
    ) {
        if (!message.attachmentPath.isNullOrBlank()) {
            AsyncImage(
                model = File(message.attachmentPath),
                contentDescription = "Attached photo",
                contentScale = ContentScale.Crop,
                modifier = Modifier
                    .padding(bottom = 6.dp)
                    .widthIn(max = 220.dp)
                    .aspectRatio(4f / 3f)
                    .clip(RoundedCornerShape(16.dp))
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(16.dp))
            )
        }
        Surface(
            color = leoColors.userBubbleBackground,
            shape = RoundedCornerShape(20.dp, 20.dp, 6.dp, 20.dp),
            modifier = Modifier.widthIn(max = 310.dp)
        ) {
            Text(
                text = message.content,
                style = MaterialTheme.typography.bodyLarge,
                color = leoColors.userBubbleText,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp)
            )
        }
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.End
        ) {
            IconButton(onClick = onCopy) {
                Icon(
                    imageVector = Icons.Outlined.ContentCopy,
                    contentDescription = stringResource(R.string.cd_copy_text),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.size(16.dp)
                )
            }
            IconButton(onClick = onDelete) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_delete_message),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                    modifier = Modifier.size(16.dp)
                )
            }
        }
    }
}

@Composable
private fun LeoMessageBubble(
    content: String,
    messageId: Long,
    isSpeaking: Boolean,
    onCopy: () -> Unit,
    onToggleSpeak: () -> Unit,
    onSaveToVault: () -> Unit,
    onDelete: () -> Unit
) {
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_leo_logo)
    } else {
        null
    }

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(1.dp, MaterialTheme.colorScheme.outlineVariant, CircleShape)
            ) {
                AsyncImage(
                    model = R.drawable.img_leo_logo,
                    contentDescription = null,
                    placeholder = previewPainter,
                    error = previewPainter,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Text(
                text = "Leo",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(6.dp, 20.dp, 20.dp, 20.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            MarkdownText(
                markdown = content,
                modifier = Modifier.padding(16.dp),
                onCodeCopied = onCopy
            )
        }

        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onCopy, modifier = Modifier.testTag("copy_msg_$messageId")) {
                Icon(
                    imageVector = Icons.Outlined.ContentCopy,
                    contentDescription = stringResource(R.string.cd_copy_text),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(onClick = onToggleSpeak, modifier = Modifier.testTag("speak_msg_$messageId")) {
                Icon(
                    imageVector = if (isSpeaking) Icons.Outlined.VolumeOff else Icons.Outlined.VolumeUp,
                    contentDescription = stringResource(
                        if (isSpeaking) R.string.cd_stop_speaking else R.string.cd_speak_text
                    ),
                    tint = if (isSpeaking) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(onClick = onSaveToVault, modifier = Modifier.testTag("save_vault_msg_$messageId")) {
                Icon(
                    imageVector = Icons.Outlined.BookmarkAdd,
                    contentDescription = stringResource(R.string.cd_save_to_vault),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
            IconButton(onClick = onDelete, modifier = Modifier.testTag("delete_msg_$messageId")) {
                Icon(
                    imageVector = Icons.Outlined.DeleteOutline,
                    contentDescription = stringResource(R.string.cd_delete_message),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(18.dp)
                )
            }
        }
    }
}

@Composable
private fun LeoThinkingIndicator() {
    val leoColors = LocalLeoColors.current
    val transition = rememberInfiniteTransition(label = "leo_think")
    val phase by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(1100, easing = LinearEasing)),
        label = "think_phase"
    )
    Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        modifier = Modifier.padding(vertical = 8.dp)
    ) {
        listOf(leoColors.accentSapphire, leoColors.accentIris, leoColors.accentAmber).forEachIndexed { idx, color ->
            val offset = ((phase + idx * 0.33f) % 1f)
            val scale = if (offset < 0.5f) 0.5f + offset else 1.5f - offset
            Box(
                modifier = Modifier
                    .size((8 + 4 * scale).dp)
                    .clip(CircleShape)
                    .background(color)
            )
        }
        Spacer(Modifier.width(4.dp))
        Text(
            text = stringResource(R.string.chat_thinking),
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun LeoStreamingBubble(
    text: String,
    onCopyCode: () -> Unit
) {
    val leoColors = LocalLeoColors.current
    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(26.dp)
                    .clip(CircleShape)
                    .background(Color.White)
                    .border(1.5.dp, leoColors.brandGradient, CircleShape)
            ) {
                AsyncImage(
                    model = R.drawable.img_leo_logo,
                    contentDescription = null,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier.fillMaxSize()
                )
            }
            Text(
                text = "Leo",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(6.dp, 20.dp, 20.dp, 20.dp),
            border = BorderStroke(1.2.dp, leoColors.brandGradient),
            modifier = Modifier.fillMaxWidth()
        ) {
            MarkdownText(
                markdown = text,
                modifier = Modifier.padding(16.dp),
                onCodeCopied = onCopyCode
            )
        }
    }
}

@Composable
private fun LeoErrorCard(
    message: String,
    onRetry: () -> Unit,
    onDismiss: () -> Unit
) {
    Surface(
        color = MaterialTheme.colorScheme.errorContainer,
        shape = RoundedCornerShape(16.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Icon(
                    imageVector = Icons.Outlined.ErrorOutline,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.error
                )
                Text(
                    text = message,
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    modifier = Modifier.weight(1f)
                )
            }
            Row(
                horizontalArrangement = Arrangement.End,
                modifier = Modifier.fillMaxWidth()
            ) {
                TextButton(onClick = onDismiss) {
                    Text("Dismiss", color = MaterialTheme.colorScheme.onErrorContainer)
                }
                Spacer(Modifier.width(4.dp))
                Button(
                    onClick = onRetry,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.error,
                        contentColor = MaterialTheme.colorScheme.onError
                    ),
                    modifier = Modifier.testTag("retry_button")
                ) {
                    Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text(stringResource(R.string.chat_retry))
                }
            }
        }
    }
}

@Composable
private fun ChatComposer(
    text: String,
    onTextChange: (String) -> Unit,
    pendingAttachmentPath: String?,
    isAttachingImage: Boolean,
    isGenerating: Boolean,
    isDictating: Boolean,
    audioLevel: Float,
    onAttachClick: () -> Unit,
    onRemoveAttachment: () -> Unit,
    onVoiceClick: () -> Unit,
    onLiveCallClick: () -> Unit,
    onSend: () -> Unit,
    onStop: () -> Unit
) {
    val leoColors = LocalLeoColors.current
    val canSend = (text.isNotBlank() || pendingAttachmentPath != null) && !isAttachingImage && !isDictating
    val borderBrush = if (isDictating || isGenerating) {
        leoColors.brandGradient
    } else {
        Brush.linearGradient(
            listOf(
                MaterialTheme.colorScheme.outlineVariant,
                MaterialTheme.colorScheme.outlineVariant
            )
        )
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 760.dp)
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            AnimatedVisibility(visible = isDictating, enter = fadeIn(), exit = fadeOut()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    listOf(0.5f, 0.9f, 1.0f, 0.7f, 0.45f).forEach { factor ->
                        val barH = (8f + (audioLevel * 18f * factor)).dp
                        Box(
                            modifier = Modifier
                                .width(4.dp)
                                .height(barH)
                                .clip(CircleShape)
                                .background(leoColors.accentSapphire)
                        )
                    }
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "Listening… tap mic to stop",
                        style = MaterialTheme.typography.labelSmall,
                        color = leoColors.accentSapphire
                    )
                }
            }

            AnimatedVisibility(
                visible = pendingAttachmentPath != null || isAttachingImage,
                enter = fadeIn(),
                exit = fadeOut()
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                    modifier = Modifier.padding(horizontal = 6.dp)
                ) {
                    if (isAttachingImage) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(22.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = "Preparing photo…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else if (pendingAttachmentPath != null) {
                        Box {
                            AsyncImage(
                                model = File(pendingAttachmentPath),
                                contentDescription = "Pending photo attachment",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .size(64.dp)
                                    .clip(RoundedCornerShape(12.dp))
                                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.5f), RoundedCornerShape(12.dp))
                            )
                            IconButton(
                                onClick = onRemoveAttachment,
                                modifier = Modifier
                                    .align(Alignment.TopEnd)
                                    .testTag("remove_attachment_button")
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(22.dp)
                                        .clip(CircleShape)
                                        .background(MaterialTheme.colorScheme.surfaceContainerHighest),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.Close,
                                        contentDescription = stringResource(R.string.cd_remove_image),
                                        tint = MaterialTheme.colorScheme.onSurface,
                                        modifier = Modifier.size(14.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }

            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(30.dp),
                border = BorderStroke(if (isDictating || isGenerating) 1.5.dp else 1.dp, borderBrush),
                shadowElevation = 2.dp,
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 4.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
                    verticalAlignment = Alignment.Bottom
                ) {
                    IconButton(
                        onClick = onAttachClick,
                        enabled = !isGenerating && !isAttachingImage,
                        modifier = Modifier.testTag("attach_image_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Image,
                            contentDescription = stringResource(R.string.cd_attach_image),
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    OutlinedTextField(
                        value = text,
                        onValueChange = onTextChange,
                        placeholder = {
                            Text(
                                text = stringResource(R.string.chat_placeholder),
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.78f)
                            )
                        },
                        maxLines = 5,
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            color = MaterialTheme.colorScheme.onSurface
                        ),
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Send
                        ),
                        keyboardActions = KeyboardActions(
                            onSend = { if (canSend && !isGenerating) onSend() }
                        ),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = Color.Transparent,
                            unfocusedBorderColor = Color.Transparent,
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            cursorColor = MaterialTheme.colorScheme.primary
                        ),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("chat_input")
                    )

                    // Mic dictation button
                    IconButton(
                        onClick = onVoiceClick,
                        enabled = !isGenerating,
                        modifier = Modifier.testTag("voice_input_button")
                    ) {
                        Icon(
                            imageVector = Icons.Outlined.Mic,
                            contentDescription = stringResource(R.string.cd_voice_input),
                            tint = if (isDictating) leoColors.accentSapphire else MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    if (isGenerating) {
                        IconButton(onClick = onStop, modifier = Modifier.testTag("stop_button")) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.errorContainer),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.Stop,
                                    contentDescription = stringResource(R.string.cd_stop_generating),
                                    tint = MaterialTheme.colorScheme.error,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    } else if (canSend) {
                        IconButton(onClick = onSend, modifier = Modifier.testTag("send_button")) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(leoColors.brandGradient),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Filled.Send,
                                    contentDescription = stringResource(R.string.cd_send_message),
                                    tint = Color.White,
                                    modifier = Modifier.size(18.dp)
                                )
                            }
                        }
                    } else {
                        IconButton(
                            onClick = onLiveCallClick,
                            modifier = Modifier.testTag("composer_live_button")
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(36.dp)
                                    .clip(CircleShape)
                                    .background(leoColors.accentSapphire.copy(alpha = 0.14f)),
                                contentAlignment = Alignment.Center
                            ) {
                                Icon(
                                    imageVector = Icons.Outlined.GraphicEq,
                                    contentDescription = stringResource(R.string.cd_live_call),
                                    tint = leoColors.accentSapphire,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ConversationHistorySheet(
    conversations: List<ConversationEntity>,
    activeId: Long?,
    onDismiss: () -> Unit,
    onSelect: (Long) -> Unit,
    onNewChat: () -> Unit,
    onTogglePin: (ConversationEntity) -> Unit,
    onRename: (ConversationEntity) -> Unit,
    onDelete: (Long) -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    var query by rememberSaveable { mutableStateOf("") }
    val filtered by remember(conversations, query) {
        derivedStateOf {
            if (query.isBlank()) conversations
            else conversations.filter { it.title.contains(query.trim(), ignoreCase = true) }
        }
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 20.dp)
                .padding(bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = stringResource(R.string.chat_history_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                Button(onClick = onNewChat, modifier = Modifier.testTag("sheet_new_chat_button")) {
                    Icon(Icons.Outlined.AddComment, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("New")
                }
            }

            OutlinedTextField(
                value = query,
                onValueChange = { query = it },
                placeholder = { Text(stringResource(R.string.chat_history_search)) },
                leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("history_search_input")
            )

            if (filtered.isEmpty()) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 36.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = if (query.isBlank()) stringResource(R.string.chat_history_empty)
                        else "No matching conversations",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.height(340.dp)
                ) {
                    items(filtered, key = { it.id }) { conv ->
                        val isActive = conv.id == activeId
                        Surface(
                            color = if (isActive) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.55f)
                            else MaterialTheme.colorScheme.surfaceContainer,
                            shape = RoundedCornerShape(14.dp),
                            border = BorderStroke(
                                1.dp,
                                if (isActive) MaterialTheme.colorScheme.primary.copy(alpha = 0.55f)
                                else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .clickable { onSelect(conv.id) }
                                .testTag("history_item_${conv.id}")
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(start = 14.dp, top = 8.dp, bottom = 8.dp, end = 4.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = conv.title,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = DateUtils.getRelativeTimeSpanString(conv.updatedAt).toString(),
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                }
                                IconButton(onClick = { onTogglePin(conv) }) {
                                    Icon(
                                        imageVector = if (conv.isPinned) Icons.Rounded.PushPin else Icons.Outlined.PushPin,
                                        contentDescription = stringResource(
                                            if (conv.isPinned) R.string.cd_unpin_chat else R.string.cd_pin_chat
                                        ),
                                        tint = if (conv.isPinned) MaterialTheme.colorScheme.primary
                                        else MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(onClick = { onRename(conv) }) {
                                    Icon(
                                        imageVector = Icons.Outlined.Edit,
                                        contentDescription = stringResource(R.string.cd_rename_chat),
                                        tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                                IconButton(onClick = { onDelete(conv.id) }) {
                                    Icon(
                                        imageVector = Icons.Outlined.DeleteOutline,
                                        contentDescription = stringResource(R.string.cd_delete_chat),
                                        tint = MaterialTheme.colorScheme.error.copy(alpha = 0.85f),
                                        modifier = Modifier.size(18.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun RenameConversationDialog(
    initialTitle: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var title by rememberSaveable { mutableStateOf(initialTitle) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Rename Conversation") },
        text = {
            OutlinedTextField(
                value = title,
                onValueChange = { title = it },
                singleLine = true,
                label = { Text("Title") },
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            Button(onClick = { onConfirm(title) }, enabled = title.isNotBlank()) {
                Text("Save")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
