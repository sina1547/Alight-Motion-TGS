# TGS Motion

An Android editor for Telegram animated stickers (`.tgs`). Open a `.tgs`, edit it on the canvas and timeline, and export it back to `.tgs`.

Personal project, built for private use on one phone. It is not published to any store.

## Build

The APK is built by GitHub Actions (`.github/workflows/release.yml`). Skia and the native engine need the Android NDK, so building on the phone itself is not practical.

The TGS engine lives in the `tgsstudio-source` submodule (`sina1547/tgsstudio`). Clone with `--recurse-submodules`.

## Product direction

See `docs/TGS_NATIVE_PRODUCT_CONTRACT.md`: one TGS-only editor, no XML anywhere in the pipeline.

## License

Apache License 2.0, see `LICENSE`. Third-party components are listed in `THIRD_PARTY_NOTICES.md`.
