# Custom Layout Studio — Token-by-Token Auditing & Refinement Master Guide

> **Location**: `FreedomPlayer/docs/architecture/CUSTOM_LAYOUT_STUDIO_TOKEN_AUDIT.md`  
> **Status**: Active Living Document (Updated through dev148)  
> **Purpose**: Serves as the authoritative single source of truth for the token-by-token auditing, architectural redesign, and runtime layout engine unification across FreedomPlayer's Custom Layout Studio.

---

## 1. The Interactive Token-by-Token Workflow (Protocol & Rules)

Every token in the Custom Layout Studio is audited and refined through an explicit, 7-stage pair-programming loop between the user (lead architect) and the agent:

1. **Token Identification & Screen Open**:
   - The user opens the target token configuration modal on their connected physical Android device.
   - The user signals the agent when the screen is active.
2. **Empirical Ground Truth Capture**:
   - Agent captures an empirical ADB screenshot (`screencap -p`) to observe the exact visual presentation, hitboxes, insets, and layout hierarchy without guessing.
3. **Control Relevance & Dead-Weight Audit**:
   - Review every single control, stepper, toggle, and slider on the screen.
   - Identify placebo, non-functional, or contextually meaningless controls (e.g. "Icon Size" on a wall/stopper token, or raw pixel inputs that break across device aspect ratios).
   - Formulate critiques, questions, and removal recommendations.
4. **Interactive Architecture Alignment**:
   - Present clean, structured design models (e.g. Model A vs Model B) with ASCII UI mockups.
   - Enforce standing UI laws:
     - **Defensive Text Boxing & Truncation**: Bounded containers, single-line ellipsis, no unconstrained text, no sibling crushing ("Anti-Monster-Card" rule).
     - **Symbol-First / Minimalist Action Design**: Crisp glyphs (`[ |→ ]`, `[ ←|→ ]`, `[ ←| ]`, `[ ◀━▶ ]`, `[ ❚ ]`, `[ ⋮ ]`, `[ ✕ ]`, `[ ✓ ]`) over verbose text. No emojis in native production controls.
     - **Ergonomic Anchored Bottom Sheets**: Use anchored bottom sheets (`DialogProperties(usePlatformDefaultWidth = false)` pinned to bottom) so the live upper video preview canvas remains 100% visible while adjusting controls.
     - **Coupled Dual Units**: Synchronize `dp` (with 2 dp steppers) and `%` (with 0.25% steppers) with position preservation across unit toggles ($X' = \text{totalWidth} - X$).
     - **Progressive Disclosure**: Primary controls on surface; administrative/reset actions inside `[ ⋮ ]` 3-dot overflow menu.
     - **Cancel & Save Guarantees**: Revertable `[ ✕ Cancel ]` restores initial state; `[ ✓ Save ]` persists changes.
5. **Component Isolation & Decoupled Architecture**:
   - Every token sheet lives in its own dedicated, self-contained file in `:core-ui` (e.g. `StudioStopperBottomSheet.kt`, `StudioSpacerBottomSheet.kt`).
   - Reusable primitives (e.g. `StudioSliderTrack`, `StudioDesignTokens`) reside in `:core-ui/settings/StudioSectionCards.kt`.
6. **Deep Backend Runtime Layout Engine Wiring**:
   - **CRITICAL ANTI-TRAP RULE**: Never stop at writing the UI. Trace state variables end-to-end from the bottom sheet model (`StudioToken`) through:
     1. `StudioModels.kt` (Mathematical calculations: `resolveStopperOffsetDp`, `resolveSpacerWidthDp`, `resolveSpacerCorridor`).
     2. `CustomStudioChrome.kt` (Player runtime overlay compartment and corridor layouts).
     3. `CustomStudioShelves.kt` (Transport and above-progress shelf compartmentalization).
     4. `CustomStudioTokenRenderer.kt` (Dynamic token rendering, percentage scaling, and elastic bumpers).
     5. `StudioPreviewViews.kt` (Live 1:1 scaled interactive studio preview canvas).
7. **Verification & Git Discipline**:
   - Verify fast compilation via `:core-data:compileDebugKotlin`, `:core-ui:compileDebugKotlin`, and `:feature-player:compileDebugKotlin`.
   - Commit atomically to Git per logical feature.
   - **STRICT PROTOCOL**: Build an APK (`assembleDebug`) **ONLY upon explicit user command** ("build the APK").

---

## 2. Completed Tokens Ledger

### Item 1: Stopper (Wall) Token — Shipped in dev147 (`277ec0f`, `b1bad35`)
- **Screenshot Inspected**: `screen_1.png`
- **Relevance & Dead-Weight Audit**:
  - *Pruned*: "Icon / Button Size" (stoppers have no icons; sizing was dead weight).
  - *Pruned*: Top header `↺ Reset` button (violated progressive disclosure; replaced by revertable cancel and overflow menu).
  - *Identified*: Rigid vs flexible stopper confusion — unified into a single parametric barrier token.
- **Architectural Implementation**:
  - Created [StudioStopperBottomSheet.kt](file:///c:/Users/cinnamon/Documents/media%20player%20project/FreedomPlayer/core-ui/src/main/java/com/freedom/player/core/ui/settings/StudioStopperBottomSheet.kt).
  - **Badge**: Redline barrier glyph `[ ❚ ]` beside title.
  - **Origin Edge**: `[ |→ Left ]` vs `[ Right ←| ]` with distance preservation ($X' = \text{totalWidth} - X$).
  - **Coupled Units**: `dp` (2 dp steppers) and `%` (0.25% steppers).
  - **Presets**: Horizontal quick chips (`0`, `50`, `100`, `160`, `240`, `320`, `400`, `500`, `600`, `700`, `800 dp` or `0%` to `100%`).
  - **Lock Enforcement**: `[ 🔒 Locked ]` / `[ 🔓 Unlocked ]` dims and disables hitboxes.
  - **Runtime Engine Unification**:
    - Created `resolveStopperOffsetDp(token: StudioToken, totalWidthDp: Float): Float` in `StudioModels.kt`.
    - Fixed player runtime bug in `CustomStudioChrome.kt` and `CustomStudioShelves.kt` where barriers were ignoring percentage mode and jamming at left edge.

---

### Item 2: Spacer Token — Shipped in dev148 (`dc748b4`, `96e0c1e`, `4d5f732`)
- **Screenshot Inspected**: `screen_2.png`
- **Relevance & Dead-Weight Audit**:
  - *Identified*: Spacer had no icon in section list cards; added cyan expansion badge `[ ◀━▶ ]`.
  - *Identified*: Reset function ambiguous; moved to `[ ⋮ ]` overflow, explicitly labeled "Reset spacer to 2 dp".
  - *Identified*: Elastic spacers collapsed to 0 dp on narrow screens causing button collisions; added `minElasticWidthDp` anti-collision bumper.
  - *Identified*: Fixed percentage mode parsed as raw dp in player (`Modifier.width(25.dp)` instead of 25% width); wired dynamic resolution.
- **Architectural Implementation — Model B (The Anchored Spacer)**:
  - Created [StudioSpacerBottomSheet.kt](file:///c:/Users/cinnamon/Documents/media%20player%20project/FreedomPlayer/core-ui/src/main/java/com/freedom/player/core/ui/settings/StudioSpacerBottomSheet.kt).
  - **Option 1 Dual-Subtab Switcher**: `[ 📍 Anchor Position (X) | ◀━▶ Gap Width (W) ]` maintaining compact bottom sheet height.
  - **Subtab 1: Anchor Position ($X$)**:
    - Origin edge: `[ |→ Left ]` vs `[ Right ←| ]`.
    - Coupled units: `dp` (2 dp steppers) and `%` (0.25% steppers).
    - Slider & Presets: `0` to `800 dp` / `0%` to `100%`.
  - **Subtab 2: Gap Width ($W$)**:
    - Expansion direction: `[ |→ Right ]`, `[ ←|→ Center ]`, `[ ←| Left ]`.
    - Range: `2 dp` to `1000 dp` (2 dp steppers) and `0.25%` to `100%`.
    - Presets: `2`, `4`, `8`, `16`, `24`, `32`, `48`, `64`, `96`, `128`, `200`, `350`, `500`, `750`, `1000 dp` / `1%` to `50%`.
  - **Elastic Mode**:
    - Minimum Squeeze Floor `minElasticWidthDp` (`2 dp` to `1000 dp`).
  - **Deep Runtime Layout Engine Wiring**:
    - `StudioModels.kt`: Added `StudioSpacerExpand`, `resolveSpacerWidthDp(...)`, `resolveSpacerCorridor(...)`, and `val spacerWidthMode: String = "dp"` on `StudioToken`.
    - `CustomStudioChrome.kt`: Carves section into Left Compartment $[0 \dots X_1]$ and Right Compartment $[X_2 \dots \text{Width}]$ around empty corridor $[X_1 \dots X_2]$.
    - `CustomStudioShelves.kt`: Added corridor architecture to `StudioAboveProgressShelf`.
    - `CustomStudioTokenRenderer.kt`: Uses `resolveSpacerWidthDp(token, totalWidthDp)` and `minElasticWidthDp`.
    - `StudioPreviewViews.kt`: Scaled virtual corridor $[(X_1 \cdot \text{scale}) \dots (X_2 \cdot \text{scale})]$ and minimum squeeze floor in preview canvas.

---

### Item 3: Hairline Separator Token — Completed
- **Relevance & Dead-Weight Audit**:
  - *Identified*: Artificial +2 dp gap mistakenly injected next to hairlines due to row loop treating it as an interactive button. Excluded `SEPARATOR` from inter-token spacing loop, restoring pure **0 dp flush** boundary.
  - *Pruned*: Irrelevant margin and icon sizing controls (following UNIX philosophy: hairline draws the line, spacers provide the space).
- **Architectural Implementation**:
  - Created [StudioSeparatorBottomSheet.kt](file:///c:/Users/cinnamon/Documents/media%20player%20project/FreedomPlayer/core-ui/src/main/java/com/freedom/player/core/ui/settings/StudioSeparatorBottomSheet.kt) anchored to screen bottom.
  - **Height**: 8 dp to 48 dp with steppers (`-1`, `+1`), slider, and quick presets (`12`, `16`, `20`, `24`, `32`, `40`, `48 dp`).
  - **Thickness**: Choice chips (`1.0`, `1.5`, `2.0`, `3.0`, `4.0 dp`).
  - **Opacity**: 10% to 100% with steppers (`-5%`, `+5%`), slider, and quick presets (`20% Subtle`, `35% Default`, `60% Medium`, `100% Solid`).
  - **Color**: Segmented chips (`Pure White`, `Theme Accent`, `Muted Gray`).
  - **Overflow Actions**: `[ ⋮ ]` contains "Reset to defaults (24dp, 1.5dp, 35% white)".
  - **Revertable Guarantees**: `[ ✕ Cancel ]` restores initial state; `[ ✓ Save ]` commits changes.
- **Deep Runtime Layout Engine Wiring**:
  - `StudioModels.kt`: Added `separatorHeightDp`, `separatorWidthDp`, `separatorAlpha`, `separatorColorMode` on `StudioToken`.
  - `CustomStudioChrome.kt`: Excluded `SEPARATOR` from inter-token gap injection and dynamically resolved `separatorWidthDp`.
  - `CustomStudioTokenRenderer.kt`: Rendered separator with dynamic dimensions, alpha, and color modes.
  - `StudioPreviewViews.kt`: Scaled 1:1 preview canvas rendering and synchronized 0 dp gap calculation.
  - `StudioSectionCards.kt`: Dispatched to `StudioSeparatorBottomSheet`, updated title to "Hairline Separator", and status pill to `[ H: 24dp ]`.

---

## 3. Pending Tokens Ledger (To Audit in Subsequent Sessions)

When resuming, pick from this catalog:

| Token Type | Canonical ID | Description & Anticipated Audit Points |
| :--- | :--- | :--- |
| **Video Title** | `video_title` | Furniture element. Check typography scale, weight tiers (`light`, `medium`, `bold`), max lines (1 vs 2), alignment (Left/Center/Right), nudge offsets, and truncation ellipsis. |
| **Seek Bar** | `seek_bar` | Progress track & scrubber. Check container height (48dp target), layout weight (`1f`), chapter ticks, bookmark pins, and scrubbing precision settings. |
| **Play / Pause** | `play_pause` / `play_pause_replay` | Hero playback control. Check M3 rounded vector morphing, container sizing tiers (S/M/L/XL), ripple haptics, and pill containers. |
| **Rewind / Fast Forward** | `rewind_10` / `fast_forward_10` | Seek jump controls. Check seek intervals (5s, 10s, 15s), symbol aesthetics, and tap response. |
| **Track Selectors** | `audio_track` / `subtitle_track` | Contextual pickers. Check selector sheet summoning, current track badge, and icon sets. |
| **Quick Actions** | `aspect_ratio`, `playback_speed`, `background_play`, `equalizer`, `screen_rotation`, `screen_lock` | Utility toggles. Check toggle feedback, active state highlights, and pill container styling. |
| **Time Displays** | `time_current`, `time_duration`, `time_remaining` | Playback clocks. Check monospace font rendering, separator punctuation, and drop shadow contrast. |

---

## 4. Key Mathematical & Architectural Formulas

### 1. Stopper Physical Position Resolution
```kotlin
fun resolveStopperOffsetDp(token: StudioToken, totalWidthDp: Float): Float {
    val clampedW = totalWidthDp.coerceAtLeast(0f)
    return when (token.barrierMode) {
        StudioBarrierMode.DP_LEFT -> token.barrierValue.coerceIn(0f, clampedW)
        StudioBarrierMode.DP_RIGHT -> (clampedW - token.barrierValue).coerceIn(0f, clampedW)
        StudioBarrierMode.PERCENT -> (clampedW * (token.barrierValue / 100f)).coerceIn(0f, clampedW)
        else -> (token.stopperOffsetDp ?: token.barrierValue).coerceIn(0f, clampedW)
    }
}
```

### 2. Spacer Width Resolution
```kotlin
fun resolveSpacerWidthDp(token: StudioToken, totalWidthDp: Float): Float {
    val clampedW = totalWidthDp.coerceAtLeast(0f)
    return if (token.spacerWidthMode == "percent" || token.spacerWidthMode == StudioBarrierMode.PERCENT) {
        (clampedW * (token.spacerDp / 100f)).coerceIn(2f, clampedW)
    } else {
        token.spacerDp.coerceIn(2f, 1000f)
    }
}
```

### 3. Anchored Spacer Corridor Resolution (Model B)
```kotlin
fun resolveSpacerCorridor(token: StudioToken, totalWidthDp: Float): Pair<Float, Float> {
    val clampedW = totalWidthDp.coerceAtLeast(0f)
    val anchorX = resolveStopperOffsetDp(token, clampedW)
    val widthDp = resolveSpacerWidthDp(token, clampedW)

    val (startDp, endDp) = when (token.spacerExpandDirection) {
        StudioSpacerExpand.EXPAND_LEFT -> (anchorX - widthDp) to anchorX
        StudioSpacerExpand.EXPAND_CENTER -> (anchorX - widthDp / 2f) to (anchorX + widthDp / 2f)
        else -> anchorX to (anchorX + widthDp) // EXPAND_RIGHT
    }
    val safeStart = startDp.coerceIn(0f, clampedW)
    val safeEnd = endDp.coerceIn(safeStart, clampedW)
    return safeStart to safeEnd
}
```

### 4. Studio Preview Scaling Factor
- Live phone canvas is rendered at `scaleFactor` (typically ~`0.45` to `0.52` based on screen height budget).
- Virtual width for corridor math: `virtualW = totalPreviewWidthDp / scaleFactor`.
- Rendered offset: `(startDpVal * scaleFactor).dp`.

---

## 5. Session Checkpoint Log
- **2026-10-25 (dev147)**: Stopper Token overhauled and shipped (`b1bad35`).
- **2026-10-25 (dev148)**: Spacer Token overhauled, Model B corridor engine wired end-to-end, and shipped (`4d5f732`).
- **2026-10-30 (dev167)**: Hairline Separator Token overhauled, StudioSeparatorBottomSheet anchored sheet built, 0dp flush gap engine wired end-to-end.
- **2026-10-31 (Action Token Pioneer - Subtitles)**: Studio Action Token Ecosystem foundation created. Added `StudioActionRegistry` with customizable tap/long-press actions, `StudioActiveIndicator` with 6 visual active styles (`MORPH_FILL`, `BASE_DASH`, `CORNER_DOT`, `HALO_RING`, `ACCENT_TINT`, `INVERT`), anchored `StudioActionTokenBottomSheet` with dual-tab architecture (`Appearance` vs `Gestures`), live active simulation preview toggle, and full runtime dispatch wiring for `subtitles` in `CustomStudioActionDispatcher.kt`.
- **2026-10-31 (Action Token 2 - Mute)**: Mute token integrated into Studio Action Token Bottom Sheet. Unmuted idle state renders sound waves (`ic_m3_volume_up`); active muted state universally renders slashed speaker (`ic_m3_mute`). When Pill is ON, the active state illuminates the pill container with the slashed speaker inside. When Pill is OFF, the slashed speaker pairs with custom floating indicators (Corner Red Dot, Underline Dash, Signal Red Accent Tint, Invert Disc). Connected custom single-tap (`Toggle Mute`, `Open Tracks`, `Open Equalizer`) and long-press (`Open Tracks`, `Open Equalizer`, `Reset Volume to 100%`) gestures.
