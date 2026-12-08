# Contributing to Freedom Player

Thank you for checking out **Freedom Player**! Contributions, bug reports, code reviews, and custom Layout Studio presets are all welcome.

## Reporting Bugs & Requesting Features
- Use the [Bug Report](.github/ISSUE_TEMPLATE/bug_report.md) or [Feature Request](.github/ISSUE_TEMPLATE/feature_request.md) templates when opening an issue.
- Please include your **app version** and **Android version** so issues are easier to reproduce.

## Contributing Code
1. Fork the repository and create a branch from `main`.
2. Open the Android project in [`FreedomPlayer/`](FreedomPlayer/).
3. Run the unit tests before submitting a Pull Request:
   ```bash
   cd FreedomPlayer
   ./gradlew :feature-player:testDebugUnitTest
   ```
4. Keep pull requests focused and include a short description of what changed and why.

## Sharing Custom Layout Studio Presets
Want to share a layout you built in **Settings → Player UI → Layout Studio**?
1. Export your preset as a `.json` file (`Share File (.json)`).
2. Add it to the [`presets/`](presets/) folder and link it in [`README.md`](README.md), then open a Pull Request!
