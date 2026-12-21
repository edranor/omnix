# Changelog

All notable changes to Omnix will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.0.1] - 2026-12-21

### Added
- **External Image Drag-and-Drop on Item Details**: Drag and drop external image files directly onto the Item Details screen (with visual drop-target border feedback) to attach them to the item.
- **Generic Stamp CSV Importer Template**: Added a reusable QuickJS custom importer script (`tools/custom_stamp_csv_importer.js`) with unit tests (`CustomQuickJsImporterTest`) for importing stamp catalogs from generic CSV files.
- **Apple Distribution & Signing Setup**: Added macOS code signing and notarization configuration to `desktopApp/build.gradle.kts`, and prepared iOS App Store metadata including `PrivacyInfo.xcprivacy` and `Info.plist` updates.

### Changed
- **Documentation & Assets**: Added release download links and YouTube overview walkthrough link to `README.md`, updated `docs/USER_GUIDE.md` and `docs/ADVANCED_USER_GUIDE.md`, and removed unused video PNG assets from `docs/assets/`.

### Fixed
- **Clipper Queue Navigation Sync**: Synchronized `ItemDetailsViewModel` with `ActiveItemTracker` queue step events so stepping Next/Prev in the browser clipper queue automatically loads the corresponding item on the Item Details screen.
- **Desktop Gradle Configuration Cache**: Opted macOS notarization tasks (`AbstractNotarizationTask`) out of the Gradle configuration cache to prevent build failures.

## [1.0.0] - 2026-12-18

Initial stable release of Omnix.

[1.0.1]: https://github.com/edranor/omnix/compare/v1.0.0...v1.0.1
[1.0.0]: https://github.com/edranor/omnix/releases/tag/v1.0.0
