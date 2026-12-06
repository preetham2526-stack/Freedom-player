package com.freedom.player.feature.browser

import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.LazyGridState
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.key
import androidx.compose.runtime.remember

object BrowserScrollStateCache {
    val listPositions = mutableMapOf<String, Pair<Int, Int>>()
    val gridPositions = mutableMapOf<String, Pair<Int, Int>>()

    fun clearFolderPositions(folderId: String) {
        listPositions.remove("videoList_$folderId")
        gridPositions.remove("videoGrid_$folderId")
    }
}

@Composable
fun rememberPersistedLazyListState(key: String): androidx.compose.foundation.lazy.LazyListState {
    val initialPos = remember(key) { BrowserScrollStateCache.listPositions[key] ?: (0 to 0) }
    val state = key(key) {
        androidx.compose.foundation.lazy.rememberLazyListState(
            initialFirstVisibleItemIndex = initialPos.first,
            initialFirstVisibleItemScrollOffset = initialPos.second
        )
    }
    DisposableEffect(key, state) {
        onDispose {
            BrowserScrollStateCache.listPositions[key] = state.firstVisibleItemIndex to state.firstVisibleItemScrollOffset
        }
    }
    return state
}

@Composable
fun rememberPersistedLazyGridState(key: String): androidx.compose.foundation.lazy.grid.LazyGridState {
    val initialPos = remember(key) { BrowserScrollStateCache.gridPositions[key] ?: (0 to 0) }
    val state = key(key) {
        androidx.compose.foundation.lazy.grid.rememberLazyGridState(
            initialFirstVisibleItemIndex = initialPos.first,
            initialFirstVisibleItemScrollOffset = initialPos.second
        )
    }
    DisposableEffect(key, state) {
        onDispose {
            BrowserScrollStateCache.gridPositions[key] = state.firstVisibleItemIndex to state.firstVisibleItemScrollOffset
        }
    }
    return state
}
