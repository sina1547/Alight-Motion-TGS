# Alight Motion ↔ Telegram TGS integration contract

## Scope and guardrails

The target is the supplied Alight Motion application, with native TGS import and export added to its existing editor. The standalone Compose editor in this repository is not the product target and must not be presented as an Alight Motion build. The decompiled APK is an analysis input only: do not redistribute its code or binary, remove licensing checks, bypass DRM, or claim that a rebuilt APK can retain the original package signature. Any distributable fork must use an authorized source/build path and its own application identity/signing.

## Confirmed from the supplied APK

- Manifest package: `com.alightcreative.motioo`.
- The editor's canonical in-memory document is `com.alightcreative.app.motion.scene.Scene`.
- A `Scene` owns title, format version, canvas width/height, export width/height, elements, frame rate (stored as frames per hundred seconds), background, bookmarks, retiming settings, modified time, media metadata, and optional template link.
- Each `SceneElement` carries a typed element kind, start/end time, stable numeric ID, label, transform, fill color/image/video/gradient, fill type, outline, source URI, speed map, in/out timing, loop, text, blending mode, nested scene, visual effects and ordering, drawing/path data, user parameters, stroke/borders/drop shadow, visibility, camera properties, parent ID, clipping-mask flag, and template/preset IDs.
- `SceneHolderImpl` is the mutable editor boundary. It exposes add/update/remove/removeAll/duplicateAll, selection and nested-scene editing, and publishes `SceneHolderState` snapshots to subscribers.
- `Keyframe<T>` stores value, time, easing and smoothing. The native timeline is not a Lottie JSON object model.
- Native project persistence is XML through `SceneSerializerKt.serializeScene` / `unserializeScene`. The root `scene` element carries width, height, exportWidth, exportHeight, background, totalTime, fps, format version and retiming metadata. Elements are serialized through `SceneElementKt.serialize`.
- Project discovery reads native scene XML from project files and parses it with `unserializeScene`; it is not simply loading a Lottie composition.

## Consequence for TGS

TGS is gzip-compressed Lottie JSON. Alight Motion's editor does not use Lottie JSON as its canonical scene model. Therefore, connecting the existing TGS codec directly to the editor's renderer would be incorrect. The integration needs a bidirectional adapter:

1. **Import:** gzip/TGS decode → strict Lottie JSON parse → validate Telegram restrictions → map supported Lottie layers/shapes/transforms/keyframes into native Scene/SceneElement/Keyframe values → create a new SceneHolder document → preserve unsupported data as explicit warnings rather than silently dropping it.
2. **Edit:** all imported content becomes native editable Alight Motion elements. Native-only features that TGS cannot represent remain available in the project but are flagged during export.
3. **Export:** snapshot SceneHolder → map representable native elements and animated properties into Lottie JSON → Telegram compatibility validation/repair → gzip TGS → enforce Telegram's dimensions, duration, frame-rate, vector feature and file-size limits.
4. **Media:** external image/video/audio references require explicit policy. TGS sticker export must not emit unresolved local content references; raster media should be embedded as supported data or reported as unsupported.

## Mapping baseline

| Alight Motion model | TGS/Lottie concept | Adapter requirement |
|---|---|---|
| Scene width/height | `w`, `h` | preserve canvas coordinates |
| Scene totalTime + framesPerHundredSeconds | `ip`, `op`, `fr` | convert units carefully; avoid frame drift |
| SceneElement stable ID/label | layer `ind` / `nm` | generate deterministic unique layer indices |
| SceneElement start/end time | layer `ip` / `op` | convert native ticks to frame positions |
| Keyable transform | `ks` position/anchor/scale/rotation/opacity | preserve keyframe timing and easing where representable |
| Drawing/path | shape `sh` path vertices/in/out tangents | preserve closed/open paths and tangents |
| Fill/gradient/stroke | Lottie shape items | map only supported Telegram primitives |
| Nested Scene | precomp `refId` / asset | recursively export with cycle/depth protection |
| Visual effects/blending/masks | Lottie effects/matte/blend | feature-gate against Telegram's renderer |

## Integration seam to implement

Do not patch obfuscated activity bytecode by guessed method names. Implement the adapter against the verified native source/API boundary in an authorized Alight Motion source tree. The safest seam is:

- import entry point receives a content URI and reads bytes through ContentResolver;
- adapter produces a validated native Scene;
- editor opens it through the existing SceneHolder/editor navigation path;
- export action snapshots the active SceneHolder and writes a TGS document through the Android document picker.

The current APK analysis proves the model and persistence boundary, but does not yet provide a buildable upstream source tree or a supported binary-patching/signing route. The next implementation gate is obtaining an authorized source/build integration point and real Alight Motion sample projects for round-trip tests.

## Test gates

- TGS gzip and JSON round-trip.
- Native Scene XML parse/serialize round-trip.
- Stable IDs and nested scenes.
- Static and animated vector paths, transforms, opacity, fills and strokes.
- Frame-rate/timebase conversion without drift.
- Explicit warnings for unsupported effects, masks, media and blend modes.
- Import into editor, save/reopen, export TGS, then render with Telegram's official TGS renderer.
