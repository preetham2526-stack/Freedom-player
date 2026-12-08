package com.freedom.player.feature.player


import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.layout.*
import androidx.compose.runtime.*


data class OnlineSubtitle(
    val fileName: String,
    val language: String,
    val downloadUrl: String,
    val format: String,
    val downloads: Int
)


enum class SubtitlePanelPage {
    ROOT,
    CUSTOMIZATION
}


enum class WebSubtitleProvider(val displayName: String, val isApiSearch: Boolean = false) {
    OPENSUBTITLES_ORG("OpenSubtitles.org", isApiSearch = true),
    YOUTUBE_SUBS("YouTube Captions", isApiSearch = true),
    OPENSUBTITLES_COM("OpenSubtitles.com"),
    SUBDL("SubDL.com"),
    YTS_SUBS("YTS Subs"),
    GOOGLE_SRT("Google .srt")
}

