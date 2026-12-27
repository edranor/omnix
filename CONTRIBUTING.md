# Contributing to Omnix

First off, thank you for considering contributing to Omnix. It's people like you that make Omnix such a great tool for collectors.

## Contributor License Agreement (CLA)

Omnix is open-sourced under the GPLv3 license. However, to distribute the official application on various platforms (like the Apple App Store), the project operates under a dual-licensing model. 

By submitting a Pull Request to this repository, you agree to grant the project maintainers a non-exclusive, irrevocable license to re-license your contributions under a proprietary/commercial license for official App Store distributions. You still retain the copyright to your own contributions and they remain available to the public under the GPLv3 in this repository.

*(Note: We are working on setting up an automated CLA bot. For now, by submitting a PR, you agree to these terms).*

## How to Contribute

1. Fork the repository and create your branch from `master`.
2. Follow Clean Architecture principles:
   - Keep headless domain models, SQLDelight schemas, repositories, and `WarehouseEngine` logic in `:omnix-core` with zero Compose dependencies.
   - Expose domain repository interfaces in `domain.repository` and route warehouse access through `WarehouseEngine` rather than injecting `OmnixDatabase` into `:shared` UI.
   - Decouple business logic and data mapping from ViewModels into dedicated Domain Use Cases.
3. **Strict Unit Testing Requirement**: Whenever you add a feature or fix a data transformation, parsing, or business logic bug, you MUST write or update a corresponding unit test to lock behavior in place.
4. Ensure the test suite passes (`./gradlew :omnix-core:jvmTest :shared:jvmTest :desktopApp:test`).
5. Ensure code styling and static analysis pass (`./gradlew ktlintCheck detekt` or `./gradlew ktlintFormat`).
6. If you've changed APIs, architecture, or features, update `README.md`, `docs/DEVELOPER_GUIDE.md`, `docs/USER_GUIDE.md`, and `docs/ADVANCED_USER_GUIDE.md`.
7. Issue that pull request.

## Setting up the Development Environment

Omnix is built with Kotlin Multiplatform.
- **Android**: Can be run via `./gradlew :androidApp:assembleDebug` (or flavor-specific tasks `./gradlew :androidApp:assembleFullDebug` and `./gradlew :androidApp:assembleCompanionDebug`) or directly in Android Studio.
- **Desktop**: Can be run via `./gradlew :desktopApp:run` or IntelliJ IDEA.
- **iOS**: Requires a macOS environment. Open the `iosApp` directory in Xcode.
- **Running Tests**: Run `./gradlew :omnix-core:jvmTest :shared:jvmTest :desktopApp:test` (or `./gradlew check`).
- **Code Style & Formatting**: Run `./gradlew ktlintFormat` to reformat code and `./gradlew detekt` for static analysis.

Please feel free to open an issue before starting work on a major feature to ensure it aligns with the project's roadmap in `TODO.md`.
