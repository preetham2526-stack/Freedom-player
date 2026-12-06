package com.freedom.player.feature.browser

import androidx.compose.runtime.Composable

/**
 * Top Header component for BrowserScreenV2:
 * Switches between SelectionHeaderV2 (during multi-selection) and SearchHeaderV2 (normal browsing).
 */
@Composable
internal fun BrowserTopHeader(
    selectionMode: Boolean,
    selectedCount: Int,
    totalCount: Int,
    isAnySelectedFavorite: Boolean,
    searchQuery: String,
    onQueryChange: (String) -> Unit,
    currentFolder: MediaFolder?,
    searchBarStyle: String,
    onClearSelection: () -> Unit,
    onSelectAll: () -> Unit,
    onShare: () -> Unit,
    onCopyPath: () -> Unit,
    onOpenWith: () -> Unit,
    onMarkAs: () -> Unit,
    onDelete: () -> Unit,
    onRename: () -> Unit,
    onProperties: () -> Unit,
    onCopyTo: () -> Unit,
    onMoveTo: () -> Unit,
    onAddToFavorites: () -> Unit,
    onAddToPlaylist: () -> Unit = {},
    onPlaySelected: () -> Unit = {},
    onBack: () -> Unit,
    onOpenHamburger: () -> Unit,
    onOpenViewType: () -> Unit,
    onOpenGroupBy: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenSort: () -> Unit,
    onOpenColumnCount: () -> Unit,
    onOpenFolderColor: () -> Unit,
    onOpenBadgeColor: () -> Unit = {},
    onRefresh: () -> Unit,
    focusRequester: androidx.compose.ui.focus.FocusRequester? = null,
    isSearchActiveInFolder: Boolean = false,
    onSearchActiveInFolderChange: (Boolean) -> Unit = {}
) {
    if (selectionMode) {
        SelectionHeaderV2(
            selectedCount = selectedCount,
            totalCount = totalCount,
            isFolderView = (currentFolder == null),
            onClose = onClearSelection,
            onSelectAll = onSelectAll,
            onShare = onShare,
            onCopyPath = onCopyPath,
            onMarkAs = onMarkAs,
            onDelete = onDelete,
            onRename = onRename,
            onProperties = onProperties,
            onCopyTo = onCopyTo,
            onMoveTo = onMoveTo,
            onAddToFavorites = onAddToFavorites,
            onOpenWith = onOpenWith,
            onAddToPlaylist = onAddToPlaylist,
            onPlaySelected = onPlaySelected,
            isFavorite = isAnySelectedFavorite
        )
    } else {
        SearchHeaderV2(
            query = searchQuery,
            onQueryChange = onQueryChange,
            currentFolder = currentFolder,
            searchBarStyle = searchBarStyle,
            onBack = onBack,
            onOpenHamburger = onOpenHamburger,
            onOpenViewType = onOpenViewType,
            onOpenGroupBy = onOpenGroupBy,
            onOpenSettings = onOpenSettings,
            onOpenSort = onOpenSort,
            onOpenColumnCount = onOpenColumnCount,
            onOpenFolderColor = onOpenFolderColor,
            onOpenBadgeColor = onOpenBadgeColor,
            onRefresh = onRefresh,
            focusRequester = focusRequester,
            isSearchActiveInFolder = isSearchActiveInFolder,
            onSearchActiveInFolderChange = onSearchActiveInFolderChange
        )
    }
}
