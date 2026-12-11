# TGS integration milestone

This branch keeps AbsentMotion as the editing application base and adds a first native Telegram sticker document workspace.

## Available in this milestone

- Open `.tgs` files and plain Lottie JSON through the project import picker or Android file sharing.
- Read Telegram gzip-compressed Lottie JSON with an input-size limit.
- Inspect animation dimensions, frame rate, duration and layer count.
- Rename the animation and individual layers.
- Reorder, hide/show and remove layers.
- Export the edited document as gzip-compressed `.tgs`.
- Preserve unknown Lottie JSON fields when reading and writing.

## Not yet integrated

This is the first usable TGS document-editing milestone, not the complete TGS Studio engine. The current workspace does not yet connect Lottie layers to AbsentMotion's native canvas renderer, playback timeline, transform/keyframe property panels, shape/text editing tools, or full animation preview. Those require a dedicated Lottie-to-editor model and renderer adapter; the raw Lottie tree is retained to avoid destructive conversion while that adapter is developed.
