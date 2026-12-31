package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Language
import androidx.compose.material.icons.outlined.MovieCreation
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.ui.VideoStudioUiState
import com.example.ui.WebStudioUiState

enum class StudioMode {
    WEB,
    VIDEO
}

@Composable
fun StudioHubScreen(
    selectedMode: StudioMode,
    onSelectMode: (StudioMode) -> Unit,
    webStudioState: WebStudioUiState,
    videoStudioState: VideoStudioUiState,
    onGenerateWebsite: (description: String, style: String, language: String) -> Unit,
    onResetDefaultWebsite: () -> Unit,
    onGenerateVideoPlan: (idea: String, style: String, aspectRatio: String, durationSeconds: Int) -> Unit,
    onResetVideoPlan: () -> Unit,
    onSendToChat: (String) -> Unit,
    onNotify: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        // Clean Segmented Pill Switcher
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .widthIn(max = 520.dp)
                .padding(horizontal = 20.dp, vertical = 10.dp)
        ) {
            Surface(
                color = MaterialTheme.colorScheme.surfaceContainerHigh,
                shape = RoundedCornerShape(50),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    StudioTogglePill(
                        label = "Website",
                        icon = Icons.Outlined.Language,
                        selected = selectedMode == StudioMode.WEB,
                        onClick = { onSelectMode(StudioMode.WEB) },
                        testTag = "studio_tab_web",
                        modifier = Modifier.weight(1f)
                    )
                    StudioTogglePill(
                        label = "Video",
                        icon = Icons.Outlined.MovieCreation,
                        selected = selectedMode == StudioMode.VIDEO,
                        onClick = { onSelectMode(StudioMode.VIDEO) },
                        testTag = "studio_tab_video",
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        }

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (selectedMode) {
                StudioMode.WEB -> WebStudioScreen(
                    uiState = webStudioState,
                    onGenerateWebsite = onGenerateWebsite,
                    onResetDefault = onResetDefaultWebsite,
                    onNotify = onNotify
                )

                StudioMode.VIDEO -> VideoStudioScreen(
                    uiState = videoStudioState,
                    onGeneratePlan = onGenerateVideoPlan,
                    onReset = onResetVideoPlan,
                    onSendToChat = onSendToChat,
                    onNotify = onNotify
                )
            }
        }
    }
}

@Composable
private fun StudioTogglePill(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    testTag: String,
    modifier: Modifier = Modifier
) {
    Surface(
        color = if (selected) MaterialTheme.colorScheme.background else MaterialTheme.colorScheme.surfaceContainerHigh,
        shape = RoundedCornerShape(50),
        shadowElevation = if (selected) 2.dp else 0.dp,
        modifier = modifier
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick)
            .testTag(testTag)
    ) {
        Row(
            modifier = Modifier.padding(vertical = 10.dp, horizontal = 12.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge.copy(
                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
                ),
                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(start = 6.dp)
            )
        }
    }
}
