# TGS Studio engine integration

TGS Motion keeps the AbsentMotion-based editing interface and uses the TGS Studio engine modules for Telegram TGS/Lottie document handling. The integration is an engine and document adapter, not an embedded copy of TGS Studio's separate Compose UI.

## Import path

1. The Home/file-sharing import path recognizes `.tgs` files.
2. The TGS Studio `TgsCodec` reads the compressed Telegram document with a 64 MB input limit.
3. `AbsentMotionTgsInterop` validates the source and converts supported Lottie layers into the native scene XML format.
4. The normal TGS Motion project importer opens that scene in the native canvas, layer manager, timeline and property panels.

## Editing and export path

- Editing, playback and preview use TGS Motion's native editor and renderer.
- Export converts the native scene back to a TGS Studio document through the interop adapter.
- Unsupported layers, effects or media are rejected rather than silently discarded.
- TGS Studio preparation and Telegram validation run before the compressed `.tgs` is written.
- Unknown Lottie fields are retained by the TGS Studio document model when they are not modified by the adapter.

## Current compatibility boundaries

- Telegram TGS is a vector-animation format; image layers are rejected by the adapter rather than imported as empty or lossy layers.
- Only layer and effect types that the adapter can represent in the native scene model are accepted for round-trip export.
- The separate TGS Studio user interface is not embedded. TGS Motion intentionally presents its own native editing interface while reusing TGS Studio's document, parser, preparation and export engine modules.

## Build integration

The `tgsstudio-source` Git submodule is pinned to a reviewed commit. Gradle includes its `document`, `parser`, `renderer`, `editor` and `export` modules, while `tgsstudio-interop` synchronizes the narrow Android adapter classes from that same pinned source revision. Keep the submodule pin and adapter sources in sync; do not copy engine source files independently.
