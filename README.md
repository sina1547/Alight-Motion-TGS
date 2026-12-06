# Alight Motion TGS

A separate Android motion editor project intended to reuse the proven TGS Studio animation engine while developing an Alight Motion-inspired editing workflow and native Telegram TGS import/export.

## Engine source baseline
- Upstream: `sina1547/tgsstudio`
- Baseline commit: `3cd0643e536e1a1e4f08b939e5a97a791705e861`
- Baseline app version: `0.40.50` (versionCode `118`)
- Baseline GitHub Actions build: `1288` (successful on `main`)

## Architecture
The shared engine is being extracted as independent Kotlin modules: `document`, `parser`, `renderer`, `editor`, and `export`. The Android application layer will use a separate application ID so it can be installed alongside the original Alight Motion and TGS Studio apps.

## Important
The editor UI and Android app shell are separate from the shared engine. TGS import/export compatibility is not considered complete until round-trip tests pass on real Telegram sticker files.
