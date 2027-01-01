## [5.5.67] - 2027-01-01

### Fixed
- SVG files picked without an extension in their address are imported as shapes.

## [5.5.66] - 2026-12-31

### Fixed
- TGS export flattens plain nested scenes, keeps parent animation and compacts large files earlier.

## [5.5.65] - 2026-12-30

### Fixed
- TGS nested layers are no longer clipped and separate X and Y positions are kept.

## [5.5.64] - 2026-12-30

### Fixed
- TGS layers without a position no longer move to the canvas centre.

## [5.5.63] - 2026-12-30

### Fixed
- TGS track mattes only cut their own layer instead of hiding everything below.

## [5.5.62] - 2026-12-29

### Fixed
- Repeated TGS exports keep the .tgs extension at the end of the file name.

## [5.5.61] - 2026-12-29

### Fixed
- TGS export writes composition sizes and whole frame numbers and drops the private matte key.

## [5.5.60] - 2026-12-29

### Fixed
- TGS layer-level Trim Paths, group anchors, children of nested layers and unsupported-feature errors with layer and frame.

## [5.5.59] - 2026-12-28

### Changed
- TGS export writes gradient strokes as solid strokes, compacts large files, keeps the original size of overflowing art and turns Drawing Progress into Trim Paths.

## [5.5.58] - 2026-12-28

### Fixed
- Fits Telegram TGS artwork to the full 512×512 canvas without an artificial 8 px inset, preserving more of the original composition.

## [5.5.57] - 2026-12-27

### Added
- Adds Alpha Inverted, Luma and Luma Inverted Track Matte modes to the Blending panel and native renderer.

### Changed
- Labels the existing Mask mode as Alpha Matte while preserving Exclude as a separate mode.

## [5.5.56] - 2026-12-27

### Fixed
- Radial gradients in delayed nested scenes, shapes with several paths, trim path order and empty parent layers from TGS files.

## [5.5.55] - 2026-12-26

### Fixed
- Layers inside nested TGS scenes stay where they belong.

## [5.5.54] - 2026-12-26

### Fixed
- TGS holes and shapes inside subgroups are kept, and radial gradients stay circular.

## [5.5.53] - 2026-12-26

### Fixed
- Nested scenes keep their start time on TGS export.

## [5.5.52] - 2026-12-25

### Fixed
- TGS import keeps gradient type and static or animated start and end points instead of resetting them.
- Layer masks that cannot be kept are now reported on import instead of being dropped silently.

## [5.5.51] - 2026-12-25

### Fixed
- Correct the TGS Motion palette identifier while preserving its display name.
- Align release APK filenames with the updater and release asset naming contract.

## [5.5.50] - 2026-12-23

### Fixed
- Preserve source contours when unsupported Boolean merge-path operations cannot be represented losslessly, and report the fidelity limitation instead of aborting the containing layer.
- Consolidate TGS regression checks, engine tests, APK build, permanent-key signing, signature verification, and release publication into one Actions job.

## [5.5.49] - 2026-12-23

### Improved
- Speeds up CI builds by reusing compatible Gradle dependencies and the pinned Skia/GN build output without skipping compilation, tests, or release-signature verification.

## [5.5.47] - 2026-12-23

### Fixed
- Removes a source comment that violated the repository's comment-free source check; retains the original TGS comparison implementation and tests.

## [5.5.46] - 2026-12-23

### Added
- Adds source TGS comparison to Project Diagnostics: select the original `.tgs`/Lottie JSON and compare source layers against imported native layers by ID, name, or fallback index.
- Reports unmatched/missing layers and model-level differences in position, pivot, scale, rotation, opacity, and layer timing; includes comparison details in copyable/exportable TXT and JSON reports.
- Adds regression tests for transform, opacity, timing, and missing-layer comparisons.
- Explicitly documents that this comparison does not yet verify animated curve equivalence, parent-composed world transforms, geometry/effects, or final pixel rendering.

## [5.5.45] - 2026-12-23

### Added
- Expands Project Diagnostics with root/nested layer counts, nesting depth, XML node inventory, media/paint/gradient counts, per-layer keyframe times, timing-range warnings, and model-evaluated transform/opacity samples at start, midpoint, and end.
- Keeps diagnostics read-only and explicitly distinguishes model sampling from pixel-level renderer validation and original-source comparison.

## [5.5.44] - 2026-12-23

### Added
- Adds the read-only TGS Project Inspector with copyable TXT/JSON reports and file export.

## [5.5.42] - 2026-12-22

### Fixed
- Keep Telegram TGS imports in the existing TGS Motion editor interface; no separate editor screen is introduced.

## [5.5.32] - 2026-12-17

### Fixed
- Preserves outgoing keyframe values and temporal easing for animated Gradient Fill/Stroke stops, solid paint colors, stroke widths, and transform properties through XML round-trips.
- Recognizes TGS Studio parent-transform, Lottie transform, gradient-stop, and blend metadata during import diagnostics.

## [5.5.31] - 2026-12-17

### Fixed
- Preserves animated Lottie Gradient Fill and Gradient Stroke color-stop keyframes through the TGS-to-Alight-Motion XML bridge.
- Preserves animated solid Fill/Stroke colors and Stroke widths through keyframed XML style layers.
- Retains original non-centered layer pivots for Lottie-origin embedded scenes, preventing double pivot compensation and shifted artwork.

## [5.5.30] - 2026-12-17

### Fixed
- Keeps TGS imports available when individual layers or drawable elements cannot be represented by the editable XML bridge, and reports fidelity losses as import warnings.
- Reports unsupported Lottie Boolean merge-path operations instead of treating retained source paths as an exact Boolean conversion.

## [5.5.29] - 2026-12-16

### Fixed
- Clips exported root and precomposition layer ranges to their containing composition while retaining all keyframes, including keys on timing boundaries.

## [5.5.28] - 2026-12-16

### Fixed
- Shows Telegram TGS validation failures and the exact unsupported feature in both mobile and desktop export screens before an invalid file can be written.
- Retains the existing sample-import safeguards for nested layers, paint opacity, gradients, timeline clipping, canvas bounds, and Telegram compatibility.

## [5.5.27] - 2026-12-16

### Fixed
- Clips imported TGS layer timing to the visible parent-composition range while preserving sampled transform and path animation at the clipped in-point.
- Fits animated artwork to Telegram's 512×512 canvas using frame-sampled geometry, parent/precomposition transforms, and stroke extents.
- Rejects Telegram-prohibited gradient strokes and active merge-path operators instead of silently producing files that Telegram may not display.
- Verifies that TGS-to-XML import preserves all source layers and drawable canvas content before passing the project to the native editor.

## [5.5.26] - 2026-12-16

### Fixed
- Preserves Lottie Exclude Intersections when Boolean paths are nested inside transformed shape groups.
- Preserves alpha, inverted-alpha, luma and inverted-luma track matte source/target relationships through TGS/XML conversion.
- Aligns non-zero composition in-points, nested shape-scene offsets and precomposition source frames with the visible project timeline.

## [5.5.25] - 2026-12-15

### Fixed
- Preserves Lottie Exclude Intersections as compound even-odd contours through native XML import/export and rendering.
- Preserves precomposition source-frame offsets and time stretch when converting nested timelines.
- Keeps parented layer anchor/position transforms stable and retains linear interpolation when clipping keyframe windows.

## [5.5.24] - 2026-12-15
- Preserve oversized and long source compositions inside a Telegram-compliant 512×512, three-second root precomposition.
- Preserve nested composition durations and transform keyframe easing/hold behavior across import and export.

# Changelog

All notable changes to TGS Motion are listed here, newest first. The format follows
[Keep a Changelog](https://keepachangelog.com/en/1.1.0/), and versions use `major.minor.patch`.

Versions before 2.0.0 were never published or numbered. The entry for 1.0.0 stands for the feature set as it stood on
2026-10-12.

## [Unreleased]

## [5.5.23] - 2026-12-15

### Fixed
- Preserves imported solid Fill and Stroke colors as canonical ARGB values, including their independent opacity.
- Retains gradient stops and nested shape-group transforms and positions during TGS import and editable project conversion.
- Aligns the TGS Studio Android module with the host AGP 9 Kotlin plugin configuration.

## [5.5.22] - 2026-12-15

### Fixed
- Preserves solid Fill and Stroke colors as editable ARGB properties instead of exporting raw channel vectors.
- Preserves independent Fill, Stroke and Gradient opacity as editable layer properties, including animated opacity.
- Keeps gradient stop data and gradient coordinates intact while importing nested shape groups.
- Applies nested group transforms and primitive-local positions before creating editable geometry, preventing imported layers from drifting outside the composition.
- Adds importer/exporter regression coverage for solid colors, gradient stops, independent paint opacity and nested shape transforms.

## [5.5.21] - 2026-12-15

### Fixed
- Starts the preview renderer with OpenGL on Adreno 610 devices, avoiding the black canvas produced by unsupported Vulkan initialization.
- Keeps the preview renderer responsive when the native render thread is still processing a frame as the Android surface is detached.
- Adds regression tests for Adreno 610 backend selection and asynchronous surface teardown.
