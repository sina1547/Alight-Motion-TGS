# Alight Motion scene and TGS integration map

Status: source-level reverse-engineering notes based on the reconstructed APK
whose SHA-256 is recorded in `apk-sha256.txt` in Actions artifact
`alight-motion-apk-analysis-47651540812`.

## Executive finding

Alight Motion's editable document model is not Lottie JSON. Its native editor
operates on `com.alightcreative.app.motion.scene.Scene` and
`SceneElement` objects. Native scene persistence is XML through
`scene.serializer.SceneSerializerKt`. The app's scene holder is an editing
state/controller around a root scene and nested scenes. The TGS Studio engine
already has a separate Lottie/TGS document model and codec. Integration must
therefore be an explicit bidirectional adapter between these models; replacing
Alight Motion's scene model with Lottie or attempting to treat an Alight
Motion project as a TGS file would be incorrect.

## Verified Alight Motion classes and responsibilities

| APK class | Verified responsibility / evidence |
|---|---|
| `scene.Scene` | Core document: canvas width/height, export dimensions, background, title, scene type, FPS (stored as frames per hundred seconds), duration, elements, media references and format version. |
| `scene.SceneElement` and `scene.SceneElementType` | Base layer/element model and element-type dispatch. |
| `scene.SceneElementKt` | Element readers/writers; `SceneSerializerKt.readScene` dispatches child tags through its element-reader registry. |
| `scene.SceneHolder` | Editing API: add/update/remove elements, duplicate/remove-many, selection, root scene, active scene and nested-scene editing. |
| `scene.SceneHolderImpl` | Concrete stateful implementation. It keeps both current and root scene references and tracks nested-scene editing IDs. |
| `scene.serializer.SceneSerializerKt` | Native XML parser/writer: `readScene`, `writeScene`, `serializeScene`, `unserializeScene`; ID uniquification and optional format upgrade. |
| `scene.serializer.SceneUpgraderKt` | Version migration for serialized scene data. |
| `project.ProjectInfo` / `project.xfY` | Project-library metadata and project discovery. Metadata includes ID, title, dimensions, duration, frame rate, modified time, file size, scene type and format version. |
| `scene.SceneExporterKt` | Export-parameter construction for video, GIF, still images and image-sequence ZIP formats. This is render/export plumbing, not the editable-project serializer. |

### Native scene XML contract

The root element is `scene`. The parser reads (among others) these root
attributes:

- `width`, `height`, `exportWidth`, `exportHeight`
- `bgcolor`, `title`, `type`, `ffver`
- `fps`, `retime`, `retimeIn`, `retimeOut`
- `precompose`

The serializer writes UTF-8 XML. It refuses to serialize a scene whose element
IDs are not unique. The reader calls the scene element-reader registry, then
uniquifies IDs and, unless disabled by its flags, upgrades older scene formats.
Malformed XML is surfaced as `MalformedSceneException`.

The serializer's API is string-based:
- `serializeScene(scene, pretty, uriInfoMap, updateModifiedTime, includeExternalMedia, templateLink)`
- `unserializeScene(serializedScene, isPackage, noUpgrade, noDowngrade)`

The default serializer call uses an empty URI map, updates modified time and
includes external media. The URI/media map is important: media paths and
permissions cannot safely be discarded during import/export.

## Editing lifecycle and nested compositions

`SceneHolder(scene)` creates a `SceneHolderImpl`. The holder exposes
`getScene()`, `getRootScene()`, `setScene()`, `setRootScene()`,
`copyFrom(scene)`, `add(element, index)`, `update(element)`,
`remove(element)`, `duplicateAll(ids)`, `removeAll(ids)`,
`editNestedScene(elementId)` and `endEditingNestedScene()`.

Nested compositions are represented as nested-scene elements containing a
`Scene`, not merely as a flat layer list. The editor must preserve their
hierarchy and parent references. A TGS export cannot flatten nested scenes
without an explicit, tested precomposition/flattening policy.

## Element and animation mapping to TGS Studio

| Alight Motion concept | TGS Studio / Lottie-side target | Adapter rule |
|---|---|---|
| Scene canvas size | Lottie `w`, `h` | Preserve exact pixel dimensions; do not substitute export dimensions for authoring dimensions. |
| Scene FPS / duration | Lottie `fr`, `ip`, `op` | Convert frame-rate representation explicitly; Alight Motion's `fphs` is frames per hundred seconds, so FPS = fphs / 100. |
| Shape element / live vector shape | Lottie shape layer and shape items | Map only supported path primitives; retain unsupported source payload as metadata where possible. |
| Solid/gradient fill and stroke | Lottie `fl`, `gf`, `st`, `gs` | Preserve RGBA, gradient stops, stroke width/cap/join and dash arrays. |
| Transform | Lottie layer/shape transform | Convert coordinate origin, anchor, scale units and rotation convention; test round trips. |
| Keyframes / animators | Animated Lottie properties | Preserve temporal interpolation and hold/easing semantics; unsupported curves must be flagged, not silently approximated. |
| Nested scene / precomposition | Lottie precomp layer | Preserve child composition boundaries, timing offsets and clipping. |
| Image/video/audio/media URI | Lottie asset/media references | Copy or relink assets with URI permission handling; never emit dangling paths. |
| Blend mode | Lottie layer blend mode | Map only equivalent modes; report unsupported modes. |
| Visual effects/shaders | Lottie effects or rasterized fallback | Maintain editable effects when equivalent; otherwise make fallback explicit and non-destructive. |

The mapping table is a target contract, not a claim that every Alight Motion
feature is already supported by the current TGS Studio renderer.

## Import/export boundary

1. **TGS import into Alight Motion:** decode gzip JSON with the TGS codec;
   convert Lottie layers/assets/shape trees/keyframes into native
   `SceneElement` objects; build a `Scene`; install it into a new
   `SceneHolderImpl`; then let the existing editor own selection, timeline,
   undo and persistence.
2. **TGS export from Alight Motion:** snapshot the active/root
   `SceneHolder`; recursively walk native elements and nested scenes; convert
   supported elements to Lottie JSON; resolve/copy referenced assets; validate
   dimensions, frame rate, duration, IDs and Telegram constraints; gzip the
   JSON as a TGS payload.
3. **Native project persistence:** keep the existing XML serializer and
   project persistence untouched. TGS is an interchange/export format, not a
   replacement for Alight Motion's native project format.
4. **Failure behavior:** report unsupported element/effect types and missing
   media. Never silently omit a layer or export a transparent/empty scene
   when conversion fails.

## High-risk compatibility points to implement and test

- Scene element type coverage and element-reader registry.
- Unique IDs across root and nested compositions.
- Transform coordinate systems, anchor points and rotation direction.
- FPS conversion (`fphs / 100`) and inclusive/exclusive end-frame semantics.
- Keyframe interpolation, easing, hold frames and time remapping.
- Precomposition duration, offsets, clipping and nested-scene traversal.
- Gradient alpha stops, stroke caps/joins/dashes and path closure.
- External media URI resolution and package-vs-standalone imports.
- Blend modes, effect/shader support and explicit raster fallback.
- Scene format upgrades must remain inside Alight Motion's native XML path.

## Test plan before enabling the UI actions

1. Unit-test each adapter mapping with small deterministic scenes.
2. Round-trip a supported shape scene: native Scene -> Lottie -> Scene;
   compare geometry, transform, fill/stroke, duration and keyframes.
3. Test nested precompositions, multiple assets and missing-media failures.
4. Import known TGS fixtures into the native editor and verify visible pixels
   and timeline layer count.
5. Export the same fixtures and validate gzip integrity, JSON schema, frame
   rate, duration, 512px bounds, 3-second limit, 30fps and size target.
6. Verify unsupported features produce actionable diagnostics rather than
   data loss.
7. Only then connect the adapter to the editor's import/export entry points.

## Evidence locations in the APK decompilation

- `com/alightcreative/app/motion/scene/Scene.java`
- `com/alightcreative/app/motion/scene/SceneHolder.java`
- `com/alightcreative/app/motion/scene/SceneHolderImpl.java`
- `com/alightcreative/app/motion/scene/SceneElement.java`
- `com/alightcreative/app/motion/scene/SceneElementKt.java`
- `com/alightcreative/app/motion/scene/serializer/SceneSerializerKt.java`
- `com/alightcreative/app/motion/scene/serializer/SceneUpgraderKt.java`
- `com/alightcreative/app/motion/scene/SceneExporterKt.java`
- `com/alightcreative/app/motion/project/ProjectInfo.java`
- `com/alightcreative/app/motion/project/xfY.java`

Decompilation is partially recovered (JADX exited non-zero while retaining
38,827 files). Treat method names/signatures and the structures above as
verified where present; inspect the original DEX/smali for any method body that
JADX marked incomplete before relying on its exact control flow.
