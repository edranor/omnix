# Contributing to Timbrix

First off, thank you for considering contributing to Timbrix! It's people like you that make Timbrix such a great tool for collectors.

## Contributor License Agreement (CLA)

Timbrix is open-sourced under the GPLv3 license. However, to distribute the official application on various platforms (like the Apple App Store), the project operates under a dual-licensing model. 

By submitting a Pull Request to this repository, you agree to grant the project maintainers a non-exclusive, irrevocable license to re-license your contributions under a proprietary/commercial license for official App Store distributions. You still retain the copyright to your own contributions and they remain available to the public under the GPLv3 in this repository.

*(Note: We are working on setting up an automated CLA bot. For now, by submitting a PR, you agree to these terms).*

## How to Contribute

1. Fork the repository and create your branch from `main`.
2. If you've added code that should be tested, add tests.
3. If you've changed APIs or features, update the `USER_GUIDE.md` and `README.md`.
4. Ensure the test suite passes.
5. Make sure your code follows the existing Kotlin styling.
6. Issue that pull request!

## Setting up the Development Environment

Timbrix is built with Kotlin Multiplatform.
- **Android**: Can be run via `./gradlew :androidApp:assembleDebug` or directly in Android Studio.
- **Desktop**: Can be run via `./gradlew :desktopApp:run` or IntelliJ IDEA.
- **iOS**: Requires a macOS environment. Open the `iosApp` directory in Xcode.

Please feel free to open an issue before starting work on a major feature to ensure it aligns with the project's roadmap in `TODO.md`.
