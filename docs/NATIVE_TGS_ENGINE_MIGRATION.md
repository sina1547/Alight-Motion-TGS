# Native TGS engine migration

## Baseline and safety

The migration starts from immutable v5.5.36-build464 (011b898c48d4dd98ae5566c8dac363d4d6bb9289). The baseline is preserved on backup/v5.5.36-build464; migration work is isolated on feature/native-tgs-engine-no-xml.

## Target architecture

TGS gzip ↔ Lottie JSON document ↔ native TGS scene/editor/renderer ↔ Lottie JSON document ↔ TGS gzip

The XML-backed legacy scene graph must not be used as an intermediate representation by TGS import, editing, rendering, or TGS export. XML-based legacy project compatibility and Android resource XML are separate concerns and must not be confused with the TGS engine boundary.

## Migration stages

1. Establish direct JSON document and layer editing primitives with lossless preservation of unknown Lottie fields.
2. Port scene graph operations to native TGS structures: hierarchy/precompositions, transforms, timing, opacity, masks, shapes, fills, strokes, gradients, effects and parenting.
3. Implement native TGS renderer evaluation and timeline playback against those structures.
4. Switch TGS import and editor state to the native scene model, removing the XML interop adapter from the runtime dependency graph.
5. Implement native TGS serialization/export and Telegram validation without XML conversion.
6. Remove obsolete XML conversion code and tests only after parity tests prove the native path covers their behavior.

## Invariants

- Preserve unknown Lottie fields unless an explicit edit changes them.
- Keep layer order, IDs, parenting, in/out points, frame rate, transforms, opacity, all gradient stops and gradient type.
- Never silently drop unsupported content during export.
- Keep existing editor functionality and unrelated project formats working during migration.
- Do not claim XML independence until dependency analysis and import/edit/render/export tests prove there is no XML-backed TGS path.