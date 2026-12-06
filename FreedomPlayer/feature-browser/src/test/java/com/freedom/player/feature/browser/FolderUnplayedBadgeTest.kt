package com.freedom.player.feature.browser

import android.content.ContentProvider
import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.MatrixCursor
import android.net.Uri
import android.os.Build
import android.provider.MediaStore
import androidx.test.core.app.ApplicationProvider
import com.freedom.player.core.data.WatchState
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowContentResolver

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.Q], manifest = Config.NONE)
class FolderUnplayedBadgeTest {

    private lateinit var context: Context
    private lateinit var repo: MediaStoreRepository

    class MockMediaContentProvider : ContentProvider() {
        private val rows = mutableListOf<Map<String, Any?>>()

        override fun onCreate(): Boolean = true

        override fun insert(uri: Uri, values: ContentValues?): Uri? {
            if (values != null) {
                val map = mutableMapOf<String, Any?>()
                for (key in values.keySet()) {
                    map[key] = values.get(key)
                }
                rows.add(map)
            }
            return uri.buildUpon().appendPath(rows.size.toString()).build()
        }

        override fun query(
            uri: Uri,
            projection: Array<out String>?,
            selection: String?,
            selectionArgs: Array<out String>?,
            sortOrder: String?
        ): Cursor {
            val cols = projection ?: arrayOf(
                MediaStore.Video.Media._ID,
                MediaStore.Video.Media.BUCKET_ID,
                MediaStore.Video.Media.DATA
            )
            val cursor = MatrixCursor(cols)
            for (row in rows) {
                val values = cols.map { col -> row[col] }
                cursor.addRow(values)
            }
            return cursor
        }

        override fun update(uri: Uri, values: ContentValues?, selection: String?, selectionArgs: Array<out String>?): Int = 0
        override fun delete(uri: Uri, selection: String?, selectionArgs: Array<out String>?): Int = 0
        override fun getType(uri: Uri): String? = null
    }

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        repo = MediaStoreRepository(context)

        val provider = Robolectric.buildContentProvider(MockMediaContentProvider::class.java).create().get()
        ShadowContentResolver.registerProviderInternal(MediaStore.AUTHORITY, provider)
    }

    @Test
    fun testUnplayedCounts_deduplicationAndWatchStates() = runBlocking {
        val resolver = context.contentResolver
        val uri = MediaStore.Video.Media.EXTERNAL_CONTENT_URI

        // Insert 3 test videos in bucket "bucket_1"
        resolver.insert(uri, ContentValues().apply {
            put(MediaStore.Video.Media._ID, 101L)
            put(MediaStore.Video.Media.BUCKET_ID, "bucket_1")
            put(MediaStore.Video.Media.DATA, "/storage/emulated/0/Movies/vid1.mp4")
            put(MediaStore.Video.Media.DISPLAY_NAME, "vid1.mp4")
        })
        resolver.insert(uri, ContentValues().apply {
            put(MediaStore.Video.Media._ID, 102L)
            put(MediaStore.Video.Media.BUCKET_ID, "bucket_1")
            put(MediaStore.Video.Media.DATA, "/storage/emulated/0/Movies/vid2.mp4")
            put(MediaStore.Video.Media.DISPLAY_NAME, "vid2.mp4")
        })
        resolver.insert(uri, ContentValues().apply {
            put(MediaStore.Video.Media._ID, 103L)
            put(MediaStore.Video.Media.BUCKET_ID, "bucket_1")
            put(MediaStore.Video.Media.DATA, "/storage/emulated/0/Movies/vid3.mp4")
            put(MediaStore.Video.Media.DISPLAY_NAME, "vid3.mp4")
        })

        // Also insert a duplicate entry for vid1 (e.g. cross-volume or second scan)
        resolver.insert(uri, ContentValues().apply {
            put(MediaStore.Video.Media._ID, 101L) // Same ID
            put(MediaStore.Video.Media.BUCKET_ID, "bucket_1")
            put(MediaStore.Video.Media.DATA, "/storage/emulated/0/Movies/vid1.mp4")
            put(MediaStore.Video.Media.DISPLAY_NAME, "vid1.mp4")
        })

        // Case 1: No watch states recorded -> all 3 distinct videos are unplayed (duplicate ID ignored)
        val countsInitial = repo.getFolderUnplayedCounts(emptyMap(), showHiddenFiles = true)
        assertEquals(3, countsInitial["bucket_1"])

        // Case 2: vid1 is finished (watched to completion), vid2 is in-progress (positionMs > 0)
        val watchStates = mapOf(
            "/storage/emulated/0/Movies/vid1.mp4" to WatchState(positionMs = 1000L, durationMs = 1000L, isFinished = true),
            "/storage/emulated/0/Movies/vid2.mp4" to WatchState(positionMs = 500L, durationMs = 1000L, isFinished = false)
        )
        val countsAfterWatch = repo.getFolderUnplayedCounts(watchStates, showHiddenFiles = true)
        // Only vid3 remains unplayed (count should be 1)
        assertEquals(1, countsAfterWatch["bucket_1"])

        // Case 3: vid1 is marked as new (positionMs = 0, isFinished = false)
        val watchStatesMarkedNew = mapOf(
            "/storage/emulated/0/Movies/vid1.mp4" to WatchState(positionMs = 0L, durationMs = 1000L, isFinished = false),
            "/storage/emulated/0/Movies/vid2.mp4" to WatchState(positionMs = 500L, durationMs = 1000L, isFinished = false)
        )
        val countsAfterMarkNew = repo.getFolderUnplayedCounts(watchStatesMarkedNew, showHiddenFiles = true)
        // vid1 and vid3 are unplayed (count should be 2)
        assertEquals(2, countsAfterMarkNew["bucket_1"])
    }

    @Test
    fun testUnplayedCounts_hiddenFilesFiltered() = runBlocking {
        val resolver = context.contentResolver
        val uri = MediaStore.Video.Media.EXTERNAL_CONTENT_URI

        // Insert video in a hidden directory
        resolver.insert(uri, ContentValues().apply {
            put(MediaStore.Video.Media._ID, 201L)
            put(MediaStore.Video.Media.BUCKET_ID, "hidden_bucket")
            put(MediaStore.Video.Media.DATA, "/storage/emulated/0/.hidden/secret.mp4")
            put(MediaStore.Video.Media.DISPLAY_NAME, "secret.mp4")
        })

        // When showHiddenFiles = false -> 0 unplayed (null in map)
        val countsNoHidden = repo.getFolderUnplayedCounts(emptyMap(), showHiddenFiles = false)
        assertEquals(null, countsNoHidden["hidden_bucket"])

        // When showHiddenFiles = true -> 1 unplayed
        val countsWithHidden = repo.getFolderUnplayedCounts(emptyMap(), showHiddenFiles = true)
        assertEquals(1, countsWithHidden["hidden_bucket"])
    }
}
