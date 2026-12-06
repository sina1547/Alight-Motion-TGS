#!/usr/bin/env python3
"""Find DEX methods that load selected string constants from an APK.

This is a string-reference triage tool, not a decompiler or proof of runtime behavior.
Uses only Python's standard library.
"""
from __future__ import annotations

import argparse
import hashlib
import struct
import zipfile
from pathlib import Path


DEFAULT_TERMS = (
    ".tgs", ".amproj", "projectfiles.zip", "manifest.json", "meta.json",
    "serializeScene", "unserializeScene", "unserializeAndRemapScene",
    "ExportParams", "ExportFormat", "ImportActivity", "SceneHolder",
)


def uleb128(data: bytes, pos: int) -> tuple[int, int]:
    value = shift = 0
    while True:
        if pos >= len(data) or shift > 35:
            raise ValueError("invalid ULEB128")
        byte = data[pos]
        pos += 1
        value |= (byte & 0x7F) << shift
        if byte < 0x80:
            return value, pos
        shift += 7


def dex_strings(data: bytes) -> list[str]:
    count, offset = struct.unpack_from("<II", data, 0x38)
    result = []
    for i in range(count):
        item_off = struct.unpack_from("<I", data, offset + 4 * i)[0]
        _, p = uleb128(data, item_off)  # UTF-16 length; byte scan below is sufficient for ASCII search terms.
        end = data.index(b"\0", p)
        result.append(data[p:end].decode("utf-8", "replace"))
    return result


def class_type_name(strings: list[str], types: list[tuple[int]], type_idx: int) -> str:
    return strings[types[type_idx][0]]


def scan_dex(name: str, data: bytes, terms: set[str]) -> list[tuple[str, str, str, str]]:
    if data[:4] != b"dex\n":
        return []
    strings = dex_strings(data)

    def table(off_pos: int, fmt: str, size: int):
        count, offset = struct.unpack_from("<II", data, off_pos)
        return [struct.unpack_from(fmt, data, offset + i * size) for i in range(count)]

    types = table(0x40, "<I", 4)
    methods = table(0x58, "<HHI", 8)
    classes = table(0x60, "<8I", 32)
    found = []

    for class_def in classes:
        class_idx, _, _, _, _, _, class_data_off, _ = class_def
        if not class_data_off:
            continue
        p = class_data_off
        static_fields, instance_fields, direct_methods, virtual_methods = [], [], 0, 0
        static_fields, p = uleb128(data, p)
        instance_fields, p = uleb128(data, p)
        direct_methods, p = uleb128(data, p)
        virtual_methods, p = uleb128(data, p)

        for count in (static_fields, instance_fields):
            field_idx = 0
            for _ in range(count):
                diff, p = uleb128(data, p)
                _, p = uleb128(data, p)
                field_idx += diff

        for method_count in (direct_methods, virtual_methods):
            method_idx = 0
            for _ in range(method_count):
                diff, p = uleb128(data, p)
                _, p = uleb128(data, p)  # access flags
                code_off, p = uleb128(data, p)
                method_idx += diff
                if not code_off:
                    continue
                try:
                    insns_size = struct.unpack_from("<I", data, code_off + 12)[0]
                    insns_off = code_off + 16
                    units = struct.unpack_from(f"<{insns_size}H", data, insns_off) if insns_size else ()
                except (struct.error, OverflowError):
                    continue

                hits = set()
                for i, unit in enumerate(units):
                    opcode = unit & 0xFF
                    string_idx = None
                    if opcode == 0x1A and i + 1 < len(units):  # const-string
                        string_idx = units[i + 1]
                    elif opcode == 0x1B and i + 2 < len(units):  # const-string/jumbo
                        string_idx = units[i + 1] | (units[i + 2] << 16)
                    if string_idx is not None and string_idx < len(strings):
                        value = strings[string_idx]
                        if value in terms:
                            hits.add(value)
                if hits and method_idx < len(methods):
                    method = methods[method_idx]
                    cls = class_type_name(strings, types, method[0])
                    method_name = strings[method[2]]
                    for term in sorted(hits):
                        found.append((name, cls, method_name, term))
    return found


def main() -> None:
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("apk", type=Path)
    parser.add_argument("--term", action="append", dest="terms")
    args = parser.parse_args()
    terms = set(args.terms or DEFAULT_TERMS)
    digest = hashlib.sha256(args.apk.read_bytes()).hexdigest()
    print(f"APK: {args.apk}")
    print(f"SHA-256: {digest}")
    with zipfile.ZipFile(args.apk) as archive:
        dex_names = sorted(
            (n for n in archive.namelist()
             if n == "classes.dex" or (n.startswith("classes") and n.endswith(".dex"))),
            key=lambda n: (0 if n == "classes.dex" else int(n[7:-4] or "1"))
        )
        print(f"DEX files: {len(dex_names)}")
        for dex_name in dex_names:
            matches = scan_dex(dex_name, archive.read(dex_name), terms)
            for dex, cls, method, term in matches:
                print(f"{dex}\t{cls}->{method}\t{term}")


if __name__ == "__main__":
    main()
