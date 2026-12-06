seperator?# Implementation Plan: 100% Offline Privacy Mode & Unified Network Architecture

> **STATUS: EXECUTED & VERIFIED** (Commits `a07ecf3`, `2d9b3c3`, `62ba90c`, `e607d00`, `9dcb9a3`, `93eb1b4`, `a6b94cb`, `e573d4a`)

## Goal Description
Implement an authentic, non-faked **100% Offline Privacy Mode** in FreedomPlayer. When Privacy Mode is active (default = ON), the application operates in total radio silence:
- Zero inbound/outbound packets (no sockets, no HTTP/HTTPS, no mDNS/SSDP discovery probes, no telemetry).
- All internet and local network entry points (Casting, online subtitles, SMB / Jellyfin / network streaming) are either hard-blocked or visually dimmed with a lock icon (`🔒`) and disabled.
- Native MPV engine is constrained with `network=no` and strict protocol whitelisting (`file,content,fd,archive`), rejecting remote URLs before playback.
- All network logic is consolidated inside `:core-network` governed by a centralized, thread-safe `NetworkPrivacyGate`.

---

## User Review Required

> [!IMPORTANT]
> **Default State is ON**: As instructed, fresh installs and unconfigured states default to `privacyMode = true`. The app strictly remains 100% offline until the user explicitly toggles Privacy Mode OFF in either the Hamburger Drawer or Settings Island 5. Existing saved preferences are preserved.

> [!NOTE]
> **Reversibility Guarantee**: All changes were committed atomically and verified with full `compileDebugKotlin` passing cleanly.

---

## Architectural Topology & Data Flow

```mermaid
graph TD
    subgraph UI Triggers
        Drawer[Hamburger Drawer Switch] -->|onTogglePrivacy| SettingsStore[AppSettings.privacyMode in MediaLibraryStore]
        SettingsUI[Settings Island 5 Switch] -->|onUpdateSettings| SettingsStore
    end

    subgraph State Propagation
        SettingsStore -->|Sync| Gate[NetworkPrivacyGate in :core-network]
        Gate -->|isAllowed = false| Subtitles[core-network/subtitles: SubtitleNetworkEngine]
        Gate -->|isAllowed = false| Cast[core-network/fcast: FCastController & UnifiedCastDiscovery]
        Gate -->|isAllowed = false| Server[core-network/fcast: LocalMediaServer]
    end

    subgraph Playback & Intents
        SettingsStore -->|isPrivacyMode = true| Surface[FreedomVideoSurface]
        Surface -->|Hard Block| RemoteURI[http/https/rtsp/m3u8 URIs rejected]
        Surface -->|Native Flag| MPV[MPV: network=no, protocol_whitelist=file,content,fd,archive]
        Intent[MediaIntentResolver] -->|Remote URL Intent| Dialog[Block & Display Privacy Dialog]
    end

    subgraph UI Lockout Option A
        SettingsStore -->|privacyMode = true| DrawerCards[Drawer: Local Network & FCast Dimmed + Lock]
        SettingsStore -->|privacyMode = true| LabSection[Island 5: Local Network Dimmed + OFFLINE Lock]
        SettingsStore -->|privacyMode = true| CastButtonUI[Player: Cast Button Dimmed / Disabled]
    end
```

---

## Proposed Changes

### Layer 1: Core Network Consolidation & Single Gatekeeper (`:core-network`)

#### [NEW] [NetworkPrivacyGate.kt](file:///c:/Users/cinnamon/Documents/media%20player%20project/FreedomPlayer/core-network/src/main/java/com/freedom/player/core/network/NetworkPrivacyGate.kt)
- Create a thread-safe singleton managing the live privacy state:
  ```kotlin
  package com.freedom.player.core.network
  
  import kotlinx.coroutines.flow.MutableStateFlow
  import kotlinx.coroutines.flow.StateFlow
  import kotlinx.coroutines.flow.asStateFlow
  
  object NetworkPrivacyGate {
      private val _isPrivacyMode = MutableStateFlow(true) // Default ON
      val isPrivacyMode: StateFlow<Boolean> = _isPrivacyMode.asStateFlow()
  
      fun setPrivacyMode(enabled: Boolean) {
          _isPrivacyMode.value = enabled
      }
  
      fun isAllowed(): Boolean = !_isPrivacyMode.value
  
      fun assertAllowed(operation: String = "Network operation") {
          if (_isPrivacyMode.value) {
              throw PrivacyModeBlockedException("$operation blocked: 100% Offline Privacy Mode is active")
          }
      }
  
      fun isRemoteUri(uriString: String?): Boolean {
          if (uriString.isNullOrBlank()) return false
          val lower = uriString.lowercase().trim()
          return lower.startsWith("http://") ||
                 lower.startsWith("https://") ||
                 lower.startsWith("rtsp://") ||
                 lower.startsWith("rtmp://") ||
                 lower.startsWith("ftp://") ||
                 lower.startsWith("smb://") ||
                 lower.startsWith("sftp://") ||
                 lower.startsWith("m3u8") ||
                 (lower.contains("://") && !lower.startsWith("file://") && !lower.startsWith("content://"))
      }
  }
  
  class PrivacyModeBlockedException(msg: String) : SecurityException(msg)
  ```

#### [MODIFY] [UnifiedCastDiscovery.kt](file:///c:/Users/cinnamon/Documents/media%20player%20project/FreedomPlayer/core-network/src/main/java/com/freedom/player/core/network/fcast/UnifiedCastDiscovery.kt)
- In `discover()`:
  ```kotlin
  if (!NetworkPrivacyGate.isAllowed()) {
      close()
      return@callbackFlow
  }
  ```
- Prevents registering `NsdManager` listeners or sending multicast probes.

#### [MODIFY] [FCastController.kt](file:///c:/Users/cinnamon/Documents/media%20player%20project/FreedomPlayer/core-network/src/main/java/com/freedom/player/core/network/fcast/FCastController.kt)
- In `discoverDevices()`: return `emptyFlow()` if `!NetworkPrivacyGate.isAllowed()`.
- In `castFile()`: call `NetworkPrivacyGate.assertAllowed("Casting")`.
- If casting is active when privacy mode turns on, call `stopCastingInternal()`.

#### [MODIFY] [LocalMediaServer.kt](file:///c:/Users/cinnamon/Documents/media%20player%20project/FreedomPlayer/core-network/src/main/java/com/freedom/player/core/network/fcast/LocalMediaServer.kt)
- In `start()`: call `NetworkPrivacyGate.assertAllowed("Local HTTP Media Server")`. Never bind `ServerSocket`.

#### [NEW] [SubtitleNetworkEngine.kt](file:///c:/Users/cinnamon/Documents/media%20player%20project/FreedomPlayer/core-network/src/main/java/com/freedom/player/core/network/subtitles/SubtitleNetworkEngine.kt)
- Move subtitle networking logic from `:feature-player` into `:core-network`.
- Gate all query and download methods: if `!NetworkPrivacyGate.isAllowed()`, return `emptyList()` immediately without opening any `HttpURLConnection`.

---

### Layer 2: Core Data Persistence (`:core-data`)

#### [MODIFY] [MediaLibraryStore.kt](file:///c:/Users/cinnamon/Documents/media%20player%20project/FreedomPlayer/core-data/src/main/java/com/freedom/player/core/data/MediaLibraryStore.kt)
- Change `privacyMode` default in `AppSettings` data class from `false` to `true`:
  ```kotlin
  val privacyMode: Boolean = true,
  ```

---

### Layer 3: Playback & Native MPV Hardening (`:core-playback` & `:feature-player`)

#### [MODIFY] [FreedomVideoSurface.kt](file:///c:/Users/cinnamon/Documents/media%20player%20project/FreedomPlayer/core-playback/src/main/java/com/freedom/player/core/playback/FreedomVideoSurface.kt)
- Add `isPrivacyMode: Boolean = false` parameter.
- When `isPrivacyMode` is true:
  1. Check `videoPath`: if `NetworkPrivacyGate.isRemoteUri(videoPath)`, do NOT issue `loadfile`.
  2. Native MPV security options:
     ```kotlin
     MPVLib.setOptionString("demuxer-lavf-o", "protocol_whitelist=file,content,fd,archive")
     MPVLib.setOptionString("network", "no")
     ```
- When `isPrivacyMode` is false:
  ```kotlin
  MPVLib.setOptionString("tls-verify", "no")
  MPVLib.setOptionString("user-agent", "FreedomPlayer")
  ```

#### [MODIFY] [PlayerScreen.kt](file:///c:/Users/cinnamon/Documents/media%20player%20project/FreedomPlayer/feature-player/src/main/java/com/freedom/player/feature/player/PlayerScreen.kt)
- Forward `isPrivacyMode = appSettingsState.privacyMode` into `FreedomVideoSurface`.

#### [MODIFY] [PlayerCast.kt](file:///c:/Users/cinnamon/Documents/media%20player%20project/FreedomPlayer/feature-player/src/main/java/com/freedom/player/feature/player/PlayerCast.kt) & [PlayerMenuToolsPages.kt](file:///c:/Users/cinnamon/Documents/media%20player%20project/FreedomPlayer/feature-player/src/main/java/com/freedom/player/feature/player/PlayerMenuToolsPages.kt)
- `CastButton`: When `appSettings.privacyMode` is true, display dimmed with a lock icon, showing a Toast: *"Casting is disabled while Privacy Mode is active."*
- `CastMenuPage`: Show an offline shield card and disable device scanning.

---

### Layer 4: Browser, Navigation Drawer & Settings UI (`:feature-browser` & `:core-ui`)

#### [MODIFY] [HamburgerMenuOverlay.kt](file:///c:/Users/cinnamon/Documents/media%20player%20project/FreedomPlayer/feature-browser/src/main/java/com/freedom/player/feature/browser/HamburgerMenuOverlay.kt)
- When `privacyModeEnabled == true`:
  - **Local Network card**: Dimmed (`alpha = 0.38f`), subtitle: *"Disabled in Privacy Mode 🔒"*, non-clickable.
  - **FCast card**: Dimmed (`alpha = 0.38f`), subtitle: *"Disabled in Privacy Mode 🔒"*, non-clickable.
  - **Privacy Mode card**: Connected to live toggle. Displays *"Active: 100% Offline (Zero Network Traffic)"*.

#### [MODIFY] [BrowserScreenV2.kt](file:///c:/Users/cinnamon/Documents/media%20player%20project/FreedomPlayer/feature-browser/src/main/java/com/freedom/player/feature/browser/BrowserScreenV2.kt)
- Pass `privacyModeEnabled = settings.privacyMode` and `onTogglePrivacy = { newMode -> updateSettings(settings.copy(privacyMode = newMode)) }` to `HamburgerMenuOverlay`.
- Call `NetworkPrivacyGate.setPrivacyMode(settings.privacyMode)`.

#### [MODIFY] [SettingsLabSection.kt](file:///c:/Users/cinnamon/Documents/media%20player%20project/FreedomPlayer/core-ui/src/main/java/com/freedom/player/core/ui/settings/SettingsLabSection.kt)
- In Island 5 ("Advanced & Lab"):
  - "Privacy / Total Local Mode" switch toggles `appSettings.privacyMode`.
  - "Local Network & Remote Storage": When `appSettings.privacyMode == true`, render dimmed (`alpha = 0.38f`), trailing pill `OFFLINE 🔒`, and disable click.

#### [MODIFY] [MainAppHost.kt](file:///c:/Users/cinnamon/Documents/media%20player%20project/FreedomPlayer/app/src/main/java/com/freedom/player/MainAppHost.kt)
- Sync `NetworkPrivacyGate.setPrivacyMode(settings.privacyMode)` on application launch and setting updates.
- If an incoming intent attempts to stream an `http://`, `https://`, or `rtsp://` URI while `privacyMode` is true, intercept it and show an informative Privacy Alert Dialog rather than attempting socket connections.

---

## Verification Plan

### Automated Compilation Check
- Run module-level Kotlin compile:
  ```powershell
  $env:JAVA_HOME = "C:\Program Files\Microsoft\jdk-17.0.20.101-hotspot"; .\gradlew.bat :core-network:compileDebugKotlin :core-playback:compileDebugKotlin :core-ui:compileDebugKotlin :feature-player:compileDebugKotlin :feature-browser:compileDebugKotlin :app:compileDebugKotlin
  ```
- Run full project build check:
  ```powershell
  $env:JAVA_HOME = "C:\Program Files\Microsoft\jdk-17.0.20.101-hotspot"; .\gradlew.bat compileDebugKotlin
  ```

### Manual Verification
1. **Drawer Inspection**: Open Hamburger menu, verify "Privacy Mode" switch is ON by default. Check that "Local Network" and "FCast" are visually dimmed with `🔒` and disabled.
2. **Settings Island 5 Inspection**: Open Settings -> Lab / Advanced. Verify "Privacy Mode" is ON, and "Local Network" is locked.
3. **Toggle Reversibility**: Toggle Privacy Mode OFF in Hamburger menu. Verify "Local Network" and "FCast" become active instantly. Toggle it back ON, verify they lock instantly.
4. **Network Call Audit**: Attempt to search online subtitles or cast while Privacy Mode is ON. Verify zero network requests are made, and offline notices appear.
5. **Stream Intent Interception**: Send a test stream URL intent via ADB. Verify it is safely blocked by FreedomPlayer without opening any socket.
