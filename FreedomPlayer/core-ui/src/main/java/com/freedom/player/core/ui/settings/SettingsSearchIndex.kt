package com.freedom.player.core.ui.settings

import com.freedom.player.core.data.AppSettings
import com.freedom.player.core.ui.components.SwipeOverlayStyles
import com.freedom.player.core.ui.components.formatSeekbarPinSummary
import com.freedom.player.core.ui.components.isCircularPinSeekbarStyle

internal fun buildSearchableSettingsList(
    appSettings: AppSettings,
    folderViewIsList: Boolean,
    folderColumnCount: Int,
    folderSortMode: String = "Title",
    folderSortAscending: Boolean = true,
    folderGroupBy: String = "Do not group files",
    videoViewIsList: Boolean,
    videoColumnCount: Int,
    videoSortMode: String,
    videoSortAscending: Boolean = true,
    videoGroupBy: String = "Do not group files"
): List<SearchableSetting> = listOfNotNull(
            // Appearance & Theme
            SearchableSetting(
                id = "app_theme",
                title = "App Theme",
                description = "Cinema Dark, OLED, Charcoal, Warm Sepia, Fossify, Plum, Sapphire, Emerald, Crimson, Light",
                category = SettingsCategory.THEME,
                type = SettingRowType.DialogChoice,
                keywords = listOf("theme", "dark", "oled", "black", "midnight", "charcoal", "sepia", "fossify", "plum", "sapphire", "emerald", "crimson", "light", "color", "appearance", "palette"),
                currentValue = appSettings.appTheme.uppercase()
            ),
            SearchableSetting(
                id = "custom_accent_color",
                title = "Custom Accent Color",
                description = "Personalize app accent color or use HSV/RGB Studio",
                category = SettingsCategory.THEME,
                type = SettingRowType.DialogChoice,
                keywords = listOf("color", "accent", "hsv", "rgb", "hex", "theme", "tint"),
                currentValue = if (appSettings.customAccentColorHex.isNotBlank()) appSettings.customAccentColorHex.uppercase() else "DEFAULT"
            ),
            SearchableSetting(
                id = "icon_selector",
                title = "App Icon",
                description = "Custom launcher icons (${AppIconManager.getIconById(appSettings.appIcon).title})",
                category = SettingsCategory.THEME,
                type = SettingRowType.DialogChoice,
                keywords = listOf("icon", "app icon", "bow", "falcon", "prism", "pulse", "geometric", "logo", "launcher"),
                currentValue = AppIconManager.getIconById(appSettings.appIcon).title
            ),
            SearchableSetting(
                id = "startup_animation",
                title = "Startup Splash Animation",
                description = "Show animated FreedomPlayer branding intro on cold start",
                category = SettingsCategory.THEME,
                type = SettingRowType.Switch,
                keywords = listOf("startup", "splash", "intro", "animation", "cold start", "branding", "boot", "launch"),
                currentValue = if (appSettings.showStartupAnimation) "ON" else "OFF"
            ),
            SearchableSetting(
                id = "animation_scale",
                title = "Animation Scale",
                description = "Adjust global animation speed and duration across all screens (${appSettings.animationScale}x)",
                category = SettingsCategory.THEME,
                type = SettingRowType.DialogChoice,
                keywords = listOf("animation", "motion", "scale", "speed", "transition", "fast", "instant", "snappy"),
                currentValue = "${appSettings.animationScale}X"
            ),
            SearchableSetting(
                id = "display_refresh_rate",
                title = "Display Refresh Rate",
                description = "Choose screen refresh rate policy (60Hz, 90Hz, 120Hz)",
                category = SettingsCategory.THEME,
                type = SettingRowType.DialogChoice,
                keywords = listOf("refresh rate", "hz", "90hz", "120hz", "60hz", "display", "screen", "smooth", "fps"),
                currentValue = appSettings.displayRefreshRateMode.uppercase()
            ),

            // Library & Browser
            SearchableSetting(
                id = "folder_defaults",
                title = "Folder Screen Defaults",
                description = "Default view mode (${if (folderViewIsList) "List" else "Grid"}), ${folderColumnCount} cols, sort & grouping",
                category = SettingsCategory.LIBRARY,
                subpage = "FOLDER_DEFAULTS",
                subpageTitle = "Folder Defaults",
                type = SettingRowType.DialogChoice,
                keywords = listOf("folder", "grid", "list", "layout", "browser", "columns", "sort", "grouping"),
                currentValue = if (folderViewIsList) "LIST" else "GRID"
            ),
            SearchableSetting(
                id = "folder_default_view_mode",
                title = "Folder View Mode",
                description = "Choose Grid layout or List layout for folder browsing",
                category = SettingsCategory.LIBRARY,
                subpage = "FOLDER_DEFAULTS",
                subpageTitle = "Folder Defaults",
                type = SettingRowType.DialogChoice,
                keywords = listOf("folder", "view", "grid", "list", "layout"),
                currentValue = if (folderViewIsList) "LIST" else "GRID"
            ),
            SearchableSetting(
                id = "folder_grid_column_count",
                title = "Folder Grid Columns",
                description = "$folderColumnCount columns across folder browser grid",
                category = SettingsCategory.LIBRARY,
                subpage = "FOLDER_DEFAULTS",
                subpageTitle = "Folder Defaults",
                type = SettingRowType.DialogChoice,
                keywords = listOf("folder", "grid", "columns", "count", "width"),
                currentValue = "$folderColumnCount"
            ),
            SearchableSetting(
                id = "folder_default_sort_order",
                title = "Folder Sort Order",
                description = "Folders sorted by $folderSortMode (${if (folderSortAscending) "Ascending" else "Descending"})",
                category = SettingsCategory.LIBRARY,
                subpage = "FOLDER_DEFAULTS",
                subpageTitle = "Folder Defaults",
                type = SettingRowType.DialogChoice,
                keywords = listOf("folder", "sort", "ascending", "descending", "order", "name", "date"),
                currentValue = folderSortMode.uppercase()
            ),
            SearchableSetting(
                id = "folder_default_grouping",
                title = "Folder Grouping",
                description = folderGroupBy,
                category = SettingsCategory.LIBRARY,
                subpage = "FOLDER_DEFAULTS",
                subpageTitle = "Folder Defaults",
                type = SettingRowType.DialogChoice,
                keywords = listOf("folder", "group", "grouping"),
                currentValue = if (folderGroupBy.contains("not", ignoreCase = true)) "NONE" else "GROUPED"
            ),
            SearchableSetting(
                id = "video_defaults",
                title = "Video Browser Defaults",
                description = "Default view mode (${if (videoViewIsList) "List" else "Grid"}), ${videoColumnCount} cols, sort ($videoSortMode) & grouping",
                category = SettingsCategory.LIBRARY,
                subpage = "VIDEO_DEFAULTS",
                subpageTitle = "Video Defaults",
                type = SettingRowType.DialogChoice,
                keywords = listOf("video", "grid", "list", "layout", "browser", "columns", "sort", "date", "name"),
                currentValue = if (videoViewIsList) "LIST" else "GRID"
            ),
            SearchableSetting(
                id = "video_default_view_mode",
                title = "Video View Mode",
                description = "Choose Grid layout or List layout for video browsing",
                category = SettingsCategory.LIBRARY,
                subpage = "VIDEO_DEFAULTS",
                subpageTitle = "Video Defaults",
                type = SettingRowType.DialogChoice,
                keywords = listOf("video", "view", "grid", "list", "layout"),
                currentValue = if (videoViewIsList) "LIST" else "GRID"
            ),
            SearchableSetting(
                id = "video_grid_column_count",
                title = "Video Grid Columns",
                description = "$videoColumnCount columns across video browser grid",
                category = SettingsCategory.LIBRARY,
                subpage = "VIDEO_DEFAULTS",
                subpageTitle = "Video Defaults",
                type = SettingRowType.DialogChoice,
                keywords = listOf("video", "grid", "columns", "count", "width"),
                currentValue = "$videoColumnCount"
            ),
            SearchableSetting(
                id = "video_default_sort_order",
                title = "Video Sort Order",
                description = "Videos sorted by $videoSortMode (${if (videoSortAscending) "Ascending" else "Descending"})",
                category = SettingsCategory.LIBRARY,
                subpage = "VIDEO_DEFAULTS",
                subpageTitle = "Video Defaults",
                type = SettingRowType.DialogChoice,
                keywords = listOf("video", "sort", "ascending", "descending", "order", "date", "title", "size"),
                currentValue = videoSortMode.uppercase()
            ),
            SearchableSetting(
                id = "video_default_grouping",
                title = "Video Grouping",
                description = videoGroupBy,
                category = SettingsCategory.LIBRARY,
                subpage = "VIDEO_DEFAULTS",
                subpageTitle = "Video Defaults",
                type = SettingRowType.DialogChoice,
                keywords = listOf("video", "group", "grouping"),
                currentValue = if (videoGroupBy.contains("not", ignoreCase = true)) "NONE" else "GROUPED"
            ),
            SearchableSetting(
                id = "refresh_method",
                title = "Refresh Method",
                description = when (appSettings.refreshMethod) {
                    "PULL_TO_REFRESH" -> "Swipe down only"
                    "AUTO_RELOAD" -> "Auto reload on resume only"
                    "MANUAL" -> "Manual only (via 3-dot menu)"
                    else -> "Swipe down + Auto reload (Both)"
                },
                category = SettingsCategory.LIBRARY,
                type = SettingRowType.DialogChoice,
                keywords = listOf("refresh", "reload", "pull", "swipe down", "auto reload", "scan"),
                currentValue = when (appSettings.refreshMethod) {
                    "PULL_TO_REFRESH" -> "SWIPE"
                    "AUTO_RELOAD" -> "AUTO"
                    "MANUAL" -> "MANUAL"
                    else -> "BOTH"
                }
            ),
            SearchableSetting(
                id = "scroll_folder_to_last_played",
                title = "Scroll to Last Played Video",
                description = "Jump to most recently played video when entering a folder",
                category = SettingsCategory.LIBRARY,
                type = SettingRowType.Switch,
                keywords = listOf("scroll", "last played", "folder", "resume", "position", "remember", "video", "jump", "auto scroll", "top"),
                currentValue = if (appSettings.scrollFolderToLastPlayed) "ON" else "OFF"
            ),
            SearchableSetting(
                id = "vivid_thumbnails",
                title = "Adaptive Scene Thumbnails",
                description = "Extract representative scene with non-black luminance analysis and multi-frame fallback",
                category = SettingsCategory.LIBRARY,
                type = SettingRowType.Switch,
                keywords = listOf("thumbnail", "thumbnails", "vivid", "scene", "mx player", "frame", "preview", "dark frame", "black"),
                currentValue = if (appSettings.vividThumbnails) "ON" else "OFF"
            ),
            SearchableSetting(
                id = "thumbnail_frame_position",
                title = "Thumbnail Frame Position",
                description = "Capture frame at ${((appSettings.thumbnailFramePosition) * 100).toInt()}% of video duration",
                category = SettingsCategory.LIBRARY,
                type = SettingRowType.DialogChoice,
                keywords = listOf("thumbnail", "frame", "position", "percentage", "preview", "scene", "capture", "extract"),
                currentValue = "${((appSettings.thumbnailFramePosition) * 100).toInt()}%"
            ),
            SearchableSetting(
                id = "search_bar_style",
                title = "Search Bar Style",
                description = if (appSettings.searchBarStyle == "capsule") "Classic Capsule (Pill)" else "Modern Squarish (Fossify)",
                category = SettingsCategory.LIBRARY,
                type = SettingRowType.DialogChoice,
                keywords = listOf("search", "bar", "fossify", "squarish", "capsule", "pill", "header", "shape", "top"),
                currentValue = if (appSettings.searchBarStyle == "capsule") "CAPSULE" else "FOSSIFY"
            ),
            SearchableSetting(
                id = "clear_history",
                title = "Clear Watch History",
                description = "Wipes smart resume positions & last-played videos",
                category = SettingsCategory.LIBRARY,
                type = SettingRowType.Action,
                keywords = listOf("history", "resume", "clear", "wipe", "position", "reset", "watch"),
                currentValue = "CLEAR"
            ),
            SearchableSetting(
                id = "clear_cache",
                title = "Clear Thumbnail Cache",
                description = "Free up cached storage space on disk",
                category = SettingsCategory.LIBRARY,
                type = SettingRowType.Action,
                keywords = listOf("cache", "thumbnail", "clear", "storage", "free space", "delete"),
                currentValue = "CLEAR"
            ),
            SearchableSetting(
                id = "show_hidden_files",
                title = "Show Hidden Files & Folders",
                description = "Scan dotfiles and .nomedia directories in media library",
                category = SettingsCategory.LIBRARY,
                type = SettingRowType.Switch,
                keywords = listOf("hidden", "dotfile", "nomedia", "files", "folders", "scan", "private"),
                currentValue = if (appSettings.showHiddenFiles) "ON" else "OFF"
            ),
            SearchableSetting(
                id = "newly_added_tag",
                title = "Highlight Newly Added Videos",
                description = "Display prominent 'NEW' badge on unopened videos",
                category = SettingsCategory.LIBRARY,
                type = SettingRowType.Switch,
                keywords = listOf("new", "tag", "badge", "recent", "highlight", "cards"),
                currentValue = if (appSettings.newlyAddedTag) "ON" else "OFF"
            ),
            SearchableSetting(
                id = "folder_unplayed_badge",
                title = "Folder Unplayed Badges",
                description = "Show number of unplayed videos on folder cards and rows",
                category = SettingsCategory.LIBRARY,
                type = SettingRowType.Switch,
                keywords = listOf("badge", "unplayed", "count", "folder", "numbers", "tag"),
                currentValue = if (appSettings.showFolderUnplayedBadge) "ON" else "OFF"
            ),
            SearchableSetting(
                id = "already_played_tag",
                title = "Highlight Played Videos",
                description = "Display 'WATCHED' badge overlay on finished videos",
                category = SettingsCategory.LIBRARY,
                type = SettingRowType.Switch,
                keywords = listOf("watched", "played", "tag", "badge", "finished"),
                currentValue = if (appSettings.alreadyPlayedTag) "ON" else "OFF"
            ),

            // Player & Interface
            SearchableSetting(
                id = "resume_playback",
                title = "Resume Playback",
                description = when (com.freedom.player.core.data.SmartResume.normalizeMode(appSettings.resumePlaybackMode)) {
                    com.freedom.player.core.data.SmartResume.MODE_RESUME -> "Always resume where you stopped"
                    com.freedom.player.core.data.SmartResume.MODE_START_OVER -> "Always start videos from the beginning"
                    else -> "Ask every time before resuming partially watched videos"
                },
                category = SettingsCategory.PLAYER_UI,
                type = SettingRowType.DialogChoice,
                keywords = listOf("resume", "start over", "ask", "default", "reset", "playback", "continue"),
                currentValue = com.freedom.player.core.data.SmartResume.normalizeMode(appSettings.resumePlaybackMode)
            ),
            SearchableSetting(
                id = "controls_timeout",
                title = "Controls Timeout",
                description = "Auto-hide player controls after ${appSettings.controlsTimeoutSeconds}s of inactivity",
                category = SettingsCategory.PLAYER_UI,
                type = SettingRowType.DialogChoice,
                keywords = listOf("timeout", "hide", "auto hide", "controls", "inactivity", "seconds"),
                currentValue = "${appSettings.controlsTimeoutSeconds}s"
            ),
            SearchableSetting(
                id = "landscape_controls",
                title = "Landscape Controls & Layouts",
                description = "Mode 5 Layout Studio — Active: ${appSettings.activePresetName?.takeIf { it.isNotBlank() } ?: "Custom Layout"}",
                category = SettingsCategory.PLAYER_UI,
                subpage = "LANDSCAPE_LAYOUTS",
                subpageTitle = "Landscape Controls",
                type = SettingRowType.DialogChoice,
                keywords = listOf("landscape", "controls", "player", "custom", "layout", "mode 5", "studio", "preset"),
                currentValue = (appSettings.activePresetName?.takeIf { it.isNotBlank() } ?: "CUSTOM").uppercase()
            ),
            SearchableSetting(
                id = "layout_studio",
                title = "Layout Studio (Mode 5 Custom Designer)",
                description = "Interactive 6-zone controls editor with authentic YouTube or Freedom icon sets",
                category = SettingsCategory.PLAYER_UI,
                subpage = "LANDSCAPE_LAYOUTS",
                subpageTitle = "Landscape Controls",
                type = SettingRowType.DialogChoice,
                keywords = listOf("layout", "studio", "custom", "designer", "mode 5", "youtube", "morphe", "icons", "zones", "edit"),
                currentValue = "OPEN"
            ),
            SearchableSetting(
                id = "saved_layout_presets",
                title = "Saved Layout Presets",
                description = "Manage, switch, and apply custom Mode 5 layout profiles",
                category = SettingsCategory.PLAYER_UI,
                subpage = "LANDSCAPE_LAYOUTS",
                subpageTitle = "Landscape Controls",
                type = SettingRowType.DialogChoice,
                keywords = listOf("layout", "preset", "saved", "custom", "switch", "profile", "backup"),
                currentValue = "${appSettings.savedStudioPresets.size} SAVED"
            ),
            SearchableSetting(
                id = "transfer_share_layout",
                title = "Transfer & Share Layout",
                description = "Export current layout via share sheet / clipboard or import from code",
                category = SettingsCategory.PLAYER_UI,
                subpage = "LANDSCAPE_LAYOUTS",
                subpageTitle = "Landscape Controls",
                type = SettingRowType.DialogChoice,
                keywords = listOf("transfer", "share", "export", "import", "code", "backup", "clipboard", "layout"),
                currentValue = "TRANSFER"
            ),
            SearchableSetting(
                id = "reset_custom_layout",
                title = "Reset Layout to Default",
                description = "Restore Mode 5 layout back to Classic Center defaults",
                category = SettingsCategory.PLAYER_UI,
                subpage = "LANDSCAPE_LAYOUTS",
                subpageTitle = "Landscape Controls",
                type = SettingRowType.DialogChoice,
                keywords = listOf("reset", "layout", "default", "mode 5", "studio"),
                currentValue = "RESET"
            ),
            SearchableSetting(
                id = "quick_actions_style",
                title = "Quick Actions Style (Portrait)",
                description = if (appSettings.quickActionsStyle == "header_dropdown")
                    "Header Dropdown Panel (NewPipe style expandable shelf under top bar)"
                else
                    "Floating Bubbles (Classic floating pill bar in portrait)",
                category = SettingsCategory.PLAYER_UI,
                type = SettingRowType.DialogChoice,
                keywords = listOf("quick", "actions", "bubbles", "floating", "dropdown", "panel", "newpipe", "header", "tools", "shortcut", "portrait"),
                currentValue = if (appSettings.quickActionsStyle == "header_dropdown") "HEADER PANEL" else "BUBBLES"
            ),
            SearchableSetting(
                id = "chapters_panel_layout",
                title = "Chapters & Bookmarks Panel Layout",
                description = if (appSettings.chaptersPanelLayout == "squeeze")
                    "Squeeze Video Window (Side-by-side video scaling when panel opens)"
                else
                    "Floating Frosted Glass Overlay (Full-screen video with zero resizing)",
                category = SettingsCategory.PLAYER_UI,
                type = SettingRowType.DialogChoice,
                keywords = listOf("chapters", "bookmarks", "panel", "squeeze", "overlay", "layout", "side panel"),
                currentValue = if (appSettings.chaptersPanelLayout == "squeeze") "SQUEEZE" else "OVERLAY"
            ),
            SearchableSetting(
                id = "show_status_bar",
                title = "Show Status Bar with Controls",
                description = "Display status bar (clock, battery) when player controls appear",
                category = SettingsCategory.PLAYER_UI,
                type = SettingRowType.Switch,
                keywords = listOf("status bar", "clock", "battery", "notifications", "system bars", "top bar"),
                currentValue = if (appSettings.showStatusBarInPlayer) "ON" else "OFF"
            ),
            SearchableSetting(
                id = "show_nav_bar",
                title = "Show Navigation Bar with Controls",
                description = "Display system navigation bar when player controls appear",
                category = SettingsCategory.PLAYER_UI,
                type = SettingRowType.Switch,
                keywords = listOf("navigation bar", "nav bar", "back button", "system bars", "bottom bar"),
                currentValue = if (appSettings.showNavBarInPlayer) "ON" else "OFF"
            ),
            SearchableSetting(
                id = "transparent_landscape_status_bar",
                title = "Transparent Landscape Status Bar",
                description = "Make status bar background transparent instead of solid black when shown in landscape",
                category = SettingsCategory.PLAYER_UI,
                type = SettingRowType.Switch,
                keywords = listOf("status bar", "transparent", "landscape", "solid black", "system bars", "clock", "battery"),
                currentValue = if (appSettings.transparentStatusBarInLandscape) "ON" else "OFF"
            ),
            SearchableSetting(
                id = "transparent_landscape_nav_bar",
                title = "Transparent Landscape Navigation Bar",
                description = "Make navigation bar background transparent instead of solid black when shown in landscape",
                category = SettingsCategory.PLAYER_UI,
                type = SettingRowType.Switch,
                keywords = listOf("navigation bar", "nav bar", "transparent", "landscape", "solid black", "system bars"),
                currentValue = if (appSettings.transparentNavBarInLandscape) "ON" else "OFF"
            ),
            SearchableSetting(
                id = "remember_brightness",
                title = "Remember Brightness",
                description = "Restore last used video player brightness level across sessions",
                category = SettingsCategory.PLAYER_UI,
                type = SettingRowType.Switch,
                keywords = listOf("brightness", "level", "remember", "screen", "restore"),
                currentValue = if (appSettings.rememberBrightness) "ON" else "OFF"
            ),
            SearchableSetting(
                id = "default_aspect_mode",
                title = "Default Aspect Ratio",
                description = "Current: ${appSettings.defaultAspectMode} (Fit, Crop, Stretch, 100%, 16:9, 4:3, 21:9)",
                category = SettingsCategory.PLAYER_UI,
                type = SettingRowType.DialogChoice,
                keywords = listOf("aspect", "ratio", "scaling", "stretch", "crop", "fit", "zoom", "16:9"),
                currentValue = appSettings.defaultAspectMode
            ),
            SearchableSetting(
                id = "video_adjust_defaults",
                title = "Video Equalizer & Texture Defaults",
                description = "Configure default brightness, contrast, saturation, gamma, sharpness & denoise",
                category = SettingsCategory.PLAYER_UI,
                type = SettingRowType.DialogChoice,
                keywords = listOf("video equalizer", "brightness", "contrast", "saturation", "gamma", "sharpness", "film grain", "denoise", "deband", "color", "texture"),
                currentValue = "CONFIGURE"
            ),

            // Seekbar & Timeline
            SearchableSetting(
                id = "progress_style",
                title = "Progress Bar Style",
                description = "Currently: ${appSettings.progressBarStyle.uppercase()}",
                category = SettingsCategory.SEEKBAR,
                type = SettingRowType.DialogChoice,
                keywords = listOf("progressbar", "seekbar", "style", "youtube", "flow", "mx", "mpv", "minimal", "gradient", "timeline"),
                currentValue = appSettings.progressBarStyle.uppercase()
            ),
            SearchableSetting(
                id = "progress_thickness",
                title = "Progress Bar Thickness",
                description = "Currently: ${appSettings.progressBarThickness.uppercase()}",
                category = SettingsCategory.SEEKBAR,
                type = SettingRowType.DialogChoice,
                keywords = listOf("thickness", "thin", "medium", "thick", "height", "size", "seekbar"),
                currentValue = appSettings.progressBarThickness.uppercase()
            ),
            if (isCircularPinSeekbarStyle(appSettings.progressBarStyle)) {
                SearchableSetting(
                    id = "progress_pin",
                    title = "Seekbar Pin (Landscape)",
                    description = "Customize circular dot style, rest & excited size, and color",
                    category = SettingsCategory.SEEKBAR,
                    type = SettingRowType.DialogChoice,
                    keywords = listOf("pin", "thumb", "dot", "handle", "scrubber", "excited", "bloom", "drag", "size", "color", "ring", "halo", "seekbar"),
                    currentValue = formatSeekbarPinSummary(
                        pinStyle = appSettings.progressBarPinStyle,
                        pinSize = appSettings.progressBarPinSize,
                        pinExcitedSize = appSettings.progressBarPinExcitedSize,
                        pinColor = appSettings.progressBarPinColor
                    )
                )
            } else null,
            SearchableSetting(
                id = "enable_chapters",
                title = "Enable Chapters in Seekbar",
                description = "Show vertical divider cut notches for video chapters",
                category = SettingsCategory.SEEKBAR,
                type = SettingRowType.Switch,
                keywords = listOf("chapters", "cuts", "notches", "markers", "divider", "seekbar", "timeline"),
                currentValue = if (appSettings.enableChaptersInSeekbar) "ON" else "OFF"
            ),
            SearchableSetting(
                id = "tap_to_seek",
                title = "Tap to Seek",
                description = "Instantly jump playback to tapped timeline position",
                category = SettingsCategory.SEEKBAR,
                type = SettingRowType.Switch,
                keywords = listOf("tap to seek", "touch seek", "jump", "seek", "timeline", "scrub"),
                currentValue = if (appSettings.tapToSeek) "ON" else "OFF"
            ),
            SearchableSetting(
                id = "scrubbing_engine",
                title = "Scrubbing Engine",
                description = if (appSettings.scrubbingEngine == "mpv") "MPV Player Style (1:1 tracking, instant seek)" else "YouTube Style (Vertical fine-scrubbing, blooming thumb)",
                category = SettingsCategory.SEEKBAR,
                type = SettingRowType.DialogChoice,
                keywords = listOf("scrubbing engine", "scrub", "seek method", "mpv scrub", "youtube scrub", "seeking", "timeline"),
                currentValue = if (appSettings.scrubbingEngine == "mpv") "MPV Player" else "YouTube"
            ),
            SearchableSetting(
                id = "mpv_seek_precision",
                title = "MPV Seeking Precision",
                description = if (appSettings.mpvSeekPrecision == "fast") "Fast (Keyframes)" else "Smooth (Exact)",
                category = SettingsCategory.SEEKBAR,
                type = SettingRowType.DialogChoice,
                keywords = listOf("mpv precision", "keyframe seek", "fast seek", "smooth seek", "exact seek", "scrubbing"),
                currentValue = if (appSettings.mpvSeekPrecision == "fast") "Fast" else "Smooth"
            ),
            SearchableSetting(
                id = "enable_fine_scrubbing",
                title = "Vertical Fine Scrubbing",
                description = "Pull finger up while dragging to slow seeking speed (0.5x, 0.25x, 0.1x)",
                category = SettingsCategory.SEEKBAR,
                type = SettingRowType.Switch,
                keywords = listOf("fine scrubbing", "precision seek", "slow scrub", "pull up", "scrub speed", "timeline", "accuracy"),
                currentValue = if (appSettings.enableFineScrubbing) "ON" else "OFF"
            ),

            // Gestures & Controls
            SearchableSetting(
                id = "swipe_indicator_style",
                title = "Swipe Indicator Style",
                description = "Currently: ${getSwipeStyleShortName(appSettings.swipeOverlayStyle)}",
                category = SettingsCategory.GESTURES,
                type = SettingRowType.DialogChoice,
                keywords = listOf("swipe", "hud", "indicator", "volume", "brightness", "overlay", "morphe", "circular", "minimal"),
                currentValue = getSwipeStyleShortName(appSettings.swipeOverlayStyle)
            ),
            SearchableSetting(
                id = "enable_speed_swipe",
                title = "Top Zone Swipe for Speed",
                description = "Adjust playback speed by swiping horizontally in top zone",
                category = SettingsCategory.GESTURES,
                type = SettingRowType.Switch,
                keywords = listOf("speed swipe", "top zone", "swipe speed", "playback speed", "gesture"),
                currentValue = if (appSettings.enableSpeedSwipe) "ON" else "OFF"
            ),
            SearchableSetting(
                id = "enable_seek_swipe",
                title = "Horizontal Swipe to Seek",
                description = "Scrub video playback forward and backward by swiping horizontally",
                category = SettingsCategory.GESTURES,
                type = SettingRowType.Switch,
                keywords = listOf("swipe seek", "horizontal swipe", "scrub", "seek gesture", "timeline swipe"),
                currentValue = if (appSettings.enableSeekSwipe) "ON" else "OFF"
            ),
            SearchableSetting(
                id = "enable_volume_swipe",
                title = "Volume Swipe (Right Edge)",
                description = "Adjust volume by swiping vertically on right edge of screen",
                category = SettingsCategory.GESTURES,
                type = SettingRowType.Switch,
                keywords = listOf("volume swipe", "right edge", "volume gesture", "audio swipe"),
                currentValue = if (appSettings.enableVolumeSwipe) "ON" else "OFF"
            ),
            SearchableSetting(
                id = "enable_brightness_swipe",
                title = "Brightness Swipe (Left Edge)",
                description = "Adjust brightness by swiping vertically on left edge of screen",
                category = SettingsCategory.GESTURES,
                type = SettingRowType.Switch,
                keywords = listOf("brightness swipe", "left edge", "brightness gesture", "screen light"),
                currentValue = if (appSettings.enableBrightnessSwipe) "ON" else "OFF"
            ),
            SearchableSetting(
                id = "double_tap_seek",
                title = "Double Tap Seek Interval",
                description = "Skip forward/backward by ${appSettings.doubleTapSeekSeconds}s",
                category = SettingsCategory.GESTURES,
                type = SettingRowType.DialogChoice,
                keywords = listOf("double tap", "seek", "interval", "seconds", "skip", "fast forward", "rewind", "10s", "5s"),
                currentValue = "${appSettings.doubleTapSeekSeconds}s"
            ),
            SearchableSetting(
                id = "double_tap_animation",
                title = "Double Tap Seek Animation",
                description = "YouTube-style ripple arc with chevrons (or classic center OSD)",
                category = SettingsCategory.GESTURES,
                type = SettingRowType.Switch,
                keywords = listOf("double tap animation", "ripple", "concentric", "circle", "half moon", "chevrons", "osd"),
                currentValue = if (appSettings.doubleTapSeekAnimation) "ON" else "OFF"
            ),
            SearchableSetting(
                id = "double_tap_center_play_pause",
                title = "Double Tap Center to Play / Pause",
                description = "Double-tap the center zone of the screen to quickly play or pause playback",
                category = SettingsCategory.GESTURES,
                type = SettingRowType.Switch,
                keywords = listOf("double tap", "center", "play", "pause", "gesture", "tap play pause"),
                currentValue = if (appSettings.doubleTapCenterPlayPause) "ON" else "OFF"
            ),
            SearchableSetting(
                id = "press_hold_2x",
                title = "Enable Press & Hold Acceleration",
                description = "Hold video screen to accelerate playback speed (${appSettings.pressHoldSpeed}x)",
                category = SettingsCategory.GESTURES,
                type = SettingRowType.Switch,
                keywords = listOf("press and hold", "2x", "speed", "accelerate", "hold screen", "fast"),
                currentValue = if (appSettings.pressHold2x) "ON" else "OFF"
            ),
            SearchableSetting(
                id = "press_hold_speed",
                title = "Press & Hold Speed Multiplier",
                description = "Acceleration rate when holding screen (${appSettings.pressHoldSpeed}x)",
                category = SettingsCategory.GESTURES,
                type = SettingRowType.DialogChoice,
                keywords = listOf("press hold speed", "speed multiplier", "1.5x", "2x", "2.5x", "3x", "accelerate"),
                currentValue = "${appSettings.pressHoldSpeed}x"
            ),
            SearchableSetting(
                id = "haptics",
                title = "Haptic Feedback (Master)",
                description = "Master toggle for tactile feedback across player gestures",
                category = SettingsCategory.GESTURES,
                type = SettingRowType.Switch,
                keywords = listOf("haptics", "vibration", "vibrate", "feedback", "touch"),
                currentValue = if (appSettings.hapticFeedback) "ON" else "OFF"
            ),
            SearchableSetting(
                id = "haptic_seek",
                title = "Double-Tap Seek Click",
                description = "Crisp tactile click on double-tap seek gesture",
                category = SettingsCategory.GESTURES,
                type = SettingRowType.Switch,
                keywords = listOf("haptics", "seek", "double-tap", "vibrate"),
                currentValue = if (appSettings.hapticSeek) "ON" else "OFF"
            ),
            SearchableSetting(
                id = "haptic_seekbar",
                title = "Seekbar Tap & Scrub Click",
                description = "Tactile vibration when tapping or scrubbing timeline",
                category = SettingsCategory.GESTURES,
                type = SettingRowType.Switch,
                keywords = listOf("haptics", "seekbar", "timeline", "scrub", "vibrate"),
                currentValue = if (appSettings.hapticSeekbar) "ON" else "OFF"
            ),
            SearchableSetting(
                id = "haptic_vol_bright",
                title = "Volume & Brightness Ticks",
                description = "Tactile analog ticks when swiping 0–15 steps",
                category = SettingsCategory.GESTURES,
                type = SettingRowType.Switch,
                keywords = listOf("haptics", "volume", "brightness", "ticks", "vibrate"),
                currentValue = if (appSettings.hapticVolumeBrightness) "ON" else "OFF"
            ),
            SearchableSetting(
                id = "haptic_lock",
                title = "Screen Lock Click",
                description = "Mechanical latch click on screen lock / unlock",
                category = SettingsCategory.GESTURES,
                type = SettingRowType.Switch,
                keywords = listOf("haptics", "lock", "unlock", "vibrate"),
                currentValue = if (appSettings.hapticLock) "ON" else "OFF"
            ),

            // Background & Notification
            SearchableSetting(
                id = "background_play_default",
                title = "Background Play by Default",
                description = "Continue playing audio with media notification when app is minimized",
                category = SettingsCategory.NOTIFICATION,
                type = SettingRowType.Switch,
                keywords = listOf("background", "audio", "play", "notification", "lock", "screen", "minimize", "music"),
                currentValue = if (appSettings.backgroundPlayDefault) "ON" else "OFF"
            ),
            SearchableSetting(
                id = "notification_clean_title",
                title = "Clean Video Title",
                description = "Remove file extensions (.mp4, .mkv) and clean folder paths from notification",
                category = SettingsCategory.NOTIFICATION,
                type = SettingRowType.Switch,
                keywords = listOf("notification", "clean title", "file extension", "name", "title", "path", "background"),
                currentValue = if (appSettings.notificationCleanTitle) "ON" else "OFF"
            ),
            SearchableSetting(
                id = "notification_show_thumbnail",
                title = "Video Thumbnail Artwork",
                description = "Display 1:1 video frame thumbnail in notification header and lock screen",
                category = SettingsCategory.NOTIFICATION,
                type = SettingRowType.Switch,
                keywords = listOf("notification", "thumbnail", "artwork", "cover", "poster", "image", "lock screen"),
                currentValue = if (appSettings.notificationShowThumbnail) "ON" else "OFF"
            ),
            SearchableSetting(
                id = "notification_custom_slots",
                title = "5-Slot Notification Buttons",
                description = "Customize the 5 action buttons shown in Android media notification",
                category = SettingsCategory.NOTIFICATION,
                type = SettingRowType.Action,
                keywords = listOf("notification", "buttons", "actions", "slots", "repeat", "previous", "next", "seek", "rewind", "close"),
                currentValue = "5 slots"
            ),

            // Audio & Engine
            SearchableSetting(
                id = "audio_equalizer_preset",
                title = "Audio Equalizer Preset",
                description = "Current: ${appSettings.defaultEqualizerPreset} (Flat, Bass Boost, Vocal, Treble, Rock, Classical, Custom)",
                category = SettingsCategory.AUDIO_ENGINE,
                type = SettingRowType.DialogChoice,
                keywords = listOf("equalizer", "eq", "preset", "bass", "treble", "vocal", "rock", "classical", "sound", "audio"),
                currentValue = appSettings.defaultEqualizerPreset
            ),
            SearchableSetting(
                id = "audio_equalizer_10band",
                title = "10-Band Graphic Audio Equalizer",
                description = "Fine-tune 31Hz – 16kHz frequency bands (-12dB .. +12dB)",
                category = SettingsCategory.AUDIO_ENGINE,
                type = SettingRowType.DialogChoice,
                keywords = listOf("equalizer", "10 band", "graphic", "frequency", "hz", "khz", "sliders", "decibel", "sound"),
                currentValue = appSettings.defaultEqualizerPreset
            ),
            SearchableSetting(
                id = "audio_language",
                title = "Preferred Audio Language",
                description = "Default language priority for dual or multi-audio video tracks (${appSettings.defaultAudioLanguage.uppercase()})",
                category = SettingsCategory.AUDIO_ENGINE,
                type = SettingRowType.DialogChoice,
                keywords = listOf("audio language", "alang", "stream", "track", "dual audio", "japanese", "english"),
                currentValue = appSettings.defaultAudioLanguage.uppercase()
            ),
            SearchableSetting(
                id = "audio_drc",
                title = "Dynamic Range Compression (Night Mode)",
                description = "EBU R128 loudness normalization for clear dialogue and controlled loud action",
                category = SettingsCategory.AUDIO_ENGINE,
                type = SettingRowType.Switch,
                keywords = listOf("drc", "night mode", "loudnorm", "audio compression", "dialogue", "normalizer"),
                currentValue = if (appSettings.audioDrc) "ON" else "OFF"
            ),
            SearchableSetting(
                id = "audio_pitch",
                title = "Audio Pitch Preservation",
                description = "Preserves natural human vocal pitch when playing at high speed via scaletempo",
                category = SettingsCategory.AUDIO_ENGINE,
                type = SettingRowType.Switch,
                keywords = listOf("pitch", "time stretching", "chipmunk", "scaletempo", "speed"),
                currentValue = if (appSettings.audioPitchCorrection) "ON" else "OFF"
            ),
            SearchableSetting(
                id = "volume_boost",
                title = "Volume Boost (>100%)",
                description = "Enables software audio amplification up to 200% for quiet recordings",
                category = SettingsCategory.AUDIO_ENGINE,
                type = SettingRowType.Switch,
                keywords = listOf("volume boost", "boost", "loud", "amplifier", "200%", "quiet video"),
                currentValue = if (appSettings.enableVolumeBoost) "ON" else "OFF"
            ),
            SearchableSetting(
                id = "auto_play_next",
                title = "Play Next Video Automatically",
                description = "Seamlessly play next video in active folder upon completion",
                category = SettingsCategory.AUDIO_ENGINE,
                type = SettingRowType.Switch,
                keywords = listOf("auto play", "next video", "advance", "continuous", "queue", "playback"),
                currentValue = if (appSettings.autoPlayNext) "ON" else "OFF"
            ),
            SearchableSetting(
                id = "default_playback_speed",
                title = "Default Playback Speed",
                description = "Current: ${appSettings.defaultPlaybackSpeed}x",
                category = SettingsCategory.AUDIO_ENGINE,
                type = SettingRowType.DialogChoice,
                keywords = listOf("speed", "rate", "playback speed", "fast", "slow", "1.25x", "1.5x"),
                currentValue = "${appSettings.defaultPlaybackSpeed}x"
            ),
            SearchableSetting(
                id = "default_loop_mode",
                title = "Default Repeat Mode",
                description = "Current: ${appSettings.defaultLoopMode} (Off, Repeat One, Repeat All)",
                category = SettingsCategory.AUDIO_ENGINE,
                type = SettingRowType.DialogChoice,
                keywords = listOf("repeat", "loop", "single", "playlist", "continuous"),
                currentValue = appSettings.defaultLoopMode
            ),

            // Subtitles & Language
            SearchableSetting(
                id = "subtitles_enabled_default",
                title = "Subtitles Enabled by Default",
                description = "Automatically enable subtitles when available on video load",
                category = SettingsCategory.SUBTITLES,
                type = SettingRowType.Switch,
                keywords = listOf("subtitle", "sub", "captions", "cc", "enable", "auto"),
                currentValue = if (appSettings.subtitlesEnabledByDefault) "ON" else "OFF"
            ),
            SearchableSetting(
                id = "subtitle_language",
                title = "Preferred Subtitle Language",
                description = "Current: ${appSettings.defaultSubtitleLanguage.uppercase()}",
                category = SettingsCategory.SUBTITLES,
                type = SettingRowType.DialogChoice,
                keywords = listOf("subtitle", "language", "lang", "slang", "english", "spanish", "audio stream"),
                currentValue = appSettings.defaultSubtitleLanguage.uppercase()
            ),
            SearchableSetting(
                id = "subtitle_font_size",
                title = "Subtitle Font Size",
                description = "Current: ${appSettings.subtitleFontSize}pt",
                category = SettingsCategory.SUBTITLES,
                type = SettingRowType.DialogChoice,
                keywords = listOf("subtitle", "size", "font", "text size", "pt", "large"),
                currentValue = "${appSettings.subtitleFontSize}pt"
            ),
            SearchableSetting(
                id = "subtitle_text_color",
                title = "Subtitle Text Color",
                description = "Color of rendered subtitle text",
                category = SettingsCategory.SUBTITLES,
                type = SettingRowType.DialogChoice,
                keywords = listOf("subtitle", "color", "white", "yellow", "cyan", "green"),
                currentValue = appSettings.subtitleTextColor
            ),
            SearchableSetting(
                id = "subtitle_background_box",
                title = "Subtitle Background Box",
                description = "Background scrim opacity behind text (${appSettings.subtitleBackgroundOpacity}%)",
                category = SettingsCategory.SUBTITLES,
                type = SettingRowType.DialogChoice,
                keywords = listOf("subtitle box", "scrim", "background", "opacity", "black box"),
                currentValue = "${appSettings.subtitleBackgroundOpacity}%"
            ),
            SearchableSetting(
                id = "subtitle_bold",
                title = "Bold Subtitles",
                description = "Render subtitles in bold weight for increased legibility",
                category = SettingsCategory.SUBTITLES,
                type = SettingRowType.Switch,
                keywords = listOf("subtitle", "bold", "thick", "weight", "heavy"),
                currentValue = if (appSettings.subtitleBold) "ON" else "OFF"
            ),
            SearchableSetting(
                id = "subtitle_border",
                title = "Text Outline & Border",
                description = "Draw high-contrast outline behind subtitle characters",
                category = SettingsCategory.SUBTITLES,
                type = SettingRowType.Switch,
                keywords = listOf("subtitle", "border", "outline", "stroke", "shadow", "contrast"),
                currentValue = if (appSettings.subtitleBorderEnabled) "ON" else "OFF"
            ),
            SearchableSetting(
                id = "subtitle_position",
                title = "Vertical Position",
                description = "Vertical screen placement (${appSettings.subtitlePosition}%)",
                category = SettingsCategory.SUBTITLES,
                type = SettingRowType.DialogChoice,
                keywords = listOf("subtitle", "position", "vertical", "top", "center", "bottom"),
                currentValue = "${appSettings.subtitlePosition}%"
            ),
            SearchableSetting(
                id = "subtitle_margin",
                title = "Bottom Margin",
                description = "Current: ${appSettings.subtitleMarginY}px bottom screen spacing",
                category = SettingsCategory.SUBTITLES,
                type = SettingRowType.DialogChoice,
                keywords = listOf("subtitle", "margin", "padding", "spacing", "offset", "px"),
                currentValue = "${appSettings.subtitleMarginY}px"
            ),
            SearchableSetting(
                id = "subtitle_ass_override",
                title = "Override Subtitle Styles",
                description = when (appSettings.subtitleAssOverride) {
                    "strip" -> "Strip formatting tags from .ass subtitles"
                    "no" -> "Preserve embedded styling and positions"
                    else -> "Force player font size, colors & margins (Default)"
                },
                category = SettingsCategory.SUBTITLES,
                type = SettingRowType.DialogChoice,
                keywords = listOf("sub-ass", "override", "fansub", "strip", "force", "styling"),
                currentValue = appSettings.subtitleAssOverride.uppercase()
            ),
            SearchableSetting(
                id = "subtitle_encoding",
                title = "Subtitle Character Encoding",
                description = "Codepage for non-UTF-8 external subtitle files (${appSettings.subtitleEncoding.uppercase()})",
                category = SettingsCategory.SUBTITLES,
                type = SettingRowType.DialogChoice,
                keywords = listOf("encoding", "codepage", "subtitles", "windows-1256", "utf-8", "mojibake"),
                currentValue = appSettings.subtitleEncoding.uppercase()
            ),
            SearchableSetting(
                id = "live_caption",
                title = "Device Live Transcription",
                description = "Open Android on-device Live Caption accessibility system settings",
                category = SettingsCategory.SUBTITLES,
                type = SettingRowType.Action,
                keywords = listOf("live caption", "transcription", "speech", "accessibility", "system"),
                currentValue = "SYSTEM"
            ),
            SearchableSetting(
                id = "subtitle_provider",
                title = "Online Subtitles Provider",
                description = "Current: ${appSettings.subtitleDefaultProvider}",
                category = SettingsCategory.SUBTITLES,
                type = SettingRowType.DialogChoice,
                keywords = listOf("subtitle", "provider", "download", "online", "opensubtitles", "subdl", "search"),
                currentValue = appSettings.subtitleDefaultProvider
            ),

            // Advanced & Engine (Lab)
            SearchableSetting(
                id = "privacy_mode",
                title = "Privacy / Total Local Mode",
                description = "Totally cuts off all internet & local network access. Silences casting, online subtitles, stream playback, and LAN discovery.",
                category = SettingsCategory.LAB,
                type = SettingRowType.Switch,
                keywords = listOf("privacy", "network", "telemetry", "block", "silence", "offline", "airplane", "local"),
                currentValue = if (appSettings.privacyMode) "ON" else "OFF"
            ),
            SearchableSetting(
                id = "hwdec_profile",
                title = "Hardware Decoding Profile",
                description = when (appSettings.hardwareDecodingProfile) {
                    "mediacodec-copy" -> "HW+ (Hardware Copy)"
                    "sw" -> "SW (Software CPU decoding)"
                    else -> "HW (Direct Surface) - Recommended"
                },
                category = SettingsCategory.LAB,
                type = SettingRowType.DialogChoice,
                keywords = listOf("hwdec", "hardware", "software", "mediacodec", "render", "decoder"),
                currentValue = when (appSettings.hardwareDecodingProfile) {
                    "mediacodec-copy" -> "HW+"
                    "sw" -> "SW"
                    else -> "HW"
                }
            ),
            SearchableSetting(
                id = "hdr_mode",
                title = "HDR Video Output Mode",
                description = when (appSettings.hdrMode) {
                    "hdr" -> "Always HDR (Force 10-bit HDR output)"
                    "sdr" -> "SDR Only (Disable HDR & tone-map)"
                    else -> "Auto (Dynamic Adaptive - Recommended)"
                },
                category = SettingsCategory.LAB,
                type = SettingRowType.DialogChoice,
                keywords = listOf("hdr", "sdr", "high dynamic range", "color mode", "10-bit", "bt.2020", "dolby vision", "hlg", "tone mapping"),
                currentValue = when (appSettings.hdrMode) {
                    "hdr" -> "Always HDR"
                    "sdr" -> "SDR Only"
                    else -> "Auto"
                }
            ),
            SearchableSetting(
                id = "settings_backup",
                title = "Backup & Export/Import Settings",
                description = "Export all settings and custom layouts as JSON to file or clipboard, or restore a backup",
                category = SettingsCategory.LAB,
                type = SettingRowType.Action,
                keywords = listOf("backup", "export", "import", "restore", "transfer", "save settings", "json", "cloud", "sync", "schema v2"),
                currentValue = "JSON"
            ),
            SearchableSetting(
                id = "copy_diagnostics",
                title = "Copy System Diagnostics",
                description = "Copies device model, Android OS version, MPV library build, and decoder status to clipboard",
                category = SettingsCategory.LAB,
                type = SettingRowType.Action,
                keywords = listOf("diagnostics", "device", "model", "build", "mpv", "clipboard"),
                currentValue = "COPY"
            ),
            SearchableSetting(
                id = "mpv_log_level",
                title = "MPV Engine Log Level",
                description = "Console logging verbosity for player engine events (${appSettings.mpvLogLevel.uppercase()})",
                category = SettingsCategory.LAB,
                type = SettingRowType.DialogChoice,
                keywords = listOf("log", "verbosity", "console", "error", "warn", "info", "debug"),
                currentValue = appSettings.mpvLogLevel.uppercase()
            ),
            SearchableSetting(
                id = "clear_sub_cache",
                title = "Subtitle Download Cache",
                description = "Temporarily downloaded online subtitle cache",
                category = SettingsCategory.LAB,
                type = SettingRowType.Action,
                keywords = listOf("subtitle cache", "cache", "clear", "downloads"),
                currentValue = "CLEAR"
            ),
            SearchableSetting(
                id = "reset_settings",
                title = "Reset All Settings to Defaults",
                description = "Restore all app configuration and layouts to clean factory defaults",
                category = SettingsCategory.LAB,
                type = SettingRowType.Action,
                keywords = listOf("reset", "factory", "default", "restore defaults", "clean"),
                currentValue = "RESET"
            ),
            SearchableSetting(
                id = "folder_color",
                title = "Folder Color",
                description = "Customize folder icon color or follow theme preset",
                category = SettingsCategory.THEME,
                type = SettingRowType.DialogChoice,
                keywords = listOf("folder", "color", "tint", "hex", "palette"),
                currentValue = if (appSettings.customFolderColorHex.isNotBlank()) appSettings.customFolderColorHex.uppercase() else "DEFAULT"
            ),
            SearchableSetting(
                id = "badge_color",
                title = "Badge Color",
                description = "Customize folder count and NEW video badge color",
                category = SettingsCategory.LIBRARY,
                type = SettingRowType.DialogChoice,
                keywords = listOf("badge", "count", "new", "pill", "color", "tint", "hex", "palette"),
                currentValue = if (appSettings.customBadgeColorHex.isNotBlank()) appSettings.customBadgeColorHex.uppercase() else "DEFAULT"
            ),
            SearchableSetting(
                id = "bottom_nav_bar_config",
                title = "Bottom Navigation Bar",
                description = "Configure tabs, visibility, and rearrange ribbon order",
                category = SettingsCategory.LIBRARY,
                type = SettingRowType.DialogChoice,
                keywords = listOf("bottom", "nav", "tabs", "local", "network", "recent", "playlist", "search", "settings"),
                currentValue = "CONFIG"
            ),
            SearchableSetting(
                id = "progress_color",
                title = "Progress Bar Color",
                description = "Choose accent color for the seekbar fill",
                category = SettingsCategory.SEEKBAR,
                type = SettingRowType.DialogChoice,
                keywords = listOf("progress", "seekbar", "color", "accent"),
                currentValue = appSettings.progressBarColor.uppercase()
            ),
            SearchableSetting(
                id = "filmstrip_style",
                title = "Filmstrip Style",
                description = "Carousel Cards or Proportional Filmstrip ribbon",
                category = SettingsCategory.SEEKBAR,
                type = SettingRowType.DialogChoice,
                keywords = listOf("filmstrip", "carousel", "ribbon", "preview", "seekbar"),
                currentValue = appSettings.filmstripStyle.uppercase()
            ),
            SearchableSetting(
                id = "volume_hud_color",
                title = "Volume HUD Color",
                description = "Customize right-edge volume swipe indicator color",
                category = SettingsCategory.GESTURES,
                type = SettingRowType.DialogChoice,
                keywords = listOf("volume", "hud", "color", "swipe"),
                currentValue = if (appSettings.customVolumeColorHex.isNotBlank()) appSettings.customVolumeColorHex.uppercase() else "DEFAULT"
            ),
            SearchableSetting(
                id = "brightness_hud_color",
                title = "Brightness HUD Color",
                description = "Customize left-edge brightness swipe indicator color",
                category = SettingsCategory.GESTURES,
                type = SettingRowType.DialogChoice,
                keywords = listOf("brightness", "hud", "color", "swipe"),
                currentValue = if (appSettings.customBrightnessColorHex.isNotBlank()) appSettings.customBrightnessColorHex.uppercase() else "DEFAULT"
            ),
            SearchableSetting(
                id = "portrait_swipe_down_action",
                title = "Portrait Video Swipe-Down",
                description = "Collapse to Fullscreen Portrait (State 1) or minimize into miniplayer",
                category = SettingsCategory.GESTURES,
                type = SettingRowType.DialogChoice,
                keywords = listOf("portrait", "swipe down", "collapse", "miniplayer", "state 1"),
                currentValue = if (appSettings.portraitSwipeDownAction == "minimize_miniplayer") "MINIPLAYER" else "COLLAPSE"
            ),
            SearchableSetting(
                id = "subtitle_directory",
                title = "Subtitle Directory",
                description = "Custom search folder for external subtitle files",
                category = SettingsCategory.SUBTITLES,
                type = SettingRowType.DialogChoice,
                keywords = listOf("subtitle", "directory", "folder", "path", "srt", "ass"),
                currentValue = "CUSTOM"
            ),
            SearchableSetting(
                id = "fcast_broadcaster",
                title = "FCast Broadcaster (Cast to Screens)",
                description = "Broadcast local videos to Smart TVs, FCast, Chromecast & AirPlay",
                category = SettingsCategory.LAB,
                type = SettingRowType.Switch,
                keywords = listOf("fcast", "cast", "tv", "broadcast", "chromecast", "airplay"),
                currentValue = if (appSettings.fcastBroadcasterEnabled && !appSettings.privacyMode) "ON" else "OFF"
            ),
            SearchableSetting(
                id = "fcast_subtitles",
                title = "Broadcast Subtitles",
                description = "Stream sibling subtitle files when casting to TV",
                category = SettingsCategory.LAB,
                type = SettingRowType.Switch,
                keywords = listOf("fcast", "cast", "subtitles", "tv", "srt"),
                currentValue = if (appSettings.fcastAutoServeSubtitles && !appSettings.privacyMode) "ON" else "OFF"
            ),
            SearchableSetting(
                id = "fcast_receiver_enabled",
                title = "FCast Receiver (Allow Receiving Casts)",
                description = "Advertise this device on Wi-Fi to receive incoming cast streams",
                category = SettingsCategory.LAB,
                type = SettingRowType.Switch,
                keywords = listOf("fcast", "receiver", "listen", "cast", "enable"),
                currentValue = if (appSettings.fcastReceiverEnabled && !appSettings.privacyMode) "ON" else "OFF"
            ),
            SearchableSetting(
                id = "fcast_receiver",
                title = "FCast Receiver (Background Listening)",
                description = "Listen for incoming cast streams when minimized",
                category = SettingsCategory.LAB,
                type = SettingRowType.Switch,
                keywords = listOf("fcast", "receiver", "listen", "background", "cast"),
                currentValue = if (appSettings.fcastReceiverEnabled && appSettings.fcastReceiverBackground && !appSettings.privacyMode) "ON" else "OFF"
            ),
            SearchableSetting(
                id = "fcast_device_name",
                title = "Device Display Name",
                description = "Custom receiver name shown to casting devices",
                category = SettingsCategory.LAB,
                type = SettingRowType.DialogChoice,
                keywords = listOf("fcast", "device", "name", "cast"),
                currentValue = appSettings.fcastDeviceName.ifBlank { "DEFAULT" }
            ),
            SearchableSetting(
                id = "fcast_pairing_hub",
                title = "FCast Receiver Pairing Hub",
                description = "Open QR code pairing and live receiver standby screen",
                category = SettingsCategory.LAB,
                type = SettingRowType.Action,
                keywords = listOf("fcast", "qr", "pairing", "hub", "receiver"),
                currentValue = if (appSettings.privacyMode) "OFFLINE" else "QR HUB"
            ),
            SearchableSetting(
                id = "replay_onboarding_tour",
                title = "Replay Welcome Tour",
                description = "Re-open the 4-step FreedomPlayer setup & feature tour",
                category = SettingsCategory.LAB,
                type = SettingRowType.Action,
                keywords = listOf("tour", "onboarding", "welcome", "intro", "guide", "replay"),
                currentValue = "OPEN"
            ),
            SearchableSetting(
                id = "about_freedom_player",
                title = "About FreedomPlayer",
                description = "App version, offline-first architecture, and zero-telemetry info",
                category = SettingsCategory.LAB,
                type = SettingRowType.Action,
                keywords = listOf("about", "version", "freedomplayer", "info"),
                currentValue = "INFO"
            )
        )

internal fun getSwipeStyleLabel(style: String): String = when (style) {
    SwipeOverlayStyles.VERTICAL_MINIMAL -> "Vertical Minimal Capsule (NextPlayer)"
    SwipeOverlayStyles.CIRCULAR -> "Circular Ring Gauge (Flow / Morphe)"
    SwipeOverlayStyles.MORPHE_VERTICAL -> "YouTube Morphe Vertical (Authentic)"
    SwipeOverlayStyles.VERTICAL_MONOCHROME -> "Vertical Minimal Monochrome"
    SwipeOverlayStyles.IOS_PILL -> "iOS Control Center Liquid Pill"
    SwipeOverlayStyles.M3_WAVY -> "Flow Vertical (M3 Wavy)"
    else -> "Vertical Bar (Classic Freedom Default)"
}

internal fun getSwipeStyleShortName(style: String): String = when (style) {
    SwipeOverlayStyles.VERTICAL_MINIMAL -> "CAPSULE"
    SwipeOverlayStyles.CIRCULAR -> "CIRCULAR"
    SwipeOverlayStyles.MORPHE_VERTICAL -> "MORPHE"
    SwipeOverlayStyles.VERTICAL_MONOCHROME -> "MONOCHROME"
    SwipeOverlayStyles.IOS_PILL -> "IOS PILL"
    SwipeOverlayStyles.M3_WAVY -> "M3 WAVY"
    else -> "DEFAULT"
}

