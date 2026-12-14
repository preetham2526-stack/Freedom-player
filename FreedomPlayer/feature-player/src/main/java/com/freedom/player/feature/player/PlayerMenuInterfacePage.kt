package com.freedom.player.feature.player

import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.freedom.player.core.data.AppSettings
import com.freedom.player.core.data.Bookmark
import com.freedom.player.core.network.fcast.*
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.components.*


// -------------------------------------------------------------------------------------------------
// SUB-PAGE: INTERFACE ICONS & LAYOUT
// -------------------------------------------------------------------------------------------------
@Composable
internal fun InterfaceIconsMenuPage(
    state: PlayerState,
    appSettings: AppSettings,
    onUpdateSettings: (AppSettings) -> Unit,
    onOpenSettings: (openStudio: Boolean) -> Unit = {}
) {
    val colors = LocalFreedomColors.current
    val activePresetName = appSettings.activePresetName
    val isPillYt = activePresetName.equals(com.freedom.player.core.data.StudioTemplates.PRESET_PILL_YOUTUBE, ignoreCase = true)
    val isCleanYt = activePresetName.equals(com.freedom.player.core.data.StudioTemplates.PRESET_CLEAN_YOUTUBE, ignoreCase = true)
    val isLegacyMx = activePresetName.equals(com.freedom.player.core.data.StudioTemplates.PRESET_LEGACY_MX, ignoreCase = true)
    val isModernMx = activePresetName.equals(com.freedom.player.core.data.StudioTemplates.PRESET_MODERN_MX, ignoreCase = true)

    fun applyPreset(name: String, config: com.freedom.player.core.data.StudioLayoutConfig) {
        val migrated = config.ensureMigrated()
        state.customStudioLayout = migrated
        state.isCustomModeActive = true
        state.progressBarStyle = migrated.progressBarStyle ?: state.progressBarStyle
        state.progressBarThickness = migrated.progressBarThickness ?: state.progressBarThickness
        state.progressBarColor = migrated.progressBarColorHex ?: state.progressBarColor
        state.progressBarPinStyle = migrated.progressBarPinStyle
        state.progressBarPinSize = migrated.progressBarPinSize
        state.progressBarPinExcitedSize = migrated.progressBarPinExcitedSize
        state.progressBarPinColor = migrated.progressBarPinColorHex
        onUpdateSettings(
            migrated.applyTo(appSettings).copy(
                isCustomModeActive = true,
                customStudioLayout = migrated,
                activePresetName = name,
                progressBarStyle = migrated.progressBarStyle ?: appSettings.progressBarStyle,
                progressBarThickness = migrated.progressBarThickness ?: appSettings.progressBarThickness,
                progressBarColor = migrated.progressBarColorHex ?: appSettings.progressBarColor,
                progressBarPinStyle = migrated.progressBarPinStyle,
                progressBarPinSize = migrated.progressBarPinSize,
                progressBarPinExcitedSize = migrated.progressBarPinExcitedSize,
                progressBarPinColor = migrated.progressBarPinColorHex
            )
        )
    }

    MenuSectionTitle("CONTROLS LAYOUT")

    // Main 4 factory preset switcher in a clean 2x2 grid (keeps labels untruncated)
    val mainFactoryButtons = listOf(
        Triple(
            com.freedom.player.core.data.StudioTemplates.PRESET_PILL_YOUTUBE,
            isPillYt
        ) { com.freedom.player.core.data.StudioTemplates.clonePillYouTube() },
        Triple(
            com.freedom.player.core.data.StudioTemplates.PRESET_CLEAN_YOUTUBE,
            isCleanYt
        ) { com.freedom.player.core.data.StudioTemplates.cloneCleanYouTube() },
        Triple(
            com.freedom.player.core.data.StudioTemplates.PRESET_LEGACY_MX,
            isLegacyMx
        ) { com.freedom.player.core.data.StudioTemplates.cloneLegacyMxPlayer() },
        Triple(
            com.freedom.player.core.data.StudioTemplates.PRESET_MODERN_MX,
            isModernMx
        ) { com.freedom.player.core.data.StudioTemplates.cloneModernMxPlayer() }
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(Color.White.copy(alpha = 0.06f))
            .padding(3.dp),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        mainFactoryButtons.chunked(2).forEach { rowButtons ->
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                rowButtons.forEach { (presetName, isSelected, loadConfig) ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isSelected) colors.accent else Color.Transparent)
                            .clickable { applyPreset(presetName, loadConfig()) }
                            .padding(horizontal = 6.dp, vertical = 7.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText(
                            presetName,
                            style = TextStyle(
                                color = if (isSelected) Color.Black else Color.White,
                                fontSize = 11.5.sp,
                                fontWeight = FontWeight.Bold
                            ),
                            maxLines = 1,
                            overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                        )
                    }
                }
            }
        }
    }

    // Custom Saved Presets Row (if user has saved presets)
    if (appSettings.savedStudioPresets.isNotEmpty()) {
        Spacer(Modifier.height(8.dp))
        BasicText(
            "MY SAVED PRESETS",
            style = TextStyle(color = Color.White.copy(alpha = 0.50f), fontSize = 10.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp),
            modifier = Modifier.padding(horizontal = 4.dp)
        )
        Spacer(Modifier.height(4.dp))
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            appSettings.savedStudioPresets.forEach { preset ->
                val isSelected = activePresetName == preset.name
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (isSelected) colors.accent.copy(alpha = 0.20f) else Color.White.copy(alpha = 0.06f))
                        .border(
                            1.dp,
                            if (isSelected) colors.accent else Color.White.copy(alpha = 0.12f),
                            RoundedCornerShape(8.dp)
                        )
                        .clickable {
                            applyPreset(preset.name, preset.config)
                        }
                        .padding(horizontal = 10.dp, vertical = 6.dp),
                    contentAlignment = Alignment.Center
                ) {
                    BasicText(
                        preset.name,
                        style = TextStyle(
                            color = if (isSelected) colors.accent else Color.White,
                            fontSize = 11.sp,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium
                        ),
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                }
            }
        }
    }

    Spacer(Modifier.height(10.dp))

    // Studio Layout Card
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(12.dp))
            .background(Color.White.copy(alpha = 0.05f))
            .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(12.dp))
            .padding(14.dp)
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    BasicText(
                        (activePresetName ?: "Custom Layout").uppercase(),
                        style = TextStyle(
                            color = colors.accent,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold,
                            letterSpacing = 0.5.sp
                        ),
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(4.dp))
                            .background(colors.accent.copy(alpha = 0.20f))
                            .padding(horizontal = 5.dp, vertical = 1.dp)
                    ) {
                        BasicText(
                            "ACTIVE",
                            style = TextStyle(color = colors.accent, fontSize = 9.sp, fontWeight = FontWeight.Bold)
                        )
                    }
                }
                val iconSuiteTitle = com.freedom.player.core.data.StudioIconSet.fullDisplayName(
                    appSettings.customStudioLayout?.iconSet
                )
                BasicText(
                    iconSuiteTitle,
                    style = TextStyle(color = Color.White.copy(alpha = 0.70f), fontSize = 11.sp, fontWeight = FontWeight.Medium),
                    maxLines = 1,
                    overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                )
            }

            BasicText(
                "Fully customizable layout engine. Reorder, add, remove, and resize buttons, timelines, and toolbars visually.",
                style = TextStyle(color = Color.White.copy(alpha = 0.65f), fontSize = 12.sp, lineHeight = 16.sp)
            )

            Spacer(Modifier.height(4.dp))

            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(colors.accent)
                    .clickable {
                        state.threeDotMenuOpen = false
                        onOpenSettings(true)
                    }
                    .padding(vertical = 11.dp),
                contentAlignment = Alignment.Center
            ) {
                BasicText(
                    "✎ Open Layout Studio in Settings",
                    style = TextStyle(color = Color.Black, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                )
            }
        }
    }
}
