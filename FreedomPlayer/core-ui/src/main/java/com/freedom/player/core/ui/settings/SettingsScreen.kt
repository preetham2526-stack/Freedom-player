package com.freedom.player.core.ui.settings

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.animation.*
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import com.freedom.player.core.data.AppSettings
import com.freedom.player.core.data.MediaLibraryStore
import com.freedom.player.core.ui.LocalFreedomColors
import com.freedom.player.core.ui.components.*
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.window.Dialog
import com.freedom.player.core.data.NamedStudioPreset
import com.freedom.player.core.data.StudioTemplates
import kotlinx.coroutines.launch
import java.io.File

enum class SettingsCategory(
    val title: String,
    val description: String,
    val icon: String,
    val badge: String,
    val iconRes: Int
) {
    THEME(
        title = "Appearance & Theme",
        description = "App colors, OLED Black, Midnight & themes",
        icon = "🎨",
        badge = "2 items",
        iconRes = com.freedom.player.core.ui.R.drawable.ic_m3_palette
    ),
    LIBRARY(
        title = "Library & Browser",
        description = "Default views, sorting, thumbnail cache & history",
        icon = "📁",
        badge = "6 items",
        iconRes = com.freedom.player.core.ui.R.drawable.ic_m3_folder
    ),
    PLAYER_UI(
        title = "Player & Interface",
        description = "Resume playback, controls timeout, landscape layout, aspect ratio & brightness",
        icon = "🎬",
        badge = "12 items",
        iconRes = com.freedom.player.core.ui.R.drawable.ic_m3_play
    ),
    SEEKBAR(
        title = "Seekbar & Timeline",
        description = "Styles, thickness, chapter cuts & tap-to-seek",
        icon = "⏱️",
        badge = "4 items",
        iconRes = com.freedom.player.core.ui.R.drawable.ic_m3_tune
    ),
    GESTURES(
        title = "Gestures & Controls",
        description = "Swipe styles, speed gesture, double tap seek, 2x hold",
        icon = "👆",
        badge = "6 items",
        iconRes = com.freedom.player.core.ui.R.drawable.ic_m3_touch_app
    ),
    AUDIO_ENGINE(
        title = "Audio & Engine",
        description = "Equalizer presets, 10-band audio EQ, speed, loop & automation",
        icon = "🔊",
        badge = "6 items",
        iconRes = com.freedom.player.core.ui.R.drawable.ic_m3_volume_up
    ),
    NOTIFICATION(
        title = "Background & Notification",
        description = "Background play, notification preview, artwork & button actions",
        icon = "🔔",
        badge = "4 items",
        iconRes = com.freedom.player.core.ui.R.drawable.ic_m3_background_play
    ),
    SUBTITLES(
        title = "Subtitles & Language",
        description = "Preferred language, font size, colors, vertical alignment & providers",
        icon = "💬",
        badge = "9 items",
        iconRes = com.freedom.player.core.ui.R.drawable.ic_m3_subtitles
    ),
    LAB(
        title = "Advanced & Backup",
        description = "Settings backup, export/import, presets & experimental features",
        icon = "💾",
        badge = "14 items",
        iconRes = com.freedom.player.core.ui.R.drawable.ic_m3_settings
    )
}

enum class SettingRowType { Switch, DialogChoice, Action }

data class SearchableSetting(
    val id: String,
    val title: String,
    val description: String,
    val category: SettingsCategory,
    val type: SettingRowType,
    val keywords: List<String> = emptyList(),
    val currentValue: String? = null,
    val subpage: String? = null,
    val subpageTitle: String? = null
)

private data class SettingsNavTarget(
    val isSearch: Boolean,
    val category: SettingsCategory?,
    val subpage: String?
)

private fun getNavDepth(target: SettingsNavTarget): Int {
    if (target.subpage != null) return 2
    if (target.category != null) return 1
    return 0
}

@Composable
fun SettingsScreen(
    onBack: () -> Unit,
    onCloseStudio: (() -> Unit)? = null,
    onSettingsUpdated: ((AppSettings) -> Unit)? = null,
    initialOpenStudio: Boolean = false,
    initialSettings: AppSettings? = null,
    onReplayOnboardingTour: () -> Unit = {}
) {
    val colors = LocalFreedomColors.current
    val context = LocalContext.current
        val store = remember { MediaLibraryStore(context) }
        val scope = rememberCoroutineScope()

        var searchQuery by remember { mutableStateOf("") }
        var activeCategory by remember { mutableStateOf<SettingsCategory?>(null) }
        var highlightTargetSetting by remember { mutableStateOf<String?>(null) }
        val recentSearches = remember { mutableStateListOf<String>() }
        var appSettings by remember { mutableStateOf(initialSettings ?: store.getInitialAppSettings()) }
        val searchFocusRequester = remember { FocusRequester() }

        LaunchedEffect(highlightTargetSetting) {
            if (highlightTargetSetting != null) {
                kotlinx.coroutines.delay(2000L)
                highlightTargetSetting = null
            }
        }

    // Dialog control states
    val dialogState = remember { SettingsDialogState() }
    var showLayoutStudio by remember { mutableStateOf(initialOpenStudio) }

    var activeSubpage by remember { mutableStateOf<String?>(null) }

    // Library preference states (Folder and Video defaults)
    var folderViewIsList by remember { mutableStateOf(false) }
    var folderColumnCount by remember { mutableStateOf(3) }
    var folderSortMode by remember { mutableStateOf("Title") }
    var folderSortAscending by remember { mutableStateOf(true) }
    var folderGroupBy by remember { mutableStateOf("Do not group files") }

    var videoViewIsList by remember { mutableStateOf(false) }
    var videoColumnCount by remember { mutableStateOf(2) }
    var videoSortMode by remember { mutableStateOf("Date") }
    var videoSortAscending by remember { mutableStateOf(false) }
    var videoGroupBy by remember { mutableStateOf("Do not group files") }

    var thumbnailCacheSizeMb by remember { mutableStateOf(0.0) }


    LaunchedEffect(Unit) {
        val loaded = store.getAppSettings()
        appSettings = loaded
        com.freedom.player.core.network.NetworkPrivacyGate.setPrivacyMode(loaded.privacyMode)
        onSettingsUpdated?.invoke(loaded)

        val (fMode, fAsc) = store.getFolderSortSync()
        folderSortMode = fMode
        folderSortAscending = fAsc
        folderViewIsList = store.getFolderViewTypeSync()
        folderColumnCount = store.getFolderColumnCountSync()
        val (fGrp, _) = store.getFolderGroupBySync()
        folderGroupBy = fGrp

        val (vMode, vAsc) = store.getGlobalVideoSortSync()
        videoSortMode = vMode
        videoSortAscending = vAsc
        videoViewIsList = store.getGlobalVideoViewTypeSync()
        videoColumnCount = store.getGlobalVideoColumnCountSync()
        val (vGrp, _) = store.getGlobalVideoGroupBySync()
        videoGroupBy = vGrp

        try {
            val thumbDir = File(context.cacheDir, "thumbnails")
            val thumbDirV3 = File(context.cacheDir, "thumbnails_v3")
            val b1 = if (thumbDir.exists()) thumbDir.walkTopDown().filter { it.isFile }.sumOf { it.length() } else 0L
            val b2 = if (thumbDirV3.exists()) thumbDirV3.walkTopDown().filter { it.isFile }.sumOf { it.length() } else 0L
            thumbnailCacheSizeMb = (b1 + b2) / (1024.0 * 1024.0)
        } catch (e: Exception) {
            android.util.Log.w("SettingsScreen", "Failed to calculate thumbnail cache size", e)
        }
    }

    fun updateSettings(newSettings: AppSettings) {
        appSettings = newSettings
        store.primeCachedAppSettings(newSettings)
        com.freedom.player.core.network.NetworkPrivacyGate.setPrivacyMode(newSettings.privacyMode)
        onSettingsUpdated?.invoke(newSettings)
        scope.launch {
            store.setAppSettings(newSettings)
        }
    }

    val closeStudioAction = {
        if (onCloseStudio != null) {
            onCloseStudio()
        } else {
            showLayoutStudio = false
        }
    }

    // Intercept back button to return to Settings Hub or parent category if inside a subpage (studio manages its own back)
    BackHandler(enabled = !showLayoutStudio && (activeSubpage != null || activeCategory != null || searchQuery.isNotBlank())) {
        if (searchQuery.isNotBlank()) {
            searchQuery = ""
        } else if (activeSubpage != null) {
            activeSubpage = null
        } else {
            activeCategory = null
        }
    }

    if (showLayoutStudio) {
        val initialStudioLayout = remember(showLayoutStudio) {
            val raw = appSettings.customStudioLayout
                ?: store.getInitialAppSettings().customStudioLayout
                ?: com.freedom.player.core.data.StudioTemplates.clonePillYouTube()
            raw.ensureMigrated()
        }
        LayoutStudioScreen(
            initialConfig = initialStudioLayout,
            appSettings = appSettings,
            onUpdateSettings = { updateSettings(it) },
            onSaveConfig = { updated ->
                val current = if (appSettings.customStudioLayout != null) appSettings else store.getInitialAppSettings()
                val basePresets = store.getSavedStudioPresets().ifEmpty { current.savedStudioPresets }
                val synced = updated.applyTo(current).copy(savedStudioPresets = basePresets, customStudioLayout = updated, isCustomModeActive = true)
                updateSettings(synced)
            },
            onSavePreset = { name, config ->
                val current = if (appSettings.customStudioLayout != null) appSettings else store.getInitialAppSettings()
                val newPreset = NamedStudioPreset(name = name, config = config)
                val basePresets = store.getSavedStudioPresets().ifEmpty { current.savedStudioPresets }
                val existingIndex = basePresets.indexOfFirst { it.name.equals(name, ignoreCase = true) }
                val updatedPresets = if (existingIndex != -1) {
                    basePresets.toMutableList().apply { this[existingIndex] = newPreset }
                } else {
                    basePresets + newPreset
                }
                store.saveSavedStudioPresets(updatedPresets)
                updateSettings(config.applyTo(current).copy(savedStudioPresets = updatedPresets, customStudioLayout = config, activePresetName = name, isCustomModeActive = true))
                android.widget.Toast.makeText(context, "Preset '$name' saved!", android.widget.Toast.LENGTH_SHORT).show()
            },
            onUpdatePreset = { name, config ->
                val current = if (appSettings.customStudioLayout != null) appSettings else store.getInitialAppSettings()
                val newPreset = NamedStudioPreset(name = name, config = config)
                val basePresets = store.getSavedStudioPresets().ifEmpty { current.savedStudioPresets }
                val existingIndex = basePresets.indexOfFirst { it.name.equals(name, ignoreCase = true) }
                val updatedPresets = if (existingIndex != -1) {
                    basePresets.toMutableList().apply { this[existingIndex] = newPreset }
                } else {
                    basePresets + newPreset
                }
                store.saveSavedStudioPresets(updatedPresets)
                updateSettings(config.applyTo(current).copy(savedStudioPresets = updatedPresets, customStudioLayout = config, activePresetName = name, isCustomModeActive = true))
            },
            onClose = closeStudioAction
        )
        return
    }

    // Master search index
    val searchableList = remember(
        appSettings,
        folderViewIsList,
        folderColumnCount,
        folderSortMode,
        folderSortAscending,
        folderGroupBy,
        videoViewIsList,
        videoColumnCount,
        videoSortMode,
        videoSortAscending,
        videoGroupBy
    ) {
        buildSearchableSettingsList(
            appSettings = appSettings,
            folderViewIsList = folderViewIsList,
            folderColumnCount = folderColumnCount,
            folderSortMode = folderSortMode,
            folderSortAscending = folderSortAscending,
            folderGroupBy = folderGroupBy,
            videoViewIsList = videoViewIsList,
            videoColumnCount = videoColumnCount,
            videoSortMode = videoSortMode,
            videoSortAscending = videoSortAscending,
            videoGroupBy = videoGroupBy
        )
    }
    val searchResults = remember(searchQuery, searchableList) {
        if (searchQuery.isBlank()) emptyList()
        else {
            val q = searchQuery.trim()
            searchableList.filter {
                it.title.contains(q, ignoreCase = true) ||
                it.description.contains(q, ignoreCase = true) ||
                it.category.title.contains(q, ignoreCase = true) ||
                it.keywords.any { kw -> kw.contains(q, ignoreCase = true) }
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        // DYNAMIC TOP BAR
        if (activeCategory != null) {
            // Subpage Sticky Header
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.background)
                    .padding(horizontal = 16.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                val onHeaderBack = {
                    if (activeSubpage != null) activeSubpage = null
                    else activeCategory = null
                }
                Box(
                    modifier = Modifier
                        .touchTarget()
                        .size(38.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.08f))
                        .clickable { onHeaderBack() },
                    contentAlignment = Alignment.Center
                ) {
                    BackIcon(color = colors.text, thickness = 3.2f, size = 20.dp, onClick = onHeaderBack)
                }

                Spacer(modifier = Modifier.width(12.dp))

                val pageTitle = when {
                    activeSubpage == "FOLDER_DEFAULTS" -> "Folder Defaults"
                    activeSubpage == "VIDEO_DEFAULTS" -> "Video Defaults"
                    activeSubpage == "LANDSCAPE_LAYOUTS" -> "Landscape Controls"
                    activeCategory != null -> activeCategory?.title ?: "Settings"
                    else -> "Settings"
                }

                BasicText(
                    text = pageTitle,
                    style = TextStyle(color = colors.text, fontSize = 19.sp, fontWeight = FontWeight.Bold),
                    modifier = Modifier.weight(1f),
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        } else {
            // Root Settings Pinned Header (Layout Option A)
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(colors.background)
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .touchTarget()
                                .size(38.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.08f))
                                .clickable { onBack() },
                            contentAlignment = Alignment.Center
                        ) {
                            BackIcon(
                                color = colors.text,
                                thickness = 3.2f,
                                size = 20.dp,
                                onClick = onBack
                            )
                        }
                        Spacer(modifier = Modifier.width(12.dp))
                        BasicText(
                            text = "Settings",
                            style = TextStyle(
                                color = colors.text,
                                fontSize = 22.sp,
                                fontWeight = FontWeight.Bold
                            )
                        )
                    }

                    // Backup & Restore Button
                    Box(
                        modifier = Modifier
                            .touchTarget()
                            .size(38.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.08f))
                            .clickable { dialogState.showBackupDialog = true },
                        contentAlignment = Alignment.Center
                    ) {
                        Image(
                            painter = painterResource(id = com.freedom.player.core.ui.R.drawable.ic_m3_settings),
                            contentDescription = "Backup & Restore",
                            colorFilter = ColorFilter.tint(colors.text),
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }

                // In-place Interactive Search Bar directly on Root Settings Page
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(start = 16.dp, end = 16.dp, bottom = 8.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(colors.surfaceContainer)
                        .border(
                            1.dp,
                            if (searchQuery.isNotEmpty()) colors.accent.copy(alpha = 0.5f) else colors.outlineVariant.copy(alpha = 0.5f),
                            RoundedCornerShape(16.dp)
                        )
                        .padding(horizontal = 14.dp, vertical = 9.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Image(
                        painter = painterResource(id = com.freedom.player.core.ui.R.drawable.ic_m3_search),
                        contentDescription = "Search",
                        colorFilter = ColorFilter.tint(if (searchQuery.isNotEmpty()) colors.accent else colors.textSecondary.copy(alpha = 0.7f)),
                        modifier = Modifier.size(17.dp)
                    )
                    Spacer(modifier = Modifier.width(10.dp))
                    Box(modifier = Modifier.weight(1f)) {
                        if (searchQuery.isEmpty()) {
                            BasicText(
                                "Search settings...",
                                style = TextStyle(color = colors.textSecondary, fontSize = 14.5.sp, fontWeight = FontWeight.Normal)
                            )
                        }
                        BasicTextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            textStyle = TextStyle(color = colors.text, fontSize = 14.5.sp, fontWeight = FontWeight.Normal),
                            cursorBrush = SolidColor(colors.accent),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .focusRequester(searchFocusRequester)
                        )
                    }

                    if (searchQuery.isNotEmpty()) {
                        Box(
                            modifier = Modifier
                                .touchTarget()
                                .size(24.dp)
                                .clip(CircleShape)
                                .background(Color.White.copy(alpha = 0.12f))
                                .clickable { searchQuery = "" },
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText(
                                "✕",
                                style = TextStyle(color = colors.text, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            )
                        }
                    }
                }
            }
        }

        val isSearchActive = searchQuery.isNotBlank()
        val navTarget = remember(isSearchActive, activeCategory, activeSubpage) {
            SettingsNavTarget(
                isSearch = isSearchActive,
                category = activeCategory,
                subpage = activeSubpage
            )
        }

        // CONTENT AREA
        Box(modifier = Modifier.fillMaxSize()) {
            CompositionLocalProvider(LocalHighlightedSettingId provides highlightTargetSetting) {
                AnimatedContent(
                targetState = navTarget,
                transitionSpec = {
                    val animDuration = (220 * appSettings.animationScale).toInt().coerceAtLeast(0)
                    if (animDuration == 0) {
                        EnterTransition.None togetherWith ExitTransition.None
                    } else if (initialState.category == null && targetState.category == null &&
                               initialState.subpage == null && targetState.subpage == null) {
                        // In-place crossfade between root settings cards and search results
                        fadeIn(animationSpec = androidx.compose.animation.core.tween(animDuration)) togetherWith
                        fadeOut(animationSpec = androidx.compose.animation.core.tween(animDuration))
                    } else {
                        val forward = getNavDepth(targetState) >= getNavDepth(initialState)
                        val slideOffset = if (forward) 0.06f else -0.06f
                        val exitOffset = if (forward) -0.06f else 0.06f
                        (fadeIn(animationSpec = androidx.compose.animation.core.tween(animDuration)) +
                         slideInHorizontally(
                             animationSpec = androidx.compose.animation.core.tween(animDuration),
                             initialOffsetX = { (it * slideOffset).toInt() }
                         )) togetherWith
                        (fadeOut(animationSpec = androidx.compose.animation.core.tween(animDuration)) +
                         slideOutHorizontally(
                             animationSpec = androidx.compose.animation.core.tween(animDuration),
                             targetOffsetX = { (it * exitOffset).toInt() }
                         ))
                    }
                },
                label = "SettingsNavTransition"
            ) { nav ->
                when {
                    // CASE 1: SEARCH ACTIVE
                    nav.isSearch -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            if (searchResults.isEmpty()) {
                                item {
                                    Box(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(top = 60.dp, start = 24.dp, end = 24.dp),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Column(
                                            horizontalAlignment = Alignment.CenterHorizontally,
                                            verticalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            BasicText(
                                                text = "No matching settings found",
                                                style = TextStyle(color = colors.text, fontSize = 15.sp, fontWeight = FontWeight.SemiBold)
                                            )
                                            BasicText(
                                                text = "Try searching with a different keyword",
                                                style = TextStyle(color = colors.textSecondary, fontSize = 13.sp)
                                            )
                                        }
                                    }
                                }
                            } else {
                                val grouped = searchResults.groupBy { it.category }
                                grouped.forEach { (category, items) ->
                                    item {
                                        M3SettingsGroupCard(title = category.title) {
                                            items.forEachIndexed { index, item ->
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clip(RoundedCornerShape(10.dp))
                                                        .clickable {
                                                            if (searchQuery.isNotBlank() && !recentSearches.contains(searchQuery.trim())) {
                                                                recentSearches.add(0, searchQuery.trim())
                                                                if (recentSearches.size > 10) recentSearches.removeLast()
                                                            }
                                                            activeCategory = item.category
                                                            activeSubpage = item.subpage
                                                            highlightTargetSetting = item.id
                                                            searchQuery = ""
                                                                                                                    }
                                                        .padding(horizontal = 6.dp, vertical = 11.dp),
                                                    horizontalArrangement = Arrangement.SpaceBetween,
                                                    verticalAlignment = Alignment.CenterVertically
                                                ) {
                                                    Column(modifier = Modifier.weight(1f, fill = false).padding(end = 12.dp)) {
                                                        if (item.subpageTitle != null) {
                                                            BasicText(
                                                                text = item.subpageTitle.uppercase(),
                                                                style = TextStyle(
                                                                    color = colors.accent,
                                                                    fontSize = 10.sp,
                                                                    fontWeight = FontWeight.Bold,
                                                                    letterSpacing = 0.5.sp
                                                                ),
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                            Spacer(modifier = Modifier.height(2.dp))
                                                        }

                                                        BasicText(
                                                            text = item.title,
                                                            style = TextStyle(
                                                                color = colors.text,
                                                                fontSize = 15.sp,
                                                                fontWeight = FontWeight.SemiBold
                                                            ),
                                                            maxLines = 1,
                                                            overflow = TextOverflow.Ellipsis
                                                        )

                                                        if (item.description.isNotBlank()) {
                                                            Spacer(modifier = Modifier.height(2.dp))
                                                            BasicText(
                                                                text = item.description,
                                                                style = TextStyle(
                                                                    color = colors.textSecondary,
                                                                    fontSize = 12.5.sp,
                                                                    lineHeight = 16.sp
                                                                ),
                                                                maxLines = 1,
                                                                overflow = TextOverflow.Ellipsis
                                                            )
                                                        }
                                                    }

                                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                                        if (item.currentValue != null && item.currentValue.isNotBlank()) {
                                                            val isHighlight = item.currentValue == "ON" || item.currentValue == "BOTH" || item.currentValue == "CENTER"
                                                            Box(
                                                                modifier = Modifier
                                                                    .background(
                                                                        if (isHighlight) colors.accent.copy(alpha = 0.18f) else colors.surfaceContainerHigh,
                                                                        RoundedCornerShape(6.dp)
                                                                    )
                                                                    .padding(horizontal = 8.dp, vertical = 3.dp)
                                                            ) {
                                                                BasicText(
                                                                    text = item.currentValue,
                                                                    style = TextStyle(
                                                                        color = if (isHighlight) colors.accent else colors.textSecondary,
                                                                        fontSize = 11.sp,
                                                                        fontWeight = FontWeight.Bold
                                                                    )
                                                                )
                                                            }
                                                            Spacer(modifier = Modifier.width(8.dp))
                                                        }
                                                        BasicText("›", style = TextStyle(color = colors.textSecondary.copy(alpha = 0.5f), fontSize = 18.sp))
                                                    }
                                                }
                                                if (index < items.lastIndex) {
                                                    M3CardDivider()
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }

                    // CASE 2: ROOT SETTINGS HUB (M3 Grouped Cards)
                    nav.category == null -> {
                        LazyColumn(
                            modifier = Modifier.fillMaxSize(),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 6.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            // Section 1: Appearance & Display
                            item {
                                M3SettingsGroupCard(title = "Appearance & Display") {
                                    MorphePreferenceRow(
                                        title = SettingsCategory.THEME.title,
                                        description = SettingsCategory.THEME.description,
                                        iconRes = SettingsCategory.THEME.iconRes,
                                        iconInBox = true,
                                        showChevron = true,
                                        onClick = { activeCategory = SettingsCategory.THEME }
                                    )
                                    M3CardDivider()
                                    MorphePreferenceRow(
                                        title = SettingsCategory.LIBRARY.title,
                                        description = SettingsCategory.LIBRARY.description,
                                        iconRes = SettingsCategory.LIBRARY.iconRes,
                                        iconInBox = true,
                                        showChevron = true,
                                        onClick = { activeCategory = SettingsCategory.LIBRARY }
                                    )
                                }
                            }

                            // Section 2: Playback & Controls
                            item {
                                M3SettingsGroupCard(title = "Playback & Controls") {
                                    MorphePreferenceRow(
                                        title = SettingsCategory.PLAYER_UI.title,
                                        description = SettingsCategory.PLAYER_UI.description,
                                        iconRes = SettingsCategory.PLAYER_UI.iconRes,
                                        iconInBox = true,
                                        showChevron = true,
                                        onClick = { activeCategory = SettingsCategory.PLAYER_UI }
                                    )
                                    M3CardDivider()
                                    MorphePreferenceRow(
                                        title = SettingsCategory.SEEKBAR.title,
                                        description = SettingsCategory.SEEKBAR.description,
                                        iconRes = SettingsCategory.SEEKBAR.iconRes,
                                        iconInBox = true,
                                        showChevron = true,
                                        onClick = { activeCategory = SettingsCategory.SEEKBAR }
                                    )
                                    M3CardDivider()
                                    MorphePreferenceRow(
                                        title = SettingsCategory.GESTURES.title,
                                        description = SettingsCategory.GESTURES.description,
                                        iconRes = SettingsCategory.GESTURES.iconRes,
                                        iconInBox = true,
                                        showChevron = true,
                                        onClick = { activeCategory = SettingsCategory.GESTURES }
                                    )
                                }
                            }

                            // Section 3: Audio & Subtitles
                            item {
                                M3SettingsGroupCard(title = "Audio & Subtitles") {
                                    MorphePreferenceRow(
                                        title = SettingsCategory.AUDIO_ENGINE.title,
                                        description = SettingsCategory.AUDIO_ENGINE.description,
                                        iconRes = SettingsCategory.AUDIO_ENGINE.iconRes,
                                        iconInBox = true,
                                        showChevron = true,
                                        onClick = { activeCategory = SettingsCategory.AUDIO_ENGINE }
                                    )
                                    M3CardDivider()
                                    MorphePreferenceRow(
                                        title = SettingsCategory.NOTIFICATION.title,
                                        description = SettingsCategory.NOTIFICATION.description,
                                        iconRes = SettingsCategory.NOTIFICATION.iconRes,
                                        iconInBox = true,
                                        showChevron = true,
                                        onClick = { activeCategory = SettingsCategory.NOTIFICATION }
                                    )
                                    M3CardDivider()
                                    MorphePreferenceRow(
                                        title = SettingsCategory.SUBTITLES.title,
                                        description = SettingsCategory.SUBTITLES.description,
                                        iconRes = SettingsCategory.SUBTITLES.iconRes,
                                        iconInBox = true,
                                        showChevron = true,
                                        onClick = { activeCategory = SettingsCategory.SUBTITLES }
                                    )
                                }
                            }

                            // Section 4: System & Maintenance
                            item {
                                M3SettingsGroupCard(title = "System & Maintenance") {
                                    MorphePreferenceRow(
                                        title = SettingsCategory.LAB.title,
                                        description = SettingsCategory.LAB.description,
                                        iconRes = SettingsCategory.LAB.iconRes,
                                        iconInBox = true,
                                        showChevron = true,
                                        onClick = { activeCategory = SettingsCategory.LAB }
                                    )
                                }
                            }

                            item {
                                Spacer(modifier = Modifier.height(32.dp))
                            }
                        }
                    }

                // CASE 3: SUB-PAGE VIEW
                else -> {
                    val category = nav.category
                    val sectionScrollState = rememberScrollState()
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .verticalScroll(sectionScrollState)
                            .padding(16.dp)
                    ) {
                            when {
                                nav.subpage == "FOLDER_DEFAULTS" -> {
                                    SettingsFolderDefaultsSubpage(
                                        folderViewIsList = folderViewIsList,
                                        folderColumnCount = folderColumnCount,
                                        folderSortMode = folderSortMode,
                                        folderSortAscending = folderSortAscending,
                                        folderGroupBy = folderGroupBy,
                                        onToggleFolderViewIsList = { isList ->
                                            folderViewIsList = isList
                                            scope.launch { store.saveFolderViewType(isList) }
                                        },
                                        onShowFolderViewModeDialog = { dialogState.showFolderViewModeDialog = true },
                                        onShowFolderColumnCountDialog = { dialogState.showFolderColumnCountDialog = true },
                                        onShowFolderSortDialog = { dialogState.showFolderSortDialog = true },
                                        onShowFolderGroupDialog = { dialogState.showFolderGroupDialog = true }
                                    )
                                }

                                nav.subpage == "VIDEO_DEFAULTS" -> {
                                    SettingsVideoDefaultsSubpage(
                                        videoViewIsList = videoViewIsList,
                                        videoColumnCount = videoColumnCount,
                                        videoSortMode = videoSortMode,
                                        videoSortAscending = videoSortAscending,
                                        videoGroupBy = videoGroupBy,
                                        onToggleVideoViewIsList = { isList ->
                                            videoViewIsList = isList
                                            scope.launch { store.saveGlobalVideoViewType(isList) }
                                        },
                                        onShowVideoViewModeDialog = { dialogState.showVideoViewModeDialog = true },
                                        onShowVideoColumnCountDialog = { dialogState.showVideoColumnCountDialog = true },
                                        onShowVideoSortDialog = { dialogState.showVideoSortDialog = true },
                                        onShowVideoGroupDialog = { dialogState.showVideoGroupDialog = true }
                                    )
                                }

                                nav.subpage == "LANDSCAPE_LAYOUTS" -> {
                                    SettingsLandscapeLayoutsSubpage(
                                        appSettings = appSettings,
                                        onShowResetCustomLayoutDialog = { dialogState.showResetCustomLayoutDialog = true },
                                        onOpenLayoutStudio = { showLayoutStudio = true },
                                        onShowPresetsDialog = { dialogState.showPresetsDialog = true },
                                        onShowTransferDialog = { dialogState.showTransferDialog = true }
                                    )
                                }

                                else -> when (category) {
                                    SettingsCategory.THEME -> {
                                        SettingsThemeSection(
                                            appSettings = appSettings,
                                            onUpdateSettings = { updateSettings(it) },
                                            onShowThemeDialog = { dialogState.showThemeDialog = true },
                                            onShowAccentColorDialog = { dialogState.showAccentColorDialog = true },
                                            onShowFolderColorDialog = { dialogState.showFolderColorSettingsDialog = true },
                                            onShowAppIconDialog = { dialogState.showAppIconDialog = true },
                                            onShowAnimationScaleDialog = { dialogState.showAnimationScaleDialog = true },
                                            onShowRefreshRateDialog = { dialogState.showRefreshRateDialog = true }
                                        )
                                    }

                                    SettingsCategory.LIBRARY -> {
                                        SettingsLibrarySection(
                                            appSettings = appSettings,
                                            folderViewIsList = folderViewIsList,
                                            folderColumnCount = folderColumnCount,
                                            videoViewIsList = videoViewIsList,
                                            videoColumnCount = videoColumnCount,
                                            thumbnailCacheSizeMb = thumbnailCacheSizeMb,
                                            onNavigateSubpage = { activeSubpage = it },
                                            onUpdateSettings = { updateSettings(it) },
                                            onAdaptiveThumbnailsToggled = { isEnabled ->
                                                updateSettings(appSettings.copy(vividThumbnails = isEnabled))
                                                scope.launch {
                                                    val thumbDir = File(context.cacheDir, "thumbnails")
                                                    if (thumbDir.exists()) thumbDir.deleteRecursively()
                                                    val thumbDirV3 = File(context.cacheDir, "thumbnails_v3")
                                                    if (thumbDirV3.exists()) thumbDirV3.deleteRecursively()
                                                    runCatching {
                                                        val netThumbCls = Class.forName("com.freedom.player.feature.networkstorage.thumbnail.NetworkThumbnailLoader")
                                                        val companion = netThumbCls.getField("Companion").get(null)
                                                        companion.javaClass.getMethod("clearCache", android.content.Context::class.java).invoke(companion, context)
                                                    }
                                                    thumbnailCacheSizeMb = 0.0
                                                }
                                            },
                                            onShowSearchBarStyleDialog = { dialogState.showSearchBarStyleDialog = true },
                                            onShowRefreshMethodDialog = { dialogState.showRefreshMethodDialog = true },
                                            onShowThumbnailPositionDialog = { dialogState.showThumbnailPositionDialog = true },
                                            onShowClearHistoryDialog = { dialogState.showClearHistoryDialog = true },
                                            onShowClearCacheDialog = { dialogState.showClearCacheDialog = true },
                                            onShowClearNetworkCacheDialog = { dialogState.showClearNetworkCacheDialog = true },
                                            onShowResetNetworkPrefsDialog = { dialogState.showResetNetworkPrefsDialog = true },
                                            onShowBottomNavConfigDialog = { dialogState.showBottomNavConfigDialog = true },
                                            onShowBadgeColorDialog = { dialogState.showBadgeColorSettingsDialog = true },
                                            onShowYoutubeQualityDialog = { dialogState.showYoutubeQualityDialog = true },
                                            onShowYoutubeCodecDialog = { dialogState.showYoutubeCodecDialog = true }
                                        )
                                    }

                                    SettingsCategory.PLAYER_UI -> {
                                        SettingsPlayerUISection(
                                            appSettings = appSettings,
                                            onUpdateSettings = { updateSettings(it) },
                                            onNavigateSubpage = { activeSubpage = it },
                                            onShowTimeoutDialog = { dialogState.showTimeoutDialog = true },
                                            onShowQuickActionsStyleDialog = { dialogState.showQuickActionsStyleDialog = true },
                                            onShowChaptersLayoutDialog = { dialogState.showChaptersLayoutDialog = true },
                                            onShowAspectModeDialog = { dialogState.showAspectModeDialog = true },
                                            onShowVideoAdjustDialog = { dialogState.showVideoAdjustDialog = true },
                                            onShowResumePlaybackDialog = { dialogState.showResumePlaybackDialog = true }
                                        )
                                    }

                                    SettingsCategory.SEEKBAR -> {
                                        SettingsSeekbarSection(
                                            appSettings = appSettings,
                                            onUpdateSettings = { updateSettings(it) },
                                            onShowProgressStyleDialog = { dialogState.showProgressStyleDialog = true },
                                            onShowProgressThicknessDialog = { dialogState.showProgressThicknessDialog = true },
                                            onShowProgressColorDialog = { dialogState.showProgressColorDialog = true },
                                            onShowProgressPinDialog = { dialogState.showProgressPinDialog = true },
                                            onShowScrubbingEngineDialog = { dialogState.showScrubbingEngineDialog = true },
                                            onShowMpvSeekPrecisionDialog = { dialogState.showMpvSeekPrecisionDialog = true },
                                            onShowFilmstripStyleDialog = { dialogState.showFilmstripStyleDialog = true }
                                        )
                                    }

                                    SettingsCategory.GESTURES -> {
                                        SettingsGesturesSection(
                                            appSettings = appSettings,
                                            onUpdateSettings = { updateSettings(it) },
                                            onShowSwipeStyleDialog = { dialogState.showSwipeStyleDialog = true },
                                            onShowVolumeColorDialog = { dialogState.showVolumeColorDialog = true },
                                            onShowBrightnessColorDialog = { dialogState.showBrightnessColorDialog = true },
                                            onShowDoubleTapSeekDialog = { dialogState.showDoubleTapSeekDialog = true },
                                            onShowPressHoldSpeedDialog = { dialogState.showPressHoldSpeedDialog = true }
                                        )
                                    }

                                    SettingsCategory.AUDIO_ENGINE -> {
                                        SettingsAudioSection(
                                            appSettings = appSettings,
                                            onUpdateSettings = { updateSettings(it) },
                                            onShowEqualizerPresetDialog = { dialogState.showEqualizerPresetDialog = true },
                                            onShow10BandEqDialog = { dialogState.show10BandEqDialog = true },
                                            onShowAudioLanguageDialog = { dialogState.showAudioLanguageDialog = true },
                                            onShowSpeedDialog = { dialogState.showSpeedDialog = true },
                                            onShowLoopModeDialog = { dialogState.showLoopModeDialog = true }
                                        )
                                    }

                                    SettingsCategory.NOTIFICATION -> {
                                        SettingsNotificationSection(
                                            appSettings = appSettings,
                                            onUpdateSettings = { updateSettings(it) }
                                        )
                                    }

                                    SettingsCategory.SUBTITLES -> {
                                        SettingsSubtitlesSection(
                                            appSettings = appSettings,
                                            onUpdateSettings = { updateSettings(it) },
                                            onShowSubFontSizeDialog = { dialogState.showSubFontSizeDialog = true },
                                            onShowSubColorDialog = { dialogState.showSubColorDialog = true },
                                            onShowSubBackgroundOpacityDialog = { dialogState.showSubBackgroundOpacityDialog = true },
                                            onShowSubPositionDialog = { dialogState.showSubPositionDialog = true },
                                            onShowSubMarginDialog = { dialogState.showSubMarginDialog = true },
                                            onShowSubAssOverrideDialog = { dialogState.showSubAssOverrideDialog = true },
                                            onShowSubLanguageDialog = { dialogState.showSubLanguageDialog = true },
                                            onShowSubEncodingDialog = { dialogState.showSubEncodingDialog = true },
                                            onShowSubProviderDialog = { dialogState.showSubProviderDialog = true }
                                        )
                                    }

                                    SettingsCategory.LAB -> {
                                        SettingsLabSection(
                                            appSettings = appSettings,
                                            onUpdateSettings = { updateSettings(it) },
                                            onShowHwdecDialog = { dialogState.showHwdecDialog = true },
                                            onShowHdrModeDialog = { dialogState.showHdrModeDialog = true },
                                            onShowBackupDialog = { dialogState.showBackupDialog = true },
                                            onShowResetSettingsDialog = { dialogState.showResetSettingsDialog = true },
                                            onShowClearSubCacheDialog = { dialogState.showClearSubCacheDialog = true },
                                            onShowLogLevelDialog = { dialogState.showLogLevelDialog = true },
                                            onShowReceiverHub = { dialogState.showFCastReceiverDialog = true },
                                            onShowDeviceNameDialog = { dialogState.showFCastDeviceNameDialog = true },
                                            onReplayOnboardingTour = onReplayOnboardingTour
                                        )
                                    }
                                }
                            }

                            Spacer(modifier = Modifier.height(40.dp))
                        }
                    }
                }
            }
        }
    }

    // Centralized Settings Dialogs Host
    SettingsDialogHost(
        dialogState = dialogState,
        appSettings = appSettings,
        onUpdateSettings = { updateSettings(it) },
        store = store,
        scope = scope,
        folderViewIsList = folderViewIsList,
        onUpdateFolderViewIsList = { folderViewIsList = it },
        folderColumnCount = folderColumnCount,
        onUpdateFolderColumnCount = { folderColumnCount = it },
        folderSortMode = folderSortMode,
        folderSortAscending = folderSortAscending,
        onUpdateFolderSort = { mode, asc ->
            folderSortMode = mode
            folderSortAscending = asc
        },
        folderGroupBy = folderGroupBy,
        onUpdateFolderGroupBy = { folderGroupBy = it },
        videoViewIsList = videoViewIsList,
        onUpdateVideoViewIsList = { videoViewIsList = it },
        videoColumnCount = videoColumnCount,
        onUpdateVideoColumnCount = { videoColumnCount = it },
        videoSortMode = videoSortMode,
        videoSortAscending = videoSortAscending,
        onUpdateVideoSort = { mode, asc ->
            videoSortMode = mode
            videoSortAscending = asc
        },
        videoGroupBy = videoGroupBy,
        onUpdateVideoGroupBy = { videoGroupBy = it }
    )
    }
}

