## [5.5.36] - 2026-12-19

### Fixed
- Preserves Lottie Exclude Merge Paths during Telegram export preparation instead of approximating the operation as an even-odd fill.

## [5.5.35] - 2026-12-18

### Fixed
- Removes visually redundant Merge Paths operations during Telegram export, while retaining multi-path Boolean operations that still require exact geometry.
- Calculates export bounds from visible track-matted geometry so hidden overflow does not shift or rescale the visible artwork.
- Preserves each contour's individual Exclude flag through Alight Motion XML import/export.
- Improves TGS runtime regression diagnostics when a project cannot be opened by the renderer.

## [5.5.34] - 2026-12-18

### Fixed
- Preserve radial gradient type for imported Gradient Fill and Gradient Stroke instead of silently converting them to linear gradients.
- Preserve split-dimension X/Y animation tracks for imported layer positions and pivots, and evaluate split-dimension anchors when composing transforms.
- Add import and renderer regression tests for radial paints and split-dimension transforms.

## [5.5.33] - 2026-12-18

### Fixed
- Isolate each imported TGS alpha and inverted-alpha track-matte source with its target layer, so later masks no longer erase unrelated earlier layers or the rest of the canvas.
- Apply the matte over the full active clip, including transparent pixels outside the matte geometry.
- Add native renderer and Android runtime regression coverage for multiple independent matte pairs.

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
