# Freedom Player

A modern, customizable Android video player built with Jetpack Compose and `libmpv`.

## Inspiration & My Honest View About This Project

This is the very first project of mine that has been successfully built.

I am not a technical person and I don't know how to write code. All I had was a crude idea, a lot of inspiration around me, depression, too much time, and AI agents like **Claude** and **Antigravity (Gemini)**.

This project was written entirely by **Claude** and **Gemini (Antigravity)** agents — not a single line of code was written by me. So this may either be an absolute dumpster fire or a useful mockup for others to build upon on their own.

> **Note of caution:** I didn't plan this entire project from the start. It became what it is through constant tinkering, back-and-forth changes, and iteration. Because it was written by AI agents, the codebase may not follow clean professional architecture or best practices. If you are a professional developer who prefers clean code, feel free to take the ideas and rebuild them your own way — no disrespect at all, only appreciation.

### Technical Insights
1. **Replicate & Share Player UIs:** This project was built with the intention of letting you replicate the player UI of many different players, build your own presets, use them extensively, and share them with others.
2. **Explore Settings:** Take a tour of the Settings page — you'll see just how much customization is possible.
3. **Layout Studio:** Each player UI component has visual, gesture, and state-aware dimensions that can all be customized individually. Open **Settings → Layout Studio** to shape everything the way you want.
4. **Super Button:** In the **YouTube** and **Pill YouTube** presets, the button in the right corner is not a simple button — you can swipe up, down, right, left, or tap it to trigger multiple customizable actions.

Please explore the app yourself, because there is too much built in here to put into words.

## Credits & Open-Source Gratitude

I have nothing but gratitude for the projects that inspired this app — some for visual design, and some whose ideas or components are used directly inside the project. Anyone who forks or takes inspiration from Freedom Player in the future, please pay respects to these projects — without them, this project is nothing:

1. **libmpv** — The heart and soul of the project; playback is built on it.
2. **Simple File Manager / Fossify File Manager** — Inspiration for the UI, folder screen, and layout elements.
3. **MX Player (classic)** — Major UI and gesture inspiration.
4. **Morphe** — Inspiration and ideas/components used in the project.
5. **Flow** — Design and UX inspiration.
6. **Grayjay & FUTO** — The casting subsystem is based on them, with many components and inspiration from their work.
7. **Next Player** — UI pattern reference and design inspiration.
8. **GOM Player** — Inspired how bookmarks were envisioned.
9. **YouTube** — Many UI and technical interactions admired and replicated.
10. **mpv-android** — Inspiration and core Android/mpv components.
11. **Jellyfin** — Inspired bringing network storage into the player.
12. **SMBJ** — SMB network folder support.
13. **OkHttp** — Network & WebDAV streaming.
14. **ZXing** (`zxing` & `zxing-android-embedded`) — QR code scanning and sharing.
15. **Jetpack Compose, AndroidX & Kotlin** — The foundation the entire app is built on.
16. **FFmpeg** (`libavcodec`) — Native video/audio decoding and frame thumbnailing alongside `libmpv`.
17. **FCast** — Open casting protocol used in the casting subsystem.
18. **Material Icons & Phosphor Icons** — Player and browser icon sets.
19. **Kotlinx Coroutines & Kotlinx Serialization** — Async tasks and JSON preset/settings storage.
20. **AndroidX DataStore, Security Crypto & ProfileInstaller** — Preferences, encrypted credential storage, and startup optimization.
21. **JUnit 4 & Robolectric** — Automated UI and unit testing.

I know I may have missed mentioning other projects or people — not because I forgot, but because the code was written by AI agents and I didn't always know every library or reference used under the hood. Standing on the shoulders of industry pioneers and real workers — my honest thanks to you all.

## Contributors

- **[@preetham2526-stack](https://github.com/preetham2526-stack)** — Creator, idea, design direction, testing, and presets
- **Claude (Anthropic)** — AI code contributor
- **Antigravity / Gemini (Google DeepMind)** — AI code contributor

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
