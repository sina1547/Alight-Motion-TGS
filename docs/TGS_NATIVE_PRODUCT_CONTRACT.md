# TGS Motion — Native TGS Product Contract

**Status:** Approved product direction  
**Recorded:** 2026-12-23  
**Target application:** TGS Motion  
**Baseline:** release (active app delivery line at the time this contract was recorded)

This document records the required end state. It does not claim that the migration or listed features have already been implemented.

## 1. Product identity

TGS Motion must be one integrated TGS editor from Home through editing and export. It must not contain a second TGS editor, a separate TGS-only editing page, or a parallel legacy editing workflow.

Preserve the existing TGS Motion editing experience and reuse its healthy Home, Canvas, Timeline, Layer Panel, Properties, and Export surfaces. Replace the underlying document and rendering pipeline, and replace controls that do not serve TGS authoring. Do not transplant the TGS Studio application UI as a second editor.

## 2. XML-free product and processing contract

XML must not be used as:
- an import or export format offered to users;
- an intermediate representation between TGS parsing and the editor scene;
- the internal document or scene model;
- a bridge between the parser, renderer, editor, or exporter;
- a hidden fallback path for opening, editing, rendering, or saving TGS;
- a user-facing option, menu item, card, action, dialog, help entry, or export target.

Remove XML editor/import/export workflows and their application-level dependencies, adapters, converters, interop modules, tests, resources, strings, and obsolete documentation as the native TGS implementation replaces them. Do not merely hide XML controls while retaining the XML pipeline underneath.

**Android platform boundary:** Android build/package metadata that the Android toolchain itself requires (for example, the platform manifest and mandatory platform resource declarations) is not an editor document format or runtime TGS dependency. Retain only what the Android platform requires; do not use it to process user projects.

## 3. App-wide requirements

### Home
The Home screen is TGS-only:
- open/import a .tgs sticker;
- create a new TGS project;
- show recent TGS projects and TGS previews;
- manage TGS project files and recovery copies;
- show TGS-specific validation and project information where useful.

Remove XML import cards, XML project entry points, XML recent-file categories, and generic workflows that do not help create or edit TGS stickers.

### Editor
Keep one editor surface and one Canvas. The existing editor UI remains the host for the native engine:
- Canvas and playback preview;
- Timeline, frames, and keyframes;
- Layer Panel and nested groups;
- selection, transform, position, scale, rotation, anchor, and pivot;
- vector geometry and contour editing;
- fill, stroke, color, and gradient controls;
- matte/compositing controls;
- TGS timing and compatibility diagnostics.

There must be no separate TGS Studio editor page and no XML-related controls or hidden XML conversion.

### Export
The Export screen is TGS-only:
- serialize directly to a .tgs file;
- validate Telegram TGS constraints before writing;
- explain incompatible or unsupported content without silently dropping it;
- report the exact reason an export cannot preserve fidelity.

Remove XML export, XML scene serialization, XML format selectors, and XML-specific export help or validation.

## 4. Features to remove

Remove the general-purpose Effects system from the TGS product:
- Effects panels, browsers, catalogs, packs, presets, and effect-stack UI;
- effect-only project data and effect-specific editor controls;
- effect catalog/release assets and effect-only tests or documentation;
- effect-related import/export branches that have no valid TGS sticker role.

Do not remove or misclassify core TGS/vector authoring capabilities as effects. Fills, strokes, gradients, transforms, alpha matte compositing, and contour geometry operations remain first-class editing features.

## 5. Required TGS-native capabilities

### Multi-stop gradients
Implement native multi-stop linear and radial gradients, as supported by the target TGS specification:
- supported stop count must not be hard-coded to a two-color pair;
- stop color and opacity;
- stop position;
- add, delete, reorder, and edit stops;
- animated gradient properties when represented by valid TGS data;
- correct rendering and direct TGS serialization.

### Alpha Matte
Implement an actual alpha-matte relationship between source and target layers. The renderer must use the source alpha to composite the target. Preserve layer relationships, ordering, inversion/alpha behavior where supported, and animation. Do not approximate this with an ordinary blend-mode selector or a visual-only toggle.

### Contour Exclude
Implement Contour Exclude as a geometry/contour operation that removes the excluded contour region from the resulting shape. It is distinct from a layer blend mode named Exclude. Preserve editable source contours where practical and report when an operation cannot be represented faithfully in a target TGS export.

### Replace unsuitable tools
Audit every Home, Editor, and Export action. Remove tools that have no meaningful role in TGS sticker creation and replace them with focused TGS tools where needed. Do not keep generic features merely because they existed in the inherited editor.

## 6. Native engine architecture

The target data path is:

TGS file → TGS decoder/parser → typed TGS document → native scene graph → animation/transform/geometry/compositing evaluation → renderer → Canvas

Saving is:

native scene/document → TGS serializer → TGS encoder → .tgs file

Required engine boundaries:
1. **TGS decoder/parser:** read the compressed TGS payload and parse its native data structures.
2. **Typed document model:** represent supported TGS constructs explicitly and preserve unknown/unhandled source data where safe.
3. **Native scene graph:** retain layer hierarchy, parent relationships, matte links, timing, transforms, geometry, fills, strokes, and animation.
4. **Transform and animation evaluators:** calculate local/world transforms, anchors, pivots, keyframes, and frame visibility consistently.
5. **Geometry engine:** process paths, contours, fills, strokes, and supported Boolean/contour operations.
6. **Compositing engine:** implement alpha matte and supported layer compositing without black-canvas failure modes.
7. **Gradient engine:** evaluate all supported gradient stops and interpolation.
8. **Renderer:** draw the native scene directly to the existing Canvas.
9. **TGS serializer/encoder:** write the native document directly to TGS without XML conversion.

The UI communicates with the document/engine through a stable editor-facing API. UI components must not parse TGS themselves and must not know about serialization internals.

## 7. Data preservation and compatibility policy

- Never silently discard a layer, contour, keyframe, matte relationship, gradient stop, transform, or timing value.
- Preserve unknown source nodes when they can be retained safely without corrupting the document.
- If a feature is unsupported, surface a diagnostic that identifies the affected layer/property and the fidelity limitation.
- Do not claim that an unsupported Boolean operation is reproduced exactly when only its source contours were retained.
- A file outside Telegram's authoring constraints must be diagnosed explicitly; malformed or nonconforming input must not crash the app or turn the Canvas black.
- Keep parsing, scene-model, renderer, and exporter diagnostics distinguishable so a successful parse is not mistaken for a successful render or faithful export.

## 8. TGS-oriented validation

Validate the target Telegram sticker profile at import, during editing where practical, and before export. The current product target is:
- 512 × 512 canvas;
- 60 FPS;
- maximum duration of 3 seconds;
- maximum compressed TGS payload size of 64 KB;
- valid looping animation and supported TGS constructs.

Validation must identify the actual violated rule and must not silently resize, trim, flatten, or delete user content without an explicit user decision.

## 9. Migration and acceptance sequence

1. **Inventory:** map every XML reference and every Home/Editor/Export route, dependency, module, resource, test, and build task. Record which pieces are app-level and which are Android platform requirements.
2. **Freeze the UI contract:** identify the existing Home, Editor, Canvas, Timeline, Layer Panel, Properties, and Export components to retain. No second editor surface is introduced.
3. **Native document model:** define typed TGS data structures and round-trip preservation tests before replacing the current pipeline.
4. **Parser and serializer:** implement direct TGS read/write and round-trip tests.
5. **Scene and renderer:** implement hierarchy, timing, transforms, pivot, geometry, gradients, and compositing with deterministic render tests.
6. **Required features:** complete multi-stop gradients, Alpha Matte, and Contour Exclude with source fixtures and pixel-level tests.
7. **UI integration:** connect the existing UI to the native engine; make Home, Editor, and Export TGS-only; replace unsuitable tools.
8. **Removal:** only after native parity tests pass, remove the XML conversion pipeline, app-level XML dependencies, old adapters, and obsolete feature surfaces.
9. **End-to-end acceptance:** import, render, edit, save, reopen, and export real TGS fixtures, including taqvim.tgs and mirage lamp. Compare expected and actual rendered frames and verify the exported files can be opened by Telegram.

A phase is not complete because it compiles or parses a file. Acceptance requires correct visible rendering, editable scene data, round-trip preservation, and a valid exported TGS.

## 10. Release and repository discipline

- Keep changes incremental and reviewable; preserve healthy UI and tests.
- Do not bump app version for a documentation-only contract commit. Bump versionName and versionCode when shipping an app change.
- Run the repository's relevant checks and the single release workflow for implementation changes.
- A green build is not proof of APK signing. Verify the release certificate, package ID, version metadata, ABI, and published APK independently.
- Do not call the migration complete or publish an APK until native TGS acceptance tests and signed-release verification pass.
- Treat release as the active app delivery line until the relationship between main and release has been deliberately reconciled. Do not merge or rewrite either branch merely to make their names match.


## 11. Eight-stage delivery plan (single integrated release build)

The eight stages below are one coordinated delivery, not eight independent releases. Stages 1–3 are the already-recorded architecture decision and repository registration. Stages 4–8 are the implementation work tracked by the delivery pull request.

1. **Architecture registration:** retain this approved native-TGS product contract in the active `release` delivery line and mirror it to `main` without merging unrelated branch history. (Recorded by PRs #29 and #30.)
2. **Release-line baseline and safety:** verify the active `release` head, open pull requests, latest successful signed build, version metadata, CI workflow and permanent signing verification before touching application code.
3. **Single-editor boundary:** preserve the existing TGS Motion Home, Editor, Canvas, Timeline, Layer Panel, Properties and Export surfaces. No second editor page or parallel TGS Studio UI.
4. **XML dependency audit and removal:** inventory XML-backed project/document processing across runtime code, import/export, scene model, interop, modules, dependencies, tests, resources, strings and workflows. Remove application-level XML processing only after native TGS parity tests cover each replaced path. Keep Android platform-required manifest/resource XML only.
5. **Native TGS engine:** implement and connect a typed TGS document model, direct compressed TGS parser/serializer, native scene graph, transform/timing/animation evaluation, geometry, compositing and renderer. The editor must not route TGS through XML or an XML-shaped intermediate model.
6. **Native authoring features:** implement editable multi-stop linear/radial gradients, real source-alpha-to-target Alpha Matte compositing, and Contour Exclude as a contour/geometry operation. Keep these separate from the removed general-purpose Effects system and from the layer blend mode named Exclude.
7. **TGS-only UI and workflow:** adapt the existing Home, Editor and Export routes to native TGS documents; remove XML entry points and general-purpose Effects UI/catalog/packs/presets; replace unsuitable actions with TGS authoring tools. Preserve the existing editor surface and healthy unrelated UI.
8. **Acceptance, packaging and delivery:** run parser/document/renderer/editor/export tests plus real-fixture import→render→edit→save→reopen→export checks (including `taqvim.tgs` and `mirage lamp`), Telegram profile validation, APK build, permanent-key signing, certificate fingerprint verification, package/version/ABI checks, and publish the installable APK.

### One-build release gate

- Do not trigger a release build for an intermediate documentation or partial implementation commit.
- Complete the code, tests, versionName/versionCode bump, and workflow wiring in one reviewed delivery branch/PR.
- Merge the completed delivery once into `release`; that single release push must run one consolidated GitHub Actions job containing source checks, all required unit/regression tests, native engine checks, APK build, permanent-key signing, signature/certificate verification, artifact upload and direct APK publication.
- A successful compilation or green workflow alone is not delivery. The APK must exist, pass `apksigner verify`, match the configured permanent release certificate, and pass package/version/ABI checks.
- Do not describe a stage as implemented until its code and acceptance tests exist. Do not remove old XML-backed code before the replacement path is proven by tests.
- Increase `versionName` and `versionCode` exactly once for the integrated application release.

### Baseline audit observations (release at 2026-12-23)

- The current app entry point still imports `app.absentmotion.model.XmlNode`, `Scene`, and `ir.sina.tgsstudio.AbsentMotionTgsInterop`; the active TGS import path therefore still has XML-backed coupling.
- The existing Gradle settings include the TGS Studio `document`, `parser`, `renderer`, `editor`, `export`, `tgsstudio-interop`, and `tgsstudio-app` modules. Their actual runtime dependency boundaries must be traced before removing or retaining them.
- General-purpose Effects UI and assets are still present in the release tree, including `EffectRuler.kt`, effect catalog assets, and effect-focused tests.
- The Android platform manifest/resource XML files are not project-format dependencies and must be retained where required by Android.
- An earlier experimental branch named `feature/native-tgs-engine-no-xml` contains a native JSON/TGS API prototype, but it is not based on the current release line and must not be merged wholesale. Reuse only code that passes a fresh API, dependency, fidelity and test review.
