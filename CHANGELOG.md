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
- Starts the preview renderer with OpenGL on Adreno 610 devices, avoiding the black canvas produced by the unproven Vulkan/Graphite path.

## [5.5.20] - 2026-12-15

### Fixed
- Makes preview-surface teardown asynchronous so closing complex projects cannot block Android's UI thread while the render engine finishes detaching.

## [5.5.19] - 2026-12-14

### Fixed
- Caps parallel GIF and image-sequence frame encoding to a conservative, live heap budget, reducing peak memory pressure on large exports.

## [5.5.18] - 2026-12-14

### Fixed
- Preserves every Lottie gradient color and opacity stop during TGS import instead of truncating complex gradients to nine stops.

## [5.5.17] - 2026-12-14

### Fixed
- Reduces peak memory during large XML project imports by replacing recursive parsing with iterative tree construction and avoiding empty text buffers.
- Enables the Android large heap for complex multi-layer projects to avoid the observed 256 MB heap ceiling.
- Clips imported timeline bars to the composition duration without altering original layer timing.
- Rounds Lottie RGB and alpha channels consistently when converting solid and gradient colors to native XML.

## [5.5.16] - 2026-12-13

### Fixed
- Removes private XML round-trip snapshots from Telegram TGS output and safely reduces redundant linear path-morph samples to keep exports compact.
- Streams JSON directly into gzip and reuses the encoded byte count during validation to reduce export memory and CPU overhead.
- Preserves imported Lottie parent-anchor and nested parent-transform semantics without changing native project parenting.

## [5.5.15] - 2026-12-13

### Fixed
- Preserves Lottie parent-anchor semantics during TGS import so child layers remain positioned relative to their original parent pivots.
- Keeps the existing native-project parenting behavior unchanged while applying the Lottie transform convention only to imported TGS layers.

## [5.5.14] - 2026-12-12

### Fixed
- Preserves the source frame rate, full composition duration and per-layer timing when importing Telegram TGS files, restoring timeline bars and playback across the complete animation.
- Applies primitive shape positions and nested group transforms during import so rectangles, ellipses, stars and polygons retain their relative placement.
- Retains up to nine gradient color and alpha stops through native rendering, editing and TGS export.

## [5.5.13] - 2026-12-12

### Fixed
- Restores nested and animated Lottie vector paths during TGS import, so editable Bezier geometry is retained instead of producing empty layers.
- Applies nested shape-group transforms and parent-layer transforms in the native renderer; preserves layer visibility and compositing order.
- Release publishing now requires a permanent keystore and verifies the APK certificate fingerprint, package, version and ARM64 native libraries before upload.

## [5.5.12] - 2026-12-12

### Fixed
- Restores native rectangle, ellipse, rounded-rectangle, star and polygon geometry during TGS import so supported shape layers render on the canvas and produce project previews.
- Replaces the remaining visible legacy app title in the desktop-style menu header with TGS Motion.

## [5.5.10] - 2026-12-11

### Added
- Integrates the TGS Studio editing engine into TGS Motion for native Telegram TGS project editing and export.

### Fixed
- Release packaging now produces an installable ARM64 APK and verifies its APK signature before publishing.

## [5.5.11] - 2026-12-12

### Fixed
- Corrects release metadata and effect-release catalog entries so source checks match the shipped app version.
- Replaces the last visible AbsentMotion title on the Home screen with TGS Motion.
- Aligns the Community release URL test with the configured repository owner.
- Keeps direct APK publication restricted to the release branch and derives the release label from version metadata.

## [5.5.9] - 2026-12-11

### Added
- TGS Motion branding throughout the app. The Home screen now documents Telegram TGS import, native project editing and Telegram TGS export in the What's New panel.
- Direct GitHub Release publishing for the signed, signature-verified ARM64 APK; source checks and unit tests remain an independent job.

### Fixed
- Kotlin/AGP build compatibility, the TGS interop module's duplicate Kotlin plugin, missing TGS translations and the stale parity entry.

## [5.5.7] - 2026-12-11

### Added
- Import Telegram TGS from the Home screen, edit it in TGS Motion's native canvas, layer manager, timeline, properties, effects and keyframes, then export Telegram TGS from the Export screen.

## [5.5.4] - 2026-12-07

### Added
- Beat Link: select an audio clip and link its beats (All, Bass, Mids or Treble) to another layer's Size, Rotation or Position, with optional bookmarks on the beats; the link is kept with the project, Unlink removes only its keyframes and bookmarks and brings the old value back, and Unmark beats removes every link of the clip. Contributed by [krutkrutaya](https://github.com/krutkrutaya) (#66).
- Loop: a keyframed property repeats its animation 2 to 8 times as Repeat or Ping-Pong, with an optional pause between cycles and an elastic settle; one Undo brings the original keys back. Contributed by [krutkrutaya](https://github.com/krutkrutaya) (#67).
- Shapes: Star 4, 6, 8 and 12, Pentagon, Octagon, Decagon, a polygon triangle and Multifoil 3, 6 and 12 in the shape library. Contributed by [krutkrutaya](https://github.com/krutkrutaya) (#70).
- Windows: Hardware interpolation on NVIDIA RTX cards (20 series or newer) with NVIDIA's NvOFFRUC library installed: the GPU adds a frame between each pair, so a 30 fps project becomes a 60 fps file without rendering twice as many frames. Contributed by [krutkrutaya](https://github.com/krutkrutaya) (#77, FFamp #1).
- Light Sweep effect (Drawing): a soft band of light sweeps across the layer over and over, with Angle, Width, Softness and Intensity. Contributed by [krutkrutaya](https://github.com/krutkrutaya) (#78).
- Bone Dynamics for rigged models in the Pose panel: Bake writes a damped spring (stiffness, damping, delay) on a bone axis, and Live makes unkeyed bones such as hair and tails trail their parents, giving the same pose for the same time whether the project is played, scrubbed or exported. Contributed by [krutkrutaya](https://github.com/krutkrutaya) (#71).
- Live loop: a keyframed property can repeat or ping-pong while it plays (Live and Off in the Loop sheet), without copying keyframes; Motion Blur and the shown value follow the loop. Contributed by [krutkrutaya](https://github.com/krutkrutaya) (#80).
- The Loop sheet also loops keyframed effect settings (mesh, physics, 3D and others). Contributed by [krutkrutaya](https://github.com/krutkrutaya) (#75).
- Cyclic easing has Repeat and Ping-Pong buttons on the graph. Contributed by [krutkrutaya](https://github.com/krutkrutaya) (#74).
- Backup to WebDAV: Settings > Backup can upload the full backup to a WebDAV folder (Nextcloud, ownCloud, Box and others); the password is never stored. Contributed by [krutkrutaya](https://github.com/krutkrutaya) (#76).
- Bump Map 2: six built-in surfaces (canvas, crumpled leather, cracked earth, rough plaster, wood planks, stucco wall), colouring (black, the layer's colour or a chosen colour), texture scale, stretch, angle, crop and mirror, and full lighting (direction, depth, intensity, shine, specular, ambient, light and shine colours). It can also take its bumps from the layer's own brightness. Alight Motion's Bump Map imports with every setting. The textures are TGS Motion's own.

### Fixed
- Computers: the timeline's bottom scrollbar can be dragged with the mouse. Contributed by [krutkrutaya](https://github.com/krutkrutaya) (from #73).
- Big projects with hundreds of layers, pictures and SVGs open again (they could close the app since 5.5.1).
- iPhone and iPad: the app no longer freezes when the + menu opens or when the photo library changes, frees memory when iOS warns that it is low, and no longer closes on phones set to languages that write decimals with a comma.
- Ease opens when the playhead is outside the keyframes, and says which tab holds them when they are on another one.
- Export page: measuring the file size no longer makes the page stutter.
- Motion Blur blurs only the layer's own movement (position, scale, rotation, parents and moving effects such as Auto Shake), like Alight Motion: movement inside a group, a moving Transform effect and other animated settings are no longer blurred. Groups and layers that do not move are drawn once instead of once per blur sample, so heavy projects render much faster (an imported Alight project with many blurred groups exports about 2.7 times faster).
- Alight import: Radial Wipe with an offset of 90 or 270 degrees showed the opposite part of the layer.
- Big projects with many effects inside groups (for example Edge Glow on shapes in large Alight groups) no longer run out of memory while playing or exporting: the engine sends its GPU work in smaller parts and waits for the GPU now and then, also inside groups, and effects in a group work only on the part of the group you can see. Edge Glow is also faster.
- Export page: on very heavy projects it no longer encodes a long sample in the background to guess the file size (which made scrolling lag and could run out of memory); it estimates the size from the settings instead when sampling would take too long.
- Alight import: a font the creator imported in Alight (such as cinzel_bold.ttf) is taken from Google Fonts when it has the same name, instead of being reported as not installed.
- Alight import looks closer to Alight Motion for many effect settings (measured against Alight's own exports, average match up from 34.2 to 36.7 dB over 109 settings): Edge Glow with Blend above 1 draws clean thick outlines, Glow Scan keeps its white outline, Soft Glow's boosted highlights wash out instead of turning saturated, Pixelate in screen space lines its cells up with the frame, Gradient Overlay without a saved opacity uses Alight's 75%, two-way Radial Wipe feathers both edges, Four Color Gradient blends like Alight at high Blend, Chroma Key on black keeps the right parts, Tiles with Mirror, Flip moving in depth, Gradient Map with see-through colour stops and Smooth Bevel's light direction. Simple Starfield from Alight draws Alight's sparse, blocky stars of mixed size and brightness (new Blocky style) instead of a dense field of round dots. The settings these need sit under Advanced and keep TGS Motion's own look by default.
- Edge Glow imported with Blend above 1 skips a glow pass it does not use, so such projects play and export faster.
- Export page: the export time is measured on frames that are already set up, so the first visit no longer shows minutes for a project that exports in well under a minute, and the file size of short projects is measured again in that case.
