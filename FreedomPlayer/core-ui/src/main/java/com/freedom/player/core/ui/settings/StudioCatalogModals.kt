package com.freedom.player.core.ui.settings

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import com.freedom.player.core.ui.components.touchTarget
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.freedom.player.core.data.*
import com.freedom.player.core.ui.LocalFreedomColors


/**
 * Action & Structures Catalog Modal Bottom Sheet (Option B).
 * Slides up smoothly from the bottom with 3 categorized tabs.
 */
@Composable
internal fun StudioCatalogBottomSheet(
    zoneName: String,
    activeZoneId: String = StudioZoneId.TOP_HEADER,
    currentTokens: List<StudioToken> = emptyList(),
    existingTokenIds: Set<String> = emptySet(),
    existingScrimIds: Set<String> = emptySet(),
    currentAnimationMode: String = "fade",
    isAmbientGlowActive: Boolean = false,
    isAtmosphereContrastActive: Boolean = true,
    onDismiss: () -> Unit,
    onAddToken: (StudioToken) -> Unit,
    onAddScrim: (String) -> Unit = {},
    onOpenControlsAnimation: () -> Unit = {},
    onOpenSwipeHud: () -> Unit = {},
    onOpenAmbientGlow: () -> Unit = {},
    onOpenAtmosphereContrast: () -> Unit = {}
) {
    val colors = LocalFreedomColors.current
    var activeTab by remember { mutableStateOf("tools") } // "structure", "transport", "tools"

    // Space budget calculation (Landscape ~580dp safe boundary, No Horizontal Scroll)
    val isHorizontalSection = activeZoneId !in listOf(StudioZoneId.LEFT_THUMB, StudioZoneId.RIGHT_THUMB)
    var usedSpaceDp = 0f
    currentTokens.forEachIndexed { i, t ->
        val w = when (t.type) {
            StudioTokenType.SEPARATOR -> 12f
            StudioTokenType.SPACER -> if (t.spacerMode == StudioSpacerMode.ELASTIC) 32f else t.spacerDp
            StudioTokenType.STOPPER, StudioTokenType.RIGID_STOPPER -> 4f
            StudioTokenType.FURNITURE -> if (t.id == "video_title") 140f else 64f
            else -> when (t.size) {
                StudioTokenSize.S -> 32f
                StudioTokenSize.M -> 40f
                StudioTokenSize.L -> 48f
                StudioTokenSize.XL -> 64f
                else -> 40f
            }
        }
        usedSpaceDp += w
        if (i > 0) usedSpaceDp += 8f
    }
    val configuration = androidx.compose.ui.platform.LocalConfiguration.current
    val physicalLandscapeWidth = maxOf(configuration.screenWidthDp, configuration.screenHeightDp).toFloat()
    val maxSheetHeight = (configuration.screenHeightDp.dp * 0.90f)
    val maxBudgetDp = (physicalLandscapeWidth - 48f).coerceAtLeast(840f)
    val isSectionFull = isHorizontalSection && (usedSpaceDp >= maxBudgetDp)

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color.Black.copy(alpha = 0.70f))
            .clickable { onDismiss() },
        contentAlignment = Alignment.BottomCenter
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .heightIn(max = maxSheetHeight)
                .clip(RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .background(StudioDesignTokens.Surface1)
                .border(StudioDesignTokens.HairlineStroke, StudioDesignTokens.BorderHairline, RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp))
                .clickable(enabled = false) {}
                .padding(18.dp)
                .navigationBarsPadding(),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            // Sheet Header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(
                    modifier = Modifier.weight(1f, fill = false),
                    verticalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        BasicText(
                            "ADD BUTTON TO $zoneName",
                            style = TextStyle(color = StudioDesignTokens.TextPrimary, fontSize = 14.sp, fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.weight(1f, fill = false)
                        )
                    }
                    BasicText(
                        "Tap any item to add it to your active section (${currentTokens.size} items active)",
                        style = TextStyle(
                            color = StudioDesignTokens.TextSecondary,
                            fontSize = 11.5.sp
                        ),
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Box(
                    modifier = Modifier
                        .touchTarget()
                        .clickable { onDismiss() },
                    contentAlignment = Alignment.Center
                ) {
                    Box(
                        modifier = Modifier
                            .size(32.dp)
                            .clip(CircleShape)
                            .background(StudioDesignTokens.Surface2)
                            .border(StudioDesignTokens.HairlineStroke, StudioDesignTokens.BorderHairline, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText("✕", style = TextStyle(color = StudioDesignTokens.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold))
                    }
                }
            }

            // Category Tabs
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                listOf(
                    "tools" to "Tools",
                    "transport" to "Transport",
                    "structure" to "Structure",
                    "atmosphere" to "Atmosphere"
                ).forEach { (tabId, label) ->
                    val isSelected = activeTab == tabId
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(10.dp))
                            .background(if (isSelected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.15f) else StudioDesignTokens.Surface2)
                            .border(
                                1.dp,
                                if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.BorderHairline,
                                RoundedCornerShape(10.dp)
                            )
                            .clickable { activeTab = tabId }
                            .padding(vertical = 10.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            label,
                            style = TextStyle(
                                color = if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.TextSecondary,
                                fontSize = 11.sp,
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                            )
                        )
                    }
                }
            }

            // Tab Catalog Content
            val catalogItems = when (activeTab) {
                "structure" -> listOf(
                    StudioToken("separator", StudioTokenType.SEPARATOR, "Hairline |"),
                    StudioToken("spacer_fixed", StudioTokenType.SPACER, "Fixed Spacer", spacerMode = StudioSpacerMode.FIXED, spacerDp = 16f),
                    StudioToken("spacer_elastic", StudioTokenType.SPACER, "Elastic Expander", spacerMode = StudioSpacerMode.ELASTIC),
                    StudioToken("stopper", StudioTokenType.STOPPER, "Stopper (Wall)", barrierMode = StudioBarrierMode.DP_LEFT, barrierValue = 60f)
                )
                "transport" -> listOf(
                    StudioToken("seek_bar", StudioTokenType.FURNITURE, "Seek Bar (Weighted)", hasPill = false, pillContainerMode = StudioPillContainerMode.FRAMELESS),
                    StudioToken("custom_slider", StudioTokenType.FURNITURE, "Control Slider", sliderOrientation = if (!isHorizontalSection) "vertical" else "horizontal"),
                    StudioToken("custom_stepper", StudioTokenType.FURNITURE, "Stepper / Nudge", stepperOrientation = if (!isHorizontalSection) "vertical" else "horizontal"),
                    StudioToken("time_elapsed", StudioTokenType.FURNITURE, "Elapsed Time (00:00)"),
                    StudioToken("time_duration", StudioTokenType.FURNITURE, "Duration Time (00:00)"),
                    StudioToken("time_combined", StudioTokenType.FURNITURE, "Timestamp (00:00 / 00:00)", size = StudioTokenSize.M, hasPill = true),
                    StudioToken("play_pause", StudioTokenType.ACTION, "Play / Pause", size = StudioTokenSize.M),
                    StudioToken("prev", StudioTokenType.ACTION, "Previous", size = StudioTokenSize.M),
                    StudioToken("next", StudioTokenType.ACTION, "Next", size = StudioTokenSize.M),
                    StudioToken("seek_back_10", StudioTokenType.ACTION, "Seek -10s", size = StudioTokenSize.M),
                    StudioToken("seek_fwd_10", StudioTokenType.ACTION, "Seek +10s", size = StudioTokenSize.M),
                    StudioToken("shuffle", StudioTokenType.ACTION, "Shuffle", size = StudioTokenSize.M),
                    StudioToken("loop", StudioTokenType.ACTION, "Loop", size = StudioTokenSize.M),
                    StudioToken("speed", StudioTokenType.ACTION, "Speed", size = StudioTokenSize.M),
                    StudioToken("mute", StudioTokenType.ACTION, "Mute", size = StudioTokenSize.M)
                )
                "atmosphere" -> listOf(
                    StudioToken("atmosphere_contrast", StudioTokenType.FURNITURE, "Text & Glyph Drop Shadow"),
                    StudioToken("controls_animation", StudioTokenType.FURNITURE, "Controls Animation"),
                    StudioToken("swipe_hud", StudioTokenType.FURNITURE, "Volume & Brightness HUD"),
                    StudioToken("ambient_glow", StudioTokenType.FURNITURE, "Ambient Glow (Bias Light)"),
                    StudioToken("scrim_youtube", StudioTokenType.FURNITURE, "YouTube Scrim"),
                    StudioToken("scrim_top", StudioTokenType.FURNITURE, "Top Scrim"),
                    StudioToken("scrim_bottom", StudioTokenType.FURNITURE, "Bottom Scrim")
                )
                else -> listOf(
                    StudioToken("back", StudioTokenType.ACTION, "Back Arrow", size = StudioTokenSize.M),
                    StudioToken("video_title", StudioTokenType.FURNITURE, "Video Title"),
                    StudioToken("chapter_pill", StudioTokenType.ACTION, "Chapters & Bookmarks", size = StudioTokenSize.M),
                    StudioToken("chapters", StudioTokenType.ACTION, "Chapters", size = StudioTokenSize.M),
                    StudioToken("playlist", StudioTokenType.ACTION, "Playlist & Folder", size = StudioTokenSize.M),
                    StudioToken("super_button", StudioTokenType.ACTION, "Super Button", size = StudioTokenSize.M),
                    StudioToken("interface_layout", StudioTokenType.ACTION, "Controls Layout", size = StudioTokenSize.M),
                    StudioToken("media_info", StudioTokenType.ACTION, "Media Info", size = StudioTokenSize.M),
                    StudioToken("share", StudioTokenType.ACTION, "Share", size = StudioTokenSize.M),
                    StudioToken("hw_decoder", StudioTokenType.ACTION, "HW Decoder", size = StudioTokenSize.M),
                    StudioToken("cast", StudioTokenType.ACTION, "Cast", size = StudioTokenSize.M),
                    StudioToken("subtitles", StudioTokenType.ACTION, "Subtitles", size = StudioTokenSize.M),
                    StudioToken("quality", StudioTokenType.ACTION, "Quality", size = StudioTokenSize.M),
                    StudioToken("bookmark", StudioTokenType.ACTION, "Bookmark", size = StudioTokenSize.M),
                    StudioToken("audio_track", StudioTokenType.ACTION, "Audio Track", size = StudioTokenSize.M),
                    StudioToken("screenshot", StudioTokenType.ACTION, "Screenshot", size = StudioTokenSize.M),
                    StudioToken("equalizer", StudioTokenType.ACTION, "Equalizer", size = StudioTokenSize.M),
                    StudioToken("aspect_ratio", StudioTokenType.ACTION, "Aspect", size = StudioTokenSize.M),
                    StudioToken("lock", StudioTokenType.ACTION, "Lock", size = StudioTokenSize.M),
                    StudioToken("rotate", StudioTokenType.ACTION, "Rotate / Orientation", size = StudioTokenSize.M),
                    StudioToken("pip", StudioTokenType.ACTION, "PiP", size = StudioTokenSize.M),
                    StudioToken("background_play", StudioTokenType.ACTION, "Background", size = StudioTokenSize.M),
                    StudioToken("dropdown_chevron", StudioTokenType.ACTION, "Dropdown Chevron", size = StudioTokenSize.M),
                    StudioToken("quick_actions", StudioTokenType.ACTION, "Quick Actions Bubble", size = StudioTokenSize.M),
                    StudioToken("island_container", StudioTokenType.ACTION, "Island Capsule", size = StudioTokenSize.M, hasPill = true, nestedTokenIds = listOf("subtitles", "audio_track", "aspect_ratio"), islandCornerRadiusDp = 20f, islandPaddingHDp = 8f, islandPaddingVDp = 4f, islandSpacingDp = 4f, islandBgAlpha = 0.40f, islandBorderAlpha = 0.50f, islandBorderWidthDp = 1.0f),
                    StudioToken("overflow_menu", StudioTokenType.ACTION, "3-Dots Menu", size = StudioTokenSize.M)
                )
            }

            // Grid of buttons
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .heightIn(max = 240.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                catalogItems.chunked(2).forEach { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        rowItems.forEach { item ->
                            val isAtmosphereContrast = item.id == "atmosphere_contrast"
                            val isAnimation = item.id == "controls_animation"
                            val isSwipeHud = item.id == "swipe_hud"
                            val isAmbientGlow = item.id == "ambient_glow"
                            val isScrim = item.id.startsWith("scrim_") || item.id in listOf("scrim_top", "scrim_bottom", "scrim_youtube")
                            val isStopper = item.type == StudioTokenType.STOPPER || item.type == StudioTokenType.RIGID_STOPPER
                            val stopperCount = currentTokens.count { it.type == StudioTokenType.STOPPER || it.type == StudioTokenType.RIGID_STOPPER }
                            val existingCount = currentTokens.count { it.canonicalId == item.canonicalId }
                            val isAlreadyAddedScrim = isScrim && item.id in existingScrimIds
                            val isAtmosphereHighlighted = isAlreadyAddedScrim || isAnimation || isSwipeHud || (isAmbientGlow && isAmbientGlowActive) || (isAtmosphereContrast && isAtmosphereContrastActive)

                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(
                                        when {
                                            isAtmosphereHighlighted -> StudioDesignTokens.AccentPrimary.copy(alpha = 0.12f)
                                            else -> StudioDesignTokens.Surface2
                                        }
                                    )
                                    .border(
                                        StudioDesignTokens.HairlineStroke,
                                        when {
                                            isAtmosphereHighlighted -> StudioDesignTokens.AccentPrimary.copy(alpha = 0.60f)
                                            else -> StudioDesignTokens.BorderHairline
                                        },
                                        RoundedCornerShape(10.dp)
                                    )
                                    .clickable {
                                        if (isAtmosphereContrast) {
                                            onOpenAtmosphereContrast()
                                        } else if (isAnimation) {
                                            onOpenControlsAnimation()
                                        } else if (isSwipeHud) {
                                            onOpenSwipeHud()
                                        } else if (isAmbientGlow) {
                                            onOpenAmbientGlow()
                                        } else if (isScrim) {
                                            onAddScrim(item.id)
                                        } else {
                                            onAddToken(item)
                                        }
                                    }
                                    .padding(horizontal = 12.dp, vertical = 11.dp)
                            ) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    BasicText(
                                        item.label,
                                        style = TextStyle(
                                            color = if (isAtmosphereHighlighted) StudioDesignTokens.AccentPrimary else StudioDesignTokens.TextPrimary,
                                            fontSize = 12.5.sp,
                                            fontWeight = if (isAtmosphereHighlighted) FontWeight.SemiBold else FontWeight.Medium
                                        ),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.weight(1f, fill = false)
                                    )
                                    BasicText(
                                        when {
                                            isAtmosphereContrast -> if (isAtmosphereContrastActive) "ACTIVE" else "OFF"
                                            isAnimation -> currentAnimationMode.uppercase()
                                            isAmbientGlow -> if (isAmbientGlowActive) "ACTIVE" else "EDIT"
                                            isAlreadyAddedScrim -> "Edit"
                                            isScrim -> "+ Add"
                                            isStopper && stopperCount > 0 -> "+ ($stopperCount)"
                                            existingCount > 0 -> "+ ($existingCount)"
                                            else -> "+"
                                        },
                                        style = TextStyle(
                                            color = StudioDesignTokens.AccentPrimary,
                                            fontSize = if (isAlreadyAddedScrim || isAmbientGlow || (isStopper && stopperCount > 0) || existingCount > 0) 11.sp else 15.sp,
                                            fontWeight = FontWeight.Bold
                                        )
                                    )
                                }
                            }
                        }
                        if (rowItems.size == 1) {
                            Spacer(Modifier.weight(1f))
                        }
                    }
                }
            }

            // Bottom Action: [ Done ]
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(StudioDesignTokens.AccentPrimary)
                    .clickable { onDismiss() }
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center
            ) {
                BasicText("Done", maxLines = 1, style = TextStyle(color = StudioDesignTokens.OnAccentPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold))
            }
        }
    }
}


/**
 * Presets and Templates Picker Modal.
 * Displays factory baselines ribbon [ Center | Bottom | Minimalist | Blank ] at top,
 * and user saved custom presets below with active indicator, load and delete affordances.
 */
@Composable
internal fun StudioPresetsAndTemplatesModal(
    savedPresets: List<NamedStudioPreset>,
    activePresetName: String? = null,
    onDismiss: () -> Unit,
    onSelectFactoryTemplate: (name: String, StudioLayoutConfig) -> Unit,
    onSelectSavedPreset: (NamedStudioPreset) -> Unit,
    onDeleteSavedPreset: ((NamedStudioPreset) -> Unit)? = null
) {
    val colors = LocalFreedomColors.current
    val isPillYt = activePresetName.equals(StudioTemplates.PRESET_PILL_YOUTUBE, ignoreCase = true)
    val isCleanYt = activePresetName.equals(StudioTemplates.PRESET_CLEAN_YOUTUBE, ignoreCase = true)
    val isLegacyMx = activePresetName.equals(StudioTemplates.PRESET_LEGACY_MX, ignoreCase = true)
    val isModernMx = activePresetName.equals(StudioTemplates.PRESET_MODERN_MX, ignoreCase = true)
    val isBlank = activePresetName.equals(StudioTemplates.PRESET_BLANK, ignoreCase = true)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.70f))
                .clickable { onDismiss() },
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.90f)
                    .clip(RoundedCornerShape(28.dp))
                    .background(StudioDesignTokens.Surface2)
                    .border(StudioDesignTokens.HairlineStroke, StudioDesignTokens.BorderHairline, RoundedCornerShape(28.dp))
                    .clickable(enabled = false) {}
                    .padding(20.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                // Header
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                        BasicText(
                            "CHOOSE PRESET / TEMPLATE",
                            style = TextStyle(color = StudioDesignTokens.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        BasicText(
                            "Switch layout baseline or choose a saved custom preset.",
                            style = TextStyle(color = StudioDesignTokens.TextSecondary, fontSize = 12.sp),
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }

                // Section 1: Factory Baselines
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    BasicText(
                        "FACTORY BASELINES",
                        style = TextStyle(
                            color = StudioDesignTokens.TextSecondary,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                    )
                    // Segmented 2x2 Grid for Main 4 + Blank Canvas row below
                    val factoryMain = listOf(
                        Triple(StudioTemplates.PRESET_PILL_YOUTUBE, isPillYt) { onSelectFactoryTemplate(StudioTemplates.PRESET_PILL_YOUTUBE, StudioTemplates.clonePillYouTube()) },
                        Triple(StudioTemplates.PRESET_CLEAN_YOUTUBE, isCleanYt) { onSelectFactoryTemplate(StudioTemplates.PRESET_CLEAN_YOUTUBE, StudioTemplates.cloneCleanYouTube()) },
                        Triple(StudioTemplates.PRESET_LEGACY_MX, isLegacyMx) { onSelectFactoryTemplate(StudioTemplates.PRESET_LEGACY_MX, StudioTemplates.cloneLegacyMxPlayer()) },
                        Triple(StudioTemplates.PRESET_MODERN_MX, isModernMx) { onSelectFactoryTemplate(StudioTemplates.PRESET_MODERN_MX, StudioTemplates.cloneModernMxPlayer()) }
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(StudioDesignTokens.Surface2)
                            .border(1.dp, StudioDesignTokens.BorderHairline, RoundedCornerShape(10.dp))
                            .padding(3.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        factoryMain.chunked(2).forEach { rowItems ->
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                rowItems.forEach { (label, isSelected, onSelect) ->
                                    Box(
                                        modifier = Modifier
                                            .weight(1f)
                                            .height(34.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(if (isSelected) StudioDesignTokens.AccentPrimary else Color.Transparent)
                                            .clickable { onSelect() }
                                            .padding(horizontal = 6.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        BasicText(
                                            label,
                                            style = TextStyle(
                                                color = if (isSelected) StudioDesignTokens.OnAccentPrimary else StudioDesignTokens.TextPrimary,
                                                fontSize = 11.5.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                                            ),
                                            maxLines = 1,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(32.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (isBlank) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Surface3.copy(alpha = 0.45f))
                                .clickable { onSelectFactoryTemplate(StudioTemplates.PRESET_BLANK, StudioTemplates.cloneBlank()) }
                                .padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText(
                                StudioTemplates.PRESET_BLANK,
                                style = TextStyle(
                                    color = if (isBlank) StudioDesignTokens.OnAccentPrimary else StudioDesignTokens.TextSecondary,
                                    fontSize = 11.5.sp,
                                    fontWeight = if (isBlank) FontWeight.Bold else FontWeight.Medium
                                ),
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }

                // Section 2: Saved Presets
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    BasicText(
                        "MY SAVED PRESETS",
                        style = TextStyle(
                            color = StudioDesignTokens.TextSecondary,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        )
                    )

                    if (savedPresets.isEmpty()) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(StudioDesignTokens.Surface2)
                                .border(1.dp, StudioDesignTokens.BorderHairline, RoundedCornerShape(10.dp))
                                .padding(14.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText(
                                "No custom presets saved yet. Customize your layout and select 'Save as New Preset...' in the top 3-dot menu to create one.",
                                style = TextStyle(color = StudioDesignTokens.TextSecondary, fontSize = 12.sp, lineHeight = 16.sp)
                            )
                        }
                    } else {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .heightIn(max = 200.dp)
                                .verticalScroll(rememberScrollState()),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            savedPresets.forEach { preset ->
                                val isSelected = activePresetName == preset.name
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(if (isSelected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.16f) else StudioDesignTokens.Surface2)
                                        .border(
                                            1.dp,
                                            if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.BorderHairline,
                                            RoundedCornerShape(10.dp)
                                        )
                                        .clickable { onSelectSavedPreset(preset) }
                                        .padding(horizontal = 12.dp, vertical = 10.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Row(
                                            modifier = Modifier.weight(1f, fill = false),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            BasicText(
                                                preset.name,
                                                style = TextStyle(
                                                    color = if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.TextPrimary,
                                                    fontSize = 13.sp,
                                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                                                ),
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis
                                            )
                                            if (isSelected) {
                                                Box(
                                                    modifier = Modifier
                                                        .clip(RoundedCornerShape(4.dp))
                                                        .background(StudioDesignTokens.AccentPrimary.copy(alpha = 0.20f))
                                                        .border(0.75.dp, StudioDesignTokens.AccentPrimary.copy(alpha = 0.60f), RoundedCornerShape(4.dp))
                                                        .padding(horizontal = 5.dp, vertical = 1.dp)
                                                ) {
                                                    BasicText(
                                                        "ACTIVE",
                                                        style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                                                    )
                                                }
                                            }
                                        }

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                                        ) {
                                            BasicText(
                                                "Load →",
                                                style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                                            )
                                            if (onDeleteSavedPreset != null) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(24.dp)
                                                        .clip(CircleShape)
                                                        .background(StudioDesignTokens.Surface3)
                                                        .clickable { onDeleteSavedPreset(preset) },
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    BasicText(
                                                        "✕",
                                                        style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 11.sp, fontWeight = FontWeight.Bold)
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

                // Footer
                Box(
                    modifier = Modifier
                        .align(Alignment.End)
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onDismiss() }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    BasicText("Cancel", style = TextStyle(color = StudioDesignTokens.TextSecondary, fontSize = 12.5.sp))
                }
            }
        }
    }
}


/**
 * Modal dialog for inspecting and adjusting button pill themes and contrast (Specification 4).
 */
@Composable
internal fun StudioPillThemeModal(
    currentTheme: String,
    currentColorHex: String,
    currentOpacity: Float,
    enableTextShadow: Boolean = true,
    onDismiss: () -> Unit,
    onApply: (theme: String, hex: String, opacity: Float, enableTextShadow: Boolean) -> Unit
) {
    var selectedTheme by remember { mutableStateOf(currentTheme) }
    var customHex by remember { mutableStateOf(currentColorHex) }
    var customOpacity by remember { mutableStateOf(currentOpacity) }
    var textShadowState by remember { mutableStateOf(enableTextShadow) }
    val haptic = LocalHapticFeedback.current

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(StudioDesignTokens.ScrimModalDim)
                .clickable { onDismiss() },
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth(0.92f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(StudioDesignTokens.Surface1)
                    .border(StudioDesignTokens.HairlineStroke, StudioDesignTokens.BorderHairline, RoundedCornerShape(18.dp))
                    .clickable(enabled = false) {}
                    .padding(20.dp)
                    .verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    BasicText(
                        "PILL CONTAINER & CONTRAST",
                        style = TextStyle(color = StudioDesignTokens.TextPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold)
                    )
                    Box(
                        modifier = Modifier
                            .touchTarget()
                            .size(28.dp)
                            .clip(CircleShape)
                            .background(StudioDesignTokens.Surface3)
                            .clickable { onDismiss() },
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText("✕", style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 12.sp, fontWeight = FontWeight.Bold))
                    }
                }

                BasicText(
                    "Select the translucent glass backing style for buttons to guarantee readability across all video scenes.",
                    style = TextStyle(color = StudioDesignTokens.TextSecondary, fontSize = 11.5.sp)
                )

                // 4 Theme Options
                val themeOptions = listOf(
                    Triple(StudioPillTheme.SMOKED_OBSIDIAN, "Smoked Obsidian", "45% Translucent Obsidian + Crisp Hairline (Recommended)"),
                    Triple(StudioPillTheme.FROSTED_WHITE, "Frosted White", "12% Translucent White Glass + Soft White Ring"),
                    Triple(StudioPillTheme.HIGH_CONTRAST, "High Contrast OLED", "75% Deep Black for high-glare or vibrant content"),
                    Triple(StudioPillTheme.CUSTOM, "Custom Tint & Opacity", "User-specified color tint, hex code, and opacity level")
                )

                themeOptions.forEach { (themeId, title, subtitle) ->
                    val isSelected = selectedTheme == themeId
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(if (isSelected) StudioDesignTokens.AccentPrimary.copy(alpha = 0.12f) else StudioDesignTokens.Surface2)
                            .border(
                                1.dp,
                                if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.Hairline,
                                RoundedCornerShape(12.dp)
                            )
                            .clickable {
                                selectedTheme = themeId
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            }
                            .padding(14.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                                BasicText(
                                    title,
                                    style = TextStyle(
                                        color = if (isSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.TextPrimary,
                                        fontSize = 13.5.sp,
                                        fontWeight = if (isSelected) FontWeight.Bold else FontWeight.SemiBold
                                    )
                                )
                                BasicText(subtitle, style = TextStyle(color = StudioDesignTokens.TextSecondary, fontSize = 10.5.sp))
                            }

                            // Theme Preview Badge
                            val previewFill = when (themeId) {
                                StudioPillTheme.FROSTED_WHITE -> Color.White.copy(alpha = 0.12f)
                                StudioPillTheme.HIGH_CONTRAST -> Color.Black.copy(alpha = 0.75f)
                                StudioPillTheme.CUSTOM -> {
                                    val c = runCatching { Color(android.graphics.Color.parseColor(customHex)) }.getOrDefault(Color.Black)
                                    c.copy(alpha = customOpacity.coerceIn(0f, 1f))
                                }
                                else -> Color.Black.copy(alpha = 0.45f)
                            }
                            val previewBorder = when (themeId) {
                                StudioPillTheme.FROSTED_WHITE -> Color.White.copy(alpha = 0.25f)
                                else -> Color.White.copy(alpha = 0.18f)
                            }

                            Box(
                                modifier = Modifier
                                    .size(34.dp)
                                    .clip(CircleShape)
                                    .background(previewFill)
                                    .border(1.dp, previewBorder, CircleShape),
                                contentAlignment = Alignment.Center
                            ) {
                                BasicText("▶", style = TextStyle(color = Color.White, fontSize = 11.sp))
                            }
                        }
                    }
                }

                // Custom Color & Opacity Inspector (When Custom is selected)
                if (selectedTheme == StudioPillTheme.CUSTOM) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(StudioDesignTokens.Surface2)
                            .border(1.dp, StudioDesignTokens.HairlineStrong, RoundedCornerShape(12.dp))
                            .padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        BasicText("CUSTOM COLOR PALETTE", style = TextStyle(color = StudioDesignTokens.InkMuted, fontSize = 10.sp, fontWeight = FontWeight.Bold))

                        val swatches = listOf(
                            "#000000" to "Obsidian",
                            "#00E5FF" to "Cyan",
                            "#FFB300" to "Amber",
                            "#7C4DFF" to "Purple",
                            "#FF0033" to "Crimson",
                            "#00E676" to "Emerald",
                            "#212129" to "Steel"
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            swatches.forEach { (hex, name) ->
                                val swatchColor = Color(android.graphics.Color.parseColor(hex))
                                val isSwatchSelected = customHex.equals(hex, ignoreCase = true)
                                Box(
                                    modifier = Modifier
                                        .size(30.dp)
                                        .clip(CircleShape)
                                        .background(swatchColor)
                                        .border(
                                            if (isSwatchSelected) 2.dp else 1.dp,
                                            if (isSwatchSelected) StudioDesignTokens.AccentPrimary else StudioDesignTokens.HairlineStrong,
                                            CircleShape
                                        )
                                        .clickable {
                                            customHex = hex
                                            haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                        }
                                )
                            }
                        }

                        // Hex Text Field
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BasicText("Hex Code:", style = TextStyle(color = StudioDesignTokens.TextSecondary, fontSize = 12.sp))
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(36.dp)
                                    .clip(RoundedCornerShape(8.dp))
                                    .background(StudioDesignTokens.Surface3)
                                    .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(8.dp))
                                    .padding(horizontal = 10.dp),
                                contentAlignment = Alignment.CenterStart
                            ) {
                                androidx.compose.foundation.text.BasicTextField(
                                    value = customHex,
                                    onValueChange = { customHex = it },
                                    textStyle = TextStyle(color = StudioDesignTokens.TextPrimary, fontSize = 13.sp),
                                    cursorBrush = androidx.compose.ui.graphics.SolidColor(StudioDesignTokens.AccentPrimary),
                                    modifier = Modifier.fillMaxWidth()
                                )
                            }
                        }

                        // Opacity Control
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            BasicText("Opacity:", style = TextStyle(color = StudioDesignTokens.TextSecondary, fontSize = 12.sp))
                            BasicText("${(customOpacity * 100f).toInt()}%", style = TextStyle(color = StudioDesignTokens.AccentPrimary, fontSize = 12.5.sp, fontWeight = FontWeight.Bold))
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Box(
                                modifier = Modifier
                                    .touchTarget()
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(StudioDesignTokens.Surface3)
                                    .clickable {
                                        customOpacity = (customOpacity - 0.05f).coerceIn(0.10f, 1.0f)
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                BasicText("-", style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold))
                            }

                            // Visual Opacity Track
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(10.dp)
                                    .clip(RoundedCornerShape(5.dp))
                                    .background(StudioDesignTokens.Surface4)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth(customOpacity.coerceIn(0.05f, 1.0f))
                                        .fillMaxHeight()
                                        .background(StudioDesignTokens.AccentPrimary, RoundedCornerShape(5.dp))
                                )
                            }

                            Box(
                                modifier = Modifier
                                    .touchTarget()
                                    .size(32.dp)
                                    .clip(CircleShape)
                                    .background(StudioDesignTokens.Surface3)
                                    .clickable {
                                        customOpacity = (customOpacity + 0.05f).coerceIn(0.10f, 1.0f)
                                        haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                BasicText("+", style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 16.sp, fontWeight = FontWeight.Bold))
                            }
                        }
                    }
                }

                // Text & Glyph Drop Shadow (Atmosphere)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(12.dp))
                        .background(StudioDesignTokens.Surface2)
                        .border(1.dp, StudioDesignTokens.HairlineStrong, RoundedCornerShape(12.dp))
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(2.dp)) {
                            BasicText(
                                "Text & Glyph Drop Shadow",
                                style = TextStyle(color = StudioDesignTokens.TextPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                            )
                            BasicText(
                                "YouTube-style downward micro shadow for floating titles, timestamps, and frameless icons.",
                                style = TextStyle(color = StudioDesignTokens.TextSecondary, fontSize = 10.5.sp)
                            )
                        }

                        Spacer(Modifier.width(10.dp))

                        Box(
                            modifier = Modifier
                                .touchTarget(minHeight = 48.dp)
                                .clip(RoundedCornerShape(8.dp))
                                .background(if (textShadowState) StudioDesignTokens.AccentPrimary.copy(alpha = 0.20f) else StudioDesignTokens.Surface3)
                                .border(
                                    1.dp,
                                    if (textShadowState) StudioDesignTokens.AccentPrimary else StudioDesignTokens.BorderHairline,
                                    RoundedCornerShape(8.dp)
                                )
                                .clickable {
                                    textShadowState = !textShadowState
                                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                }
                                .padding(horizontal = 14.dp, vertical = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText(
                                if (textShadowState) "ON" else "OFF",
                                style = TextStyle(
                                    color = if (textShadowState) StudioDesignTokens.AccentPrimary else StudioDesignTokens.InkMuted,
                                    fontSize = 11.5.sp,
                                    fontWeight = FontWeight.Bold
                                )
                            )
                        }
                    }
                }

                // Action Buttons
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(StudioDesignTokens.Surface3)
                            .clickable { onDismiss() },
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText("Cancel", style = TextStyle(color = StudioDesignTokens.TextSecondary, fontSize = 13.sp))
                    }

                    Box(
                        modifier = Modifier
                            .weight(1.3f)
                            .height(48.dp)
                            .clip(RoundedCornerShape(10.dp))
                            .background(StudioDesignTokens.AccentPrimary)
                            .clickable {
                                onApply(selectedTheme, customHex, customOpacity, textShadowState)
                                haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                            },
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText("Apply Theme", maxLines = 1, style = TextStyle(color = StudioDesignTokens.OnAccentPrimary, fontSize = 13.5.sp, fontWeight = FontWeight.Bold))
                    }
                }
            }
        }
    }
}

