---
version: 1.0.0
name: FreedomPlayer-Design-System
description: "A luxury OLED-first media player design system combining the precision and quiet restraint of Linear/Raycast with Android native Jetpack Compose ergonomics, tactile spring physics, and the 'Invisible Interface' media player standard."

colors:
  # Base Surface Canvas (OLED-friendly true blacks)
  canvas: "#000000"              # True OLED Black (0% battery draw on OLED displays)
  surface-1: "#0A0A0E"            # Deep charcoal base for background containers and scrim-adjacent sheets
  surface-2: "#121218"            # Elevated cards, list item tiles, floating control panels
  surface-3: "#1A1A24"            # Hovered / pressed card states, dialog bodies, bottom sheets
  surface-4: "#222230"            # Elevated pill badges, active input backgrounds, scrubber halos
  
  # Structural Borders & Dividers (Zero blurry shadows; crisp hairline discipline)
  hairline: "#232530"             # Ultra-subtle 1dp card separator & container border
  hairline-strong: "#323545"      # Focused / selected state borders
  hairline-focus: "#00E5FF"       # Primary focus / active selection ring
  
  # Text & Glyph Hierarchy
  ink-primary: "#FFFFFF"          # 100% white for titles, active timestamps, and primary icons
  ink-secondary: "#D0D3DB"        # Crisp light gray for body descriptions, card labels
  ink-muted: "#8E92A0"            # Secondary metadata, inactive states, subtitled track tags
  ink-subtle: "#5A5D6B"           # Disabled actions, subtle hints, placeholder text
  
  # Accent & Semantic Brand Highlights
  accent-primary: "#00E5FF"       # Freedom Electric Cyan (vivid, high-contrast, modern media accent)
  accent-youtube: "#FF0033"       # Classic Video Red for YouTube-style blooming seekbars
  accent-amber: "#FFB300"         # Falcon Gold for warning states, bookmarks, favorite stars
  accent-success: "#00E676"       # Spring green for saved confirmations, active toggles
  accent-danger: "#FF3B30"        # Destructive red (delete layout, remove file, reset)
  
  # Scrim Gradients (Legibility without darkening center video)
  scrim-top: "linear-gradient(to bottom, rgba(0,0,0,0.85) 0%, rgba(0,0,0,0.40) 65%, transparent 100%)"
  scrim-bottom: "linear-gradient(to top, rgba(0,0,0,0.90) 0%, rgba(0,0,0,0.45) 60%, transparent 100%)"
  scrim-youtube: "Dual coordinated cubic ease-out ramps with dynamic device inset anchorage & 33%/38% height guardrails"
  scrim-modal-dim: "rgba(0, 0, 0, 0.72)"

typography:
  display-title:
    fontSize: 22sp
    fontWeight: 700
    lineHeight: 28sp
    letterSpacing: -0.5sp
    description: "Screen titles, modal headlines"
  section-title:
    fontSize: 16sp
    fontWeight: 600
    lineHeight: 22sp
    letterSpacing: -0.2sp
    description: "Settings category headers, dialog sections"
  item-title:
    fontSize: 15sp
    fontWeight: 500
    lineHeight: 20sp
    letterSpacing: 0sp
    description: "List row titles, media names, preset card names"
  body:
    fontSize: 14sp
    fontWeight: 400
    lineHeight: 20sp
    letterSpacing: 0sp
    description: "Setting descriptions, helper paragraphs, modal body"
  caption:
    fontSize: 12sp
    fontWeight: 500
    lineHeight: 16sp
    letterSpacing: 0.2sp
    description: "Badges, file sizes, codec tags, auxiliary metrics"
  mono-digits:
    fontSize: 13sp
    fontWeight: 600
    letterSpacing: 0.5sp
    description: "Playback timestamps (00:14:22 / 01:45:00) with fixed-width tabular figures"

shapes:
  corner-xs: 4dp                  # Mini tags, track badges
  corner-sm: 8dp                  # Compact buttons, item action chips
  corner-md: 12dp                 # Standard cards, text input fields, dropdown menus
  corner-lg: 16dp                 # Modals, dialogs, media info sheets
  corner-xl: 24dp                 # Bottom sheet top corners, floating HUD panels
  corner-pill: 999dp              # Action pills, scrub heads, 0-15 volume/brightness capsules

spacing:
  xxs: 4dp
  xs: 8dp
  sm: 12dp
  md: 16dp
  lg: 24dp
  xl: 32dp
  edge-clearance: 16dp            # Mandatory minimum distance from physical screen boundaries

touch-ergonomics:
  min-touch-target: 48dp          # Mandatory Android physical touch hitbox (never smaller)
  standard-item-height: 56dp      # Standard tap-friendly settings list row
  compact-pill-height: 36dp       # Surface pills (with 48dp expanded invisible touch padding)
  dialog-max-width-ratio: 0.90f   # Max 90% of screen width on mobile portrait

motion-physics:
  touch-press-scale: 0.92f        # Spring compression on physical touch-down
  spring-overshoot-scale: 1.04f   # Subtle rebound when releasing a button
  spring-damping: 0.82f           # Medium bouncy tactile feel (no mushy sliding)
  glyph-crossfade-ms: 140ms       # Morphing between Play/Pause or Lock/Unlock icons
  screen-flip-duration: 0ms       # Instant 0ms snap on 180° rotation (strictly NO margin gliding)

gestures-and-haptics:
  volume-brightness-steps: 15     # Discrete 0..15 MX Player detent steps (never continuous 0..100%)
  haptic-volume-tick: 6ms         # Ultra-crisp detent micro-tick (CLOCK_TICK / EFFECT_TICK)
  haptic-seek-click: 12ms         # Crisp shutter snap (KEYBOARD_TAP / EFFECT_CLICK)
  haptic-lock-latch: 25ms         # Solid mechanical latch (CONFIRM / EFFECT_HEAVY_CLICK)
  auto-hide-osd-timeout: 3000ms   # Auto-hide player controls after 3 seconds of inactivity
---

# FreedomPlayer — Design System & Visual Contract

This document is the **single visual contract** for FreedomPlayer. Every AI agent and developer touching this project must adhere strictly to these principles before writing UI, ensuring that all screens feel cohesive, tactile, and luxurious.

---

## 1. The Core Aesthetic Philosophy: "Quiet Luxury Dark"

FreedomPlayer rejects both "boring corporate default Android" and "cluttered AI slop." It is built on three pillars:

1. **True OLED Canvas (`#000000`)**:
   - The primary backdrop is pure black. Not dull navy or washed-out gray. Pure black saves OLED battery and makes video thumbnails and media controls pop with infinite contrast.
2. **Hairline Discipline (No Blurry Dropshadows)**:
   - Elevated cards do not use heavy, blurry drop shadows. They use crisp **1dp hairline borders (`#232530`)** resting on subtle surface elevations (`#0A0A0E` &rarr; `#121218`).
3. **The "Invisible Interface" Principle (Media-First)**:
   - When a video is playing, the video is king. Controls must never compete with video content.
   - Contrast scrims are feathered gradients (130dp top, 140dp bottom) that keep white text readable without darkening the scene.
   - All controls fade out completely after **3 seconds of inactivity**.

---

## 2. Spatial Discipline & The "1 Surface Action" Rule

Mobile screens have a tight physical space budget (~360dp width in portrait). Cramming multiple buttons onto a single card ruins the user experience.

### Mandatory Rules:
* **The "1 Surface Action" Rule**:
  - On any list card, item row, or preset card, there is **maximum 1 primary action on the surface** (e.g. tapping the card, or a single primary toggle).
  - All secondary, sharing, export, delete, or rename actions **MUST live inside a 3-dot overflow menu (`⋮`)** or bottom sheet.
* **Ban on Horizontal Button Crowding**:
  - Never put 3+ buttons side-by-side on a mobile row.
  - If a user needs to pick between 3+ options, **never use horizontal tabs**; always use a compact dropdown selector with chevron (`[ Choice ▼ ]`) or a bottom sheet.
* **No Emojis in Native Production Controls**:
  - Never use Unicode emojis (`📋`, `↗`, `📂`, `💾`, `▶`, `🗑`, `✕`) for native buttons or dialogs.
  - Always use clean, monochrome Material Design vector icons tinted with theme tokens (`ink-primary`, `accent-primary`, `hairline-strong`).
* **Icon State Visual Contract (Zero Dimming Policy)**:
  - **Zero Dimming / No Alpha Attenuation**: Never dim inactive icons to low alpha (e.g. 40% white). Inactive icons must remain 100% crisp white (`#FFFFFF`) to guarantee immediate legibility against bright/white video scenes and inside menus.
  - **Pill Present**: When a pill container is present, the pill illuminates with Electric Cyan (`accent-primary`) on active state while the icon remains 100% white.
  - **Pill Absent (Outline vs. Fill Geometry)**: When a pill container is absent, active/inactive state is expressed purely via geometry:
    - **Inactive (OFF)**: Outlined vector stroke (1.5dp–2dp stroke, 100% white, e.g., `ic_m3_lock_open`, `ic_m3_subtitles_outline`, `ic_m3_bookmark`).
    - **Active (ON)**: Solid filled vector silhouette (100% white, e.g., `ic_m3_lock`, `ic_m3_subtitles`, `ic_m3_bookmark_filled`).
    - **Stateless Triggers**: Action and navigation icons (back arrow, settings gear, overflow) are always 100% white.
    - **Parametric / Numeric Badges**: Numbers/speed badges (e.g. `1.0x` -> `1.25x`) remain 100% white, where the text change itself indicates the state.

* **Seekbar Token Modal & Style Configuration Standard**:
  - **Dead Sliders Policy**: The `seek_bar` token is a continuous, dynamically weighted furniture track, not an icon button. Dead icon/button size and horizontal nudge sliders are strictly forbidden and suppressed for `seek_bar`.
  - **Compact Dropdown Selectors**: Progress bar style (`YouTube (Classic)`, `Flow (Capsules)`, `MX Player Pro`, `mpv-android (Official)`, `mpv (Classic)`, `Minimal Line`, `Gradient Glow`) and track thickness (`Thin (1.8dp)`, `Medium / Normal (4dp)`, `Thick (7dp)`) must use compact selector pills with chevrons (`[ Choice ▼ ]`) triggering standard radio choice dialogs instead of wide segmented tabs.
  - **Color Wheel Picker**: Color customization must offer an active color swatch row with hex indicator, opening the full interactive 2D HSV color wheel (`MaterialColorPickerDialog` with `ColorPickerPreviewMode.SEEKBAR`).
  - **Two-Way Synchronization**: Layout Studio configuration and global `AppSettings` operate on a two-way sync route. Updating seekbar style/thickness/color in Layout Studio immediately updates `AppSettings` (propagated to player engine) and active `StudioLayoutConfig` (persisted into layout preset payloads).


---

## 3. Physical Touch Ergonomics (Thumb-First Design)

1. **The 48dp Hitbox Guarantee**:
   - Even if a visual icon or scrubber line is small (e.g. a 3dp thin line or a 20dp icon), the **interactive touch hitbox must be at least 48dp × 48dp**.
   - A user’s thumb must never miss an action due to microscopic tap targets.
2. **Seekbar Blooming**:
   - **At Rest**: Thin, minimalist 3dp line with no distracting thumb.
   - **On Touch**: The line smoothly blooms to 8dp, a 14dp thumb dot emerges with tactile snap, and the floating timestamp badge tracks the thumb.
3. **Screen Flipping Snapping (Zero Margin Gliding)**:
   - When flipping the phone 180° in landscape, controls must snap to the opposite edge **instantly on frame 1 (0ms duration)**.
   - Animating or gliding margins across device rotations is strictly forbidden.

---

## 4. Tactile Multi-Tier Haptics & Discrete 0–15 Gestures

Continuous decimal values (like `43.7%` volume) feel jittery and disconnected on mobile. FreedomPlayer strictly adopts the **MX Player Discrete 15-Step Standard**:

1. **Volume & Brightness**:
   - Quantized into **15 solid steps (0 to 15)**.
   - One swipe step requires ~1cm to 1.5cm thumb travel (`size.height * 1.5f` in landscape).
   - Each time the integer step changes, trigger an ultra-subtle **6ms analog detent micro-tick** (`CLOCK_TICK`).
2. **Double-Tap Seek**:
   - Left 35% corridor seeks backward; right 35% seeks forward; center 30% toggles play/pause.
   - Seeking fires a crisp **12ms shutter click** (`KEYBOARD_TAP`).
3. **Screen Lock**:
   - Locking or unlocking fires a solid **25ms mechanical latch click** (`CONFIRM`).

---

## 5. Token Reference Table for Coding Agents

When generating or editing Jetpack Compose UI in FreedomPlayer, translate requirements to these exact tokens:

| UI Need | Token to Use | Physical Value / Spec |
| :--- | :--- | :--- |
| Background | `colors.canvas` | `#000000` (OLED Pure Black) |
| Card Container | `colors.surface-2` | `#121218` |
| Card Border | `colors.hairline` | `1.dp` border, color `#232530` |
| Primary Highlight | `colors.accent-primary` | `#00E5FF` (Electric Cyan) |
| Seek Scrubber Fill | `colors.accent-youtube` | `#FF0033` (YouTube Blooming Crimson) |
| Card Title | `typography.item-title` | `15.sp`, `FontWeight.Medium`, `#FFFFFF` |
| Body Description | `typography.body` | `14.sp`, `FontWeight.Normal`, `#D0D3DB` |
| Timestamps / Digits | `typography.mono-digits` | `13.sp`, `FontWeight.SemiBold`, Tabular |
| Card Corner Radius | `shapes.corner-md` | `12.dp` |
| Modal Corner Radius | `shapes.corner-lg` | `16.dp` |
| Minimum Tap Target | `touch.min-touch-target` | `Modifier.sizeIn(minWidth = 48.dp, minHeight = 48.dp)` |
| Screen Edge Clearance | `spacing.edge-clearance` | `16.dp` dynamic WindowInsets clearance |

---

## 6. Layout Studio Custom Sections Standard
1. **Dynamic Hug-Height Architecture**:
   - Initial vertical height is strictly `0.dp` (consumes zero vertical space when empty).
   - Expands dynamically (`wrapContentHeight()`) to accommodate placed icons, with maximum vertical height matching the tallest icon/pill inside it.
   - All elements align along the horizontal axis (`Alignment.CenterVertically`).
   - In 16:9 Studio Preview, an empty section displays a thin accent hairline indicator line (8dp) to remain discoverable and tap-selectable without consuming artificial vertical space.
2. **Strict Space Budget & No Horizontal Scroll**:
   - Horizontal scroll is completely removed (`Modifier.horizontalScroll()` forbidden).
   - Bounded by a mathematical width budget (~580dp safe landscape insets) ensuring zero clipping and zero squeezing of icons.
   - When full, the `+ Add` button disables while preserving its clean `+ Add` label, and the section header row displays `[ N items · Space Full ]` to explain the state transparently.
3. **Latched Rigid Stopper & Text Sanctuary Corridor**:
   - Single clean `StudioTokenType.STOPPER` under the Structure catalog.
   - **Playback Runtime**: 100% invisible and purely functional (0px, 0 draw calls).
   - **Studio Editor & Preview**: Renders as a crisp red vertical hairline (`#FF3344`).
   - **Single Coordinate System**: X distance is measured strictly from the left edge of the section (`DP_LEFT`).
   - **Text Sanctuary Corridor**: Variable-length text (Video Title) between Stopper A and Stopper B is strictly bounded within `[Stopper A .. Stopper B]` and truncates at boundary B with zero layout shift for neighboring icons. Removing or adding buttons before Stopper A or after Stopper B never shifts the stoppers or the text corridor.
   - **Lock / Unlock Protocol**: Stopper cards feature an interactive Lock toggle (`🔒` / `🔓`). When unlocked, cards can be dragged and reordered; once locked, they become rigid, non-movable, and immutably cemented in place.


---

## 7. The Cinematic Studio Palette Specification (Direction A - Target Architecture)

> **Mandate**: Elimination of code-syntax terminal color themes (*Catppuccin, Gruvbox, Lucario, Solarized, Cobalt, Jellybeans, Iceberg, Deus, etc.*) in favor of 3 Master Studio Tonal Bases with an independent, decoupled accent laser (Infuse / MX Player Pro standard).

### 7.1 The Three Master Studio Bases

| Token Role | Deep Studio Slate (Default) | Pure Black OLED (Cinema) | Clean Minimalist (Daytime) |
|---|---|---|---|
| **Canvas Background** | `#0E1217` (Deep calm slate) | `#000000` (True OLED black) | `#F8F9FA` (Soft off-white) |
| **M3 Group Cards** | `#171C23` (Level 1 surface) | `#111316` (Level 1 surface) | `#FFFFFF` (Pure white card) |
| **Dialogs & Sheets** | `#202630` (Level 2 surface) | `#181B20` (Level 2 surface) | `#FFFFFF` (Elevated white) |
| **Hairline Dividers** | `rgba(255, 255, 255, 0.07)` | `rgba(255, 255, 255, 0.08)` | `rgba(0, 0, 0, 0.07)` |
| **Primary Text** | `#F1F5F9` (Crisp off-white) | `#FFFFFF` (Crisp white) | `#0F172A` (Deep charcoal) |
| **Secondary Subtext** | `#94A3B8` (Calm slate gray) | `#8E8E93` (Muted gray) | `#64748B` (Muted slate) |

### 7.2 The Decoupled Accent Laser (5-10% Screen Real Estate)

The accent color is completely decoupled from the base theme:
- **Curated Palette**:
  - Sapphire Blue: `#0A84FF` (Default)
  - Studio Amber: `#F59E0B`
  - Emerald Mint: `#10B981`
  - Electric Cyan: `#00E5FF`
  - Minimalist Titanium: `#CBD5E1`
- **Strictly Reserved Touchpoints**:
  - Active Switch toggles (when ON)
  - Video scrubber / seekbar fill and thumb
  - Currently active tab indicator or radio checkmark
  - Floating Action Button (FAB) for video resume
- **Strictly Forbidden for Accent**:
  - Trailing setting values (must use calm `#94A3B8` via `MorpheTrailingValue`)
  - Chevrons (`›`)
  - Section headers, card backgrounds, dialog descriptions, and body text

### 7.3 Video Player Screen Isolation
- Video playback OSD, transport bar, gesture HUDs, and MPV surfaces remain isolated with dedicated darkroom tokens and `#4FC3F7` accent.
- In-video surfaces MUST NOT inherit or be polluted by general app theme colors.
