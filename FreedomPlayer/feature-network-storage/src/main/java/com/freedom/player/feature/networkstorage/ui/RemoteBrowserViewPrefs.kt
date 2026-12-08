package com.freedom.player.feature.networkstorage.ui

import android.content.Context
import android.content.SharedPreferences
import org.json.JSONObject

/**
 * Per-server and per-folder view configuration store for Network Storage.
 * Mirrors Local Storage's independent FolderScreen vs Video File Screen settings
 * with per-folder override support keyed by `serverId` + `folderPath`.
 */
class RemoteBrowserViewPrefs(private val prefs: SharedPreferences) {

    constructor(context: Context) : this(
        context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
    )

    companion object {
        const val PREFS_NAME = "network_browser_prefs"
        const val DEFAULT_GROUP_BY = "Do not group files"
        const val DEFAULT_FOLDER_COLUMNS = 3
        const val DEFAULT_VIDEO_COLUMNS = 2

        private const val PREFIX_FOLDER_LIST = "view_folder_is_list_"
        private const val PREFIX_VIDEO_LIST = "view_video_is_list_"
        private const val PREFIX_PER_FOLDER_LIST = "view_per_folder_is_list_"

        private const val PREFIX_FOLDER_COLS = "view_folder_cols_"
        private const val PREFIX_VIDEO_COLS = "view_video_cols_"
        private const val PREFIX_PER_FOLDER_COLS = "view_per_folder_cols_"

        private const val PREFIX_FOLDER_SORT_MODE = "view_folder_sort_mode_"
        private const val PREFIX_FOLDER_SORT_ASC = "view_folder_sort_asc_"
        private const val PREFIX_VIDEO_SORT_MODE = "view_video_sort_mode_"
        private const val PREFIX_VIDEO_SORT_ASC = "view_video_sort_asc_"
        private const val PREFIX_PER_FOLDER_SORT = "view_per_folder_sort_"

        private const val PREFIX_FOLDER_GROUP_OPT = "view_folder_group_opt_"
        private const val PREFIX_FOLDER_GROUP_ASC = "view_folder_group_asc_"
        private const val PREFIX_VIDEO_GROUP_OPT = "view_video_group_opt_"
        private const val PREFIX_VIDEO_GROUP_ASC = "view_video_group_asc_"
        private const val PREFIX_PER_FOLDER_GROUP = "view_per_folder_group_"
    }

    // ---- View Type (Grid vs List) ----

    fun getFolderIsListView(serverId: String): Boolean =
        prefs.getBoolean("$PREFIX_FOLDER_LIST$serverId", false)

    fun saveFolderIsListView(serverId: String, isList: Boolean) {
        prefs.edit().putBoolean("$PREFIX_FOLDER_LIST$serverId", isList).apply()
    }

    fun getGlobalVideoIsListView(serverId: String): Boolean =
        prefs.getBoolean("$PREFIX_VIDEO_LIST$serverId", false)

    fun saveGlobalVideoIsListView(serverId: String, isList: Boolean) {
        prefs.edit().putBoolean("$PREFIX_VIDEO_LIST$serverId", isList).apply()
    }

    fun getPerFolderViewTypeMap(serverId: String): Map<String, Boolean> {
        val raw = prefs.getString("$PREFIX_PER_FOLDER_LIST$serverId", null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                obj.keys().forEach { k -> put(k, obj.optBoolean(k, false)) }
            }
        }.getOrDefault(emptyMap())
    }

    fun savePerFolderViewType(serverId: String, folderPath: String, isList: Boolean) {
        val current = getPerFolderViewTypeMap(serverId).toMutableMap()
        current[folderPath] = isList
        val obj = JSONObject()
        current.forEach { (k, v) -> obj.put(k, v) }
        prefs.edit().putString("$PREFIX_PER_FOLDER_LIST$serverId", obj.toString()).apply()
    }

    fun clearPerFolderViewType(serverId: String, folderPath: String) {
        val current = getPerFolderViewTypeMap(serverId).toMutableMap()
        if (current.remove(folderPath) != null) {
            val obj = JSONObject()
            current.forEach { (k, v) -> obj.put(k, v) }
            prefs.edit().putString("$PREFIX_PER_FOLDER_LIST$serverId", obj.toString()).apply()
        }
    }

    fun clearAllPerFolderViewTypes(serverId: String) {
        prefs.edit().remove("$PREFIX_PER_FOLDER_LIST$serverId").apply()
    }

    // ---- Column Count ----

    fun getFolderColumnCount(serverId: String): Int =
        prefs.getInt("$PREFIX_FOLDER_COLS$serverId", DEFAULT_FOLDER_COLUMNS).coerceIn(2, 4)

    fun saveFolderColumnCount(serverId: String, count: Int) {
        prefs.edit().putInt("$PREFIX_FOLDER_COLS$serverId", count.coerceIn(2, 4)).apply()
    }

    fun getGlobalVideoColumnCount(serverId: String): Int =
        prefs.getInt("$PREFIX_VIDEO_COLS$serverId", DEFAULT_VIDEO_COLUMNS).coerceIn(1, 4)

    fun saveGlobalVideoColumnCount(serverId: String, count: Int) {
        prefs.edit().putInt("$PREFIX_VIDEO_COLS$serverId", count.coerceIn(1, 4)).apply()
    }

    fun getPerFolderColumnCountMap(serverId: String): Map<String, Int> {
        val raw = prefs.getString("$PREFIX_PER_FOLDER_COLS$serverId", null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                obj.keys().forEach { k -> put(k, obj.optInt(k, DEFAULT_VIDEO_COLUMNS).coerceIn(1, 4)) }
            }
        }.getOrDefault(emptyMap())
    }

    fun savePerFolderColumnCount(serverId: String, folderPath: String, count: Int) {
        val current = getPerFolderColumnCountMap(serverId).toMutableMap()
        current[folderPath] = count.coerceIn(1, 4)
        val obj = JSONObject()
        current.forEach { (k, v) -> obj.put(k, v) }
        prefs.edit().putString("$PREFIX_PER_FOLDER_COLS$serverId", obj.toString()).apply()
    }

    fun clearPerFolderColumnCount(serverId: String, folderPath: String) {
        val current = getPerFolderColumnCountMap(serverId).toMutableMap()
        if (current.remove(folderPath) != null) {
            val obj = JSONObject()
            current.forEach { (k, v) -> obj.put(k, v) }
            prefs.edit().putString("$PREFIX_PER_FOLDER_COLS$serverId", obj.toString()).apply()
        }
    }

    fun clearAllPerFolderColumnCounts(serverId: String) {
        prefs.edit().remove("$PREFIX_PER_FOLDER_COLS$serverId").apply()
    }

    // ---- Sort Mode & Direction ----

    fun getFolderSort(serverId: String): Pair<RemoteSortMode, Boolean> {
        val name = prefs.getString("$PREFIX_FOLDER_SORT_MODE$serverId", RemoteSortMode.NAME.name)
            ?: RemoteSortMode.NAME.name
        val mode = runCatching { RemoteSortMode.valueOf(name) }.getOrDefault(RemoteSortMode.NAME)
        val asc = prefs.getBoolean("$PREFIX_FOLDER_SORT_ASC$serverId", true)
        return mode to asc
    }

    fun saveFolderSort(serverId: String, mode: RemoteSortMode, ascending: Boolean) {
        prefs.edit()
            .putString("$PREFIX_FOLDER_SORT_MODE$serverId", mode.name)
            .putBoolean("$PREFIX_FOLDER_SORT_ASC$serverId", ascending)
            .apply()
    }

    fun getGlobalVideoSort(serverId: String): Pair<RemoteSortMode, Boolean> {
        val name = prefs.getString("$PREFIX_VIDEO_SORT_MODE$serverId", RemoteSortMode.NAME.name)
            ?: RemoteSortMode.NAME.name
        val mode = runCatching { RemoteSortMode.valueOf(name) }.getOrDefault(RemoteSortMode.NAME)
        val asc = prefs.getBoolean("$PREFIX_VIDEO_SORT_ASC$serverId", true)
        return mode to asc
    }

    fun saveGlobalVideoSort(serverId: String, mode: RemoteSortMode, ascending: Boolean) {
        prefs.edit()
            .putString("$PREFIX_VIDEO_SORT_MODE$serverId", mode.name)
            .putBoolean("$PREFIX_VIDEO_SORT_ASC$serverId", ascending)
            .apply()
    }

    fun getPerFolderSortMap(serverId: String): Map<String, Pair<RemoteSortMode, Boolean>> {
        val raw = prefs.getString("$PREFIX_PER_FOLDER_SORT$serverId", null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                obj.keys().forEach { k ->
                    val entry = obj.optJSONObject(k)
                    if (entry != null) {
                        val m = runCatching {
                            RemoteSortMode.valueOf(entry.optString("mode", RemoteSortMode.NAME.name))
                        }.getOrDefault(RemoteSortMode.NAME)
                        val a = entry.optBoolean("asc", true)
                        put(k, m to a)
                    }
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun savePerFolderSort(serverId: String, folderPath: String, mode: RemoteSortMode, ascending: Boolean) {
        val current = getPerFolderSortMap(serverId).toMutableMap()
        current[folderPath] = mode to ascending
        val obj = JSONObject()
        current.forEach { (k, v) ->
            obj.put(k, JSONObject().put("mode", v.first.name).put("asc", v.second))
        }
        prefs.edit().putString("$PREFIX_PER_FOLDER_SORT$serverId", obj.toString()).apply()
    }

    fun clearPerFolderSort(serverId: String, folderPath: String) {
        val current = getPerFolderSortMap(serverId).toMutableMap()
        if (current.remove(folderPath) != null) {
            val obj = JSONObject()
            current.forEach { (k, v) ->
                obj.put(k, JSONObject().put("mode", v.first.name).put("asc", v.second))
            }
            prefs.edit().putString("$PREFIX_PER_FOLDER_SORT$serverId", obj.toString()).apply()
        }
    }

    fun clearAllPerFolderSorts(serverId: String) {
        prefs.edit().remove("$PREFIX_PER_FOLDER_SORT$serverId").apply()
    }

    // ---- Group By ----

    fun getFolderGroupBy(serverId: String): Pair<String, Boolean> {
        val opt = prefs.getString("$PREFIX_FOLDER_GROUP_OPT$serverId", DEFAULT_GROUP_BY) ?: DEFAULT_GROUP_BY
        val asc = prefs.getBoolean("$PREFIX_FOLDER_GROUP_ASC$serverId", true)
        return opt to asc
    }

    fun saveFolderGroupBy(serverId: String, option: String, ascending: Boolean) {
        prefs.edit()
            .putString("$PREFIX_FOLDER_GROUP_OPT$serverId", option)
            .putBoolean("$PREFIX_FOLDER_GROUP_ASC$serverId", ascending)
            .apply()
    }

    fun getGlobalVideoGroupBy(serverId: String): Pair<String, Boolean> {
        val opt = prefs.getString("$PREFIX_VIDEO_GROUP_OPT$serverId", DEFAULT_GROUP_BY) ?: DEFAULT_GROUP_BY
        val asc = prefs.getBoolean("$PREFIX_VIDEO_GROUP_ASC$serverId", true)
        return opt to asc
    }

    fun saveGlobalVideoGroupBy(serverId: String, option: String, ascending: Boolean) {
        prefs.edit()
            .putString("$PREFIX_VIDEO_GROUP_OPT$serverId", option)
            .putBoolean("$PREFIX_VIDEO_GROUP_ASC$serverId", ascending)
            .apply()
    }

    fun getPerFolderGroupMap(serverId: String): Map<String, Pair<String, Boolean>> {
        val raw = prefs.getString("$PREFIX_PER_FOLDER_GROUP$serverId", null) ?: return emptyMap()
        return runCatching {
            val obj = JSONObject(raw)
            buildMap {
                obj.keys().forEach { k ->
                    val entry = obj.optJSONObject(k)
                    if (entry != null) {
                        val opt = entry.optString("opt", DEFAULT_GROUP_BY)
                        val a = entry.optBoolean("asc", true)
                        put(k, opt to a)
                    }
                }
            }
        }.getOrDefault(emptyMap())
    }

    fun savePerFolderGroup(serverId: String, folderPath: String, option: String, ascending: Boolean) {
        val current = getPerFolderGroupMap(serverId).toMutableMap()
        current[folderPath] = option to ascending
        val obj = JSONObject()
        current.forEach { (k, v) ->
            obj.put(k, JSONObject().put("opt", v.first).put("asc", v.second))
        }
        prefs.edit().putString("$PREFIX_PER_FOLDER_GROUP$serverId", obj.toString()).apply()
    }

    fun clearPerFolderGroup(serverId: String, folderPath: String) {
        val current = getPerFolderGroupMap(serverId).toMutableMap()
        if (current.remove(folderPath) != null) {
            val obj = JSONObject()
            current.forEach { (k, v) ->
                obj.put(k, JSONObject().put("opt", v.first).put("asc", v.second))
            }
            prefs.edit().putString("$PREFIX_PER_FOLDER_GROUP$serverId", obj.toString()).apply()
        }
    }

    fun clearAllPerFolderGroups(serverId: String) {
        prefs.edit().remove("$PREFIX_PER_FOLDER_GROUP$serverId").apply()
    }

    // ---- Reset ----

    fun resetAll() {
        val editor = prefs.edit()
        val prefixes = listOf(
            PREFIX_FOLDER_LIST, PREFIX_VIDEO_LIST, PREFIX_PER_FOLDER_LIST,
            PREFIX_FOLDER_COLS, PREFIX_VIDEO_COLS, PREFIX_PER_FOLDER_COLS,
            PREFIX_FOLDER_SORT_MODE, PREFIX_FOLDER_SORT_ASC,
            PREFIX_VIDEO_SORT_MODE, PREFIX_VIDEO_SORT_ASC, PREFIX_PER_FOLDER_SORT,
            PREFIX_FOLDER_GROUP_OPT, PREFIX_FOLDER_GROUP_ASC,
            PREFIX_VIDEO_GROUP_OPT, PREFIX_VIDEO_GROUP_ASC, PREFIX_PER_FOLDER_GROUP,
            // Legacy global keys
            "is_list_view", "folder_columns", "video_columns", "sort_mode", "sort_ascending"
        )
        prefs.all.keys.forEach { key ->
            if (prefixes.any { key.startsWith(it) }) {
                editor.remove(key)
            }
        }
        editor.apply()
    }
}
