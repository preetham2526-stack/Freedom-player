package com.freedom.player.core.ui.settings

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import com.freedom.player.core.data.*
import com.freedom.player.core.ui.FreedomPalette
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.components.*
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File

class SettingsDialogState {
    var showThemeDialog by mutableStateOf(false)
    var showClearHistoryDialog by mutableStateOf(false)
    var showClearCacheDialog by mutableStateOf(false)
    var showClearNetworkCacheDialog by mutableStateOf(false)
    var showResetNetworkPrefsDialog by mutableStateOf(false)
    var showYoutubeQualityDialog by mutableStateOf(false)
    var showYoutubeCodecDialog by mutableStateOf(false)
    var showSearchBarStyleDialog by mutableStateOf(false)
    var showThumbnailPositionDialog by mutableStateOf(false)
    var showTimeoutDialog by mutableStateOf(false)
    var showResumePlaybackDialog by mutableStateOf(false)
    var showDoubleTapSeekDialog by mutableStateOf(false)
    var showPressHoldSpeedDialog by mutableStateOf(false)
    var showSwipeStyleDialog by mutableStateOf(false)
    var showAppIconDialog by mutableStateOf(false)
    var showScrubbingEngineDialog by mutableStateOf(false)
    var showMpvSeekPrecisionDialog by mutableStateOf(false)
    var showFilmstripStyleDialog by mutableStateOf(false)
    var showProgressStyleDialog by mutableStateOf(false)
    var showProgressThicknessDialog by mutableStateOf(false)
    var showProgressColorDialog by mutableStateOf(false)
    var showProgressPinDialog by mutableStateOf(false)
    var showFolderColorSettingsDialog by mutableStateOf(false)
    var showBadgeColorSettingsDialog by mutableStateOf(false)
    var showVolumeColorDialog by mutableStateOf(false)
    var showBrightnessColorDialog by mutableStateOf(false)
    var showAccentColorDialog by mutableStateOf(false)
    var showFolderViewModeDialog by mutableStateOf(false)
    var showFolderColumnCountDialog by mutableStateOf(false)
    var showFolderSortDialog by mutableStateOf(false)
    var showFolderGroupDialog by mutableStateOf(false)
    var showVideoViewModeDialog by mutableStateOf(false)
    var showVideoColumnCountDialog by mutableStateOf(false)
    var showVideoSortDialog by mutableStateOf(false)
    var showVideoGroupDialog by mutableStateOf(false)
    var showRefreshMethodDialog by mutableStateOf(false)
    var showBottomNavConfigDialog by mutableStateOf(false)
    var showQuickActionsStyleDialog by mutableStateOf(false)
    var showChaptersLayoutDialog by mutableStateOf(false)
    var showPresetsDialog by mutableStateOf(false)
    var showTransferDialog by mutableStateOf(false)
    var showBackupDialog by mutableStateOf(false)
    var showEqualizerPresetDialog by mutableStateOf(false)
    var show10BandEqDialog by mutableStateOf(false)
    var showSubLanguageDialog by mutableStateOf(false)
    var showSubFontSizeDialog by mutableStateOf(false)
    var showSubColorDialog by mutableStateOf(false)
    var showSubPositionDialog by mutableStateOf(false)
    var showSubMarginDialog by mutableStateOf(false)
    var showSubProviderDialog by mutableStateOf(false)
    var showAspectModeDialog by mutableStateOf(false)
    var showSpeedDialog by mutableStateOf(false)
    var showAudioLanguageDialog by mutableStateOf(false)
    var showSubBackgroundOpacityDialog by mutableStateOf(false)
    var showSubAssOverrideDialog by mutableStateOf(false)
    var showSubEncodingDialog by mutableStateOf(false)
    var showHwdecDialog by mutableStateOf(false)
    var showHdrModeDialog by mutableStateOf(false)
    var showLogLevelDialog by mutableStateOf(false)
    var showClearSubCacheDialog by mutableStateOf(false)
    var showResetSettingsDialog by mutableStateOf(false)
    var showResetCustomLayoutDialog by mutableStateOf(false)
    var showAnimationScaleDialog by mutableStateOf(false)
    var showRefreshRateDialog by mutableStateOf(false)
    var showLoopModeDialog by mutableStateOf(false)
    var showVideoAdjustDialog by mutableStateOf(false)
    var showFCastReceiverDialog by mutableStateOf(false)
    var showFCastDeviceNameDialog by mutableStateOf(false)
}

@Composable
fun SettingsDialogHost(
    dialogState: SettingsDialogState,
    appSettings: AppSettings,
    onUpdateSettings: (AppSettings) -> Unit,
    store: MediaLibraryStore,
    scope: CoroutineScope,
    folderViewIsList: Boolean,
    onUpdateFolderViewIsList: (Boolean) -> Unit,
    folderColumnCount: Int,
    onUpdateFolderColumnCount: (Int) -> Unit,
    folderSortMode: String,
    folderSortAscending: Boolean,
    onUpdateFolderSort: (String, Boolean) -> Unit,
    folderGroupBy: String,
    onUpdateFolderGroupBy: (String) -> Unit,
    videoViewIsList: Boolean,
    onUpdateVideoViewIsList: (Boolean) -> Unit,
    videoColumnCount: Int,
    onUpdateVideoColumnCount: (Int) -> Unit,
    videoSortMode: String,
    videoSortAscending: Boolean,
    onUpdateVideoSort: (String, Boolean) -> Unit,
    videoGroupBy: String,
    onUpdateVideoGroupBy: (String) -> Unit
) {
    val context = LocalContext.current
    val colors = LocalFreedomColors.current

    // MODERN RADIO CHOICE DIALOGS (Morphe Style)

    if (dialogState.showThemeDialog) {
        MorpheThemePaletteDialog(
            selectedThemeKey = appSettings.appTheme,
            onSelectTheme = { themeKey ->
                onUpdateSettings(appSettings.copy(appTheme = themeKey))
                dialogState.showThemeDialog = false
                Toast.makeText(context, "Theme set to $themeKey", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { dialogState.showThemeDialog = false }
        )
    }

    if (dialogState.showClearHistoryDialog) {
        MorpheConfirmationDialog(
            title = "Clear Watch History?",
            message = "This will permanently wipe all video progress, smart resume timestamps, and recently played records. This action cannot be undone.",
            confirmButtonText = "CLEAR HISTORY",
            isDestructive = true,
            onConfirm = {
                scope.launch {
                    store.clearHistory()
                    runCatching {
                        context.getSharedPreferences("network_browser_prefs", android.content.Context.MODE_PRIVATE)
                            .edit()
                            .remove("network_watch_states_json")
                            .remove("network_last_played_json")
                            .apply()
                        val clazz = Class.forName("com.freedom.player.feature.networkstorage.NetworkStorageManager")
                        val getInst = clazz.getMethod("getInstance", android.content.Context::class.java)
                        val inst = getInst.invoke(null, context)
                        clazz.getMethod("clearAllWatchStates").invoke(inst)
                    }
                    Toast.makeText(context, "Watch history cleared", Toast.LENGTH_SHORT).show()
                }
            },
            onDismiss = { dialogState.showClearHistoryDialog = false }
        )
    }

    if (dialogState.showClearCacheDialog) {
        MorpheConfirmationDialog(
            title = "Clear Thumbnail Cache?",
            message = "This will delete all cached video thumbnail images to free up storage space. Thumbnails will be re-generated automatically when you browse.",
            confirmButtonText = "CLEAR CACHE",
            isDestructive = false,
            onConfirm = {
                scope.launch {
                    val thumbDir = File(context.cacheDir, "thumbnails")
                    if (thumbDir.exists()) thumbDir.deleteRecursively()
                    val thumbDirV3 = File(context.cacheDir, "thumbnails_v3")
                    if (thumbDirV3.exists()) thumbDirV3.deleteRecursively()
                    runCatching {
                        val thumbEngineCls = Class.forName("com.freedom.player.feature.browser.ThumbnailEngine")
                        val companion = thumbEngineCls.getField("Companion").get(null)
                        companion.javaClass.getMethod("clearMemoryCache").invoke(companion)
                    }
                    runCatching {
                        val netThumbCls = Class.forName("com.freedom.player.feature.networkstorage.thumbnail.NetworkThumbnailLoader")
                        val companion = netThumbCls.getField("Companion").get(null)
                        companion.javaClass.getMethod("clearCache", android.content.Context::class.java).invoke(companion, context)
                    }
                    Toast.makeText(context, "Thumbnail cache cleared", Toast.LENGTH_SHORT).show()
                }
            },
            onDismiss = { dialogState.showClearCacheDialog = false }
        )
    }

    if (dialogState.showClearNetworkCacheDialog) {
        MorpheConfirmationDialog(
            title = "Clear Network Cache & Memory?",
            message = "This will clear cached remote folder/video scans, duration metadata, network thumbnail RAM & disk cache, and stop active stream proxies. Your saved servers and credentials will be kept.",
            confirmButtonText = "CLEAR CACHE",
            isDestructive = false,
            onConfirm = {
                scope.launch {
                    runCatching {
                        val clazz = Class.forName("com.freedom.player.feature.networkstorage.NetworkStorageManager")
                        val getInst = clazz.getMethod("getInstance", android.content.Context::class.java)
                        val inst = getInst.invoke(null, context)
                        clazz.getMethod("clearNetworkCacheAndMemory").invoke(inst)
                    }
                    Toast.makeText(context, "Network cache and memory cleared", Toast.LENGTH_SHORT).show()
                }
            },
            onDismiss = { dialogState.showClearNetworkCacheDialog = false }
        )
    }

    if (dialogState.showResetNetworkPrefsDialog) {
        MorpheConfirmationDialog(
            title = "Reset Network View Preferences?",
            message = "This will restore all per-server and per-folder Network Storage view types, column counts, sort orders, and group-by settings to factory defaults.",
            confirmButtonText = "RESET PREFERENCES",
            isDestructive = true,
            onConfirm = {
                scope.launch {
                    runCatching {
                        val clazz = Class.forName("com.freedom.player.feature.networkstorage.NetworkStorageManager")
                        val getInst = clazz.getMethod("getInstance", android.content.Context::class.java)
                        val inst = getInst.invoke(null, context)
                        clazz.getMethod("resetNetworkViewPreferences").invoke(inst)
                    }
                    Toast.makeText(context, "Network view preferences reset", Toast.LENGTH_SHORT).show()
                }
            },
            onDismiss = { dialogState.showResetNetworkPrefsDialog = false }
        )
    }

    if (dialogState.showYoutubeQualityDialog) {
        val ytQualityOptions = listOf(
            MorpheRadioOption(360, "360p", "Data saver / low bandwidth"),
            MorpheRadioOption(480, "480p", "Standard definition"),
            MorpheRadioOption(720, "720p (HD)", "Balanced quality and speed"),
            MorpheRadioOption(1080, "1080p (Full HD)", "Crisp HD (Recommended)"),
            MorpheRadioOption(1440, "1440p (2K)", "Quad HD when available"),
            MorpheRadioOption(2160, "2160p (4K)", "Ultra HD when available"),
            MorpheRadioOption(0, "Highest available", "Always pick maximum resolution")
        )
        MorpheRadioChoiceDialog(
            title = "Default YouTube Quality",
            description = "Default resolution for all YouTube videos. Per-video changes inside the player do not overwrite this default.",
            options = ytQualityOptions,
            selectedKey = appSettings.youtubeDefaultQualityHeight,
            onSelect = { height ->
                onUpdateSettings(appSettings.copy(youtubeDefaultQualityHeight = height))
                dialogState.showYoutubeQualityDialog = false
                val label = if (height <= 0) "Highest available" else "${height}p"
                Toast.makeText(context, "Default YouTube quality: $label", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { dialogState.showYoutubeQualityDialog = false }
        )
    }

    if (dialogState.showYoutubeCodecDialog) {
        val ytCodecOptions = listOf(
            MorpheRadioOption("auto", "Auto", "Use extractor default per resolution"),
            MorpheRadioOption("av1", "AV1", "Smallest bandwidth; requires AV1 hardware or software decode"),
            MorpheRadioOption("vp9", "VP9", "High efficiency up to 4K with broad hardware decode"),
            MorpheRadioOption("h264", "H.264 (AVC)", "Maximum hardware compatibility (up to 1080p)")
        )
        MorpheRadioChoiceDialog(
            title = "Preferred YouTube Codec",
            description = "Preferred video codec when available at the selected resolution (falls back gracefully if unavailable).",
            options = ytCodecOptions,
            selectedKey = appSettings.youtubePreferredCodec,
            onSelect = { codec ->
                onUpdateSettings(appSettings.copy(youtubePreferredCodec = codec))
                dialogState.showYoutubeCodecDialog = false
                Toast.makeText(context, "Preferred YouTube codec: ${codec.uppercase()}", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { dialogState.showYoutubeCodecDialog = false }
        )
    }

    if (dialogState.showSearchBarStyleDialog) {
        val searchStyleOptions = listOf(
            MorpheRadioOption("fossify", "Modern Squarish (Fossify)", "Architectural rounded rectangle with 14dp corners"),
            MorpheRadioOption("capsule", "Classic Capsule (Pill)", "Full 25dp stadium pill shape")
        )
        MorpheRadioChoiceDialog(
            title = "Search Bar Style",
            description = "Choose the top header shape in the library browser.",
            options = searchStyleOptions,
            selectedKey = appSettings.searchBarStyle,
            onSelect = { styleKey ->
                onUpdateSettings(appSettings.copy(searchBarStyle = styleKey))
                dialogState.showSearchBarStyleDialog = false
                Toast.makeText(context, "Search bar style updated", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { dialogState.showSearchBarStyleDialog = false }
        )
    }

    if (dialogState.showThumbnailPositionDialog) {
        val positionOptions = listOf(
            MorpheRadioOption(0.05f, "5% of duration", "Near beginning (skip early intro)"),
            MorpheRadioOption(0.10f, "10% of duration", "Early scene"),
            MorpheRadioOption(0.15f, "15% of duration (Default)", "Balanced representative scene"),
            MorpheRadioOption(0.20f, "20% of duration", "Well into content"),
            MorpheRadioOption(0.25f, "25% of duration", "Quarter point of video"),
            MorpheRadioOption(0.30f, "30% of duration", "Deep inside video")
        )
        MorpheRadioChoiceDialog(
            title = "Thumbnail Frame Position",
            description = "Select what point in the video is sampled to generate the thumbnail card preview.",
            options = positionOptions,
            selectedKey = appSettings.thumbnailFramePosition,
            onSelect = { selectedPos ->
                onUpdateSettings(appSettings.copy(thumbnailFramePosition = selectedPos))
                dialogState.showThumbnailPositionDialog = false
                Toast.makeText(context, "Thumbnail position set to ${(selectedPos * 100).toInt()}%", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { dialogState.showThumbnailPositionDialog = false }
        )
    }

    if (dialogState.showResumePlaybackDialog) {
        val resumeOptions = listOf(
            MorpheRadioOption(SmartResume.MODE_ASK, "Ask every time", "Show the resume prompt before playing previously watched videos"),
            MorpheRadioOption(SmartResume.MODE_RESUME, "Always resume", "Automatically resume from where you stopped without asking"),
            MorpheRadioOption(SmartResume.MODE_START_OVER, "Always start over", "Always start videos from the beginning without asking")
        )
        MorpheRadioChoiceDialog(
            title = "Resume Playback",
            description = "Choose default behavior when opening or switching to a previously watched video.",
            options = resumeOptions,
            selectedKey = SmartResume.normalizeMode(appSettings.resumePlaybackMode),
            onSelect = { mode ->
                onUpdateSettings(appSettings.copy(resumePlaybackMode = mode))
                dialogState.showResumePlaybackDialog = false
            },
            onDismiss = { dialogState.showResumePlaybackDialog = false }
        )
    }

    if (dialogState.showTimeoutDialog) {
        val timeoutOptions = listOf(
            MorpheRadioOption(2, "2 seconds", "Quick auto-hide"),
            MorpheRadioOption(3, "3 seconds", "Default recommended duration"),
            MorpheRadioOption(4, "4 seconds", "Moderate duration"),
            MorpheRadioOption(5, "5 seconds", "Relaxed duration"),
            MorpheRadioOption(6, "6 seconds", "Longest visible time")
        )
        MorpheRadioChoiceDialog(
            title = "Controls Timeout",
            description = "Hide player controls after inactivity during playback.",
            options = timeoutOptions,
            selectedKey = appSettings.controlsTimeoutSeconds,
            onSelect = { seconds ->
                onUpdateSettings(appSettings.copy(controlsTimeoutSeconds = seconds))
                dialogState.showTimeoutDialog = false
                Toast.makeText(context, "Timeout set to ${seconds}s", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { dialogState.showTimeoutDialog = false }
        )
    }

    if (dialogState.showDoubleTapSeekDialog) {
        val seekOptions = listOf(
            MorpheRadioOption(3, "3 seconds", "Precise short jumps"),
            MorpheRadioOption(5, "5 seconds", "Default recommended skip"),
            MorpheRadioOption(10, "10 seconds", "Standard YouTube skip"),
            MorpheRadioOption(15, "15 seconds", "Moderate skip"),
            MorpheRadioOption(20, "20 seconds", "Fast skip"),
            MorpheRadioOption(30, "30 seconds", "Half-minute jump"),
            MorpheRadioOption(60, "60 seconds", "One-minute chapter jump")
        )
        MorpheRadioChoiceDialog(
            title = "Double Tap Seek",
            description = "Choose duration skipped when double-tapping sides of the screen.",
            options = seekOptions,
            selectedKey = appSettings.doubleTapSeekSeconds,
            onSelect = { seconds ->
                onUpdateSettings(appSettings.copy(doubleTapSeekSeconds = seconds))
                dialogState.showDoubleTapSeekDialog = false
                Toast.makeText(context, "Double tap seek set to ${seconds}s", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { dialogState.showDoubleTapSeekDialog = false }
        )
    }

    if (dialogState.showPressHoldSpeedDialog) {
        val speedOptions = listOf(
            MorpheRadioOption(1.5f, "1.5x Speed", "Mild acceleration"),
            MorpheRadioOption(2.0f, "2.0x Speed (Default)", "Standard double-speed playback"),
            MorpheRadioOption(2.5f, "2.5x Speed", "Fast skimming"),
            MorpheRadioOption(3.0f, "3.0x Speed", "Maximum swift preview")
        )
        MorpheRadioChoiceDialog(
            title = "Press & Hold Speed",
            description = "Choose playback speed multiplier while long-pressing on the video.",
            options = speedOptions,
            selectedKey = appSettings.pressHoldSpeed,
            onSelect = { speed ->
                onUpdateSettings(appSettings.copy(pressHoldSpeed = speed))
                dialogState.showPressHoldSpeedDialog = false
                Toast.makeText(context, "Press & hold speed set to ${speed}x", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { dialogState.showPressHoldSpeedDialog = false }
        )
    }

    if (dialogState.showSwipeStyleDialog) {
        val swipeStyleOptions = listOf(
            MorpheRadioOption(
                SwipeOverlayStyles.VERTICAL_DEFAULT,
                "Vertical Bar (Default)",
                "Freedom classic edge bar (10dp × 120dp) with center OSD pill"
            ),
            MorpheRadioOption(
                SwipeOverlayStyles.VERTICAL_MINIMAL,
                "Vertical Minimal Capsule",
                "NextPlayer-style standing edge capsule with unified icon, track & value"
            ),
            MorpheRadioOption(
                SwipeOverlayStyles.MORPHE_VERTICAL,
                "YouTube Morphe Vertical",
                "Edge vertical pill with 3dp needle track & dynamic tiered icons"
            ),
            MorpheRadioOption(
                SwipeOverlayStyles.IOS_PILL,
                "iOS Control Center Liquid Pill",
                "Wide rounded squircle with bottom-up liquid fill & embedded icon"
            ),
            MorpheRadioOption(
                SwipeOverlayStyles.M3_WAVY,
                "Flow Vertical (M3 Wavy)",
                "Flow-style 56dp vertical HUD with 168dp M3 Expressive wavy progress track"
            ),
            MorpheRadioOption(
                SwipeOverlayStyles.CIRCULAR,
                "Circular Ring Gauge",
                "Centered circular ring gauge with embedded icon & percentage"
            ),
            MorpheRadioOption(
                SwipeOverlayStyles.VERTICAL_MONOCHROME,
                "Vertical Minimal Monochrome",
                "Frameless minimal vertical bar with dull monochrome white accents"
            )
        )
        MorpheRadioChoiceDialog(
            title = "Swipe Indicator Style",
            description = "Choose the visual style for volume, brightness, and speed gestures.",
            options = swipeStyleOptions,
            selectedKey = appSettings.swipeOverlayStyle,
            onSelect = { style ->
                val updatedLayout = appSettings.customStudioLayout?.copy(swipeOverlayStyle = style)
                onUpdateSettings(appSettings.copy(swipeOverlayStyle = style, customStudioLayout = updatedLayout))
                dialogState.showSwipeStyleDialog = false
                Toast.makeText(context, "Swipe style updated", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { dialogState.showSwipeStyleDialog = false }
        )
    }

    if (dialogState.showAppIconDialog) {
        AppIconSelectorDialog(
            currentIconId = appSettings.appIcon,
            onSelectIcon = { iconId ->
                val applied = AppIconManager.applyAppIcon(context, iconId)
                onUpdateSettings(appSettings.copy(appIcon = iconId))
                dialogState.showAppIconDialog = false
                val selected = AppIconManager.getIconById(iconId)
                if (applied) {
                    Toast.makeText(context, "App icon updated to ${selected.title}", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(context, "Icon preference set to ${selected.title}", Toast.LENGTH_SHORT).show()
                }
            },
            onDismiss = { dialogState.showAppIconDialog = false }
        )
    }

    if (dialogState.showScrubbingEngineDialog) {
        val engineOptions = listOf(
            MorpheRadioOption(
                "youtube",
                "YouTube Style",
                "Blooming thumb, 3-tier vertical fine-scrub speed scaling (0.5x, 0.25x, 0.1x), paused scrub cycle"
            ),
            MorpheRadioOption(
                "mpv",
                "MPV Player Style",
                "Direct 1:1 timeline tracking, instantaneous frame feedback, matches mpv-android"
            )
        )
        MorpheRadioChoiceDialog(
            title = "Scrubbing Engine",
            description = "Choose how timeline and gesture scrubbing interacts with the playback engine.",
            options = engineOptions,
            selectedKey = appSettings.scrubbingEngine,
            onSelect = { engine ->
                onUpdateSettings(appSettings.copy(scrubbingEngine = engine))
                dialogState.showScrubbingEngineDialog = false
            },
            onDismiss = { dialogState.showScrubbingEngineDialog = false }
        )
    }

    if (dialogState.showMpvSeekPrecisionDialog) {
        val precisionOptions = listOf(
            MorpheRadioOption(
                "fast",
                "Fast (Keyframes)",
                "Snaps immediately to nearest keyframe without GOP decode delay. Recommended for 4K and high-bitrate files."
            ),
            MorpheRadioOption(
                "smooth",
                "Smooth (Exact)",
                "Decodes every frame continuously during drag for millisecond-level precision."
            )
        )
        MorpheRadioChoiceDialog(
            title = "MPV Seeking Precision",
            description = "Choose seeking precision during active scrubbing in MPV mode.",
            options = precisionOptions,
            selectedKey = appSettings.mpvSeekPrecision,
            onSelect = { precision ->
                onUpdateSettings(appSettings.copy(mpvSeekPrecision = precision))
                dialogState.showMpvSeekPrecisionDialog = false
            },
            onDismiss = { dialogState.showMpvSeekPrecisionDialog = false }
        )
    }

    if (dialogState.showFilmstripStyleDialog) {
        val filmstripOptions = listOf(
            MorpheRadioOption(
                "cards",
                "Carousel Cards (YouTube)",
                "Discrete 16:9 thumbnail cards with fixed center needle and chapter markers"
            ),
            MorpheRadioOption(
                "ribbon",
                "Proportional Filmstrip (Editor)",
                "Full-length continuous photographic ribbon with movable playhead line and exact scene alignment"
            )
        )
        MorpheRadioChoiceDialog(
            title = "Filmstrip Style",
            description = "Choose how the swipe-up seekbar filmstrip is structured.",
            options = filmstripOptions,
            selectedKey = appSettings.filmstripStyle,
            onSelect = { style ->
                val updatedLayout = appSettings.customStudioLayout?.copy(filmstripStyle = style)
                onUpdateSettings(appSettings.copy(filmstripStyle = style, customStudioLayout = updatedLayout))
                dialogState.showFilmstripStyleDialog = false
            },
            onDismiss = { dialogState.showFilmstripStyleDialog = false }
        )
    }

    if (dialogState.showProgressStyleDialog) {
        MorpheRadioChoiceDialog(
            title = "Progress Bar Style",
            description = "Choose the visual rendering style of the seekbar.",
            options = SEEKBAR_STYLE_OPTIONS,
            selectedKey = appSettings.progressBarStyle,
            onSelect = { style ->
                val updatedLayout = appSettings.customStudioLayout?.copy(progressBarStyle = style)
                onUpdateSettings(appSettings.copy(progressBarStyle = style, customStudioLayout = updatedLayout))
                dialogState.showProgressStyleDialog = false
                Toast.makeText(context, "Style set to $style", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { dialogState.showProgressStyleDialog = false }
        )
    }

    if (dialogState.showProgressThicknessDialog) {
        SeekbarThicknessDialog(
            initialThickness = appSettings.progressBarThickness,
            style = appSettings.progressBarStyle,
            accentColor = FreedomPalette.resolveProgressBarColor(appSettings.progressBarColor, colors.accent),
            pinStyle = appSettings.progressBarPinStyle,
            pinSizeMode = appSettings.progressBarPinSize,
            pinExcitedSizeMode = appSettings.progressBarPinExcitedSize,
            pinColorMode = appSettings.progressBarPinColor,
            themeAccentColor = colors.accent,
            onSelect = { thickness ->
                val updatedLayout = appSettings.customStudioLayout?.copy(progressBarThickness = thickness)
                onUpdateSettings(appSettings.copy(progressBarThickness = thickness, customStudioLayout = updatedLayout))
                dialogState.showProgressThicknessDialog = false
                Toast.makeText(context, "Thickness set to $thickness", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { dialogState.showProgressThicknessDialog = false }
        )
    }

    if (dialogState.showProgressPinDialog) {
        SeekbarPinDialog(
            initialPinStyle = appSettings.progressBarPinStyle,
            initialPinSize = appSettings.progressBarPinSize,
            initialPinExcitedSize = appSettings.progressBarPinExcitedSize,
            initialPinColor = appSettings.progressBarPinColor,
            seekbarStyle = appSettings.progressBarStyle,
            seekbarThickness = appSettings.progressBarThickness,
            trackAccentColor = FreedomPalette.resolveProgressBarColor(appSettings.progressBarColor, colors.accent),
            themeAccentColor = colors.accent,
            onApply = { pinStyle, pinSize, pinExcitedSize, pinColor ->
                val updatedLayout = appSettings.customStudioLayout?.copy(
                    progressBarPinStyle = pinStyle,
                    progressBarPinSize = pinSize,
                    progressBarPinExcitedSize = pinExcitedSize,
                    progressBarPinColorHex = pinColor
                )
                onUpdateSettings(
                    appSettings.copy(
                        progressBarPinStyle = pinStyle,
                        progressBarPinSize = pinSize,
                        progressBarPinExcitedSize = pinExcitedSize,
                        progressBarPinColor = pinColor,
                        customStudioLayout = updatedLayout
                    )
                )
                dialogState.showProgressPinDialog = false
                Toast.makeText(context, "Seekbar pin updated", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { dialogState.showProgressPinDialog = false }
        )
    }

    if (dialogState.showProgressColorDialog) {
        val currentSeekbarHex = if (appSettings.progressBarColor.startsWith("#")) {
            appSettings.progressBarColor
        } else ""
        MaterialColorPickerDialog(
            title = "Progress Bar Color",
            subtitle = "Choose an eye-friendly, balanced tone for the video seekbar.",
            initialHex = currentSeekbarHex,
            defaultColor = FreedomPalette.resolveProgressBarColor(appSettings.progressBarColor, colors.accent),
            previewMode = ColorPickerPreviewMode.SEEKBAR,
            onColorSelected = { hex ->
                val newColor = if (hex.isBlank()) "default" else hex
                val updatedLayout = appSettings.customStudioLayout?.copy(progressBarColorHex = newColor)
                onUpdateSettings(appSettings.copy(progressBarColor = newColor, customStudioLayout = updatedLayout))
                dialogState.showProgressColorDialog = false
                Toast.makeText(context, "Seekbar color set to $newColor", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { dialogState.showProgressColorDialog = false }
        )
    }

    if (dialogState.showFolderColorSettingsDialog) {
        MaterialColorPickerDialog(
            title = "Folder Color",
            subtitle = "Choose an eye-friendly, balanced tone for folders.",
            initialHex = appSettings.customFolderColorHex,
            defaultColor = colors.folderColor,
            previewMode = ColorPickerPreviewMode.FOLDER,
            onColorSelected = { hex ->
                onUpdateSettings(appSettings.copy(customFolderColorHex = hex))
                dialogState.showFolderColorSettingsDialog = false
                Toast.makeText(context, "Folder color updated: ${if (hex.isBlank()) "Default" else hex}", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { dialogState.showFolderColorSettingsDialog = false }
        )
    }

    if (dialogState.showBadgeColorSettingsDialog) {
        MaterialColorPickerDialog(
            title = "Badge Color",
            subtitle = "Choose a color for folder counts and NEW video badges.",
            initialHex = appSettings.customBadgeColorHex,
            defaultColor = colors.accent,
            previewMode = ColorPickerPreviewMode.ACCENT,
            onColorSelected = { hex ->
                onUpdateSettings(appSettings.copy(customBadgeColorHex = hex))
                dialogState.showBadgeColorSettingsDialog = false
                Toast.makeText(context, "Badge color updated: ${if (hex.isBlank()) "Default" else hex}", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { dialogState.showBadgeColorSettingsDialog = false }
        )
    }

    if (dialogState.showVolumeColorDialog) {
        MaterialColorPickerDialog(
            title = "Volume HUD Color",
            subtitle = "Choose an eye-friendly tone for swipe volume gestures.",
            initialHex = appSettings.customVolumeColorHex,
            defaultColor = colors.volumeColor,
            previewMode = ColorPickerPreviewMode.VOLUME,
            onColorSelected = { hex ->
                onUpdateSettings(appSettings.copy(customVolumeColorHex = hex))
                dialogState.showVolumeColorDialog = false
                Toast.makeText(context, "Volume HUD color updated: ${if (hex.isBlank()) "Default" else hex}", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { dialogState.showVolumeColorDialog = false }
        )
    }

    if (dialogState.showBrightnessColorDialog) {
        MaterialColorPickerDialog(
            title = "Brightness HUD Color",
            subtitle = "Choose an eye-friendly tone for swipe brightness gestures.",
            initialHex = appSettings.customBrightnessColorHex,
            defaultColor = colors.brightnessColor,
            previewMode = ColorPickerPreviewMode.BRIGHTNESS,
            onColorSelected = { hex ->
                onUpdateSettings(appSettings.copy(customBrightnessColorHex = hex))
                dialogState.showBrightnessColorDialog = false
                Toast.makeText(context, "Brightness HUD color updated: ${if (hex.isBlank()) "Default" else hex}", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { dialogState.showBrightnessColorDialog = false }
        )
    }

    if (dialogState.showAccentColorDialog) {
        MaterialColorPickerDialog(
            title = "Custom Accent Color",
            subtitle = "Choose an eye-friendly, balanced accent tone on the wheel or from swatches.",
            initialHex = appSettings.customAccentColorHex,
            defaultColor = colors.accent,
            previewMode = ColorPickerPreviewMode.ACCENT,
            onColorSelected = { hex ->
                onUpdateSettings(appSettings.copy(customAccentColorHex = hex))
                dialogState.showAccentColorDialog = false
                Toast.makeText(context, "Accent color updated: ${if (hex.isBlank()) "Theme Default" else hex}", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { dialogState.showAccentColorDialog = false }
        )
    }

    // FOLDER SCREEN DEFAULTS DIALOGS
    if (dialogState.showFolderViewModeDialog) {
        val viewOptions = listOf(
            MorpheRadioOption(false, "Grid Layout", "Multi-column cards with folder previews (Default)"),
            MorpheRadioOption(true, "List Layout", "Detailed rows with folder stats and video counts")
        )
        MorpheRadioChoiceDialog(
            title = "Folder View Mode",
            description = "Choose default layout for folder browser.",
            options = viewOptions,
            selectedKey = folderViewIsList,
            onSelect = { isList ->
                onUpdateFolderViewIsList(isList)
                scope.launch { store.saveFolderViewType(isList) }
                dialogState.showFolderViewModeDialog = false
                Toast.makeText(context, "Folder view set to ${if (isList) "List" else "Grid"}", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { dialogState.showFolderViewModeDialog = false }
        )
    }

    if (dialogState.showFolderColumnCountDialog) {
        val colOptions = listOf(
            MorpheRadioOption(2, "2 Columns", "Spacious large folder thumbnails"),
            MorpheRadioOption(3, "3 Columns (Default)", "Balanced grid density for mobile screens"),
            MorpheRadioOption(4, "4 Columns", "Compact thumbnail grid"),
            MorpheRadioOption(5, "5 Columns", "Ultra-dense thumbnail grid")
        )
        MorpheRadioChoiceDialog(
            title = "Folder Grid Columns",
            description = "Choose number of columns for folder grid.",
            options = colOptions,
            selectedKey = folderColumnCount,
            onSelect = { count ->
                onUpdateFolderColumnCount(count)
                scope.launch { store.saveFolderColumnCount(count) }
                dialogState.showFolderColumnCountDialog = false
                Toast.makeText(context, "Folder columns set to $count", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { dialogState.showFolderColumnCountDialog = false }
        )
    }

    if (dialogState.showFolderSortDialog) {
        val sortOptions = listOf(
            MorpheRadioOption("Title" to true, "Name / Title (A → Z)", "Alphabetical order"),
            MorpheRadioOption("Title" to false, "Name / Title (Z → A)", "Reverse alphabetical order"),
            MorpheRadioOption("Date" to false, "Date Modified (Newest first)", "Recently modified folders first"),
            MorpheRadioOption("Date" to true, "Date Modified (Oldest first)", "Earliest modified folders first"),
            MorpheRadioOption("Count" to false, "Video Count (Most videos)", "Folders containing the most video files"),
            MorpheRadioOption("Count" to true, "Video Count (Fewest videos)", "Folders containing the fewest video files"),
            MorpheRadioOption("Size" to false, "Total Size (Largest)", "Heaviest folder directories first"),
            MorpheRadioOption("Size" to true, "Total Size (Smallest)", "Lightest folder directories first")
        )
        MorpheRadioChoiceDialog(
            title = "Folder Sort Order",
            description = "Choose default sorting metric and direction for folders.",
            options = sortOptions,
            selectedKey = folderSortMode to folderSortAscending,
            onSelect = { (mode, asc) ->
                onUpdateFolderSort(mode, asc)
                scope.launch { store.saveFolderSort(mode, asc) }
                dialogState.showFolderSortDialog = false
                Toast.makeText(context, "Folder sort set to $mode (${if (asc) "Asc" else "Desc"})", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { dialogState.showFolderSortDialog = false }
        )
    }

    if (dialogState.showFolderGroupDialog) {
        val groupOptions = listOf(
            MorpheRadioOption("Do not group files", "Do not group folders", "Flat uninterrupted list/grid (Default)"),
            MorpheRadioOption("Date", "By Date", "Group folders by modification date periods"),
            MorpheRadioOption("Name Alphabet", "By Name Alphabet", "Group folders alphabetically by initial letter A-Z")
        )
        MorpheRadioChoiceDialog(
            title = "Folder Grouping",
            description = "Choose grouping headers for folders.",
            options = groupOptions,
            selectedKey = folderGroupBy,
            onSelect = { group ->
                onUpdateFolderGroupBy(group)
                scope.launch { store.saveFolderGroupBy(group, false) }
                dialogState.showFolderGroupDialog = false
                Toast.makeText(context, "Folder grouping set to $group", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { dialogState.showFolderGroupDialog = false }
        )
    }

    // VIDEO BROWSER DEFAULTS DIALOGS
    if (dialogState.showVideoViewModeDialog) {
        val viewOptions = listOf(
            MorpheRadioOption(false, "Grid Layout", "Card grid with 16:9 video thumbnails (Default)"),
            MorpheRadioOption(true, "List Layout", "Detailed list rows with duration, resolution & size")
        )
        MorpheRadioChoiceDialog(
            title = "Video Browser View Mode",
            description = "Choose default layout for video file browser.",
            options = viewOptions,
            selectedKey = videoViewIsList,
            onSelect = { isList ->
                onUpdateVideoViewIsList(isList)
                scope.launch { store.saveGlobalVideoViewType(isList) }
                dialogState.showVideoViewModeDialog = false
                Toast.makeText(context, "Video view set to ${if (isList) "List" else "Grid"}", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { dialogState.showVideoViewModeDialog = false }
        )
    }

    if (dialogState.showVideoColumnCountDialog) {
        val colOptions = listOf(
            MorpheRadioOption(2, "2 Columns (Default)", "Standard card grid with 16:9 thumbnails"),
            MorpheRadioOption(3, "3 Columns", "Compact video grid"),
            MorpheRadioOption(4, "4 Columns", "Dense video grid"),
            MorpheRadioOption(5, "5 Columns", "Ultra-dense multi-column video grid")
        )
        MorpheRadioChoiceDialog(
            title = "Video Grid Columns",
            description = "Choose number of columns for video file grid.",
            options = colOptions,
            selectedKey = videoColumnCount,
            onSelect = { count ->
                onUpdateVideoColumnCount(count)
                scope.launch { store.saveGlobalVideoColumnCount(count) }
                dialogState.showVideoColumnCountDialog = false
                Toast.makeText(context, "Video columns set to $count", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { dialogState.showVideoColumnCountDialog = false }
        )
    }

    if (dialogState.showVideoSortDialog) {
        val sortOptions = listOf(
            MorpheRadioOption("Date" to false, "Date Added (Newest first [Default])", "Recently imported or recorded media first"),
            MorpheRadioOption("Date" to true, "Date Added (Oldest first)", "Earliest media files first"),
            MorpheRadioOption("Title" to true, "Name / Title (A → Z)", "Alphabetical ascending order"),
            MorpheRadioOption("Title" to false, "Name / Title (Z → A)", "Reverse alphabetical descending order"),
            MorpheRadioOption("Size" to false, "File Size (Largest)", "Heaviest media files first"),
            MorpheRadioOption("Size" to true, "File Size (Smallest)", "Lightest media files first"),
            MorpheRadioOption("Duration" to false, "Duration (Longest)", "Longest movies and videos first"),
            MorpheRadioOption("Duration" to true, "Duration (Shortest)", "Shortest clips first")
        )
        MorpheRadioChoiceDialog(
            title = "Video Sort Order",
            description = "Choose default sorting metric and direction for video files.",
            options = sortOptions,
            selectedKey = videoSortMode to videoSortAscending,
            onSelect = { (mode, asc) ->
                onUpdateVideoSort(mode, asc)
                scope.launch { store.saveGlobalVideoSort(mode, asc) }
                dialogState.showVideoSortDialog = false
                Toast.makeText(context, "Video sort set to $mode (${if (asc) "Asc" else "Desc"})", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { dialogState.showVideoSortDialog = false }
        )
    }

    if (dialogState.showVideoGroupDialog) {
        val groupOptions = listOf(
            MorpheRadioOption("Do not group files", "Do not group files", "Flat uninterrupted list/grid (Default)"),
            MorpheRadioOption("Date", "By Date", "Group videos by date period (Today, This Week, Earlier)"),
            MorpheRadioOption("Folder", "By Folder", "Group videos by containing directory")
        )
        MorpheRadioChoiceDialog(
            title = "Video Grouping",
            description = "Choose grouping headers for video files.",
            options = groupOptions,
            selectedKey = videoGroupBy,
            onSelect = { group ->
                onUpdateVideoGroupBy(group)
                scope.launch { store.saveGlobalVideoGroupBy(group, false) }
                dialogState.showVideoGroupDialog = false
                Toast.makeText(context, "Video grouping set to $group", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { dialogState.showVideoGroupDialog = false }
        )
    }

    if (dialogState.showRefreshMethodDialog) {
        val refreshOptions = listOf(
            MorpheRadioOption("BOTH", "Both (Pull down + Auto reload)", "Swipe down to refresh & auto scan on app switch (Recommended)"),
            MorpheRadioOption("PULL_TO_REFRESH", "Swipe down only", "Manual pull-down gesture at top of folder/video list"),
            MorpheRadioOption("AUTO_RELOAD", "Auto reload on resume only", "Automatically rescan files when returning to the app"),
            MorpheRadioOption("MANUAL", "Manual only", "No swipe or auto triggers; refresh via 3-dot menu")
        )
        MorpheRadioChoiceDialog(
            title = "Refresh Method",
            description = "Choose how video folders and media files are updated.",
            options = refreshOptions,
            selectedKey = appSettings.refreshMethod,
            onSelect = { methodKey ->
                onUpdateSettings(appSettings.copy(refreshMethod = methodKey))
                dialogState.showRefreshMethodDialog = false
                Toast.makeText(context, "Refresh method updated", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { dialogState.showRefreshMethodDialog = false }
        )
    }

    if (dialogState.showBottomNavConfigDialog) {
        BottomNavConfigDialog(
            appSettings = appSettings,
            onDismiss = { dialogState.showBottomNavConfigDialog = false },
            onSave = { updated ->
                onUpdateSettings(updated)
                dialogState.showBottomNavConfigDialog = false
            }
        )
    }

    if (dialogState.showQuickActionsStyleDialog) {
        val styleOptions = listOf(
            MorpheRadioOption("bubbles", "Floating Bubbles (Portrait)", "Classic floating pill bar in portrait player"),
            MorpheRadioOption("header_dropdown", "Header Dropdown Panel (NewPipe Style)", "Expandable glass shelf directly underneath the portrait top bar")
        )
        MorpheRadioChoiceDialog(
            title = "Quick Actions Style (Portrait)",
            description = "Choose between floating bubbles or the NewPipe-style top header dropdown panel in Portrait mode.",
            options = styleOptions,
            selectedKey = appSettings.quickActionsStyle,
            onSelect = { style ->
                onUpdateSettings(appSettings.copy(quickActionsStyle = style))
                dialogState.showQuickActionsStyleDialog = false
                Toast.makeText(context, "Quick actions style set to ${if (style == "header_dropdown") "Header Panel" else "Floating Bubbles"}", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { dialogState.showQuickActionsStyleDialog = false }
        )
    }

    if (dialogState.showChaptersLayoutDialog) {
        val layoutOptions = listOf(
            MorpheRadioOption("overlay", "Floating Frosted Glass Overlay (Default)", "Draws sleek frosted glass side panel over the video without resizing or moving video"),
            MorpheRadioOption("squeeze", "Squeeze Video Window (Side-by-Side)", "Smoothly scales down video canvas to 65% width so video is 100% unobscured")
        )
        MorpheRadioChoiceDialog(
            title = "Chapters & Bookmarks Panel Layout",
            description = "Choose whether opening the chapters and bookmarks panel overlays the video or squeezes the video window.",
            options = layoutOptions,
            selectedKey = appSettings.chaptersPanelLayout,
            onSelect = { layout ->
                onUpdateSettings(appSettings.copy(chaptersPanelLayout = layout))
                dialogState.showChaptersLayoutDialog = false
                Toast.makeText(context, "Chapters panel layout set to ${if (layout == "squeeze") "Squeeze Video" else "Floating Overlay"}", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { dialogState.showChaptersLayoutDialog = false }
        )
    }

    if (dialogState.showPresetsDialog) {
        val currentConfig = appSettings.customStudioLayout ?: StudioTemplates.clonePillYouTube(context)
        SavedLayoutPresetsDialog(
            savedPresets = appSettings.savedStudioPresets,
            activePresetName = appSettings.activePresetName,
            onSaveNewPreset = { name ->
                val newPreset = NamedStudioPreset(name = name, config = currentConfig.withExperienceFrom(appSettings))
                val existingIndex = appSettings.savedStudioPresets.indexOfFirst { it.name.equals(name, ignoreCase = true) }
                val updated = if (existingIndex != -1) {
                    appSettings.savedStudioPresets.toMutableList().apply { this[existingIndex] = newPreset }
                } else {
                    appSettings.savedStudioPresets + newPreset
                }
                onUpdateSettings(appSettings.copy(savedStudioPresets = updated, activePresetName = name))
                Toast.makeText(context, "Preset '$name' saved!", Toast.LENGTH_SHORT).show()
            },
            onApplyPreset = { preset ->
                val updatedSettings = preset.config.applyTo(appSettings).copy(
                    customStudioLayout = preset.config,
                    activePresetName = preset.name,
                    isCustomModeActive = true
                )
                onUpdateSettings(updatedSettings)
                dialogState.showPresetsDialog = false
                Toast.makeText(context, "Applied preset '${preset.name}'!", Toast.LENGTH_SHORT).show()
            },
            onDeletePreset = { preset ->
                val updated = appSettings.savedStudioPresets.filter { it != preset }
                val newActiveName = if (appSettings.activePresetName == preset.name) null else appSettings.activePresetName
                onUpdateSettings(appSettings.copy(savedStudioPresets = updated, activePresetName = newActiveName))
                Toast.makeText(context, "Preset '${preset.name}' deleted", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { dialogState.showPresetsDialog = false }
        )
    }

    if (dialogState.showTransferDialog) {
        val currentConfig = appSettings.customStudioLayout ?: StudioTemplates.clonePillYouTube(context)
        TransferLayoutDialog(
            currentConfig = currentConfig.withExperienceFrom(appSettings),
            savedPresets = appSettings.savedStudioPresets,
            onImportConfig = { importedConfig ->
                val updated = importedConfig.applyTo(appSettings).copy(
                    customStudioLayout = importedConfig,
                    isCustomModeActive = true
                )
                onUpdateSettings(updated)
                dialogState.showTransferDialog = false
            },
            onSaveNewPreset = { name, config ->
                val newPreset = NamedStudioPreset(name = name, config = config)
                val updated = appSettings.savedStudioPresets.filter { it.name != name } + newPreset
                onUpdateSettings(appSettings.copy(savedStudioPresets = updated))
            },
            onDismiss = { dialogState.showTransferDialog = false }
        )
    }

    if (dialogState.showBackupDialog) {
        MorpheSettingsBackupDialog(
            currentSettings = appSettings,
            store = store,
            onApplySettings = { restoredSettings ->
                onUpdateSettings(restoredSettings)
            },
            onRefreshLibraryDefaults = { payload ->
                onUpdateFolderViewIsList(payload.folderViewTypeIsList)
                onUpdateFolderColumnCount(payload.folderColumnCount)
                onUpdateFolderSort(payload.folderSortMode, payload.folderSortAscending)
                onUpdateFolderGroupBy(payload.folderGroupBy)
                onUpdateVideoViewIsList(payload.globalVideoViewTypeIsList)
                onUpdateVideoColumnCount(payload.globalVideoColumnCount)
                onUpdateVideoSort(payload.globalVideoSortMode, payload.globalVideoSortAscending)
                onUpdateVideoGroupBy(payload.globalVideoGroupBy)
            },
            onDismiss = { dialogState.showBackupDialog = false }
        )
    }

    if (dialogState.showEqualizerPresetDialog) {
        val presetOptions = listOf(
            MorpheRadioOption("Flat", "Flat (Default)", "Standard balanced response across all frequencies"),
            MorpheRadioOption("Bass Boost", "Bass Boost", "Enhanced low-end sub-bass & warmth (+6dB at 31Hz)"),
            MorpheRadioOption("Vocal", "Vocal / Dialogue", "Crisp vocal clarity and speech intelligibility (+5dB at 500Hz-1kHz)"),
            MorpheRadioOption("Treble", "Treble Boost", "Airy high frequencies and acoustic brightness (+7dB at 16kHz)"),
            MorpheRadioOption("Rock", "Rock", "Punchy V-curve with pronounced bass and crisp highs"),
            MorpheRadioOption("Classical", "Classical", "Smooth natural frequency curve with warm low-mids"),
            MorpheRadioOption("Custom", "Custom (10-Band)", "User-defined gains configured in 10-Band Equalizer")
        )
        MorpheRadioChoiceDialog(
            title = "Audio Equalizer Preset",
            description = "Select your default audio equalizer sound signature.",
            options = presetOptions,
            selectedKey = appSettings.defaultEqualizerPreset,
            onSelect = { preset ->
                val newGains = AudioEqualizerPresets.getGainsForPreset(preset, appSettings.defaultAudioEqGains)
                onUpdateSettings(appSettings.copy(defaultEqualizerPreset = preset, defaultAudioEqGains = newGains))
                scope.launch {
                    store.saveEqualizerState(preset, newGains)
                }
                dialogState.showEqualizerPresetDialog = false
                Toast.makeText(context, "Equalizer set to $preset", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { dialogState.showEqualizerPresetDialog = false }
        )
    }

    if (dialogState.show10BandEqDialog) {
        MorpheAudioEqualizerDialog(
            initialPreset = appSettings.defaultEqualizerPreset,
            initialGains = appSettings.defaultAudioEqGains,
            onSave = { newPreset, newGains ->
                onUpdateSettings(appSettings.copy(defaultEqualizerPreset = newPreset, defaultAudioEqGains = newGains))
                scope.launch {
                    store.saveEqualizerState(newPreset, newGains)
                }
                dialogState.show10BandEqDialog = false
                Toast.makeText(context, "10-Band Equalizer saved ($newPreset)", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { dialogState.show10BandEqDialog = false }
        )
    }

    if (dialogState.showSubLanguageDialog) {
        val langOptions = listOf(
            MorpheRadioOption("auto", "Auto / System Language", "Automatically matches Android system language"),
            MorpheRadioOption("eng", "English", "English subtitle track preference"),
            MorpheRadioOption("spa", "Spanish (Español)", "Spanish subtitle track preference"),
            MorpheRadioOption("fra", "French (Français)", "French subtitle track preference"),
            MorpheRadioOption("deu", "German (Deutsch)", "German subtitle track preference"),
            MorpheRadioOption("jpn", "Japanese (日本語)", "Japanese subtitle track preference"),
            MorpheRadioOption("zho", "Chinese (中文)", "Chinese subtitle track preference"),
            MorpheRadioOption("hin", "Hindi (हिन्दी)", "Hindi subtitle track preference"),
            MorpheRadioOption("none", "None / Disabled", "Do not auto-select or display any subtitle track")
        )
        MorpheRadioChoiceDialog(
            title = "Preferred Subtitle Language",
            description = "Choose which embedded subtitle track to select automatically.",
            options = langOptions,
            selectedKey = appSettings.defaultSubtitleLanguage,
            onSelect = { langKey ->
                onUpdateSettings(appSettings.copy(defaultSubtitleLanguage = langKey))
                dialogState.showSubLanguageDialog = false
                Toast.makeText(context, "Language set to ${langKey.uppercase()}", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { dialogState.showSubLanguageDialog = false }
        )
    }

    if (dialogState.showSubFontSizeDialog) {
        val sizeOptions = listOf(
            MorpheRadioOption(30, "Small (30 pt)", "Compact typography for maximum screen view"),
            MorpheRadioOption(40, "Normal (40 pt)", "Standard balanced subtitle size (Default)"),
            MorpheRadioOption(55, "Large (55 pt)", "Prominent and easily readable text"),
            MorpheRadioOption(70, "Extra Large (70 pt)", "High-visibility large captions")
        )
        MorpheRadioChoiceDialog(
            title = "Subtitle Font Size",
            description = "Choose default rendering size for subtitle text.",
            options = sizeOptions,
            selectedKey = appSettings.subtitleFontSize,
            onSelect = { size ->
                onUpdateSettings(appSettings.copy(subtitleFontSize = size))
                dialogState.showSubFontSizeDialog = false
                Toast.makeText(context, "Font size set to ${size}pt", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { dialogState.showSubFontSizeDialog = false }
        )
    }

    if (dialogState.showSubColorDialog) {
        val currentSubColor = runCatching {
            Color(android.graphics.Color.parseColor(appSettings.subtitleTextColor))
        }.getOrDefault(Color.White)
        MaterialColorPickerDialog(
            title = "Subtitle Text Color",
            subtitle = "Choose a clear, high-contrast color for video subtitles.",
            initialHex = appSettings.subtitleTextColor,
            defaultColor = currentSubColor,
            previewMode = ColorPickerPreviewMode.SUBTITLE,
            onColorSelected = { selectedHex ->
                val colorToSave = if (selectedHex.isBlank()) "#FFFFFF" else selectedHex
                onUpdateSettings(appSettings.copy(subtitleTextColor = colorToSave))
                dialogState.showSubColorDialog = false
                Toast.makeText(context, "Subtitle color set to $colorToSave", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { dialogState.showSubColorDialog = false }
        )
    }

    if (dialogState.showSubPositionDialog) {
        val posOptions = listOf(
            MorpheRadioOption(100, "Bottom (100%)", "Standard placement at bottom edge (Default)"),
            MorpheRadioOption(90, "Slightly Raised (90%)", "Elevated slightly above playback controls"),
            MorpheRadioOption(50, "Center (50%)", "Centered in the middle of video frame"),
            MorpheRadioOption(0, "Top of Screen (0%)", "Docked to the top edge")
        )
        MorpheRadioChoiceDialog(
            title = "Vertical Position",
            description = "Choose default vertical screen position for subtitles.",
            options = posOptions,
            selectedKey = appSettings.subtitlePosition,
            onSelect = { pos ->
                onUpdateSettings(appSettings.copy(subtitlePosition = pos))
                dialogState.showSubPositionDialog = false
                Toast.makeText(context, "Vertical position set to $pos%", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { dialogState.showSubPositionDialog = false }
        )
    }

    if (dialogState.showSubMarginDialog) {
        val marginOptions = listOf(
            MorpheRadioOption(0, "0 px (Flush)", "Directly at the bottom boundary"),
            MorpheRadioOption(15, "15 px (Compact)", "Small padding above bottom border"),
            MorpheRadioOption(30, "30 px (Standard)", "Comfortable standard margin (Default)"),
            MorpheRadioOption(60, "60 px (Elevated)", "Extra clearance above edge"),
            MorpheRadioOption(100, "100 px (High)", "High spacing above control overlays")
        )
        MorpheRadioChoiceDialog(
            title = "Bottom Margin",
            description = "Pixel margin from screen edge for subtitles.",
            options = marginOptions,
            selectedKey = appSettings.subtitleMarginY,
            onSelect = { margin ->
                onUpdateSettings(appSettings.copy(subtitleMarginY = margin))
                dialogState.showSubMarginDialog = false
                Toast.makeText(context, "Margin set to ${margin}px", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { dialogState.showSubMarginDialog = false }
        )
    }

    if (dialogState.showSubProviderDialog) {
        val providerOptions = listOf(
            MorpheRadioOption("OpenSubtitles.org", "OpenSubtitles.org", "Standard XML-RPC & REST subtitles database"),
            MorpheRadioOption("OpenSubtitles.com", "OpenSubtitles.com", "New REST API v1 repository"),
            MorpheRadioOption("SubDL.com", "SubDL.com", "Extensive international movie & TV subtitle database"),
            MorpheRadioOption("YTS Subs", "YTS Subs", "Fast YIFY subtitle downloads")
        )
        MorpheRadioChoiceDialog(
            title = "Online Subtitle Provider",
            description = "Preferred search engine for online subtitle downloads.",
            options = providerOptions,
            selectedKey = appSettings.subtitleDefaultProvider,
            onSelect = { provider ->
                onUpdateSettings(appSettings.copy(subtitleDefaultProvider = provider))
                dialogState.showSubProviderDialog = false
                Toast.makeText(context, "Default provider set to $provider", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { dialogState.showSubProviderDialog = false }
        )
    }

    if (dialogState.showAspectModeDialog) {
        val aspectOptions = listOf(
            MorpheRadioOption("FIT", "Fit to Screen", "Preserves aspect ratio, fits entirely within display (Default)"),
            MorpheRadioOption("CROP", "Crop / Zoom to Fill", "Fills entire screen without black bars, cropped edges"),
            MorpheRadioOption("STRETCH", "Stretch to Fill", "Stretches video to fill all screen dimensions"),
            MorpheRadioOption("ORIGINAL", "100% Original", "Display at native 1:1 pixel resolution"),
            MorpheRadioOption("16:9", "16:9 Widescreen", "Forces widescreen 16:9 aspect ratio"),
            MorpheRadioOption("4:3", "4:3 Classic TV", "Forces classic television 4:3 aspect ratio"),
            MorpheRadioOption("21:9", "21:9 Ultrawide Cinema", "Forces cinematic 21:9 ultrawide aspect ratio")
        )
        MorpheRadioChoiceDialog(
            title = "Default Aspect Ratio",
            description = "Select initial aspect ratio scaling mode.",
            options = aspectOptions,
            selectedKey = appSettings.defaultAspectMode,
            onSelect = { mode ->
                onUpdateSettings(appSettings.copy(defaultAspectMode = mode))
                dialogState.showAspectModeDialog = false
                Toast.makeText(context, "Aspect ratio set to $mode", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { dialogState.showAspectModeDialog = false }
        )
    }

    if (dialogState.showSpeedDialog) {
        val speedOptions = listOf(
            MorpheRadioOption(0.25f, "0.25x (Quarter Speed)", "Super slow-motion playback"),
            MorpheRadioOption(0.5f, "0.5x (Half Speed)", "Slow-motion study"),
            MorpheRadioOption(0.75f, "0.75x", "Moderate slow playback"),
            MorpheRadioOption(1.0f, "1.0x (Normal)", "Standard native playback speed (Default)"),
            MorpheRadioOption(1.25f, "1.25x", "Slightly accelerated"),
            MorpheRadioOption(1.5f, "1.5x", "Fast playback (1.5x)"),
            MorpheRadioOption(1.75f, "1.75x", "High speed"),
            MorpheRadioOption(2.0f, "2.0x", "Double speed (2x)"),
            MorpheRadioOption(2.5f, "2.5x", "Very fast skimming (2.5x)"),
            MorpheRadioOption(3.0f, "3.0x", "Triple speed swift preview (3x)")
        )
        MorpheRadioChoiceDialog(
            title = "Default Playback Speed",
            description = "Select default playback rate when launching videos.",
            options = speedOptions,
            selectedKey = appSettings.defaultPlaybackSpeed,
            onSelect = { spd ->
                onUpdateSettings(appSettings.copy(defaultPlaybackSpeed = spd))
                dialogState.showSpeedDialog = false
                Toast.makeText(context, "Default speed set to ${spd}x", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { dialogState.showSpeedDialog = false }
        )
    }

    if (dialogState.showAudioLanguageDialog) {
        val audioLangOptions = listOf(
            MorpheRadioOption("auto", "Auto / System Match", "Automatically select audio matching device system locale"),
            MorpheRadioOption("eng", "English (eng)", "Priority for English soundtrack"),
            MorpheRadioOption("jpn", "Japanese (jpn)", "Priority for Japanese soundtrack"),
            MorpheRadioOption("spa", "Spanish (spa)", "Priority for Spanish soundtrack"),
            MorpheRadioOption("hin", "Hindi (hin)", "Priority for Hindi soundtrack"),
            MorpheRadioOption("fra", "French (fra/fre)", "Priority for French soundtrack"),
            MorpheRadioOption("deu", "German (deu/ger)", "Priority for German soundtrack"),
            MorpheRadioOption("kor", "Korean (kor)", "Priority for Korean soundtrack"),
            MorpheRadioOption("zho", "Chinese (zho/chi)", "Priority for Chinese soundtrack")
        )
        MorpheRadioChoiceDialog(
            title = "Preferred Audio Language",
            description = "Default language priority for videos with multiple audio tracks.",
            options = audioLangOptions,
            selectedKey = appSettings.defaultAudioLanguage,
            onSelect = { langKey ->
                onUpdateSettings(appSettings.copy(defaultAudioLanguage = langKey))
                dialogState.showAudioLanguageDialog = false
                Toast.makeText(context, "Audio track priority set to ${langKey.uppercase()}", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { dialogState.showAudioLanguageDialog = false }
        )
    }

    if (dialogState.showSubBackgroundOpacityDialog) {
        val opacityOptions = listOf(
            MorpheRadioOption(0, "None (0% - Transparent)", "Clean frameless text over video (Default)"),
            MorpheRadioOption(25, "Subtle (25% Opacity)", "Light dark tint behind subtitles"),
            MorpheRadioOption(50, "Medium (50% Opacity)", "Balanced semi-dark scrim for bright scenes"),
            MorpheRadioOption(75, "High (75% Opacity)", "High-contrast dark box"),
            MorpheRadioOption(100, "Solid (100% Opacity)", "Solid pure black background box")
        )
        MorpheRadioChoiceDialog(
            title = "Subtitle Background Box",
            description = "Choose background scrim opacity behind subtitle lines for readability.",
            options = opacityOptions,
            selectedKey = appSettings.subtitleBackgroundOpacity,
            onSelect = { opacity ->
                onUpdateSettings(appSettings.copy(subtitleBackgroundOpacity = opacity))
                dialogState.showSubBackgroundOpacityDialog = false
                Toast.makeText(context, "Background opacity set to $opacity%", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { dialogState.showSubBackgroundOpacityDialog = false }
        )
    }

    if (dialogState.showSubAssOverrideDialog) {
        val overrideOptions = listOf(
            MorpheRadioOption("force", "Force Player Styles (Default)", "Applies player font size, text color, and bottom margins over subtitle styles"),
            MorpheRadioOption("strip", "Strip All Formatting", "Strips embedded styling and position tags, forcing subtitles cleanly to bottom"),
            MorpheRadioOption("no", "Preserve Original Styles", "Preserves exact embedded fansub scripts, fonts, colors, and positioning")
        )
        MorpheRadioChoiceDialog(
            title = "Override Subtitle Styles",
            description = "Choose how FreedomPlayer handles embedded styles in .ass/.ssa files.",
            options = overrideOptions,
            selectedKey = appSettings.subtitleAssOverride,
            onSelect = { mode ->
                onUpdateSettings(appSettings.copy(subtitleAssOverride = mode))
                dialogState.showSubAssOverrideDialog = false
                Toast.makeText(context, "Subtitle style mode updated", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { dialogState.showSubAssOverrideDialog = false }
        )
    }

    if (dialogState.showSubEncodingDialog) {
        val encOptions = listOf(
            MorpheRadioOption("auto", "Auto Detect / UTF-8 (Default)", "Standard UTF-8 encoding with automatic charset detection"),
            MorpheRadioOption("windows-1256", "Arabic (Windows-1256)", "Windows Arabic code page"),
            MorpheRadioOption("windows-1251", "Cyrillic (Windows-1251)", "Windows Russian/Cyrillic code page"),
            MorpheRadioOption("windows-1253", "Greek (Windows-1253)", "Windows Greek code page"),
            MorpheRadioOption("shift_jis", "Japanese (Shift-JIS)", "Japanese Shift-JIS encoding"),
            MorpheRadioOption("gbk", "Chinese (GBK)", "Simplified Chinese GBK encoding"),
            MorpheRadioOption("iso-8859-1", "Western European (Latin-1)", "ISO-8859-1 Western European")
        )
        MorpheRadioChoiceDialog(
            title = "Subtitle Character Encoding",
            description = "Select codepage for non-UTF-8 external subtitle files to prevent garbled text.",
            options = encOptions,
            selectedKey = appSettings.subtitleEncoding,
            onSelect = { enc ->
                onUpdateSettings(appSettings.copy(subtitleEncoding = enc))
                dialogState.showSubEncodingDialog = false
                Toast.makeText(context, "Subtitle encoding set to $enc", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { dialogState.showSubEncodingDialog = false }
        )
    }

    if (dialogState.showHwdecDialog) {
        val hwdecOptions = listOf(
            MorpheRadioOption("mediacodec", "HW (Direct Surface - Recommended)", "Lowest latency direct-to-surface rendering; butter-smooth 4K/60/120fps & lowest battery"),
            MorpheRadioOption("mediacodec-copy", "HW+ (Hardware Copy)", "Hardware accelerated decoding with support for subtitles, shaders, and video filters"),
            MorpheRadioOption("sw", "SW (Software Decoding)", "CPU-based decoding • Maximum compatibility for damaged or unsupported codecs")
        )
        MorpheRadioChoiceDialog(
            title = "Hardware Decoding Profile",
            description = "Configure the hardware video decoding engine.",
            options = hwdecOptions,
            selectedKey = appSettings.hardwareDecodingProfile,
            onSelect = { profile ->
                onUpdateSettings(appSettings.copy(hardwareDecodingProfile = profile))
                dialogState.showHwdecDialog = false
                val label = when (profile) {
                    "mediacodec" -> "HW (Direct Surface)"
                    "mediacodec-copy" -> "HW+ (Hardware Copy)"
                    "sw" -> "SW (Software)"
                    else -> "HW (Direct Surface)"
                }
                Toast.makeText(context, "Decoder set to $label", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { dialogState.showHwdecDialog = false }
        )
    }

    if (dialogState.showHdrModeDialog) {
        val hdrOptions = listOf(
            MorpheRadioOption("auto", "Auto (Dynamic Adaptive - Recommended)", "Automatically switches display to HDR on HDR videos; falls back to tone-mapped SDR"),
            MorpheRadioOption("hdr", "Always HDR (Force HDR Mode)", "Forces window HDR mode and 10-bit surface on HDR-capable displays for maximum dynamic range"),
            MorpheRadioOption("sdr", "SDR Only (Disable HDR)", "Forces high-accuracy tone-mapping to standard dynamic range; prevents blinding peak brightness")
        )
        MorpheRadioChoiceDialog(
            title = "HDR Video Output Mode",
            description = "Control High Dynamic Range (HDR) display output and tone-mapping.",
            options = hdrOptions,
            selectedKey = appSettings.hdrMode,
            onSelect = { mode ->
                onUpdateSettings(appSettings.copy(hdrMode = mode))
                dialogState.showHdrModeDialog = false
                val label = when (mode) {
                    "hdr" -> "Always HDR"
                    "sdr" -> "SDR Only"
                    else -> "Auto"
                }
                Toast.makeText(context, "HDR mode set to $label", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { dialogState.showHdrModeDialog = false }
        )
    }

    if (dialogState.showLogLevelDialog) {
        val logOptions = listOf(
            MorpheRadioOption("warn", "Warn (Default)", "Clean logging: records only warnings and critical errors"),
            MorpheRadioOption("error", "Error", "Minimal logging: reports only fatal errors"),
            MorpheRadioOption("info", "Info", "Verbose logging: playback lifecycle and stream demux events"),
            MorpheRadioOption("debug", "Debug", "Maximum diagnostic trace: full MPV engine output")
        )
        MorpheRadioChoiceDialog(
            title = "MPV Engine Log Level",
            description = "Configure console log verbosity for video engine debugging.",
            options = logOptions,
            selectedKey = appSettings.mpvLogLevel,
            onSelect = { lvl ->
                onUpdateSettings(appSettings.copy(mpvLogLevel = lvl))
                dialogState.showLogLevelDialog = false
                Toast.makeText(context, "Log level set to $lvl", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { dialogState.showLogLevelDialog = false }
        )
    }

    if (dialogState.showClearSubCacheDialog) {
        MorpheConfirmationDialog(
            title = "Clear Subtitle Cache?",
            message = "This will remove all temporarily downloaded online subtitle files. Saved external subtitles in your library folders will not be affected.",
            confirmButtonText = "CLEAR CACHE",
            isDestructive = true,
            onConfirm = {
                scope.launch(Dispatchers.IO) {
                    try {
                        val subCache = java.io.File(context.cacheDir, "subtitles")
                        if (subCache.exists()) subCache.deleteRecursively()
                    } catch (e: Exception) {
                        android.util.Log.w("SettingsScreen", "Failed to delete subtitle cache", e)
                    }
                    withContext(Dispatchers.Main) {
                        Toast.makeText(context, "Subtitle cache cleared", Toast.LENGTH_SHORT).show()
                    }
                }
            },
            onDismiss = { dialogState.showClearSubCacheDialog = false }
        )
    }

    if (dialogState.showResetSettingsDialog) {
        MorpheConfirmationDialog(
            title = "Reset All Settings?",
            message = "This will restore all player, layout, subtitle, gesture, and library preferences to their factory defaults, and clear Watch History and Bookmarks. Saved custom presets will be preserved.",
            confirmButtonText = "RESTORE DEFAULTS",
            isDestructive = true,
            onConfirm = {
                val defaultPreset = StudioTemplates.clonePillYouTube(context)
                val preservedPresets = store.getSavedStudioPresets().ifEmpty { appSettings.savedStudioPresets }
                val cleanSettings = defaultPreset.applyTo(AppSettings()).copy(
                    customStudioLayout = defaultPreset,
                    activePresetName = StudioTemplates.DEFAULT_PRESET_NAME,
                    isCustomModeActive = true,
                    savedStudioPresets = preservedPresets
                )
                onUpdateSettings(cleanSettings)
                scope.launch {
                    store.clearAllHistoryAndBookmarks()
                    runCatching {
                        val clazz = Class.forName("com.freedom.player.feature.networkstorage.NetworkStorageManager")
                        val getInst = clazz.getMethod("getInstance", android.content.Context::class.java)
                        val inst = getInst.invoke(null, context)
                        clazz.getMethod("clearAllWatchStates").invoke(inst)
                        clazz.getMethod("clearNetworkCacheAndMemory").invoke(inst)
                        clazz.getMethod("resetNetworkViewPreferences").invoke(inst)
                    }
                }
                dialogState.showResetSettingsDialog = false
                Toast.makeText(context, "All settings restored to factory defaults", Toast.LENGTH_LONG).show()
            },
            onDismiss = { dialogState.showResetSettingsDialog = false }
        )
    }

    if (dialogState.showResetCustomLayoutDialog) {
        MorpheConfirmationDialog(
            title = "Reset Custom Layout?",
            message = "Are you sure you want to reset your Mode 5 custom layout back to ${StudioTemplates.DEFAULT_PRESET_NAME} default? All customized button tokens will be reverted.",
            confirmButtonText = "RESET TO DEFAULT",
            isDestructive = true,
            onConfirm = {
                val resetLayout = StudioTemplates.clonePillYouTube(context)
                onUpdateSettings(appSettings.copy(customStudioLayout = resetLayout, activePresetName = StudioTemplates.DEFAULT_PRESET_NAME))
                Toast.makeText(context, "Layout reset to ${StudioTemplates.DEFAULT_PRESET_NAME}", Toast.LENGTH_SHORT).show()
                dialogState.showResetCustomLayoutDialog = false
            },
            onDismiss = { dialogState.showResetCustomLayoutDialog = false }
        )
    }

    if (dialogState.showAnimationScaleDialog) {
        val animOptions = listOf(
            MorpheRadioOption("0.0", "Off (Instant / 0x)", "Disables all UI animations for instantaneous screen switches"),
            MorpheRadioOption("0.5", "Snappy (0.5x)", "Accelerated motion for lightning-fast responsiveness"),
            MorpheRadioOption("1.0", "Default (1.0x)", "Standard smooth Android and Material Design motion"),
            MorpheRadioOption("1.5", "Relaxed (1.5x)", "More pronounced, cinematic easing"),
            MorpheRadioOption("2.0", "Slow (2.0x)", "Slower transitions for inspecting animations")
        )
        val currentScaleStr = if (appSettings.animationScale == 0f) "0.0" else if (appSettings.animationScale == 0.5f) "0.5" else if (appSettings.animationScale == 1.5f) "1.5" else if (appSettings.animationScale == 2.0f) "2.0" else "1.0"
        MorpheRadioChoiceDialog(
            title = "UI Animation Scale",
            description = "Adjust global animation speed and duration across all screens.",
            options = animOptions,
            selectedKey = currentScaleStr,
            onSelect = { scaleStr ->
                val scale = scaleStr.toFloatOrNull() ?: 1.0f
                onUpdateSettings(appSettings.copy(animationScale = scale))
                dialogState.showAnimationScaleDialog = false
                Toast.makeText(context, "Animation scale set to ${scaleStr}x", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { dialogState.showAnimationScaleDialog = false }
        )
    }

    if (dialogState.showRefreshRateDialog) {
        val refreshOptions = listOf(
            MorpheRadioOption("auto", "Default (System Auto)", "Allow Android display manager to dynamically adjust rate"),
            MorpheRadioOption("high", "Peak High (90Hz / 120Hz)", "Forces highest available display refresh rate for ultra-smooth scrolling and scrubbing"),
            MorpheRadioOption("low", "Standard (60Hz)", "Caps display to standard 60Hz to conserve battery")
        )
        MorpheRadioChoiceDialog(
            title = "Display Refresh Rate",
            description = "Choose screen refresh rate policy for FreedomPlayer.",
            options = refreshOptions,
            selectedKey = appSettings.displayRefreshRateMode,
            onSelect = { mode ->
                onUpdateSettings(appSettings.copy(displayRefreshRateMode = mode))
                dialogState.showRefreshRateDialog = false
                Toast.makeText(context, "Display refresh rate set to $mode", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { dialogState.showRefreshRateDialog = false }
        )
    }

    if (dialogState.showLoopModeDialog) {
        val loopOptions = listOf(
            MorpheRadioOption("OFF", "Off (Default)", "Stop or advance to next video normally"),
            MorpheRadioOption("SINGLE", "Repeat Current Video", "Continuously replay the active video"),
            MorpheRadioOption("PLAYLIST", "Repeat Folder / Playlist", "Loop through all videos in the active folder")
        )
        MorpheRadioChoiceDialog(
            title = "Default Repeat Mode",
            description = "Choose playback loop behavior.",
            options = loopOptions,
            selectedKey = appSettings.defaultLoopMode,
            onSelect = { loop ->
                onUpdateSettings(appSettings.copy(defaultLoopMode = loop))
                dialogState.showLoopModeDialog = false
                Toast.makeText(context, "Repeat mode set to $loop", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { dialogState.showLoopModeDialog = false }
        )
    }

    if (dialogState.showVideoAdjustDialog) {
        MorpheVideoAdjustDialog(
            initialFilterPreset = appSettings.defaultVideoFilterPreset,
            initialBrightness = appSettings.defaultVideoBrightness,
            initialContrast = appSettings.defaultVideoContrast,
            initialSaturation = appSettings.defaultVideoSaturation,
            initialGamma = appSettings.defaultVideoGamma,
            initialSharpen = appSettings.defaultVideoSharpen,
            initialFilmGrain = appSettings.defaultVideoFilmGrain,
            initialDenoise = appSettings.defaultVideoDenoise,
            initialDeband = appSettings.defaultVideoDeband,
            onSave = { fp, br, ct, sa, gm, sh, fg, dn, db ->
                onUpdateSettings(
                    appSettings.copy(
                        defaultVideoFilterPreset = fp,
                        defaultVideoBrightness = br,
                        defaultVideoContrast = ct,
                        defaultVideoSaturation = sa,
                        defaultVideoGamma = gm,
                        defaultVideoSharpen = sh,
                        defaultVideoFilmGrain = fg,
                        defaultVideoDenoise = dn,
                        defaultVideoDeband = db
                    )
                )
                dialogState.showVideoAdjustDialog = false
                Toast.makeText(context, "Video adjustment defaults saved", Toast.LENGTH_SHORT).show()
            },
            onDismiss = { dialogState.showVideoAdjustDialog = false }
        )
    }

    if (dialogState.showFCastReceiverDialog) {
        FCastReceiverModal(
            privacyMode = appSettings.privacyMode,
            receiverEnabled = appSettings.fcastReceiverEnabled,
            backgroundListenEnabled = appSettings.fcastReceiverBackground,
            deviceName = appSettings.fcastDeviceName,
            onToggleReceiverEnabled = { enabled ->
                onUpdateSettings(appSettings.copy(fcastReceiverEnabled = enabled))
            },
            onToggleBackgroundListen = { enabled ->
                onUpdateSettings(appSettings.copy(fcastReceiverBackground = enabled))
            },
            onUpdateDeviceName = { newName ->
                onUpdateSettings(appSettings.copy(fcastDeviceName = newName))
            },
            onDismiss = { dialogState.showFCastReceiverDialog = false }
        )
    }

    if (dialogState.showFCastDeviceNameDialog) {
        FCastDeviceNameDialog(
            currentName = appSettings.fcastDeviceName,
            onSave = { newName ->
                onUpdateSettings(appSettings.copy(fcastDeviceName = newName))
                dialogState.showFCastDeviceNameDialog = false
            },
            onDismiss = { dialogState.showFCastDeviceNameDialog = false }
        )
    }

}

@Composable
fun FCastDeviceNameDialog(
    currentName: String,
    onSave: (String) -> Unit,
    onDismiss: () -> Unit
) {
    val colors = LocalFreedomColors.current
    var text by remember(currentName) {
        mutableStateOf(currentName.ifBlank { "FreedomPlayer (${android.os.Build.MODEL})" })
    }

    val onAccentColor = com.freedom.player.core.ui.contrastTextOn(colors.accent)

    Dialog(onDismissRequest = onDismiss) {
        Box(
            modifier = Modifier
                .widthIn(max = 380.dp)
                .fillMaxWidth(0.92f)
                .clip(RoundedCornerShape(28.dp))
                .background(colors.surfaceContainerHigh)
                .border(1.dp, colors.outlineVariant, RoundedCornerShape(28.dp))
                .padding(22.dp)
        ) {
            Column {
                BasicText(
                    text = "Cast Device Display Name",
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis,
                    style = TextStyle(
                        color = colors.text,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                )
                Spacer(modifier = Modifier.height(4.dp))
                BasicText(
                    text = "Name visible to other devices on the Wi-Fi network",
                    style = TextStyle(
                        color = colors.onSurfaceVariant,
                        fontSize = 12.sp
                    )
                )
                Spacer(modifier = Modifier.height(14.dp))

                BasicTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    textStyle = TextStyle(
                        color = colors.text,
                        fontSize = 14.sp
                    ),
                    cursorBrush = SolidColor(colors.accent),
                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                    keyboardActions = KeyboardActions(onDone = {
                        onSave(text.trim())
                    }),
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(14.dp))
                        .background(colors.text.copy(alpha = 0.06f))
                        .border(1.dp, colors.outlineVariant, RoundedCornerShape(14.dp))
                        .padding(horizontal = 12.dp, vertical = 10.dp)
                )

                Spacer(modifier = Modifier.height(18.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    Box(
                        modifier = Modifier
                            .touchTarget(minHeight = 48.dp)
                            .clip(RoundedCornerShape(50))
                            .clickable { onDismiss() }
                            .padding(horizontal = 16.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            text = "Cancel",
                            maxLines = 1,
                            style = TextStyle(
                                color = colors.onSurfaceVariant,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium
                            )
                        )
                    }
                    Spacer(modifier = Modifier.width(8.dp))
                    Box(
                        modifier = Modifier
                            .touchTarget(minHeight = 48.dp)
                            .clip(RoundedCornerShape(50))
                            .background(colors.accent)
                            .clickable { onSave(text.trim()) }
                            .padding(horizontal = 20.dp, vertical = 8.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            text = "Save",
                            maxLines = 1,
                            style = TextStyle(
                                color = onAccentColor,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }
                }
            }
        }
    }
}
