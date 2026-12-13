package com.freedom.player.core.ui.settings

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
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
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import android.widget.Toast
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.activity.compose.BackHandler
import com.freedom.player.core.data.*
import com.freedom.player.core.ui.FreedomPalette
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.contrastTextOn
import com.freedom.player.core.ui.components.CustomPillDesignerDialog
import com.freedom.player.core.ui.components.StudioPillSizing
import com.freedom.player.core.ui.components.toUiPillSpec
import com.freedom.player.core.ui.components.toDataPillSpec


/**
 * Dedicated Layout Studio screen (Mode 5).
 * Features:
 * - 16:9 Live Preview Window
 * - Section Selector Dropdown
 * - Active Section Container with vertical item cards
 * - Inline (S)(M)(L)(XL) sizing pills for action buttons
 * - Tactile grip handle (::) for drag-reordering
 * - Interactive left/right arrow buttons for spacer growth/reduction with visual color gauge & dp counter
 * - Shielded / protected 3-dotted menu (overflow) that cannot be deleted
 * - Bottom Sheet Drawer for Action & Structures Catalog
 * - Starters Template Loader & YouTube/Freedom Icon Set Switcher
 */
@Composable
fun LayoutStudioScreen(
    initialConfig: StudioLayoutConfig,
    onSaveConfig: (StudioLayoutConfig) -> Unit,
    onSavePreset: ((String, StudioLayoutConfig) -> Unit)? = null,
    onUpdatePreset: ((String, StudioLayoutConfig) -> Unit)? = null,
    onClose: () -> Unit,
    appSettings: AppSettings = AppSettings(),
    onUpdateSettings: ((AppSettings) -> Unit)? = null
) {
    val initialEnforcedConfig = remember(initialConfig) {
        initialConfig.withExperienceFrom(appSettings).withEnforcedIndestructibles()
    }
    var sessionInitialConfig by remember { mutableStateOf(initialEnforcedConfig) }
    var sessionInitialPresetName by remember { mutableStateOf(appSettings.activePresetName) }

    var workingConfig by remember { mutableStateOf(initialEnforcedConfig) }
    var currentPresetName by remember { mutableStateOf(appSettings.activePresetName) }
    var savedPresets by remember(appSettings.savedStudioPresets) {
        mutableStateOf(appSettings.savedStudioPresets)
    }

    val hasUnsavedChanges by remember(workingConfig, currentPresetName, sessionInitialConfig, sessionInitialPresetName) {
        derivedStateOf {
            workingConfig != sessionInitialConfig || currentPresetName != sessionInitialPresetName
        }
    }

    var activeZoneId by remember {
        mutableStateOf(workingConfig.sections.firstOrNull()?.id ?: StudioZoneId.TOP_HEADER)
    }

    // Keep active section synchronized with valid existing sections
    LaunchedEffect(workingConfig.sections) {
        if (workingConfig.sections.isNotEmpty() && workingConfig.sections.none { it.id == activeZoneId }) {
            activeZoneId = workingConfig.sections.first().id
        }
    }
    var showSectionDropdown by remember { mutableStateOf(false) }
    var showCatalogSheet by remember { mutableStateOf(false) }
    var showTemplateDialog by remember { mutableStateOf(false) }
    var showSavePresetDialog by remember { mutableStateOf(false) }
    var showPillThemeDialog by remember { mutableStateOf(false) }
    var showMasterIconStyleModal by remember { mutableStateOf(false) }
    var showExperienceSettingsModal by remember { mutableStateOf(false) }
    var showAtmosphereContrastDialog by remember { mutableStateOf(false) }
    var showAnimationModal by remember { mutableStateOf(false) }
    var showSwipeHudModal by remember { mutableStateOf(false) }
    var showAmbientGlowModal by remember { mutableStateOf(false) }
    var editingScrimId by remember { mutableStateOf<String?>(null) }
    var showNewSectionDialog by remember { mutableStateOf(false) }
    var presetNameInput by remember { mutableStateOf("") }
    var closeAfterSavePreset by remember { mutableStateOf(false) }
    var showUnsavedExitDialog by remember { mutableStateOf(false) }
    var showUnsavedSwitchDialog by remember { mutableStateOf(false) }
    var pendingTemplateToSwitch by remember { mutableStateOf<Pair<String, StudioLayoutConfig>?>(null) }

    // Live in-editor draft update (modifies workingConfig & live preview without persisting to disk)
    fun commitConfig(newCfg: StudioLayoutConfig) {
        workingConfig = newCfg.withEnforcedIndestructibles()
    }

    val activeZoneTokens = workingConfig.getTokensForZone(activeZoneId)

    // For horizontal zones (Top Header, Tool Shelf, Bottom Transport), we display items
    // with the rightmost button on top so newly added tools are immediately visible and editable
    val isHorizontalZone = activeZoneId in listOf(
        StudioZoneId.TOP_HEADER,
        StudioZoneId.TOOL_SHELF,
        StudioZoneId.BOTTOM_TRANSPORT
    )

    val displayedTokens = remember(activeZoneTokens, isHorizontalZone) {
        val raw = if (isHorizontalZone) activeZoneTokens.reversed() else activeZoneTokens
        val seen = mutableSetOf<String>()
        raw.mapIndexed { idx, t ->
            if (seen.add(t.id)) t else t.copy(id = "${t.id}_$idx")
        }
    }

    fun handleReorder(fromDisplayIdx: Int, toDisplayIdx: Int) {
        if (fromDisplayIdx !in displayedTokens.indices || toDisplayIdx !in displayedTokens.indices) return
        val list = displayedTokens.toMutableList()
        val item = list.removeAt(fromDisplayIdx)
        list.add(toDisplayIdx, item)
        val finalTokens = if (isHorizontalZone) list.reversed() else list
        val updatedTokens = finalTokens.mapIndexed { idx, t ->
            if (t.type == StudioTokenType.SPACER) {
                val autoAnchor = calculateAutoAnchorDp(finalTokens, idx, 800f)
                if (t.isAnchorAuto || t.id == item.id) {
                    t.copy(isAnchorAuto = true, barrierValue = autoAnchor)
                } else {
                    t
                }
            } else {
                t
            }
        }
        commitConfig(workingConfig.withTokensForZone(activeZoneId, updatedTokens))
    }

    fun handleDelete(displayIdx: Int) {
        if (displayIdx !in displayedTokens.indices) return
        val token = displayedTokens[displayIdx]
        val list = displayedTokens.toMutableList()
        list.removeAt(displayIdx)
        val finalTokens = if (isHorizontalZone) list.reversed() else list
        val newScrims = if (token.id.startsWith("scrim_")) {
            workingConfig.scrims.filterNot { it.id == token.id }
        } else {
            workingConfig.scrims
        }
        commitConfig(workingConfig.withTokensForZone(activeZoneId, finalTokens).copy(scrims = newScrims))
    }

    fun handleUpdate(displayIdx: Int, updated: StudioToken) {
        if (displayIdx !in displayedTokens.indices) return
        val list = displayedTokens.toMutableList()
        list[displayIdx] = updated
        val finalTokens = if (isHorizontalZone) list.reversed() else list
        commitConfig(workingConfig.withTokensForZone(activeZoneId, finalTokens))
    }

    fun handleAddToken(token: StudioToken) {
        // When adding new button, put it near the top (rightmost in player)
        val uniqueId = if (displayedTokens.any { it.id == token.id }) {
            "${token.canonicalId}_${System.currentTimeMillis() % 100000}"
        } else {
            token.id
        }
        val isStopper = token.type == StudioTokenType.STOPPER || token.type == StudioTokenType.RIGID_STOPPER
        val existingStoppers = displayedTokens.filter { it.type == StudioTokenType.STOPPER || it.type == StudioTokenType.RIGID_STOPPER }
        val isMasterGlass = workingConfig.headerButtonStyle == "glass"
        val hasEffectivePill = StudioPillSizing.isTokenPillVisible(token, isMasterGlass)
        val isStateful = StudioActionRegistry.isStatefulAction(token.canonicalId)
        val initialActiveStyle = if (isStateful) {
            StudioActionRegistry.defaultActiveIndicatorStyle(token.canonicalId, hasEffectivePill)
        } else {
            token.activeIndicatorStyle
        }
        val initialActiveColor = if (isStateful && hasEffectivePill) {
            StudioActiveColorMode.FOLLOW_PILL
        } else {
            token.activeIndicatorColor
        }
        val tokenToAdd = if (isStopper && existingStoppers.isNotEmpty()) {
            val lastStopper = existingStoppers.last()
            val lastX = lastStopper.stopperOffsetDp ?: lastStopper.barrierValue
            val nextX = (lastX + 160f).coerceAtMost(1100f)
            token.copy(
                id = uniqueId,
                baseId = token.canonicalId,
                stopperOffsetDp = nextX,
                barrierValue = nextX,
                activeIndicatorStyle = initialActiveStyle,
                activeIndicatorColor = initialActiveColor
            )
        } else {
            token.copy(
                id = uniqueId,
                baseId = token.canonicalId,
                activeIndicatorStyle = initialActiveStyle,
                activeIndicatorColor = initialActiveColor
            )
        }
        val list = displayedTokens.toMutableList()
        if (isHorizontalZone) {
            list.add(0, tokenToAdd)
        } else {
            list.add(tokenToAdd)
        }
        val finalTokens = if (isHorizontalZone) list.reversed() else list
        commitConfig(workingConfig.withTokensForZone(activeZoneId, finalTokens))
    }

    val context = LocalContext.current

    fun handleResetActiveSection() {
        val baseline = StudioTemplates.starterForPreset(StudioTemplates.DEFAULT_PRESET_NAME)
        val defaultTokens = baseline.getTokensForZone(activeZoneId)
        commitConfig(workingConfig.withTokensForZone(activeZoneId, defaultTokens))
        Toast.makeText(context, "${StudioZoneId.displayName(activeZoneId)} reset to default", Toast.LENGTH_SHORT).show()
    }

    fun handleResetFullLayout() {
        workingConfig = sessionInitialConfig
        currentPresetName = sessionInitialPresetName
        Toast.makeText(context, "Session modifications reverted", Toast.LENGTH_SHORT).show()
    }

    fun commitAndSave(config: StudioLayoutConfig, presetName: String?, exitAfter: Boolean = false) {
        val enforced = config.withEnforcedIndestructibles()
        val isFactory = StudioTemplates.isFactoryPreset(presetName)

        if (isFactory) {
            presetNameInput = ""
            closeAfterSavePreset = exitAfter
            showSavePresetDialog = true
            return
        }

        if (presetName != null) {
            val newPreset = NamedStudioPreset(name = presetName, config = enforced)
            val existingIndex = savedPresets.indexOfFirst { it.name.equals(presetName, ignoreCase = true) }
            val updatedPresets = if (existingIndex != -1) {
                savedPresets.toMutableList().apply { this[existingIndex] = newPreset }
            } else {
                savedPresets + newPreset
            }
            savedPresets = updatedPresets
            onUpdatePreset?.invoke(presetName, enforced)
        } else {
            onSaveConfig(enforced)
        }
        sessionInitialConfig = enforced
        sessionInitialPresetName = presetName
        currentPresetName = presetName
        Toast.makeText(context, "Preset '$presetName' saved!", Toast.LENGTH_SHORT).show()
        if (exitAfter) {
            onClose()
        }
    }

    fun handleDone() {
        commitAndSave(workingConfig, currentPresetName, exitAfter = true)
    }

    fun handleUpdatePreset() {
        commitAndSave(workingConfig, currentPresetName, exitAfter = false)
    }

    fun requestExit() {
        if (hasUnsavedChanges) {
            showUnsavedExitDialog = true
        } else {
            onClose()
        }
    }

    fun applyLoadedPreset(name: String, template: StudioLayoutConfig) {
        val migrated = template.ensureMigrated().withEnforcedIndestructibles()
        workingConfig = migrated
        currentPresetName = name
        sessionInitialConfig = migrated
        sessionInitialPresetName = name
        onSaveConfig(migrated)
        onUpdateSettings?.invoke(
            migrated.applyTo(appSettings).copy(
                savedStudioPresets = savedPresets,
                activePresetName = name,
                customStudioLayout = migrated,
                isCustomModeActive = true
            )
        )
        Toast.makeText(context, "Loaded preset '$name'", Toast.LENGTH_SHORT).show()
    }

    fun requestSelectPreset(name: String, template: StudioLayoutConfig) {
        if (hasUnsavedChanges) {
            pendingTemplateToSwitch = Pair(name, template)
            showUnsavedSwitchDialog = true
        } else {
            applyLoadedPreset(name, template)
            showTemplateDialog = false
        }
    }

    BackHandler(enabled = true) {
        if (showCatalogSheet) {
            showCatalogSheet = false
        } else if (showTemplateDialog) {
            showTemplateDialog = false
        } else if (showSavePresetDialog) {
            showSavePresetDialog = false
        } else if (showPillThemeDialog) {
            showPillThemeDialog = false
        } else if (showMasterIconStyleModal) {
            showMasterIconStyleModal = false
        } else if (showExperienceSettingsModal) {
            showExperienceSettingsModal = false
        } else if (showAtmosphereContrastDialog) {
            showAtmosphereContrastDialog = false
        } else if (showAnimationModal) {
            showAnimationModal = false
        } else if (showSwipeHudModal) {
            showSwipeHudModal = false
        } else if (showAmbientGlowModal) {
            showAmbientGlowModal = false
        } else if (showNewSectionDialog) {
            showNewSectionDialog = false
        } else if (showUnsavedSwitchDialog) {
            showUnsavedSwitchDialog = false
            pendingTemplateToSwitch = null
        } else if (showUnsavedExitDialog) {
            showUnsavedExitDialog = false
        } else {
            requestExit()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(StudioDesignTokens.Canvas)
            .systemBarsPadding()
    ) {
        Column(
            modifier = Modifier.fillMaxSize()
        ) {
            // ================= TOP STUDIO ACTION BAR =================
            StudioTopBar(
                onClose = ::requestExit,
                onOpenTemplates = { showTemplateDialog = true },
                activePresetName = currentPresetName,
                onUpdatePreset = ::handleUpdatePreset,
                onSaveAsPreset = {
                    presetNameInput = ""
                    closeAfterSavePreset = false
                    showSavePresetDialog = true
                },
                onOpenPillTheming = { showPillThemeDialog = true },
                onOpenMasterIconStyle = { showMasterIconStyleModal = true },
                onOpenAtmosphereContrast = { showAtmosphereContrastDialog = true },
                onOpenExperienceSettings = { showExperienceSettingsModal = true },
                onResetFullLayout = ::handleResetFullLayout,
                onSave = ::handleDone
            )

            // ================= STICKY TOP PREVIEW STAGE =================
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 16.dp, end = 16.dp, top = 4.dp, bottom = 4.dp)
            ) {
                StudioPreviewContainer(
                    config = workingConfig,
                    activeZoneId = activeZoneId,
                    selectedScrimId = editingScrimId,
                    onSelectZone = { activeZoneId = it },
                    onSelectScrim = { editingScrimId = it }
                )
            }

            // ================= SCROLLABLE WORKSPACE =================
            Column(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                if (workingConfig.sections.isNotEmpty()) {
                    // 2. UNIFIED SECTION BAR (Option B: Section Dropdown + ▲/▼/↺ Nudge Buttons)
                    val screenCfg = androidx.compose.ui.platform.LocalConfiguration.current
                    val landscapeHeightDp = minOf(screenCfg.screenWidthDp, screenCfg.screenHeightDp).toFloat().coerceAtLeast(240f)
                    val nudgeStepPercent = 2f / landscapeHeightDp
                    StudioUnifiedSectionBar(
                        activeZoneId = activeZoneId,
                        config = workingConfig,
                        onOpenDropdown = { showSectionDropdown = true },
                        onAddSection = { showNewSectionDialog = true },
                        onNudgeUp = {
                            commitConfig(workingConfig.withSectionNudgePercent(activeZoneId, -nudgeStepPercent))
                        },
                        onNudgeDown = {
                            commitConfig(workingConfig.withSectionNudgePercent(activeZoneId, nudgeStepPercent))
                        },
                        onResetPosition = {
                            commitConfig(workingConfig.withResetSectionPosition(activeZoneId))
                        }
                    )

                    // 3. ACTIVE SECTION CONTAINER CARD
                    StudioActiveSectionCard(
                        zoneId = activeZoneId,
                        tokens = displayedTokens,
                        config = workingConfig,
                        onReorder = ::handleReorder,
                        onDelete = ::handleDelete,
                        onUpdate = ::handleUpdate,
                        onUpdateConfig = ::commitConfig,
                        onResetSection = ::handleResetActiveSection,
                        onOpenAddCatalog = { showCatalogSheet = true },
                        appSettings = appSettings,
                        onUpdateSettings = onUpdateSettings
                    )
                } else {
                    StudioEmptyCanvasCard(
                        onAddSection = { showNewSectionDialog = true },
                        onOpenTemplates = { showTemplateDialog = true }
                    )
                }

                Spacer(Modifier.height(40.dp))
            }
        }

        // ================= BOTTOM SHEET CATALOG DRAWER =================
        AnimatedVisibility(
            visible = showCatalogSheet,
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier.fillMaxSize()
        ) {
            val currentSectionTitle = workingConfig.sections.find { it.id == activeZoneId }?.title ?: StudioZoneId.displayName(activeZoneId)
            StudioCatalogBottomSheet(
                zoneName = currentSectionTitle,
                activeZoneId = activeZoneId,
                currentTokens = displayedTokens,
                existingTokenIds = displayedTokens.map { it.id }.toSet(),
                existingScrimIds = workingConfig.scrims.map { it.id }.toSet(),
                currentAnimationMode = workingConfig.controlsAnimation,
                onDismiss = { showCatalogSheet = false },
                onAddToken = { token ->
                    handleAddToken(token)
                },
                onAddScrim = { scrimId ->
                    val exists = workingConfig.scrims.any { it.id == scrimId }
                    if (!exists) {
                        val newScrim = when (scrimId) {
                            "scrim_youtube" -> StudioLayoutConfig.createYouTubeScrim()
                            "scrim_top" -> StudioScrim(
                                id = "scrim_top",
                                name = "Top Scrim",
                                yPercent = 0.0f,
                                xPercent = 0.5f,
                                widthPercent = 100f,
                                heightDp = 88f,
                                heightPercent = 22.5f,
                                opacity = 0.75f,
                                diffusion = "uniform",
                                colorHex = "#000000"
                            )
                            else -> StudioScrim(
                                id = "scrim_bottom",
                                name = "Bottom Scrim",
                                yPercent = 1.0f,
                                xPercent = 0.5f,
                                widthPercent = 100f,
                                heightDp = 88f,
                                heightPercent = 22.5f,
                                opacity = 0.75f,
                                diffusion = "uniform",
                                colorHex = "#000000"
                            )
                        }
                        commitConfig(workingConfig.copy(scrims = workingConfig.scrims + newScrim))
                    }
                    editingScrimId = scrimId
                    showCatalogSheet = false
                },
                isAmbientGlowActive = workingConfig.ambientGlowEnabled,
                isAtmosphereContrastActive = workingConfig.enableTextShadow || workingConfig.enableIconShadow,
                onOpenControlsAnimation = {
                    showCatalogSheet = false
                    showAnimationModal = true
                },
                onOpenSwipeHud = {
                    showCatalogSheet = false
                    showSwipeHudModal = true
                },
                onOpenAmbientGlow = {
                    showCatalogSheet = false
                    showAmbientGlowModal = true
                },
                onOpenAtmosphereContrast = {
                    showCatalogSheet = false
                    showAtmosphereContrastDialog = true
                }
            )
        }

        // ================= SECTION SELECTOR DIALOG =================
        if (showSectionDropdown) {
            StudioSectionSelectorDialog(
                currentZoneId = activeZoneId,
                config = workingConfig,
                onSelectZone = {
                    activeZoneId = it
                    showSectionDropdown = false
                },
                onOpenNewSection = {
                    showSectionDropdown = false
                    showNewSectionDialog = true
                },
                onDeleteSection = { sectionId ->
                    val updatedSections = workingConfig.sections.filterNot { it.id == sectionId }
                    if (activeZoneId == sectionId) {
                        activeZoneId = updatedSections.firstOrNull()?.id ?: ""
                    }
                    commitConfig(workingConfig.copy(sections = updatedSections))
                },
                onDismiss = { showSectionDropdown = false }
            )
        }

        // ================= MASTER PILL THEME & OPTICS DESIGNER =================
        if (showPillThemeDialog) {
            CustomPillDesignerDialog(
                initialSpec = workingConfig.masterPillSpec?.toUiPillSpec()
                    ?: workingConfig.resolveMasterPillSpec().toUiPillSpec(),
                targetTokenLabel = "Master Player Theme",
                isMasterDesigner = true,
                masterPillsEnabled = workingConfig.headerButtonStyle == "glass",
                onApplyMaster = { newUiSpec, pillsEnabled ->
                    commitConfig(
                        workingConfig.copy(
                            masterPillSpec = newUiSpec.toDataPillSpec(),
                            pillTheme = newUiSpec.recipe,
                            headerButtonStyle = if (pillsEnabled) "glass" else "frameless"
                        )
                    )
                    showPillThemeDialog = false
                },
                onApply = { newUiSpec ->
                    commitConfig(
                        workingConfig.copy(
                            masterPillSpec = newUiSpec.toDataPillSpec(),
                            pillTheme = newUiSpec.recipe
                        )
                    )
                    showPillThemeDialog = false
                },
                onResetToMaster = {
                    commitConfig(
                        workingConfig.copy(
                            masterPillSpec = null,
                            pillTheme = StudioPillTheme.LEGIT_APPLE_DEFAULT,
                            headerButtonStyle = "glass"
                        )
                    )
                    showPillThemeDialog = false
                },
                onDismiss = { showPillThemeDialog = false }
            )
        }

        if (showMasterIconStyleModal) {
            StudioMasterIconStyleModal(
                currentIconSet = workingConfig.iconSet,
                hasCustomOverrides = workingConfig.hasAnyCustomIconOverrides(),
                onSelectStyle = { newStyle ->
                    commitConfig(workingConfig.copy(iconSet = newStyle))
                },
                onResetCustomOverrides = {
                    commitConfig(workingConfig.resetAllCustomIconsToMaster())
                    Toast.makeText(context, "All custom token icons reset to Master", Toast.LENGTH_SHORT).show()
                },
                onDismiss = { showMasterIconStyleModal = false }
            )
        }

        // ================= SCRIM INSPECTOR BOTTOM SHEET =================
        AnimatedVisibility(
            visible = editingScrimId != null,
            enter = fadeIn() + slideInVertically { it },
            exit = fadeOut() + slideOutVertically { it },
            modifier = Modifier.fillMaxSize()
        ) {
            val currentScrim = workingConfig.scrims.find { it.id == editingScrimId }
            if (currentScrim != null) {
                StudioScrimInspectorSheet(
                    scrim = currentScrim,
                    onUpdateScrim = { modified ->
                        val updated = workingConfig.scrims.map { if (it.id == modified.id) modified else it }
                        commitConfig(workingConfig.copy(scrims = updated))
                    },
                    onDeleteScrim = {
                        val updated = workingConfig.scrims.filterNot { it.id == currentScrim.id }
                        commitConfig(workingConfig.copy(scrims = updated))
                        editingScrimId = null
                    },
                    onResetDefaults = {
                        val reset = when (currentScrim.id) {
                            "scrim_youtube" -> StudioLayoutConfig.createYouTubeScrim()
                            "scrim_top" -> StudioScrim(
                                id = "scrim_top",
                                name = "Top Scrim",
                                yPercent = 0.0f,
                                xPercent = 0.5f,
                                widthPercent = 100f,
                                heightDp = 88f,
                                heightPercent = 22.5f,
                                opacity = 0.75f,
                                diffusion = "uniform",
                                colorHex = "#000000"
                            )
                            else -> StudioScrim(
                                id = "scrim_bottom",
                                name = "Bottom Scrim",
                                yPercent = 1.0f,
                                xPercent = 0.5f,
                                widthPercent = 100f,
                                heightDp = 88f,
                                heightPercent = 22.5f,
                                opacity = 0.75f,
                                diffusion = "uniform",
                                colorHex = "#000000"
                            )
                        }
                        val updated = workingConfig.scrims.map { if (it.id == currentScrim.id) reset else it }
                        commitConfig(workingConfig.copy(scrims = updated))
                    },
                    onDismiss = { editingScrimId = null }
                )
            }
        }

        // ================= NEW CUSTOM SECTION MODAL =================
        if (showNewSectionDialog) {
            StudioNewSectionModal(
                onDismiss = { showNewSectionDialog = false },
                onAddSection = { title: String, orientation: String, yPercent: Float, boundsMode: String, itemSpacingDp: Float, xPercent: Float ->
                    val newId = "custom_${System.currentTimeMillis()}"
                    val newSection = StudioSection(
                        id = newId,
                        title = title,
                        orientation = orientation,
                        yPercent = yPercent,
                        xPercent = xPercent,
                        boundsMode = boundsMode,
                        itemSpacingDp = itemSpacingDp,
                        tokens = emptyList()
                    )
                    val updatedSections = workingConfig.sections + newSection
                    activeZoneId = newId
                    commitConfig(workingConfig.copy(sections = updatedSections))
                    showNewSectionDialog = false
                }
            )
        }

        // ================= PRESETS & TEMPLATES PICKER MODAL =================
        if (showTemplateDialog) {
            StudioPresetsAndTemplatesModal(
                savedPresets = savedPresets,
                activePresetName = currentPresetName,
                onDismiss = { showTemplateDialog = false },
                onSelectFactoryTemplate = { name, template ->
                    requestSelectPreset(name, template)
                },
                onSelectSavedPreset = { preset ->
                    requestSelectPreset(preset.name, preset.config)
                },
                onDeleteSavedPreset = { presetToDelete ->
                    val updatedList = savedPresets.filterNot { it.name.equals(presetToDelete.name, ignoreCase = true) }
                    savedPresets = updatedList
                    val newActiveName = if (currentPresetName == presetToDelete.name) null else currentPresetName
                    currentPresetName = newActiveName
                    onUpdateSettings?.invoke(appSettings.copy(savedStudioPresets = updatedList, activePresetName = newActiveName))
                    if (currentPresetName == presetToDelete.name) {
                        currentPresetName = null
                    }
                    Toast.makeText(context, "Preset '${presetToDelete.name}' deleted", Toast.LENGTH_SHORT).show()
                }
            )
        }

        if (showExperienceSettingsModal) {
            StudioExperienceSettingsModal(
                config = workingConfig,
                onUpdateConfig = { newCfg ->
                    commitConfig(newCfg)
                    onUpdateSettings?.invoke(newCfg.applyTo(appSettings))
                },
                onDismiss = { showExperienceSettingsModal = false }
            )
        }

        // ================= CONTROLS ANIMATION MODAL =================
        if (showAnimationModal) {
            StudioAnimationBottomSheet(
                currentAnimation = workingConfig.controlsAnimation,
                onSelectAnimation = { anim ->
                    val updated = workingConfig.copy(controlsAnimation = anim)
                    commitConfig(updated)
                    onUpdateSettings?.invoke(updated.applyTo(appSettings))
                },
                onDismiss = { showAnimationModal = false }
            )
        }

        // ================= VOLUME & BRIGHTNESS HUD MODAL =================
        if (showSwipeHudModal) {
            StudioSwipeHudBottomSheet(
                currentStyle = workingConfig.swipeOverlayStyle,
                currentContainerMode = workingConfig.swipeOverlayContainerMode,
                onSelectStyle = { style ->
                    val updated = workingConfig.copy(swipeOverlayStyle = style)
                    commitConfig(updated)
                    onUpdateSettings?.invoke(updated.applyTo(appSettings))
                },
                onSelectContainerMode = { mode ->
                    val updated = workingConfig.copy(swipeOverlayContainerMode = mode)
                    commitConfig(updated)
                    onUpdateSettings?.invoke(updated.applyTo(appSettings))
                },
                onDismiss = { showSwipeHudModal = false }
            )
        }

        // ================= AMBIENT GLOW (ATMOSPHERE) MODAL =================
        if (showAmbientGlowModal) {
            StudioAmbientGlowBottomSheet(
                config = workingConfig,
                onUpdateConfig = { updated -> commitConfig(updated) },
                onDismiss = { showAmbientGlowModal = false }
            )
        }

        // ================= ATMOSPHERE & CONTRAST MODAL =================
        if (showAtmosphereContrastDialog) {
            StudioAtmosphereContrastDialog(
                config = workingConfig,
                onApply = { textShadow, iconShadow ->
                    commitConfig(
                        workingConfig.copy(
                            enableTextShadow = textShadow,
                            enableIconShadow = iconShadow
                        )
                    )
                    showAtmosphereContrastDialog = false
                },
                onDismiss = { showAtmosphereContrastDialog = false }
            )
        }

        // ================= SAVE AS PRESET MODAL =================
        if (showSavePresetDialog) {
            val colors = LocalFreedomColors.current
            val savePresetFocusRequester = remember { FocusRequester() }
            LaunchedEffect(Unit) {
                kotlinx.coroutines.delay(100L)
                savePresetFocusRequester.requestFocus()
            }
            androidx.compose.ui.window.Dialog(onDismissRequest = { showSavePresetDialog = false }) {
                Box(
                    modifier = Modifier
                        .width(320.dp)
                        .clip(RoundedCornerShape(28.dp))
                        .background(colors.surfaceContainerHigh)
                        .border(1.dp, colors.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(28.dp))
                        .padding(24.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(14.dp)) {
                        BasicText(
                            text = "Save Layout as Preset",
                            style = TextStyle(color = colors.text, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                        )
                        BasicText(
                            text = "Save your current studio configuration into your layout library presets.",
                            style = TextStyle(color = colors.onSurfaceVariant, fontSize = 12.sp)
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(colors.text.copy(alpha = 0.06f))
                                .border(1.dp, colors.outlineVariant, RoundedCornerShape(14.dp))
                                .padding(horizontal = 12.dp),
                            contentAlignment = Alignment.CenterStart
                        ) {
                            if (presetNameInput.isEmpty()) {
                                BasicText(
                                    text = "e.g. Gaming, Minimal, Commute",
                                    style = TextStyle(color = colors.textSecondary, fontSize = 13.sp)
                                )
                            }
                            androidx.compose.foundation.text.BasicTextField(
                                value = presetNameInput,
                                onValueChange = { presetNameInput = it },
                                textStyle = TextStyle(color = colors.text, fontSize = 13.sp),
                                cursorBrush = androidx.compose.ui.graphics.SolidColor(colors.accent),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .focusRequester(savePresetFocusRequester)
                            )
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(colors.text.copy(alpha = 0.08f))
                                    .clickable { showSavePresetDialog = false },
                                contentAlignment = Alignment.Center
                            ) {
                                BasicText("Cancel", maxLines = 1, style = TextStyle(color = colors.text, fontSize = 13.sp))
                            }
                            val canSave = presetNameInput.isNotBlank()
                            val onAccentColor = com.freedom.player.core.ui.contrastTextOn(colors.accent)
                            Box(
                                modifier = Modifier
                                    .weight(1.2f)
                                    .height(48.dp)
                                    .clip(RoundedCornerShape(50))
                                    .background(if (canSave) colors.accent else colors.text.copy(alpha = 0.08f))
                                    .clickable(enabled = canSave) {
                                        val trimmedName = presetNameInput.trim()
                                        val enforced = workingConfig.withEnforcedIndestructibles()
                                        val newPreset = NamedStudioPreset(name = trimmedName, config = enforced)
                                        val existingIndex = savedPresets.indexOfFirst { it.name.equals(trimmedName, ignoreCase = true) }
                                        val updatedPresets = if (existingIndex != -1) {
                                            savedPresets.toMutableList().apply { this[existingIndex] = newPreset }
                                        } else {
                                            savedPresets + newPreset
                                        }
                                        savedPresets = updatedPresets
                                        currentPresetName = trimmedName
                                        sessionInitialConfig = enforced
                                        sessionInitialPresetName = trimmedName
                                        onSavePreset?.invoke(trimmedName, enforced)
                                        showSavePresetDialog = false
                                        presetNameInput = ""
                                        if (closeAfterSavePreset) {
                                            closeAfterSavePreset = false
                                            onClose()
                                        }
                                        pendingTemplateToSwitch?.let { pending ->
                                            val (pName, pConfig) = pending
                                            pendingTemplateToSwitch = null
                                            applyLoadedPreset(pName, pConfig)
                                            showTemplateDialog = false
                                        }
                                    },
                                contentAlignment = Alignment.Center
                            ) {
                                BasicText(
                                    "Save Preset",
                                    maxLines = 1,
                                    style = TextStyle(
                                        color = if (canSave) onAccentColor else colors.onSurfaceVariant,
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

        // ================= UNSAVED CHANGES ON EXIT DIALOG =================
        if (showUnsavedExitDialog) {
            val colors = LocalFreedomColors.current
            androidx.compose.ui.window.Dialog(onDismissRequest = { showUnsavedExitDialog = false }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .clip(RoundedCornerShape(28.dp))
                        .background(colors.surfaceContainerHigh)
                        .border(1.dp, colors.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(28.dp))
                        .padding(24.dp)
                ) {
                    BasicText(
                        text = "Unsaved Changes",
                        style = TextStyle(color = colors.text, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    BasicText(
                        text = "You have modified the layout in this session. Save changes before leaving?",
                        style = TextStyle(color = colors.onSurfaceVariant, fontSize = 13.5.sp, lineHeight = 19.sp)
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .clip(CircleShape)
                                .background(colors.accent)
                                .clickable {
                                    showUnsavedExitDialog = false
                                    handleDone()
                                }
                        ) {
                            BasicText(
                                text = "SAVE & EXIT",
                                style = TextStyle(color = contrastTextOn(colors.accent), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(CircleShape)
                                    .background(FreedomPalette.DangerRed.copy(alpha = 0.14f))
                                    .clickable {
                                        showUnsavedExitDialog = false
                                        onClose()
                                    }
                            ) {
                                BasicText(
                                    text = "DISCARD",
                                    style = TextStyle(color = FreedomPalette.DangerRed, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                )
                            }

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(CircleShape)
                                    .background(colors.surfaceContainer)
                                    .clickable {
                                        showUnsavedExitDialog = false
                                    }
                            ) {
                                BasicText(
                                    text = "CANCEL",
                                    style = TextStyle(color = colors.text, fontSize = 13.sp, fontWeight = FontWeight.Medium)
                                )
                            }
                        }
                    }
                }
            }
        }

        // ================= UNSAVED CHANGES ON SWITCH PRESET DIALOG =================
        if (showUnsavedSwitchDialog) {
            val colors = LocalFreedomColors.current
            val targetName = pendingTemplateToSwitch?.first ?: "preset"
            androidx.compose.ui.window.Dialog(onDismissRequest = {
                showUnsavedSwitchDialog = false
                pendingTemplateToSwitch = null
            }) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth(0.92f)
                        .clip(RoundedCornerShape(28.dp))
                        .background(colors.surfaceContainerHigh)
                        .border(1.dp, colors.outlineVariant.copy(alpha = 0.5f), RoundedCornerShape(28.dp))
                        .padding(24.dp)
                ) {
                    BasicText(
                        text = "Save Changes First?",
                        style = TextStyle(color = colors.text, fontSize = 19.sp, fontWeight = FontWeight.Bold)
                    )

                    Spacer(modifier = Modifier.height(10.dp))

                    BasicText(
                        text = "You have unsaved changes in the editor. Would you like to save them before switching to '$targetName'?",
                        style = TextStyle(color = colors.onSurfaceVariant, fontSize = 13.5.sp, lineHeight = 19.sp)
                    )

                    Spacer(modifier = Modifier.height(24.dp))

                    Column(
                        modifier = Modifier.fillMaxWidth(),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Box(
                            contentAlignment = Alignment.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(44.dp)
                                .clip(CircleShape)
                                .background(colors.accent)
                                .clickable {
                                    showUnsavedSwitchDialog = false
                                    val isFactory = StudioTemplates.isFactoryPreset(currentPresetName)
                                    if (isFactory) {
                                        presetNameInput = ""
                                        closeAfterSavePreset = false
                                        showSavePresetDialog = true
                                    } else {
                                        currentPresetName?.let { name ->
                                            val enforced = workingConfig.withEnforcedIndestructibles()
                                            val newPreset = NamedStudioPreset(name = name, config = enforced)
                                            val existingIndex = savedPresets.indexOfFirst { it.name.equals(name, ignoreCase = true) }
                                            val updatedPresets = if (existingIndex != -1) {
                                                savedPresets.toMutableList().apply { this[existingIndex] = newPreset }
                                            } else {
                                                savedPresets + newPreset
                                            }
                                            savedPresets = updatedPresets
                                            onUpdatePreset?.invoke(name, enforced)
                                        }
                                        pendingTemplateToSwitch?.let { pending ->
                                            val (pName, pConfig) = pending
                                            pendingTemplateToSwitch = null
                                            applyLoadedPreset(pName, pConfig)
                                            showTemplateDialog = false
                                        }
                                    }
                                }
                        ) {
                            BasicText(
                                text = "SAVE & SWITCH",
                                style = TextStyle(color = contrastTextOn(colors.accent), fontSize = 13.sp, fontWeight = FontWeight.Bold)
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(CircleShape)
                                    .background(FreedomPalette.DangerRed.copy(alpha = 0.14f))
                                    .clickable {
                                        showUnsavedSwitchDialog = false
                                        pendingTemplateToSwitch?.let { pending ->
                                            val (pName, pConfig) = pending
                                            pendingTemplateToSwitch = null
                                            applyLoadedPreset(pName, pConfig)
                                            showTemplateDialog = false
                                        }
                                    }
                            ) {
                                BasicText(
                                    text = "DISCARD",
                                    style = TextStyle(color = FreedomPalette.DangerRed, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                                )
                            }

                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier
                                    .weight(1f)
                                    .height(44.dp)
                                    .clip(CircleShape)
                                    .background(colors.surfaceContainer)
                                    .clickable {
                                        showUnsavedSwitchDialog = false
                                        pendingTemplateToSwitch = null
                                    }
                            ) {
                                BasicText(
                                    text = "CANCEL",
                                    style = TextStyle(color = colors.text, fontSize = 13.sp, fontWeight = FontWeight.Medium)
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
private fun StudioEmptyCanvasCard(
    onAddSection: () -> Unit,
    onOpenTemplates: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(StudioDesignTokens.Surface1)
            .border(1.dp, StudioDesignTokens.Hairline, RoundedCornerShape(14.dp))
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        BasicText(
            text = "CANVAS IS EMPTY",
            style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 15.sp, fontWeight = FontWeight.Bold, letterSpacing = 0.5.sp)
        )
        BasicText(
            text = "You have no active sections. Add a custom section to start building your player layout, or clone a starter template.",
            style = TextStyle(color = StudioDesignTokens.InkSecondary, fontSize = 12.5.sp, lineHeight = 17.sp, textAlign = androidx.compose.ui.text.style.TextAlign.Center),
            modifier = Modifier.padding(horizontal = 8.dp)
        )
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(CircleShape)
                    .background(StudioDesignTokens.AccentPrimary)
                    .clickable { onAddSection() },
                contentAlignment = Alignment.Center
            ) {
                BasicText(
                    text = "+ Add Section",
                    style = TextStyle(color = StudioDesignTokens.OnAccentPrimary, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                )
            }
            Box(
                modifier = Modifier
                    .weight(1f)
                    .height(44.dp)
                    .clip(CircleShape)
                    .background(StudioDesignTokens.Surface2)
                    .border(1.dp, StudioDesignTokens.Hairline, CircleShape)
                    .clickable { onOpenTemplates() },
                contentAlignment = Alignment.Center
            ) {
                BasicText(
                    text = "Load Template",
                    style = TextStyle(color = StudioDesignTokens.InkPrimary, fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                )
            }
        }
    }
}
