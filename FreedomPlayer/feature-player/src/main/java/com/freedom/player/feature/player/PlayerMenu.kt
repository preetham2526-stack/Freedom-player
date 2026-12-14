package com.freedom.player.feature.player

import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import com.freedom.player.core.ui.components.touchTarget
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freedom.player.core.data.AppSettings
import com.freedom.player.core.data.Bookmark
import com.freedom.player.core.network.fcast.*
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.components.*


/**
 * Hierarchical Navigation Pages for the in-panel Zero-Popups Playback Menu.
 */
enum class PlaybackMenuPage(val title: String) {
    ROOT("Playback Menu"),

    // Category 1: Playback
    CAT_PLAYBACK("Playback"),
    SPEED("Playback Speed"),
    REPEAT("Repeat Mode"),
    SLEEP_TIMER("Sleep Timer"),

    // Category 2: Video & Display
    CAT_VIDEO_DISPLAY("Video & Display"),
    ASPECT("Aspect Ratio"),
    VIDEO_ADJUST("Video Equalizer & Filters"),
    INTERFACE_ICONS("Interface Icons & Layout"),
    DECODER("Decoder"),
    YOUTUBE_QUALITY("Video Quality"),
    VIDEO_ROTATION("Video Rotation & Flip"),

    // Category 3: Audio & Subtitles
    CAT_AUDIO_SUBTITLES("Audio & Subtitles"),
    AUDIO_TRACKS("Audio Tracks & Sync"),
    AUDIO_EQUALIZER("Audio Equalizer"),
    SUBTITLES("Subtitles & Alignment"),
    SUBTITLES_ONLINE("Online Subtitles"),
    SUBTITLES_CUSTOMIZATION("Subtitle Customization"),

    // Category 4: Tools & More
    CAT_TOOLS_MORE("Tools & More"),
    CAST("Cast to TV"),
    FCAST_RECEIVER("FCast Receiver"),
    BOOKMARKS("Bookmarks & Chapters"),
    ADD_BOOKMARK("Add Bookmark"),
    MEDIA_INFO("Media Information")
}


/**
 * World-Class Zero-Popups Sliding Playback Menu & Video Suite.
 * - Landscape: Right-side sliding panel (width ~340dp, safe insets padded).
 * - Portrait: Action bottom sheet (width 100%, max height ~75%).
 */
@OptIn(ExperimentalAnimationApi::class)
@Composable
fun PlaybackMenuSheet(
    state: PlayerState,
    isPortrait: Boolean,
    fcastController: FCastController? = null,
    onDisconnectCast: (() -> Unit)? = null,
    appSettings: AppSettings,
    onUpdateSettings: (AppSettings) -> Unit,
    onOpenSettings: (openStudio: Boolean) -> Unit = {},
    onAddBookmark: ((String, Long) -> Unit)? = null,
    onDeleteBookmark: ((String) -> Unit)? = null,
    onUpdateBookmark: ((String, Long, String) -> Unit)? = null,
    latchedBars: PaddingValues = PaddingValues(),
    panelWidth: Dp? = null,
    visibilityScope: AnimatedVisibilityScope? = null,
    onDismiss: () -> Unit
) {
    val colors = LocalFreedomColors.current
    val layoutDirection = androidx.compose.ui.platform.LocalLayoutDirection.current
    var pageHistory by remember(state.activeMenuPage) { mutableStateOf(listOf(state.activeMenuPage)) }
    val currentPage = pageHistory.lastOrNull() ?: PlaybackMenuPage.ROOT

    fun navigateTo(page: PlaybackMenuPage) {
        pageHistory = pageHistory + page
    }

    fun navigateBack() {
        if (pageHistory.size > 1) {
            pageHistory = pageHistory.dropLast(1)
        } else if (pageHistory.firstOrNull() != PlaybackMenuPage.ROOT) {
            // Return to main categories if launched directly into sub-page
            pageHistory = listOf(PlaybackMenuPage.ROOT)
        } else {
            onDismiss()
        }
    }

    // Intercept hardware Back: pops page history stack first; dismisses when at ROOT
    BackHandler(enabled = state.threeDotMenuOpen) {
        navigateBack()
    }

    // Translucent obsidian frosted glass (~75% opacity) with crisp hairline border
    val panelBackground = Color(0xFF0D111A).copy(alpha = 0.75f)
    val panelBorder = Color.White.copy(alpha = 0.15f)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(
                interactionSource = remember { MutableInteractionSource() },
                indication = null
            ) { onDismiss() }
    ) {
        if (isPortrait) {
            // Portrait Bottom Sheet
            val portraitSlideModifier = if (visibilityScope != null) {
                with(visibilityScope) {
                    Modifier.animateEnterExit(
                        enter = slideInVertically(
                            initialOffsetY = { it },
                            animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
                        ),
                        exit = slideOutVertically(
                            targetOffsetY = { it },
                            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                        )
                    )
                }
            } else {
                Modifier
            }

            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .then(portraitSlideModifier)
                    .fillMaxWidth()
                    .fillMaxHeight(0.75f)
                    .windowInsetsPadding(WindowInsets.navigationBars.only(WindowInsetsSides.Bottom))
                    .clip(RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                    .background(panelBackground, RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                    .border(1.dp, panelBorder, RoundedCornerShape(topStart = 20.dp, topEnd = 20.dp))
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
                    .padding(bottom = 12.dp)
            ) {
                // Top drag pill
                Box(
                    modifier = Modifier
                        .align(Alignment.CenterHorizontally)
                        .padding(top = 10.dp, bottom = 4.dp)
                        .size(width = 38.dp, height = 4.dp)
                        .background(Color.White.copy(alpha = 0.30f), RoundedCornerShape(2.dp))
                )

                // Header
                MenuSheetHeader(
                    currentPage = currentPage,
                    onBack = { navigateBack() },
                    onClose = onDismiss,
                    accentColor = colors.accent,
                    isPortrait = true
                )

                // Content
                Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
                    PageContent(
                        currentPage = currentPage,
                        onNavigate = { navigateTo(it) },
                        state = state,
                        isPortrait = isPortrait,
                        fcastController = fcastController,
                        onDisconnectCast = onDisconnectCast,
                        appSettings = appSettings,
                        onUpdateSettings = onUpdateSettings,
                        onOpenSettings = onOpenSettings,
                        onAddBookmark = onAddBookmark,
                        onDeleteBookmark = onDeleteBookmark,
                        onUpdateBookmark = onUpdateBookmark,
                        onDismiss = onDismiss
                    )
                }
            }
        } else {
            // Landscape Right-Side Slide Sheet extending top-to-bottom edge-to-edge without rounded corners
            val landscapeSlideModifier = if (visibilityScope != null) {
                with(visibilityScope) {
                    Modifier.animateEnterExit(
                        enter = slideInHorizontally(
                            initialOffsetX = { it },
                            animationSpec = tween(durationMillis = 280, easing = FastOutSlowInEasing)
                        ),
                        exit = slideOutHorizontally(
                            targetOffsetX = { it },
                            animationSpec = tween(durationMillis = 220, easing = FastOutSlowInEasing)
                        )
                    )
                }
            } else {
                Modifier
            }

            val endNavPadding = latchedBars.calculateEndPadding(layoutDirection)
            val widthModifier = if (panelWidth != null) Modifier.width(panelWidth) else Modifier.widthIn(max = 340.dp).fillMaxWidth(0.40f)
            Column(
                modifier = Modifier
                    .align(Alignment.CenterEnd)
                    .then(landscapeSlideModifier)
                    .fillMaxHeight()
                    .then(widthModifier)
                    .background(panelBackground)
                    .border(1.dp, panelBorder)
                    .clickable(interactionSource = remember { MutableInteractionSource() }, indication = null) {}
            ) {
                // Header (with top safe status bar and cutout inset padding avoiding going under status bar)
                MenuSheetHeader(
                    currentPage = currentPage,
                    onBack = { navigateBack() },
                    onClose = onDismiss,
                    accentColor = colors.accent,
                    isPortrait = false,
                    topPadding = minOf(latchedBars.calculateTopPadding(), 14.dp),
                    endNavPadding = endNavPadding
                )

                // Content
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .padding(bottom = 8.dp)
                ) {
                    PageContent(
                        currentPage = currentPage,
                        onNavigate = { navigateTo(it) },
                        state = state,
                        isPortrait = isPortrait,
                        fcastController = fcastController,
                        onDisconnectCast = onDisconnectCast,
                        appSettings = appSettings,
                        onUpdateSettings = onUpdateSettings,
                        onOpenSettings = onOpenSettings,
                        onAddBookmark = onAddBookmark,
                        onDeleteBookmark = onDeleteBookmark,
                        onUpdateBookmark = onUpdateBookmark,
                        onDismiss = onDismiss
                    )
                }
            }
        }
    }
}


/**
 * Standardized Top Header with Back Button, Title, and Close Button.
 */
@Composable
private fun MenuSheetHeader(
    currentPage: PlaybackMenuPage,
    onBack: () -> Unit,
    onClose: () -> Unit,
    accentColor: Color,
    isPortrait: Boolean,
    topPadding: Dp = 0.dp,
    endNavPadding: Dp = 0.dp
) {
    val topInsetModifier = if (!isPortrait) {
        Modifier
            .padding(top = topPadding)
            .windowInsetsPadding(WindowInsets.displayCutout.only(WindowInsetsSides.Top))
    } else {
        Modifier
    }

    Column(modifier = Modifier.fillMaxWidth().then(topInsetModifier)) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 44.dp)
                .padding(start = 16.dp, end = 10.dp + endNavPadding, top = 8.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (currentPage != PlaybackMenuPage.ROOT) {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onBack() }
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BasicText(
                        "‹ Back",
                        style = TextStyle(color = accentColor, fontSize = 14.sp, fontWeight = FontWeight.Bold)
                    )
                }
                Spacer(Modifier.width(8.dp))
            }

            BasicText(
                text = currentPage.title,
                style = TextStyle(
                    color = Color.White,
                    fontSize = 16.sp,
                    fontWeight = FontWeight.Bold,
                    lineHeight = 22.sp
                ),
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.weight(1f)
            )

            // Close button
            Box(
                modifier = Modifier
                    .touchTarget()
                    .clickable { onClose() },
                contentAlignment = Alignment.Center
            ) {
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        "✕",
                        style = TextStyle(color = Color.White.copy(alpha = 0.75f), fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
        // Thin divider
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(1.dp)
                .background(Color.White.copy(alpha = 0.08f))
        )
    }
}


/**
 * Routes the active page content inside the panel.
 */
@Composable
internal fun PageContent(
    currentPage: PlaybackMenuPage,
    onNavigate: (PlaybackMenuPage) -> Unit,
    state: PlayerState,
    isPortrait: Boolean,
    fcastController: FCastController?,
    onDisconnectCast: (() -> Unit)?,
    appSettings: AppSettings,
    onUpdateSettings: (AppSettings) -> Unit,
    onOpenSettings: (Boolean) -> Unit,
    onAddBookmark: ((String, Long) -> Unit)?,
    onDeleteBookmark: ((String) -> Unit)?,
    onUpdateBookmark: ((String, Long, String) -> Unit)?,
    onDismiss: () -> Unit
) {
    val scrollState = rememberScrollState()
    val isSelfScrollingPage = (currentPage == PlaybackMenuPage.BOOKMARKS || currentPage == PlaybackMenuPage.ADD_BOOKMARK)
    val contentModifier = if (isSelfScrollingPage) {
        Modifier.fillMaxSize()
    } else {
        Modifier
            .fillMaxSize()
            .verticalScroll(scrollState)
            .padding(horizontal = 14.dp, vertical = 8.dp)
    }

    Column(modifier = contentModifier) {
        when (currentPage) {
            // Level 1: Root Menu (4 Clean Categories + Direct App Settings)
            PlaybackMenuPage.ROOT -> RootMenuPage(
                onNavigate = onNavigate,
                onOpenSettings = { onOpenSettings(false) },
                onDismiss = onDismiss
            )

            // Category 1: Playback
            PlaybackMenuPage.CAT_PLAYBACK -> PlaybackCategoryPage(state, onNavigate, appSettings, onUpdateSettings)
            PlaybackMenuPage.SPEED -> SpeedMenuPage(state)
            PlaybackMenuPage.REPEAT -> RepeatMenuPage(state)
            PlaybackMenuPage.SLEEP_TIMER -> SleepTimerMenuPage(state)

            // Category 2: Video & Display
            PlaybackMenuPage.CAT_VIDEO_DISPLAY -> VideoDisplayCategoryPage(state, isPortrait, onNavigate)
            PlaybackMenuPage.ASPECT -> AspectMenuPage(state)
            PlaybackMenuPage.VIDEO_ADJUST -> VideoAdjustMenuPage(state)
            PlaybackMenuPage.INTERFACE_ICONS -> InterfaceIconsMenuPage(state, appSettings, onUpdateSettings, onOpenSettings)
            PlaybackMenuPage.DECODER -> DecoderMenuPage(state)
            PlaybackMenuPage.YOUTUBE_QUALITY -> YouTubeQualityMenuPage(state, onDismiss)
            PlaybackMenuPage.VIDEO_ROTATION -> VideoRotationMenuPage(state)

            // Category 3: Audio & Subtitles
            PlaybackMenuPage.CAT_AUDIO_SUBTITLES -> AudioSubtitlesCategoryPage(state, onNavigate, appSettings, onUpdateSettings)
            PlaybackMenuPage.AUDIO_TRACKS -> AudioTracksMenuPage(state)
            PlaybackMenuPage.AUDIO_EQUALIZER -> AudioEqualizerMenuPage(state)
            PlaybackMenuPage.SUBTITLES -> SubtitlesMenuPage(state, onNavigate, onDismiss)
            PlaybackMenuPage.SUBTITLES_ONLINE -> OnlineSubtitlesMenuPage(state, onDismiss)
            PlaybackMenuPage.SUBTITLES_CUSTOMIZATION -> SubtitleCustomizationMenuPage(state)

            // Category 4: Tools & More
            PlaybackMenuPage.CAT_TOOLS_MORE -> ToolsMoreCategoryPage(state, onNavigate, onDismiss)
            PlaybackMenuPage.CAST -> CastMenuPage(state, fcastController, onDisconnectCast)
            PlaybackMenuPage.FCAST_RECEIVER -> FCastReceiverMenuPage(state, appSettings, onUpdateSettings)
            PlaybackMenuPage.BOOKMARKS -> BookmarksMenuPage(
                state = state,
                appSettings = appSettings,
                onUpdateSettings = onUpdateSettings,
                onNavigate = onNavigate,
                onDeleteBookmark = onDeleteBookmark ?: {},
                onUpdateBookmark = onUpdateBookmark ?: { _, _, _ -> }
            )
            PlaybackMenuPage.ADD_BOOKMARK -> AddBookmarkPanel(
                state = state,
                modifier = Modifier.fillMaxSize(),
                onSave = { note, posMs ->
                    onAddBookmark?.invoke(note, posMs)
                    onDismiss()
                },
                onClose = {
                    onNavigate(PlaybackMenuPage.BOOKMARKS)
                }
            )
            PlaybackMenuPage.MEDIA_INFO -> MediaInfoMenuPage(state)
        }
    }
}


// -------------------------------------------------------------------------------------------------
// LEVEL 1: ROOT MENU (4 CLEAN CATEGORIES + DIRECT APP SETTINGS)
// -------------------------------------------------------------------------------------------------
@Composable
private fun RootMenuPage(
    onNavigate: (PlaybackMenuPage) -> Unit,
    onOpenSettings: () -> Unit,
    onDismiss: () -> Unit
) {
    Spacer(Modifier.height(4.dp))

    MenuOptionRow(
        icon = { SpeedGaugeIcon(color = Color(0xFF38BDF8)) },
        title = "Playback",
        hasArrow = true,
        onClick = { onNavigate(PlaybackMenuPage.CAT_PLAYBACK) }
    )

    MenuOptionRow(
        icon = { AspectRatioIcon(color = Color(0xFFFBBF24)) },
        title = "Video & Display",
        hasArrow = true,
        onClick = { onNavigate(PlaybackMenuPage.CAT_VIDEO_DISPLAY) }
    )

    MenuOptionRow(
        icon = { AudioWaveIcon(color = Color(0xFF34D399)) },
        title = "Audio & Subtitles",
        hasArrow = true,
        onClick = { onNavigate(PlaybackMenuPage.CAT_AUDIO_SUBTITLES) }
    )

    MenuOptionRow(
        icon = { SettingsGearIcon(color = Color(0xFFA78BFA)) },
        title = "Tools & More",
        hasArrow = true,
        onClick = { onNavigate(PlaybackMenuPage.CAT_TOOLS_MORE) }
    )

    Spacer(Modifier.height(10.dp))
    Box(
        Modifier
            .fillMaxWidth()
            .height(1.dp)
            .background(Color.White.copy(alpha = 0.12f))
    )
    Spacer(Modifier.height(10.dp))

    MenuOptionRow(
        icon = { SettingsGearIcon(color = Color(0xFF818CF8)) },
        title = "All App Settings",
        badge = "Direct",
        hasArrow = true,
        onClick = {
            onDismiss()
            onOpenSettings()
        }
    )

    Spacer(Modifier.height(16.dp))
}

