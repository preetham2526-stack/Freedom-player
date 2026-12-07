# Freedom Player

A modern, customizable Android video player built with Jetpack Compose and `libmpv`.

## Features

- **Hardware & Software Playback**: Powered by `libmpv` and FFmpeg (`arm64-v8a`, `armeabi-v7a`, `x86`, `x86_64`) with HDR tone-mapping and subtitle styling support.
- **Flexible Player Modes**: Fullscreen landscape, fullscreen portrait, split-screen portrait with chapters/queue, and docked miniplayer.
- **Visual Scene Picker & Seekbar**: Pull-up filmstrip carousel, floating scrub thumbnail preview, customizable seekbar styles, and fine scrubbing.
- **Layout Studio**: Customizable pill designer, acrylic/frost styling, quick actions, and live preview presets.
- **Local & Network Storage**: Local media browser plus SMB/WebDAV network storage browsing and streaming.
- **Smart Resume & Privacy**: Configurable resume playback behavior, watch history, and privacy controls.

## Requirements

- Android 7.0 (API 24) or higher
- JDK 17 & Android SDK (compileSdk 34, targetSdk 34) to build from source

## Project Structure

The Gradle project lives in [`FreedomPlayer/`](FreedomPlayer/):

- `:app` — Application entry point, navigation host, and release packaging
- `:core-ui` — Shared Jetpack Compose components, themes, and Layout Studio UI
- `:core-playback` — `libmpv` integration, video surface, and thumbnail extraction
- `:core-data` — Settings, presets, watch state, and backup/restore
- `:core-network` — Network & streaming utilities
- `:feature-browser` — Local media & folder browser
- `:feature-player` — Video player UI, gestures, filmstrip, and dialogs
- `:feature-network-storage` — SMB/WebDAV client & remote directory browser

## Building from Source

```bash
cd FreedomPlayer
./gradlew :app:assembleDebug
```

For release builds, `:app` checks for `FreedomPlayer/keystore.properties` (with `storeFile`, `storePassword`, `keyAlias`, and `keyPassword`). If absent, it falls back to debug signing so contributors can build without a private keystore.

## Running Unit Tests

```bash
cd FreedomPlayer
./gradlew :feature-player:testDebugUnitTest
```

## Bonus Presets

Extra community/custom layouts you can import into **Layout Studio**:

- [Modern MX Player](presets/modern_mxplayer.json) — Frameless header with YouTube HUD capsule pills
- [Frosted Slab Good Pill](presets/frosted_slab_good_pill.json) — Frosted glass header & translucent pill styling
- [Oppo MX 184](presets/oppo_mx_184.json) — Classic MX-style thick seekbar with glass header buttons
- [Reputation](presets/reputation.json) — Smoked obsidian capsule pills with frameless header

### How to import a preset
1. Download any `.json` file above from the [`presets/`](presets/) folder.
2. Open **Freedom Player** $\rightarrow$ **Settings** $\rightarrow$ **Layout Studio** $\rightarrow$ **Import**, and select/paste the file.

## License

Licensed under the [GNU General Public License v3.0](LICENSE).
