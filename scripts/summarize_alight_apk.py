#!/usr/bin/env python3
"""Summarize Alight Motion APK decompilation without copying proprietary sources."""
from __future__ import annotations
import argparse
from pathlib import Path
import re

ROOTS = [
    "com/alightcreative/app/motion/scene",
    "com/alightcreative/app/motion/project",
    "com/alightcreative/app/motion/persist",
    "com/alightcreative/app/motion/activities",
    "com/alightcreative/importer",
    "com/alightcreative/export",
]
KEY_FILES = [
    "com/alightcreative/app/motion/scene/Scene.java",
    "com/alightcreative/app/motion/scene/SceneElement.java",
    "com/alightcreative/app/motion/scene/SceneHolder.java",
    "com/alightcreative/app/motion/scene/SceneHolderImpl.java",
    "com/alightcreative/app/motion/scene/SceneHolderState.java",
    "com/alightcreative/app/motion/scene/Keyframe.java",
    "com/alightcreative/app/motion/scene/serializer/SceneSerializerKt.java",
    "com/alightcreative/app/motion/project/xfY.java",
]

def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("analysis_dir", type=Path)
    base = parser.parse_args().analysis_dir
    sources = base / "jadx" / "sources"
    if not sources.is_dir():
        raise SystemExit(f"JADX sources not found: {sources}")
    files = list(sources.rglob("*.java"))
    lines = [
        "# Alight Motion APK source inventory", "",
        "Generated from the supplied APK during GitHub Actions. Structural findings only; no decompiled source is redistributed.", "",
        f"- Decompiled Java files: **{len(files):,}**",
        f"- JADX exit code: **{(base / 'jadx-exit-code.txt').read_text().strip() if (base / 'jadx-exit-code.txt').exists() else 'not recorded'}**", "",
        "## Relevant package coverage", "",
        "| Package path | Java files |", "|---|---:|",
    ]
    for rel in ROOTS:
        folder = sources / rel
        count = len(list(folder.rglob("*.java"))) if folder.exists() else 0
        lines.append(f"| `{rel}` | {count:,} |")
    lines += ["", "## Key class availability", "", "| Class | Present |", "|---|---|"]
    for rel in KEY_FILES:
        lines.append(f"| `{rel}` | {'yes' if (sources / rel).is_file() else 'no'} |")
    manifest = base / "AndroidManifest.xml"
    if manifest.exists():
        match = re.search(r'<manifest[^>]*\bpackage="([^"]+)"', manifest.read_text(errors="replace"))
        lines += ["", "## Package identity", "", f"- Manifest package: `{match.group(1) if match else 'not detected'}`"]
    log_file = base / "jadx.log"
    if log_file.exists():
        warnings = [x.strip() for x in log_file.read_text(errors="replace").splitlines() if re.search(r"WARN|ERROR|error", x, re.I)]
        lines += ["", "## JADX diagnostics", "", f"- Diagnostic lines: **{len(warnings)}**"]
        lines.extend(f"- `{item[:240]}`" for item in warnings[:30])
        if len(warnings) > 30:
            lines.append(f"- … {len(warnings) - 30} additional lines retained in `jadx.log`.")
    (base / "reverse-engineering-summary.md").write_text("\n".join(lines) + "\n")

if __name__ == "__main__":
    main()
