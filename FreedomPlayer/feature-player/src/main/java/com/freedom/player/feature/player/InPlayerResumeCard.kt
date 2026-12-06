package com.freedom.player.feature.player

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.freedom.player.core.data.WatchState

/**
 * Data holder for a video candidate awaiting resume confirmation.
 */
data class ResumeCandidate(
    val path: String,
    val title: String,
    val watchState: WatchState,
    val mediaId: Long = -1L,
    val dateModifiedMs: Long = 0L,
    val exitOnCancel: Boolean = false
)

/**
 * Context-aware M3 resume prompt overlaid inside the player (Next/Previous/Auto-Play Next,
 * landscape sidepanel, Split Portrait State 2) or over the miniplayer/browser.
 *
 * Scopes its 45% dim scrim to the video window when [videoWindowWidth] or [videoWindowHeight]
 * is provided so sidepanels and portrait queue drawers remain uncovered.
 */
@Composable
fun InPlayerResumeCard(
    title: String,
    @Suppress("UNUSED_PARAMETER") watchState: WatchState,
    onCancel: () -> Unit,
    onStartOver: (useByDefault: Boolean) -> Unit,
    onResume: (useByDefault: Boolean) -> Unit,
    modifier: Modifier = Modifier,
    videoWindowTop: Dp = 0.dp,
    videoWindowHeight: Dp? = null,
    videoWindowWidth: Dp? = null
) {
    val isCompact = videoWindowHeight != null || videoWindowWidth != null

    val scrimModifier = when {
        videoWindowWidth != null && videoWindowHeight != null ->
            modifier
                .offset(y = videoWindowTop)
                .width(videoWindowWidth)
                .height(videoWindowHeight)
        videoWindowHeight != null ->
            modifier
                .offset(y = videoWindowTop)
                .fillMaxWidth()
                .height(videoWindowHeight)
        videoWindowWidth != null ->
            modifier
                .width(videoWindowWidth)
                .fillMaxHeight()
        else ->
            modifier.fillMaxSize()
    }

    Box(
        modifier = scrimModifier
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null,
                onClick = onCancel
            ),
        contentAlignment = Alignment.Center
    ) {
        SmartResumeCard(
            title = title,
            onStartOver = onStartOver,
            onResume = onResume,
            compact = isCompact,
            modifier = Modifier
                .testTag("smart_resume_card")
                .padding(horizontal = if (isCompact) 12.dp else 16.dp)
                .widthIn(max = if (isCompact) 280.dp else 340.dp)
                .fillMaxWidth()
        )
    }
}
