# Changelog

All notable changes to TGS Motion are listed here, newest first. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and versions use `major.minor.patch`.

Versions before 2.0.0 were never published or numbered. The entry for 1.0.0 stands for the feature set as it stood on
2026-10-12.

## [Unreleased]

## [5.5.42] - 2026-12-22

### Fixed
- Keep TGS imports inside the existing TGS Motion editor flow; remove the separate native editor screen.


## [5.5.41] - 2026-12-22

### Added
- Open Telegram TGS files directly in the native TGS editor path, bypassing project-XML conversion for TGS import.
- Persist editable native documents as compressed TGS files and render previews from the original TGS document.

## [5.5.40] - 2026-12-22

### Fixed
- Restore the repository's Kotlin 2.5.0 compiler toolchain after the temporary engine-module plugin pin caused Android compilation errors.

## [5.5.39] - 2026-12-22

### Fixed
- Preserve the source duration of nested Lottie precompositions during TGS import conversion instead of forcing every embedded scene to three seconds.

## [5.5.38] - 2026-12-22

### Added
- Expands the native TGS editing session API with layer transforms, visibility, opacity, timing and playhead operations while retaining the existing TGS Motion interface.


