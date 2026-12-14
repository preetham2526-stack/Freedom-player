package com.freedom.player.core.data

import android.content.Context
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.floatPreferencesKey
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import android.util.Log
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json

private val Context.dataStore by preferencesDataStore(name = "freedom_player_library")

@Serializable
data class FolderSortPref(
    val sortMode: String,
    val sortAscending: Boolean
)

@Serializable
data class FolderGroupPref(
    val groupBy: String,
    val ascending: Boolean
)

@Serializable
data class WatchState(
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val isFinished: Boolean = false,
    val lastPlayedAtMs: Long = 0L,
    // Scoped per-video, matching filemanager.html's real (tested) behavior of a
    // per-video "use as default" toggle rather than one global setting.
    val resumePreference: ResumePreference = ResumePreference.ALWAYS_ASK,
    val lastSubtitlePath: String? = null
)

@Serializable
data class Bookmark(
    val id: String,
    val positionMs: Long,
    val note: String = "",
    val createdAtMs: Long
)

@Serializable
data class CustomChapter(
    val id: String,
    val timeMs: Long,
    val title: String = "",
    val createdAtMs: Long
)

@Serializable
data class LastPlayed(
    val mediaPath: String,
    val title: String
)

enum class ResumePreference { ALWAYS_ASK, ALWAYS_RESUME, ALWAYS_START_OVER }

@Serializable
data class LandscapeCenterLayoutConfig(
    val showTitle: Boolean = true,
    val showLock: Boolean = true,
    val showDropdownMenu: Boolean = true,
    val showCast: Boolean = true,
    val showSubtitles: Boolean = true,
    val showDecoder: Boolean = true,
    val showBookmark: Boolean = true,
    val showThreeDots: Boolean = true,
    val showQuickBubbles: Boolean = true,
    val showPrevNext: Boolean = true,
    val showPlayPause: Boolean = true,
    val showPills: Boolean = true,
    val showAspectRatio: Boolean = true,
    val showProgressBar: Boolean = true,
    val showTimeStamps: Boolean = true,
    val headerButtonStyle: String = "glass"
)

@Serializable
data class LandscapeBottomLayoutConfig(
    val showTitle: Boolean = true,
    val showBackButton: Boolean = true,
    val showDropdownMenu: Boolean = true,
    val showCast: Boolean = true,
    val showSubtitles: Boolean = true,
    val showDecoder: Boolean = true,
    val showBookmark: Boolean = true,
    val showThreeDots: Boolean = true,
    val showQuickBubbles: Boolean = true,
    val showLock: Boolean = true,
    val showPrevNext: Boolean = true,
    val showPlayPause: Boolean = true,
    val showAspectRatio: Boolean = true,
    val showPills: Boolean = true,
    val showProgressBar: Boolean = true,
    val showTimeStamps: Boolean = true,
    val headerButtonStyle: String = "glass"
)

@Serializable
data class AppSettings(
    val appTheme: String = "dark",
    val customAccentColorHex: String = "",
    val customFolderColorHex: String = "",
    val customBadgeColorHex: String = "",
    val customVolumeColorHex: String = "",
    val customBrightnessColorHex: String = "",
    val searchBarStyle: String = "fossify",
    val animationScale: Float = 1.0f,
    val displayRefreshRateMode: String = "auto",
    val showFolderUnplayedBadge: Boolean = true,
    val showRecentTab: Boolean = false,
    val bottomNavTabsOrder: String = "local,network,recent,playlist,search,settings",
    val bottomNavTabsEnabled: String = "local,network,playlist,settings",
    val scrollFolderToLastPlayed: Boolean = false,
    val showHiddenFiles: Boolean = true,
    val newlyAddedTag: Boolean = true,
    val alreadyPlayedTag: Boolean = false,
    val thumbnailFramePosition: Float = 0.15f,
    val showStatusBarInPlayer: Boolean = true,
    val showNavBarInPlayer: Boolean = true,
    val transparentStatusBarInLandscape: Boolean = false,
    val transparentNavBarInLandscape: Boolean = false,
    val enableChaptersInSeekbar: Boolean = true,
    val enableSeekbarThumbnailPreview: Boolean = true,
    val enableSeekbarFilmstripGallery: Boolean = false,
    val filmstripStyle: String = "cards",
    val pressHold2x: Boolean = true,
    val pressHoldSpeed: Float = 2.0f,
    val tapToSeek: Boolean = true,
    val enableFineScrubbing: Boolean = true,
    val scrubbingEngine: String = "mpv",
    val mpvSeekPrecision: String = "fast",
    val hapticFeedback: Boolean = false,
    val hapticSeek: Boolean = false,
    val hapticSeekbar: Boolean = false,
    val hapticVolumeBrightness: Boolean = false,
    val hapticLock: Boolean = false,
    val autoPlayNext: Boolean = true,
    val resumePlaybackMode: String = SmartResume.MODE_ASK,
    val privacyMode: Boolean = true,
    val landscapeControlsInCenter: Boolean = true,
    val controlsTimeoutSeconds: Int = 3,
    val controlsAnimation: String = "fade",
    val progressBarStyle: String = "youtube",
    val progressBarThickness: String = "medium",
    val progressBarColor: String = "default",
    val progressBarPinStyle: String = "auto",
    val progressBarPinSize: String = "auto",
    val progressBarPinExcitedSize: String = "auto",
    val progressBarPinColor: String = "auto",
    val progressBarCapsuleHousing: String = "frosted_dark",
    val rememberBrightness: Boolean = true,
    val doubleTapSeekSeconds: Int = 5,
    val doubleTapSeekAnimation: Boolean = true,
    val doubleTapCenterPlayPause: Boolean = true,
    val refreshMethod: String = "BOTH",
    val swipeOverlayStyle: String = "vertical_default",
    val swipeOverlayContainerMode: String = "default", // "default" | "studio_pill" | "frameless"
    val enableSpeedSwipe: Boolean = false,
    val enableSeekSwipe: Boolean = true,
    val enableVolumeSwipe: Boolean = true,
    val enableBrightnessSwipe: Boolean = true,
    val appIcon: String = "gold",
    val backgroundPlayDefault: Boolean = false,
    val fcastReceiverEnabled: Boolean = false,
    val fcastReceiverBackground: Boolean = false,
    val fcastBroadcasterEnabled: Boolean = true,
    val fcastAutoServeSubtitles: Boolean = true,
    val fcastDeviceName: String = "",
    val notificationCleanTitle: Boolean = true,
    val notificationShowThumbnail: Boolean = true,
    val notificationCustomSlots: List<String> = listOf("REPEAT", "PREV_VIDEO", "PLAY_PAUSE", "NEXT_VIDEO", "CLOSE"),
    val defaultEqualizerPreset: String = "Flat",
    val defaultAudioEqGains: List<Int> = listOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0),
    val defaultAudioLanguage: String = "auto",
    val audioDrc: Boolean = false,
    val audioPitchCorrection: Boolean = true,
    val enableVolumeBoost: Boolean = false,
    val subtitlesEnabledByDefault: Boolean = true,
    val defaultSubtitleLanguage: String = "auto",
    val subtitleFontSize: Int = 40,
    val subtitleTextColor: String = "#FFFFFF",
    val subtitleBackgroundOpacity: Int = 32,
    val subtitleBoxStyle: String = "pill", // "classic" or "pill"
    val subtitlePillRadiusPercent: Int = 20, // 0..50% corner radius
    val subtitleBold: Boolean = false,
    val subtitleBorderEnabled: Boolean = true,
    val subtitleBorderSize: Int = 3,
    val subtitleShadowEnabled: Boolean = true,
    val subtitleAlignment: String = "center",
    val subtitleScale: Float = 1.0f,
    val subtitleFitToVideo: Boolean = true,
    val subtitleAssOverride: String = "force",
    val subtitleEncoding: String = "auto",
    val subtitlePosition: Int = 100,
    val subtitleMarginY: Int = 30,
    val liftSubtitlesAboveControls: Boolean = true,
    val subtitleLiftMode: String = "auto", // "auto" or "manual"
    val subtitleManualLiftAmount: Int = 60, // MPV virtual units added above baseline when controls visible in manual mode
    val subtitleDefaultProvider: String = "OpenSubtitles.org",
    val hardwareDecodingProfile: String = "mediacodec",
    val hdrMode: String = "auto", // "auto", "hdr", "sdr"
    val mpvLogLevel: String = "warn",
    val defaultPlaybackSpeed: Float = 1.0f,
    val defaultLoopMode: String = "OFF",
    val defaultAspectMode: String = "FIT",
    val defaultVideoFilterPreset: String = "off",
    val defaultVideoBrightness: Int = 0,
    val defaultVideoContrast: Int = 0,
    val defaultVideoSaturation: Int = 0,
    val defaultVideoGamma: Int = 0,
    val defaultVideoHue: Int = 0,
    val defaultVideoSharpen: Int = 0,
    val defaultVideoFilmGrain: Int = 0,
    val defaultVideoDenoise: String = "Off",
    val defaultVideoDeband: Boolean = false,
    val vividThumbnails: Boolean = true,
    val showStartupAnimation: Boolean = true,
    val quickActionsStyle: String = "bubbles",
    val chaptersPanelLayout: String = "squeeze",
    val landscapeCenterConfig: LandscapeCenterLayoutConfig = LandscapeCenterLayoutConfig(),
    val landscapeBottomConfig: LandscapeBottomLayoutConfig = LandscapeBottomLayoutConfig(),
    val isCustomModeActive: Boolean = true,
    val customLandscapeLayout: CustomGridLayout? = null,
    val customStudioLayout: StudioLayoutConfig? = null,
    val activePresetName: String? = StudioTemplates.DEFAULT_PRESET_NAME,
    val portraitSwipeDownAction: String = "collapse_state_1",
    val youtubeDefaultQualityHeight: Int = 1080, // 0 = Highest available, or 360/480/720/1080/1440/2160
    val youtubePreferredCodec: String = "auto", // "auto", "av1", "vp9", "h264"
    val savedStudioPresets: List<NamedStudioPreset> = emptyList()
)

/**
 * Local-only persistence for watch progress, bookmarks, resume preference and
 * "last played" — mirrors the appState fields filemanager.html already reads/writes
 * (position, isFinished, lastPlayedFolder/Video, resume default), but as real storage
 * instead of DOM state that resets on reload.
 */
class MediaLibraryStore(private val context: Context) {

    private val json = Json { ignoreUnknownKeys = true }
    private val fastPrefs by lazy {
        context.getSharedPreferences("freedom_fast_settings", Context.MODE_PRIVATE)
    }

    private val _appSettingsEvents = kotlinx.coroutines.flow.MutableSharedFlow<AppSettings>(extraBufferCapacity = 4)
    val appSettingsEvents: kotlinx.coroutines.flow.SharedFlow<AppSettings>
        get() = _appSettingsEvents

    companion object {
        @Volatile
        var cachedAppSettings: AppSettings? = null

        @Volatile
        private var instance: MediaLibraryStore? = null

        fun getInstance(context: Context): MediaLibraryStore {
            return instance ?: synchronized(this) {
                instance ?: MediaLibraryStore(context.applicationContext).also { instance = it }
            }
        }

        @Volatile
        private var cachedWatchStates: MutableMap<String, WatchState>? = null

        private val _watchStatesFlow = MutableStateFlow<Map<String, WatchState>>(emptyMap())
        val globalWatchStatesFlow: StateFlow<Map<String, WatchState>> = _watchStatesFlow.asStateFlow()

        private val _lastPlayedFlow = MutableStateFlow<LastPlayed?>(null)
        val globalLastPlayedFlow: StateFlow<LastPlayed?> = _lastPlayedFlow.asStateFlow()
    }

    init {
        // Zero synchronous JSON decoding during class initialization.
        // Prevents blocking MainActivity.onCreate when clearing active folder on startup.
    }

    /**
     * Synchronously returns cached settings or lazily parses the lean app_settings_json from fastPrefs.
     * Keeps cold start under 2ms by loading saved studio presets on-demand when Settings is opened.
     */
    fun getInitialAppSettings(): AppSettings {
        StudioTemplates.init(context)
        cachedAppSettings?.let { return it }
        val raw = fastPrefs.getString("app_settings_json", null)
        val base = if (!raw.isNullOrBlank()) {
            val parsed = runCatching { json.decodeFromString<AppSettings>(raw) }.getOrNull()
            if (parsed != null) {
                // If legacy blob contains savedStudioPresets, migrate them to dedicated storage and rewrite lean blob immediately
                var needRewrite = false
                var cleaned = parsed
                if (parsed.savedStudioPresets.isNotEmpty()) {
                    saveSavedStudioPresets(parsed.savedStudioPresets)
                    cleaned = cleaned.copy(savedStudioPresets = emptyList())
                    needRewrite = true
                }
                if (cleaned.appIcon == "bow") {
                    cleaned = cleaned.copy(appIcon = "gold")
                    needRewrite = true
                }
                if (!fastPrefs.getBoolean("migrated_swipe_down_collapse_state_1_v1", false)) {
                    cleaned = cleaned.copy(portraitSwipeDownAction = "collapse_state_1")
                    needRewrite = true
                    fastPrefs.edit().putBoolean("migrated_swipe_down_collapse_state_1_v1", true).apply()
                }
                if (needRewrite) {
                    runCatching {
                        val encoded = json.encodeToString(cleaned)
                        fastPrefs.edit().putString("app_settings_json", encoded).apply()
                    }
                }
                cleaned
            } else {
                AppSettings()
            }
        } else {
            val defaultPreset = StudioTemplates.clonePillYouTube(context)
            defaultPreset.applyTo(AppSettings()).copy(
                customStudioLayout = defaultPreset,
                activePresetName = StudioTemplates.DEFAULT_PRESET_NAME,
                isCustomModeActive = true
            )
        }
        cachedAppSettings = base
        return base
    }

    @Volatile
    private var hasHydratedSavedPresets: Boolean = false

    fun getSavedStudioPresets(): List<NamedStudioPreset> {
        hasHydratedSavedPresets = true
        val raw = fastPrefs.getString("saved_studio_presets_json", null)
        val existing = if (!raw.isNullOrBlank()) {
            runCatching { json.decodeFromString<List<NamedStudioPreset>>(raw) }.getOrDefault(emptyList())
        } else {
            val legacy = cachedAppSettings?.savedStudioPresets ?: emptyList()
            if (legacy.isNotEmpty()) {
                saveSavedStudioPresets(legacy)
            }
            legacy
        }
        if (!fastPrefs.getBoolean("seeded_extra_presets_v1", false)) {
            val seeds = StudioTemplates.loadExtraSeedPresets(context)
            if (seeds.isNotEmpty()) {
                val merged = existing.toMutableList()
                seeds.forEach { seed ->
                    if (merged.none { it.name.equals(seed.name, ignoreCase = true) }) {
                        merged.add(seed)
                    }
                }
                saveSavedStudioPresets(merged)
                fastPrefs.edit().putBoolean("seeded_extra_presets_v1", true).apply()
                return merged
            }
        }
        return existing
    }

    fun saveSavedStudioPresets(presets: List<NamedStudioPreset>) {
        hasHydratedSavedPresets = true
        val encoded = runCatching { json.encodeToString(presets) }.getOrNull() ?: return
        fastPrefs.edit().putString("saved_studio_presets_json", encoded).apply()
    }

    private object Keys {
        val WATCH_STATES = stringPreferencesKey("watch_states")
        val BOOKMARKS = stringPreferencesKey("bookmarks")
        val LAST_PLAYED = stringPreferencesKey("last_played")
        val QUICK_SETTINGS = stringPreferencesKey("quick_settings")
        val PLAYER_BRIGHTNESS = floatPreferencesKey("player_brightness")
        val APP_SETTINGS = stringPreferencesKey("app_settings")
        val FAVORITE_FOLDERS = stringPreferencesKey("favorite_folders")
        val FAVORITE_FILES = stringPreferencesKey("favorite_files")
        val FAVORITE_TITLES = stringPreferencesKey("favorite_titles_v1")
        val YOUTUBE_SEARCH_HISTORY = stringPreferencesKey("youtube_search_history_v1")
        val EQUALIZER_PRESET = stringPreferencesKey("equalizer_preset")
        val FOLDER_SORT_MODE = stringPreferencesKey("folder_sort_mode")
        val FOLDER_SORT_ASC = booleanPreferencesKey("folder_sort_asc")
        val GLOBAL_VIDEO_SORT_MODE = stringPreferencesKey("global_video_sort_mode")
        val GLOBAL_VIDEO_SORT_ASC = booleanPreferencesKey("global_video_sort_asc")
        val PER_FOLDER_SORT = stringPreferencesKey("per_folder_sort")
        val FOLDER_VIEW_TYPE = booleanPreferencesKey("folder_view_type_is_list")
        val GLOBAL_VIDEO_VIEW_TYPE = booleanPreferencesKey("global_video_view_type_is_list")
        val PER_FOLDER_VIEW_TYPE = stringPreferencesKey("per_folder_view_type")
        val FOLDER_GROUP_BY = stringPreferencesKey("folder_group_by")
        val FOLDER_GROUP_BY_ASC = booleanPreferencesKey("folder_group_by_asc")
        val GLOBAL_VIDEO_GROUP_BY = stringPreferencesKey("global_video_group_by")
        val GLOBAL_VIDEO_GROUP_BY_ASC = booleanPreferencesKey("global_video_group_by_asc")
        val USER_PLAYLISTS = stringPreferencesKey("user_playlists_v1")
        val PER_FOLDER_GROUP = stringPreferencesKey("per_folder_group_json")
        val FOLDER_COLUMN_COUNT = intPreferencesKey("folder_column_count")
        val GLOBAL_VIDEO_COLUMN_COUNT = intPreferencesKey("global_video_column_count")
        val PER_FOLDER_COLUMN_COUNT = stringPreferencesKey("per_folder_column_count_json")
    }

    private val dbHelper = MediaLibraryDatabase.getInstance(context)

    private suspend fun checkAndMigrateLegacyData() {
        val legacyMigrated = fastPrefs.getBoolean("sqlite_migration_v1_done", false)
        if (legacyMigrated) return

        try {
            val prefs = context.dataStore.data.first()
            val rawWatchStates = prefs[Keys.WATCH_STATES]
            if (!rawWatchStates.isNullOrBlank()) {
                val legacyStates = runCatching { json.decodeFromString<Map<String, WatchState>>(rawWatchStates) }.getOrNull()
                if (!legacyStates.isNullOrEmpty()) {
                    dbHelper.setWatchStatesBatch(legacyStates)
                }
            }

            val rawBookmarks = prefs[Keys.BOOKMARKS]
            if (!rawBookmarks.isNullOrBlank()) {
                val legacyBookmarks = runCatching { json.decodeFromString<Map<String, List<Bookmark>>>(rawBookmarks) }.getOrNull()
                if (!legacyBookmarks.isNullOrEmpty()) {
                    dbHelper.restoreBookmarks(legacyBookmarks)
                }
            }

            // Clean up the legacy multi-megabyte JSON strings from DataStore to free disk & RAM
            context.dataStore.edit {
                it.remove(Keys.WATCH_STATES)
                it.remove(Keys.BOOKMARKS)
            }
            fastPrefs.edit().putBoolean("sqlite_migration_v1_done", true).apply()
        } catch (e: Exception) {
            if (e is CancellationException) throw e
            Log.e("MediaLibraryStore", "Legacy data migration failed", e)
            fastPrefs.edit().putBoolean("sqlite_migration_v1_done", true).apply()
        }
    }

    val watchStatesFlow: StateFlow<Map<String, WatchState>> = globalWatchStatesFlow

    private suspend fun readWatchStates(): MutableMap<String, WatchState> {
        cachedWatchStates?.let { return it }
        checkAndMigrateLegacyData()
        val states = dbHelper.getAllWatchStates()
        synchronized(MediaLibraryStore::class.java) {
            cachedWatchStates = states
            _watchStatesFlow.value = HashMap(states)
        }
        return states
    }

    suspend fun getAllWatchStates(): Map<String, WatchState> = HashMap(readWatchStates())

    suspend fun getWatchState(mediaPath: String): WatchState? {
        cachedWatchStates?.get(mediaPath)?.let { return it }
        checkAndMigrateLegacyData()
        return dbHelper.getWatchState(mediaPath)?.also {
            val map = cachedWatchStates ?: readWatchStates()
            synchronized(MediaLibraryStore::class.java) {
                map[mediaPath] = it
                _watchStatesFlow.value = HashMap(map)
            }
        }
    }

    suspend fun setWatchState(mediaPath: String, state: WatchState) {
        if (isNetworkPath(mediaPath)) return
        dbHelper.setWatchState(mediaPath, state)
        val map = cachedWatchStates ?: readWatchStates()
        synchronized(MediaLibraryStore::class.java) {
            map[mediaPath] = state
            _watchStatesFlow.value = HashMap(map)
        }
    }

    suspend fun deleteWatchState(mediaPath: String) {
        dbHelper.deleteWatchState(mediaPath)
        synchronized(MediaLibraryStore::class.java) {
            cachedWatchStates?.remove(mediaPath)
            cachedWatchStates?.let { _watchStatesFlow.value = HashMap(it) }
        }
    }

    /** Batch watch states update — committed in 1 single atomic SQLite transaction. */
    suspend fun setWatchStatesBatch(updates: Map<String, WatchState>) {
        val filtered = updates.filterKeys { !isNetworkPath(it) }
        if (filtered.isEmpty()) return
        dbHelper.setWatchStatesBatch(filtered)
        val map = cachedWatchStates ?: readWatchStates()
        synchronized(MediaLibraryStore::class.java) {
            map.putAll(filtered)
            _watchStatesFlow.value = HashMap(map)
        }
    }

    /** Batch watch states deletion — committed in 1 single atomic SQLite transaction. */
    suspend fun deleteWatchStatesBatch(mediaPaths: List<String>) {
        if (mediaPaths.isEmpty()) return
        dbHelper.deleteWatchStatesBatch(mediaPaths)
        synchronized(MediaLibraryStore::class.java) {
            mediaPaths.forEach { cachedWatchStates?.remove(it) }
            cachedWatchStates?.let { _watchStatesFlow.value = HashMap(it) }
        }
    }

    /** Optimistically updates the in-memory watch states cache and emits on watchStatesFlow. */
    fun updateWatchStatesOptimistic(updated: Map<String, WatchState>) {
        synchronized(MediaLibraryStore::class.java) {
            cachedWatchStates = HashMap(updated)
            _watchStatesFlow.value = HashMap(updated)
        }
    }

    /**
     * Atomically registers that a video has begun playback:
     * 1. Updates lastPlayed (for quick resume FAB and folder highlight).
     * 2. Sets lastPlayedAtMs in SQLite watch states so it immediately reflects in Recents and folder accent colors.
     * 3. Emits on watchStatesFlow to reactively update all observers.
     */
    suspend fun recordPlaybackStart(mediaPath: String, title: String, durationMs: Long = 0L) {
        if (isNetworkPath(mediaPath)) return
        setLastPlayed(mediaPath, title)
        val existing = getWatchState(mediaPath)
        val updated = WatchState(
            positionMs = existing?.positionMs ?: 0L,
            durationMs = if (durationMs > 0L) durationMs else (existing?.durationMs ?: 0L),
            isFinished = false,
            lastPlayedAtMs = System.currentTimeMillis(),
            resumePreference = existing?.resumePreference ?: ResumePreference.ALWAYS_ASK,
            lastSubtitlePath = existing?.lastSubtitlePath
        )
        setWatchState(mediaPath, updated)
    }

    /** Explicit "Mark As Finished" / "Mark As Unwatched" — used by the file browser's per-file menu. */
    suspend fun setFinished(mediaPath: String, finished: Boolean) {
        val existing = getWatchState(mediaPath) ?: WatchState()
        setWatchState(mediaPath, existing.copy(isFinished = finished))
    }

    suspend fun getBookmarks(mediaPath: String): List<Bookmark> {
        checkAndMigrateLegacyData()
        return dbHelper.getBookmarks(mediaPath)
    }

    suspend fun addBookmark(mediaPath: String, positionMs: Long, note: String): Bookmark {
        val bookmark = Bookmark(
            id = "${mediaPath.hashCode()}_${positionMs}_${System.currentTimeMillis()}",
            positionMs = positionMs,
            note = note,
            createdAtMs = System.currentTimeMillis()
        )
        dbHelper.addBookmark(mediaPath, bookmark)
        return bookmark
    }

    suspend fun removeBookmark(mediaPath: String, bookmarkId: String) {
        dbHelper.removeBookmark(mediaPath, bookmarkId)
    }

    suspend fun updateBookmark(mediaPath: String, bookmarkId: String, newPositionMs: Long, newNote: String) {
        dbHelper.updateBookmark(mediaPath, bookmarkId, newPositionMs, newNote)
    }

    suspend fun getCustomChapters(mediaPath: String): List<CustomChapter> {
        return dbHelper.getCustomChapters(mediaPath)
    }

    suspend fun addCustomChapter(mediaPath: String, timeMs: Long, title: String): CustomChapter {
        val chapter = CustomChapter(
            id = "${mediaPath.hashCode()}_${timeMs}_${System.currentTimeMillis()}",
            timeMs = timeMs,
            title = title,
            createdAtMs = System.currentTimeMillis()
        )
        dbHelper.addCustomChapter(mediaPath, chapter)
        return chapter
    }

    suspend fun setCustomChapters(mediaPath: String, chapters: List<CustomChapter>) {
        dbHelper.setCustomChapters(mediaPath, chapters)
    }

    suspend fun removeCustomChapter(mediaPath: String, chapterId: String) {
        dbHelper.removeCustomChapter(mediaPath, chapterId)
    }

    suspend fun updateCustomChapter(mediaPath: String, chapterId: String, newTimeMs: Long, newTitle: String) {
        dbHelper.updateCustomChapter(mediaPath, chapterId, newTimeMs, newTitle)
    }

    suspend fun clearCustomChapters(mediaPath: String) {
        dbHelper.clearCustomChapters(mediaPath)
    }

    suspend fun getResumePreference(mediaPath: String): ResumePreference =
        getWatchState(mediaPath)?.resumePreference ?: ResumePreference.ALWAYS_ASK

    suspend fun setResumePreference(mediaPath: String, preference: ResumePreference) {
        val existing = getWatchState(mediaPath) ?: WatchState()
        setWatchState(mediaPath, existing.copy(resumePreference = preference))
    }

    /** Updates the global resume playback policy ("ASK", "RESUME", "START_OVER") across all videos. */
    suspend fun setResumePlaybackMode(mode: String) {
        val normalized = SmartResume.normalizeMode(mode)
        val current = getAppSettings()
        if (current.resumePlaybackMode != normalized) {
            setAppSettings(current.copy(resumePlaybackMode = normalized))
        }
    }

    fun getFastLastPlayedPath(): String? {
        val path = fastPrefs.getString("last_played_path", null)
        if (path != null && (path.startsWith("http://") || path.startsWith("https://"))) {
            fastPrefs.edit().remove("last_played_path").remove("last_played_title").apply()
            return null
        }
        if (path != null && _lastPlayedFlow.value == null) {
            val title = fastPrefs.getString("last_played_title", null) ?: ""
            _lastPlayedFlow.value = LastPlayed(path, title)
        }
        return path
    }

    fun getFastLastPlayedTitle(): String? {
        val path = fastPrefs.getString("last_played_path", null)
        if (path != null && (path.startsWith("http://") || path.startsWith("https://"))) {
            return null
        }
        return fastPrefs.getString("last_played_title", null)
    }

    val lastPlayedFlow: StateFlow<LastPlayed?> = globalLastPlayedFlow

    suspend fun getLastPlayed(): LastPlayed? {
        val fastPath = fastPrefs.getString("last_played_path", null)
        val fastTitle = fastPrefs.getString("last_played_title", null)
        if (fastPath != null && fastTitle != null) {
            if (fastPath.startsWith("http://") || fastPath.startsWith("https://")) {
                fastPrefs.edit().remove("last_played_path").remove("last_played_title").apply()
            } else {
                return LastPlayed(fastPath, fastTitle)
            }
        }
        val raw = context.dataStore.data.first()[Keys.LAST_PLAYED] ?: return null
        val decoded = runCatching { json.decodeFromString<LastPlayed>(raw) }.getOrNull() ?: return null
        if (decoded.mediaPath.startsWith("http://") || decoded.mediaPath.startsWith("https://")) {
            context.dataStore.edit { it.remove(Keys.LAST_PLAYED) }
            fastPrefs.edit().remove("last_played_path").remove("last_played_title").apply()
            return null
        }
        fastPrefs.edit().putString("last_played_path", decoded.mediaPath).putString("last_played_title", decoded.title).apply()
        return decoded
    }

    suspend fun setLastPlayed(mediaPath: String, title: String) {
        if (mediaPath.startsWith("http://") || mediaPath.startsWith("https://")) {
            return
        }
        fastPrefs.edit().putString("last_played_path", mediaPath).putString("last_played_title", title).apply()
        synchronized(MediaLibraryStore::class.java) {
            _lastPlayedFlow.value = LastPlayed(mediaPath, title)
        }
        context.dataStore.edit { it[Keys.LAST_PLAYED] = json.encodeToString(LastPlayed(mediaPath, title)) }
    }

    // Generic raw-JSON slot for QuickSettingsState — that type genuinely belongs to
    // feature-browser (columns/layout/sort are UI concerns, not core-data's), so rather
    // than pulling a UI-feature type down into this module, feature-browser does its own
    // encode/decode and just needs somewhere durable to put the resulting string. Without
    // this, Quick Settings was pure in-memory Compose state and reset to defaults on
    // every app restart.
    suspend fun getQuickSettingsJson(): String? = context.dataStore.data.first()[Keys.QUICK_SETTINGS]

    suspend fun setQuickSettingsJson(rawJson: String) {
        context.dataStore.edit { it[Keys.QUICK_SETTINGS] = rawJson }
    }

    // Player brightness (0f..1f) — the player screen overrides window.attributes.
    // screenBrightness while it's on screen and resets it to BRIGHTNESS_OVERRIDE_NONE
    // when leaving (so the override doesn't leak onto the folder browser or other
    // screens). Without this, every new video session had nothing to restore that
    // override FROM, so it always started at "use system brightness" instead of
    // whatever level the user last set in the player.
    suspend fun getPlayerBrightness(): Float? = context.dataStore.data.first()[Keys.PLAYER_BRIGHTNESS]

    suspend fun setPlayerBrightness(value: Float) {
        context.dataStore.edit { it[Keys.PLAYER_BRIGHTNESS] = value }
    }

    suspend fun getAppSettings(): AppSettings = withContext(Dispatchers.IO) {
        val base = cachedAppSettings ?: run {
            val rawFast = fastPrefs.getString("app_settings_json", null)
            if (!rawFast.isNullOrBlank()) {
                val parsed = runCatching { json.decodeFromString<AppSettings>(rawFast) }.getOrNull()
                if (parsed != null) {
                    cachedAppSettings = parsed
                    return@run parsed
                }
            }
            val raw = context.dataStore.data.first()[Keys.APP_SETTINGS] ?: return@withContext AppSettings()
            val parsed = runCatching { json.decodeFromString<AppSettings>(raw) }.getOrDefault(AppSettings())
            cachedAppSettings = parsed
            fastPrefs.edit().putString("app_settings_json", raw).apply()
            parsed
        }
        var merged = base
        if (base.savedStudioPresets.isEmpty() || !fastPrefs.getBoolean("seeded_extra_presets_v1", false)) {
            val presets = getSavedStudioPresets()
            if (presets.isNotEmpty() || hasHydratedSavedPresets) {
                merged = merged.copy(savedStudioPresets = presets)
            }
        }
        if (merged !== base) {
            cachedAppSettings = merged
        }
        merged
    }

    fun primeCachedAppSettings(settings: AppSettings) {
        cachedAppSettings = settings
        _appSettingsEvents.tryEmit(settings)
    }

    suspend fun setAppSettings(settings: AppSettings) {
        cachedAppSettings = settings
        _appSettingsEvents.tryEmit(settings)
        if (settings.savedStudioPresets.isNotEmpty() || hasHydratedSavedPresets) {
            saveSavedStudioPresets(settings.savedStudioPresets)
        }
        // Save lean app_settings_json without bloated presets array to guarantee <2ms cold-start parsing
        val leanSettings = settings.copy(savedStudioPresets = emptyList())
        val encoded = json.encodeToString(leanSettings)
        fastPrefs.edit().putString("app_settings_json", encoded).apply()
        context.dataStore.edit { it[Keys.APP_SETTINGS] = encoded }
    }

    suspend fun saveAppSettings(settings: AppSettings) = setAppSettings(settings)

    fun getCustomFolderColorSync(): String = getInitialAppSettings().customFolderColorHex

    suspend fun saveCustomFolderColor(hex: String) {
        val current = getAppSettings()
        saveAppSettings(current.copy(customFolderColorHex = hex))
    }

    suspend fun saveCustomBadgeColor(hex: String) {
        val current = getAppSettings()
        saveAppSettings(current.copy(customBadgeColorHex = hex))
    }

    suspend fun clearHistory() {
        dbHelper.clearWatchStates()
        synchronized(MediaLibraryStore::class.java) {
            cachedWatchStates = mutableMapOf()
            _watchStatesFlow.value = emptyMap()
            _lastPlayedFlow.value = null
        }
        fastPrefs.edit().remove("folder_unplayed_counts_json").apply()
        context.dataStore.edit {
            it.remove(Keys.WATCH_STATES)
            it.remove(Keys.BOOKMARKS)
            it.remove(Keys.LAST_PLAYED)
        }
    }

    suspend fun clearAllHistoryAndBookmarks() {
        clearHistory()
        dbHelper.clearBookmarks()
    }

    fun hasCompletedOnboarding(): Boolean {
        return fastPrefs.getBoolean("onboarding_completed_v1", false)
    }

    fun setOnboardingCompleted(completed: Boolean) {
        fastPrefs.edit().putBoolean("onboarding_completed_v1", completed).apply()
    }

    suspend fun resetAllRecentHistory() {
        dbHelper.resetAllLastPlayed()
        synchronized(MediaLibraryStore::class.java) {
            cachedWatchStates?.forEach { (path, state) ->
                cachedWatchStates?.put(path, state.copy(lastPlayedAtMs = 0L))
            }
            cachedWatchStates?.let { _watchStatesFlow.value = HashMap(it) }
            _lastPlayedFlow.value = null
        }
        context.dataStore.edit {
            it.remove(Keys.LAST_PLAYED)
        }
    }

    suspend fun removeVideoFromRecents(mediaPath: String) {
        dbHelper.resetLastPlayed(mediaPath)
        synchronized(MediaLibraryStore::class.java) {
            cachedWatchStates?.get(mediaPath)?.let { existing ->
                cachedWatchStates?.put(mediaPath, existing.copy(lastPlayedAtMs = 0L))
            }
            cachedWatchStates?.let { _watchStatesFlow.value = HashMap(it) }
        }
    }

    suspend fun getFavoriteFolders(): Set<String> {
        val raw = context.dataStore.data.first()[Keys.FAVORITE_FOLDERS] ?: return emptySet()
        return runCatching { json.decodeFromString<Set<String>>(raw) }.getOrDefault(emptySet())
    }

    suspend fun toggleFavoriteFolder(folderId: String): Boolean {
        val current = getFavoriteFolders().toMutableSet()
        val isNowFav = if (current.contains(folderId)) {
            current.remove(folderId)
            false
        } else {
            current.add(folderId)
            true
        }
        context.dataStore.edit { it[Keys.FAVORITE_FOLDERS] = json.encodeToString(current) }
        return isNowFav
    }

    suspend fun setFavoriteFolders(folderIds: Set<String>) {
        context.dataStore.edit { it[Keys.FAVORITE_FOLDERS] = json.encodeToString(folderIds) }
    }

    suspend fun getFavoriteFiles(): Set<String> {
        val raw = context.dataStore.data.first()[Keys.FAVORITE_FILES] ?: return emptySet()
        return runCatching { json.decodeFromString<Set<String>>(raw) }.getOrDefault(emptySet())
    }

    suspend fun toggleFavoriteFile(filePath: String): Boolean {
        val current = getFavoriteFiles().toMutableSet()
        val isNowFav = if (current.contains(filePath)) {
            current.remove(filePath)
            false
        } else {
            current.add(filePath)
            true
        }
        context.dataStore.edit { it[Keys.FAVORITE_FILES] = json.encodeToString(current) }
        return isNowFav
    }

    suspend fun setFavoriteFiles(filePaths: Set<String>) {
        context.dataStore.edit { it[Keys.FAVORITE_FILES] = json.encodeToString(filePaths) }
    }

    suspend fun getFavoriteTitles(): Map<String, String> {
        val raw = context.dataStore.data.first()[Keys.FAVORITE_TITLES] ?: return emptyMap()
        return runCatching { json.decodeFromString<Map<String, String>>(raw) }.getOrDefault(emptyMap())
    }

    suspend fun setFavoriteTitle(path: String, title: String) {
        if (title.isBlank()) return
        val current = getFavoriteTitles().toMutableMap()
        current[path] = title
        context.dataStore.edit { it[Keys.FAVORITE_TITLES] = json.encodeToString(current) }
    }

    suspend fun getYouTubeSearchHistory(): List<String> {
        val raw = context.dataStore.data.first()[Keys.YOUTUBE_SEARCH_HISTORY] ?: return emptyList()
        return runCatching { json.decodeFromString<List<String>>(raw) }.getOrDefault(emptyList())
    }

    suspend fun addYouTubeSearchHistory(query: String, maxEntries: Int = 15): List<String> {
        val trimmed = query.trim()
        if (trimmed.isEmpty()) return getYouTubeSearchHistory()
        val updated = buildList {
            add(trimmed)
            getYouTubeSearchHistory().forEach { existing ->
                if (!existing.equals(trimmed, ignoreCase = true) && size < maxEntries) {
                    add(existing)
                }
            }
        }
        context.dataStore.edit { it[Keys.YOUTUBE_SEARCH_HISTORY] = json.encodeToString(updated) }
        return updated
    }

    suspend fun removeYouTubeSearchHistory(query: String): List<String> {
        val updated = getYouTubeSearchHistory().filterNot { it.equals(query, ignoreCase = true) }
        context.dataStore.edit { it[Keys.YOUTUBE_SEARCH_HISTORY] = json.encodeToString(updated) }
        return updated
    }

    suspend fun clearYouTubeSearchHistory() {
        context.dataStore.edit { it.remove(Keys.YOUTUBE_SEARCH_HISTORY) }
    }

    var activePlayQueue: com.freedom.player.core.data.model.PlayQueue? = null

    suspend fun getUserPlaylists(): List<com.freedom.player.core.data.model.CustomPlaylist> {
        val raw = context.dataStore.data.first()[Keys.USER_PLAYLISTS] ?: return emptyList()
        return runCatching { json.decodeFromString<List<com.freedom.player.core.data.model.CustomPlaylist>>(raw) }.getOrDefault(emptyList())
    }

    suspend fun saveUserPlaylist(playlist: com.freedom.player.core.data.model.CustomPlaylist) {
        val current = getUserPlaylists().toMutableList()
        val idx = current.indexOfFirst { it.id == playlist.id }
        if (idx >= 0) {
            current[idx] = playlist
        } else {
            current.add(playlist)
        }
        context.dataStore.edit { it[Keys.USER_PLAYLISTS] = json.encodeToString(current) }
    }

    suspend fun deleteUserPlaylist(playlistId: String) {
        val current = getUserPlaylists().filter { it.id != playlistId }
        context.dataStore.edit { it[Keys.USER_PLAYLISTS] = json.encodeToString(current) }
    }

    suspend fun addVideosToPlaylist(playlistId: String, newItems: List<com.freedom.player.core.data.model.PlaylistItem>) {
        val current = getUserPlaylists().toMutableList()
        val idx = current.indexOfFirst { it.id == playlistId }
        if (idx >= 0) {
            val existing = current[idx]
            val existingPaths = existing.items.map { it.path }.toSet()
            val filteredNew = newItems.filter { it.path !in existingPaths }
            current[idx] = existing.copy(items = existing.items + filteredNew)
            context.dataStore.edit { it[Keys.USER_PLAYLISTS] = json.encodeToString(current) }
        }
    }

    suspend fun removeVideoFromPlaylist(playlistId: String, videoPath: String) {
        val current = getUserPlaylists().toMutableList()
        val idx = current.indexOfFirst { it.id == playlistId }
        if (idx >= 0) {
            val existing = current[idx]
            current[idx] = existing.copy(items = existing.items.filter { it.path != videoPath })
            context.dataStore.edit { it[Keys.USER_PLAYLISTS] = json.encodeToString(current) }
        }
    }

    fun getEqualizerPresetSync(): String {
        return fastPrefs.getString("equalizer_preset", null)
            ?: cachedAppSettings?.defaultEqualizerPreset
            ?: "Flat"
    }

    suspend fun getEqualizerPreset(): String {
        return fastPrefs.getString("equalizer_preset", null)
            ?: context.dataStore.data.first()[Keys.EQUALIZER_PRESET]
            ?: "Flat"
    }

    suspend fun setEqualizerPreset(preset: String) {
        fastPrefs.edit().putString("equalizer_preset", preset).apply()
        context.dataStore.edit { it[Keys.EQUALIZER_PRESET] = preset }
    }

    fun getEqualizerGainsSync(): List<Int> {
        val raw = fastPrefs.getString("equalizer_gains", null)
        if (!raw.isNullOrBlank()) {
            val list = runCatching { raw.split(",").map { it.trim().toInt() } }.getOrNull()
            if (list != null && list.size == 10) return list
        }
        return cachedAppSettings?.defaultAudioEqGains ?: listOf(0, 0, 0, 0, 0, 0, 0, 0, 0, 0)
    }

    suspend fun setEqualizerGains(gains: List<Int>) {
        val str = gains.joinToString(",")
        fastPrefs.edit().putString("equalizer_gains", str).apply()
        context.dataStore.edit { it[stringPreferencesKey("equalizer_gains")] = str }
        val current = cachedAppSettings ?: getAppSettings()
        setAppSettings(current.copy(defaultAudioEqGains = gains))
    }

    suspend fun saveEqualizerState(preset: String, gains: List<Int>) {
        val str = gains.joinToString(",")
        fastPrefs.edit()
            .putString("equalizer_preset", preset)
            .putString("equalizer_gains", str)
            .apply()
        context.dataStore.edit {
            it[Keys.EQUALIZER_PRESET] = preset
            it[stringPreferencesKey("equalizer_gains")] = str
        }
        val current = cachedAppSettings ?: getAppSettings()
        setAppSettings(current.copy(defaultEqualizerPreset = preset, defaultAudioEqGains = gains))
    }

    suspend fun saveAudioDrc(enabled: Boolean) {
        val current = cachedAppSettings ?: getAppSettings()
        setAppSettings(current.copy(audioDrc = enabled))
    }

    suspend fun saveAudioPitchCorrection(enabled: Boolean) {
        val current = cachedAppSettings ?: getAppSettings()
        setAppSettings(current.copy(audioPitchCorrection = enabled))
    }

    suspend fun saveVolumeBoost(enabled: Boolean) {
        val current = cachedAppSettings ?: getAppSettings()
        setAppSettings(current.copy(enableVolumeBoost = enabled))
    }

    suspend fun saveBackgroundPlay(enabled: Boolean) {
        val current = cachedAppSettings ?: getAppSettings()
        setAppSettings(current.copy(backgroundPlayDefault = enabled))
    }

    suspend fun saveHdrMode(mode: String) {
        val current = cachedAppSettings ?: getAppSettings()
        setAppSettings(current.copy(hdrMode = mode))
    }

    suspend fun saveSubtitleSettings(
        fontSize: Int? = null,
        textColor: String? = null,
        backgroundOpacity: Int? = null,
        boxStyle: String? = null,
        pillRadiusPercent: Int? = null,
        position: Int? = null,
        marginY: Int? = null,
        bold: Boolean? = null,
        borderEnabled: Boolean? = null,
        borderSize: Int? = null,
        shadowEnabled: Boolean? = null,
        alignment: String? = null,
        scale: Float? = null,
        fitToVideo: Boolean? = null,
        assOverride: String? = null,
        defaultProvider: String? = null,
        encoding: String? = null,
        subtitlesEnabledByDefault: Boolean? = null,
        liftSubtitlesAboveControls: Boolean? = null,
        subtitleLiftMode: String? = null,
        subtitleManualLiftAmount: Int? = null
    ) {
        val current = cachedAppSettings ?: getAppSettings()
        val updated = current.copy(
            subtitleFontSize = fontSize ?: current.subtitleFontSize,
            subtitleTextColor = textColor ?: current.subtitleTextColor,
            subtitleBackgroundOpacity = backgroundOpacity ?: current.subtitleBackgroundOpacity,
            subtitleBoxStyle = boxStyle ?: current.subtitleBoxStyle,
            subtitlePillRadiusPercent = pillRadiusPercent ?: current.subtitlePillRadiusPercent,
            subtitlePosition = position ?: current.subtitlePosition,
            subtitleMarginY = marginY ?: current.subtitleMarginY,
            subtitleBold = bold ?: current.subtitleBold,
            subtitleBorderEnabled = borderEnabled ?: current.subtitleBorderEnabled,
            subtitleBorderSize = borderSize ?: current.subtitleBorderSize,
            subtitleShadowEnabled = shadowEnabled ?: current.subtitleShadowEnabled,
            subtitleAlignment = alignment ?: current.subtitleAlignment,
            subtitleScale = scale ?: current.subtitleScale,
            subtitleFitToVideo = fitToVideo ?: current.subtitleFitToVideo,
            subtitleAssOverride = assOverride ?: current.subtitleAssOverride,
            subtitleDefaultProvider = defaultProvider ?: current.subtitleDefaultProvider,
            subtitleEncoding = encoding ?: current.subtitleEncoding,
            subtitlesEnabledByDefault = subtitlesEnabledByDefault ?: current.subtitlesEnabledByDefault,
            liftSubtitlesAboveControls = liftSubtitlesAboveControls ?: current.liftSubtitlesAboveControls,
            subtitleLiftMode = subtitleLiftMode ?: current.subtitleLiftMode,
            subtitleManualLiftAmount = subtitleManualLiftAmount ?: current.subtitleManualLiftAmount
        )
        setAppSettings(updated)
    }

    suspend fun saveVideoFilterProfile(
        presetId: String,
        contrast: Int = 0,
        brightness: Int = 0,
        gamma: Int = 0,
        saturation: Int = 0,
        hue: Int = 0
    ) {
        val current = cachedAppSettings ?: getAppSettings()
        val updated = current.copy(
            defaultVideoFilterPreset = presetId,
            defaultVideoContrast = contrast,
            defaultVideoBrightness = brightness,
            defaultVideoGamma = gamma,
            defaultVideoSaturation = saturation,
            defaultVideoHue = hue
        )
        setAppSettings(updated)
    }

    // --- Folder and Video Sort Settings ---

    fun getFolderSortSync(): Pair<String, Boolean> {
        val mode = fastPrefs.getString("folder_sort_mode", "Title") ?: "Title"
        val asc = fastPrefs.getBoolean("folder_sort_asc", true)
        return mode to asc
    }

    suspend fun saveFolderSort(mode: String, ascending: Boolean) {
        fastPrefs.edit().putString("folder_sort_mode", mode).putBoolean("folder_sort_asc", ascending).apply()
        context.dataStore.edit {
            it[Keys.FOLDER_SORT_MODE] = mode
            it[Keys.FOLDER_SORT_ASC] = ascending
        }
    }

    suspend fun getFolderSort(): Pair<String, Boolean> {
        val (fastMode, fastAsc) = getFolderSortSync()
        val prefs = context.dataStore.data.first()
        val mode = prefs[Keys.FOLDER_SORT_MODE] ?: fastMode
        val asc = prefs[Keys.FOLDER_SORT_ASC] ?: fastAsc
        return mode to asc
    }

    fun getGlobalVideoSortSync(): Pair<String, Boolean> {
        val mode = fastPrefs.getString("global_video_sort_mode", "Title") ?: "Title"
        val asc = fastPrefs.getBoolean("global_video_sort_asc", true)
        return mode to asc
    }

    suspend fun saveGlobalVideoSort(mode: String, ascending: Boolean) {
        fastPrefs.edit().putString("global_video_sort_mode", mode).putBoolean("global_video_sort_asc", ascending).apply()
        context.dataStore.edit {
            it[Keys.GLOBAL_VIDEO_SORT_MODE] = mode
            it[Keys.GLOBAL_VIDEO_SORT_ASC] = ascending
        }
    }

    suspend fun getGlobalVideoSort(): Pair<String, Boolean> {
        val (fastMode, fastAsc) = getGlobalVideoSortSync()
        val prefs = context.dataStore.data.first()
        val mode = prefs[Keys.GLOBAL_VIDEO_SORT_MODE] ?: fastMode
        val asc = prefs[Keys.GLOBAL_VIDEO_SORT_ASC] ?: fastAsc
        return mode to asc
    }

    fun getPerFolderSortMapSync(): Map<String, FolderSortPref> {
        val raw = fastPrefs.getString("per_folder_sort_json", null) ?: return emptyMap()
        return runCatching { json.decodeFromString<Map<String, FolderSortPref>>(raw) }.getOrDefault(emptyMap())
    }

    suspend fun getPerFolderSortMap(): Map<String, FolderSortPref> {
        val fastMap = getPerFolderSortMapSync()
        if (fastMap.isNotEmpty()) return fastMap
        val raw = context.dataStore.data.first()[Keys.PER_FOLDER_SORT] ?: return emptyMap()
        val parsed = runCatching { json.decodeFromString<Map<String, FolderSortPref>>(raw) }.getOrDefault(emptyMap())
        fastPrefs.edit().putString("per_folder_sort_json", raw).apply()
        return parsed
    }

    suspend fun savePerFolderSort(folderId: String, mode: String, ascending: Boolean) {
        val current = getPerFolderSortMapSync().toMutableMap()
        current[folderId] = FolderSortPref(mode, ascending)
        val encoded = json.encodeToString(current as Map<String, FolderSortPref>)
        fastPrefs.edit().putString("per_folder_sort_json", encoded).apply()
        context.dataStore.edit {
            it[Keys.PER_FOLDER_SORT] = encoded
        }
    }

    suspend fun clearFolderSort(folderId: String) {
        val current = getPerFolderSortMapSync().toMutableMap()
        if (current.remove(folderId) != null) {
            val encoded = json.encodeToString(current as Map<String, FolderSortPref>)
            fastPrefs.edit().putString("per_folder_sort_json", encoded).apply()
            context.dataStore.edit {
                it[Keys.PER_FOLDER_SORT] = encoded
            }
        }
    }

    suspend fun clearAllFolderSorts() {
        fastPrefs.edit().remove("per_folder_sort_json").apply()
        context.dataStore.edit {
            it.remove(Keys.PER_FOLDER_SORT)
        }
    }

    fun getVideoSortForFolder(folderId: String?): Pair<String, Boolean> {
        if (folderId != null) {
            val folderPref = getPerFolderSortMapSync()[folderId]
            if (folderPref != null) {
                return folderPref.sortMode to folderPref.sortAscending
            }
        }
        return getGlobalVideoSortSync()
    }

    // --- Folder and Video View Type Settings (Grid vs List) ---

    fun getFolderViewTypeSync(): Boolean {
        return fastPrefs.getBoolean("folder_view_type_is_list", false)
    }

    suspend fun saveFolderViewType(isList: Boolean) {
        fastPrefs.edit().putBoolean("folder_view_type_is_list", isList).apply()
        context.dataStore.edit {
            it[Keys.FOLDER_VIEW_TYPE] = isList
        }
    }

    suspend fun getFolderViewType(): Boolean {
        val fastVal = getFolderViewTypeSync()
        val prefs = context.dataStore.data.first()
        return prefs[Keys.FOLDER_VIEW_TYPE] ?: fastVal
    }

    fun getGlobalVideoViewTypeSync(): Boolean {
        return fastPrefs.getBoolean("global_video_view_type_is_list", false)
    }

    suspend fun saveGlobalVideoViewType(isList: Boolean) {
        fastPrefs.edit().putBoolean("global_video_view_type_is_list", isList).apply()
        context.dataStore.edit {
            it[Keys.GLOBAL_VIDEO_VIEW_TYPE] = isList
        }
    }

    suspend fun getGlobalVideoViewType(): Boolean {
        val fastVal = getGlobalVideoViewTypeSync()
        val prefs = context.dataStore.data.first()
        return prefs[Keys.GLOBAL_VIDEO_VIEW_TYPE] ?: fastVal
    }

    fun getPerFolderViewTypeMapSync(): Map<String, Boolean> {
        val raw = fastPrefs.getString("per_folder_view_type_json", null) ?: return emptyMap()
        return runCatching { json.decodeFromString<Map<String, Boolean>>(raw) }.getOrDefault(emptyMap())
    }

    suspend fun getPerFolderViewTypeMap(): Map<String, Boolean> {
        val fastMap = getPerFolderViewTypeMapSync()
        if (fastMap.isNotEmpty()) return fastMap
        val raw = context.dataStore.data.first()[Keys.PER_FOLDER_VIEW_TYPE] ?: return emptyMap()
        val parsed = runCatching { json.decodeFromString<Map<String, Boolean>>(raw) }.getOrDefault(emptyMap())
        fastPrefs.edit().putString("per_folder_view_type_json", raw).apply()
        return parsed
    }

    suspend fun savePerFolderViewType(folderId: String, isList: Boolean) {
        val current = getPerFolderViewTypeMapSync().toMutableMap()
        current[folderId] = isList
        val encoded = json.encodeToString(current as Map<String, Boolean>)
        fastPrefs.edit().putString("per_folder_view_type_json", encoded).apply()
        context.dataStore.edit {
            it[Keys.PER_FOLDER_VIEW_TYPE] = encoded
        }
    }

    suspend fun clearFolderViewType(folderId: String) {
        val current = getPerFolderViewTypeMapSync().toMutableMap()
        if (current.remove(folderId) != null) {
            val encoded = json.encodeToString(current as Map<String, Boolean>)
            fastPrefs.edit().putString("per_folder_view_type_json", encoded).apply()
            context.dataStore.edit {
                it[Keys.PER_FOLDER_VIEW_TYPE] = encoded
            }
        }
    }

    fun getVideoViewTypeForFolder(folderId: String?): Boolean {
        if (folderId != null) {
            val pref = getPerFolderViewTypeMapSync()[folderId]
            if (pref != null) {
                return pref
            }
        }
        return getGlobalVideoViewTypeSync()
    }

    fun getActiveBrowserFolder(): Triple<String?, String, String> {
        val id = fastPrefs.getString("active_browser_folder_id", null)
        val name = fastPrefs.getString("active_browser_folder_name", "") ?: ""
        val relPath = fastPrefs.getString("active_browser_folder_rel_path", "") ?: ""
        return Triple(id, name, relPath)
    }

    fun setActiveBrowserFolder(id: String?, name: String = "", relPath: String = "") {
        fastPrefs.edit()
            .putString("active_browser_folder_id", id)
            .putString("active_browser_folder_name", name)
            .putString("active_browser_folder_rel_path", relPath)
            .apply()
    }

    fun getActiveBrowserTab(): Int {
        return fastPrefs.getInt("active_browser_tab", 0)
    }

    fun setActiveBrowserTab(tab: Int) {
        fastPrefs.edit().putInt("active_browser_tab", tab).apply()
    }

    // --- Folder and Video Group By Settings ---

    fun getFolderGroupBySync(): Pair<String, Boolean> {
        val group = fastPrefs.getString("folder_group_by", "Do not group files") ?: "Do not group files"
        val asc = fastPrefs.getBoolean("folder_group_by_asc", false)
        return group to asc
    }

    suspend fun saveFolderGroupBy(group: String, ascending: Boolean) {
        fastPrefs.edit().putString("folder_group_by", group).putBoolean("folder_group_by_asc", ascending).apply()
        context.dataStore.edit {
            it[Keys.FOLDER_GROUP_BY] = group
            it[Keys.FOLDER_GROUP_BY_ASC] = ascending
        }
    }

    suspend fun getFolderGroupBy(): Pair<String, Boolean> {
        val (fastGroup, fastAsc) = getFolderGroupBySync()
        val prefs = context.dataStore.data.first()
        val group = prefs[Keys.FOLDER_GROUP_BY] ?: fastGroup
        val asc = prefs[Keys.FOLDER_GROUP_BY_ASC] ?: fastAsc
        return group to asc
    }

    fun getGlobalVideoGroupBySync(): Pair<String, Boolean> {
        val group = fastPrefs.getString("global_video_group_by", "Do not group files") ?: "Do not group files"
        val asc = fastPrefs.getBoolean("global_video_group_by_asc", false)
        return group to asc
    }

    suspend fun saveGlobalVideoGroupBy(group: String, ascending: Boolean) {
        fastPrefs.edit().putString("global_video_group_by", group).putBoolean("global_video_group_by_asc", ascending).apply()
        context.dataStore.edit {
            it[Keys.GLOBAL_VIDEO_GROUP_BY] = group
            it[Keys.GLOBAL_VIDEO_GROUP_BY_ASC] = ascending
        }
    }

    suspend fun getGlobalVideoGroupBy(): Pair<String, Boolean> {
        val (fastGroup, fastAsc) = getGlobalVideoGroupBySync()
        val prefs = context.dataStore.data.first()
        val group = prefs[Keys.GLOBAL_VIDEO_GROUP_BY] ?: fastGroup
        val asc = prefs[Keys.GLOBAL_VIDEO_GROUP_BY_ASC] ?: fastAsc
        return group to asc
    }

    fun getPerFolderGroupMapSync(): Map<String, FolderGroupPref> {
        val raw = fastPrefs.getString("per_folder_group_json", null) ?: return emptyMap()
        return runCatching { json.decodeFromString<Map<String, FolderGroupPref>>(raw) }.getOrDefault(emptyMap())
    }

    suspend fun getPerFolderGroupMap(): Map<String, FolderGroupPref> {
        val fastMap = getPerFolderGroupMapSync()
        if (fastMap.isNotEmpty()) return fastMap
        val raw = context.dataStore.data.first()[Keys.PER_FOLDER_GROUP] ?: return emptyMap()
        val parsed = runCatching { json.decodeFromString<Map<String, FolderGroupPref>>(raw) }.getOrDefault(emptyMap())
        fastPrefs.edit().putString("per_folder_group_json", raw).apply()
        return parsed
    }

    suspend fun savePerFolderGroup(folderId: String, group: String, ascending: Boolean) {
        val current = getPerFolderGroupMapSync().toMutableMap()
        current[folderId] = FolderGroupPref(group, ascending)
        val encoded = json.encodeToString(current as Map<String, FolderGroupPref>)
        fastPrefs.edit().putString("per_folder_group_json", encoded).apply()
        context.dataStore.edit {
            it[Keys.PER_FOLDER_GROUP] = encoded
        }
    }

    suspend fun clearFolderGroup(folderId: String) {
        val current = getPerFolderGroupMapSync().toMutableMap()
        if (current.remove(folderId) != null) {
            val encoded = json.encodeToString(current as Map<String, FolderGroupPref>)
            fastPrefs.edit().putString("per_folder_group_json", encoded).apply()
            context.dataStore.edit {
                it[Keys.PER_FOLDER_GROUP] = encoded
            }
        }
    }

    suspend fun clearAllFolderGroups() {
        fastPrefs.edit().remove("per_folder_group_json").apply()
        context.dataStore.edit {
            it.remove(Keys.PER_FOLDER_GROUP)
        }
    }

    fun getVideoGroupForFolder(folderId: String?): Pair<String, Boolean> {
        if (folderId != null) {
            val folderPref = getPerFolderGroupMapSync()[folderId]
            if (folderPref != null) {
                return folderPref.groupBy to folderPref.ascending
            }
        }
        return getGlobalVideoGroupBySync()
    }

    // Fast Unplayed Counts Cache (0ms frame-0 badge sync across app restarts)
    fun getFastUnplayedCounts(): Map<String, Int> {
        val raw = fastPrefs.getString("folder_unplayed_counts_json", null) ?: return emptyMap()
        return runCatching { json.decodeFromString<Map<String, Int>>(raw) }.getOrDefault(emptyMap())
    }

    fun saveFastUnplayedCounts(counts: Map<String, Int>) {
        val encoded = json.encodeToString(counts)
        fastPrefs.edit().putString("folder_unplayed_counts_json", encoded).apply()
    }

    // --- Folder and Video Column Count Settings ---

    fun getFolderColumnCountSync(): Int {
        return fastPrefs.getInt("folder_column_count", 3)
    }

    suspend fun saveFolderColumnCount(count: Int) {
        fastPrefs.edit().putInt("folder_column_count", count).apply()
        context.dataStore.edit {
            it[Keys.FOLDER_COLUMN_COUNT] = count
        }
    }

    fun getGlobalVideoColumnCountSync(): Int {
        return fastPrefs.getInt("global_video_column_count", 2)
    }

    suspend fun saveGlobalVideoColumnCount(count: Int) {
        fastPrefs.edit().putInt("global_video_column_count", count).apply()
        context.dataStore.edit {
            it[Keys.GLOBAL_VIDEO_COLUMN_COUNT] = count
        }
    }

    fun getPerFolderColumnCountMapSync(): Map<String, Int> {
        val raw = fastPrefs.getString("per_folder_column_count_json", null) ?: return emptyMap()
        return runCatching { json.decodeFromString<Map<String, Int>>(raw) }.getOrDefault(emptyMap())
    }

    suspend fun savePerFolderColumnCount(folderId: String, count: Int) {
        val current = getPerFolderColumnCountMapSync().toMutableMap()
        current[folderId] = count
        val encoded = json.encodeToString(current as Map<String, Int>)
        fastPrefs.edit().putString("per_folder_column_count_json", encoded).apply()
        context.dataStore.edit {
            it[Keys.PER_FOLDER_COLUMN_COUNT] = encoded
        }
    }

    suspend fun clearFolderColumnCount(folderId: String) {
        val current = getPerFolderColumnCountMapSync().toMutableMap()
        if (current.remove(folderId) != null) {
            val encoded = json.encodeToString(current as Map<String, Int>)
            fastPrefs.edit().putString("per_folder_column_count_json", encoded).apply()
            context.dataStore.edit {
                it[Keys.PER_FOLDER_COLUMN_COUNT] = encoded
            }
        }
    }

    suspend fun clearAllFolderColumnCountOverrides() {
        fastPrefs.edit().remove("per_folder_column_count_json").apply()
        context.dataStore.edit {
            it.remove(Keys.PER_FOLDER_COLUMN_COUNT)
        }
    }

    // --- Schema v2 Backup & Migration Integration ---

    suspend fun exportLibraryPreferences(): LibraryPreferencesPayload {
        val (folderSortMode, folderSortAsc) = getFolderSort()
        val (globalVideoSortMode, globalVideoSortAsc) = getGlobalVideoSort()
        val (folderGroup, folderGroupAsc) = getFolderGroupBy()
        val (globalVideoGroup, globalVideoGroupAsc) = getGlobalVideoGroupBy()

        return LibraryPreferencesPayload(
            folderViewTypeIsList = getFolderViewType(),
            globalVideoViewTypeIsList = getGlobalVideoViewType(),
            folderColumnCount = getFolderColumnCountSync(),
            globalVideoColumnCount = getGlobalVideoColumnCountSync(),
            folderSortMode = folderSortMode,
            folderSortAscending = folderSortAsc,
            globalVideoSortMode = globalVideoSortMode,
            globalVideoSortAscending = globalVideoSortAsc,
            folderGroupBy = folderGroup,
            folderGroupByAscending = folderGroupAsc,
            globalVideoGroupBy = globalVideoGroup,
            globalVideoGroupByAscending = globalVideoGroupAsc,
            perFolderSort = getPerFolderSortMap(),
            perFolderViewType = getPerFolderViewTypeMap(),
            perFolderGroup = getPerFolderGroupMap(),
            perFolderColumnCount = getPerFolderColumnCountMapSync(),
            favoriteFolders = getFavoriteFolders(),
            favoriteFiles = getFavoriteFiles()
        )
    }

    suspend fun restoreLibraryPreferences(payload: LibraryPreferencesPayload) {
        saveFolderViewType(payload.folderViewTypeIsList)
        saveGlobalVideoViewType(payload.globalVideoViewTypeIsList)
        saveFolderColumnCount(payload.folderColumnCount)
        saveGlobalVideoColumnCount(payload.globalVideoColumnCount)
        saveFolderSort(payload.folderSortMode, payload.folderSortAscending)
        saveGlobalVideoSort(payload.globalVideoSortMode, payload.globalVideoSortAscending)
        saveFolderGroupBy(payload.folderGroupBy, payload.folderGroupByAscending)
        saveGlobalVideoGroupBy(payload.globalVideoGroupBy, payload.globalVideoGroupByAscending)

        val perFolderSortJson = json.encodeToString(payload.perFolderSort)
        val perFolderViewJson = json.encodeToString(payload.perFolderViewType)
        val perFolderGroupJson = json.encodeToString(payload.perFolderGroup)
        val perFolderColJson = json.encodeToString(payload.perFolderColumnCount)

        fastPrefs.edit()
            .putString("per_folder_sort_json", perFolderSortJson)
            .putString("per_folder_view_type_json", perFolderViewJson)
            .putString("per_folder_group_json", perFolderGroupJson)
            .putString("per_folder_column_count_json", perFolderColJson)
            .apply()

        context.dataStore.edit {
            it[Keys.PER_FOLDER_SORT] = perFolderSortJson
            it[Keys.PER_FOLDER_VIEW_TYPE] = perFolderViewJson
            it[Keys.PER_FOLDER_GROUP] = perFolderGroupJson
            it[Keys.PER_FOLDER_COLUMN_COUNT] = perFolderColJson
        }

        setFavoriteFolders(payload.favoriteFolders)
        setFavoriteFiles(payload.favoriteFiles)
    }

    /**
     * Updates equalizer fastPrefs and DataStore keys without re-writing AppSettings,
     * avoiding write-write races during full backup restoration.
     */
    suspend fun syncEqualizerPrefsOnly(preset: String, gains: List<Int>) {
        val str = gains.joinToString(",")
        fastPrefs.edit()
            .putString("equalizer_preset", preset)
            .putString("equalizer_gains", str)
            .apply()
        context.dataStore.edit {
            it[Keys.EQUALIZER_PRESET] = preset
            it[stringPreferencesKey("equalizer_gains")] = str
        }
    }

    /**
     * Merges restored playlists in a single DataStore transaction instead of N sequential writes.
     */
    suspend fun restorePlaylists(playlists: List<com.freedom.player.core.data.model.CustomPlaylist>) {
        if (playlists.isEmpty()) return
        val current = getUserPlaylists().toMutableList()
        val byId = current.associateBy { it.id }.toMutableMap()
        playlists.forEach { byId[it.id] = it }
        val merged = byId.values.toList()
        context.dataStore.edit { it[Keys.USER_PLAYLISTS] = json.encodeToString(merged) }
    }

    suspend fun getAllBookmarks(): Map<String, List<Bookmark>> {
        checkAndMigrateLegacyData()
        return dbHelper.getAllBookmarks()
    }

    suspend fun restoreBookmarks(bookmarks: Map<String, List<Bookmark>>) {
        dbHelper.restoreBookmarks(bookmarks)
    }

    suspend fun restoreWatchStates(states: Map<String, WatchState>) {
        val localOnly = states.filterKeys { !isNetworkPath(it) }
        cachedWatchStates = localOnly.toMutableMap()
        dbHelper.restoreWatchStates(localOnly)
        _watchStatesFlow.value = localOnly
    }

    /**
     * Reads all initial browser preferences in a single batch so callers can pre-load them
     * on Dispatchers.IO before first Compose composition.
     */
    fun getBrowserStartupPrefsSync(): BrowserStartupPrefs {
        return BrowserStartupPrefs(
            hasCompletedOnboarding = hasCompletedOnboarding(),
            activeBrowserFolder = getActiveBrowserFolder(),
            activeBrowserTab = getActiveBrowserTab(),
            folderIsListView = getFolderViewTypeSync(),
            globalVideoIsListView = getGlobalVideoViewTypeSync(),
            perFolderViewTypeMap = getPerFolderViewTypeMapSync(),
            folderGroupBy = getFolderGroupBySync(),
            globalVideoGroupBy = getGlobalVideoGroupBySync(),
            perFolderGroupMap = getPerFolderGroupMapSync(),
            folderColumnCount = getFolderColumnCountSync(),
            globalVideoColumnCount = getGlobalVideoColumnCountSync(),
            perFolderColumnCountMap = getPerFolderColumnCountMapSync(),
            folderSort = getFolderSortSync(),
            globalVideoSort = getGlobalVideoSortSync(),
            perFolderSortMap = getPerFolderSortMapSync(),
            unplayedCounts = getFastUnplayedCounts(),
            lastPlayedPath = getFastLastPlayedPath(),
            lastPlayedTitle = getFastLastPlayedTitle()
        )
    }
}

/**
 * Immutable snapshot of browser startup preferences pre-loaded off the main thread.
 */
data class BrowserStartupPrefs(
    val hasCompletedOnboarding: Boolean,
    val activeBrowserFolder: Triple<String?, String, String>,
    val activeBrowserTab: Int,
    val folderIsListView: Boolean,
    val globalVideoIsListView: Boolean,
    val perFolderViewTypeMap: Map<String, Boolean>,
    val folderGroupBy: Pair<String, Boolean>,
    val globalVideoGroupBy: Pair<String, Boolean>,
    val perFolderGroupMap: Map<String, FolderGroupPref>,
    val folderColumnCount: Int,
    val globalVideoColumnCount: Int,
    val perFolderColumnCountMap: Map<String, Int>,
    val folderSort: Pair<String, Boolean>,
    val globalVideoSort: Pair<String, Boolean>,
    val perFolderSortMap: Map<String, FolderSortPref>,
    val unplayedCounts: Map<String, Int>,
    val lastPlayedPath: String?,
    val lastPlayedTitle: String?
)


