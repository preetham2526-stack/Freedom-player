# Freedom Player

A modern, customizable Android video player built with Jetpack Compose and `libmpv`.

[![License: GPL v3](https://img.shields.io/badge/License-GPLv3-blue.svg)](LICENSE)
[![Android API](https://img.shields.io/badge/API-24%2B-brightgreen.svg)](https://developer.android.com/about/versions/nougat)
[![Kotlin](https://img.shields.io/badge/Kotlin-1.9-purple.svg)](https://kotlinlang.org)
[![Latest Release](https://img.shields.io/github/v/release/preetham2526-stack/Freedom-player?label=Download%20APK)](https://github.com/preetham2526-stack/Freedom-player/releases)

## Installation

Download the latest signed APK from [**GitHub Releases**](https://github.com/preetham2526-stack/Freedom-player/releases) (universal APK supporting `arm64-v8a`, `armeabi-v7a`, `x86`, and `x86_64`).

## Web Layout Studio

Design and export custom player layouts right in your browser using the [**Web Layout Studio**](https://preetham2526-stack.github.io/Freedom-player/) (built from [`layout-studio-web/`](layout-studio-web/)), then import your `.json` or `FPLAYER-LAYOUT:v1:...` code into the Android app!

## Inspiration & My Honest View About This Project

This is the very first project of mine which has been successfully done.

I'm not a technical person and don't rightfully have knowledge of anything. All I had was a crude idea, many handwritten drawings, plans, and screenshots, a lot of inspiration around me, depression, too much time, and agents like **Claude** and **Antigravity (Gemini)**.

This project is written entirely by **Claude** and **Gemini (Antigravity)** agents — not a single line of code is written by me (I'm not capable of it). So this may be an absolute dumpster fire or a mockup for others to create on their own.

I went through around 400 builds polishing the features back and forth — since I don't have a technical mind, brute-forcing through trial and error was my only way through. I still know many things need improvement under the hood that I don't understand myself, and it needs better minds to look at it.

> **Note of caution:** I didn't plan this project entirely from the start — it became what it is now because of constant tinkering, back-and-forth changing, hacking, etc., so the codebase may be absolute garbage for professionals who write good code.
>
> I apologize to professionals if I offended them by this project. Because AI has written it, the entire thing may be in a schizophrenic state where it works, but not cleanly or without good safety measures.
>
> Anyone who is highly critical about the project, please try to avoid it or write on your own to replicate the things I have done (not disrespecting you, instead appreciating you).

### Technical Insights
1. This project was built with the intention to replicate the player UI of many projects, so you can build presets yourself, use them extensively, and share them with others.
2. Please take a tour of the **Settings** page — you will see how much customization is possible.
3. My view is that each player UI component has visual, gesture, and state-aware dimensions, and all of them can be changed individually. Please go to the **Layout Studio** page in Settings, which gives you exactly what you want.
4. **Super Button:** In the **YouTube** layout and **Pill YouTube** preset in the right corner, it's not a simple button — you can swipe up, down, right, left, or touch it; it can do multiple things, and you can customize it however you want.

Please explore the project yourself, because I'm just lost for words to explain how to describe all the things built.

## Credits & Open-Source Gratitude

I have nothing but gratitude for the projects that inspired this app — some for visual design, and some whose ideas or components are used directly inside the project. Anyone who forks or takes inspiration from Freedom Player in the future, please pay respects to these projects — without them, this project is nothing:

1. **[libmpv](https://mpv.io/)** — The heart and soul of the project; playback is built on it.
2. **[KDE](https://kde.org/)** — Inspired creating Layout Studio; particularly inspired by how icons are added into the taskbar and many other customization ideas drawn from it.
3. **[NewPipe](https://github.com/TeamNewPipe/NewPipe)** — The drop-down chevron token is particularly inspired by it, along with many components and layout elements.
4. **[Musicolet (by Krosbits)](https://krosbits.in/musicolet/)** — Inspired how notifications are handled and modified, and part of Layout Studio was also inspired by it.
5. **[Simple File Manager / Fossify File Manager](https://github.com/FossifyOrg/File-Manager)** — Inspiration for the UI, folder screen, and layout elements.
6. **MX Player (classic)** — Major UI and gesture inspiration.
7. **[Morphe](https://github.com/MorpheApp)** — Inspiration and ideas/components used in the project.
8. **[Flow](https://github.com/Flow-Tube/Flow)** — Design and UX inspiration.
9. **[Grayjay](https://github.com/futo-org/grayjay-android) & [FUTO](https://futo.org/)** — The casting subsystem is based on them, with many components and inspiration from their work.
10. **[Next Player](https://github.com/anilbeesetti/nextplayer)** — UI pattern reference and design inspiration.
11. **GOM Player** — Inspired how bookmarks were envisioned.
12. **YouTube** — Many UI and technical interactions admired and replicated.
13. **[mpv-android](https://github.com/mpv-android/mpv-android)** — Inspiration and core Android/mpv components.
14. **[Jellyfin](https://jellyfin.org/)** — Inspired bringing network storage into the player.
15. **[SMBJ](https://github.com/hierynomus/smbj)** — SMB network folder support.
16. **[OkHttp](https://github.com/square/okhttp)** — Network & WebDAV streaming.
17. **[ZXing](https://github.com/zxing/zxing)** (`zxing` & `zxing-android-embedded`) — QR code scanning and sharing.
18. **[Jetpack Compose](https://developer.android.com/compose), [AndroidX](https://developer.android.com/jetpack/androidx) & [Kotlin](https://kotlinlang.org/)** — The foundation the entire app is built on.
19. **[FFmpeg](https://ffmpeg.org/)** (`libavcodec`) — Native video/audio decoding and frame thumbnailing alongside `libmpv`.
20. **[FCast](https://github.com/futo-org/fcast)** — Open casting protocol used in the casting subsystem.
21. **[Material Icons](https://fonts.google.com/icons) & [Phosphor Icons](https://phosphoricons.com/)** — Player and browser icon sets.
22. **Kotlinx Coroutines & Kotlinx Serialization** — Async tasks and JSON preset/settings storage.
23. **AndroidX DataStore, Security Crypto & ProfileInstaller** — Preferences, encrypted credential storage, and startup optimization.
24. **[JUnit 4](https://junit.org/junit4/) & [Robolectric](https://robolectric.org/)** — Automated UI and unit testing.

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

## Bundled & Bonus Presets

All 7 built-in and pre-seeded **Layout Studio** presets are also available as standalone `.json` files for sharing or Web Layout Studio import:

- [Youtube PILL (Default)](presets/youtube_pill.json) — Modern capsule pills, frameless swipe HUDs, and balanced YouTube-style controls
- [Youtube Clean](presets/youtube_clean.json) — Sleek open YouTube layout with signature crimson seekbar and minimal clutter
- [Legacy MX Player](presets/legacy_mx_player.json) — Classic MX-inspired layout with thick blue seekbar and full system bars
- [Modern MX Player](presets/modern_mx_player.json) — Refreshed frameless MX layout with `mpv-android` seekbar and full system bars
- [Eno](presets/eno.json) — Minimal frosted smoked-obsidian layout with warm seekbar and Morphe vertical HUD
- [Apple Pill](presets/apple_pill.json) — Thin frosted Apple-style capsule pills, capsule-groove seekbar, and iOS pill HUD
- [Reputation](presets/reputation.json) — Acrylic smoked capsule pills, capsule-groove seekbar, and iOS pill HUD

### How to import a preset
1. Download any `.json` file above from the [`presets/`](presets/) folder.
2. Open **Freedom Player** $\rightarrow$ **Settings** $\rightarrow$ **Layout Studio** $\rightarrow$ **Import**, and select/paste the file.

## License

Licensed under the [GNU General Public License v3.0](LICENSE).
