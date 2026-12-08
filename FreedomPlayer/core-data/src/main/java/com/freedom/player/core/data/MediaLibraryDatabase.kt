package com.freedom.player.core.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper

/**
 * Checks whether a URI/path points to an external or remote network stream.
 */
fun isNetworkPath(path: String?): Boolean {
    if (path.isNullOrBlank()) return false
    val lower = path.lowercase()
    return lower.startsWith("http://") ||
           lower.startsWith("https://") ||
           lower.startsWith("smb://") ||
           lower.startsWith("webdav://") ||
           lower.startsWith("webdavs://") ||
           lower.startsWith("rtsp://") ||
           lower.startsWith("rtmp://") ||
           lower.startsWith("ftp://") ||
           lower.startsWith("ftps://")
}

/**
 * ACID-compliant SQLite relational database for high-frequency media playback data.
 * Replaces monolithic JSON serialization on Android DataStore Preferences (FP-P0-02).
 * Provides indexed lookups on media_path, sub-millisecond atomic updates, and
 * eliminates GC spikes and disk thrashing during playback auto-save cycles.
 */
class MediaLibraryDatabase private constructor(context: Context) : SQLiteOpenHelper(
    context.applicationContext,
    DATABASE_NAME,
    null,
    DATABASE_VERSION
) {
    companion object {
        private const val DATABASE_NAME = "freedom_media_library.db"
        private const val DATABASE_VERSION = 1

        private const val TABLE_WATCH_STATES = "watch_states"
        private const val COL_MEDIA_PATH = "media_path"
        private const val COL_POSITION_MS = "position_ms"
        private const val COL_DURATION_MS = "duration_ms"
        private const val COL_IS_FINISHED = "is_finished"
        private const val COL_LAST_PLAYED_AT = "last_played_at_ms"
        private const val COL_RESUME_PREF = "resume_preference"
        private const val COL_SUBTITLE_PATH = "last_subtitle_path"

        private const val TABLE_BOOKMARKS = "bookmarks"
        private const val COL_BOOKMARK_ID = "id"
        private const val COL_BOOKMARK_MEDIA_PATH = "media_path"
        private const val COL_BOOKMARK_POS_MS = "position_ms"
        private const val COL_BOOKMARK_NOTE = "note"
        private const val COL_BOOKMARK_CREATED_AT = "created_at_ms"

        private const val TABLE_CUSTOM_CHAPTERS = "custom_chapters"
        private const val COL_CHAPTER_ID = "id"
        private const val COL_CHAPTER_MEDIA_PATH = "media_path"
        private const val COL_CHAPTER_TIME_MS = "time_ms"
        private const val COL_CHAPTER_TITLE = "title"
        private const val COL_CHAPTER_CREATED_AT = "created_at_ms"

        @Volatile
        private var instance: MediaLibraryDatabase? = null

        fun getInstance(context: Context): MediaLibraryDatabase {
            return instance ?: synchronized(this) {
                instance ?: MediaLibraryDatabase(context).also { instance = it }
            }
        }
    }

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_WATCH_STATES (
                $COL_MEDIA_PATH TEXT PRIMARY KEY NOT NULL,
                $COL_POSITION_MS INTEGER NOT NULL DEFAULT 0,
                $COL_DURATION_MS INTEGER NOT NULL DEFAULT 0,
                $COL_IS_FINISHED INTEGER NOT NULL DEFAULT 0,
                $COL_LAST_PLAYED_AT INTEGER NOT NULL DEFAULT 0,
                $COL_RESUME_PREF TEXT NOT NULL DEFAULT 'ALWAYS_ASK',
                $COL_SUBTITLE_PATH TEXT
            );
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_BOOKMARKS (
                $COL_BOOKMARK_ID TEXT PRIMARY KEY NOT NULL,
                $COL_BOOKMARK_MEDIA_PATH TEXT NOT NULL,
                $COL_BOOKMARK_POS_MS INTEGER NOT NULL DEFAULT 0,
                $COL_BOOKMARK_NOTE TEXT NOT NULL DEFAULT '',
                $COL_BOOKMARK_CREATED_AT INTEGER NOT NULL DEFAULT 0
            );
            """.trimIndent()
        )

        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_CUSTOM_CHAPTERS (
                $COL_CHAPTER_ID TEXT PRIMARY KEY NOT NULL,
                $COL_CHAPTER_MEDIA_PATH TEXT NOT NULL,
                $COL_CHAPTER_TIME_MS INTEGER NOT NULL DEFAULT 0,
                $COL_CHAPTER_TITLE TEXT NOT NULL DEFAULT '',
                $COL_CHAPTER_CREATED_AT INTEGER NOT NULL DEFAULT 0
            );
            """.trimIndent()
        )

        db.execSQL("CREATE INDEX IF NOT EXISTS idx_bookmarks_media_path ON $TABLE_BOOKMARKS($COL_BOOKMARK_MEDIA_PATH);")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_custom_chapters_media_path ON $TABLE_CUSTOM_CHAPTERS($COL_CHAPTER_MEDIA_PATH);")
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_watch_last_played ON $TABLE_WATCH_STATES($COL_LAST_PLAYED_AT);")
    }

    override fun onOpen(db: SQLiteDatabase) {
        super.onOpen(db)
        db.execSQL(
            """
            CREATE TABLE IF NOT EXISTS $TABLE_CUSTOM_CHAPTERS (
                $COL_CHAPTER_ID TEXT PRIMARY KEY NOT NULL,
                $COL_CHAPTER_MEDIA_PATH TEXT NOT NULL,
                $COL_CHAPTER_TIME_MS INTEGER NOT NULL DEFAULT 0,
                $COL_CHAPTER_TITLE TEXT NOT NULL DEFAULT '',
                $COL_CHAPTER_CREATED_AT INTEGER NOT NULL DEFAULT 0
            );
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX IF NOT EXISTS idx_custom_chapters_media_path ON $TABLE_CUSTOM_CHAPTERS($COL_CHAPTER_MEDIA_PATH);")

        // Self-healing: Purge any legacy network stream URLs erroneously inserted into local watch states
        runCatching {
            db.delete(
                TABLE_WATCH_STATES,
                "$COL_MEDIA_PATH LIKE 'http://%' OR $COL_MEDIA_PATH LIKE 'https://%' OR $COL_MEDIA_PATH LIKE 'rtsp://%' OR $COL_MEDIA_PATH LIKE 'rtmp://%' OR $COL_MEDIA_PATH LIKE 'ftp://%' OR $COL_MEDIA_PATH LIKE 'smb://%' OR $COL_MEDIA_PATH LIKE 'webdav://%'",
                null
            )
        }
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Schema migrations for future upgrades
    }

    /* =========================================================================
     * Watch State Operations
     * ========================================================================= */

    fun getWatchState(mediaPath: String): WatchState? {
        if (isNetworkPath(mediaPath)) return null
        val db = readableDatabase
        val cursor: Cursor = db.query(
            TABLE_WATCH_STATES,
            null,
            "$COL_MEDIA_PATH = ?",
            arrayOf(mediaPath),
            null,
            null,
            null
        )
        return cursor.use {
            if (it.moveToFirst()) parseWatchState(it) else null
        }
    }

    fun getAllWatchStates(): MutableMap<String, WatchState> {
        val db = readableDatabase
        val result = mutableMapOf<String, WatchState>()
        val cursor: Cursor = db.query(TABLE_WATCH_STATES, null, null, null, null, null, null)
        cursor.use {
            val pathCol = it.getColumnIndexOrThrow(COL_MEDIA_PATH)
            while (it.moveToNext()) {
                val path = it.getString(pathCol)
                if (isNetworkPath(path)) continue
                val state = parseWatchState(it)
                result[path] = state
            }
        }
        return result
    }

    fun setWatchState(mediaPath: String, state: WatchState) {
        if (isNetworkPath(mediaPath)) return
        val db = writableDatabase
        val values = watchStateToContentValues(mediaPath, state)
        db.insertWithOnConflict(TABLE_WATCH_STATES, null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun setWatchStatesBatch(states: Map<String, WatchState>) {
        val filtered = states.filterKeys { !isNetworkPath(it) }
        if (filtered.isEmpty()) return
        val db = writableDatabase
        db.beginTransaction()
        try {
            for ((path, state) in filtered) {
                val values = watchStateToContentValues(path, state)
                db.insertWithOnConflict(TABLE_WATCH_STATES, null, values, SQLiteDatabase.CONFLICT_REPLACE)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun clearWatchStates() {
        val db = writableDatabase
        db.delete(TABLE_WATCH_STATES, null, null)
    }

    fun clearBookmarks() {
        val db = writableDatabase
        db.delete(TABLE_BOOKMARKS, null, null)
    }

    fun resetAllLastPlayed() {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_LAST_PLAYED_AT, 0L)
        }
        db.update(TABLE_WATCH_STATES, values, null, null)
    }

    fun resetLastPlayed(mediaPath: String) {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_LAST_PLAYED_AT, 0L)
        }
        db.update(TABLE_WATCH_STATES, values, "$COL_MEDIA_PATH = ?", arrayOf(mediaPath))
    }

    fun deleteWatchState(mediaPath: String) {
        val db = writableDatabase
        db.delete(TABLE_WATCH_STATES, "$COL_MEDIA_PATH = ?", arrayOf(mediaPath))
    }

    fun deleteWatchStatesBatch(mediaPaths: List<String>) {
        if (mediaPaths.isEmpty()) return
        val db = writableDatabase
        db.beginTransaction()
        try {
            for (path in mediaPaths) {
                db.delete(TABLE_WATCH_STATES, "$COL_MEDIA_PATH = ?", arrayOf(path))
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun restoreWatchStates(states: Map<String, WatchState>) {
        val filtered = states.filterKeys { !isNetworkPath(it) }
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete(TABLE_WATCH_STATES, null, null)
            for ((path, state) in filtered) {
                val values = watchStateToContentValues(path, state)
                db.insertWithOnConflict(TABLE_WATCH_STATES, null, values, SQLiteDatabase.CONFLICT_REPLACE)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    private fun parseWatchState(cursor: Cursor): WatchState {
        val pos = cursor.getLong(cursor.getColumnIndexOrThrow(COL_POSITION_MS))
        val dur = cursor.getLong(cursor.getColumnIndexOrThrow(COL_DURATION_MS))
        val finished = cursor.getInt(cursor.getColumnIndexOrThrow(COL_IS_FINISHED)) == 1
        val playedAt = cursor.getLong(cursor.getColumnIndexOrThrow(COL_LAST_PLAYED_AT))
        val resumeStr = cursor.getString(cursor.getColumnIndexOrThrow(COL_RESUME_PREF))
        val subPath = cursor.getString(cursor.getColumnIndexOrThrow(COL_SUBTITLE_PATH))

        val resumePref = runCatching { ResumePreference.valueOf(resumeStr) }.getOrDefault(ResumePreference.ALWAYS_ASK)

        return WatchState(
            positionMs = pos,
            durationMs = dur,
            isFinished = finished,
            lastPlayedAtMs = playedAt,
            resumePreference = resumePref,
            lastSubtitlePath = subPath
        )
    }

    private fun watchStateToContentValues(mediaPath: String, state: WatchState): ContentValues {
        return ContentValues().apply {
            put(COL_MEDIA_PATH, mediaPath)
            put(COL_POSITION_MS, state.positionMs)
            put(COL_DURATION_MS, state.durationMs)
            put(COL_IS_FINISHED, if (state.isFinished) 1 else 0)
            put(COL_LAST_PLAYED_AT, state.lastPlayedAtMs)
            put(COL_RESUME_PREF, state.resumePreference.name)
            put(COL_SUBTITLE_PATH, state.lastSubtitlePath)
        }
    }

    /* =========================================================================
     * Bookmark Operations
     * ========================================================================= */

    fun getBookmarks(mediaPath: String): List<Bookmark> {
        val db = readableDatabase
        val result = mutableListOf<Bookmark>()
        val cursor: Cursor = db.query(
            TABLE_BOOKMARKS,
            null,
            "$COL_BOOKMARK_MEDIA_PATH = ?",
            arrayOf(mediaPath),
            null,
            null,
            "$COL_BOOKMARK_POS_MS ASC"
        )
        cursor.use {
            while (it.moveToNext()) {
                result.add(parseBookmark(it))
            }
        }
        return result
    }

    fun getAllBookmarks(): Map<String, List<Bookmark>> {
        val db = readableDatabase
        val result = mutableMapOf<String, MutableList<Bookmark>>()
        val cursor: Cursor = db.query(
            TABLE_BOOKMARKS,
            null,
            null,
            null,
            null,
            null,
            "$COL_BOOKMARK_POS_MS ASC"
        )
        cursor.use {
            val pathCol = it.getColumnIndexOrThrow(COL_BOOKMARK_MEDIA_PATH)
            while (it.moveToNext()) {
                val path = it.getString(pathCol)
                val bookmark = parseBookmark(it)
                result.getOrPut(path) { mutableListOf() }.add(bookmark)
            }
        }
        return result
    }

    fun addBookmark(mediaPath: String, bookmark: Bookmark) {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_BOOKMARK_ID, bookmark.id)
            put(COL_BOOKMARK_MEDIA_PATH, mediaPath)
            put(COL_BOOKMARK_POS_MS, bookmark.positionMs)
            put(COL_BOOKMARK_NOTE, bookmark.note)
            put(COL_BOOKMARK_CREATED_AT, bookmark.createdAtMs)
        }
        db.insertWithOnConflict(TABLE_BOOKMARKS, null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun removeBookmark(mediaPath: String, bookmarkId: String) {
        val db = writableDatabase
        db.delete(
            TABLE_BOOKMARKS,
            "$COL_BOOKMARK_ID = ? AND $COL_BOOKMARK_MEDIA_PATH = ?",
            arrayOf(bookmarkId, mediaPath)
        )
    }

    fun updateBookmark(mediaPath: String, bookmarkId: String, newPositionMs: Long, newNote: String) {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_BOOKMARK_POS_MS, newPositionMs)
            put(COL_BOOKMARK_NOTE, newNote)
        }
        db.update(TABLE_BOOKMARKS, values, "$COL_BOOKMARK_ID = ? AND $COL_BOOKMARK_MEDIA_PATH = ?", arrayOf(bookmarkId, mediaPath))
    }

    fun restoreBookmarks(bookmarks: Map<String, List<Bookmark>>) {
        val filtered = bookmarks.filterKeys { !isNetworkPath(it) }
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete(TABLE_BOOKMARKS, null, null)
            for ((path, list) in filtered) {
                for (b in list) {
                    val values = ContentValues().apply {
                        put(COL_BOOKMARK_ID, b.id)
                        put(COL_BOOKMARK_MEDIA_PATH, path)
                        put(COL_BOOKMARK_POS_MS, b.positionMs)
                        put(COL_BOOKMARK_NOTE, b.note)
                        put(COL_BOOKMARK_CREATED_AT, b.createdAtMs)
                    }
                    db.insertWithOnConflict(TABLE_BOOKMARKS, null, values, SQLiteDatabase.CONFLICT_REPLACE)
                }
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    private fun parseBookmark(cursor: Cursor): Bookmark {
        val id = cursor.getString(cursor.getColumnIndexOrThrow(COL_BOOKMARK_ID))
        val pos = cursor.getLong(cursor.getColumnIndexOrThrow(COL_BOOKMARK_POS_MS))
        val note = cursor.getString(cursor.getColumnIndexOrThrow(COL_BOOKMARK_NOTE))
        val created = cursor.getLong(cursor.getColumnIndexOrThrow(COL_BOOKMARK_CREATED_AT))

        return Bookmark(
            id = id,
            positionMs = pos,
            note = note,
            createdAtMs = created
        )
    }

    /* =========================================================================
     * Custom Chapters Operations
     * ========================================================================= */

    fun getCustomChapters(mediaPath: String): List<CustomChapter> {
        val db = readableDatabase
        val result = mutableListOf<CustomChapter>()
        val cursor: Cursor = db.query(
            TABLE_CUSTOM_CHAPTERS,
            null,
            "$COL_CHAPTER_MEDIA_PATH = ?",
            arrayOf(mediaPath),
            null,
            null,
            "$COL_CHAPTER_TIME_MS ASC"
        )
        cursor.use {
            while (it.moveToNext()) {
                result.add(parseCustomChapter(it))
            }
        }
        return result
    }

    fun addCustomChapter(mediaPath: String, chapter: CustomChapter) {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_CHAPTER_ID, chapter.id)
            put(COL_CHAPTER_MEDIA_PATH, mediaPath)
            put(COL_CHAPTER_TIME_MS, chapter.timeMs)
            put(COL_CHAPTER_TITLE, chapter.title)
            put(COL_CHAPTER_CREATED_AT, chapter.createdAtMs)
        }
        db.insertWithOnConflict(TABLE_CUSTOM_CHAPTERS, null, values, SQLiteDatabase.CONFLICT_REPLACE)
    }

    fun setCustomChapters(mediaPath: String, chapters: List<CustomChapter>) {
        val db = writableDatabase
        db.beginTransaction()
        try {
            db.delete(TABLE_CUSTOM_CHAPTERS, "$COL_CHAPTER_MEDIA_PATH = ?", arrayOf(mediaPath))
            for (ch in chapters) {
                val values = ContentValues().apply {
                    put(COL_CHAPTER_ID, ch.id)
                    put(COL_CHAPTER_MEDIA_PATH, mediaPath)
                    put(COL_CHAPTER_TIME_MS, ch.timeMs)
                    put(COL_CHAPTER_TITLE, ch.title)
                    put(COL_CHAPTER_CREATED_AT, ch.createdAtMs)
                }
                db.insertWithOnConflict(TABLE_CUSTOM_CHAPTERS, null, values, SQLiteDatabase.CONFLICT_REPLACE)
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
    }

    fun removeCustomChapter(mediaPath: String, chapterId: String) {
        val db = writableDatabase
        db.delete(TABLE_CUSTOM_CHAPTERS, "$COL_CHAPTER_ID = ? AND $COL_CHAPTER_MEDIA_PATH = ?", arrayOf(chapterId, mediaPath))
    }

    fun updateCustomChapter(mediaPath: String, chapterId: String, newTimeMs: Long, newTitle: String) {
        val db = writableDatabase
        val values = ContentValues().apply {
            put(COL_CHAPTER_TIME_MS, newTimeMs)
            put(COL_CHAPTER_TITLE, newTitle)
        }
        db.update(TABLE_CUSTOM_CHAPTERS, values, "$COL_CHAPTER_ID = ? AND $COL_CHAPTER_MEDIA_PATH = ?", arrayOf(chapterId, mediaPath))
    }

    fun clearCustomChapters(mediaPath: String) {
        val db = writableDatabase
        db.delete(TABLE_CUSTOM_CHAPTERS, "$COL_CHAPTER_MEDIA_PATH = ?", arrayOf(mediaPath))
    }

    private fun parseCustomChapter(cursor: Cursor): CustomChapter {
        val id = cursor.getString(cursor.getColumnIndexOrThrow(COL_CHAPTER_ID))
        val timeMs = cursor.getLong(cursor.getColumnIndexOrThrow(COL_CHAPTER_TIME_MS))
        val title = cursor.getString(cursor.getColumnIndexOrThrow(COL_CHAPTER_TITLE))
        val created = cursor.getLong(cursor.getColumnIndexOrThrow(COL_CHAPTER_CREATED_AT))

        return CustomChapter(
            id = id,
            timeMs = timeMs,
            title = title,
            createdAtMs = created
        )
    }
}
