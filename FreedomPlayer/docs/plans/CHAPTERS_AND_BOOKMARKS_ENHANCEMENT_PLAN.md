# Implementation Plan: Chapters Auto-Jump, Custom Timeline Segments & File Integration

> **STATUS: PROPOSED & ALIGNED**
> Ready for execution upon user confirmation.

---

## 1. Goal Description

Enhance the Chapters and Bookmarks subsystem in FreedomPlayer to address two core deficiencies:
1. **Side Panel Auto-Jump Failure**: When opening the Chapters side panel or switching to the Chapters tab, the list currently starts unmanaged at index 0 (top), ignoring the video playback position. We will implement smooth, lockstep auto-centering of the active playing chapter card in the viewport while keeping the Bookmarks tab anchored cleanly at the top.
2. **User-Created Segments & Custom Chapters**: Enable users to turn unchaptered videos into segmented timelines with custom durations, seekbar dividers, OSD titles, and skip controls. This is powered by a **"Convert Bookmarks to Chapters"** engine (with automatic `00:00` Intro segment insertion and non-destructive bookmark retention) as well as direct **`+ Add Chapter`** creation, full CRUD editing (rename, adjust time, delete), embedded chapter override safeguards, and standard **`.chapters.txt` / `.ffmetadata` sidecar export**.

---

## 2. Locked Design Alignment (Grill-Me Outcomes)

| Design Dimension | Locked Decision | Rationale |
| :--- | :--- | :--- |
| **Active Chapter Positioning** | **Vertically Center** active chapter card on panel open | Preserves bi-directional context (shows preceding chapter + upcoming chapter). |
| **Bookmarks Tab Positioning** | **Top Anchored** (Index 0) | Keeps `+ Add Bookmark` button and initial bookmarks in view; no jump to nearest. |
| **00:00 Segment Boundary** | **Auto-insert "Intro" chapter** at `00:00` | Guarantees unbroken seekbar coverage from the start of the video. |
| **Bookmark Preservation** | **Original Bookmarks Untouched** | Non-destructive: bookmarks remain saved pins, while chapters become timeline segments. |
| **Custom Chapter Controls** | **Card 3-dots Menu + Header Menu** | Card `⋮` (Edit title, Adjust time, Delete); Header `⋮` (Clear all, Restore original, Export). |
| **Embedded Chapter Conflict** | **Confirmation Alert with Restore Option** | Warns user if file already has chapters; provides 1-tap "Restore Original Chapters". |
| **Action Placement** | **Dual Placement** | Empty Chapters view (`"Convert Bookmarks to Chapters"`) AND Bookmarks header action. |
| **Direct Creation** | **Support Both** (`+ Add Chapter` & `Convert Bookmarks`) | Flexibility to add single chapters directly or convert a set of bookmarks in bulk. |
| **File Export** | **Standard Sidecar Export** (`.chapters.txt` / `.ffmetadata`) | Instant portability for desktop VLC, mpv (`--chapters-file`), and external media players. |

---

## 3. Pre-Edit Impact Analysis & Regression Protection

### Callers & Touchpoint Grep
- **`PanelCardList`**:
  - [`LandscapeOverlays.kt`](file:///c:/Users/cinnamon/Documents/media%20player%20project/FreedomPlayer/feature-player/src/main/java/com/freedom/player/feature/player/LandscapeOverlays.kt#L305)
  - [`PortraitBottomPanel.kt`](file:///c:/Users/cinnamon/Documents/media%20player%20project/FreedomPlayer/feature-player/src/main/java/com/freedom/player/feature/player/PortraitBottomPanel.kt#L103)
  - [`PlayerMenuToolsPages.kt`](file:///c:/Users/cinnamon/Documents/media%20player%20project/FreedomPlayer/feature-player/src/main/java/com/freedom/player/feature/player/PlayerMenuToolsPages.kt#L480)
- **`playerState.chapters`**:
  - Read by [`SeekbarTrackModel.kt`](file:///c:/Users/cinnamon/Documents/media%20player%20project/FreedomPlayer/core-ui/src/main/java/com/freedom/player/core/ui/components/SeekbarTrackModel.kt#L109-L134) (draws segmented gaps).
  - Read by [`PlayerState.kt`](file:///c:/Users/cinnamon/Documents/media%20player%20project/FreedomPlayer/feature-player/src/main/java/com/freedom/player/feature/player/PlayerState.kt#L436) (`currentChapterIndex`, `currentChapterTitle`, `chapterBoundaryFractions`, `jumpChapter`).
  - Read by HUD headers: [`PortraitBottomControls.kt`](file:///c:/Users/cinnamon/Documents/media%20player%20project/FreedomPlayer/feature-player/src/main/java/com/freedom/player/feature/player/PortraitBottomControls.kt#L40) and [`LandscapeBottomSection.kt`](file:///c:/Users/cinnamon/Documents/media%20player%20project/FreedomPlayer/feature-player/src/main/java/com/freedom/player/feature/player/LandscapeBottomSection.kt#L184).
- **`readMpvChapters()`**:
  - Called by [`PlayerPlaybackTicker.kt`](file:///c:/Users/cinnamon/Documents/media%20player%20project/FreedomPlayer/feature-player/src/main/java/com/freedom/player/feature/player/PlayerPlaybackTicker.kt#L164) during initial media ticks.
- **Persistence Touchpoints**:
  - SQLite database: [`MediaLibraryDatabase.kt`](file:///c:/Users/cinnamon/Documents/media%20player%20project/FreedomPlayer/core-data/src/main/java/com/freedom/player/core/data/MediaLibraryDatabase.kt) and [`MediaLibraryStore.kt`](file:///c:/Users/cinnamon/Documents/media%20player%20project/FreedomPlayer/core-data/src/main/java/com/freedom/player/core/data/MediaLibraryStore.kt).

### State Flow & Lifecycle
```mermaid
graph TD
    subgraph Storage [core-data: SQLite Database]
        DB[(MediaLibraryDatabase)] -->|TABLE_CUSTOM_CHAPTERS| Store[MediaLibraryStore]
    end

    subgraph PlayerState [feature-player: PlayerState]
        Store -->|getCustomChapters| PState[PlayerState.customChapters]
        MPV[MPV Native Container] -->|readMpvChapters| PStateNative[PlayerState.embeddedChapters]
        PState -->|Merge / Override| PStateMain[PlayerState.chapters]
        PStateMain -->|Derived| CurrentIdx[currentChapterIndex]
        PStateMain -->|Derived| CurrentTitle[currentChapterTitle]
        PStateMain -->|Derived| Boundaries[chapterBoundaryFractions]
    end

    subgraph UI Renderers [Player Viewports]
        Boundaries --> Seekbar[Seekbar: Segmented Track Gaps]
        CurrentTitle --> HUD[Player HUD / OSD Title]
        CurrentIdx --> CenterScroll[LazyListState: Auto-Center Active Card]
        PStateMain --> CardList[PanelCardList: 16:9 Thumbnail Cards]
    end

    subgraph Actions [User Operations]
        CardList -->|Convert Bookmarks| Converter[Bookmark to Chapter Engine]
        CardList -->|+ Add Chapter| AddPanel[Add Chapter Dialog]
        CardList -->|Edit / Delete| CardMenu[Card ⋮ Popup]
        CardList -->|Export| Exporter[Sidecar .ffmetadata / .chapters.txt Generator]
        Converter -->|Persist| Store
        AddPanel -->|Persist| Store
        CardMenu -->|Persist| Store
    end
```

### Affected Screens & Isolation
- **Player Screen**: Chapters side panel, portrait bottom sheet, seekbar tracks, and top/bottom HUD headers.
- **Browser & Settings Screens**: Completely isolated; zero impact or risk of regression.

---

## 4. Architectural & Codal Changes

### Layer 1: Core Data & Persistence (`:core-data`)

#### 1. [`MediaLibraryDatabase.kt`](file:///c:/Users/cinnamon/Documents/media%20player%20project/FreedomPlayer/core-data/src/main/java/com/freedom/player/core/data/MediaLibraryDatabase.kt)
- Create table `TABLE_CUSTOM_CHAPTERS`:
  ```sql
  CREATE TABLE IF NOT EXISTS custom_chapters (
      id TEXT PRIMARY KEY NOT NULL,
      media_path TEXT NOT NULL,
      title TEXT NOT NULL DEFAULT '',
      time_ms INTEGER NOT NULL DEFAULT 0,
      created_at_ms INTEGER NOT NULL DEFAULT 0
  );
  CREATE INDEX IF NOT EXISTS idx_custom_chapters_media_path ON custom_chapters(media_path);
  ```
- Define data model:
  ```kotlin
  data class CustomChapter(
      val id: String,
      val mediaPath: String,
      val title: String,
      val timeMs: Long,
      val createdAtMs: Long
  )
  ```
- Implement CRUD methods:
  - `getCustomChapters(mediaPath: String): List<CustomChapter>` (ordered by `time_ms ASC`)
  - `insertCustomChapter(mediaPath: String, title: String, timeMs: Long): CustomChapter`
  - `insertCustomChapters(mediaPath: String, chapters: List<Pair<String, Long>>)` (atomic batch transaction)
  - `updateCustomChapter(id: String, newTitle: String, newTimeMs: Long)`
  - `deleteCustomChapter(id: String)`
  - `clearCustomChapters(mediaPath: String)`

#### 2. [`MediaLibraryStore.kt`](file:///c:/Users/cinnamon/Documents/media%20player%20project/FreedomPlayer/core-data/src/main/java/com/freedom/player/core/data/MediaLibraryStore.kt)
- Expose thread-safe dispatchers for all `CustomChapter` operations.

---

### Layer 2: Player Runtime & State Coordination (`:feature-player`)

#### 1. [`PlayerState.kt`](file:///c:/Users/cinnamon/Documents/media%20player%20project/FreedomPlayer/feature-player/src/main/java/com/freedom/player/feature/player/PlayerState.kt)
- Maintain separate collections:
  - `var embeddedChapters by mutableStateOf<List<MpvChapter>>(emptyList())`
  - `var customChapters by mutableStateOf<List<CustomChapter>>(emptyList())`
  - `var overrideEmbeddedChapters by mutableStateOf(false)`
- Compute effective chapters:
  - If `customChapters.isNotEmpty()` and (`overrideEmbeddedChapters || embeddedChapters.isEmpty()`):
    `chapters = customChapters.map { MpvChapter(it.title, it.timeMs) }`
  - Else:
    `chapters = embeddedChapters`
- Add helper methods for chapter conversion and export.

#### 2. [`PlayerPlaybackTicker.kt`](file:///c:/Users/cinnamon/Documents/media%20player%20project/FreedomPlayer/feature-player/src/main/java/com/freedom/player/feature/player/PlayerPlaybackTicker.kt)
- On initial media load, query `store.getCustomChapters(videoPath)` in parallel with `readMpvChapters()`.
- Populate `customChapters` and `embeddedChapters` without race conditions or tick overrides.

---

### Layer 3: UI Ergonomics & Component Redesign (`:feature-player`)

#### 1. Auto-Centering in [`PlayerPanel.kt`](file:///c:/Users/cinnamon/Documents/media%20player%20project/FreedomPlayer/feature-player/src/main/java/com/freedom/player/feature/player/PlayerPanel.kt) (`PanelCardList`)
- Attach a dedicated `LazyListState`:
  ```kotlin
  val listState = rememberLazyListState()
  ```
- Implement intelligent viewport centering on panel entry or tab switch:
  ```kotlin
  LaunchedEffect(state.activePanelTab, state.panelOpen) {
      if (state.panelOpen && state.activePanelTab == "chapters" && state.chapters.isNotEmpty()) {
          val activeIdx = state.currentChapterIndex.coerceIn(0, state.chapters.lastIndex)
          // Compute viewport center offset
          val visibleHeight = listState.layoutInfo.viewportSize.height
          val itemHeightApprox = 240 // dp to px approximate card height
          val centerOffset = (visibleHeight - itemHeightApprox) / 2
          listState.scrollToItem(activeIdx, scrollOffset = -centerOffset.coerceAtLeast(0))
      } else if (state.activePanelTab == "bookmarks") {
          listState.scrollToItem(0)
      }
  }
  ```
- **Manual Scroll Preservation**: Do not hook scroll triggers to high-frequency 500ms ticker updates so user manual inspection is never interrupted.

#### 2. Segment Creation & Conversion Engine
- **"Convert Bookmarks to Chapters" Converter**:
  - Sorts existing `state.bookmarks` by `positionMs ASC`.
  - If first bookmark `positionMs > 1000L` (1 sec), auto-inserts `("Intro", 0L)`.
  - Maps bookmarks: `(bookmark.note.ifBlank { "Chapter $n" }, bookmark.positionMs)`.
  - Atomically saves to `MediaLibraryDatabase`.
  - Replaces active `chapters` and displays confirmation toast: `"Created X chapters from bookmarks"`.
- **Add / Edit Chapter Dialogs**:
  - Reuses the battle-tested `AddBookmarkPanel` & `EditBookmarkDialog` visual geometry (16:9 thumbnail preview, snap to current time, `[-10s][-1s][+1s][+10s]` steppers, safe keyboard IME padding).
- **Embedded Chapter Override Alert**:
  - Modal confirmation: *"This video already has N embedded chapters. Would you like to override them with custom chapters? (You can restore original chapters at any time)."*

#### 3. Standard Sidecar Export Generator
- Generates standard FFMETADATA format (`video.chapters.txt` or `video.ffmetadata`):
  ```ini
  ;FFMETADATA1
  title=Custom Chapters

  [CHAPTER]
  TIMEBASE=1/1000
  START=0
  END=185000
  title=Intro
  ...
  ```
- Saved directly in the containing folder via standard SAF / File API with toast feedback.

---

## 5. Step-by-Step Execution Roadmap

| Step | Action | Checkpoint Verification |
| :---: | :--- | :--- |
| **0** | **Baseline Git Checkpoint** | `git add . && git commit -m "Pre-edit baseline: Chapters auto-jump and custom segments"` |
| **1** | **Database & Model Layer** | Add `TABLE_CUSTOM_CHAPTERS`, `CustomChapter` data class, and CRUD methods in `MediaLibraryDatabase.kt` and `MediaLibraryStore.kt`. Run `:core-data:compileDebugKotlin`. |
| **2** | **PlayerState & Ticker Integration** | Add `customChapters`, `embeddedChapters`, and `overrideEmbeddedChapters` in `PlayerState.kt`. Update `PlayerPlaybackTicker.kt`. Run `:feature-player:compileDebugKotlin`. |
| **3** | **Panel Auto-Centering Implementation** | Wire `rememberLazyListState()` and `LaunchedEffect` in `PlayerPanel.kt`. Verify smooth auto-centering on active chapter and top anchor on bookmarks. |
| **4** | **Convert Bookmarks & Chapter Creation** | Build `ConvertBookmarksToChapters` logic, `AddChapterDialog`, `EditChapterDialog`, and embedded override alert in `PlayerPanel.kt`. |
| **5** | **File Export & Header Actions** | Add sidecar FFMETADATA exporter and `⋮` header overflow menu in `LandscapeOverlays.kt` and `PortraitBottomPanel.kt`. |
| **6** | **Full Compilation & Regression Audit** | Compile `:feature-player:compileDebugKotlin` and verify against `REGRESSION_CHECKLIST.md`. |

---

## 6. Feature Regression Checklist

Before declaring the task complete, verify the following checklist items:
- [ ] Active chapter card is centered in viewport upon opening Chapters panel in both Landscape and Portrait.
- [ ] Bookmarks tab remains at top (index 0) upon opening.
- [ ] Converting bookmarks to chapters creates an `"Intro"` chapter at `00:00` if the first bookmark starts > 1s.
- [ ] Original bookmarks in the Bookmarks tab remain 100% intact after conversion.
- [ ] Seekbar immediately renders segmented gaps for custom chapters when `enableChaptersInSeekbar` is on.
- [ ] Player OSD and bottom controls update chapter title in real-time as video plays across custom segments.
- [ ] Next/Previous chapter buttons jump between custom chapter segments.
- [ ] Editing a chapter (rename, adjust time) and deleting a chapter updates the database and live seekbar.
- [ ] Videos with native container chapters show confirmation dialog before overriding, and can be restored via "Restore Original Video Chapters".
- [ ] Exporting chapters creates a valid `.ffmetadata` / `.chapters.txt` sidecar file.
- [ ] Back gesture cleanly closes the side panel without interrupting video playback.
- [ ] Sub-400ms cold startup invariant remains intact.

