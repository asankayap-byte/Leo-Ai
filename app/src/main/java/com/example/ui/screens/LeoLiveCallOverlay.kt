package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.CallEnd
import androidx.compose.material.icons.outlined.ClosedCaption
import androidx.compose.material.icons.outlined.ClosedCaptionOff
import androidx.compose.material.icons.outlined.Mic
import androidx.compose.material.icons.outlined.MicOff
import androidx.compose.material.icons.outlined.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalInspectionMode
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import coil.compose.AsyncImage
import com.example.R
import com.example.ui.LiveCallPhase
import com.example.ui.theme.LocalLeoColors
import kotlinx.coroutines.delay
import java.util.Locale
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun LeoLiveCallOverlay(
    phase: LiveCallPhase,
    audioLevel: Float,
    partialUserSpeech: String,
    userTranscript: String,
    leoTranscript: String,
    errorMessage: String?,
    hasMicPermission: Boolean,
    onRequestMicPermission: () -> Unit,
    onToggleMute: () -> Unit,
    onTapOrb: () -> Unit,
    onInterruptSpeaking: () -> Unit,
    onEndCall: () -> Unit,
    modifier: Modifier = Modifier
) {
    val leoColors = LocalLeoColors.current
    var showCaptions by rememberSaveable { mutableStateOf(true) }
    var elapsedSeconds by remember { mutableIntStateOf(0) }

    LaunchedEffect(Unit) {
        while (true) {
            delay(1_000L)
            elapsedSeconds++
        }
    }

    val timerText = remember(elapsedSeconds) {
        String.format(Locale.US, "%02d:%02d", elapsedSeconds / 60, elapsedSeconds % 60)
    }

    val statusLabel = when {
        !hasMicPermission -> "Microphone needed"
        phase == LiveCallPhase.LISTENING -> "Listening…"
        phase == LiveCallPhase.THINKING -> "Thinking…"
        phase == LiveCallPhase.SPEAKING -> "Speaking…"
        else -> "Mic muted"
    }

    Surface(
        color = MaterialTheme.colorScheme.background,
        modifier = modifier.fillMaxSize()
    ) {
        Box(modifier = Modifier.fillMaxSize()) {
            // Subtle ambient top wash
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(340.dp)
                    .background(
                        Brush.verticalGradient(
                            listOf(
                                leoColors.accentSapphire.copy(alpha = 0.08f),
                                leoColors.accentIris.copy(alpha = 0.04f),
                                Color.Transparent
                            )
                        )
                    )
            )

            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(horizontal = 24.dp, vertical = 20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.SpaceBetween
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            modifier = Modifier
                                .size(10.dp)
                                .clip(CircleShape)
                                .background(
                                    if (phase == LiveCallPhase.MUTED) MaterialTheme.colorScheme.outline
                                    else leoColors.liveActiveGreen
                                )
                        )
                        Text(
                            text = "Leo Live",
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                    }
                    Surface(
                        color = MaterialTheme.colorScheme.surfaceContainer,
                        shape = RoundedCornerShape(50),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                    ) {
                        Text(
                            text = timerText,
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                        )
                    }
                }

                // Luminous Animated Orb
                Column(
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.spacedBy(24.dp),
                    modifier = Modifier.weight(1f),
                ) {
                    Spacer(Modifier.weight(1f))

                    LiveCallOrb(
                        phase = phase,
                        audioLevel = audioLevel,
                        onClick = onTapOrb
                    )

                    Surface(
                        color = when (phase) {
                            LiveCallPhase.LISTENING -> leoColors.liveActiveContainer
                            LiveCallPhase.THINKING -> MaterialTheme.colorScheme.secondaryContainer
                            LiveCallPhase.SPEAKING -> MaterialTheme.colorScheme.primaryContainer
                            LiveCallPhase.MUTED -> MaterialTheme.colorScheme.surfaceContainerHigh
                        },
                        shape = RoundedCornerShape(50)
                    ) {
                        Text(
                            text = statusLabel,
                            style = MaterialTheme.typography.labelLarge,
                            color = when (phase) {
                                LiveCallPhase.LISTENING -> leoColors.onLiveActiveContainer
                                LiveCallPhase.THINKING -> MaterialTheme.colorScheme.onSecondaryContainer
                                LiveCallPhase.SPEAKING -> MaterialTheme.colorScheme.onPrimaryContainer
                                LiveCallPhase.MUTED -> MaterialTheme.colorScheme.onSurfaceVariant
                            },
                            modifier = Modifier.padding(horizontal = 16.dp, vertical = 7.dp)
                        )
                    }

                    if (!hasMicPermission) {
                        Button(
                            onClick = onRequestMicPermission,
                            shape = RoundedCornerShape(50),
                            modifier = Modifier.testTag("grant_mic_live_button")
                        ) {
                            Text("Enable Microphone")
                        }
                    }

                    AnimatedVisibility(
                        visible = showCaptions && (partialUserSpeech.isNotBlank() ||
                            userTranscript.isNotBlank() || leoTranscript.isNotBlank() || !errorMessage.isNullOrBlank()),
                        enter = fadeIn(),
                        exit = fadeOut()
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 420.dp)
                                .padding(horizontal = 8.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (!errorMessage.isNullOrBlank()) {
                                Text(
                                    text = errorMessage,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.error,
                                    textAlign = TextAlign.Center
                                )
                            }
                            val shownUser = partialUserSpeech.ifBlank { userTranscript }
                            if (shownUser.isNotBlank()) {
                                Text(
                                    text = "“$shownUser”",
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    textAlign = TextAlign.Center,
                                    maxLines = 2,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                            if (leoTranscript.isNotBlank()) {
                                Text(
                                    text = leoTranscript,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onBackground,
                                    textAlign = TextAlign.Center,
                                    maxLines = 4,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }

                    Spacer(Modifier.weight(1f))
                }

                // Bottom Glass Call Dock
                Surface(
                    color = MaterialTheme.colorScheme.surfaceContainer,
                    shape = RoundedCornerShape(36.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                    tonalElevation = 2.dp
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 16.dp, vertical = 12.dp),
                        horizontalArrangement = Arrangement.spacedBy(18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Captions Toggle
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(
                                    if (showCaptions) MaterialTheme.colorScheme.primaryContainer
                                    else MaterialTheme.colorScheme.surfaceContainerHigh
                                )
                                .clickable { showCaptions = !showCaptions }
                                .testTag("live_captions_toggle"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = if (showCaptions) Icons.Outlined.ClosedCaption else Icons.Outlined.ClosedCaptionOff,
                                contentDescription = "Toggle captions",
                                tint = if (showCaptions) MaterialTheme.colorScheme.primary
                                else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }

                        // Mute / Speak Toggle
                        Box(
                            modifier = Modifier
                                .size(58.dp)
                                .clip(CircleShape)
                                .background(
                                    when {
                                        phase == LiveCallPhase.SPEAKING -> MaterialTheme.colorScheme.tertiaryContainer
                                        phase == LiveCallPhase.MUTED -> MaterialTheme.colorScheme.surfaceContainerHighest
                                        else -> MaterialTheme.colorScheme.primary
                                    }
                                )
                                .clickable {
                                    if (phase == LiveCallPhase.SPEAKING) onInterruptSpeaking()
                                    else onToggleMute()
                                }
                                .testTag("live_mic_toggle"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = when {
                                    phase == LiveCallPhase.SPEAKING -> Icons.Outlined.Stop
                                    phase == LiveCallPhase.MUTED -> Icons.Outlined.MicOff
                                    else -> Icons.Outlined.Mic
                                },
                                contentDescription = if (phase == LiveCallPhase.SPEAKING) "Interrupt Leo" else "Toggle microphone",
                                tint = when {
                                    phase == LiveCallPhase.SPEAKING -> MaterialTheme.colorScheme.onTertiaryContainer
                                    phase == LiveCallPhase.MUTED -> MaterialTheme.colorScheme.onSurfaceVariant
                                    else -> MaterialTheme.colorScheme.onPrimary
                                }
                            )
                        }

                        // End Call
                        Box(
                            modifier = Modifier
                                .size(54.dp)
                                .clip(CircleShape)
                                .background(leoColors.liveEndRed)
                                .clickable(onClick = onEndCall)
                                .testTag("live_end_call_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.CallEnd,
                                contentDescription = "End live call",
                                tint = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun LiveCallOrb(
    phase: LiveCallPhase,
    audioLevel: Float,
    onClick: () -> Unit
) {
    val leoColors = LocalLeoColors.current
    val transition = rememberInfiniteTransition(label = "orb_anim")
    val spin by transition.animateFloat(
        initialValue = 0f,
        targetValue = 360f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = if (phase == LiveCallPhase.THINKING) 2600 else 6500,
                easing = LinearEasing
            )
        ),
        label = "orb_spin"
    )
    val breathe by transition.animateFloat(
        initialValue = 0.92f,
        targetValue = 1.08f,
        animationSpec = infiniteRepeatable(
            animation = tween(
                durationMillis = when (phase) {
                    LiveCallPhase.SPEAKING -> 700
                    LiveCallPhase.THINKING -> 900
                    LiveCallPhase.LISTENING -> 1400
                    LiveCallPhase.MUTED -> 2600
                }
            ),
            repeatMode = RepeatMode.Reverse
        ),
        label = "orb_breathe"
    )
    val smoothAudio by animateFloatAsState(
        targetValue = if (phase == LiveCallPhase.LISTENING) audioLevel else 0f,
        animationSpec = tween(120),
        label = "smooth_audio"
    )
    val previewPainter = if (LocalInspectionMode.current) {
        painterResource(R.drawable.img_leo_logo)
    } else {
        null
    }

    Box(
        modifier = Modifier
            .size(260.dp)
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .testTag("live_orb"),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val center = Offset(size.width / 2f, size.height / 2f)
            val baseRadius = size.minDimension * 0.34f
            val scale = breathe + (smoothAudio * 0.24f)
            val rad = Math.toRadians(spin.toDouble())

            val ox = (cos(rad) * 18f).toFloat()
            val oy = (sin(rad) * 18f).toFloat()

            // Outer ambient halo
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        leoColors.accentSapphire.copy(alpha = if (phase == LiveCallPhase.MUTED) 0.08f else 0.24f),
                        leoColors.accentIris.copy(alpha = if (phase == LiveCallPhase.MUTED) 0.04f else 0.14f),
                        leoColors.accentAmber.copy(alpha = 0.04f),
                        Color.Transparent
                    ),
                    center = center,
                    radius = size.minDimension * 0.50f * scale
                ),
                radius = size.minDimension * 0.50f * scale,
                center = center
            )

            // Secondary offset flowing bloom
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        leoColors.accentAmber.copy(alpha = if (phase == LiveCallPhase.SPEAKING) 0.30f else 0.16f),
                        Color.Transparent
                    ),
                    center = Offset(center.x + ox, center.y + oy),
                    radius = baseRadius * 1.35f * scale
                ),
                radius = baseRadius * 1.35f * scale,
                center = Offset(center.x + ox, center.y + oy)
            )

            // Luminous orbital ring
            drawCircle(
                brush = Brush.sweepGradient(
                    colors = listOf(
                        leoColors.accentSapphire,
                        leoColors.accentIris,
                        leoColors.accentAmber,
                        leoColors.accentSapphire
                    ),
                    center = center
                ),
                radius = baseRadius * 1.08f * scale,
                center = center,
                style = Stroke(width = if (phase == LiveCallPhase.SPEAKING) 8f else 5f)
            )

            // Crisp inner white glow backing for custom Leo logo
            drawCircle(
                color = Color.White,
                radius = baseRadius * 0.94f,
                center = center
            )
        }

        AsyncImage(
            model = R.drawable.img_leo_logo,
            contentDescription = "Leo AI live orb",
            placeholder = previewPainter,
            error = previewPainter,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(124.dp)
                .clip(CircleShape)
        )
    }
}
