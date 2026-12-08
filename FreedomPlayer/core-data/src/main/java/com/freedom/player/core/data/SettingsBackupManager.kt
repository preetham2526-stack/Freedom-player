package com.freedom.player.core.data

import android.content.Context
import android.net.Uri
import kotlinx.serialization.Serializable
import kotlinx.serialization.encodeToString
import kotlinx.serialization.json.Json
import java.io.BufferedReader
import java.io.InputStreamReader
import java.text.SimpleDateFormat
import java.util.*

/**
 * Preferences payload capturing all Library, Browser, Folder, and Video screen settings.
 */
@Serializable
data class LibraryPreferencesPayload(
    val folderViewTypeIsList: Boolean = false,
    val globalVideoViewTypeIsList: Boolean = false,
    val folderColumnCount: Int = 3,
    val globalVideoColumnCount: Int = 2,
    val folderSortMode: String = "Title",
    val folderSortAscending: Boolean = true,
    val globalVideoSortMode: String = "Title",
    val globalVideoSortAscending: Boolean = true,
    val folderGroupBy: String = "Do not group files",
    val folderGroupByAscending: Boolean = false,
    val globalVideoGroupBy: String = "Do not group files",
    val globalVideoGroupByAscending: Boolean = false,
    val perFolderSort: Map<String, FolderSortPref> = emptyMap(),
    val perFolderViewType: Map<String, Boolean> = emptyMap(),
    val perFolderGroup: Map<String, FolderGroupPref> = emptyMap(),
    val perFolderColumnCount: Map<String, Int> = emptyMap(),
    val favoriteFolders: Set<String> = emptySet(),
    val favoriteFiles: Set<String> = emptySet()
)

/**
 * Versioned schema for portable Settings backups across devices and app versions.
 * Schema v2 encapsulates AppSettings, LibraryPreferencesPayload, and optional user bookmarks & watch states.
 */
@Serializable
data class FreedomBackupPayload(
    val app: String = "FreedomPlayer",
    val schemaVersion: Int = 2,
    val exportedAt: Long = System.currentTimeMillis(),
    val appVersion: String = "1.0",
    val settings: AppSettings,
    val libraryPreferences: LibraryPreferencesPayload? = null,
    val bookmarks: Map<String, List<Bookmark>>? = null,
    val watchStates: Map<String, WatchState>? = null,
    val playlists: List<com.freedom.player.core.data.model.CustomPlaylist>? = null,
    val playerBrightness: Float? = null,
    val quickSettingsJson: String? = null
)

/**
 * Result returned from importFromJson, supporting backward compatibility with Schema v1 and v2.
 */
data class BackupImportResult(
    val settings: AppSettings,
    val libraryPreferences: LibraryPreferencesPayload? = null,
    val bookmarks: Map<String, List<Bookmark>>? = null,
    val watchStates: Map<String, WatchState>? = null,
    val playlists: List<com.freedom.player.core.data.model.CustomPlaylist>? = null,
    val playerBrightness: Float? = null,
    val quickSettingsJson: String? = null,
    val schemaVersion: Int = 1
)

/**
 * Lightweight summary of a backup payload for UI display without rendering raw JSON.
 */
data class BackupSummary(
    val schemaVersion: Int,
    val presetCount: Int,
    val hasLibraryPreferences: Boolean,
    val bookmarkFileCount: Int,
    val bookmarkTotalCount: Int,
    val watchHistoryCount: Int,
    val playlistCount: Int,
    val sizeBytes: Int,
    val hasQuickSettings: Boolean = false
)

object SettingsBackupManager {

    private val json = Json {
        prettyPrint = true
        ignoreUnknownKeys = true
        encodeDefaults = true
        allowSpecialFloatingPointValues = true
    }

    fun generateFileName(): String {
        val date = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        return "FreedomPlayer_Settings_$date.json"
    }

    private fun normalizeLayouts(settings: AppSettings): AppSettings {
        val normalizedActive = settings.customStudioLayout?.withEnforcedIndestructibles()
        val normalizedPresets = settings.savedStudioPresets.map { preset ->
            preset.copy(config = preset.config.withEnforcedIndestructibles())
        }
        return settings.copy(
            customStudioLayout = normalizedActive ?: settings.customStudioLayout,
            savedStudioPresets = normalizedPresets
        )
    }

    fun exportToJson(
        settings: AppSettings,
        libraryPreferences: LibraryPreferencesPayload? = null,
        bookmarks: Map<String, List<Bookmark>>? = null,
        watchStates: Map<String, WatchState>? = null,
        playlists: List<com.freedom.player.core.data.model.CustomPlaylist>? = null,
        playerBrightness: Float? = null,
        quickSettingsJson: String? = null
    ): String {
        val normalizedSettings = normalizeLayouts(settings)
        val payload = FreedomBackupPayload(
            settings = normalizedSettings,
            libraryPreferences = libraryPreferences,
            bookmarks = bookmarks,
            watchStates = watchStates,
            playlists = playlists,
            playerBrightness = playerBrightness,
            quickSettingsJson = quickSettingsJson
        )
        return json.encodeToString(payload)
    }

    fun importFromJson(rawJson: String): Result<BackupImportResult> = runCatching {
        val trimmed = rawJson.trim()
        if (trimmed.isEmpty()) {
            throw IllegalArgumentException("Settings JSON cannot be empty")
        }

        // Try decoding versioned payload first
        val payloadResult = runCatching { json.decodeFromString<FreedomBackupPayload>(trimmed) }
        if (payloadResult.isSuccess) {
            val payload = payloadResult.getOrThrow()
            if (payload.app.equals("FreedomPlayer", ignoreCase = true)) {
                return@runCatching BackupImportResult(
                    settings = normalizeLayouts(payload.settings),
                    libraryPreferences = payload.libraryPreferences,
                    bookmarks = payload.bookmarks,
                    watchStates = payload.watchStates,
                    playlists = payload.playlists,
                    playerBrightness = payload.playerBrightness,
                    quickSettingsJson = payload.quickSettingsJson,
                    schemaVersion = payload.schemaVersion
                )
            }
        }

        // Fallback: try direct AppSettings decoding for backward compatibility with Schema v1 or raw settings
        val fallbackSettings = json.decodeFromString<AppSettings>(trimmed)
        BackupImportResult(settings = normalizeLayouts(fallbackSettings), schemaVersion = 1)
    }

    fun summarize(result: BackupImportResult, sizeBytes: Int = 0): BackupSummary {
        val bookmarkFiles = result.bookmarks?.size ?: 0
        val bookmarkTotals = result.bookmarks?.values?.sumOf { it.size } ?: 0
        return BackupSummary(
            schemaVersion = result.schemaVersion,
            presetCount = result.settings.savedStudioPresets.size,
            hasLibraryPreferences = result.libraryPreferences != null,
            bookmarkFileCount = bookmarkFiles,
            bookmarkTotalCount = bookmarkTotals,
            watchHistoryCount = result.watchStates?.size ?: 0,
            playlistCount = result.playlists?.size ?: 0,
            sizeBytes = sizeBytes,
            hasQuickSettings = !result.quickSettingsJson.isNullOrBlank()
        )
    }

    fun writeToUri(context: Context, uri: Uri, content: String): Boolean {
        return runCatching {
            context.contentResolver.openOutputStream(uri)?.use { os ->
                os.write(content.toByteArray(Charsets.UTF_8))
                os.flush()
            }
            true
        }.getOrDefault(false)
    }

    fun readFromUri(context: Context, uri: Uri): String? {
        return runCatching {
            context.contentResolver.openInputStream(uri)?.use { inputStream ->
                BufferedReader(InputStreamReader(inputStream, Charsets.UTF_8)).use { reader ->
                    reader.readText()
                }
            }
        }.getOrNull()
    }
}
