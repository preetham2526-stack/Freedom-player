package com.freedom.player.feature.browser

import android.content.Context
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import com.freedom.player.core.data.WatchState

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.encodeToString

/** One physical storage volume Copy to/Cut to can target. [volumeName] is the exact
 *  string MediaStore itself uses (from MediaStore.getExternalVolumeNames) — pass it
 *  straight through to MediaStore.Video.Media.getContentUri() for volume-scoped queries
 *  and inserts, don't try to re-derive it from a path. */
data class StorageVolumeInfo(val volumeName: String, val label: String, val isRemovable: Boolean)

@Serializable
data class MediaFolder(
    val id: String,
    val name: String,
    val videoCount: Int,
    val relativePath: String,
    val storageLabel: String? = null,
    val dateModifiedMs: Long = 0L
)

data class MediaFile(
    val id: Long,
    val name: String,
    val uri: Uri,
    val path: String,
    val durationMillis: Long,
    val sizeBytes: Long,
    val dateAddedMs: Long,
    val dateModifiedMs: Long,
    val dateTakenMs: Long = 0L,
    val width: Int = 0,
    val height: Int = 0,
    val orientation: Int = 0
) {
    val isPortrait: Boolean
        get() {
            if (width <= 0 || height <= 0) return false
            return if (orientation == 90 || orientation == 270) {
                width >= height
            } else {
                height > width
            }
        }
}

class MediaStoreRepository(private val context: Context) {

    private val fastPrefs by lazy {
        context.getSharedPreferences("freedom_fast_settings", Context.MODE_PRIVATE)
    }
    private val json by lazy { Json { ignoreUnknownKeys = true } }

    /** Synchronously loads the cached folder list from fastPrefs for 0ms frame-0 rendering. */
    fun getFastFolders(): List<MediaFolder> {
        val raw = fastPrefs.getString("cached_media_folders_json", null) ?: return emptyList()
        return runCatching { json.decodeFromString<List<MediaFolder>>(raw) }.getOrDefault(emptyList())
    }

    /** Persists the latest folder list to fastPrefs for subsequent instant cold starts. */
    fun saveFastFolders(folders: List<MediaFolder>) {
        if (folders.isEmpty()) return
        val encoded = runCatching { json.encodeToString(folders) }.getOrNull() ?: return
        fastPrefs.edit().putString("cached_media_folders_json", encoded).apply()
    }

    /** Internal storage always first, then any SD card / secondary volumes actually
     *  present — used to populate the Copy to/Cut to storage picker and display tags. */
    fun listStorageVolumes(): List<StorageVolumeInfo> {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.Q) {
            return listOf(StorageVolumeInfo(MediaStore.VOLUME_EXTERNAL, "Internal Storage", false))
        }
        val storageManager = context.getSystemService(Context.STORAGE_SERVICE) as? android.os.storage.StorageManager
        val storageVolumes = storageManager?.storageVolumes ?: emptyList()

        val names = runCatching { MediaStore.getExternalVolumeNames(context) }.getOrNull()
        if (names.isNullOrEmpty()) {
            return listOf(StorageVolumeInfo(MediaStore.VOLUME_EXTERNAL, "Internal Storage", false))
        }
        return names
            .map { name ->
                val isPrimary = name == MediaStore.VOLUME_EXTERNAL_PRIMARY
                val matchedVol = storageVolumes.find { vol ->
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                        vol.mediaStoreVolumeName == name
                    } else {
                        if (isPrimary) vol.isPrimary else vol.uuid?.equals(name, ignoreCase = true) == true
                    }
                }
                val desc = matchedVol?.getDescription(context)
                val label = if (isPrimary) {
                    "Internal Storage"
                } else if (!desc.isNullOrBlank()) {
                    if (desc.contains("usb", ignoreCase = true) || desc.contains("otg", ignoreCase = true)) "USB"
                    else if (desc.contains("sd", ignoreCase = true)) "SD Card"
                    else desc
                } else if (name.contains("usb", ignoreCase = true) || name.contains("otg", ignoreCase = true)) {
                    "USB"
                } else {
                    "SD Card"
                }
                StorageVolumeInfo(
                    volumeName = name,
                    label = label,
                    isRemovable = matchedVol?.isRemovable ?: !isPrimary
                )
            }
            .sortedBy { it.volumeName != MediaStore.VOLUME_EXTERNAL_PRIMARY }
    }

    suspend fun getFoldersWithVideos(volumeName: String? = null, showHiddenFiles: Boolean = true): List<MediaFolder> = withContext(Dispatchers.IO) {
        val folders = mutableMapOf<String, MediaFolder>()
        val projection = arrayOf(
            MediaStore.Video.Media.BUCKET_ID,
            MediaStore.Video.Media.BUCKET_DISPLAY_NAME,
            MediaStore.Video.Media.DATA,
            MediaStore.Video.Media.DATE_MODIFIED,
            MediaStore.Video.Media.DATE_ADDED
        )

        val volumes = if (volumeName != null) {
            listOf(StorageVolumeInfo(volumeName, "Selected Volume", false))
        } else {
            listStorageVolumes()
        }

        for (vol in volumes) {
            val contentUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && vol.volumeName != MediaStore.VOLUME_EXTERNAL) {
                MediaStore.Video.Media.getContentUri(vol.volumeName)
            } else {
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            }

            val query = runCatching {
                context.contentResolver.query(
                    contentUri,
                    projection, null, null, "${MediaStore.Video.Media.DATE_ADDED} DESC"
                )
            }.getOrNull()

            query?.use { cursor ->
                val bucketIdColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.BUCKET_ID)
                val bucketNameColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.BUCKET_DISPLAY_NAME)
                val dataColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATA)
                val dateModCol = cursor.getColumnIndex(MediaStore.Video.Media.DATE_MODIFIED)
                val dateAddCol = cursor.getColumnIndex(MediaStore.Video.Media.DATE_ADDED)

                while (cursor.moveToNext()) {
                    val bucketId = cursor.getString(bucketIdColumn) ?: continue
                    val rawBucketName = cursor.getString(bucketNameColumn)
                    val bucketName = if (rawBucketName.isNullOrBlank() || rawBucketName.equals("Unknown", ignoreCase = true)) {
                        if (vol.isRemovable) (vol.label ?: "SD Card") else "Internal Storage"
                    } else {
                        rawBucketName
                    }
                    val dataPath = cursor.getString(dataColumn) ?: ""

                    if (!showHiddenFiles) {
                        val isHidden = bucketName.startsWith(".") || dataPath.contains("/.") || dataPath.split("/").any { it.startsWith(".") && it.isNotEmpty() }
                        if (isHidden) continue
                    }

                    val relPath = getRelativePath(dataPath)
                    val label = if (vol.isRemovable) vol.label else null

                    val dateModSec = if (dateModCol >= 0) cursor.getLong(dateModCol) else 0L
                    val dateAddSec = if (dateAddCol >= 0) cursor.getLong(dateAddCol) else 0L
                    val videoDateMs = maxOf(dateModSec, dateAddSec) * 1000L

                    val existing = folders[bucketId]
                    if (existing == null) {
                        folders[bucketId] = MediaFolder(
                            id = bucketId,
                            name = bucketName,
                            videoCount = 1,
                            relativePath = relPath,
                            storageLabel = label,
                            dateModifiedMs = videoDateMs
                        )
                    } else {
                        folders[bucketId] = existing.copy(
                            videoCount = existing.videoCount + 1,
                            dateModifiedMs = maxOf(existing.dateModifiedMs, videoDateMs)
                        )
                    }
                }
            }
        }
        val result = folders.values.toList()
        if (result.isNotEmpty()) {
            saveFastFolders(result)
        }
        return@withContext result
    }

    /**
     * Single-pass aggregated query to compute unplayed video counts per folder.
     * Eliminates N separate ContentResolver queries on cold launch, reducing startup
     * unplayed calculation from ~500ms down to ~5ms.
     */
    suspend fun getFolderUnplayedCounts(
        allWatchStates: Map<String, WatchState>,
        showHiddenFiles: Boolean = true
    ): Map<String, Int> = withContext(Dispatchers.IO) {
        val counts = mutableMapOf<String, Int>()
        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.BUCKET_ID,
            MediaStore.Video.Media.DATA
        )

        val volumes = listStorageVolumes()
        val seenIds = mutableSetOf<Long>()

        for (vol in volumes) {
            val contentUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && vol.volumeName != MediaStore.VOLUME_EXTERNAL) {
                MediaStore.Video.Media.getContentUri(vol.volumeName)
            } else {
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            }

            val query = runCatching {
                context.contentResolver.query(
                    contentUri,
                    projection, null, null, null
                )
            }.getOrNull()

            query?.use { cursor ->
                val idColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val bucketIdColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.BUCKET_ID)
                val dataColumn = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATA)

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idColumn)
                    if (!seenIds.add(id)) continue

                    val bucketId = cursor.getString(bucketIdColumn) ?: continue
                    val dataPath = cursor.getString(dataColumn) ?: ""

                    if (!showHiddenFiles) {
                        val isHidden = dataPath.contains("/.") || dataPath.split("/").any { it.startsWith(".") && it.isNotEmpty() }
                        if (isHidden) continue
                    }

                    val ws = allWatchStates[dataPath]
                    val isUnplayed = ws == null || (!ws.isFinished && ws.positionMs == 0L)
                    if (isUnplayed) {
                        counts[bucketId] = (counts[bucketId] ?: 0) + 1
                    }
                }
            }
        }
        counts
    }

    suspend fun getVideosInFolder(folderId: String, showHiddenFiles: Boolean = true): List<MediaFile> = withContext(Dispatchers.IO) {
        val files = mutableListOf<MediaFile>()
        val projection = arrayOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.DATA,
            MediaStore.Video.Media.DATE_ADDED,
            MediaStore.Video.Media.DATE_MODIFIED,
            MediaStore.Video.Media.DATE_TAKEN,
            MediaStore.Video.Media.WIDTH,
            MediaStore.Video.Media.HEIGHT
        )

        val selection = if (folderId == "all") null else "${MediaStore.Video.Media.BUCKET_ID} = ?"
        val selectionArgs = if (folderId == "all") null else arrayOf(folderId)

        val volumes = listStorageVolumes()
        val seenIds = mutableSetOf<Long>()

        for (vol in volumes) {
            val contentUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && vol.volumeName != MediaStore.VOLUME_EXTERNAL) {
                MediaStore.Video.Media.getContentUri(vol.volumeName)
            } else {
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            }

            val query = runCatching {
                context.contentResolver.query(
                    contentUri,
                    projection, selection, selectionArgs, "${MediaStore.Video.Media.DATE_ADDED} DESC"
                )
            }.getOrNull()

            query?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                val durCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                val dataCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATA)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
                val dateModifiedCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_MODIFIED)
                val dateTakenCol = cursor.getColumnIndex(MediaStore.Video.Media.DATE_TAKEN)
                val widthCol = cursor.getColumnIndex(MediaStore.Video.Media.WIDTH)
                val heightCol = cursor.getColumnIndex(MediaStore.Video.Media.HEIGHT)
                val orientCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Video.Media.ORIENTATION)
                } else -1

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    val fileName = cursor.getString(nameCol) ?: "Unknown"
                    val dataPath = cursor.getString(dataCol) ?: ""

                    if (!showHiddenFiles) {
                        val isHidden = fileName.startsWith(".") || dataPath.contains("/.")
                        if (isHidden) continue
                    }

                    if (seenIds.add(id)) {
                        val uri = Uri.withAppendedPath(contentUri, id.toString())
                        val addedMs = cursor.getLong(dateCol) * 1000
                        val takenMs = if (dateTakenCol >= 0 && !cursor.isNull(dateTakenCol)) {
                            val t = cursor.getLong(dateTakenCol)
                            if (t > 0) t else addedMs
                        } else addedMs
                        val width = if (widthCol >= 0 && !cursor.isNull(widthCol)) cursor.getInt(widthCol) else 0
                        val height = if (heightCol >= 0 && !cursor.isNull(heightCol)) cursor.getInt(heightCol) else 0
                        val orientation = if (orientCol >= 0 && !cursor.isNull(orientCol)) cursor.getInt(orientCol) else 0

                        files.add(
                            MediaFile(
                                id = id,
                                name = fileName,
                                uri = uri,
                                path = dataPath,
                                durationMillis = cursor.getLong(durCol),
                                sizeBytes = cursor.getLong(sizeCol),
                                dateAddedMs = addedMs,
                                dateModifiedMs = cursor.getLong(dateModifiedCol) * 1000,
                                dateTakenMs = takenMs,
                                width = width,
                                height = height,
                                orientation = orientation
                            )
                        )
                    }
                }
            }
        }
        return@withContext files
    }

    // Reverse lookup for "play next video" — MainActivity only carries the currently
    // playing file's path (Screen.Player), not which folder it was opened from, so this
    // derives the folder purely from the file itself rather than threading a folderId
    // through every navigation path that can start playback (browser tap, "last played"
    // FAB, resume dialog, etc).
    suspend fun getFolderIdForPath(path: String): String? = withContext(Dispatchers.IO) {
        val projection = arrayOf(MediaStore.Video.Media.BUCKET_ID)
        val selection = "${MediaStore.Video.Media.DATA} = ?"
        val selectionArgs = arrayOf(path)

        // 1. Try across all active storage volumes (internal storage, SD card, USB)
        val volumes = listStorageVolumes()
        for (vol in volumes) {
            val contentUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && vol.volumeName != MediaStore.VOLUME_EXTERNAL) {
                MediaStore.Video.Media.getContentUri(vol.volumeName)
            } else {
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            }
            val query = runCatching {
                context.contentResolver.query(
                    contentUri,
                    projection, selection, selectionArgs, null
                )
            }.getOrNull()
            query?.use { cursor ->
                val bucketCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.BUCKET_ID)
                if (cursor.moveToFirst()) return@withContext cursor.getString(bucketCol)
            }
        }

        // 2. Filesystem fallback: MediaStore derives BUCKET_ID from the parent path
        return@withContext runCatching {
            val parentPath = java.io.File(path).parentFile?.absolutePath
            parentPath?.lowercase()?.hashCode()?.toString()
        }.getOrNull()
    }

    suspend fun getVideosForPaths(paths: Collection<String>): Map<String, MediaFile> = withContext(Dispatchers.IO) {
        if (paths.isEmpty()) return@withContext emptyMap()
        val files = mutableMapOf<String, MediaFile>()
        val projection = mutableListOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.DATA,
            MediaStore.Video.Media.DATE_ADDED,
            MediaStore.Video.Media.DATE_MODIFIED,
            MediaStore.Video.Media.DATE_TAKEN,
            MediaStore.Video.Media.WIDTH,
            MediaStore.Video.Media.HEIGHT
        ).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Video.Media.ORIENTATION)
            }
        }.toTypedArray()

        val volumes = listStorageVolumes()
        for (vol in volumes) {
            val contentUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && vol.volumeName != MediaStore.VOLUME_EXTERNAL) {
                MediaStore.Video.Media.getContentUri(vol.volumeName)
            } else {
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            }

            paths.chunked(50).forEach { chunk ->
                val placeholders = chunk.joinToString(",") { "?" }
                val selection = "${MediaStore.Video.Media.DATA} IN ($placeholders)"
                val selectionArgs = chunk.toTypedArray()

                val query = runCatching {
                    context.contentResolver.query(
                        contentUri,
                        projection,
                        selection,
                        selectionArgs,
                        null
                    )
                }.getOrNull()

                query?.use { cursor ->
                    val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                    val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                    val durCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                    val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                    val dataCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATA)
                    val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
                    val dateModifiedCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_MODIFIED)
                    val dateTakenCol = cursor.getColumnIndex(MediaStore.Video.Media.DATE_TAKEN)
                    val widthCol = cursor.getColumnIndex(MediaStore.Video.Media.WIDTH)
                    val heightCol = cursor.getColumnIndex(MediaStore.Video.Media.HEIGHT)
                    val orientCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        cursor.getColumnIndex(MediaStore.Video.Media.ORIENTATION)
                    } else -1

                    while (cursor.moveToNext()) {
                        val id = cursor.getLong(idCol)
                        val fileName = cursor.getString(nameCol) ?: "Unknown"
                        val dataPath = cursor.getString(dataCol) ?: ""
                        val uri = Uri.withAppendedPath(contentUri, id.toString())
                        val addedMs = cursor.getLong(dateCol) * 1000
                        val takenMs = if (dateTakenCol >= 0 && !cursor.isNull(dateTakenCol)) {
                            val t = cursor.getLong(dateTakenCol)
                            if (t > 0) t else addedMs
                        } else addedMs
                        val width = if (widthCol >= 0 && !cursor.isNull(widthCol)) cursor.getInt(widthCol) else 0
                        val height = if (heightCol >= 0 && !cursor.isNull(heightCol)) cursor.getInt(heightCol) else 0
                        val orientation = if (orientCol >= 0 && !cursor.isNull(orientCol)) cursor.getInt(orientCol) else 0

                        files[dataPath] = MediaFile(
                            id = id,
                            name = fileName,
                            uri = uri,
                            path = dataPath,
                            durationMillis = cursor.getLong(durCol),
                            sizeBytes = cursor.getLong(sizeCol),
                            dateAddedMs = addedMs,
                            dateTakenMs = takenMs,
                            dateModifiedMs = cursor.getLong(dateModifiedCol) * 1000,
                            width = width,
                            height = height,
                            orientation = orientation
                        )
                    }
                }
            }
        }
        files
    }

    suspend fun searchAllVideos(query: String): List<MediaFile> = withContext(Dispatchers.IO) {
        if (query.isBlank()) return@withContext emptyList()
        val files = mutableListOf<MediaFile>()
        val projection = mutableListOf(
            MediaStore.Video.Media._ID,
            MediaStore.Video.Media.DISPLAY_NAME,
            MediaStore.Video.Media.DURATION,
            MediaStore.Video.Media.SIZE,
            MediaStore.Video.Media.DATA,
            MediaStore.Video.Media.DATE_ADDED,
            MediaStore.Video.Media.DATE_MODIFIED,
            MediaStore.Video.Media.DATE_TAKEN,
            MediaStore.Video.Media.WIDTH,
            MediaStore.Video.Media.HEIGHT
        ).apply {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                add(MediaStore.Video.Media.ORIENTATION)
            }
        }.toTypedArray()
        val selection = "${MediaStore.Video.Media.DISPLAY_NAME} LIKE ? OR ${MediaStore.Video.Media.DATA} LIKE ?"
        val pattern = "%$query%"
        val selectionArgs = arrayOf(pattern, pattern)
        val volumes = listStorageVolumes()
        val seenIds = mutableSetOf<Long>()

        for (vol in volumes) {
            val contentUri = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q && vol.volumeName != MediaStore.VOLUME_EXTERNAL) {
                MediaStore.Video.Media.getContentUri(vol.volumeName)
            } else {
                MediaStore.Video.Media.EXTERNAL_CONTENT_URI
            }

            val q = runCatching {
                context.contentResolver.query(
                    contentUri,
                    projection,
                    selection,
                    selectionArgs,
                    "${MediaStore.Video.Media.DATE_ADDED} DESC"
                )
            }.getOrNull()

            q?.use { cursor ->
                val idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID)
                val nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME)
                val durCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION)
                val sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE)
                val dataCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATA)
                val dateCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_ADDED)
                val dateModifiedCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DATE_MODIFIED)
                val dateTakenCol = cursor.getColumnIndex(MediaStore.Video.Media.DATE_TAKEN)
                val widthCol = cursor.getColumnIndex(MediaStore.Video.Media.WIDTH)
                val heightCol = cursor.getColumnIndex(MediaStore.Video.Media.HEIGHT)
                val orientCol = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    cursor.getColumnIndex(MediaStore.Video.Media.ORIENTATION)
                } else -1

                while (cursor.moveToNext()) {
                    val id = cursor.getLong(idCol)
                    if (seenIds.add(id)) {
                        val uri = Uri.withAppendedPath(contentUri, id.toString())
                        val addedMs = cursor.getLong(dateCol) * 1000
                        val takenMs = if (dateTakenCol >= 0 && !cursor.isNull(dateTakenCol)) {
                            val t = cursor.getLong(dateTakenCol)
                            if (t > 0) t else addedMs
                        } else addedMs
                        val width = if (widthCol >= 0 && !cursor.isNull(widthCol)) cursor.getInt(widthCol) else 0
                        val height = if (heightCol >= 0 && !cursor.isNull(heightCol)) cursor.getInt(heightCol) else 0
                        val orientation = if (orientCol >= 0 && !cursor.isNull(orientCol)) cursor.getInt(orientCol) else 0

                        files.add(
                            MediaFile(
                                id = id,
                                name = cursor.getString(nameCol) ?: "Unknown",
                                uri = uri,
                                path = cursor.getString(dataCol) ?: "",
                                durationMillis = cursor.getLong(durCol),
                                sizeBytes = cursor.getLong(sizeCol),
                                dateAddedMs = addedMs,
                                dateModifiedMs = cursor.getLong(dateModifiedCol) * 1000,
                                dateTakenMs = takenMs,
                                width = width,
                                height = height,
                                orientation = orientation
                            )
                        )
                    }
                }
            }
        }
        return@withContext files
    }

    fun getVolumeRootDir(volume: StorageVolumeInfo): java.io.File {
        if (!volume.isRemovable || volume.volumeName == MediaStore.VOLUME_EXTERNAL_PRIMARY) {
            return Environment.getExternalStorageDirectory()
        }
        val storageManager = context.getSystemService(Context.STORAGE_SERVICE) as? android.os.storage.StorageManager
        val storageVolumes = storageManager?.storageVolumes ?: emptyList()
        val matched = storageVolumes.find { vol ->
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                vol.mediaStoreVolumeName == volume.volumeName
            } else {
                vol.uuid?.equals(volume.volumeName, ignoreCase = true) == true
            }
        }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            matched?.directory?.let { return it }
        }
        val fallback = java.io.File("/storage/${volume.volumeName}")
        if (fallback.exists()) return fallback
        return Environment.getExternalStorageDirectory()
    }

    fun listDeviceDirectories(parentDir: java.io.File): List<java.io.File> {
        val directList = runCatching {
            parentDir.listFiles()
                ?.filter { it.isDirectory && !it.name.startsWith(".") }
                ?.sortedBy { it.name.lowercase() }
                ?: emptyList()
        }.getOrDefault(emptyList())

        if (directList.isNotEmpty()) {
            return directList
        }

        // Fallback for Scoped Storage if direct File.listFiles() was blocked or returned empty on storage root:
        // We ensure standard user-facing top-level media directories are accessible, plus any known MediaStore folder paths
        val standardTopDirs = if (parentDir.absolutePath == Environment.getExternalStorageDirectory().absolutePath) {
            listOf(
                Environment.DIRECTORY_MOVIES,
                Environment.DIRECTORY_DOWNLOADS,
                Environment.DIRECTORY_DCIM,
                Environment.DIRECTORY_PICTURES,
                "Videos"
            ).map { java.io.File(parentDir, it) }.filter { it.exists() || it.mkdirs() }
        } else {
            emptyList()
        }

        return (directList + standardTopDirs).distinctBy { it.absolutePath }.sortedBy { it.name.lowercase() }
    }


    private fun getRelativePath(absolutePath: String): String {
        val storageRoot = Environment.getExternalStorageDirectory().absolutePath
        val relative = if (absolutePath.startsWith(storageRoot)) {
            absolutePath.removePrefix(storageRoot).removePrefix("/")
        } else if (absolutePath.startsWith("/storage/")) {
            val afterStorage = absolutePath.removePrefix("/storage/")
            afterStorage.substringAfter("/", "")
        } else {
            absolutePath.removePrefix("/")
        }
        return relative.substringBeforeLast("/", "").let {
            if (it.isNotEmpty()) "$it/" else ""
        }
    }
}
