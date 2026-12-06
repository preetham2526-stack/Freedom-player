package com.freedom.player.feature.player

import com.freedom.player.core.ui.components.touchTarget
import com.freedom.player.core.ui.FreedomPalette

import android.content.res.Configuration
import android.widget.Toast
import com.freedom.player.core.data.MediaLibraryStore
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicText
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.compose.ui.window.Popup
import androidx.compose.ui.window.PopupProperties
import com.freedom.player.core.network.NetworkPrivacyGate
import com.freedom.player.core.ui.LocalFreedomColors
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch


/**
 * Get Subtitles Online Modal Dialog with:
 * - Provider Dropdown (OpenSubtitles.org [API], OpenSubtitles.com, SubDL, YTS, Google)
 * - Result row with "Use" and 3-dot menu ("Download only", "Use & Apply")
 * - Second-click crash fix with job cancellation and safe immutable results
 * - Responsive bounded sizing that strictly never overflows the video screen
 */
@Composable
internal fun OnlineSubtitleSearchDialog(
    initialQuery: String,
    onDismiss: () -> Unit,
    onApplySubtitle: (OnlineSubtitle) -> Unit,
    onDownloadSubtitle: (OnlineSubtitle) -> Unit
) {
    val colors = LocalFreedomColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val configuration = LocalConfiguration.current
    val isLandscape = configuration.orientation == Configuration.ORIENTATION_LANDSCAPE
    val screenHeight = configuration.screenHeightDp.dp
    val screenWidth = configuration.screenWidthDp.dp

    val appSettings = remember {
        MediaLibraryStore.cachedAppSettings
            ?: MediaLibraryStore(context).getInitialAppSettings()
    }
    val store = remember { MediaLibraryStore(context) }
    val defaultProvider = remember(appSettings.subtitleDefaultProvider) {
        WebSubtitleProvider.values().firstOrNull {
            it.displayName.equals(appSettings.subtitleDefaultProvider, ignoreCase = true) ||
            it.name.equals(appSettings.subtitleDefaultProvider, ignoreCase = true)
        } ?: WebSubtitleProvider.OPENSUBTITLES_ORG
    }
    var searchQuery by remember { mutableStateOf(initialQuery) }
    var selectedProvider by remember { mutableStateOf(defaultProvider) }
    var providerDropdownOpen by remember { mutableStateOf(false) }

    var isSearching by remember { mutableStateOf(false) }
    var searchJob by remember { mutableStateOf<Job?>(null) }
    var searchResults by remember { mutableStateOf<List<OnlineSubtitle>?>(null) }
    var searchMessage by remember { mutableStateOf<String?>(null) }
    var isDownloadingItem by remember { mutableStateOf<OnlineSubtitle?>(null) }

    // Strict boundary constraints: guaranteed never to flow out of video screen
    val dialogMaxWidth = if (isLandscape) 490.dp else (screenWidth * 0.94f)
    val dialogMaxHeight = if (isLandscape) (screenHeight * 0.88f).coerceAtMost(285.dp) else (screenHeight * 0.82f).coerceAtMost(490.dp)

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = dialogMaxWidth)
                .fillMaxWidth(if (isLandscape) 0.80f else 0.94f)
                .heightIn(max = dialogMaxHeight)
                .clip(RoundedCornerShape(28.dp))
                .background(colors.surfaceContainerHigh)
                .border(1.dp, colors.outlineVariant, RoundedCornerShape(28.dp))
                .padding(horizontal = 20.dp, vertical = 18.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Header with Title & Provider Dropdown
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicText(
                    "Get subtitles online",
                    style = TextStyle(color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.Bold)
                )

                // Provider Dropdown Pill
                Box {
                    Row(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(Color.White.copy(alpha = 0.10f))
                            .border(1.dp, colors.accent.copy(alpha = 0.5f), RoundedCornerShape(8.dp))
                            .clickable { providerDropdownOpen = true }
                            .padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        BasicText(
                            selectedProvider.displayName,
                            style = TextStyle(color = colors.accent, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                        )
                        BasicText(
                            "▼",
                            style = TextStyle(color = Color.White.copy(alpha = 0.7f), fontSize = 9.sp)
                        )
                    }

                    if (providerDropdownOpen) {
                        Popup(
                            alignment = Alignment.TopEnd,
                            offset = IntOffset(0, 32),
                            onDismissRequest = { providerDropdownOpen = false },
                            properties = PopupProperties(focusable = true)
                        ) {
                            Column(
                                modifier = Modifier
                                    .width(190.dp)
                                    .clip(RoundedCornerShape(10.dp))
                                    .background(Color(0xFF222630))
                                    .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(10.dp))
                                    .padding(vertical = 4.dp)
                            ) {
                                WebSubtitleProvider.values().forEach { provider ->
                                    val isSelected = provider == selectedProvider
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .background(if (isSelected) colors.accent.copy(alpha = 0.15f) else Color.Transparent)
                                            .clickable {
                                                selectedProvider = provider
                                                providerDropdownOpen = false
                                                searchResults = null
                                                searchMessage = null
                                                scope.launch { store.saveSubtitleSettings(defaultProvider = provider.displayName) }
                                            }
                                            .padding(horizontal = 12.dp, vertical = 8.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween
                                    ) {
                                        BasicText(
                                            provider.displayName,
                                            style = TextStyle(
                                                color = if (isSelected) colors.accent else Color.White,
                                                fontSize = 12.sp,
                                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                            )
                                        )
                                        if (isSelected) {
                                            BasicText("✓", style = TextStyle(color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Description / mode indicator
            BasicText(
                when (selectedProvider) {
                    WebSubtitleProvider.OPENSUBTITLES_ORG ->
                        "Search for subtitles directly in-app from opensubtitles.org."
                    WebSubtitleProvider.YOUTUBE_SUBS ->
                        "Search & fetch official/auto captions directly from YouTube in-app."
                    else ->
                        "Clicking Search opens ${selectedProvider.displayName} in your browser to download subtitles."
                },
                style = TextStyle(color = Color.White.copy(alpha = 0.65f), fontSize = 11.5.sp)
            )

            // Query Input Field with Clear 'X'
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.Black.copy(alpha = 0.45f))
                    .border(1.dp, colors.accent.copy(alpha = 0.7f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 10.dp, vertical = 7.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                BasicTextField(
                    value = searchQuery,
                    onValueChange = { searchQuery = it },
                    singleLine = true,
                    cursorBrush = SolidColor(Color.White),
                    textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
                    modifier = Modifier.weight(1f)
                )
                if (searchQuery.isNotBlank()) {
                    Box(
                        modifier = Modifier
                            .touchTarget()
                            .size(20.dp)
                            .clip(CircleShape)
                            .clickable { searchQuery = "" },
                        contentAlignment = Alignment.Center
                    ) {
                        BasicText("✕", style = TextStyle(color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp))
                    }
                }
            }

            // Results Container
            val results = searchResults
            if (isSearching) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 12.dp),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    SubtitleSpinner(color = colors.accent)
                    Spacer(Modifier.width(8.dp))
                    BasicText("Searching OpenSubtitles…", style = TextStyle(color = Color.Gray, fontSize = 12.sp))
                }
            } else if (!results.isNullOrEmpty()) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .heightIn(max = if (isLandscape) 105.dp else 165.dp)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    results.forEach { item ->
                        var itemMenuOpen by remember { mutableStateOf(false) }
                        val isDownloading = isDownloadingItem == item

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(6.dp))
                                .background(Color.White.copy(alpha = 0.07f))
                                .padding(horizontal = 8.dp, vertical = 5.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f).padding(end = 6.dp)) {
                                BasicText(
                                    item.fileName,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    style = TextStyle(color = Color.White, fontSize = 11.5.sp, fontWeight = FontWeight.Medium)
                                )
                                BasicText(
                                    "${item.language} • ${item.downloads} dl • ${item.format.uppercase()}",
                                    style = TextStyle(color = colors.accent, fontSize = 10.sp)
                                )
                            }

                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                // "Use" direct action button
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(4.dp))
                                        .background(colors.accent)
                                        .clickable(enabled = !isDownloading) {
                                            isDownloadingItem = item
                                            onApplySubtitle(item)
                                        }
                                        .padding(horizontal = 8.dp, vertical = 3.dp)
                                ) {
                                    BasicText(
                                        if (isDownloading) "…" else "Use",
                                        style = TextStyle(color = Color.Black, fontSize = 10.5.sp, fontWeight = FontWeight.Bold)
                                    )
                                }

                                // 3-dotted menu
                                Box {
                                    Box(
                                        modifier = Modifier
                                            .touchTarget()
                                            .size(24.dp)
                                            .clip(CircleShape)
                                            .background(Color.White.copy(alpha = 0.12f))
                                            .clickable { itemMenuOpen = true },
                                        contentAlignment = Alignment.Center
                                    ) {
                                        BasicText("⋮", style = TextStyle(color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold))
                                    }

                                    if (itemMenuOpen) {
                                        Popup(
                                            alignment = Alignment.TopEnd,
                                            offset = IntOffset(0, 28),
                                            onDismissRequest = { itemMenuOpen = false },
                                            properties = PopupProperties(focusable = true)
                                        ) {
                                            Column(
                                                modifier = Modifier
                                                    .width(170.dp)
                                                    .clip(RoundedCornerShape(8.dp))
                                                    .background(Color(0xFF222630))
                                                    .border(1.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(8.dp))
                                                    .padding(vertical = 4.dp)
                                            ) {
                                                // 1. Use (Apply directly)
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable {
                                                            itemMenuOpen = false
                                                            isDownloadingItem = item
                                                            onApplySubtitle(item)
                                                        }
                                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    BasicText("▶", style = TextStyle(color = colors.accent, fontSize = 11.sp))
                                                    BasicText("Use & Apply", style = TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium))
                                                }

                                                Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.08f)))

                                                // 2. Download only
                                                Row(
                                                    modifier = Modifier
                                                        .fillMaxWidth()
                                                        .clickable {
                                                            itemMenuOpen = false
                                                            onDownloadSubtitle(item)
                                                        }
                                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                                    verticalAlignment = Alignment.CenterVertically,
                                                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                                                ) {
                                                    BasicText("⬇", style = TextStyle(color = colors.accent, fontSize = 12.sp))
                                                    BasicText("Download only", style = TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium))
                                                }
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            } else if (searchMessage != null) {
                Column(modifier = Modifier.padding(vertical = 4.dp)) {
                    BasicText(searchMessage!!, style = TextStyle(color = Color(0xFFFFB74D), fontSize = 11.5.sp))
                    Spacer(Modifier.height(6.dp))
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        WebSearchLink("SubDL", colors.accent) {
                            openWebSubtitleSearch(context, searchQuery, WebSubtitleProvider.SUBDL)
                        }
                        WebSearchLink("YTS Subs", colors.accent) {
                            openWebSubtitleSearch(context, searchQuery, WebSubtitleProvider.YTS_SUBS)
                        }
                        WebSearchLink("Google .srt", colors.accent) {
                            openWebSubtitleSearch(context, searchQuery, WebSubtitleProvider.GOOGLE_SRT)
                        }
                    }
                }
            }

            // Action Buttons: CANCEL / SEARCH
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .touchTarget()
                        .clickable { onDismiss() }
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    BasicText("CANCEL", style = TextStyle(color = Color.White.copy(alpha = 0.7f), fontSize = 12.sp, fontWeight = FontWeight.SemiBold))
                }
                Spacer(Modifier.width(8.dp))
                Box(
                    modifier = Modifier
                        .touchTarget()
                        .clip(RoundedCornerShape(6.dp))
                        .background(colors.accent)
                        .clickable(enabled = !isSearching && searchQuery.isNotBlank()) {
                            if (!NetworkPrivacyGate.isAllowed() || appSettings.privacyMode) {
                                searchMessage = "Privacy Mode is active: external network search is blocked."
                                Toast.makeText(context, "Privacy Mode is active: external network search is blocked.", Toast.LENGTH_SHORT).show()
                                return@clickable
                            }
                            if (!selectedProvider.isApiSearch) {
                                openWebSubtitleSearch(context, searchQuery, selectedProvider)
                            } else {
                                searchJob?.cancel()
                                isSearching = true
                                searchMessage = null
                                searchResults = null
                                searchJob = scope.launch {
                                    try {
                                        val outcome = if (selectedProvider == WebSubtitleProvider.YOUTUBE_SUBS) {
                                            searchYouTubeCaptionsWithStatus(searchQuery, appSettings.defaultSubtitleLanguage)
                                        } else {
                                            searchOnlineSubtitlesWithStatus(searchQuery, appSettings.defaultSubtitleLanguage)
                                        }
                                        isSearching = false
                                        when (outcome) {
                                            is SubtitleSearchOutcome.Success -> {
                                                searchResults = outcome.items
                                                if (outcome.items.isEmpty()) {
                                                    searchMessage = "No direct subtitles found on ${selectedProvider.displayName}. Try free web links:"
                                                }
                                            }
                                            is SubtitleSearchOutcome.Error -> {
                                                searchResults = emptyList()
                                                searchMessage = outcome.message
                                            }
                                        }
                                    } catch (e: Exception) {
                                        if (e is CancellationException) throw e
                                        isSearching = false
                                        searchMessage = "Search error: ${e.localizedMessage ?: "Unknown error"}"
                                    }
                                }
                            }
                        }
                        .padding(horizontal = 16.dp, vertical = 7.dp)
                ) {
                    BasicText(
                        if (selectedProvider.isApiSearch) "SEARCH" else "OPEN WEB ↗",
                        style = TextStyle(color = Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Bold)
                    )
                }
            }
        }
    }
}


// -------------------------------------------------------------------------------------------------
// IN-PANEL ONLINE SUBTITLES PAGE (UNIFIED SLIDING SUITE)
// -------------------------------------------------------------------------------------------------
@Composable
fun OnlineSubtitlesMenuPage(
    state: PlayerState,
    onDismiss: () -> Unit
) {
    val colors = LocalFreedomColors.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val appSettings = remember {
        MediaLibraryStore.cachedAppSettings
            ?: MediaLibraryStore(context).getInitialAppSettings()
    }
    val store = remember { MediaLibraryStore(context) }
    val defaultProvider = remember(appSettings.subtitleDefaultProvider) {
        WebSubtitleProvider.values().firstOrNull {
            it.displayName.equals(appSettings.subtitleDefaultProvider, ignoreCase = true) ||
            it.name.equals(appSettings.subtitleDefaultProvider, ignoreCase = true)
        } ?: WebSubtitleProvider.OPENSUBTITLES_ORG
    }
    var searchQuery by remember { mutableStateOf(sanitizeVideoTitle(state.videoTitle)) }
    var selectedProvider by remember { mutableStateOf(defaultProvider) }
    var providerDropdownOpen by remember { mutableStateOf(false) }

    var isSearching by remember { mutableStateOf(false) }
    var searchJob by remember { mutableStateOf<Job?>(null) }
    var searchResults by remember { mutableStateOf<List<OnlineSubtitle>?>(null) }
    var searchMessage by remember { mutableStateOf<String?>(null) }
    var isDownloadingItem by remember { mutableStateOf<OnlineSubtitle?>(null) }

    fun performSearch() {
        val q = searchQuery.trim()
        if (q.isBlank()) return

        if (!NetworkPrivacyGate.isAllowed() || appSettings.privacyMode) {
            searchMessage = "Privacy Mode is active: external network search is blocked."
            Toast.makeText(context, "Privacy Mode is active: external network search is blocked.", Toast.LENGTH_SHORT).show()
            return
        }

        if (!selectedProvider.isApiSearch) {
            openWebSubtitleSearch(context, q, selectedProvider)
            return
        }

        searchJob?.cancel()
        searchJob = scope.launch {
            isSearching = true
            searchMessage = null
            searchResults = null
            val outcome = if (selectedProvider == WebSubtitleProvider.YOUTUBE_SUBS) {
                searchYouTubeCaptionsWithStatus(q, appSettings.defaultSubtitleLanguage)
            } else {
                searchOnlineSubtitlesWithStatus(q, appSettings.defaultSubtitleLanguage)
            }
            isSearching = false
            when (outcome) {
                is SubtitleSearchOutcome.Success -> {
                    searchResults = outcome.items
                    if (outcome.items.isEmpty()) {
                        searchMessage = "No matching subtitles found on ${selectedProvider.displayName}."
                    }
                }
                is SubtitleSearchOutcome.Error -> {
                    searchResults = emptyList()
                    searchMessage = outcome.message
                }
            }
        }
    }

    LaunchedEffect(Unit) {
        if (searchResults == null && searchQuery.isNotBlank()) {
            performSearch()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 4.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        // Search text field + buttons
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(10.dp))
                .background(Color.White.copy(alpha = 0.08f))
                .border(1.dp, Color.White.copy(alpha = 0.15f), RoundedCornerShape(10.dp))
                .padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            BasicTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                modifier = Modifier.weight(1f),
                textStyle = TextStyle(color = Color.White, fontSize = 13.sp),
                singleLine = true,
                keyboardOptions = KeyboardOptions(imeAction = ImeAction.Search),
                keyboardActions = KeyboardActions(onSearch = { performSearch() }),
                cursorBrush = SolidColor(colors.accent)
            )

            if (searchQuery.isNotBlank()) {
                Box(
                    modifier = Modifier
                        .padding(horizontal = 4.dp)
                        .touchTarget()
                        .size(20.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.15f))
                        .clickable { searchQuery = "" },
                    contentAlignment = Alignment.Center
                ) {
                    BasicText("✕", style = TextStyle(color = Color.White, fontSize = 10.sp, fontWeight = FontWeight.Bold))
                }
            }

            Spacer(Modifier.width(4.dp))

            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(6.dp))
                    .background(colors.accent)
                    .clickable { performSearch() }
                    .padding(horizontal = 10.dp, vertical = 6.dp),
                contentAlignment = Alignment.Center
            ) {
                BasicText("Search", style = TextStyle(color = Color.Black, fontSize = 12.sp, fontWeight = FontWeight.Bold))
            }
        }

        // Provider Selector and [ 🌐 Open in Browser ] Row
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Provider Dropdown
            Box {
                Row(
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White.copy(alpha = 0.08f))
                        .border(1.dp, colors.accent.copy(alpha = 0.4f), RoundedCornerShape(8.dp))
                        .clickable { providerDropdownOpen = true }
                        .padding(horizontal = 8.dp, vertical = 5.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    BasicText(
                        selectedProvider.displayName,
                        style = TextStyle(color = colors.accent, fontSize = 11.5.sp, fontWeight = FontWeight.SemiBold)
                    )
                    BasicText("▼", style = TextStyle(color = Color.White.copy(alpha = 0.6f), fontSize = 9.sp))
                }

                if (providerDropdownOpen) {
                    Popup(
                        alignment = Alignment.TopStart,
                        offset = IntOffset(0, 32),
                        onDismissRequest = { providerDropdownOpen = false },
                        properties = PopupProperties(focusable = true)
                    ) {
                        Column(
                            modifier = Modifier
                                .width(200.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF1C202A))
                                .border(1.dp, Color.White.copy(alpha = 0.2f), RoundedCornerShape(10.dp))
                                .padding(vertical = 4.dp)
                        ) {
                            WebSubtitleProvider.values().forEach { provider ->
                                val isSelected = provider == selectedProvider
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .background(if (isSelected) colors.accent.copy(alpha = 0.15f) else Color.Transparent)
                                        .clickable {
                                            selectedProvider = provider
                                            providerDropdownOpen = false
                                            scope.launch { store.saveSubtitleSettings(defaultProvider = provider.displayName) }
                                            if (provider.isApiSearch) {
                                                performSearch()
                                            }
                                        }
                                        .padding(horizontal = 12.dp, vertical = 8.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    BasicText(
                                        provider.displayName,
                                        style = TextStyle(
                                            color = if (isSelected) colors.accent else Color.White,
                                            fontSize = 12.sp,
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal
                                        )
                                    )
                                    if (isSelected) {
                                        BasicText("✓", style = TextStyle(color = colors.accent, fontSize = 12.sp, fontWeight = FontWeight.Bold))
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // Web fallback button
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(Color.White.copy(alpha = 0.08f))
                    .border(1.dp, Color.White.copy(alpha = 0.12f), RoundedCornerShape(8.dp))
                    .clickable { openWebSubtitleSearch(context, searchQuery, selectedProvider) }
                    .padding(horizontal = 8.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                BasicText("🌐 Open in Web ↗", style = TextStyle(color = Color.White.copy(alpha = 0.85f), fontSize = 11.5.sp))
            }
        }

        // Status or Results
        if (isSearching) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(vertical = 24.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                SubtitleSpinner(color = colors.accent, size = 20.dp)
                Spacer(Modifier.width(10.dp))
                BasicText("Searching OpenSubtitles…", style = TextStyle(color = Color.White.copy(alpha = 0.7f), fontSize = 12.5.sp))
            }
        } else if (!searchResults.isNullOrEmpty()) {
            val results = searchResults!!
            BasicText(
                "${results.size} subtitles found",
                style = TextStyle(color = Color.White.copy(alpha = 0.6f), fontSize = 11.sp, fontWeight = FontWeight.Medium)
            )

            results.forEach { item ->
                var itemMenuOpen by remember { mutableStateOf(false) }
                val isDownloading = isDownloadingItem == item

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White.copy(alpha = 0.07f))
                        .padding(horizontal = 10.dp, vertical = 8.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                        BasicText(
                            item.fileName,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis,
                            style = TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium)
                        )
                        Spacer(Modifier.height(2.dp))
                        BasicText(
                            "${item.language} • ${item.downloads} dl • ${item.format.uppercase()}",
                            style = TextStyle(color = colors.accent, fontSize = 10.5.sp)
                        )
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        // "Use" direct action button
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(6.dp))
                                .background(colors.accent)
                                .clickable(enabled = !isDownloading) {
                                    isDownloadingItem = item
                                    scope.launch {
                                        val success = downloadAndApplySubtitle(context, item, state)
                                        isDownloadingItem = null
                                        if (success) {
                                            state.showToast("Subtitle loaded: ${item.language}")
                                            onDismiss()
                                        } else {
                                            state.showToast("Failed to load subtitle")
                                        }
                                    }
                                }
                                .padding(horizontal = 10.dp, vertical = 5.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            BasicText(
                                if (isDownloading) "…" else "Use",
                                style = TextStyle(color = Color.Black, fontSize = 11.sp, fontWeight = FontWeight.Bold)
                            )
                        }

                        // 3-dotted menu
                        Box {
                            Box(
                                modifier = Modifier
                                    .touchTarget()
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(Color.White.copy(alpha = 0.12f))
                                    .clickable { itemMenuOpen = true },
                                contentAlignment = Alignment.Center
                            ) {
                                BasicText("⋮", style = TextStyle(color = Color.White, fontSize = 14.sp, fontWeight = FontWeight.Bold))
                            }

                            if (itemMenuOpen) {
                                Popup(
                                    alignment = Alignment.TopEnd,
                                    offset = IntOffset(0, 32),
                                    onDismissRequest = { itemMenuOpen = false },
                                    properties = PopupProperties(focusable = true)
                                ) {
                                    Column(
                                        modifier = Modifier
                                            .width(180.dp)
                                            .clip(RoundedCornerShape(8.dp))
                                            .background(Color(0xFF222630))
                                            .border(1.dp, Color.White.copy(alpha = 0.20f), RoundedCornerShape(8.dp))
                                            .padding(vertical = 4.dp)
                                    ) {
                                        // 1. Use (Apply directly)
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    itemMenuOpen = false
                                                    isDownloadingItem = item
                                                    scope.launch {
                                                        val success = downloadAndApplySubtitle(context, item, state)
                                                        isDownloadingItem = null
                                                        if (success) {
                                                            state.showToast("Subtitle loaded: ${item.language}")
                                                            onDismiss()
                                                        } else {
                                                            state.showToast("Failed to load subtitle")
                                                        }
                                                    }
                                                }
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            BasicText("▶", style = TextStyle(color = colors.accent, fontSize = 11.sp))
                                            BasicText("Use & Apply", style = TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium))
                                        }

                                        Box(modifier = Modifier.fillMaxWidth().height(1.dp).background(Color.White.copy(alpha = 0.08f)))

                                        // 2. Download only
                                        Row(
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    itemMenuOpen = false
                                                    scope.launch {
                                                        val success = downloadSubtitleOnly(context, item, state)
                                                        if (success) {
                                                            state.showToast("Saved to Downloads/FreedomSubtitles")
                                                        } else {
                                                            state.showToast("Failed to save subtitle file")
                                                        }
                                                    }
                                                }
                                                .padding(horizontal = 12.dp, vertical = 8.dp),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                                        ) {
                                            BasicText("⬇", style = TextStyle(color = colors.accent, fontSize = 12.sp))
                                            BasicText("Download only", style = TextStyle(color = Color.White, fontSize = 12.sp, fontWeight = FontWeight.Medium))
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }
        } else if (searchMessage != null) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                BasicText(searchMessage!!, style = TextStyle(color = Color(0xFFFFB74D), fontSize = 12.sp, textAlign = TextAlign.Center))
                BasicText("Try opening in web providers:", style = TextStyle(color = Color.White.copy(alpha = 0.5f), fontSize = 11.sp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    WebSearchLink("SubDL", colors.accent) { openWebSubtitleSearch(context, searchQuery, WebSubtitleProvider.SUBDL) }
                    WebSearchLink("YouTube", FreedomPalette.DangerRed) { openWebSubtitleSearch(context, searchQuery, WebSubtitleProvider.YOUTUBE_SUBS) }
                    WebSearchLink("Google", FreedomPalette.SuccessGreen) { openWebSubtitleSearch(context, searchQuery, WebSubtitleProvider.GOOGLE_SRT) }
                }
            }
        }
    }
}

