package com.example.ui.screens

import android.content.Intent
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChatBubbleOutline
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.MovieCreation
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material.icons.outlined.VolumeOff
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.data.ai.VideoProductionPlan
import com.example.ui.VideoStudioUiState
import com.example.ui.components.rememberLeoSpeechController
import com.example.ui.theme.LocalLeoColors
import kotlinx.coroutines.delay

private val VIDEO_STYLES = listOf("Cinematic", "Short Reel", "Product Ad", "Documentary", "Explainer")
private val VIDEO_RATIOS = listOf("9:16", "16:9", "1:1")
private val VIDEO_DURATIONS = listOf(15, 30, 60, 90)
private val VIDEO_IDEAS = listOf(
    "A golden-hour coffee ritual filmed in a quiet Tokyo apartment",
    "Launch teaser for a sleek minimalist titanium smartwatch",
    "60-second explainer on how deep work boosts creativity"
)

@Suppress("DEPRECATION")
@Composable
fun VideoStudioScreen(
    uiState: VideoStudioUiState,
    onGeneratePlan: (idea: String, style: String, aspectRatio: String, durationSeconds: Int) -> Unit,
    onReset: () -> Unit,
    onSendToChat: (String) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val clipboard = LocalClipboardManager.current
    val speech = rememberLeoSpeechController()
    val leoColors = LocalLeoColors.current

    var idea by rememberSaveable { mutableStateOf("") }
    var selectedStyle by rememberSaveable { mutableStateOf("Cinematic") }
    var selectedRatio by rememberSaveable { mutableStateOf("9:16") }
    var selectedDuration by rememberSaveable { mutableIntStateOf(30) }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 16.dp)
            .widthIn(max = 760.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)
    ) {
        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Icon(
                        imageVector = Icons.Outlined.MovieCreation,
                        contentDescription = null,
                        tint = leoColors.accentSapphire
                    )
                    Text(
                        text = "Video Studio",
                        style = MaterialTheme.typography.headlineMedium,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                }
                Text(
                    text = "Plan scripts, storyboards, camera motion, and voiceover.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (uiState is VideoStudioUiState.Success) {
                IconButton(
                    onClick = {
                        speech.stop()
                        onReset()
                    },
                    modifier = Modifier.testTag("video_studio_reset")
                ) {
                    Icon(
                        imageVector = Icons.Outlined.Refresh,
                        contentDescription = "New video project",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Concept Input Card
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(22.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                OutlinedTextField(
                    value = idea,
                    onValueChange = { idea = it },
                    label = { Text("Video concept") },
                    placeholder = { Text("Describe the story, mood, or product…") },
                    minLines = 3,
                    maxLines = 5,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("video_idea_input")
                )

                // Quick ideas
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VIDEO_IDEAS.forEach { sample ->
                        Surface(
                            color = MaterialTheme.colorScheme.background,
                            shape = RoundedCornerShape(50),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .clip(RoundedCornerShape(50))
                                .clickable { idea = sample }
                        ) {
                            Text(
                                text = sample.take(32) + "…",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp)
                            )
                        }
                    }
                }

                // Style chips
                Text(
                    text = "Style",
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    VIDEO_STYLES.forEach { style ->
                        FilterChip(
                            selected = selectedStyle == style,
                            onClick = { selectedStyle = style },
                            label = { Text(style) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer
                            )
                        )
                    }
                }

                // Aspect ratio & Duration
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Text(
                            text = "Format",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            VIDEO_RATIOS.forEach { ratio ->
                                FilterChip(
                                    selected = selectedRatio == ratio,
                                    onClick = { selectedRatio = ratio },
                                    label = { Text(ratio) }
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Length",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    VIDEO_DURATIONS.forEach { sec ->
                        FilterChip(
                            selected = selectedDuration == sec,
                            onClick = { selectedDuration = sec },
                            label = { Text("${sec}s") }
                        )
                    }
                }

                Button(
                    onClick = {
                        speech.stop()
                        onGeneratePlan(idea, selectedStyle, selectedRatio, selectedDuration)
                    },
                    enabled = idea.isNotBlank() && uiState !is VideoStudioUiState.Loading,
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp)
                        .testTag("generate_video_plan_button")
                ) {
                    if (uiState is VideoStudioUiState.Loading) {
                        CircularProgressIndicator(
                            modifier = Modifier.size(18.dp),
                            strokeWidth = 2.dp,
                            color = MaterialTheme.colorScheme.onPrimary
                        )
                        Spacer(Modifier.width(10.dp))
                        Text("Directing storyboard…")
                    } else {
                        Icon(
                            imageVector = Icons.Outlined.AutoAwesome,
                            contentDescription = null,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(Modifier.width(8.dp))
                        Text("Generate Script & Storyboard")
                    }
                }
            }
        }

        // Result Section
        when (uiState) {
            is VideoStudioUiState.Idle -> Unit
            is VideoStudioUiState.Loading -> {
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Column(
                        modifier = Modifier.padding(24.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        CircularProgressIndicator(color = leoColors.accentSapphire)
                        Text(
                            text = "Crafting scenes, camera cues, and voiceover…",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
            is VideoStudioUiState.Error -> {
                Surface(
                    color = MaterialTheme.colorScheme.errorContainer,
                    shape = RoundedCornerShape(16.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = uiState.message,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onErrorContainer,
                        modifier = Modifier.padding(16.dp)
                    )
                }
            }
            is VideoStudioUiState.Success -> {
                val plan = uiState.plan
                VideoPlanResultView(
                    plan = plan,
                    isSpeakingVo = speech.isSpeaking,
                    onToggleVoiceover = {
                        if (speech.isSpeaking) speech.stop()
                        else speech.speakWithCallback(plan.toVoiceoverScript(), "leo_vo") {}
                    },
                    onCopyScript = {
                        clipboard.setText(AnnotatedString(plan.toFormattedScript()))
                        onNotify("Production script copied")
                    },
                    onCopyPrompt = {
                        clipboard.setText(AnnotatedString(plan.directorPrompt))
                        onNotify("Director prompt copied")
                    },
                    onShare = {
                        val sendIntent = Intent(Intent.ACTION_SEND).apply {
                            type = "text/plain"
                            putExtra(Intent.EXTRA_SUBJECT, plan.title)
                            putExtra(Intent.EXTRA_TEXT, plan.toFormattedScript())
                        }
                        context.startActivity(Intent.createChooser(sendIntent, "Share video plan"))
                    },
                    onContinueInChat = {
                        speech.stop()
                        onSendToChat("Help me refine this video production plan:\n\n${plan.toFormattedScript()}")
                    }
                )
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun VideoPlanResultView(
    plan: VideoProductionPlan,
    isSpeakingVo: Boolean,
    onToggleVoiceover: () -> Unit,
    onCopyScript: () -> Unit,
    onCopyPrompt: () -> Unit,
    onShare: () -> Unit,
    onContinueInChat: () -> Unit
) {
    val leoColors = LocalLeoColors.current
    var currentSceneIdx by rememberSaveable(plan.title) { mutableIntStateOf(0) }
    var isPlaying by rememberSaveable(plan.title) { mutableStateOf(false) }
    var progress by rememberSaveable(plan.title) { mutableFloatStateOf(0f) }

    val safeIndex = currentSceneIdx.coerceIn(0, (plan.scenes.size - 1).coerceAtLeast(0))
    val activeScene = plan.scenes.getOrNull(safeIndex)

    LaunchedEffect(isPlaying, safeIndex, plan.title) {
        if (!isPlaying || activeScene == null) return@LaunchedEffect
        val totalMs = (activeScene.durationSeconds.coerceIn(2, 12) * 1000L)
        val steps = 40
        val stepDelay = totalMs / steps
        for (i in 1..steps) {
            delay(stepDelay)
            progress = i.toFloat() / steps.toFloat()
        }
        if (safeIndex + 1 < plan.scenes.size) {
            currentSceneIdx = safeIndex + 1
            progress = 0f
        } else {
            isPlaying = false
            progress = 1f
        }
    }

    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
        // Title & Hook
        Surface(
            color = MaterialTheme.colorScheme.surfaceContainer,
            shape = RoundedCornerShape(20.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(18.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "${plan.style.uppercase()} · ${plan.aspectRatio} · ${plan.totalDurationSeconds}S",
                        style = MaterialTheme.typography.labelSmall,
                        color = leoColors.accentSapphire
                    )
                }
                Text(
                    text = plan.title,
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )
                if (plan.hook.isNotBlank()) {
                    Text(
                        text = "Hook: “${plan.hook}”",
                        style = MaterialTheme.typography.bodyMedium.copy(fontWeight = FontWeight.Medium),
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
                if (plan.musicMood.isNotBlank()) {
                    Text(
                        text = "Soundtrack: ${plan.musicMood}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }

        // Interactive Storyboard Preview Player
        if (activeScene != null) {
            Surface(
                shape = RoundedCornerShape(22.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                color = MaterialTheme.colorScheme.background,
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(
                                when (plan.aspectRatio) {
                                    "1:1" -> 1.25f
                                    "9:16" -> 1.15f
                                    else -> 16f / 9f
                                }
                            )
                            .clip(RoundedCornerShape(16.dp))
                            .background(
                                Brush.linearGradient(
                                    listOf(
                                        leoColors.accentSapphire.copy(alpha = 0.85f),
                                        leoColors.accentIris.copy(alpha = 0.85f),
                                        leoColors.accentAmber.copy(alpha = 0.80f)
                                    )
                                )
                            )
                            .padding(18.dp)
                    ) {
                        AnimatedContent(
                            targetState = activeScene,
                            transitionSpec = { fadeIn(tween(300)) togetherWith fadeOut(tween(250)) },
                            label = "scene_transition",
                            modifier = Modifier.fillMaxSize()
                        ) { scene ->
                            Column(
                                modifier = Modifier.fillMaxSize(),
                                verticalArrangement = Arrangement.SpaceBetween
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Surface(
                                        color = Color.Black.copy(alpha = 0.35f),
                                        shape = RoundedCornerShape(50)
                                    ) {
                                        Text(
                                            text = "SCENE ${scene.sceneNumber} / ${plan.scenes.size} · ${scene.durationSeconds}s",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                                        )
                                    }
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(4.dp)
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.Videocam,
                                            contentDescription = null,
                                            tint = Color.White,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Text(
                                            text = scene.cameraMovement.take(22),
                                            style = MaterialTheme.typography.labelSmall,
                                            color = Color.White
                                        )
                                    }
                                }

                                Text(
                                    text = scene.visualDirection,
                                    style = MaterialTheme.typography.titleMedium,
                                    color = Color.White
                                )

                                Surface(
                                    color = Color.Black.copy(alpha = 0.38f),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(
                                        text = "VO: “${scene.voiceoverLine}”",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = Color.White,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                                    )
                                }
                            }
                        }
                    }

                    LinearProgressIndicator(
                        progress = { progress },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(4.dp)
                            .clip(CircleShape),
                        color = leoColors.accentSapphire,
                        trackColor = MaterialTheme.colorScheme.surfaceContainerHigh
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            IconButton(
                                onClick = {
                                    if (safeIndex > 0) {
                                        currentSceneIdx = safeIndex - 1
                                        progress = 0f
                                    }
                                },
                                enabled = safeIndex > 0
                            ) {
                                Icon(Icons.Outlined.SkipPrevious, contentDescription = "Previous scene")
                            }
                            IconButton(
                                onClick = {
                                    if (!isPlaying && safeIndex == plan.scenes.lastIndex && progress >= 1f) {
                                        currentSceneIdx = 0
                                        progress = 0f
                                    }
                                    isPlaying = !isPlaying
                                },
                                modifier = Modifier.testTag("storyboard_play_button")
                            ) {
                                Icon(
                                    imageVector = if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                    contentDescription = if (isPlaying) "Pause storyboard" else "Play storyboard",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                            IconButton(
                                onClick = {
                                    if (safeIndex + 1 < plan.scenes.size) {
                                        currentSceneIdx = safeIndex + 1
                                        progress = 0f
                                    }
                                },
                                enabled = safeIndex + 1 < plan.scenes.size
                            ) {
                                Icon(Icons.Outlined.SkipNext, contentDescription = "Next scene")
                            }
                        }

                        OutlinedButton(
                            onClick = onToggleVoiceover,
                            shape = RoundedCornerShape(50)
                        ) {
                            Icon(
                                imageVector = if (isSpeakingVo) Icons.Outlined.VolumeOff else Icons.Outlined.VolumeUp,
                                contentDescription = null,
                                modifier = Modifier.size(16.dp)
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (isSpeakingVo) "Stop VO" else "Play VO")
                        }
                    }
                }
            }
        }

        // Director Prompt Card
        if (plan.directorPrompt.isNotBlank()) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainer,
                shape = RoundedCornerShape(18.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "DIRECTOR PROMPT",
                            style = MaterialTheme.typography.labelSmall,
                            color = leoColors.accentIris
                        )
                        IconButton(onClick = onCopyPrompt) {
                            Icon(
                                imageVector = Icons.Outlined.ContentCopy,
                                contentDescription = "Copy director prompt",
                                modifier = Modifier.size(18.dp)
                            )
                        }
                    }
                    Text(
                        text = plan.directorPrompt,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                }
            }
        }

        // Scene List
        Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = "SCENE BREAKDOWN",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            plan.scenes.forEachIndexed { idx, scene ->
                Surface(
                    color = if (idx == safeIndex) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f)
                    else MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(16.dp),
                    border = BorderStroke(
                        1.dp,
                        if (idx == safeIndex) MaterialTheme.colorScheme.primary.copy(alpha = 0.5f)
                        else MaterialTheme.colorScheme.outlineVariant
                    ),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .clickable {
                            currentSceneIdx = idx
                            progress = 0f
                        }
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Text(
                            text = "Scene ${scene.sceneNumber} · ${scene.durationSeconds}s · ${scene.cameraMovement}",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Text(
                            text = scene.visualDirection,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        Text(
                            text = "VO: “${scene.voiceoverLine}”",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        if (scene.audioCue.isNotBlank()) {
                            Text(
                                text = "Audio: ${scene.audioCue}",
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }
        }

        // Action Buttons
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            OutlinedButton(
                onClick = onCopyScript,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Icon(Icons.Outlined.ContentCopy, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Copy Script")
            }
            OutlinedButton(
                onClick = onShare,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.weight(1f).height(48.dp)
            ) {
                Icon(Icons.Outlined.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Share")
            }
        }

        Button(
            onClick = onContinueInChat,
            shape = RoundedCornerShape(14.dp),
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("video_send_to_chat_button")
        ) {
            Icon(Icons.Outlined.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
            Spacer(Modifier.width(8.dp))
            Text("Refine with Leo in Chat")
        }
    }
}
