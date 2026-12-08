package com.freedom.player.feature.networkstorage

import android.content.Context
import android.os.Build
import androidx.test.core.app.ApplicationProvider
import com.freedom.player.feature.networkstorage.ui.RemoteBrowserViewPrefs
import com.freedom.player.feature.networkstorage.ui.RemoteSortMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [Build.VERSION_CODES.TIRAMISU], manifest = Config.NONE)
class RemoteBrowserViewPrefsAndResetTest {

    private lateinit var context: Context
    private lateinit var viewPrefs: RemoteBrowserViewPrefs

    @Before
    fun setUp() {
        context = ApplicationProvider.getApplicationContext()
        context.getSharedPreferences(RemoteBrowserViewPrefs.PREFS_NAME, Context.MODE_PRIVATE)
            .edit().clear().commit()
        viewPrefs = RemoteBrowserViewPrefs(context)
    }

    @Test
    fun folderScreenAndVideoScreenPrefs_areIsolatedPerServerAndPerFolder() {
        val srv1 = "server_1"
        val srv2 = "server_2"

        // Defaults
        assertFalse(viewPrefs.getFolderIsListView(srv1))
        assertEquals(3, viewPrefs.getFolderColumnCount(srv1))
        assertEquals(2, viewPrefs.getGlobalVideoColumnCount(srv1))
        assertEquals(RemoteSortMode.NAME to true, viewPrefs.getFolderSort(srv1))

        // Change FolderScreen on srv1 — does NOT affect Video Screen or srv2
        viewPrefs.saveFolderIsListView(srv1, true)
        viewPrefs.saveFolderColumnCount(srv1, 4)
        viewPrefs.saveFolderSort(srv1, RemoteSortMode.DATE, false)
        viewPrefs.saveFolderGroupBy(srv1, "Last modified (monthly)", false)

        assertTrue(viewPrefs.getFolderIsListView(srv1))
        assertFalse(viewPrefs.getGlobalVideoIsListView(srv1))
        assertFalse(viewPrefs.getFolderIsListView(srv2))

        assertEquals(4, viewPrefs.getFolderColumnCount(srv1))
        assertEquals(2, viewPrefs.getGlobalVideoColumnCount(srv1))
        assertEquals(3, viewPrefs.getFolderColumnCount(srv2))

        assertEquals(RemoteSortMode.DATE to false, viewPrefs.getFolderSort(srv1))
        assertEquals(RemoteSortMode.NAME to true, viewPrefs.getGlobalVideoSort(srv1))

        // Per-folder overrides on srv1
        viewPrefs.savePerFolderViewType(srv1, "/movies", true)
        viewPrefs.savePerFolderColumnCount(srv1, "/movies", 1)
        viewPrefs.savePerFolderSort(srv1, "/movies", RemoteSortMode.SIZE, false)
        viewPrefs.savePerFolderGroup(srv1, "/movies", "Last modified (daily)", true)

        assertEquals(true, viewPrefs.getPerFolderViewTypeMap(srv1)["/movies"])
        assertNull(viewPrefs.getPerFolderViewTypeMap(srv1)["/shows"])
        assertEquals(1, viewPrefs.getPerFolderColumnCountMap(srv1)["/movies"])
        assertEquals(RemoteSortMode.SIZE to false, viewPrefs.getPerFolderSortMap(srv1)["/movies"])
        assertEquals("Last modified (daily)" to true, viewPrefs.getPerFolderGroupMap(srv1)["/movies"])

        // Clearing all per-folder overrides on srv1 leaves srv2 intact
        viewPrefs.savePerFolderColumnCount(srv2, "/movies", 4)
        viewPrefs.clearAllPerFolderColumnCounts(srv1)
        assertTrue(viewPrefs.getPerFolderColumnCountMap(srv1).isEmpty())
        assertEquals(4, viewPrefs.getPerFolderColumnCountMap(srv2)["/movies"])
    }

    @Test
    fun networkStorageManager_clearCacheAndResetViewPrefs_cleanlyWipesExpectedKeys() {
        val rawPrefs = context.getSharedPreferences(RemoteBrowserViewPrefs.PREFS_NAME, Context.MODE_PRIVATE)
        rawPrefs.edit()
            .putString("cached_folders_srv1", "[]")
            .putString("cached_videos_srv1", "[]")
            .putLong("duration_item1", 12345L)
            .putString("active_server_id", "srv1")
            .putString("active_folder_path_srv1", "/movies")
            .commit()

        val thumbDir = File(context.cacheDir, "thumbnails_v3").also { it.mkdirs() }
        val dummyThumb = File(thumbDir, "test_thumb.jpg").also { it.writeText("x") }
        assertTrue(dummyThumb.exists())

        viewPrefs.saveFolderIsListView("srv1", true)
        viewPrefs.savePerFolderColumnCount("srv1", "/movies", 4)

        val manager = NetworkStorageManager.getInstance(context)
        manager.clearNetworkCacheAndMemory()

        // Cache & active navigation cleared, disk thumbnail dir deleted
        assertNull(rawPrefs.getString("cached_folders_srv1", null))
        assertNull(rawPrefs.getString("cached_videos_srv1", null))
        assertEquals(0L, rawPrefs.getLong("duration_item1", 0L))
        assertNull(rawPrefs.getString("active_server_id", null))
        assertNull(rawPrefs.getString("active_folder_path_srv1", null))
        assertFalse(dummyThumb.exists())

        // View prefs preserved by clearNetworkCacheAndMemory until resetNetworkViewPreferences()
        assertTrue(viewPrefs.getFolderIsListView("srv1"))

        manager.resetNetworkViewPreferences()
        assertFalse(viewPrefs.getFolderIsListView("srv1"))
        assertTrue(viewPrefs.getPerFolderColumnCountMap("srv1").isEmpty())
    }
}
