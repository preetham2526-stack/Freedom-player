# FreedomPlayer — Regression Checklist

> **Purpose**: Verify after every edit session that existing features still work.
> Update this file whenever new features are added.
> Last updated: 2026-10-29 (dev164)

---

## Mandatory Invariants Gate (Startup & Network Streaming)

### App Startup & Main-Thread Health (< 400ms Baseline)
- [ ] `app_settings` in FastPrefs is lean (< 4KB); no layout presets or unbounded lists packed inside
- [ ] No synchronous file I/O or heavy JSON deserialization on main thread in `MainActivity.onCreate` or `BrowserScreenV2`
- [ ] Zero `SideEffect` window insets layout manipulation in `MainAppHost.kt` (only `LaunchedEffect`)
- [ ] R8 Bytecode Minification (`isMinifyEnabled = true` in `app/build.gradle.kts`) enabled for all release builds
- [ ] Measured cold-launch time via `adb shell am start -W` is strictly <= 450ms on target phone

### MPV Surface Lifecycle & Streaming Stability (Zero Crashes)
- [ ] `MpvInitializer.kt` does NOT set `vo=gpu` before surface attachment
- [ ] `FreedomVideoSurface.kt` activates `vo=gpu` ONLY inside `surfaceCreated` after `attachSurface`
- [ ] `FreedomVideoSurface.kt` sets `vo="null"` and `force-window="no"` inside `surfaceDestroyed` before `detachSurface`
- [ ] Demuxer buffer capped at `32MiB` max / `16MiB` back bytes; `demuxer-readahead-secs` is NEVER set
- [ ] Decoder fallback in `FreedomVideoSurface.kt` uses `else -> "auto"` (supports software fallback for unsupported streams)
- [ ] External launch test: `Solid Explorer` (SMB) & `Jellyfin` ("Open with Freedom Player") opens on first try with 0ms delay and zero crashes on scrubbing

---

## Browser Screen (BrowserScreenV2)

### Core Navigation
- [ ] App opens to **root folder list** (not inside a previously opened folder)
- [ ] Tap folder → opens video list inside that folder
- [ ] Back button from inside folder → returns to root folder list
- [ ] Back button from root → exits app (or standard Android behavior)

### Pull-to-Refresh & Auto-Reload
- [ ] Swipe down → pull-to-refresh triggers (with Morphe pill indicator)
- [ ] Auto-reload on resume from background (when enabled in settings)
- [ ] 3-dot menu → "Refresh" option works

### Hamburger Menu
- [ ] Left edge swipe (startX < 120px) → opens hamburger menu drawer
- [ ] Drawer opens with slide-in animation (280ms)
- [ ] Right-to-left swipe → closes drawer with slide-out animation (240ms)
- [ ] Scrim tap → closes drawer

### Multi-Selection (Contextual Action Bar)
- [ ] Long-press item → enters multi-selection mode (with haptic if enabled)
- [ ] Selection header shows count, Delete icon, Share icon, 3-dot overflow
- [ ] Share works for selected items
- [ ] Delete shows confirmation dialog, then deletes
- [ ] Copy To → FolderPickerBottomSheetV2 → copies with folder preservation
- [ ] Move To → FolderPickerBottomSheetV2 → moves safely (intra/cross-volume)
- [ ] Rename works (with keyboard auto-focus)
- [ ] Properties dialog works (single & multi)
- [ ] "Open with" appears for single video selection
- [ ] "Copy path to clipboard" appears for single selection
- [ ] Add/Remove Favorites works for folder selections

### View Type & Layout
- [ ] "Change view type" → Grid/List modal works for folders
- [ ] Per-folder view type override works (tick "Use for this folder only")
- [ ] Global default view type applies to new folders
- [ ] Folder column count adjustment works with per-folder vs all-folders scope
- [ ] Video column count adjustment works with per-folder vs all-folders scope
- [ ] Last played video/folder title highlighted in Cinema Azure (#0A84FF) across folder and video lists
- [ ] Last played folder icon displays delicate white outline
- [ ] Unopened "NEW" badge appears strictly on unwatched videos (lastPlayedAtMs == 0L) and is preserved across quick video exits (<5s)
- [ ] 5 Curated Themes (Cinema Dark, Pure OLED Black, Studio Charcoal, Warm Sepia, Clean Light) render with balanced contrast and zero candy store clash
- [ ] Entering folder with "Scroll to last played" scrolls to center last played video with double-blink highlight (dev135 baseline)

### Sort & Group
- [ ] Sort dialog works (Date, Title, Size, Duration)
- [ ] Sort scope: "This folder only" vs "All folders" works
- [ ] Per-folder sort persists across restarts
- [ ] Group By works with per-folder scope
- [ ] Playback skip order matches active sort

### Search
- [ ] Search filters folder/video list in real-time
- [ ] Long-press search video result navigates to containing folder without breaking scroll state

### Fast Scrollbar (dev130 - MX Player Option A Architecture)
- [ ] Sleek 4dp pill expanding smoothly to 8dp on active thumb drag
- [ ] Zero idle edge hijacking: touch down along screen edge flings the list naturally without accidental thumb capture
- [ ] Drag activates strictly when touch down lands on the thumb
- [ ] Fully clears system navigation bar padding (`WindowInsets.navigationBars`)

### Folder Entry & Last Played Highlight (dev131)
- [ ] Settings ➔ Library ➔ "Scroll to Last Played Video" switch toggles state cleanly and persists
- [ ] When ON: Entering a folder automatically jumps to and centers the last played video in both List and Grid views
- [ ] When ON: Target video pulses a 2.dp accent-colored rounded border twice (940ms) with zero layout shift
- [ ] When OFF: Entering a folder consistently opens at the very top (`0, 0`) with stale scroll cache cleared
- [ ] Dynamic Navigation Bar Clearance (dev129): All list and grid items, titles, and duration pills are 100% visible above 3-button navigation bars
- [ ] Dynamic app theming: inherits LocalFreedomColors.current.accent and outlineVariant frosted border across all themes
- [ ] Completely invisible (0% alpha) when idle
- [ ] Instant 1:1 synchronous lockstep tracking during list scrolling: zero lag, zero spring cancellations
- [ ] 1.5-second (1500ms) lingering visibility before smooth 300ms fade-out
- [ ] Fossify One-Way Gate: dragging thumb isolates thumb position from list layout feedback with zero fighting/jitter
- [ ] Sub-pixel continuous scrolling: dragging thumb dispatches exact pixel offsets via scrollToItem(index, scrollOffset)
- [ ] Fossify Track-Tap: tapping empty space on the track immediately centers the thumb and scrolls to that position
- [ ] Conflated single Job dispatch: prevents coroutine queuing during rapid 120Hz/240Hz dragging
- [ ] 100% silent (zero motor haptics)

### Samsung One UI Settings Redesign & Search Deep-Linking (dev132)
- [ ] Settings decoupled from dynamic theme: pure #000000 AMOLED background, #1C1C1E rounded cards (24dp), and #0C80DF Samsung Blue accents
- [ ] One UI cards, preference rows, switch rows, and segmented pills render consistently across all subpages
- [ ] Settings search: tapping a search result navigates to subpage, auto-scrolls to center target row, and pulses double-blink highlight
- [ ] Folder view mode (List / Grid) and Video view mode (List / Grid) segmented pill toggle works directly in Subpages
- [ ] Browser folder last-played video tracking and watch timestamp sync work seamlessly


### Create Folder
- [ ] "Create folder" dialog → keyboard auto-focuses → creates folder

---

## Player Screen (PlayerScreen)

### Core Playback
- [ ] Video plays on tap from browser
- [ ] Launch video from portrait to landscape: rotation settling latch shields chrome during Android WindowManager ScreenRotationAnimation (zero 45-degree tilted UI scramble; controls smoothly fade in once settled; zero phantom 48dp right margin on gesture nav)
- [ ] Smart Resume dialog appears (Ask/Resume/Start Fresh)
- [ ] Video surface survives app-switch (no black screen on resume)
- [ ] Video surface survives navigation to Settings and back (EGL context cleanly resets via vo="null" and restores via vo="gpu" + vid, eliminating black screen / audio-only defect)
- [ ] PiP mode works (Seek -5s, Play/Pause, Seek +5s remote actions)
- [ ] PiP close → pauses playback
- [ ] Universal External Player result reporting works (compatible with mpv-android, MX Player, VLC extras; callingActivity fallback; RESULT_CANCELED for unplayed files)

### Controls & Gestures
- [ ] Controls auto-show on tap, auto-hide after timeout (2-6s configurable)
- [ ] Double-tap seek works with expanding concentric circular ripples anchored strictly to screen edge
- [ ] Double-tap seek directional isolation (tapping forward only ripples right side, tapping backward only ripples left side)
- [ ] Multi-tap accumulation works on rapid 3x, 4x taps (+5s → +10s → +15s) with 700ms dismiss timer reset
- [ ] Double-tap seek works in Landscape, Portrait State 1 (fullscreen), and Portrait State 2 (YouTube mode / bottom panel open)
- [ ] "Double Tap Seek Animation" toggle switch in Settings → Gestures & Controls smoothly toggles between ripple rings and classic center OSD pill
- [ ] Press-and-hold → 2x speed
- [ ] Seekbar scrubbing works with haptic
- [ ] Lock/unlock works (portrait & landscape) with haptic
- [ ] Swipe Indicator Style works across all styles:
  - Vertical Bar (Default): classic edge bar + center OSD pill
  - YouTube Morphe Vertical (Authentic): 40dp borderless dark stadium capsule, 3dp ultra-thin liquid progress needle, 40dp edge margin, dynamic 4-tier volume & 5-tier brightness vectors
  - YouTube Morphe Minimal (Compact): 40dp borderless dark stadium capsule with dynamic tiered glyph & level (trackless)
  - Vertical Minimal Capsule: NextPlayer standing capsule with embedded icon, 8dp track & value
  - Vertical Minimal Monochrome: Frameless minimal vertical bar with dull monochrome white accents
  - Circular Ring Gauge: 96dp centered circular gauge
  - Circular Minimal Dial: 56dp compact dial
  - Horizontal Bar: floating horizontal slider capsule
  - Horizontal Minimal Top: slim top-docked line
  - Minimal Pill Center: frosted pill with icon and value
- [ ] Redundant center OSD pill suppressed when modern embedded styles are selected
- [ ] "Swipe to Change Speed" gesture: horizontal swipe in top 28% zone adjusts speed (0.25x-3.0x) with speed HUD

### Progress Bar
- [ ] All 6 styles render correctly: Original MPV Player, YouTube, Flow, MX, Minimal, Gradient Glow
- [ ] Original MPV Player flat bar style features vertical scrub handle and crisp white chapter divider ticks
- [ ] Universal chapter segmentation parity works across all styles (YouTube, Flow, MX, Minimal, Gradient Glow, MPV)
- [ ] All 3 thicknesses work: Thin, Medium, Thick
- [ ] Bookmark blocks (dull amber yellow, 7dp) show on progress bar
- [ ] No startup progress bar flash (frame-0 fastPrefs)
- [ ] Landscape gesture scrub overlay (controls hidden): progress bar track is flushed directly to screen bottom edge-to-edge with timestamps 4dp above track

### Seekbar Touch Target Fix (dev135)
- [ ] Touch anywhere within ±24dp of the track center registers correctly across all 7 styles and all 3 thicknesses
- [ ] Visual track position is unchanged — no layout shift or vertical jump when touch container is enlarged to 48dp
- [ ] Timestamps and sibling buttons (lock, aspect, etc.) are NOT displaced by the 48dp touch container
- [ ] Landscape bottom bar seekbar: 48dp touch height with `trackCenterY = 8.dp` centering works in both center-cluster and bottom-bar modes
- [ ] Custom Studio Token `seek_bar` tokens respect the 48dp touch container regardless of user-configured track thickness
- [ ] Scrub thumb drags respond immediately on touch-down (no first-tap dead zone)

### Subtitles & Online Search
- [ ] Vertical Position slider scales 0..100% (reaching bottom-most 100%) with independent pixel bottom margins (0..150px)
- [ ] `sub-pos=100` applies correctly as default
- [ ] Online Subtitles: 3-dot popup menu on each result offering "Use & Apply" vs "Download only"
- [ ] "Download only" saves directly to `Downloads/FreedomSubtitles/` with confirmation toast
- [ ] Provider selector dropdown works (OpenSubtitles.org, OpenSubtitles.com, SubDL.com, YTS Subs, Google .srt)
- [ ] Clicking SEARCH button repeatedly or a second time never crashes the app (safe coroutine job cancellation)
- [ ] Online subtitles dialog never flows out of video player screen in landscape or portrait

### Aspect Ratio
- [ ] Tap aspect icon → cycles through 7 modes
- [ ] Long-press → opens AspectSelectorModalV2
- [ ] All 7 modes work correctly via native MPV GPU compositor

### Navigation Controls & Orientation
- [ ] Skip next video works (follows folder sort order)
- [ ] Skip previous video works
- [ ] Next/Previous video switch in landscape never rotates momentarily to portrait (orientation lock maintained)
- [ ] Portrait Rotate Icon: State 1 and State 2 swapped icons with orientation lock bypass
- [ ] Auto-play next works on video end
- [ ] Back button → returns to browser

### Layout & Visibility
- [ ] Landscape bottom bar: enlarged buttons, centered cluster at 68% width
- [ ] Sunken progress bar near bottom edge
- [ ] Landscape subtitle side panel works
- [ ] Per-screen component visibility settings respected independently for both landscape mode screens

### System Bars (Independent Toggles)
- [ ] "Show Status Bar with Controls" toggle works independently
- [ ] "Show Navigation Bar with Controls" toggle works independently

### Unified Sliding Side Panels & Frosted Theming (dev40 - dev42)
- [ ] Obsidian frosted glass surface (`#0D111A` at 75% opacity) with white hairline border (`0.15f` alpha) and soft 45% background scrim
- [ ] Safe Inset Docking: panel docked cleanly inside `WindowInsets.navigationBars.only(Horizontal)` (`340.dp` width in landscape, bottom sheet in portrait)
- [ ] Space & Clipping Protection: all pages wrapped in `Modifier.verticalScroll(scrollState)` with status bar and cutout padding (no item cutoff)
- [ ] Clean 4-Category Hierarchical Architecture:
  - ⚡ Playback
  - 🔲 Video & Display
  - 🔊 Audio & Subtitles
  - 🛠️ Tools & More
- [ ] Unified Header Entry Points:
  - Video title tap → opens Media Information side panel
  - HW button tap → opens Hardware Decoder side panel (HW, HW+, SW, GPU)
  - Cast button tap → opens Cast to TV side panel
  - Bookmark button tap → opens Bookmarks & Chapters side panel
  - Subtitle button long-press → opens Subtitles & Alignment side panel
  - 3-Dot button tap → opens 4-Category Root Menu
- [ ] Stack-based Back navigation: sub-page → parent category → dismiss
- [ ] Compact Bookmarks & Chapters:
  - Segmented switcher: Chapters vs Bookmarks
  - Compact centered 16:9 thumbnail preview (140x79dp) saving >80dp vertical space
  - Timestamp with "⏱ Use Current Time" and steppers (`[-10s]`, `[-1s]`, `[+1s]`, `[+10s]`)
  - Note input field and `[ Save Bookmark ]` action
  - Saved bookmark list (seek-on-tap, inline delete/edit) and chapter list
- [ ] Video Equalizer:
  - Split segmented tabs: Color & Exposure vs Texture & Clarity
  - Brightness, Contrast, Saturation, Gamma sliders with fine-tuning steppers
  - Sharpness, Film Grain, Denoise presets, Deband toggle
  - Isolated horizontal drag gestures (never dismisses scrim or conflicts with vertical scroll)
- [ ] 10-Band Graphic Audio Equalizer:
  - 10 frequency sliders (31Hz to 16kHz, -12dB to +12dB) with `[–]` and `[+]` steppers
  - Preset chips: Flat, Bass Boost, Vocal, Treble, Rock, Classical
  - Mute / Disable Audio check state syncs correctly with MPV
- [ ] Background Play & Android 13+ Media Notification:
  - Foreground Service (`FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK`) prevents CPU throttling & stutter
  - Authentic MediaSession notification: 1:1 squircle thumbnail, clean title without extensions, interactive scrubbing seekbar, and Android 13+ contextual permission prompt
  - Notification closes properly when playback service is stopped or app is dismissed
  - Settings ➔ Background & Notification: Live visual preview card reflects configured artwork, clean title, and customized 5 button slots
  - Button slot customization: Supports assigning Repeat, Previous, Play/Pause, Next, Seek -10s, Seek +10s, Seek -5s, Seek +5s, Close, or Disabled across the 5 slots with dynamic compact view indices

---

## Settings Screen (SettingsScreen)

### Navigation & Stability
- [ ] Settings opens without crash (from browser or player)
- [ ] 8 category hub cards visible and tappable (Theme, Library, Player UI, Seekbar, Gestures, Audio & Engine, Background & Notification, Subtitles, Advanced & Backup)
- [ ] Tap category → navigates to sub-page
- [ ] Vector BackIcon header or Back → returns to hub (NO crash, no NPE)
- [ ] Back from hub → returns to correct previous screen (browser or player)
- [ ] Category deep-linking: tapping search results deep-links directly to category sub-page
- [ ] Real-time category badge count sync accurately reflects item count changes

### Radio Choice Dialogs & Selectors
- [ ] App Theme selection works
- [ ] App Icon Selector (AppIconSelectorDialog) works with 5 custom icons (Freedom Bow, Falcon, Prism, Geometric, Pulse)
- [ ] App Icon alias dynamically switches launcher icon via PackageManager (DONT_KILL_APP)
- [ ] Controls Timeout (2s-6s) works
- [ ] Double Tap Seek (3s/5s/10s) works
- [ ] Swipe Indicator Style (7 options) works
- [ ] Progress Bar Style (6 options: YouTube, Flow, MX, Minimal, Gradient Glow, Original MPV Player) works
- [ ] Progress Bar Thickness (Thin/Medium/Thick) works
- [ ] Default View Mode (Grid/List) works
- [ ] Default Sort Order works
- [ ] Refresh method (4 options) works

### Toggle Switches (MorpheSwitch)
- [ ] All toggles animate correctly (pill switch with smooth thumb)
- [ ] "Swipe to Change Speed" toggle works under Gestures & Controls
- [ ] Per-screen component visibility toggles for both landscape screens work under Player & Interface
- [ ] Toggle state persists via fastPrefs on frame-0

### Live Preview
- [ ] Seekbar preview card in "Seekbar & Timeline" updates in real-time

### Global Search
- [ ] Real-time search indexes all settings across all categories
- [ ] Category tags display on results
- [ ] Tap result → navigates directly to correct category sub-page

### Lab & In-Development
- [ ] All 18 staged items display without affecting main 6 categories

---

## Lifecycle & Navigation

- [ ] External intent (ACTION_VIEW) → opens player directly
- [ ] Return from player → browser shows root folder list
- [ ] Return from settings → returns to correct previous screen
- [ ] App survives background/foreground cycle (ON_RESUME)
- [ ] App restarts cleanly after being killed from recents
- [ ] Global uncaught exception handler logs to crash_log.txt

---

## File Operations & Permissions

- [ ] All Files Access permission dialog works on Android 11+
- [ ] Legacy external storage works on Android 10
- [ ] Copy, Move, Rename, Delete all use real filesystem operations
- [ ] MediaScannerConnection.scanFile called after file operations
- [ ] No SecurityException on files from other apps

---

## FCast & Casting

- [ ] FCast discovery works via mDNS and SSDP (FCast, Chromecast, AirPlay)
- [ ] QR code pairing modal works with live pairing and auto-connect
- [ ] Landscape Mode: No redundant center Disconnect banner (Option A); Cast icon in header cleanly manages session
- [ ] Remote Gestures:
  - [ ] TV Volume: Vertical swipe on right 30% adjusts TV volume (0–100%) with dedicated TV HUD (`TV: X%`)
  - [ ] Brightness swipe: Disabled during casting to avoid invalid screen brightness changes
  - [ ] Timeline Seeking: Commit-on-finger-release (smooth local preview, single exact network seek on touch release)
  - [ ] Double-Tap Seek: Seeks receiver by configured seconds with YouTube half-moon ripple animation
  - [ ] Play/Pause and Next/Previous: Routes commands to casting receiver
- [ ] Background Casting & App Switching:
  - [ ] TV continues playing seamlessly when app is minimized or phone locks
  - [ ] Switching to another app and returning keeps local MPV paused without dual-audio playback
- [ ] Background Cast & Browse:
  - [ ] Back button in player prompts Exit dialog ("Keep Casting & Browse" vs "Stop & Exit")
  - [ ] "Keep Casting & Browse" keeps TV playing while navigating back to folder browser
  - [ ] Floating Cast mini-bar appears above bottom navigation in browser (Title, Device name, Play/Pause, tap to return)
- [ ] Subtitle Streaming: External & sibling subtitles stream via local HTTP `/subtitles` WebVTT endpoint
- [ ] Chromecast V2: Protocol handshake with launch wait, `transportId` routing, and 5s heartbeat loop

---

## Dev43 Feature Regression Checklist
- [ ] **Level 1 Root Playback Menu**:
  - [ ] "⚙️ All App Settings" row navigates directly to root settings hub with back button return
- [ ] **In-Panel Subtitle Suite**:
  - [ ] Online Subtitle Search renders cleanly inside sliding panel without dialog clutter
  - [ ] Download subtitle saves to `Downloads/FreedomSubtitles/` and auto-applies
  - [ ] Subtitle styling & alignment sliders update in real-time
- [ ] **Seekbar Styles & Zero-Jump Scrubbing**:
  - [ ] mpv-android seekbar style renders neutral grey track, clean white ticks, and drag halo
  - [ ] Scrubbing dragging does not jump back/forth during finger drag
  - [ ] Position 2 mini seekbar smoothly fades in when controls auto-hide, and fades out on touch release
- [ ] **Double-Tap Seek Animation**:
  - [ ] Double-tap seek displays smooth inward curved half-moon ripple arc and chevron wave
  - [ ] No extraneous circular sonar rings
  - [ ] Dismiss animation smoothly fades out; rapid taps accumulate seek time seamlessly
- [ ] **Bow App Icon & Open With**:
  - [ ] Bow icon displays correct recurve anatomy (riser handle on left, arrow launching right)
  - [ ] Android "Open with" app chooser displays active selected custom app icon
  - [ ] Media playback notification smallIcon displays active app icon
- [ ] **Portrait Video Auto-Orientation & Rotation Suite**:
  - [ ] Vertical videos (`dheight > dwidth`) automatically switch screen orientation to portrait on video load
  - [ ] Video rotation (0°, 90°, 180°, 270°) and horizontal flip work smoothly in real-time
- [ ] **Vivid Scene Thumbnails**:
  - [ ] Video thumbnails extract representative scene at 15% duration instead of black frame 0
  - [ ] Dark frame avoidance tests frame luminance and tries 25%/35% if 15% is black
  - [ ] "Vivid Scene Thumbnails" switch in Settings → Library & Browser toggles behavior and clears cache

---

## Dev44 Feature Regression Checklist
- [ ] **Seamless Status Bar**:
  - [ ] Browser top status bar is transparent with no black two-tone band or seam
  - [ ] Theme background color flows cleanly under system icons
- [ ] **Fossify Squarish Search Bar & Inside-Folder Option B**:
  - [ ] Fossify Squarish Search Bar displays `14.dp` corners and subtle translucent border
  - [ ] Switch between Fossify Squarish (`14.dp`) and Classic Capsule (`25.dp`) works in Settings → Library & Browser
  - [ ] Inside folders, top bar displays folder title and search icon; tapping search expands search bar smoothly
- [ ] **MX Player Typography & Left Alignment**:
  - [ ] Video card titles are left-aligned (`TextAlign.Start`), `14.sp`, `FontWeight.Normal`, max 2 lines
  - [ ] Last played video is highlighted in electric accent blue with regular weight (no heavy bold clutter)
  - [ ] Folder titles: `14.sp`, `FontWeight.Normal`, `18.sp` line height, with `11.5.sp` subtitle
  - [ ] Card spacing: 22.dp vertical grid spacing prevents card crowding
- [ ] **Duration & Badges Refinements**:
  - [ ] Duration badge: `11.sp`, `FontWeight.Medium`, monospace tabular digits, `Color.Black.copy(alpha = 0.68f)`, `3.dp` corner radius
  - [ ] Unplayed & `[NEW]` badges use mellow crimson `#C84048` with `RoundedCornerShape(4.dp)`
  - [ ] Video cards have no inline 3-dot menus
- [ ] **Aspect-Ratio Thumbnail Extraction**:
  - [ ] Non-16:9 videos are scaled and center-cropped to 512x288 without black letterbox/pillarbox borders
- [ ] **Touch Targets & FAB**:
  - [ ] Navigation and action icons have standard `40.dp` circular ripple touch boundaries
  - [ ] FAB is standard `56.dp` with theme accent background and crisp white play triangle
- [x] **Curated Color Palettes (5 Master Themes - dev159)**:
  - [x] Streamlined professional themes across all pickers (Browser ThemePickerDialogV2 & Settings MorpheThemePaletteDialog): Cinema Dark (Default), Pure OLED Black, Studio Charcoal, Warm Sepia, Clean Light. (Legacy 16 terminal themes completely eliminated and normalized).

---

## Dev45 & Dev46 Feature Regression Checklist
- [ ] **NewPipe-Style Complete Glass Header Dropdown Panel**:
  - [ ] Setting toggle in Settings → Player UI and in-player menu switches between `[ Floating Bubbles ]` and `[ Header Dropdown Panel ]`
  - [ ] Translucent crystal glass surface with subtle white gradient and crisp 1dp border (video clearly shows through)
  - [ ] Animated downward chevron (`⌄` ↔ `⌃`) smoothly expands/collapses panel
  - [ ] All 13 action chips in exact specified order: Rotate, Lock, Repeat, Shuffle, Speed, Mute, Audio EQ, PiP, Background Play, [Divider], Cast, Subtitles, HW Decoder, Bookmarks
  - [ ] Rotate switches orientation; PiP enters picture-in-picture; Background Play toggles foreground service; Shuffle toggles playlist shuffle
  - [ ] Speed loops: `1.0x → 1.25x → 1.5x → 2.0x → 3.0x → 0.5x → 1.0x`
  - [ ] Decoupled from title: chevron remains visible even if video title is toggled off in Interface Elements
  - [ ] Chevron naturally slides rightward into available space as right-side action icons are hidden
  - [ ] Controls auto-hide timer pauses while dropdown is open
- [ ] **Permanently Docked Landscape Side Panel & Zero Inset Overlap**:
  - [ ] 340dp landscape sliding sheet has fixed safe clearance for top status bar and right navigation bar
  - [ ] Side panel header (title, `‹ Back`, `✕` close button) and list items never draw under clock, battery, or 3-button nav bar
  - [ ] 100% immune to OS bar show/hide animations — zero twitching, shifting, or resize jitter
- [ ] **YouTube-Style Scrubbing Progress Bar Coordination**:
  - [ ] Scrubbing while UI is hidden shows sleek flush bottom progress bar with timestamps above bar, smoothly fading out on touch release
  - [ ] Scrubbing while UI is visible tracks footer seekbar live
- [ ] **Player Menu Settings Deduplication & Layout Parity**:
  - [ ] Root menu has direct 1-tap "⚙️ All App Settings" row; redundant entry removed from Tools category
  - [ ] Active segmented switcher `[ Center Controls ]` vs `[ Below Progressbar ]` live-updates layout and persists
  - [ ] All 14/15 interface element toggles listed for both Center and Bottom layouts with `[ Reset to Defaults ]`
- [ ] **Harmonized Tonal Themes & Live Settings Propagation**:
  - [ ] Settings sticky header, search bar, and search result cards themed dynamically with `colors.surface` and `colors.searchBarBackground`
  - [ ] Theme changes in Settings or Browser immediately re-theme the entire application without restart
  - [ ] Dynamic system navigation bar color (`navBarColor`) bound to active theme
- [ ] **Scrollable Choice Dialogs**:
  - [ ] `MorpheRadioChoiceDialog` has vertical scrolling and capped dialog height
---

## Dev47 Feature Regression Checklist
- [ ] **Single Active Chapter Highlighting**:
  - [ ] Opening the chapter/bookmark panel highlights strictly ONE active chapter corresponding to current playback position
  - [ ] Videos with duplicate, identical, blank, or default chapter names ("Chapter", "Chapter 1", etc.) do NOT highlight multiple chapters simultaneously
  - [ ] Seeking to a different chapter updates the active highlight to only that target chapter
- [ ] **Edge-to-Edge Landscape Chapters Sidebar**:
  - [ ] Landscape chapters panel extends top-to-bottom edge-to-edge without one-sided rounded corners floating in space
  - [ ] Top clearance (`latchedBars.calculateTopPadding()`) prevents title and `✕` close button from clipping under status bar
  - [ ] Redundant vertical drag handle pill removed from horizontal landscape sidebar
- [ ] **Android Back Button Integration**:
  - [ ] Pressing Android hardware Back or swiping Back gesture while chapter/bookmark panel is open closes the panel without exiting video playback
- [ ] **Decoupled Dropdown Chevron & Portrait Title**:
  - [ ] Chevron button (`⌄`) positioned as independent action in right header group; shifts rightward when neighboring buttons are hidden
  - [ ] Portrait video title displayed cleanly below quick actions bar rather than inside cramped top header

---

## Dev48 Feature Regression Checklist
- [ ] **Subtitle Styling & Fonts Crash Fix**:
  - [ ] Navigate to: Landscape → 3-dot menu → Audio & Subtitles → Subtitles & Alignment → Subtitle Styling & Fonts
  - [ ] Panel opens smoothly without any crashes or measurement exceptions
  - [ ] Font size, scale, position, margin, and border sliders drag smoothly horizontally without locking vertical scrolling
  - [ ] `[–]` and `[+]` tap steppers adjust values precisely
- [ ] **Unified Bookmarks Side Panel & Dedicated Add Bookmark View**:
  - [ ] Tap Bookmark icon in top header bar → opens dedicated "Add Bookmark" view inside the canonical side panel (squeezes video in landscape)
  - [ ] Add Bookmark view shows 16:9 thumbnail preview of the captured frame, `⏱ Use Current Time` button, note field, and `[-10s][-1s][time][+1s][+10s]` steppers
  - [ ] Tap "Save Bookmark" → saves bookmark, displays toast, and immediately closes the panel returning to video
  - [ ] Tap `[+ Add Bookmark]` at top of Bookmarks list in `ChaptersSidebar` → opens the Add Bookmark panel
  - [ ] 3-dot menu → Tools & More → "Bookmarks & Chapters" row → opens the canonical `ChaptersSidebar` (Bookmarks tab) directly, with no duplicate menu page

---

## Dev50 Feature Regression Checklist
- [ ] **Exact-Frame Bookmark Thumbnail Extraction**:
  - [ ] Capturing a bookmark frame extracts the frame matching the exact millisecond (`OPTION_CLOSEST`), with zero keyframe/I-frame offset or delay.
- [ ] **Unified Canonical Bookmarks & Chapters in 3-Dot Side Panel**:
  - [ ] 3-dot menu → Tools & More → "Bookmarks & Chapters" opens the in-panel view with `PanelTabs` (Chapters / Bookmarks) and `PanelCardList` (16:9 thumbnail previews, chapter durations, and 3-dots popup with edit/delete dialogs).
  - [ ] Header includes `‹ Back` arrow to cleanly return to Tools & More / Root Menu without getting stuck.
  - [ ] Bookmark tab shows strictly ONE `+ Add Bookmark` ribbon; tapping it navigates to Add Bookmark view.
- [ ] **Dedicated Add Bookmark View**:
  - [ ] Top header Bookmark icon and Tools & More → "Add Bookmark" opens `AddBookmarkPanel` inside the 3-dot side panel overlay without squeezing the video window.
  - [ ] Features exact-frame 16:9 thumbnail preview, `⏱ Use Current Time`, title field, fine-tuning steppers, `[ Cancel ]`, and `[ Save Bookmark ]`.
- [ ] **43% Landscape Width & Live Squeeze vs. Overlay Preference**:
  - [ ] Landscape side panel width occupies 43% of screen width with full-height vertical utilization (`bottom = 8.dp`).
  - [ ] Top segmented switcher (`[ Floating Overlay ]` vs `[ Squeeze Video ]`) live-adjusts the video container without leaving the menu.
  - [ ] Setting persists to App Settings under Player UI → Controls & Overlays → Chapters & Bookmarks Panel Layout.

---

## Dev51 Feature Regression Checklist
- [ ] **Zero-Jitter Landscape Top Bar**:
  - [ ] Top bar remains stationary at fixed `top = 10.dp` regardless of status bar appearance/disappearance (0px vertical twitch/jitter).
  - [ ] Controls never jump down when the system status bar appears or disappears.
- [ ] **Elevated Floating Bubbles**:
  - [ ] Quick action bubbles positioned at `top = 46.dp, start = 24.dp` directly beneath header icons, leaving central video area clear.
- [ ] **Stable Hardware Navigation Bar Clearance**:
  - [ ] Right navigation bar width detected permanently via `getInsetsIgnoringVisibility(navigationBars())`.
  - [ ] Header icons and bottom controls maintain exact margin from the right edge without twitching when navigation bar hides or shows.
- [ ] **Obsidian Navigation Shade & Edge-to-Edge Video**:
  - [ ] Subtle horizontal glass gradient (`72.dp`) on the right screen edge.
  - [ ] No solid black box flashes in landscape player mode.

---

## Dev52 Feature Regression Checklist
- [ ] **Canonical 42dp Touch Targets**:
  - [ ] All header buttons (Lock/Back, Dropdown, Cast, Subtitles, Decoder, Bookmark, 3-Dots) provide effortless `42.dp × 42.dp` circular touch boundary with ripple feedback.
  - [ ] Zero dead zones or mis-taps.
- [ ] **34dp Circular Glass Discs**:
  - [ ] In Glass mode, icons sit centered within an elegant `34.dp × 34.dp` frosted glass disc (`Color.White.copy(0.09f)`) with hairline border (`0.75.dp`, `Color.White.copy(0.18f)`).
- [ ] **Adaptive Icon Strokes & Typography**:
  - [ ] Glass Discs: Icons rendered with crisp thin strokes (`2.0f`) at `20.dp`.
  - [ ] Frameless Mode: Icons automatically elevate stroke thickness to `2.8f` at `22.dp` for solid legibility against bright video scenes.
  - [ ] HW Decoder: Rendered inside a `34.dp` circular disc with `11.sp` semi-bold text in glass mode, or `13.sp` bold text in frameless mode.
- [ ] **Per-Mode Independent Toggles**:
  - [ ] Open 3-dot menu → Settings & Layout → Controls Layout → TOP BAR.
  - [ ] Toggle `[ Glass Discs ]` vs `[ Frameless ]` live in Center Controls mode.
  - [ ] Switch to Below Progressbar mode: verify its `Header Button Style` is stored and toggled independently without overriding Center mode.
- [ ] **Header Spacing**:
  - [ ] Header inter-icon spacing maintains +2.dp clearance (`14.dp` with side panel open, `20.dp` with side panel closed).
- [ ] **Strict Isolation**:
  - [ ] Center playback cluster, bottom transport controls, progress bar/timeline, and portrait mode remain 100% untouched.

---

## Dev53 Feature Regression Checklist
- [ ] **Option A Header Spacing (Snug & Unified)**:
  - [ ] Header icon spacing feels tight and unified rather than scattered across the screen.
  - [ ] Touch box gap is `4.dp` (`3.dp` with side panel open); visual disc gap is `12.dp` (`11.dp` with side panel open).
  - [ ] Zero dead zones between buttons; zero accidental overlap mis-taps.
- [ ] **Thin Outline Padlock Icon**:
  - [ ] Lock icon renders as a clean outline padlock (arched shackle, body, keyhole pin/slot) rather than a solid filled white shape.
  - [ ] In Glass mode, uses refined `2.0f` stroke; in Frameless mode, uses `2.8f` stroke.
- [ ] **Thin Outline Back Arrow Icon**:
  - [ ] Back icon in top bar and browser renders as a sleek, thin outline arrow with rounded caps at `Stroke(width = thickness)`.
- [ ] **Normalized Cast Icon Stroke**:
  - [ ] FCast icon line width matches `BookmarkIcon` and `CCIcon` line width pixel-for-pixel (no double-density thickness).
  - [ ] Adapts dynamically to glass disc vs frameless stroke settings.

---

## Dev55 Feature Regression Checklist
- [ ] **Scroll State Persistence & Fast Scrollbars**:
  - [ ] Navigating from `BrowserScreenV2` to `PlayerScreen` and back reliably restores the exact scroll position (index and offset) for both lists and grids.
  - [ ] Persistent scroll states are strictly mapped by `folderId`.
  - [ ] Dragging the 32dp fast scrollbar track instantly captures the touch and scrubs the list cleanly without mis-taps.

---

## Dev56 Feature Regression Checklist
- [ ] **Fast Scrollbar Visibility & Viewport Scoping**:
  - [ ] Fast scrollbar is clearly visible on the right edge whenever a folder or video list has more items than fit on screen.
  - [ ] Fast scrollbar is cleanly hidden when all items fit within the screen without scrolling.
  - [ ] Thumb color renders using the vibrant theme accent color (65% resting alpha, 100% full alpha on drag).
  - [ ] Dragging the thumb scrubs smoothly from top (index 0) to bottom (final item visible) without stalling midway.

---

## Dev59 Feature Regression Checklist
- [ ] **180° Reverse Landscape Rotation (`SENSOR_LANDSCAPE`)**:
  - [ ] Rotating the device 180° upside-down in landscape smoothly flips the video and UI to reverse landscape without interruptions or black flashes.
  - [ ] Rotating the phone vertically does NOT switch to portrait (portrait requires tapping the UI rotate toggle).
- [ ] **MX Player Discrete 0–15 Step System (Volume & Brightness)**:
  - [ ] Vertical swipe on left side (brightness) and right side (volume) steps across integer hardware volume steps (`0..15`).
  - [ ] Screen brightness is quantized into 15 tactile steps (`0..15`), mirroring volume travel distance and eliminating micro-percentage jumping.
  - [ ] Thumb travel sensitivity maintained at `size.height * 1.5f` in landscape and `size.height * 0.9f` in portrait (~1cm to 1.5cm thumb drag per step).
- [ ] **Multi-Tier Tactile Haptics & Granular Settings**:
  - [ ] Seek haptic produces a crisp ~12ms shutter click (`EFFECT_CLICK`).
  - [ ] Volume and brightness step changes trigger ultra-subtle ~6ms analog rotary detent micro-ticks (`EFFECT_TICK`).
  - [ ] Screen lock / unlock triggers solid mechanical latch click (`EFFECT_HEAVY_CLICK`).
  - [ ] Settings toggles under Settings &rarr; Gestures independently control Seek clicks, Vol/Bri ticks, and Lock clicks.
  - [ ] Master switch OFF provides 100% total motor silence.
- [ ] **Tactile Spring Press & Glyph Morphing Play/Pause (`SpringPlayPauseButton`)**:
  - [ ] Tapping play/pause shows physical spring touch-down compression (`0.90f`) with elastic overshoot (`1.04f` &rarr; `1.0f`).
  - [ ] Play and Pause icons smoothly morph with a 140ms crossfade on GPU without recomposition lag.
  - [ ] Functional across all 4 play/pause sites: Landscape Center Stage, Landscape Bottom Bar, Portrait Mode 1, and Portrait Mode 2.

---

## Dev60 Feature Regression Checklist
- [ ] **Double-Tap Center to Play/Pause**:
  - [ ] Double-tapping within the central 30% screen corridor (`0.35f .. 0.65f`) triggers play/pause toggle.
  - [ ] Fires tactile shutter click feedback when haptic feedback is enabled.
  - [ ] Left 35% zone (seek backward) and Right 35% zone (seek forward) remain 100% intact with zero collision.
  - [ ] Single tap anywhere still cleanly toggles controls visibility.
  - [ ] Works identically in both Landscape and Portrait orientations.
- [ ] **Decoupled Settings Toggle**:
  - [ ] **Settings &rarr; Gestures &rarr; "Double Tap Center to Play / Pause"** switch turns feature ON/OFF.
  - [ ] When OFF, double-taps in the center 30% are completely ignored.
  - [ ] Indexed and discoverable in the settings search bar.

---

## Dev61 Feature Regression Checklist
- [ ] **Custom Layout Studio (Mode 5 Clean Architecture)**:
  - [ ] Static modes (Modes 1, 2, 3, 4) remain 100% frozen with 0 lines altered.
  - [ ] Mode 5 selectable via 3-dot overflow menu &rarr; Controls Layout &rarr; Custom, and in Settings &rarr; Player & Interface.
  - [ ] Master Icon Suite: Seamlessly toggles between Material 3 (Rounded) and authentic YouTube Cinema (Sharp) vectors.
  - [ ] Authentic YouTube Cinema (Sharp) Vector Suite: All 31 player vector drawables (ic_sharp_*) replaced with 100% authentic vectors ripped directly from official YouTube base APK (base.apk). Zero hand-redrawn approximations.
  - [ ] 7 Spatial Zones (Top Header, Tool Shelf, Center Stage, Above Progress, Bottom Transport, Left Thumb, Right Thumb) render independently without overlap.
  - [ ] Starter templates (*Clone Classic Center*, *Clone Classic Bottom*, *Clone Minimalist*) load cleanly.

---

## Dev62 Feature Regression Checklist
- [ ] **Full-Width Weighted Seekbar**:
  - [ ] Seekbar in Mode 5 expands to fill available width between elapsed and remaining time labels via weighted layout.
- [ ] **Auto-Save Persistence**:
  - [ ] Mutations to tokens in Layout Studio persist automatically to DataStore upon back navigation.
  - [ ] Modifying items in Layout Studio does NOT trigger premature dismissal of the editor.
- [ ] **Action Dispatches & Contrast Scrims**:
  - [ ] All action tokens dispatch functional player commands (Play/Pause, Prev, Next, Seek ±10s, Lock, Rotate, Loop, Speed, Mute, PiP, Cast, CC, Aspect, Bookmark, Audio Track, Chapters, Screenshot, EQ, Background Play, HW Mode).
  - [ ] Top (130dp) and bottom (140dp) contrast gradients maintain text and icon readability over bright video backgrounds.

---

## Dev63 Feature Regression Checklist
- [ ] **Ergonomic Layout Studio Wireframe Blueprint**:
  - [ ] Full-width `[ Section: Top Header ▼ ]` dropdown opens clean zone selector dialog with live item count badges.
  - [ ] Vertical item cards render with tactile 6-dot grip handle, inline size pills, and delete actions.
  - [ ] Interactive spacer gauge: Left/Right arrows (`◀` `▶`) adjust spacer width with live dp number and proportional color bar fill.
  - [ ] Video title alignment controls (`[ Left ] [ Center ] [ Right ]`) align title text in both preview canvas and runtime header.
  - [ ] Video title allocates full remaining weighted space without truncation when space permits.
  - [ ] Categorized `[ + Add button ]` bottom sheet catalog with Structure, Transport, and Tools tabs.

---

## Dev64 Feature Regression Checklist
- [ ] **100% Pill Consistency Across YouTube & Freedom Icons**:
  - [ ] When Pill is ON (`headerButtonStyle == "glass"`): ALL action buttons (YouTube and Freedom) display a uniform frosted glass disc with border (`0.75.dp`, `alpha = 0.16f`).
  - [ ] When Pill is OFF (`headerButtonStyle == "frameless"`): ALL action buttons become completely frameless with 0 background and 0 border.
  - [ ] 1-tap `[ Pill: On / Off ]` button in Layout Studio top bar toggles pill state instantly.
  - [ ] 16:9 preview canvas and item card preview badges reflect the exact pill setting in real-time.
- [ ] **Full S/M/L/XL Size Morphing**:
  - [ ] Selecting `S`, `M`, `L`, or `XL` on an item card visibly morphs:
    - Button container, disc, and inner icon glyph in the Player runtime (`32dp`/`16dp` up to `64dp`/`34dp`).
    - Mini preview icons in the 16:9 scaled canvas (`10dp`/`6dp` up to `24dp`/`15.5dp`).
    - Mini icon preview badge directly on the active section card (`22dp`/`13dp` up to `40dp`/`25dp`).
- [ ] **Fluid Continuous Vertical Drag-to-Reorder**:
  - [ ] Dragging the 6-dot handle keeps the card smoothly tracking under finger with shadow elevation.
  - [ ] Multi-row drags do not snap back or jump; row index swaps fire crisp tactile tick haptics.
- [ ] **Bottom-Anchored Thumb Strips**:
  - [ ] Left and Right thumb strips anchor at bottom corners (`BottomStart`/`BottomEnd`), stacking items upwards into the natural thumb arc.

---

## Dev65 Feature Regression Checklist
- [ ] **Dedicated Progress Bar Section (`StudioZoneId.PROGRESS_BAR`)**:
  - [ ] Progress Bar is an independent spatial zone in Section Dropdown and 16:9 Live Preview.
  - [ ] Reorderable, toggleable cards for Elapsed Time, Scrubber Seekbar, and Total Duration.
  - [ ] Decoupled from `bottomTransport`, which cleanly houses transport buttons below the bar.
- [ ] **Interactive Touch Selection on 16:9 Live Preview**:
  - [ ] Directly tapping any of the 8 zones on the 16:9 canvas selects that zone with tactile haptic response.
- [ ] **Per-Section Reset Button (`[ ↺ Reset ]`)**:
  - [ ] `[ ↺ Reset ]` in active section card header restores only that section to the active template baseline.
- [ ] **Clean Studio Top Bar & Popup Overflow Menu (`⋮`)**:
  - [ ] Top bar displays clean `[← Back] Layout Studio` on left and single `[ ⋮ ]` on right.
  - [ ] `[ ⋮ ]` opens Foundation Popup with Template chooser, Icon Style toggle, Button Pill toggle, Full Layout Reset, and Save & Exit.
- [ ] **On-Demand Nudge Arrows (`▲` `▼`)**:
  - [ ] Tapping grip handle reveals compact `▲`/`▼` buttons to nudge item up/down 1 step with haptic tick.
- [ ] **Hard-Barrier 3-Compartment Header**:
  - [ ] Left compartment (Back, Lock) max width 240dp.
  - [ ] Middle compartment (Video Title) weighted 1f, immune to crushing from left or right overflow.
  - [ ] Right compartment (Tools) max width 320dp with internal horizontal scroll.
- [ ] **Complete 28-Token Catalog & Action Dispatches**:
  - [ ] All 28 transport, tool, and structural tokens available in `[ + Add button ]` bottom sheet.
  - [ ] Full action dispatches and Freedom native glyphs for Shuffle (`🔀`), Share (`↗`), Video Rotation & Flip (`180°`), Interface Layout (`📐`), and Media Info (`ℹ`).
  - [ ] **Dropdown Chevron (`dropdown_chevron`)**: Available in Tools & Actions catalog; toggles `state.quickHeaderPanelOpen` with animated rotating chevron (`⌄` ↔ `⌃`).
  - [ ] **Rounded Floating Pin (`floating_pin`)**: Available in Tools & Actions catalog; renders authentic vector thumbtack icon and toggles `state.bubbleGroupExpanded` with toast notification.
- [ ] **Dynamic Center Stage Pill Control**:
  - [ ] Center Stage play/pause, prev, and next respect Pill ON (frosted disc) vs OFF (frameless).
- [ ] **Streamlined Swipe HUD (5 Styles)**:
  - [ ] Settings offers 5 refined styles: Vertical Default, Vertical Minimal Capsule, Circular Ring Gauge, YouTube Morphe Vertical, and Vertical Minimal Monochrome.
- [ ] **Customizable Seekbar Color & Authentic YouTube Styling**:
  - [ ] Settings &rarr; Seekbar allows selecting Progress Bar Color (Default, YouTube Red `#FF0000`, White, Cyan, Green, Orange, Purple, Yellow, Pink).
  - [ ] YouTube progress bar features authentic 2dp flat cuts, scaling circle thumb, and glowing drag halo.

---

## Dev66 Feature Regression Checklist
- [ ] **Option 2 Stacked Thumb Strips**:
  - [ ] Thumb strips measure bottom block dynamically via `Modifier.onGloballyPositioned`.
  - [ ] Left and right thumb strip items stack cleanly above bottom transport with zero collision on all screen aspect ratios.
- [ ] **Super Button (Universal 4-Way Gesture Multi-Action Disc)**:
  - [ ] Tap: Cycles aspect ratio (`Fit`, `Crop`, `Stretch`, `100%`, `16:9`, `4:3`, `21:9`) with toast feedback.
  - [ ] Long Touch (500ms): Resets aspect ratio to default `Fit` with tactile latch haptics.
  - [ ] Horizontal Inward Drag: Opens 5-gear speed shifter (`0.5x`, `1.0x`, `1.25x`, `1.5x`, `2.0x`) with elastic tether line and detent micro-tick haptics on notch switches. Snaps and applies to playback on release.
  - [ ] Vertical Upward Drag (>60dp): Flips playback orientation to Portrait mode.
  - [ ] Respects S/M/L/XL sizing, Glass Pill On/Off, and OSD timeout fading.
- [ ] **Revitalized Tokens & Smart Chapters / Bookmarks**:
  - [ ] `dropdown_chevron`: Stepped-down floating quick action row directly beneath top header (NewPipe style, zero heavy background card).
  - [ ] Unified Chapter & Bookmark Pill: Automatically displays `ChapterListIcon` + chapter name when chapters exist, falls back to bookmark icon when bookmarks exist without chapters, and cleanly auto-hides when neither exists.
  - [ ] Folder Navigation Fallback: `prev` / `next` skips chapters if present; otherwise navigates to the previous or next video in the current folder respecting active sort order.
  - [ ] Audio track icon displays distinct `ic_headset`.
---

## Dev67 Feature Regression Checklist
- [ ] **Rigid Stopper (Fixed Coordinate Anchor / Barrier Wall)**:
  - [ ] Available in Structure catalog as `[ ▌ Rigid Stopper ]`.
  - [ ] Card features `%` Proportional toggle (`10% .. 90%`) and `dp` Edge Margin toggle (`◀ Left` vs `Right ▶`).
  - [ ] 16:9 Live Preview draws a bold red vertical line `▌` at the exact scaled position.
  - [ ] Runtime playback: Elements before wall cannot push past it; elements after wall cannot slide left of it.
  - [ ] Wall line is 100% invisible during actual video playback (Option 1).
- [ ] **Above-Progress 3-Way Alignment (`[ Left ]` | `[ Center ]` | `[ Right ]`)**:
  - [ ] Item cards in Above Progress section have inline alignment selectors.
  - [ ] Bounded flex row dynamically absorbs empty space with elastic spacer; no button pushed off screen by long chapter text; no button rushing to center if chapters are empty.
- [ ] **Lowered Thumb Strips**:
  - [ ] Baseline clearance measures strictly from Progress Bar + Bottom Transport (~60-70dp).
  - [ ] Buttons sit ~40dp lower, with lowest icon directly above seekbar.
  - [ ] Above-Progress row dynamically trims horizontal margins (56dp with strips, 16dp without).
- [ ] **Super Button Natural Hold & Floating Speed Badge**:
  - [ ] 1.2s stationary hold for "Reset to Fit" with heavy click haptic.
  - [ ] Instant drag cancellation on touch slop (>8dp) allowing deliberate horizontal drag without accidental long-press.
  - [ ] Floating callout badge (`⚡ 1.5x Speed`) hovering 40dp above thumb with 800ms linger and smooth 300ms fade.
- [ ] **Layout Studio Save & Presets**:
  - [ ] Dedicated `[ 💾 Save Layout ]` button in Studio top bar.
  - [ ] "Save as Preset..." item in Studio `⋮` popup menu.
  - [ ] Fixed crash in `ic_yt_speed.xml`.

---

## Dev68 Feature Regression Checklist
- [ ] **Edge-to-Edge Flush Alignment**:
  - [ ] `startMargin` reduced to `8.dp` in `CustomStudioChrome.kt`.
  * [ ] Back button, Lock button, and `00:06` timer flush cleanly against left screen edge.
  * [ ] `endMargin` preserved as `safeNavEndDp + 10.dp`, completely shielding Android 3-button navigation bar from touch swallowing.
- [ ] **Above-Progress Ghost Clearance Elimination**:
  - [ ] Clearance set to `0.dp` when no thumb strips are present in both player runtime and Studio preview.
  - [ ] Chapter Pill sits at `0.dp`, aligned flush directly above the `00:06` timer.
  - [ ] Super Button sits at `0.dp`, aligned flush directly above the `18:23` timer.
- [ ] **Dynamic Chapter / Bookmark Sizing (S / M / L / XL)**:
  - [ ] `token.size` properly wired to `StudioChapterPill`:
    - [ ] `S`: 12dp icon, 10sp text, compact pill.
    - [ ] `M`: 14dp icon, 11.5sp text, standard pill.
    - [ ] `L`: 18dp icon, 13.5sp text, spacious pill.
---

## Dev69 Feature Regression Checklist
- [ ] **Morphe Settings UI Overhaul (Single Source of Truth)**:
  - [ ] 17 authentic 24dp Morphe vector drawables copied 1:1 from `reference/morphe-patches` into `core-ui/res/drawable/`.
  - [ ] Hub category cards render authentic Morphe vector badges (`iconRes = category.iconRes`).
  - [ ] Sub-page `MorphePreferenceRow` renders optional 24dp leading vector icons without clipping.
  - [ ] Root `SettingsScreen` includes `navigationBarsPadding()` so the bottom items are never obscured by Android system 3-button or pill navigation bars.
- [ ] **Settings Backup & Export/Import Component (`SettingsBackupManager.kt`)**:
  - [ ] Versioned JSON schema (`schemaVersion: 1`, `FreedomBackupPayload`) serializes all `AppSettings` keys and custom layout presets.
  - [ ] SAF Export (`ACTION_CREATE_DOCUMENT`) writes `FreedomPlayer_Settings_YYYY-MM-DD.json` safely.
  - [ ] SAF Import (`ACTION_OPEN_DOCUMENT`) deserializes valid `.json` files and performs non-destructive live updates without app restart.
  - [ ] Direct Monospace JSON editor dialog:
    - [ ] "Copy to Clipboard" copies formatted JSON.
    - [ ] "Paste from Clipboard" pastes clipboard text into the editor.
    - [ ] "Apply & Restore" validates JSON and commits to DataStore with confirmation toast.
  - [ ] Quick-access 1-tap backup icon in sticky header and actionable row in Advanced/Lab subpage.
- [ ] **Zero Logic Regressions**:
  - [ ] All `AppSettings` keys, `fastPrefs`, and `PlayerState` callbacks remain 100% frozen with zero broken bindings.
  - [ ] Full Kotlin check (`:core-ui:compileDebugKotlin` and `:feature-player:compileDebugKotlin`) passes cleanly.

---

## Dev75 Feature Regression Checklist
- [ ] **Material Design 3 Settings Overhaul**:
  - [ ] All 12 categories and subpages render inside `M3SettingsGroupCard` containers with rounded geometry (`28.dp` outer / `16.dp` inner) and `outlineVariant` border.
  - [ ] Cards have inset dividers (`M3CardDivider`) between rows.
  - [ ] Material 3 Shared-Axis horizontal navigation motion (`AnimatedContent` with `SettingsNavTarget` + `getNavDepth`).
  - [ ] Nav transition duration modulated by user's `animationScale` preference.
- [ ] **Universal Material 3 Dialog Harmonization**:
  - [ ] `OnlineSubtitleSearchDialog` renders with `28.dp` corners, `surfaceContainerHigh`, and `outlineVariant`.
  - [ ] `LocalSubtitleBrowserDialog` renders with `28.dp` corners, `surfaceContainerHigh`, and `outlineVariant`.
  - [ ] `AspectSelectorModalV2` renders with `28.dp` corners, `surfaceContainerHigh`, and `outlineVariant`.
  - [ ] `EditBookmarkDialog` renders with `28.dp` corners, `surfaceContainerHigh`, and `outlineVariant`.
  - [ ] `BookmarkDialogOverlay` renders with `28.dp` corners, `surfaceContainerHigh`, and `outlineVariant`.
- [ ] **Data Flow & Logic Verification**:
  - [ ] Display refresh rate (`displayRefreshRateMode`) applies to `MainActivity` display attributes (auto / 90Hz/120Hz / 60Hz).
  - [ ] Subtitle color leading-alpha hex format (`"#${alphaHex}000000"`) renders without libass color corruption.
  - [ ] `subtitleDefaultProvider` initializes default selected provider in online search dialogs.
  - [ ] `privacyMode` blocks external HTTP requests during online subtitle search and displays an informative notice.
  - [ ] Scrubbing does not glitch play/pause button state (`isPlaying` remains decoupled during drag).
- [ ] **Zero Bleed Integrity**:
  - [ ] Classic frozen modes (`LandscapeCenterControls.kt`, `LandscapeBottomControls.kt`, `PlayerScreenPortrait.kt`) have 0 lines modified.

---

## Dev76 Feature Regression Checklist
- [ ] **Phase 1: Favorite Video Files**:
  - [ ] Translucent frosted pill (`alpha = 0.55f`) with golden star (`#FFD700`) renders at top-right corner of video thumbnails in grid cards and list rows.
  - [ ] Multi-select contextual action bar favorites action correctly toggles favorite state for selected files.
  - [ ] Favorited files persist across app restarts and export/import cleanly via `SettingsBackupManager.kt`.
- [ ] **Phase 2: Smooth Critically Damped Fast Scrollbars**:
  - [ ] Fast scrolling folder and video lists has zero jitter, micro-vibrations, or visual jumping.
  - [ ] Thumb position interpolates with `animateFloatAsState` critically damped spring.
  - [ ] Scrollbar thumb smoothly expands from `4.dp` resting to `6.dp` active dragging without recomposition churn.
- [ ] **Phase 3: Unified Adaptive Media Thumbnail Engine**:
  - [ ] Thumbnails generate reliably with non-black frames using multi-timestamp probing and Rec. 601 luminance analysis.
  - [ ] Background decode is throttled via `Dispatchers.IO.limitedParallelism(3)`, preventing UI stuttering and CPU spikes in folders with hundreds of media files.
  - [ ] Preference row under Settings shows "Adaptive Scene Thumbnails".
- [ ] **Phase 4: Cold Start Optimization & Startup Splash Intro**:
  - [ ] MPV engine pre-warms on background coroutine on cold start without freezing the UI.
  - [ ] Direct intent launches continue to initialize MPV synchronously with zero latency.
  - [ ] Startup splash screen animates with elastic logo scale and ambient glow, then smoothly fades out.
  - [ ] "Startup Splash Animation" toggle under **Settings → Appearance & Theming** toggles splash screen on or off.
- [ ] **Zero Bleed Integrity**:
  - [ ] Static player modes (`LandscapeCenterControls.kt`, `LandscapeBottomControls.kt`, `PlayerScreenPortrait.kt`) remain 100% frozen with 0 lines changed.

---

## Dev77 Feature Regression Checklist
- [ ] **Custom Layout Studio Zero-Reset Fix**:
  - [ ] Opening Layout Studio directly from player side menu (`3-dot menu → Video & Display → Interface Icons Layout → Open Layout Studio in Settings`) preserves user's custom layout completely without reverting to Classic Center template.
  - [ ] `SettingsScreen` accepts `initialSettings` synchronously from `MainActivity` on millisecond 0.
  - [ ] `initialStudioLayout` has resilient fallback chain (`appSettings.customStudioLayout ?: store.getInitialAppSettings().customStudioLayout ?: StudioTemplates.cloneClassicCenter()`).
  - [ ] Auto-save on dispose or mutation never overwrites user's custom layout with uninitialized default settings.
  - [ ] Clicking "Custom (5)" in player 3-dot menu falls back to `state.customStudioLayout` before cloning template.
- [ ] **Favorite Video Files Entry Points**:
  - [ ] Multi-select contextual action bar displays `StarIcon` (Favorite toggle) button on header for video files.
  - [ ] Selecting video file(s) and tapping 3-dot overflow menu shows "Add to Favorites" / "Remove from Favorites" option.
  - [ ] Tapping favorite toggle updates golden star badge on video thumbnails immediately.
- [ ] **Subtitle Retention Across Navigation**:
  - [ ] Navigating from video playback to Settings and returning retains active subtitle track and external subtitle file path.
  - [ ] Returning to playback does not reset MPV `sid` to "no".
- [ ] **Subtitle Background Box in Real Video Playback**:
  - [ ] Setting subtitle background opacity in Settings renders black background box behind subtitles in real MPV video playback (using `#000000$alphaHex` format).
  - [ ] ASS/SSA embedded subtitles honor background box via `sub-ass-override=force`.
- [ ] **Fast Non-Black Thumbnail Engine**:
  - [ ] Primary fast path queries native MediaStore hardware-accelerated `ContentResolver.loadThumbnail(512, 288)` in ~10ms.
  - [ ] Probing fallback seeks keyframe-aligned frames at 20% and 38% duration, avoiding black intro frame 0L.
- [ ] **Smooth FastScrollbar Physics**:
  - [ ] Grid scrollbar calculates normalized row index (`firstVisibleItemIndex / columns`), eliminating horizontal jumping.
  - [ ] Thumb tracks 1:1 instantaneously during active dragging without spring lag; critically damped spring applies strictly when coming to rest.
- [ ] **Zero Bleed Integrity**:
  - [ ] Static player modes (`LandscapeCenterControls.kt`, `LandscapeBottomControls.kt`, `PlayerScreenPortrait.kt`) remain 100% frozen with 0 lines changed.

---

## Dev78 Feature Regression Checklist
- [ ] **Material 3 Dynamic Bidirectional Insets (Reverse Landscape Clearance)**:
  - [ ] Rotating phone 180° into Reverse Landscape (`270°` sensor orientation) dynamically detects navigation bar on the left edge (`navInsets.left`).
  - [ ] Start margins (`startMargin`, `animatedStartMargin`) automatically expand past the 3-button navigation bar (`<`, `○`, `|||`), ensuring Back button, video title, elapsed time badge (`00:14 / 36:41`), and seekbar start thumb are 100% free of obstruction.
  - [ ] End margins (`endMargin`, `animatedEndMargin`) dynamically account for display cutout on the right edge (`cutoutInsets.right`).
  - [ ] Edge glass shade dynamically renders on `CenterStart` when navigation bar is on the left, and `CenterEnd` when navigation bar is on the right.
  - [ ] `rememberLatchedSystemBarsPadding` resets cleanly on 180° orientation flips via `(configuration.orientation, rotation)` keying.
  - [ ] Gesture navigation mode maintains sleek, tight padding on both edges without dead space.
  - [ ] Supported across all landscape modes: Mode 5 (Custom Layout Studio / `CustomStudioChrome.kt`), Classic Landscape Top Bar & Bottom Section (`PlayerScreenLandscape.kt`), and `CustomLayoutRenderer.kt`.

---

## Dev80 Feature Regression Checklist
- [ ] **Physical Rotation Mapping & Synchronous View Layout Listener**:
  - [ ] Physical rotation mapping accurately routes:
    - `ROTATION_270` (Reverse Landscape) &rarr; Left margin receives full navigation bar clearance (`isNavbarOnLeft = true`), Right margin clears camera cutout.
    - `ROTATION_90` (Standard Landscape) &rarr; Right margin receives full navigation bar clearance (`isNavbarOnLeft = false`), Left margin clears camera cutout.
  - [ ] `View.OnLayoutChangeListener` guarantees zero-latency edge recalculation synchronously on the first layout frame of any 180° flip.
  - [ ] Side navbar thickness is latched (`latchedSideNavPx` ~48dp) when `showNavBarInPlayer == true`; when `showNavBarInPlayer == false`, nav edge clearance collapses to 8dp/12dp edge-to-edge.
  - [ ] Mode 5 `CustomStudioChrome.kt` renders obsidian frosted glass shade behind 3-button navigation bar only on active physical edge when `showNavBarInPlayer == true`; omitted when `showNavBarInPlayer == false`.

---

## Dev82 Feature Regression Checklist
- [ ] **Single-Pass 15% Keyframe Thumbnail Engine**:
  - [ ] Extracts keyframe at 15% duration clamped to `[2s, 60s]` via `OPTION_CLOSEST_SYNC` in ~20ms.
  - [ ] Completely avoids black intro frames and opening logos on cold install without multi-probe loops.
  - [ ] Disk cache files stored at 384x216 in `RGB_565` format.
- [ ] **Playback Gate (`ThumbnailEngine.isPlayerActive`)**:
  - [ ] Entering `Screen.Player` sets `isPlayerActive = true`, immediately halting background thumbnail workers.
  - [ ] MPV playback starts smoothly with zero hardware decoder contention or initial stutter.
  - [ ] Exiting `Screen.Player` back to `Screen.Browser` resets `isPlayerActive = false`, resuming thumbnail loading smoothly.
- [ ] **Process-Wide Singleton In-Memory LRU Cache**:
  - [ ] In-memory bitmap cache survives navigation between Browser, Player, and Settings.
  - [ ] Switching between folders returns cached thumbnails instantly in 0ms without placeholder pop-in.
- [ ] **Cooperative Cancellation**:
  - [ ] Abandoned folder requests abort immediately upon switching folders without queuing or thread pool exhaustion.
- [ ] **5-Point Unrendered Black-Frame Guard & Cache Purge**:
  - [ ] Unrendered black buffers from unsupported system codecs (AV1/VP9) are rejected and display the clean `PlayIcon` card placeholder.
  - [ ] Opening previously cached black thumbnails purges them automatically from disk.
- [ ] **Zero-Overhead MPV Playback Capture (AV1 / Unsupported Codecs)**:
  - [ ] Playing a video with missing thumbnail captures a frame via `MPVLib.grabThumbnail(384)` once after 4 seconds of playback.
  - [ ] Captured frame is saved to LRU memory cache and disk cache without stutter or playback lag.
  - [ ] Returning to Browser displays the real thumbnail in 0ms.
- [ ] **Configurable Thumbnail Percentage & Anti-Blur Detection**:
  - [ ] Settings -> Library presents single-choice selection for Thumbnail Frame Position (5%, 10%, 15%, 20%, 25%, 30%).
  - [ ] Modifying position updates extraction timestamp for newly generated video thumbnails.
  - [ ] Blurry motion frames and dark fades are detected via Laplacian variance score (<5.0) and automatically nudged 3s forward to capture sharp frames.
  - [ ] Thumbnails are downscaled using Skia anti-aliased bicubic filtering (`filter = true`) without pixelation or soft blur.

---

## Dev84 Feature Regression Checklist
- [ ] **Standalone Native C++ FFmpeg Thumbnailer (`libfreedom_thumbnailer.so`)**:
  - [ ] Standalone C++ JNI library links bundled FFmpeg shared libraries (`libavcodec.so`, `libavformat.so`, `libavutil.so`, `libswscale.so`) without symbol collision.
  - [ ] Universal codec decode: Generates thumbnails for AV1 (`video/av01`), 10-bit VP9, HEVC, and H264 directly from disk without requiring video playback.
  - [ ] Direct RGB_565 hardware bitmap synthesis via `AndroidBitmap_lockPixels` and `sws_scale` at 384x216 (50% memory savings, zero intermediate buffers).
  - [ ] 2-thread decoder budget with background OS priority preventing CPU spikes and device heating.
- [ ] **Multi-Tiered Extraction & Anti-Blur Coordination**:
  - [ ] Tier 1: Standalone Native FFmpeg decoder (direct path for all local files).
  - [ ] Tier 2: System Stagefright `MediaMetadataRetriever` fallback (content streams or unsupported formats).
  - [ ] Tier 3: `ContentResolver.loadThumbnail` OS fallback.
  - [ ] Anti-blur Laplacian variance (<5.0) probes +3s forward to guarantee sharp, clear thumbnails across both Native and Stagefright tiers.
- [ ] **Configurable Thumbnail Frame Position**:
  - [ ] Settings &rarr; Library & Browser provides selection dialog for 5%, 10%, 15% (Default), 20%, 25%, 30%.
  - [ ] Selections persist across restarts and immediately adjust sampling for newly scanned media.

---

## Dev85 Feature Regression Checklist
- [ ] **Instant Local Folder Loading (Zero IPC Stalls)**:
  - [ ] Local file thumbnail extraction skips `MediaMetadataRetriever` entirely and goes directly into native C++ FFmpeg in ~15ms.
  - [ ] `max_analyze_duration` capped at 0.5s and `probesize` capped at 512KB for instantaneous container header probing.
  - [ ] Opening folders with dozens of AV1/VP9 clips loads without delay.
- [ ] **Native VP9 Thumbnail Extraction (WebM & MKV)**:
  - [ ] Multi-threaded decoding uses `FF_THREAD_SLICE` instead of `FF_THREAD_FRAME` to prevent multi-frame buffering stalls.
  - [ ] Filters and counts strictly video packets to bypass interleaved Opus/Vorbis audio clusters without premature loop exhaustion.
  - [ ] Flushes decoder buffer (`avcodec_send_packet(codecCtx, nullptr)`) and includes triple fallback to timestamp 0.
- [ ] **Proportional Center-Crop & Hardware Stream Rotation**:
  - [ ] Portrait videos (9:16 or non-16:9) center-crop vertically/horizontally without squashing or stretching into 16:9.
  - [ ] Reads stream display matrix and `rotate` metadata tags in C++ JNI, automatically rotating 90°, 180°, or 270° in ~0.05ms.
- [ ] **Multi-Point Peak Sharpness Anti-Blur Engine**:
  - [ ] Downscales via `SWS_BICUBIC` for high-frequency edge retention.
  - [ ] Laplacian gradient scoring evaluates across 75% central frame area.
  - [ ] Probes candidate timestamps (+8%, +16%) if sharpness < 16.0, keeping the highest-scoring candidate.
- [ ] **H.265 / HEVC & H.266 / VVC Future-Proofing**:
  - [ ] Verified native decoders present in bundled FFmpeg binary for current and next-gen video formats.
- [ ] **Universal WebM VP9 Extraction (Unindexed & 10-Bit Profile 2)**:
  - [ ] `findSoftwareDecoder` prioritizes pure software `Google VP9` (`vp9`) to bypass Android MediaCodec hardware wrapper stalls.
  - [ ] Sample depth-aware planar cropping (`bytesPerSample = (depth > 8) ? 2 : 1`) maintains 16-bit word alignment for 10-bit VP9 Profile 2.
  - [ ] 2MB probe budget with 2.0s analyze duration reliably parses WebM container clusters with large initial Opus audio tracks.
  - [ ] Format-level and byte-level rewind (`avio_seek`) safely recovers unindexed WebM streams lacking cue seek tables.
  - [ ] `isFrameSolidBlack` luminance sampling automatically skips up to 40 introductory black fade-in frames (e.g. 1DM+ music videos starting at R=0,G=0,B=0) and locks onto the first active, colorful video scene (~1s) without requiring video playback.

---

## Dev88 Feature Regression Checklist
- [ ] **Full Dynamic Range & Studio Matrix Conversion (`sws_setColorspaceDetails`)**:
  - [ ] Limited range $Y \in [16..235]$ expanded to Full Dynamic Range $[0..255]$ with $SWS\_CS\_ITU709$ matrix.
  - [ ] Deep rich true blacks ($16 \to 0$) and pure highlights ($235 \to 255$) without washed-out grey haze or muddy contrast.
  - [ ] Full BT.709 matrix preserves saturated, vivid reds, blues, and skin tones.
- [ ] **High-Resolution 512x288 & 32-Bit ARGB_8888 Native Bitmaps**:
  - [ ] Bitmaps synthesized directly at $512 \times 288$ in 32-bit `ARGB_8888` (16.7 million colors, zero banding).
  - [ ] 32-bit rotation buffer handles 90°, 180°, and 270° orientations with correct 4-byte pixel strides.
- [ ] **Scene-Aware Fade-In Luminance Detection & Brightest Frame Fallback**:
  - [ ] Skips underexposed fade-in transition frames ($Y < 45$) up to 35 frames ($\sim1.4\text{s}$) to capture full scene illumination.
  - [ ] Caches brightest frame encountered as fallback so naturally dark scenes (night footage) never fail.
- [ ] **Anti-Aliased Compose Upscaling (`FilterQuality.Medium`)**:
  - [ ] Grid cards and list row `Image` composables render with bilinear anti-aliasing instead of blocky pixelation.
- [ ] **Disk Cache Version Invalidation (`thumbnails_v3`)**:
  - [ ] Upgrades cache directory to `thumbnails_v3` with quality 88 JPEG compression.
  - [ ] Purges legacy `thumbnails` directory on startup so all previously dimmed thumbnails regenerate in crisp $512 \times 288$ high-definition.

---

## Dev89 Feature Regression Checklist
- [ ] **Universal Container-Level Seek Protocol for WebM / MKV**:
  - [ ] Uses `avformat_seek_file(fmtCtx, -1, INT64_MIN, seekTimeUs, seekTimeUs, 0)` to seek across container clusters without requiring stream-level `Cues` index tables.
  - [ ] Falls back to stream PTS seeking (`av_seek_frame`) and legacy container seeking if needed.
  - [ ] Percentage seek (e.g. 15%, 20%, 30%) reliably lands in the middle of downloaded media clips instead of defaulting to 0.0s intro frames.
- [ ] **Strict Isolated Cache Keys Per Frame Percentage**:
  - [ ] Cache keys formatted as `${mediaId}_${dateModifiedMs}_p${percent}` across `getCached()` and disk persistence.
  - [ ] Switching frame position percentage invalidates in-memory and disk lookups, extracting a fresh thumbnail at the newly selected timestamp.
- [ ] **Real-Time Compose Recomposition & Live Lifecycle Synchronization**:
  - [ ] `framePositionPercent = appSettings.thumbnailFramePosition` wired into `remember` and `LaunchedEffect` keys across search and folder grid/list views.
  - [ ] Returning from Settings (`ON_RESUME`) syncs `libraryStore.getInitialAppSettings()` and triggers live thumbnail regeneration immediately without app restart.

---

## Dev90 Feature Regression Checklist
- [ ] **Keyframe-Gated Decoding & `AVDISCARD_NONKEY` Hardware Protection**:
  - [ ] Unreferenced VP9 delta packets arriving before the first intra-keyframe are discarded at zero CPU cost without entering the decoder.
  - [ ] Prevents "Not all references are available" decoding errors on unindexed WebM / MKV downloads.
  - [ ] Guarantees the very first decoded frame after seeking is an intra-keyframe with 100% valid references.
- [ ] **Single-Pass Tier 1 Architecture (-50 Net Lines of Bloat Expunged)**:
  - [ ] Removed all secondary and tertiary probing passes (`+8%`, `+16%`) and Laplacian variance loops from `ThumbnailEngine.kt`.
  - [ ] Each media file extracted in exactly one fast pass (~15ms) with zero file handle thrashing, zero heating, and zero UI stutter.
- [ ] **Stream-First Seek Order & 600 Packet GOP Window**:
  - [ ] Evaluates stream-level backward seek (`av_seek_frame`) before container-level fallbacks.
  - [ ] Expanded packet budget to 600 packets (~24s window) so long-GOP YouTube/1DM+ clips reliably find their keyframe without falling back to 0.0s.

---

## Dev111 Feature Regression Checklist
- [ ] **Layout Studio Custom Section Modal Keyboard & Activation**:
  - [ ] Opening `+ New Custom Section` dialog automatically focuses the Section Title input and summons the software keyboard.
  - [ ] Tapping anywhere in the 42dp title container requests focus and displays the typing cursor.
  - [ ] "Create Section" button is active immediately and accepts empty title by defaulting to "Custom Section".
- [ ] **Custom Horizontal Section Top-Header Parity**:
  - [ ] Custom horizontal sections span full width (`fillMaxWidth()`) and respect camera notch / navigation bar insets (`startMargin`, `endMargin`).
  - [ ] Runtime track height is fixed at `44.dp`; studio 16:9 preview track height is `28.dp`.
  - [ ] Items flow left-to-right in live player and editor card displays items in standard top-to-bottom order (first card = leftmost token).
  - [ ] Overflow protection via `horizontalScroll` prevents buttons from pushing offscreen.

---

## Dev137 Feature Regression Checklist

### PiP (Picture-in-Picture) Clean Canvas
- [ ] Tapping PiP button enters PiP mode cleanly without UI junk or overlay controls
- [ ] All Compose chrome, gesture overlays, seekbars, and action bubbles completely hide in PiP mode
- [ ] Native Android 3-button PiP controls (`-5s`, `Play/Pause`, `+5s`) respond immediately
- [ ] Back button does not trigger dismiss/teardown while PiP mode is active
- [ ] Returning from PiP restores full player UI without layout distortion or black screen

### Zero-Gap Continuous Background Audio
- [ ] Switching app to background with Background Play enabled continues audio immediately without stutter (~0ms audio gap)
- [ ] Returning to foreground reattaches video surface seamlessly (`vid = "auto"`)
- [ ] Background play toggle in Player menu and Quick Actions synchronizes with `MediaLibraryStore` and persists across app restarts

### Subtitle Engine Synchronization & Styling Persistence
- [ ] Subtitle sync adjustment dialog displays fine (`±50ms`), coarse (`±500ms`), and instant `Reset` steppers
- [ ] Adjusting subtitle font size, text color, background opacity, and vertical position in player persists to `MediaLibraryStore`
- [ ] Reopening video or launching app loads persisted subtitle styles automatically

### Audio Equalizer Presets & Effects Persistence
- [ ] Single source of truth (`AudioEqualizerPresets`) supplies all 10 presets across Player and Settings dialogs
- [ ] Tapping Equalizer quick action cycles presets with toast notification; long-pressing opens Equalizer dialog
- [ ] Equalizer band adjustments, DRC, Pitch Correction, and Volume Boost persist to `MediaLibraryStore`

### Browser 2-Column Search Grid & Folder Jump
- [ ] Video search results render in 2-column grid with clear aspect ratio and readable metadata
- [ ] Long-clicking search result jumps to parent folder; when "Scroll to Last Played Video" is active, scrolls to and double-blinks target video

### YouTube-Style Text & Glyph Drop Shadow (Atmosphere Overlays)
- [ ] Video titles, timestamps, and numbers on the video plane render with downward grounding text shadow (`Offset(0f, 2f)`, blur `3.5f`, 75% black)
- [ ] Text remains crisp and legible even against pure `#FFFFFF` white high-key video scenes
- [ ] Bare floating action icons (when Pill is toggled OFF) render dual-layer silhouette underlay (`0dp, 1.2dp` downward in 70% black) preventing white vectors from vanishing
- [ ] When Pill is ON, silhouette shadow is cleanly suppressed (pill container provides visual grounding)
- [ ] Layout Studio &rarr; `⋮` &rarr; "Pill Theming & Contrast..." includes "Text & Glyph Drop Shadow" toggle (ON/OFF)
- [ ] Toggling Drop Shadow OFF cleanly disables shadows across all video overlays and 16:9 preview canvas
- [ ] Drop shadow state persists across layout saves, resets, and app restarts

---

## Dev144–Dev146 Feature Regression Checklist

### Layout Studio Hardware Display & Preview Parity
- [ ] **Hardware Aspect Ratio Adaptation (`StudioDisplayGeometry.kt`)**:
  - [ ] Canvas preview aspect ratio adapts to live hardware bounds (`maximumWindowMetrics.bounds`, e.g. 2.22:1 on S20 FE) instead of hardcoded 16:9.
  - [ ] Corner radii match physical device corner curve.
  - [ ] Devices without a camera cutout do not render a fake camera punch-hole dot (`geometry.hasCutout`).
- [ ] **Center Stopper Token Alignment (`StudioPreviewViews.kt`)**:
  - [ ] Play/pause stopper token centers perfectly on the preview canvas via `contentAlignment = Alignment.Center`.
- [ ] **Section 3 Seekbar Parity (`StudioPreviewViews.kt`)**:
  - [ ] `seek_bar` token renders with full `48dp * scaleFactor` container height and centered red track (`#FF0033`).
  - [ ] Seekbar expands dynamically to full width via `Modifier.weight(1f)`.
  - [ ] Anchoring Section 3 at bottom (`yPercent = 1.0`, `yOffsetDp = 14dp`) keeps seekbar visible and selectable on preview canvas.
- [ ] **Landscape Navigation Bar Simulation**:
  - [ ] Detection must query system `Settings.Secure.navigation_mode` rather than portrait `WindowInsets` to correctly differentiate 3-button navigation from gesture navigation.
  - [ ] On 3-button devices, right-side navbar strip and inset clearance simulate landscape player edge margin.
  - [ ] On gesture navigation devices, side margin is 0dp.

---

## Dev147 Feature Regression Checklist

### Stopper (Wall) Token Architecture
- [ ] **Ergonomic Bottom Sheet (`StudioStopperBottomSheet.kt`)**:
  - [ ] Anchored bottom sheet keeps live preview visible above in upper half of screen.
  - [ ] Header displays redline barrier glyph `[ ❚ ]` and title.
  - [ ] Origin Edge selector: `[ |→ Left ]` vs `[ Right ←| ]` toggles origin and preserves physical position ($X' = \text{totalWidth} - X$).
  - [ ] Unit selector: `dp` (2 dp steppers) and `%` (0.25% steppers) accurately synchronized.
  - [ ] Continuous slider with haptic ticks and quick preset chips (`0`, `50`, `100`, `160`, `240`, `320`, `400`, `500`, `600`, `700`, `800 dp` / `%`) update live preview.
  - [ ] Lock toggle `[ 🔒 Locked ]` / `[ 🔓 Unlocked ]` dims and disables hitboxes.
  - [ ] `[ ✕ Cancel ]` reverts to initial state; `[ ✓ Save ]` persists changes.
- [ ] **Runtime Engine Compartmentalization**:
  - [ ] Stopper coordinate resolved via single mathematical source of truth `resolveStopperOffsetDp(...)`.
  - [ ] Sections with multiple stoppers partition tokens into $N+1$ compartments without jamming at left edge.
  - [ ] Stoppers remain completely invisible in actual playback runtime (`width = 0.dp`), serving purely as layout boundaries.

---

## Dev148 Feature Regression Checklist

### Spacer Token Architecture (Model B — Anchored Spatial Corridor)
- [ ] **Option 1 Dual-Subtab Bottom Sheet (`StudioSpacerBottomSheet.kt`)**:
  - [ ] Compact bottom sheet preserves upper video preview.
  - [ ] Header displays cyan expansion glyph `[ ◀━▶ ]` and `[ ⋮ ]` overflow menu.
  - [ ] 3-dot overflow menu includes "Reset spacer to 2 dp" resetting mode to FIXED, width to 2 dp, and anchor to 2 dp.
  - [ ] Mode selector toggles between `[ Fixed Width ]` and `[ Elastic (Spring) ]`.
- [ ] **Fixed Width Mode**:
  - [ ] Subtab `[ 📍 Anchor Position (X) ]`:
    - [ ] Origin edge `[ |→ Left ]` vs `[ Right ←| ]` works with position preservation.
    - [ ] `dp` (2 dp steppers) and `%` (0.25% steppers) with slider and scrollable presets (`0` to `800 dp` / `%`).
  - [ ] Subtab `[ ◀━▶ Gap Width (W) ]`:
    - [ ] Expansion direction toggles: `[ |→ Right ]` ($[X .. X+W]$), `[ ←|→ Center ]` ($[X - W/2 .. X + W/2]$), `[ ←| Left ]` ($[X - W .. X]$).
    - [ ] Range: `2 dp` to `1000 dp` (2 dp steppers) and `%` (0.25% steppers).
    - [ ] Presets chips: `2`, `4`, `8`, `16`, `24`, `32`, `48`, `64`, `96`, `128`, `200`, `350`, `500`, `750`, `1000 dp` (and `%` chips in percent mode).
    - [ ] `spacerWidthMode` correctly persists (`"dp"` vs `"percent"`).
- [ ] **Elastic (Spring) Mode & Anti-Collision Bumper**:
  - [ ] Minimum Squeeze Floor `minElasticWidthDp` stepper and slider (`2 dp` to `1000 dp`).
  - [ ] Buttons push apart dynamically on wide screens, but never compress closer than `minElasticWidthDp` on narrow screens.
- [ ] **Runtime Corridor Engine**:
  - [ ] `resolveSpacerCorridor(...)` splits section into Left Compartment $[0 \dots X_1]$ and Right Compartment $[X_2 \dots \text{Width}]$ in `CustomStudioChrome.kt`.
  - [ ] Empty corridor between $X_1$ and $X_2$ strictly prevents buttons from overlapping.
  - [ ] `StudioAboveProgressShelf` in `CustomStudioShelves.kt` honors anchored spacer corridor.
  - [ ] Percentage width scales to actual physical display width in `CustomStudioTokenRenderer.kt`.
  - [ ] Layout Studio preview canvas in `StudioPreviewViews.kt` reflects the exact same corridor geometry and elastic minimum squeeze floor 1:1.

---

## Dev150 Feature Regression Checklist

### Cold-Start Performance & Settings Deserialization Optimization
- [ ] **Sub-1s Cold Launch (< 1000ms)**:
  - [ ] App cold start (`am start -W -S ...`) launches browser in under 1 second on low-end / Android 9 devices (measured ~750ms - 980ms, reduced from 5.04s).
  - [ ] Zero multi-dex classloading lock verification delays.
- [ ] **Decoupled Studio Presets Deserialization**:
  - [ ] Initial cold-start settings (`getInitialAppSettings()`) loads lean JSON without parsing bloated layout presets array on the main thread during `Activity.onCreate()`.
  - [ ] `savedStudioPresets` loaded on-demand when Settings or Layout Studio is opened.
  - [ ] Saved custom layout presets persist reliably across saves and app restarts.
- [ ] **R8 Release Bytecode Optimization**:
  - [ ] Production dev build uses `assembleRelease` with minification enabled, reducing APK footprint from 177MB to ~134MB.
  - [ ] Proguard rules protect Kotlinx serialization models (`com.freedom.player.core.data.**` and `MediaFolder`).

---

## Dev153 Feature Regression Checklist

### Multi-Spacer Chaining, 2-Stage Dynamic Compression & Vertical Stopper Engine
- [ ] **Sequential Row Chaining (`RenderStudioSequentialRow`)**:
  - [ ] Multiple anchored and elastic spacers chain sequentially within compartments without overlapping.
  - [ ] Stage 1: Inter-token gaps compress gracefully from 8 dp towards 0 dp under viewport constraints.
  - [ ] Stage 2: Tokens scale down proportionally when available width is severely constrained, never clipping off-screen.
- [ ] **Vertical Stopper & Spacer Engine**:
  - [ ] Vertical sections partition tokens into vertical compartments across stoppers.
  - [ ] Auto-anchor calculation works accurately in vertical mode ($Y$ axis) with top/bottom origin support.
  - [ ] Reset affordance in 3-dot overflow menu resets spacers cleanly.
  - [ ] Preview canvas matches runtime vertical stopper dividers (`Color(0xFFFF3344)`) 1:1.

---

## Dev154 Feature Regression Checklist

### CAD-Style Safe Hardware Inset Boundary Hairlines
- [ ] **Option A Boundary Guides (`StudioPreviewViews.kt`)**:
  - [ ] Dashed yellow guidelines (`Color(0xFFFFCC00)`) render at left cutout safe margin and right navigation bar safe margin.
  - [ ] Corner caliper tick marks rendered at top and bottom of each guideline.
  - [ ] Camera cutout punch-hole circle glyph rendered on left boundary.
  - [ ] 3-dot navigation bar column glyph rendered on right boundary.
- [ ] **`[ ⌖ Guides ]` Toggle**:
  - [ ] Top bar pill toggle smoothly toggles both alignment grid crosshairs and safe hardware boundary hairlines.

---

## Dev155 Feature Regression Checklist

### YouTube Pure Screen-Center Alignment
- [ ] **Pure Geometric Screen Centering ($W/2, H/2$)**:
  - [ ] Free-floating custom sections (no stoppers, e.g. Play/Pause button) use `wrapContentSize()` and honor `(cXBias, cYBias)`.
  - [ ] Setting $x = 50\%, y = 50\%$ aligns the Play/Pause button directly on the cyan reticle ($W/2, H/2$) with zero asymmetrical margin distortion.
  - [ ] Full-width compartment shelves (with stoppers) continue to span between safe hardware margins.
  - [ ] Exact 1:1 positioning parity between live preview ([StudioPreviewViews.kt](file:///c:/Users/cinnamon/Documents/media%20player%20project/FreedomPlayer/core-ui/src/main/java/com/freedom/player/core/ui/settings/StudioPreviewViews.kt)) and player runtime ([CustomStudioChrome.kt](file:///c:/Users/cinnamon/Documents/media%20player%20project/FreedomPlayer/feature-player/src/main/java/com/freedom/player/feature/player/CustomStudioChrome.kt)).

---

## Dev156 Feature Regression Checklist

### Settings Screen M3 Card Layout & FlowRow Search Landing
- [ ] **Unified M3 Card Layout**:
  - [ ] Main settings groups render cleanly in elevated M3 cards (`colors.surface`) with hairline borders (`colors.outlineVariant`).
- [ ] **Search Landing Ergonomics**:
  - [ ] Search landing chips use `FlowRow` to prevent rigid squishing or vertical letter-wrapping.
  - [ ] Topics represent genuine FreedomPlayer features (# Theme, # Gestures, # Equalizer, # Subtitles, # Audio, # Refresh Rate, # Hardware Decoder, # Seekbar, # Thumbnails).
  - [ ] `FocusRequester` activates cursor and software keyboard immediately on search entry.

---

## Dev157 Feature Regression Checklist

### Calm Settings Typography (MorpheTrailingValue) & Video Scrim Isolation
- [ ] **Calm Trailing Value Typography**:
  - [ ] Trailing setting values (`Auto`, `1080p`, `Default`) rendered via `MorpheTrailingValue` (13sp normal weight, subdued slate `#94A3B8`).
  - [ ] Trailing values never use glowing accent colors.
  - [ ] Applied across all 10 subpages (Theme, Subpages, Seekbar, PlayerUI, Subtitles, Library, Audio, Gestures, Lab, Screen).
- [ ] **Video Player OSD Isolation**:
  - [ ] `FreedomTheme.kt` isolates `playerAccent = Color(0xFF4FC3F7)` so video player transport bar and OSD scrims remain dark cinematic.

---

## Dev160 Feature Regression Checklist

### Dedicated Background Play & Notification Settings
- [ ] **Dedicated Settings Category**:
  - [ ] "Background Play & Notification" entry appears in Settings list with dedicated icon.
  - [ ] Opening subpage displays live visual notification preview card reflecting real theme/customization state.
- [ ] **Notification Permission Badge**:
  - [ ] On Android 13+, displays current POST_NOTIFICATIONS permission status.
  - [ ] If not granted, provides prominent "Grant Permission" action button.
- [ ] **Customization Controls**:
  - [ ] "Clean Video Title" toggle strips raw container extensions (`.mp4`, `.mkv`, etc.).
  - [ ] "Video Thumbnail" toggle shows/hides album art / video frame.
  - [ ] "Notification Actions" button opens 5-slot interactive customizer modal.
  - [ ] Reordering or reassigning slots updates system notification buttons immediately.

---

## Dev161 Feature Regression Checklist

### Autonomous Next/Previous Notification & Playlist Engine
- [ ] **Notification Next & Previous Controls**:
  - [ ] Tapping `[Next]` in notification while screen is off / app minimized plays next track with zero screen wake.
  - [ ] Tapping `[Previous]` in notification immediately switches to previous track.
  - [ ] Notification title, seekbar, duration, and artwork update immediately on track switch.
- [ ] **Folder Traversal & External File Launches**:
  - [ ] Videos opened from external file managers (Solid Explorer, Downloads, etc.) can skip to next/prev video in same folder.
  - [ ] Natural alphanumeric ordering (`Episode 1`, `Episode 2`, `Episode 10`) handles numbered video series accurately without 1 -> 10 -> 2 jumps.
  - [ ] Internal library videos follow the user's active folder sort options.
- [ ] **Boundary & Loop Mode Integration**:
  - [ ] When Loop mode is `PLAYLIST`, Next at end of folder loops to first track, and Previous at start wraps to last.
  - [ ] When Loop mode is `OFF`, stops cleanly at boundaries without error.
  - [ ] When Loop mode is `SINGLE`, background ticker repeats the current track seamlessly.
- [ ] **Foreground State Synchronization**:
  - [ ] Switching tracks in background and reopening FreedomPlayer synchronizes the player canvas and timeline instantly with active audio.
  - [ ] Zero surface crashes, zero black frame flicker on track switch.

### Layout Studio Inter-Token Spacing & Dropdown Chevron Controls
- [ ] **Dynamic Token Spacing & Hitbox Isolation**:
  - [ ] Pill ON tokens sit with a crisp 8dp visual gap between circular discs.
  - [ ] Pill OFF (bare) tokens sit with a 12dp visual gap between glyphs (Option C: 5dp touch padding per side + 2dp spacer) with zero hitbox overlap.
  - [ ] Mixed pairs (Pill ON next to Pill OFF) sit with an 8dp visual gap (3dp spacer).
  - [ ] Spacer tokens placed side-by-side sit flush (0dp).
  - [ ] Heterogeneous token sizes (S, M, L, XL) maintain uniform visual spacing with zero touch collision across different mobile screen densities.
- [ ] **Dropdown Chevron Section-Aware Positioning & 1dp Stepper**:
  - [ ] When `dropdown_chevron` is clicked in Top Header, the opened row cleanly clears the header without drawing over the title text or back button.
  - [ ] When placed in vertical sections (Left/Right Thumb or custom vertical), opened row tracks vertical position with safe side margins.
  - [ ] Token options dialog provides 1dp micro-stepper (`[-10]`, `[-1]`, `[+1]`, `[+10]`), slider (-100dp to +300dp), and preset chips for fine-tuning vertical offset.
- [ ] **Live Layout Studio Preview Parity**:
  - [ ] Top Header preview row matches runtime player 4dp spacing.
  - [ ] Preview canvas renders live `[ ⌄ PANEL ]` shelf reflecting real-time vertical movement as the 1dp stepper is adjusted.

### Playback Resume & Metadata Sync Restoration (dev162)
- [ ] **Hardware Surface Resume Restoration**:
  - [ ] Opening any video from the Browser restores the saved playback position (Smart Resume / Auto-Resume).
  - [ ] Exiting Player to Settings (or Layout Studio) and returning via Back button resumes at the exact second without resetting playback position to 00:00.
  - [ ] Exiting Player to Browser and re-clicking the video prompts Smart Resume dialog or resumes cleanly at the saved position.
  - [ ] `FreedomVideoSurface.kt` strictly defers file loading to `surfaceCreated`, preserving the native MPV lifecycle contract (`vo=gpu` after surface attachment).
- [ ] **Autonomous Notification & Service Playback Parity**:
  - [ ] Autonomous Next and Previous playlist navigation in `MediaPlaybackService` functions smoothly.
  - [ ] Active video path and title are synchronized across `onBack`, `onVideoEnded`, `onOpenSettings`, `onNextVideo`, and `onPreviousVideo` in `MainAppHost.kt` with clean fallback when service is inactive.

---

### 100% Offline Privacy Mode & Unified Network Architecture (dev163)
- [ ] **Network Privacy Gate**:
  - [ ] Fresh installs default to `privacyMode = true` in `AppSettings`.
  - [ ] `NetworkPrivacyGate.isAllowed()` returns `false` when Privacy Mode is active.
  - [ ] `searchOnlineSubtitles` and `downloadAndApplySubtitle` abort with zero HTTP connections when Privacy Mode is active.
  - [ ] `UnifiedCastDiscovery` and `FCastDiscovery` return empty flows with zero NsdManager listeners or mDNS probes.
  - [ ] `FCastClient`, `ChromeCastClient`, and `AirPlayClient` throw `PrivacyModeBlockedException` before opening raw/SSL/HTTP sockets.
  - [ ] `LocalMediaServer` refuses to bind `ServerSocket(0)` when Privacy Mode is active.
- [ ] **Native MPV & Intent Hardening**:
  - [ ] `FreedomVideoSurface` sets `network=no` and restricts `protocol_whitelist=file,content,fd,archive` when `isPrivacyMode = true`.
  - [ ] Remote stream URLs (`http://`, `https://`, `rtsp://`, etc.) are rejected before calling `loadfile`.
  - [ ] Inbound remote stream intents (`ACTION_VIEW`) trigger the M3 Privacy Dialog with "Disable & Play" vs "Cancel" without opening sockets.
- [ ] **UI Affordances & Locks**:
  - [ ] Hamburger Drawer renders "Local Network" and "FCast" cards dimmed (`alpha = 0.38f`) with trailing lock badges and disabled click.
  - [ ] Hamburger Drawer "Privacy / Local Mode" card shows live status and toggles `privacyMode`.
  - [ ] Settings Island 5 renders "Local Network & Remote Storage" row dimmed with OFFLINE lock badge.
  - [ ] Player `CastButton` renders dimmed with lock indicator; tapping shows toast notice.
  - [ ] `CastMenuPage` displays Offline Privacy Shield card.

---

### Settings Search Redesign & Precision Highlight Hub (dev164)
- [ ] **Direct Full-Width Search Bar (Layout Option A)**:
  - [ ] Pinned search bar sits cleanly beneath the "Settings" title header on the root screen.
  - [ ] Redundant top-right search icon removed from top bar.
  - [ ] Tapping search bar smoothly transitions to search mode and requests keyboard focus.
- [ ] **One UI Clutter Elimination**:
  - [ ] Samsung One UI "# Popular topics" hashtag chips removed entirely.
  - [ ] Pre-seeded dummy queries removed; authentic user query history only.
  - [ ] Empty state renders calm search hint or history items with single-tap removal `✕` and "Clear all".
- [ ] **Grouped Category Results (Way 1)**:
  - [ ] Search results grouped under their respective `M3SettingsGroupCard` categories.
  - [ ] Hairline dividers separate items inside group cards.
  - [ ] Subpage breadcrumbs rendered in uppercase accent color (`› FOLDER DEFAULTS`).
  - [ ] Defensive single-line text truncation with `TextOverflow.Ellipsis`.
- [ ] **1:1 Deterministic Deep-Linking**:
  - [ ] Nested settings in `FOLDER_DEFAULTS`, `VIDEO_DEFAULTS`, `LANDSCAPE_LAYOUTS`, and `PORTRAIT_LAYOUTS` open their exact subpage.
  - [ ] Every searchable setting passes deterministic `settingId`.
- [ ] **Precision Single-Row Blink & Dynamic Theming**:
  - [ ] `isSettingMatch` strictly enforces exact ID / exact title matching; zero sibling multi-row blinking.
  - [ ] Pulse animation uses dynamic `LocalFreedomColors.current.accent` with 12dp rounded glow pill.
  - [ ] Highlight target auto-clears after 2 seconds to prevent lingering state or re-blink on rotation.

---

## Dev167 Feature Regression Checklist

### Hairline Separator Token Architecture
- [ ] **Ergonomic Bottom Sheet (`StudioSeparatorBottomSheet.kt`)**:
  - [ ] Anchored bottom sheet keeps live preview visible above in upper half of screen.
  - [ ] Header displays hairline badge `[ │ ]`, title "Hairline Separator", overflow `[ ⋮ ]`, and close `[ ✕ ]`.
  - [ ] 3-dot overflow menu includes "Reset to defaults (24dp, 1.5dp, 35% white)".
  - [ ] Height: 8 dp to 48 dp with steppers (`-1`, `+1`), slider, and quick presets (`12`, `16`, `20`, `24`, `32`, `40`, `48 dp`).
  - [ ] Thickness: Choice chips (`1.0`, `1.5`, `2.0`, `3.0`, `4.0 dp`).
  - [ ] Opacity: 10% to 100% with steppers (`-5%`, `+5%`), slider, and quick presets (`20% Subtle`, `35% Default`, `60% Medium`, `100% Solid`).
  - [ ] Color Mode: Segmented control (`Pure White`, `Theme Accent`, `Muted Gray`).
  - [ ] `[ ✕ Cancel ]` restores initial state; `[ ✓ Save ]` persists changes.
- [ ] **0 dp Flush Boundary & Layout Engine Unification**:
  - [ ] `CustomStudioChrome.kt`: `SEPARATOR` excluded from inter-token gap injection (sits flush at `0 dp` gap).
  - [ ] Adjacent hairlines sit flush with `0 dp` gap.
  - [ ] `StudioSectionCards.kt`: Status badge displays `[ H: 24dp ]` and opens bottom sheet on tap.
  - [ ] `StudioPreviewViews.kt`: Scaled 1:1 preview canvas synchronized with dynamic height, thickness, opacity, and color.
- [ ] **Studio Action Token Ecosystem & Subtitles Pioneer Checklist**:
  - [ ] `StudioActionTokenBottomSheet`: Anchored bottom alignment, drag handle, 2-tab switcher (`🎨 Appearance` vs `⚡ Gestures`).
  - [ ] Sizing: Continuous slider (12dp–48dp) with micro-steppers `[-1]/[+1]` and presets `S/M/L/XL`; preset taps synchronize `size` and `sizeDp` without state poisoning.
  - [ ] Pill Toggle: ON/OFF toggle cleanly decouples pill styling from icon dimensions.
  - [ ] Active Indicator Styles: Dropdown offering `MORPH_FILL`, `BASE_DASH`, `CORNER_DOT`, `HALO_RING`, `ACCENT_TINT`, `INVERT`.
  - [ ] Live Simulation Toggle: `[ Simulate Active: ON | OFF ]` previews indicators live on canvas before saving.
  - [ ] Active Color Selector: Choice chips (`Theme Accent`, `Pure White`, `Studio Amber`, `Electric Red`).
  - [ ] Gestures Tab: Single Tap action dropdown (`Toggle ON / OFF`, `Cycle Next Track`, `Open Track Picker`, `Disabled`).
  - [ ] Gestures Tab: Long Press action dropdown (`Open Subtitles Side Panel`, `Search Subtitles Online`, `Open Track Picker`, `Disabled`).
  - [ ] Revertable Controls: `[ ✕ Cancel ]` restores initial state; `[ ✓ Save ]` persists changes; `[ ⋮ ]` overflow offers reset to defaults.
  - [ ] Runtime Dispatch (`CustomStudioActionDispatcher.kt`): `StudioActionDisc` renders selected active indicator both with pill and without pill; tap and long-press dispatch execute selected gesture actions without breaking track playback.
- [ ] **Mute Action Token Checklist**:
  - [ ] Unmuted state renders sound waves speaker (`ic_m3_volume_up`); Muted active state renders slashed speaker (`ic_m3_mute`).
  - [ ] When Pill is ON, muting illuminates the pill container with `ic_m3_mute` cleanly inside.
  - [ ] When Pill is OFF, muting renders `ic_m3_mute` with selected floating indicator (Corner Dot, Underline Dash, Laser Accent Tint, Inversion).
  - [ ] Single tap executes configured action (`Toggle Mute`, `Open Audio Tracks`, `Open Equalizer`, `Disabled`).
  - [ ] Long press executes configured action (`Open Audio Tracks Menu`, `Open Audio Equalizer`, `Reset Volume to 100%`, `Disabled`).
  - [ ] Live preview simulation in Studio Preview synchronizes unmuted waves vs muted slash with indicator styling.
- [ ] **Speed Action Token & 1:1 Corridor Preview Checklist**:
  - [ ] In-Sheet 1:1 Corridor Preview Stage: Renders target token at 1:1 hardware scale flanked by left/right neighbors at 0.38f opacity.
  - [ ] Clean formatted speed label: whole numbers render as `1x`, `2x`, `3x` instead of `1.0x`, `2.0x` to prevent horizontal text clipping.
  - [ ] When Pill is ON, non-1.0x speed illuminates the pill container with clean white text inside.
  - [ ] When Pill is OFF, default active indicator is `ACCENT_TINT` in Studio Amber (`#F59E0B`), tinting the speed text directly.
  - [ ] Single tap executes configured action (`Cycle Speed`, `Toggle 1.0x / 2.0x`, `Open Speed Panel`, `Reset to 1.0x`, `Disabled`).
  - [ ] Long press executes configured action (`Open Speed Side Panel`, `Reset to 1.0x`, `Disabled`).
  - [ ] Live preview simulation in Studio Preview and 1:1 corridor stage shows `1.5x` with active illumination vs `1x` when idle.
- [ ] **Cast Action Token Checklist**:
  - [ ] Idle state renders base neutral outline cast icon (`ic_m3_cast`).
  - [ ] When Pill is ON, active casting illuminates the pill container with clean `ic_m3_cast` inside (preventing indicator clash).
  - [ ] When Pill is OFF, active casting with `MORPH_FILL` morphs from `ic_m3_cast` to signal waves `ic_m3_cast_connected`.
  - [ ] Privacy Mode Invariant: If `!NetworkPrivacyGate.isAllowed()`, token dims to `0.38f`, active indicators are suppressed, and tapping warns with toast.
  - [ ] Single tap executes configured action (`Open Cast Side Panel`, `Open Cast Dialog`, `Toggle / Manage`, `Disabled`).
  - [ ] Long press executes configured action (`Open Cast Side Panel`, `Open Cast Dialog`, `Manage Active Cast`, `Disabled`).
  - [ ] Live preview simulation in Studio Preview and 1:1 corridor stage correctly renders idle vs connected states.
- [ ] **Lock Action Token Checklist**:
  - [ ] Idle state renders clean neutral locked padlock (`ic_m3_lock`).
  - [ ] When Pill is ON, locked state illuminates the pill container with `ic_m3_lock` cleanly inside (preventing indicator clash).
  - [ ] When Pill is OFF, active locked state with `MORPH_FILL` (Option 2) morphs from open shackle `ic_m3_lock_open` (idle) to closed padlock `ic_m3_lock` (locked).
  - [ ] Floating indicators (Corner Dot, Base Dash, Accent Tint, Halo Ring, Inversion) render `ic_m3_lock` with the selected indicator.
  - [ ] Single tap executes configured action (`Lock All Controls`, `Open Interface Settings`, `Disabled`).
  - [ ] Long press executes configured action (`Open Interface Menu`, `Lock All Controls`, `Disabled`).
  - [ ] Live preview simulation in Studio Preview and 1:1 corridor stage correctly renders idle open lock vs active closed lock.
- [ ] **HW Decoder Action Token Checklist**:
  - [ ] Text token renders dynamic decoder code (`HW`, `SW`, `HW+`) based on active player engine.
  - [ ] Active state is triggered when decoder is non-default (`state.hwDecodeMode != "HW"`) or simulating active.
  - [ ] When Pill is ON, non-HW decoder mode illuminates the pill container with clean white text inside.
  - [ ] When Pill is OFF, default indicator is `ACCENT_TINT` (Laser Accent Tint), tinting the decoder text directly.
  - [ ] Single tap executes configured action (`Cycle Decoder`, `Toggle HW / SW`, `Open Decoder Panel`, `Disabled`).
  - [ ] Long press executes configured action (`Open Decoder Panel`, `Reset to HW`, `Disabled`).
  - [ ] Switching decoder synchronizes MPV property `hwdec` (`mediacodec`, `mediacodec-copy`, `no`).
  - [ ] Live preview simulation in Studio Preview and 1:1 corridor stage shows `SW` with active illumination vs `HW` when idle.
- [ ] **Aspect Ratio Action Token Checklist**:
  - [ ] Active state is triggered when aspect ratio mode is non-default (`state.aspectMode != AspectMode.FIT`) or simulating active.
  - [ ] When Pill is ON, non-FIT mode illuminates the pill container with clean white `ic_m3_aspect_ratio` icon inside.
  - [ ] When Pill is OFF, default indicator is `ACCENT_TINT` (Laser Accent Tint), tinting the frame glyph directly.
  - [ ] Single tap executes configured action (`Cycle Aspect Ratio`, `Open Aspect Dialog`, `Open Aspect Side Panel`, `Toggle Fit / Crop`, `Disabled`).
  - [ ] Long press executes configured action (`Open Aspect Dialog`, `Open Aspect Side Panel`, `Reset to Fit`, `Cycle Aspect Ratio`, `Disabled`).
  - [ ] Aspect ratio selection properly invokes `AspectSelectorModalV2` or navigates to `PlaybackMenuPage.ASPECT`.
  - [ ] Live preview simulation in Studio Preview and 1:1 corridor stage correctly renders idle vs active container glow / accent tint.
- [ ] **Loop / Repeat Action Token Checklist**:
  - [ ] Active state is triggered when repeat mode is non-off (`state.loopState != LoopState.OFF`) or simulating active.
  - [ ] Glyph dynamically updates between `ic_m3_loop` (Off / Playlist loop) and `ic_m3_loop_one` (Single Video repeat).
  - [ ] When Pill is ON, active repeat illuminates the pill container with clean white loop glyph inside.
  - [ ] When Pill is OFF, default indicator is `ACCENT_TINT` (Laser Accent Tint), tinting the active loop glyph directly.
  - [ ] Single tap executes configured action (`Cycle Repeat Mode`, `Toggle Repeat One`, `Toggle Repeat All`, `Open Repeat Panel`, `Disabled`).
  - [ ] Long press executes configured action (`Open Repeat Panel`, `Turn Off Repeat`, `Cycle Repeat Mode`, `Toggle Repeat One`, `Disabled`).
  - [ ] Repeat mode properly synchronizes MPV property `loop-file` (`inf` for Single, `no` for Playlist/Off).
  - [ ] Live preview simulation in Studio Preview and 1:1 corridor stage correctly renders idle `ic_m3_loop` vs active illuminated `ic_m3_loop_one`.
- [ ] **Audio Track Action Token Checklist**:
  - [ ] Active state is triggered when video contains multiple audio tracks (`state.getAudioTracks().size > 1`) or simulating active.
  - [ ] When Pill is ON, multi-audio presence illuminates the pill container with clean white `ic_m3_audio_track` glyph inside.
  - [ ] When Pill is OFF, default indicator is `ACCENT_TINT` (Laser Accent Tint), tinting the note glyph directly.
  - [ ] Single tap executes configured action (`Open Audio Tracks Panel`, `Cycle Next Track`, `Open Audio Equalizer`, `Disabled`).
  - [ ] Long press executes configured action (`Cycle Next Track`, `Open Audio Tracks Panel`, `Open Audio Equalizer`, `Disabled`).
  - [ ] Audio stream switching properly invokes `cycle aid` command or opens `PlaybackMenuPage.AUDIO_TRACKS`.
  - [ ] Live preview simulation in Studio Preview and 1:1 corridor stage correctly renders idle vs active container glow / accent tint.
- [ ] **Bookmark Action Token Checklist**:
  - [ ] Active state is triggered when video has saved bookmarks (`state.bookmarks.isNotEmpty()`) or simulating active.
  - [ ] When Pill is ON, bookmark presence illuminates the pill container with clean white outline `ic_m3_bookmark` glyph inside.
  - [ ] When Pill is OFF, default indicator is `MORPH_FILL` (Geometric Morph), swapping outline `ic_m3_bookmark` to solid filled `ic_m3_bookmark_filled`.
  - [ ] Single tap executes configured action (`Add Bookmark`, `Open Bookmarks List`, `Open Bookmarks Panel`, `Disabled`).
  - [ ] Long press executes configured action (`Open Bookmarks List`, `Add Bookmark`, `Open Bookmarks Panel`, `Disabled`).
  - [ ] Bookmark triggers correctly open `add_bookmark` panel tab or `bookmarks` drawer list.
  - [ ] Live preview simulation in Studio Preview and 1:1 corridor stage correctly renders idle outline vs active filled / container glow.
- [ ] **Background Play Action Token Checklist**:
  - [ ] Active state is triggered when background play is enabled (state.backgroundPlay) or simulating active.
  - [ ] When Pill is ON, background play status illuminates the pill container with clean white ic_m3_background_play glyph inside.
  - [ ] When Pill is OFF (floating bare), idle state displays slashed headphones (ic_m3_headset_off) and active state displays clean headphones (ic_m3_background_play).
  - [ ] Single tap executes configured action (Toggle Background Play, Open Audio & Subtitles Menu, Disabled).
  - [ ] Long press executes configured action (Open Audio & Subtitles Menu, Toggle Background Play, Disabled).
  - [ ] Live preview simulation in Studio Preview and 1:1 corridor stage correctly renders idle slashed vs active clean / container glow.
- [ ] **Picture-in-Picture (PiP) Action Token Checklist**:
  - [ ] Sizing and compound scaling adjust seamlessly in StudioActionTokenBottomSheet.
  - [ ] Container style toggles cleanly between Frosted Disc (hasPill = true) and Bare Frameless (hasPill = false).
  - [ ] Single tap executes configured action (Enter Picture-in-Picture, Open Background & PiP Settings, Disabled).
  - [ ] Long press executes configured action (Open Background & PiP Settings, Enter Picture-in-Picture, Disabled).
  - [ ] Invoking PiP triggers PipHelper.enterPip with current aspect ratio and play state.
  - [ ] Live preview simulation in Studio Preview and 1:1 corridor stage correctly renders ic_m3_pip with pill / bare styling.
- [ ] **Audio & Video Equalizer Action Token Checklist**:
  - [ ] Active state is triggered when preset != "Flat" or simulating active.
  - [ ] When Pill is ON, custom EQ or non-Flat preset illuminates the pill container with clean white `ic_m3_equalizer` glyph inside.
  - [ ] When Pill is OFF, default indicator is `ACCENT_TINT` (Laser Accent Tint), tinting the triple-slider glyph directly.
  - [ ] Single tap executes configured action (`Cycle Next Preset`, `Open Equalizer Panel`, `Reset to Flat`, `Disabled`).
  - [ ] Long press executes configured action (`Open Equalizer Panel`, `Reset to Flat`, `Cycle Next Preset`, `Disabled`).
  - [ ] Live preview simulation in Studio Preview and 1:1 corridor stage correctly renders idle vs active container glow / accent tint.
- [ ] **Screenshot (Frame Capture) Action Token Checklist**:
  - [ ] Sizing and compound scaling adjust seamlessly in StudioActionTokenBottomSheet.
  - [ ] Container style toggles cleanly between Frosted Disc (hasPill = true) and Bare Frameless (hasPill = false).
  - [ ] Stateless action trigger: Active State Indicator section is cleanly omitted to prevent indicator clutter.
  - [ ] Single tap executes configured action (`Capture Frame`, `Capture Clean Video Frame`, `Disabled`).
  - [ ] Long press executes configured action (`Capture Clean Video Frame`, `Capture Frame`, `Open Side Panel`, `Disabled`).
  - [ ] Invoking capture executes native MPV screenshot command with toast feedback.
  - [ ] Live preview simulation in Studio Preview and 1:1 corridor stage correctly renders `ic_m3_screenshot` with pill / bare styling.
- [ ] **Chapters Action Token (`chapters`) Checklist**:
  - [ ] Persistent action token: remains permanently visible on player controls, never auto-hiding.
  - [ ] Sizing and compound scaling adjust seamlessly in StudioActionTokenBottomSheet.
  - [ ] Container style toggles cleanly between Frosted Disc (hasPill = true) and Bare Frameless (hasPill = false).
  - [ ] Active state is triggered when video has embedded chapters (`state.chapters.isNotEmpty()`) or simulating active.
  - [ ] Single tap executes configured action (`Toggle Chapters Panel`, `Next Chapter`, `Open Bookmarks Tab`, `Disabled`).
  - [ ] Long press executes configured action (`Next Chapter`, `Previous Chapter`, `Toggle Chapters Panel`, `Disabled`).
  - [ ] Seeking chapters invokes `seekToTimestamp(..., exact = true)` with chapter title HUD feedback.
  - [ ] Live preview simulation in Studio Preview and 1:1 corridor stage correctly renders `ic_m3_chapters` with pill / bare styling.
- [ ] **Chapter Pill Compound Capsule (`chapter_pill`) Checklist**:
  - [ ] Auto-hiding contextual widget: completely collapses (0dp) in player runtime when video has no chapters/bookmarks.
  - [ ] Dynamic chapter title text renders smoothly alongside chapter vector icon inside rounded capsule.
  - [ ] Compound scaling: font size (`effectiveDp * 0.52f`), icon size (`effectiveDp * 0.65f`), and padding scale in unison via size slider/steppers.
  - [ ] Container style toggles cleanly between Frosted Disc (hasPill = true) and Bare Frameless (hasPill = false).
  - [ ] Single tap executes configured action (`Toggle Chapters Panel`, `Next Chapter`, `Open Bookmarks Tab`, `Disabled`).
  - [ ] Long press executes configured action (`Next Chapter`, `Previous Chapter`, `Toggle Chapters Panel`, `Disabled`).
  - [ ] Live preview simulation in Studio Preview and 1:1 corridor stage displays simulated `Chapter 1: Intro` with proportional scaling.
- [ ] **Screen Orientation Action Token (`rotate`) Checklist**:
  - [ ] Dedicated vector `ic_m3_rotate` (phone frame inside curved rotation arrows) rendered cleanly across catalog, preview, and player runtime.
  - [ ] Sizing and scaling adjust seamlessly across S, M, L, XL tiers via StudioActionTokenBottomSheet.
  - [ ] Container style toggles cleanly between Frosted Disc (hasPill = true) and Bare Frameless (hasPill = false).
  - [ ] Stateless trigger: active indicator styling section omitted from bottom sheet.
  - [ ] Single tap executes configured action (`Toggle Screen Orientation`, `Open Video Rotation Menu`, `Disabled`).
  - [ ] Long press executes configured action (`Open Video Rotation Menu`, `Toggle Screen Orientation`, `Disabled`).
- [ ] **Video Rotation & Flip Action Token (`video_rotation_flip`) Checklist**:
  - [ ] Distinctive vector `ic_screen_rotation_alt` (dual circular curved arrows) rendered cleanly across catalog, preview, and player runtime to eliminate confusion with screen orientation.
  - [ ] Sizing and scaling adjust seamlessly across S, M, L, XL tiers via StudioActionTokenBottomSheet.
  - [ ] Container style toggles cleanly between Frosted Disc (hasPill = true) and Bare Frameless (hasPill = false).
  - [ ] Fully stateful action: active when video stream is rotated (`state.videoRotate != 0`), flipped horizontally (`state.isFlippedHorizontally`), or simulating active.
  - [ ] Decoupled pill rule strictly enforced:
    - [ ] Pill ON: Active state lights up container glow exclusively (`alpha = 0.32f` and border `0.65f`), inner glyph stays base neutral.
    - [ ] Pill OFF (Floating): Floating active indicators apply (`ACCENT_TINT`, `CORNER_DOT`, `BASE_DASH`, `HALO_RING`, `INVERT`). Defaults to `ACCENT_TINT` (amber/accent).
  - [ ] Single tap executes configured action (`Cycle 90° Video Rotation`, `Toggle Horizontal Mirror`, `Open Video Rotation Menu`, `Reset Rotation & Flip`, `Disabled`).
  - [ ] Long press executes configured action (`Open Video Rotation Menu`, `Reset Rotation & Flip`, `Toggle Horizontal Mirror`, `Cycle 90° Video Rotation`, `Disabled`).
  - [ ] Live preview simulation in Studio Preview and 1:1 corridor stage mirrors active state cleanly.
- [ ] **3-Dots Overflow Menu Action Token (`overflow_menu`) Checklist**:
  - [ ] Authentic vector `ic_m3_overflow` (three vertical dots `⋮`) rendered cleanly across catalog, preview, and player runtime.
  - [ ] Sizing and scaling adjust seamlessly across S, M, L, XL tiers via StudioActionTokenBottomSheet.
  - [ ] Container style toggles cleanly between Frosted Disc (hasPill = true) and Bare Frameless (hasPill = false).
  - [ ] Stateless trigger: active indicator styling section omitted from bottom sheet.
  - [ ] Single tap executes configured action (`Toggle Side Panel`, `Open Interface Settings`, `Open Tools & More`, `Disabled`).
  - [ ] Long press executes configured action (`Open Interface Settings`, `Toggle Side Panel`, `Open Tools & More`, `Disabled`).
  - [ ] Toggling side panel cleanly resets `state.panelOpen = false` and opens 3-dot side drawer without layout collision.
- [ ] **Back Navigation Action Token (`back`) Checklist**:
  - [ ] Authentic vector `ic_m3_back` rendered cleanly across catalog, preview, and player runtime.
  - [ ] Sizing and scaling adjust seamlessly across S, M, L, XL tiers via StudioActionTokenBottomSheet.
  - [ ] Container style toggles cleanly between Frosted Disc (hasPill = true) and Bare Frameless (hasPill = false).
  - [ ] Stateless trigger: active indicator styling section omitted from bottom sheet.
  - [ ] Single tap executes configured action (`Exit Player`, `Disabled`).
  - [ ] Long press executes configured action (`Exit Player`, `Disabled`).
- [ ] **Media Information Action Token (`media_info`) Checklist**:
  - [ ] Authentic vector `ic_m3_media_info` rendered cleanly across catalog, preview, and player runtime.
  - [ ] Sizing and scaling adjust seamlessly across S, M, L, XL tiers via StudioActionTokenBottomSheet.
  - [ ] Container style toggles cleanly between Frosted Disc (hasPill = true) and Bare Frameless (hasPill = false).
  - [ ] Stateless trigger: active indicator styling section omitted from bottom sheet.
  - [ ] Single tap executes configured action (`Open Media Info`, `Disabled`).
  - [ ] Long press executes configured action (`Open Media Info`, `Disabled`).
- [ ] **Share Video Action Token (`share`) Checklist**:
  - [ ] Authentic vector `ic_m3_share` rendered cleanly across catalog, preview, and player runtime.
  - [ ] Sizing and scaling adjust seamlessly across S, M, L, XL tiers via StudioActionTokenBottomSheet.
  - [ ] Container style toggles cleanly between Frosted Disc (hasPill = true) and Bare Frameless (hasPill = false).
  - [ ] Stateless trigger: active indicator styling section omitted from bottom sheet.
  - [ ] Single tap executes configured action (`Share Video File`, `Copy Video Path`, `Disabled`).
  - [ ] Long press executes configured action (`Copy Video Path`, `Share Video File`, `Disabled`).
  - [ ] Copying video path safely copies content to system clipboard with toast confirmation (`Path copied to clipboard`).
- [ ] **Inactive Icon Style Selector (`inactiveIconVariant`) Checklist**:
  - [ ] Dedicated segmented pill (`[ Clean Neutral | ⊘ Slashed Off ]`) renders in StudioActionTokenBottomSheet Appearance tab for supported toggle tokens (`background_play`, `mute`).
  - [ ] Tapping segments updates `currentToken.inactiveIconVariant` with smooth tactile haptic feedback.
  - [ ] Reset to defaults in overflow menu restores `inactiveIconVariant` to `StudioInactiveIconVariant.CLEAN`.
  - [ ] `background_play`:
    - [ ] Clean Neutral: renders standard `ic_m3_background_play` when idle.
    - [ ] ⊘ Slashed Off: renders slashed `ic_m3_headset_off` when idle.
    - [ ] Active state always renders clean `ic_m3_background_play` with pill glow or floating active indicator.
  - [ ] `mute`:
    - [ ] Clean Neutral: renders sound waves `ic_m3_volume_up` when unmuted / idle.
    - [ ] ⊘ Slashed Off: renders slashed speaker `ic_m3_mute` when idle.
    - [ ] Active (muted) state always renders slashed speaker `ic_m3_mute`.
  - [ ] `subtitles`:
    - [ ] Clean Neutral: renders standard `ic_m3_subtitles_outline` when subtitles are off / idle.
    - [ ] ⊘ Slashed Off: renders Material Design 3 `ic_m3_subtitles_off` when subtitles are off / idle.
    - [ ] Active state renders clean `ic_m3_subtitles` (or outline with pill glow) when enabled.
  - [ ] 1:1 physical parity: corridor preview and player runtime accurately reflect selected variant on frame 1.
- [ ] **Dropdown Chevron Container Token (`dropdown_chevron`) Checklist**:
  - [ ] Authentic vector `ic_m3_dropdown_chevron` rendered across catalog, preview, and player runtime.
  - [ ] Sizing and scaling adjust seamlessly across S, M, L, XL tiers via `StudioActionTokenBottomSheet`.
  - [ ] Container style toggles cleanly between Frosted Disc (`hasPill = true`) and Bare Frameless (`hasPill = false`).
  - [ ] 3-tab layout in `StudioActionTokenBottomSheet`: `[ 🎨 Appearance | 📦 Inner Tools | ⚡ Gestures ]`.
  - [ ] Tab 1 (Appearance):
    - [ ] Dropdown shelf vertical offset slider (`dropdownYOffsetDp`) adjusts 0dp..48dp in 2dp steps.
    - [ ] Live active simulation flips chevron 180° in corridor preview.
  - [ ] Tab 2 (Inner Tools):
    - [ ] Displays live count of active tools in dropdown (e.g. `13 Tools Visible in Dropdown`).
    - [ ] Full interactive checklist of 19 tools from `StudioNestedToolsCatalog.ALL_AVAILABLE_TOOLS`.
    - [ ] Tapping any tool toggles inclusion (`✓ Visible` vs `+ Hidden`) and persists to `nestedTokenIds`.
    - [ ] Safeguarded so at least 1 tool remains active (cannot empty dropdown).
    - [ ] `↺ Defaults` button restores factory default 13 NewPipe-style tools.
  - [ ] Tab 3 (Gestures):
    - [ ] Single tap executes configured action (`Toggle Quick Panel`, `Open Quick Panel`, `Open Side Panel Tools`, `Disabled`).
    - [ ] Long press executes configured action (`Open Side Panel Tools`, `Toggle Quick Panel`, `Open Interface Settings`, `Disabled`).
  - [ ] Player runtime parity:
    - [ ] `StudioQuickActionsSteppedRow` dynamically iterates over `nestedTokenIds` with zero layout bugs or duplicate icons.
    - [ ] Chevron smoothly rotates 180° when panel is open.
- [ ] **Quick Actions Bubble Container Token (`quick_actions`) Checklist**:
  - [ ] Authentic expandable capsule rendered across catalog, corridor preview, and live player runtime.
  - [ ] Sizing and scaling adjust seamlessly across S, M, L, XL tiers via `StudioActionTokenBottomSheet`.
  - [ ] Container style toggles cleanly between Frosted Disc (`hasPill = true`) and Bare Frameless (`hasPill = false`).
  - [ ] 3-tab layout in `StudioActionTokenBottomSheet`: `[ 🎨 Appearance | 📦 Inner Tools | ⚡ Gestures ]`.
  - [ ] Tab 1 (Appearance):
    - [ ] Lead collapsed tool selector (`leadTokenId`) allows choosing any catalog tool to display on the capsule face (defaults to "rotate").
    - [ ] Live active simulation preview illustrates expanded/active state with accent border/glow and rotated chevron.
  - [ ] Tab 2 (Inner Tools):
    - [ ] Displays live count of active tools in bubble (e.g. `9 Tools Visible in Bubble`).
    - [ ] Full interactive checklist of 19 tools from `StudioNestedToolsCatalog.ALL_AVAILABLE_TOOLS`.
    - [ ] Tapping any tool toggles inclusion (`✓ Visible` vs `+ Hidden`) and persists to `nestedTokenIds`.
    - [ ] Safeguarded so at least 1 tool remains active.
    - [ ] `↺ Defaults` button restores factory default 9 inline bubble tools.
  - [ ] Tab 3 (Gestures):
    - [ ] Single tap executes configured action (`Toggle Expand / Collapse`, `Open Side Panel Tools`, `Open Interface Settings`, `Disabled`).
    - [ ] Long press executes configured action (`Open Side Panel Tools`, `Toggle Expand / Collapse`, `Open Interface Settings`, `Disabled`).
  - [ ] Player runtime parity:
    - [ ] `StudioQuickActionsInlineCapsule` dynamically iterates over `nestedTokenIds` with zero layout bugs or crashes.
    - [ ] Collapsed state shows selected `leadTokenId` + direction-aware chevron (`arrowItem`).
    - [ ] Expanded state smoothly slides open with space-aware alignment (left-to-right or right-to-left based on screen xPercent).
    - [ ] Auto-collapses when player controls time out.
    - [ ] Nested tools inherit container pill/frameless style and dynamically illuminate on active state.
- [ ] **Transport Controls Family (`play_pause`, `prev`, `next`, `seek_back_10`, `seek_fwd_10`, `shuffle`) Checklist**:
  - [ ] Seamless bottom sheet invocation: tapping any transport token in Section Cards summons `StudioActionTokenBottomSheet` anchored at the bottom without obscuring the upper preview canvas.
  - [ ] Sizing and pill containers remain pure without intrusive zone-aware overrides.
  - [ ] `play_pause`:
    - [ ] `SpringPlayPauseButton` tactile feedback preserved: 0.90f spring compression on touch, 140ms crossfade between Play and Pause.
    - [ ] Dynamic gesture routing: Single tap (`Toggle Play/Pause`, `Play Only`, `Pause Only`, `Disabled`) and Long press (`Rewind to 0:00`, `Open Speed`, `Toggle Loop`, `Open Interface`, `Disabled`).
    - [ ] Active simulation toggle in bottom sheet flips icon between Play and Pause in real time.
  - [ ] `prev`:
    - [ ] Dynamic gesture routing: Single tap (`Previous Track`, `Seek to 0:00`, `Seek -10s`, `Seek -30s`, `Disabled`) and Long press (`Seek to 0:00`, `Open Chapters`, `Previous Video`, `Disabled`).
  - [ ] `next`:
    - [ ] Dynamic gesture routing: Single tap (`Next Track`, `Seek +10s`, `Seek +30s`, `Next Chapter`, `Disabled`) and Long press (`Next Video`, `Open Chapters`, `Disabled`).
  - [ ] `seek_back_10`:
    - [ ] Dynamic gesture routing: Single tap (`Seek -10s`, `Seek -5s`, `Seek -15s`, `Seek -30s`, `Disabled`) and Long press (`Continuous Rewind`, `Jump to 0:00`, `Open Chapters`, `Disabled`).
  - [ ] `seek_fwd_10`:
    - [ ] Dynamic gesture routing: Single tap (`Seek +10s`, `Seek +5s`, `Seek +15s`, `Seek +30s`, `Disabled`) and Long press (`Continuous Forward`, `Jump to End`, `Open Chapters`, `Disabled`).
  - [ ] `shuffle`:
    - [ ] Dynamic gesture routing: Single tap (`Toggle Shuffle`, `Open Playback Menu`, `Disabled`) and Long press (`Open Playback Menu`, `Toggle Shuffle`, `Open Interface`, `Disabled`).
    - [ ] Stateful active indicator support: pill glows or bare floating glyph illuminates when shuffle is ON or simulated active.
- [ ] **Specialty Action Tokens (`super_button`, `floating_pin`, `interface_layout`) Checklist**:
  - [ ] Seamless bottom sheet invocation: tapping any of the 3 tokens in Section Cards opens `StudioActionTokenBottomSheet` anchored at the bottom with 1:1 live preview unobstructed.
  - [ ] `super_button`:
    - [ ] Dynamic gesture routing: Single tap (`Cycle Aspect Ratio`, `Cycle Playback Speed`, `Toggle Video Flip`, `Open Aspect Dialog`, `Disabled`) and Long press (`Reset Aspect to Fit`, `Open Aspect Dialog`, `Open Speed Panel`, `Switch Screen Orientation`, `Disabled`).
    - [ ] Physical drag gestures (horizontal speed scrub, vertical orientation pull) preserved without collision.
    - [x] Live preview corridor reticle icon tints with simulated active color indicator.
    - [x] Restored hand-drawn Compose Canvas `SuperButtonReticleIcon` from Build 184 as factory default, with selectable Phosphor reticle variants (`crosshair`, `target`, `cardinal`) and responsive 5-tier stroke weights (`thin`, `light`, `regular`, `bold`, `fill`).
  - [ ] `floating_pin`:
    - [ ] Dynamic gesture routing: Single tap (`Toggle Quick Bubbles`, `Always Open Shelf`, `Open Tools Menu`, `Disabled`) and Long press (`Open Interface Settings`, `Open Tools Menu`, `Toggle Quick Bubbles`, `Disabled`).
    - [ ] Stateful active indicator support: illuminates when bubble cluster is expanded or simulated active in bottom sheet.
  - [ ] `interface_layout`:
    - [ ] Dynamic gesture routing: Single tap (`Open Interface Settings`, `Open Playback Menu`, `Open Tools Menu`, `Disabled`) and Long press (`Open Playback Menu`, `Open Tools Menu`, `Open Interface Settings`, `Disabled`).
    - [ ] Clean M3 interface layout vector icon correctly tints with token styling.

- [ ] **Seekbar, Video Title & Timestamps (`seek_bar`, `video_title`, `time_elapsed`, `time_duration`, `time_combined`) Checklist**:
  - [ ] `seek_bar`:
    - [ ] Anchored bottom sheet invocation: tapping `seek_bar` in Section Cards summons `StudioSeekbarBottomSheet` from the bottom without obscuring upper preview.
    - [ ] All existing seekbar styling controls (7 Styles: YouTube, mpv-android, Flow, MX, MPV, Minimal, Gradient; thickness 1dp-8dp slider & chips; color selector) preserved and fully functional.
    - [ ] Configuration changes live-update both the corridor preview and player runtime.
  - [ ] `video_title`:
    - [ ] Anchored bottom sheet invocation: opens `StudioTextTokenBottomSheet` with 1:1 live preview unobstructed.
    - [ ] Font size fluid slider: 10sp to 40sp (lifted previous 22sp cap) with quick jump chips (`12sp`, `14sp`, `16sp`, `18sp`, `22sp`, `26sp`, `32sp`, `36sp`).
    - [ ] Font weight tiers: `Light`, `Regular`, `Medium`, `Bold`.
    - [ ] Font family: `Sans` (Default) vs `Monospace` (Coding / Terminal aesthetic).
    - [ ] Text color choices: `White`, `Accent` (Theme color), `Amber`, `Muted Slate`, `Cyan`.
    - [ ] Max lines / Truncation: 1 Line (ellipsis truncation) vs 2 Lines.
    - [ ] Pill container ON/OFF switch with preview.
    - [ ] Single tap gesture routing (`Open Media Info`, `Copy Video Title`, `Copy Video Path`, `Disabled`).
    - [ ] Long press gesture routing (`Copy Video Title`, `Copy Video Path`, `Open Media Info`, `Disabled`).
  - [ ] `time_elapsed` & `time_duration`:
    - [ ] Anchored bottom sheet invocation: opens `StudioTextTokenBottomSheet`.
    - [ ] Font size scale (`S`, `M`, `L`, `XL`), weight (`Light`, `Medium`, `Bold`), and monospace tabular toggle.
    - [ ] Text color selector (`White`, `Accent`, `Amber`, `Muted Slate`, `Cyan`).
    - [ ] Pill container ON/OFF switch.
    - [ ] `time_elapsed` gestures: Single tap (`Seek to 0:00`, `Seek Back 10s`, `Disabled`), Long press (`Seek to 0:00`, `Open Chapters`, `Disabled`).
    - [ ] `time_duration` gestures: Single tap (`Toggle Remaining Time`, `Jump Close to End`, `Disabled`), Long press (`Open Sleep Timer`, `Open Chapters`, `Disabled`).
  - [ ] `time_combined` (`00:00 / 12:34`):
    - [ ] Interactive countdown toggle: tapping flips between elapsed/total (`01:23 / 10:00`) and elapsed/remaining (`01:23 / -08:37`) in player runtime and preview.
    - [ ] Single tap gesture routing (`Toggle Remaining Time`, `Open Sleep Timer`, `Disabled`).
    - [ ] Long press gesture routing (`Open Sleep Timer`, `Toggle Remaining Time`, `Disabled`).
    - [ ] Font size scale (`S`, `M`, `L`, `XL`), weight (`Light`, `Medium`, `Bold`), monospace font toggle, and text color selector.

- [ ] **Action Tokens Hero Sizing & SpringPlayPauseButton Touch Ripple Checklist (dev169+)**:
  - [ ] `StudioActionTokenBottomSheet`:
    - [ ] Icon Size fluid slider range spans `12dp` to `60dp` with precision 1dp steps.
    - [ ] 5 preset sizing chips: `S (18dp)`, `M (24dp)`, `L (32dp)`, `XL (42dp)`, and `Hero (54dp)`.
    - [ ] Standard chips (`S`, `M`, `L`, `XL`) clear custom override (`sizeDp = null`), allowing Center Stage hero slots to dynamically expand to their full proportional hero dimensions (`effectiveIconSizeDp(isHero = true)`).
    - [ ] `Hero (54dp)` chip forces 54dp on any slot when chosen.
  - [ ] `SpringPlayPauseButton`:
    - [ ] Circular Material touch ripple (`LocalIndication.current`) triggers on tap across all 4 play/pause sites.
    - [ ] When Pill container is toggled OFF (`useCircleContainer = false`), full circular touch hitbox (`size(circleSize)`), boundary clipping (`clip(CircleShape)`), and physical spring scale compression (`0.90f` -> `1.04f` -> `1.0f`) remain fully active without collapsing to tiny raw vector bounds.

- [ ] **Alternative Icon System (`iconVariant`) Checklist**:
  - [ ] Canonical Factory Default Preservation: Tokens with `iconVariant == null` or `"default"` strictly render their canonical Material 3 icon with zero regression on starter layouts or existing saved presets.
  - [ ] 100% Internal Project Kitty: Uses only native vectors from `core-ui` (`ic_m3_*`, `morphe_*`, `ic_ms_*`, `ic_*`) with zero external icon packages.
  - [ ] Appearance Tab Glyph Selector: Appears in `StudioActionTokenBottomSheet` exclusively when a token has >1 variant in `StudioIconVariants`.
  - [ ] Dynamic Live Preview Sync: Tapping an alternative tile immediately updates the 1:1 Corridor Preview in the bottom sheet and the 16:9 upper canvas.
  - [ ] Full Control Orthogonality: Size slider (12dp..60dp), preset chips (S/M/L/XL/Hero), Pill ON/OFF toggle, active indicators, and gesture actions operate 100% identically across all alternative glyphs.
  - [ ] Live Playback Parity: `CustomStudioActionDispatcher.kt` cleanly resolves and renders the selected `iconVariant` in live video playback.

- [ ] **Ergonomic 3-Tier Layout & Defensive Text Boxing Checklist (Token Windows Clean Up)**:
  - [ ] **Standardized 3-Tier Architecture**:
    - [ ] Sticky Header: Drag handle, Title with token's authentic vector badge, overflow `[ ⋮ ]`, and close `[ ✕ ]` permanently pinned at top across all bottom sheets (`StudioActionTokenBottomSheet`, `StudioTextTokenBottomSheet`, `StudioSeekbarBottomSheet`, `StudioSeparatorBottomSheet`, `StudioSpacerBottomSheet`, `StudioStopperBottomSheet`, and `StudioCatalogModals`).
    - [ ] Bounded Scrollable Body: Content resides in dedicated `weight(1f, fill = false).verticalScroll(rememberScrollState())` viewport with `heightIn(max = screenHeightDp * 0.90f)`.
    - [ ] Sticky Footer Action Bar: Persistent bottom bar with `[ ✕ Cancel ]` (reverts live preview to initial token state) and `[ ✓ Save ]` (commits changes) pinned above `navigationBarsPadding()`, never hidden below the fold.
  - [ ] **Missing Scroll Resolution**:
    - [ ] `StudioSpacerBottomSheet` and `StudioStopperBottomSheet` now have full vertical scrolling capability; controls and sliders never cut off or trap user in landscape or compact viewports.
  - [ ] **Anti-Monster-Card Unsquished Button Rows**:
    - [ ] Size presets (`S`, `M`, `L`, `XL`, `Hero`), font size chips (`12` through `36`), and Stopper presets (`20%`..`80%`) now use fluid `horizontalScroll(rememberScrollState())` with `widthIn(min = 38..60.dp)`, preventing button crushing and letter-wrapping.
  - [ ] **Defensive Text Boxing & "No Wall-of-Text"**:
    - [ ] Single-line ellipsis `maxLines = 1, overflow = TextOverflow.Ellipsis` enforced on all sheet titles, dropdown option cards, and action descriptions.
    - [ ] Pill active illumination paragraph replaced with a compact themed badge capsule (`[ Illumination Active ]`).
  - [ ] **Unicode Emoji Elimination in Native Controls**:
    - [ ] Removed all emojis (`🎨`, `⚡`, `👆`, `✨`, `⚪`, `⊘`, `🔒`, `🔓`, `⚙`, etc.) from tabs, headers, reset buttons, and tool catalogs, replacing with authentic vector icons from `StudioIconVariants` and semantic tokens.

---

- [x] **Unified Optical Sizing, Dynamic Clearance & Continuous Typography Checklist**:
  - [x] **Optical Mass Balancer (`StudioIconVariants.kt`)**: Dense enclosed boxes (`subtitles`, `pip`, `screenshot`, `aspect_ratio`, `lock`) scaled by `0.90x`; open skeletal wireframes (`cast`, `share`, `back`, `equalizer`, `audio_track`) scaled by `1.08x` across both preview and playback.
  - [x] **Continuous Typography Continuum (`CustomStudioActionDispatcher.kt`)**: `"HW"`, `"SW"`, `"speed"`, and custom glyphs derive font size continuously via `(specs.iconSize * 0.52f).coerceIn(8f, 26f).sp`, replacing rigid 11sp locks.
  - [x] **Adaptive Inter-Token Clearance Engine (`CustomStudioChrome.kt` & `StudioPreviewViews.kt`)**:
    - Replaced flawed 2dp hack with dynamic breathing room formula: `baseGap = 8dp + (maxD - 22dp) * 0.15f` for pills, `4dp + (maxD - 22dp) * 0.18f` for frameless icons.
    - Hero icons (54dp-60dp) automatically receive 14dp-18dp breathing clearance so they never choke adjacent buttons.
    - Enforced inviolable safety floors under row/column deficit: Pills never collide (min 4.0dp visible border gap); frameless buttons never overlap (min 1.0dp container gap).
  - [x] **1:1 Canvas Preview to Video Playback Parity**: Identical horizontal row and vertical column calculations in `StudioPreviewViews.kt` and `CustomStudioChrome.kt`.
  - [x] **Card-to-Sheet Synchronization (`StudioSectionCards.kt`)**:
    - Card thumbnail scales in real-time using `effectiveIconSizeDp(false)` and `opticalScale`.
    - Card size button cycles canonical milestones `S (18)` -> `M (22)` -> `L (28)` -> `XL (36)` -> `Hero (54)` and displays live `HR` / dp values.
  - [x] **Continuous Font Slider for Timestamps (`StudioTextTokenBottomSheet.kt`)**: Added fluid font slider `10sp..28sp` and quick chips (`10`, `11`, `12`, `14`, `16`, `18`, `22`, `26`).
  - [x] **Aligned Action Token Presets (`StudioActionTokenBottomSheet.kt`)**: Aligned milestone chip labels and target dps `S (18)`, `M (22)`, `L (28)`, `XL (36)`, `Hero (54)`.
  - [x] **2-Tier Master Icon System & YouTube Cinema Sharp Suite**:
    - [x] **Tier 1 (Master Icon Style Selector)**: Added 3-dot overflow menu option `"Master Icon Style..."` in `StudioTopBar.kt` opening `StudioMasterIconStyleModal.kt` with live interactive visual preview cards: `[ ✦ YouTube Cinema (Sharp) ]` and `[ ◯ Material 3 (Rounded) ]`. Persists into `StudioLayoutConfig.iconSet`.
    - [x] **Tier 2 (Per-Token Precision Overrides)**: In `StudioActionTokenBottomSheet.kt`, all tokens offer `Auto (Def)` (faithfully tracks master icon style), `YouTube Sharp`, `M3 Round`, and specialized alternatives.
    - [x] **Zero Icons Left Behind (32 Sharp Vector Drawables)**: Created complete Android XML vector drawables in `res/drawable/ic_sharp_*` covering all 25 player action tokens and ancillary controls.
    - [x] **100% Studio Preview & Video Playback Parity**:
      - `StudioPreviewViews.kt`: Dynamically resolves sharp vectors across all action tokens and multi-state toggles (`subtitles`, `mute`, `cast`, `lock`, `loop`, `bookmark`, `background_play`).
      - `CustomStudioActionDispatcher.kt`: Full runtime video player dispatch parity with active/inactive states and indicator styles.
      - Clean compilation verified via `:core-ui:compileDebugKotlin` and `:feature-player:compileDebugKotlin`.

---

## Dev177 Feature Regression Checklist — Universal Master Icon Umbrella Integration
- [x] **Zero Hardcoded Drawables Across Entire Application Graph**:
  - [x] **StudioSectionCards.kt**: Replaced 32-line static `when (token.canonicalId)` table with dynamic `StudioIconVariants.resolveDrawable(token, iconSet)` and `resolvePlayPauseDrawables`. Horizontal layout cards now instantly update when switching Master Icon Style or changing per-token variants.
  - [x] **StudioIconVariants.kt**: Merged `chapter_pill` with `chapters` so `chapter_pill` receives `Sharp List`, `M3 List`, and custom options. Added explicit variants for `dropdown_chevron` and `quick_actions`. Configured `Auto (Def)` option to dynamically display the active master suite vector.
  - [x] **StudioActionTokenBottomSheet.kt**: Connected `iconSet = config.iconSet` to bottom sheet header thumbnail and variant options query. Header badge now updates in real-time when selecting variants.
  - [x] **CustomStudioTokenRenderer.kt**: Replaced hardcoded `ic_m3_chapters` and `ic_m3_bookmark` in `StudioChapterPill` with `StudioIconVariants.resolveDrawable(token, config.iconSet)`.
  - [x] **CustomStudioQuickActions.kt**:
    - [x] Updated all 18 tools in `StudioActionToolItem` to dynamic `StudioIconVariants.resolveDrawable(token, iconSet)`.
    - [x] Integrated sharp multi-state toggles for `lock` (`ic_sharp_lock_open` / `ic_sharp_lock`), `loop` (`ic_sharp_loop_one` / `ic_sharp_loop`), `mute` (`ic_sharp_mute` / `ic_sharp_volume_up`), `cast` (`ic_sharp_cast_connected` / `ic_sharp_cast`), `subtitles` (`ic_sharp_subtitles` / `ic_sharp_subtitles_outline`), and `bookmark` (`ic_sharp_bookmark` / `ic_sharp_bookmark_border`).
    - [x] Chevron arrows in inline capsule resolve dynamically to `ic_sharp_dropdown_chevron` or `ic_m3_dropdown_chevron`.
  - [x] **StudioPreviewViews.kt**:
    - [x] 16:9 preview dropdown shelf tools resolve via `StudioIconVariants.resolveDrawable(StudioToken(toolId), iconSet)`.
    - [x] Quick actions preview lead tool and chevron resolve dynamically.
    - [x] Chapter pill and bookmark preview respect `token.iconVariant` and master suite.
  - [x] **Compilation Verification**: Clean compilation confirmed across `:core-ui:compileDebugKotlin` and `:feature-player:compileDebugKotlin`.

---

## 🚨 UNFULFILLED DIRECTION A "CINEMATIC STUDIO" CHECKLIST (STRICTLY PENDING)
- [x] **16 Terminal Syntax Themes Elimination (Completed dev159)**:
  - [x] `FreedomTheme.kt`: Delete the 16 terminal code-syntax presets (`catppuccin`, `kanagawa`, `solarized`, `gruvbox`, `iceberg`, `cobalt`, `gotham`, `lucario`, `jellybeans`, `deus`, etc.).
  - [x] `MorpheComponents.kt`: Replace 16-item `MorpheThemePaletteDialog` with the 5 Curated Cinema/Studio Themes.
- [ ] **3 Master Studio Tonal Bases Implementation**:
  - [ ] `Deep Studio Slate` (Default): `#0E1217` canvas, `#171C23` cards, `#202630` dialogs.
  - [ ] `Pure Black OLED` (Cinema): `#000000` canvas, `#111316` cards, `#181B20` dialogs.
  - [ ] `Clean Minimalist Light` (Daytime): `#F8F9FA` canvas, `#FFFFFF` cards, `#FFFFFF` dialogs.
- [ ] **Decoupled Accent Color Picker**:
  - [ ] Independent accent selector in `SettingsThemeSection.kt` (Sapphire Blue, Studio Amber, Emerald Mint, Electric Cyan, Minimalist Titanium).
  - [ ] Accent strictly restricted to active switches, seekbar progress/thumb, and active tab/radio indicator.

---

## Dev178 Feature Regression Checklist — Show Navigation Bar Toggle & Edge-to-Edge Player Controls
- [x] **Dynamic Edge Clearance Association (`showNavBarInPlayer`)**:
  - [x] `PlayerWindowInsets.kt`: Added `includeNavBar: Boolean = true` to `rememberLandscapeEdgeClearance`. When `showNavBarInPlayer == false`, landscape navigation bar inset collapses to default margin (`8dp` in Custom Studio Chrome, `12dp` in Classic controls).
  - [x] `CustomStudioChrome.kt`: Passes `includeNavBar = state.showNavBarInPlayer` and gates navigation bar bottom padding on `showNavBarInPlayer`.
  - [x] `LandscapeTopBar.kt`, `LandscapeBottomSection.kt`, `PlayerScreenLandscape.kt`, `CustomLayoutRenderer.kt`: All propagate `includeNavBar = state.showNavBarInPlayer`.
  - [x] Physical camera cutout remains 100% strictly protected regardless of toggle state.
  - [x] When `showNavBarInPlayer == false`, the 72dp obsidian glass shade on the navigation bar edge is omitted to avoid blocking video content.
  - [x] `StudioPreviewViews.kt`: Live preview reflects `config.showNavBarInPlayer` seamlessly.

---

## Dev179 Feature Regression Checklist — Customizable Section Icon Spacing & 1:1 WYSIWYG Spatial Truth
- [x] **Per-Section Icon Distance Presets (`itemSpacingDp`)**:
  - [x] `StudioModels.kt`: Added `itemSpacingDp: Float = 8.0f` to `StudioSection` and `withSectionItemSpacing(zoneId, spacingDp)` to `StudioLayoutConfig`.
  - [x] `StudioSectionCards.kt`: Inline 4-preset segmented selector `[ 4dp | 8dp | 12dp | 16dp ]` with haptic feedback and real-time state mutation.
  - [x] Space budget bar in `StudioActiveSectionCard` dynamically factors `sectionItemSpacing`.
- [x] **1:1 WYSIWYG Spatial Truth (Silent Auto-Shrinking Eliminated)**:
  - [x] `CustomStudioChrome.kt`: Removed `compoundScale` and gap collapsing; tokens render at true 1:1 physical size and gaps use true `itemSpacingDp`.
  - [x] `StudioPreviewViews.kt`: Removed `compoundScale` in preview; preview canvas accurately shows true physical layout and screen boundary overflow without deceptive downscaling.
  - [x] `CustomStudioShelves.kt`: `StudioHeaderSlate` adopts `itemSpacingDp` instead of hardcoded 4dp spacing.
- [x] **Physical Stopper Collision Clamping**:
  - [x] `StudioModels.kt`: Added `calculateCompartmentMinSpanDp(tokens, itemSpacingDp, isVertical)` computing exact physical boundary needed by inner tokens at 1:1 scale.
  - [x] `StudioStopperBottomSheet.kt`: Stoppers physically clamp to `minLimitDp` and `maxLimitDp`. Stopper steppers stop moving upon contact with tokens, preventing stoppers from crushing tokens and preventing tokens from bleeding past stoppers.
- [x] **Compilation Verification**: Clean compilation confirmed across `:core-data`, `:core-ui`, `:feature-player`, and `:app`.

---

## Dev180 Feature Regression Checklist — YouTube Vector Authenticity & Phosphor Multi-Weight Icon Suite
- [x] **YouTube Cinema (Sharp) Authentic Vector Ripping (Step 1)**:
  - [x] Zero hand-redrawn icons: extracted 31 authentic sharp vector drawables directly from official YouTube base APK (`base.apk`) via `tools/extract_youtube_vectors.py`.
  - [x] Replaced all `ic_sharp_*` files with pristine production vectors (Play, Pause, Skip Next/Prev, 10s Rewind/Forward, CC Outline/Fill, Mute/Volume, Repeat, Shuffle, Gear, Cast, Lock, Bookmark, Chevron Down, Share, Rotate, Audio Track, Chapters, Camera, Headset, Waveform, PiP, Scale).
- [x] **Phosphor Multi-Weight Icon Ingestion (Step 2)**:
  - [x] Converted and ingested 255 standardized Android VectorDrawables (`width="24dp"`, `height="24dp"`, `viewportWidth="256"`, `viewportHeight="256"`) from `C:\Users\cinnamon\Music\project test\design\phosphor\assets` via `tools/ingest_phosphor_icons.py`.
  - [x] Standardized 5-tier stroke weights across 51 icon families: `thin`, `light`, `regular`, `bold`, `fill`.
  - [x] Clean compilation verified across `:core-ui:compileDebugKotlin`.
- [x] **Master Icon Style & Phosphor Precision Integration (Step 3 & 4)**:
  - [x] `StudioModels.kt`: Added `StudioIconSet.PHOSPHOR = "phosphor"` constant to core data models.
  - [x] `StudioMasterIconStyleModal.kt`: Added dedicated third personality card for "Phosphor Precision (Multi-Weight)" with live play/pause preview glyphs.
  - [x] `StudioIconVariants.kt`: Built `getPhosphorDrawable` resolving 51 icon families across all 5 stroke weights (`thin`, `light`, `regular`, `bold`, `fill`); updated `getVariants` across all 25 tokens with Phosphor, YouTube Cinema, and M3 Round variants; updated `resolveDrawable` and `resolvePlayPauseDrawables`.
  - [x] `StudioActionTokenBottomSheet.kt`: Exposed the 5-tier stroke weight selector (`thin`, `light`, `regular`, `bold`, `fill`) with haptics and real-time preview updating whenever a Phosphor icon is active.
  - [x] `StudioPreviewViews.kt` & `CustomStudioActionDispatcher.kt`: Full active-state morphing (`MORPH_FILL`), clean/slashed off-state toggle, and chevron resolution for Phosphor icons.
  - [x] Clean compilation verified across `:core-data`, `:core-ui`, and `:feature-player`.

---

## Dev190 Feature Regression Checklist — Portrait Mode (YouTube Style State 2) Overhaul & Static Parity
- [x] **Severed Layout Studio Coupling (Static Portrait Architecture)**:
  - [x] `PlayerScreenPortrait.kt`, `PortraitBottomControls.kt`, and `PortraitTopBar.kt`: All direct reads of `customStudioLayout` severed.
  - [x] Portrait mode does not mutate or shift when Layout Studio presets/tokens are updated; retains dedicated YouTube tokens.
  - [x] Clean frosted circular bubbles in State 1 without layout engine dependencies.
- [x] **16:9 Video Geometry & Elimination of Black Void**:
  - [x] `PlayerScreen.kt`: In State 2 (panelOpen), animated top offset positions video container immediately below status bar (`animatedPortraitVideoTop = statusBarTop`).
  - [x] Video container height animates smoothly to exact 16:9 frame (`maxWidth * 9f / 16f`), matching YouTube watch player geometry (`[0,88][1080,696]`).
  - [x] Eliminates 102px black void and vertical letterbox bars between video surface and bottom panel.
  - [x] Bottom panel height dynamically fills remaining canvas: `maxHeight - (animatedPortraitVideoTop + animatedPortraitVideoHeight)` with 0px gap.
- [x] **Control Collision Elimination in State 2**:
  - [x] Timestamps/chapter pill row and Fullscreen expand button stacked vertically inside a single `Column` cleanly ABOVE the progress bar.
  - [x] Eliminates seekbar slicing across `23:00 / 36:11` text and rotate button.
  - [x] Added authentic `FullscreenExpandIcon` using `ic_m3_fullscreen_expand` (M3 rounded 4-corner expand) replacing rotate button in State 2.
  - [x] When controls time out: razor-thin 2dp accent line permanently visible at bottom edge of 16:9 video frame.
- [x] **State 2 Top Bar Restoration**:
  - [x] `PortraitTopBar` rendered when `controlsVisible` is true in State 2.
  - [x] Top bar renders downward minimize chevron `[ ∨ ]` (`ChevronDownIcon`) in State 2 and back arrow (`BackIcon`) in State 1.
  - [x] CC and ThreeDots (Settings) buttons remain accessible without prematurely dismissing State 2.
- [x] **Unified Continuous Bottom Panel Canvas**:
  - [x] `PortraitBottomPanel.kt`: Disjointed floating cards eliminated. Replaced with single continuous dark surface (`#0F0F0F`).
  - [x] Top drag handle bar (`36dp × 4dp`) with swipe-down-to-close gesture.
  - [x] Video title row with 3-dot popup menu.
  - [x] Panel info row: active chapter name on left, elapsed / total time on right (`formatClockShort`).
  - [x] Mini 3dp accent progress line spanning width.
  - [x] PanelTabs ("Chapters" & "Bookmarks") and scrollable `PanelCardList` with 120×68 thumbnails.
- [x] **Compilation Verification**: Clean build verified across `:core-ui:compileDebugKotlin` and `:feature-player:compileDebugKotlin`.

### In-Pill Icon Active State & Pill Glow Customization
- [x] **Independent Pill Glow & Icon Active Indicator Contract (`StudioModels.kt`, `StudioActiveStateResolver.kt`)**:
  - [x] Added `StudioActiveIndicator.NONE`, `StudioPillGlowOverride` (`"inherit"`, `"on"`, `"off"`), `StudioActiveColorMode` (`"follow_pill"`, `"theme_accent"`, `"ice_blue"`, `"white"`, `"amber"`, `"red"`, `"custom"`), and `StudioActionRegistry.supportsMorphFill` / `defaultActiveIndicatorStyle`.
  - [x] Added `activeGlowEnabled`, `activeColorMode`, `activeColorHex` to `StudioPillSpec` (`PillSpec` round-trip in `FreedomPill.kt`), plus `pillGlowOverride`, `pillActiveColorMode`, `pillActiveColorHex`, and `activeIndicatorColorHex` to `StudioToken`.
  - [x] Recursive backward-compatible migration (`inPillActiveIndicatorMigrated`) in `StudioLayoutConfig.ensureMigrated()` migrates existing Pill-ON stateful tokens to `NONE` + `FOLLOW_PILL` without altering frameless or explicitly styled tokens.
- [x] **Dynamic Theme Accent & Calm Pill Container (`FreedomPill.kt`, `CustomStudioActionDispatcher.kt`, `CustomStudioQuickActions.kt`)**:
  - [x] `"theme_accent"` resolves dynamically against `LocalFreedomColors.current.playerAccent`.
  - [x] `StudioActionDisc` & `FreedomPill` decouple `glowEnabled` from icon active indicators (`None`, `Morph Fill`, `Accent Tint`, `Corner Dot`, `Base Dash`, `Halo Ring`, `Invert`), removing legacy `!hasPill` gates and fixing `subtitles`/`mute` `isGlass` forwarding.
- [x] **Layout Studio Controls & Preview Parity (`CustomPillDesignerDialog.kt`, `StudioActiveStateControls.kt`, `StudioActionTokenBottomSheet.kt`, `StudioIslandBottomSheet.kt`, `StudioDropdownIslandsPicker.kt`, `StudioPreviewViews.kt`)**:
  - [x] Global `ActiveGlowSection` in `CustomPillDesignerDialog` allows toggling glow ON/OFF and changing glow color even on locked presets without duplicating, and fixes compact-height dialog scroll + sibling backdrop scrim.
  - [x] `StudioActiveStateControlsCard` exposes per-token Pill Illumination override, Pill Glow Color override, Icon Style Inside Pill (all 7 styles), and Icon Indicator Color (`Follow Pill` default).
  - [x] Live previews (`StudioPreviewViews`, `StudioLivePreviewHeaderRow`) render via `StudioActiveStateResolver` and `FreedomPill` matching runtime.
- [x] **Verification**: Verified `:core-data:compileDebugKotlin`, `:core-ui:compileDebugKotlin`, `:feature-player:compileDebugKotlin`, and full `:feature-player:testDebugUnitTest` (including `StudioPillActiveStateTest`).



