# Alight Motion APK reverse engineering — TGS integration

## Accepted scope

The target is the supplied APK `AMZP_BETA_CLONE_27NOV.apk`, not a replacement editor.

Keep the existing Alight Motion interface, timeline, editing tools, effects, and native scene engine. Add only:
- Import Telegram `.tgs` files into the existing Alight Motion project as editable native layers/keyframes wherever the source features can be represented.
- Export supported Alight Motion scene content as Telegram-compatible `.tgs`.

The user explicitly accepted a separately signed APK (new signing identity) if the original signing key is unavailable. Do not promise in-place update compatibility with the installed APK.

## APK baseline inspected

- File: `AMZP_BETA_CLONE_27NOV.apk`
- SHA-256: `ff0009f51918920f314f57ff246a12b1225663fd6d8ad30c20ac6dbfcfb04630` (forensic baseline; preserve this exact input)
- Package: `com.alightcreative.motioo`
- Version name: `10.0.1.1`
- Version code: `9999999`
- minSdk: 24; targetSdk: 36
- 9 DEX files; native libraries include `libX.so`, `libalight-nanovg.so`, and `libalight-giflib.so`.
- Relevant classes observed in manifest/DEX:
  - `com.alightcreative.app.motion.activities.EditActivity`
  - `com.alightcreative.importer.xml.ui.ImportActivity`
  - `com.alightcreative.export.preview.ExportPreviewActivity`
  - `com.alightcreative.app.motion.scene.Scene`
  - `SceneElement`, `Keyframe`, `Transform`, `SceneHolder`
  - `com.alightcreative.app.motion.scene.serializer.SceneSerializerKt`
  - `serializeScene`, `unserializeScene`
- Project packaging clues: `.amproj`, `projectfiles.zip`, `manifest.json`, `meta.json`, `thumb-med.jpg`.
- A `.tgs` string occurs in an obfuscated DEX utility method alongside MIME/archive formats. This is only evidence of extension/MIME recognition, **not** proof that editable TGS import already exists.
- Original APK certificate is not backed by an available private key. A patched APK will require a new signing key and separate installation unless the original key is recovered.

## Existing TGS engine to reuse

Source repository: `sina1547/tgsstudio`.

Relevant components already inspected:
- `parser/.../TgsCodec.kt`: gzip/plain Lottie JSON decoding and gzip TGS encoding; 32 MiB JSON input cap.
- `document/.../LottieDocument.kt`: editable Lottie JSON document model with layers, precomps, shapes, transforms, animated properties and keyframes.
- `editor/.../TgsPrepare.kt`: preparation/normalization for TGS/Lottie.
- `export/.../Exporter.kt`: Telegram TGS validation and export constraints, including 64 KB output target.

## Integration architecture to validate

```
TGS file
  -> TgsCodec / LottieDocument (reused from TGS Studio)
  -> explicit LottieDocument <-> Alight Motion Scene adapter
  -> existing Alight Motion Scene / SceneHolder / serializer
  -> existing editor and timeline
  -> existing export UI + TGS encoder/validator
```

Do not replace the editor, timeline, renderer, or project format with the standalone app shell in this repository. The current `main` branch contains an earlier standalone editor experiment; it is not the requested deliverable and must not be presented as a patched Alight Motion APK.

## Required reverse-engineering tasks

1. Obtain a reproducible decompilation/disassembly of all 9 DEX files and decode the APK manifest/resources.
2. Trace the existing import flow from file picker/URI through `ImportActivity` and into `SceneHolder`/project persistence.
3. Trace export flow from editor scene to `ExportParams`, `ExportFormat`, renderer and output URI.
4. Fully map `Scene`, `SceneElement`, `Keyframe`, `Transform`, and serializer schemas. Determine whether native scene creation APIs are callable from an added module or require bytecode patching.
5. Implement a conservative bidirectional adapter. Preserve hierarchy, timing, frame rate, transforms, vector paths, fills/strokes, opacity and supported keyframes. Explicitly report unsupported Lottie/TGS constructs rather than silently dropping them.
6. Integrate Import/Export actions into the existing app entry points without changing editor UX.
7. Build, install-test and round-trip-test on representative TGS samples.
8. Sign the final APK, verify the signature cryptographically, inspect the APK output and only then publish a download link.

## Guardrails

- No destructive rewrite of the standalone repository or target app.
- No claims of successful import/export until real round-trip tests pass.
- A successful CI build is not proof of APK signing.
- Verify APK signature separately with `apksigner verify --verbose --print-certs` (or equivalent), and verify the resulting APK file exists.
- Keep the original APK unchanged as the forensic baseline.
- Track every patch against the exact APK hash and document compatibility limitations.

## Current limitations

The current execution environment has the APK file mounted but does not currently have `jadx`, `apktool`, `baksmali`, `aapt`, or `apksigner` installed. A reproducible decompiler/toolchain must be provisioned before safe bytecode-level patching. No changes have yet been made to the supplied APK.
