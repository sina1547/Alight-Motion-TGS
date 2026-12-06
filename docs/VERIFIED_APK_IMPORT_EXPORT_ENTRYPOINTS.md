# Verified Alight Motion APK Import/Export Entry Points

This note records findings from the supplied APK analysis artifact for the
`reverse-engineering/alight-motion-tgs-integration` branch. It is an evidence
record, not a claim that TGS support has already been implemented.

## Verified import path

- Manifest activity: `com.alightcreative.importer.xml.ui.ImportActivity`.
- The activity receives a document through `Intent.getData()`, falling back
  to `Intent.EXTRA_STREAM`, and passes the URI and Intent MIME type to
  `com.alightcreative.importer.xml.ui.CU.l(Uri, String)`.
- `CU.l` explicitly dispatches:
  - `text/xml` and `application/xml` to the XML/template import use case.
  - `application/zip` to the packaged-project import use case.
  - Other MIME types to the user-visible "Unsupported file type" error.
- The manifest's `ImportActivity` filters include SEND and VIEW paths for
  `.amproj` documents. They do not declare a TGS/Lottie MIME type.
- Therefore, a `.tgs` file currently has no verified supported route through
  this activity. Merely adding a file-picker extension or changing the label
  would not make it import.

## Verified native Scene serialization

- Native model classes are present:
  - `com.alightcreative.app.motion.scene.Scene`
  - `com.alightcreative.app.motion.scene.SceneElement`
  - `com.alightcreative.app.motion.scene.SceneHolder`
  - `com.alightcreative.app.motion.scene.SceneHolderImpl`
- `SceneHolderImpl.add(SceneElement, int)` adds an element to the active
  Scene, and `copyFrom(Scene)` replaces the current Scene.
- `com.alightcreative.app.motion.scene.serializer.SceneSerializerKt`
  exposes:
  - `unserializeScene(String, boolean, boolean, boolean): Scene`
  - `serializeScene(Scene, boolean, Map<Uri, MediaUriInfo>, boolean, boolean, String): String`
- The serializer uses Android `XmlPullParser`/`XmlSerializer` and expects a
  native XML document whose root tag is `scene`. The scene root carries
  metadata including width, height, title, type and fps.
- This confirms that the internal project interchange format is XML, while
  TGS must first be decoded from GZIP and parsed as Lottie JSON.

## Required implementation sequence

1. Add a dedicated TGS detection branch before the unsupported-MIME fallback.
   Detection must use both MIME type and the URI display name/magic bytes;
   MIME alone is unreliable for files shared by Android providers.
2. Read the stream with a bounded GZIP decoder, validate that the decompressed
   payload is JSON, and validate the Lottie root/version/frame-rate/dimensions.
3. Convert supported Lottie layers, transforms, shape groups, fills, strokes,
   paths, timing and keyframes into the native Scene/SceneElement model. Do not
   silently discard unsupported constructs; report them or preserve them as
   explicitly unsupported metadata.
4. Hand the converted Scene into the existing template/project import
   completion path. Do not create a parallel editor or substitute app.
5. For export, obtain the active Scene, map supported native elements to
   Lottie JSON, gzip the JSON, and expose a `.tgs` output action.
6. Rebuild, install-test on the target Android version, test round-trip
   fixtures, then sign and independently verify the final APK.

## Current blockers

- The APK is available as a decompilation/rebuild artifact, not as the
  original maintainable Gradle source project.
- A successful JADX analysis is not a successful APK rebuild.
- The complete conversion is not a MIME-only patch: Lottie and Alight Motion
  have different object models and feature semantics.
- No modified APK, successful rebuild, or signature verification is claimed
  by this document.

## Acceptance tests

- Import a valid minimal TGS and see editable native layers in the real
  Alight Motion editor.
- Import animated transform, shape, fill/stroke and keyframe fixtures.
- Reject corrupt GZIP, invalid JSON, unsupported Lottie versions and
  oversized inputs without crashing.
- Export a native Scene as a Telegram-compatible TGS and validate the GZIP
  JSON, dimensions, frame rate, duration and file-size constraints.
- Re-import the exported TGS and compare the supported properties and
  animation timing against the source Scene.
