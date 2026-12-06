package com.freedom.player.feature.browser

/**
 * Browser Items Architecture Coordinator:
 * Monolithic 808 LOC God Object successfully partitioned into 2 focused domain files:
 * 1. [BrowserFolderCards.kt] (~380 LOC: DropdownItemV2, FolderCardV2, FolderListRowV2 with unplayed badges, favorite stars, selection checkmarks)
 * 2. [BrowserVideoCards.kt] (~420 LOC: VideoCardV2, VideoListRowV2 with 16:9 thumbnail extraction, "NEW"/"WATCHED" badges, favorite pills, duration labels, file details)
 */

import com.freedom.player.core.ui.components.cleanDisplayTitle as coreCleanDisplayTitle

/**
 * Formats a clean user-facing title for cards and rows by removing bracketed metadata tags
 * (e.g. [1080p], [BluRay], [YTS.AM]), release group tags, and years while leaving the original name/path intact.
 */
internal fun cleanDisplayTitle(name: String): String = coreCleanDisplayTitle(name)
