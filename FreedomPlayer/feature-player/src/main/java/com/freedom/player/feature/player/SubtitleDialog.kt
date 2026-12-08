package com.freedom.player.feature.player


import android.content.res.Configuration
import android.os.Environment
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import kotlin.math.roundToInt
import com.freedom.player.core.data.MediaLibraryStore
import com.freedom.player.core.ui.LocalFreedomColors
import `is`.xyz.mpv.MPVLib
import kotlinx.coroutines.launch
import java.io.File
import kotlin.math.roundToInt


/**
 * 1:1 MX Player Pro Parity Transparent Subtitle Side Panel.
 * Overlays seamlessly on the right side of the screen over the active video without any vertical clipping.
 */
@Composable
fun SubtitleDialogOverlay(
    state: PlayerState,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val config = LocalConfiguration.current
    val isLandscape = config.orientation == Configuration.ORIENTATION_LANDSCAPE
    val colors = LocalFreedomColors.current
    val store = remember { MediaLibraryStore(context) }

    var panelPage by remember { mutableStateOf(SubtitlePanelPage.ROOT) }

    // Dialog popups spawned from the panel
    var showOnlineSearchDialog by remember { mutableStateOf(false) }
    var showOpenFileDialog by remember { mutableStateOf(false) }
    var showSyncDialog by remember { mutableStateOf(false) }
    var showSpeedDialog by remember { mutableStateOf(false) }

    // Customization state (unified single source of truth via state.effectiveSettings)
    val settings = state.effectiveSettings
    val alignmentLabel = when (settings.subtitleAlignment.lowercase()) {
        "left" -> "Left"
        "right" -> "Right"
        else -> "Center"
    }
    var advancedExpanded by remember { mutableStateOf(false) }

    // Subtitle Speed state
    var subSpeedMultiplier by remember { mutableStateOf(1.0) }

    // Fullscreen transparent container
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Transparent),
        contentAlignment = Alignment.CenterEnd
    ) {
        // Scrim over the left video surface - tap to dismiss
        Box(
            modifier = Modifier
                .fillMaxSize()
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onDismiss
                )
        )

        // Sliding Right Panel (Translucent Obsidian Frosted Glass)
        Box(
            modifier = Modifier
                .fillMaxHeight()
                .widthIn(min = 320.dp, max = 420.dp)
                .fillMaxWidth(if (isLandscape) 0.40f else 0.82f)
                .clip(RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp))
                .background(Color(0xFF0D111A).copy(alpha = 0.82f), RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp))
                .border(1.dp, colors.outlineVariant, RoundedCornerShape(topStart = 24.dp, bottomStart = 24.dp))
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null
                ) {}
                .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Vertical + WindowInsetsSides.End))
                .padding(horizontal = 24.dp, vertical = 20.dp)
        ) {
            when (panelPage) {
                SubtitlePanelPage.ROOT -> {
                    SubtitleRootMenu(
                        state = state,
                        onOpenClick = { showOpenFileDialog = true },
                        onOnlineClick = { showOnlineSearchDialog = true },
                        onSyncClick = { showSyncDialog = true },
                        onSpeedClick = { showSpeedDialog = true },
                        onCustomizationClick = { panelPage = SubtitlePanelPage.CUSTOMIZATION }
                    )
                }
                SubtitlePanelPage.CUSTOMIZATION -> {
                    SubtitleCustomizationMenu(
                        onBack = { panelPage = SubtitlePanelPage.ROOT },
                        fontSize = settings.subtitleFontSize.toFloat(),
                        onFontSizeChange = { size ->
                            state.updateSubtitleSettings { it.copy(subtitleFontSize = size.roundToInt().coerceIn(16, 72)) }
                        },
                        scale = (settings.subtitleScale * 100f).roundToInt(),
                        onScaleChange = { sc ->
                            state.updateSubtitleSettings { it.copy(subtitleScale = (sc / 100f).coerceIn(0.5f, 2.0f)) }
                        },
                        subPosition = settings.subtitlePosition,
                        onSubPositionChange = { pos ->
                            state.updateSubtitleSettings { it.copy(subtitlePosition = pos.coerceIn(0, 100)) }
                        },
                        bottomMargin = settings.subtitleMarginY,
                        onBottomMarginChange = { margin ->
                            state.updateSubtitleSettings { it.copy(subtitleMarginY = margin.coerceIn(0, 150)) }
                        },
                        isBold = settings.subtitleBold,
                        onBoldChange = { bold ->
                            state.updateSubtitleSettings { it.copy(subtitleBold = bold) }
                        },
                        colorHex = settings.subtitleTextColor,
                        onColorHexChange = { hex ->
                            state.updateSubtitleSettings { it.copy(subtitleTextColor = hex) }
                        },
                        borderEnabled = settings.subtitleBorderEnabled,
                        onBorderEnabledChange = { en ->
                            state.updateSubtitleSettings { it.copy(subtitleBorderEnabled = en) }
                        },
                        borderSize = settings.subtitleBorderSize,
                        onBorderSizeChange = { bs ->
                            state.updateSubtitleSettings { it.copy(subtitleBorderSize = bs.coerceIn(1, 6)) }
                        },
                        alignment = alignmentLabel,
                        onAlignmentChange = { align ->
                            state.updateSubtitleSettings { it.copy(subtitleAlignment = align.lowercase()) }
                        },
                        fitSubtitles = settings.subtitleFitToVideo,
                        onFitSubtitlesChange = { fit ->
                            state.updateSubtitleSettings { it.copy(subtitleFitToVideo = fit) }
                        },
                        liftSubtitlesAboveControls = settings.liftSubtitlesAboveControls,
                        onLiftSubtitlesAboveControlsChange = { lift ->
                            state.updateSubtitleSettings { it.copy(liftSubtitlesAboveControls = lift) }
                        },
                        liftMode = settings.subtitleLiftMode,
                        onLiftModeChange = { mode ->
                            state.updateSubtitleSettings { it.copy(subtitleLiftMode = mode) }
                        },
                        manualLiftAmount = settings.subtitleManualLiftAmount,
                        onManualLiftAmountChange = { amount ->
                            state.updateSubtitleSettings { it.copy(subtitleManualLiftAmount = amount.coerceIn(0, 250)) }
                        },
                        backgroundOpacity = settings.subtitleBackgroundOpacity,
                        onBackgroundOpacityChange = { op ->
                            state.updateSubtitleSettings { it.copy(subtitleBackgroundOpacity = op.coerceIn(0, 100)) }
                        },
                        boxStyle = settings.subtitleBoxStyle,
                        onBoxStyleChange = { style ->
                            state.updateSubtitleSettings { cur ->
                                val nextOpacity = if (style == SubtitleStyleEngine.BOX_STYLE_PILL && cur.subtitleBackgroundOpacity == 0) 32 else cur.subtitleBackgroundOpacity
                                cur.copy(subtitleBoxStyle = style, subtitleBackgroundOpacity = nextOpacity)
                            }
                        },
                        pillRadiusPercent = settings.subtitlePillRadiusPercent,
                        onPillRadiusPercentChange = { radius ->
                            state.updateSubtitleSettings { it.copy(subtitlePillRadiusPercent = radius.coerceIn(0, 50)) }
                        },
                        assOverride = settings.subtitleAssOverride,
                        onAssOverrideChange = { mode ->
                            state.updateSubtitleSettings { it.copy(subtitleAssOverride = mode) }
                        },
                        shadowEnabled = settings.subtitleShadowEnabled,
                        onShadowEnabledChange = { sh ->
                            state.updateSubtitleSettings { it.copy(subtitleShadowEnabled = sh) }
                        },
                        advancedExpanded = advancedExpanded,
                        onAdvancedToggle = { advancedExpanded = !advancedExpanded }
                    )
                }
            }
        }
    }

    // Modal Dialog 1: Get Subtitles Online (Screenshot 3 Parity)
    if (showOnlineSearchDialog) {
        OnlineSubtitleSearchDialog(
            initialQuery = sanitizeVideoTitle(state.videoTitle),
            onDismiss = { showOnlineSearchDialog = false },
            onApplySubtitle = { item ->
                scope.launch {
                    val success = downloadAndApplySubtitle(context, item, state)
                    if (success) {
                        state.showToast("Subtitle loaded: ${item.language}")
                        showOnlineSearchDialog = false
                        onDismiss()
                    } else {
                        state.showToast("Failed to download subtitle")
                    }
                }
            },
            onDownloadSubtitle = { item ->
                scope.launch {
                    val success = downloadSubtitleOnly(context, item, state)
                    if (success) {
                        state.showToast("Subtitle saved to Downloads/FreedomSubtitles")
                    } else {
                        state.showToast("Failed to save subtitle")
                    }
                }
            }
        )
    }

    // Modal Dialog 2: Open Subtitle File (Screenshot 2 Parity)
    if (showOpenFileDialog) {
        LocalSubtitleBrowserDialog(
            initialPath = state.videoPath?.let { File(it).parent } ?: Environment.getExternalStorageDirectory().absolutePath,
            onDismiss = { showOpenFileDialog = false },
            onSelectFile = { file ->
                MPVLib.command(arrayOf("sub-add", file.absolutePath, "select"))
                state.subtitlesEnabled = true
                state.lastLoadedSubtitlePath = file.absolutePath
                state.showToast("Loaded: ${file.name}")
                showOpenFileDialog = false
                onDismiss()
            },
            onBrowseSystem = {
                showOpenFileDialog = false
                onDismiss()
                state.requestExternalSubtitle = true
            }
        )
    }

    // Modal Dialog 3: Synchronization (Delay / Advance)
    if (showSyncDialog) {
        SubtitleSyncDialog(
            currentDelaySec = state.subDelaySec,
            onAdjust = { delta -> state.adjustSubDelay(delta) },
            onReset = { state.resetSubDelay() },
            onDismiss = { showSyncDialog = false }
        )
    }

    // Modal Dialog 4: Subtitle Speed
    if (showSpeedDialog) {
        SubtitleSpeedDialog(
            currentSpeed = subSpeedMultiplier,
            onSpeedChange = { spd ->
                subSpeedMultiplier = (spd * 100.0).roundToInt() / 100.0
                MPVLib.setPropertyDouble("sub-speed", subSpeedMultiplier)
                state.showToast("Sub Speed: ${subSpeedMultiplier}x")
            },
            onReset = {
                subSpeedMultiplier = 1.0
                MPVLib.setPropertyDouble("sub-speed", 1.0)
                state.showToast("Sub Speed reset (1.0x)")
            },
            onDismiss = { showSpeedDialog = false }
        )
    }
}


/**
 * Root Subtitle Side Panel Menu (Screenshot 1 Parity).
 */
@Composable
internal fun SubtitleRootMenu(
    state: PlayerState,
    onOpenClick: () -> Unit,
    onOnlineClick: () -> Unit,
    onSyncClick: () -> Unit,
    onSpeedClick: () -> Unit,
    onCustomizationClick: () -> Unit
) {
    val colors = LocalFreedomColors.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(22.dp)
    ) {
        // Title Row with Quick Toggle
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicText(
                "Subtitle",
                style = TextStyle(color = Color.White, fontSize = 21.sp, fontWeight = FontWeight.Bold)
            )

            // Active / Off Pill
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (state.subtitlesEnabled) colors.accent.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.10f))
                    .border(1.dp, if (state.subtitlesEnabled) colors.accent.copy(alpha = 0.6f) else Color.White.copy(alpha = 0.2f), RoundedCornerShape(12.dp))
                    .clickable {
                        state.toggleSubtitlesVisibility()
                    }
                    .padding(horizontal = 10.dp, vertical = 4.dp)
            ) {
                BasicText(
                    text = if (state.subtitlesEnabled) "Active" else "Off",
                    style = TextStyle(
                        color = if (state.subtitlesEnabled) colors.accent else Color.White.copy(alpha = 0.6f),
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                )
            }
        }

        Spacer(Modifier.height(4.dp))

        // Menu Items List (1:1 MX Player Layout)
        SubtitleMenuItem(label = "Open", onClick = onOpenClick)
        SubtitleMenuItem(label = "Online subtitles", onClick = onOnlineClick)
        SubtitleMenuItem(label = "Synchronization", onClick = onSyncClick)
        SubtitleMenuItem(label = "Speed", onClick = onSpeedClick)
        SubtitleMenuItem(label = "Customization", onClick = onCustomizationClick)
    }
}

