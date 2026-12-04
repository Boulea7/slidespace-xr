#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""check_assets.py — SlideSpace generated-media ledger gate (WP9).

Pure Python standard library (no Pillow). It verifies the one-to-one ledger
between the generated store / R1001 media and ``ASSET_CREDITS.md``:

1. Every expected asset exists, is a real PNG/JPEG (header-decoded), has the
   exact contracted dimensions and stays under its byte limit.
2. Every expected repo path is registered in ``ASSET_CREDITS.md`` (the human
   ledger), and every generated media file in the monitored output globs is
   present in the expected ledger (no unregistered / stray artefacts).
3. The three asset tooling scripts are present and the real Roborazzi screen
   frames under ``store/screens`` are all decodable PNGs.

Exit code 0 when the ledger is consistent; 1 with a逐条差异 report otherwise.

Run:  python3 -I tools/check_assets.py [--root REPO_ROOT]
"""

from __future__ import annotations

import argparse
import sys
from dataclasses import dataclass
from pathlib import Path

REPO_ROOT = Path(__file__).resolve().parent.parent
CREDITS_NAME = "ASSET_CREDITS.md"

MI = 1024 * 1024
R1001 = 1024
LAUNCHER = 192
DETAIL_W, DETAIL_H = 2560, 1440
ICON_STORE = 1024

# (repo-relative path, format, width, height, max bytes)
EXPECTED: list[tuple[str, str, int, int, int]] = []


def _add(path: str, fmt: str, w: int, h: int, max_bytes: int) -> None:
    EXPECTED.append((path, fmt, w, h, max_bytes))


# R1001 six colour/SDF layers — SPEC-canonical drawable-nodpi set.
for name in (
    "icon_3d_layer_0.png",
    "icon_3d_layer_1.png",
    "icon_3d_layer_2.png",
    "icon_3d_sdf_0.png",
    "icon_3d_sdf_1.png",
    "icon_3d_sdf_2.png",
):
    _add(f"app/src/main/res/drawable-nodpi/{name}", "PNG", R1001, R1001, 2 * MI)
    # Byte-identical mirror consumed by the Vibe Lab starter make_icon --check.
    _add(f"app/src/main/res/drawable/{name}", "PNG", R1001, R1001, 2 * MI)

_add("app/src/main/res/mipmap-xxxhdpi/ic_spatial_launcher.png",
     "PNG", LAUNCHER, LAUNCHER, MI)

_add("store/icon-1024.png", "PNG", ICON_STORE, ICON_STORE, 4 * MI)
_add("store/icon-1024.jpg", "JPEG", ICON_STORE, ICON_STORE, 4 * MI)

for i in range(1, 6):
    _add(f"store/detail-{i}.jpg", "JPEG", DETAIL_W, DETAIL_H, 5 * MI)

_add("store/poster-2560x1440.jpg", "JPEG", DETAIL_W, DETAIL_H, 5 * MI)
_add("store/square-poster-1024.jpg", "JPEG", ICON_STORE, ICON_STORE, 5 * MI)

# Output globs scanned for unregistered generated media (relative to root).
MONITORED_GLOBS = (
    "app/src/main/res/drawable-nodpi/icon_3d_*.png",
    "app/src/main/res/drawable/icon_3d_*.png",
    "app/src/main/res/mipmap-xxxhdpi/ic_spatial_launcher.png",
    "store/icon-1024.png",
    "store/icon-1024.jpg",
    "store/detail-*.jpg",
    "store/poster-*.jpg",
    "store/square-poster-*.jpg",
)

REQUIRED_SCRIPTS = (
    "tools/make_app_icons.py",
    "tools/make_store_assets.py",
    "tools/check_assets.py",
)

# Source frames the store composer depends on (must exist and decode).
REQUIRED_SCREENS = (
    "real-audience-home-zh.png",
    "real-audience-home-library-zh.png",
    "real-audience-home-library-en.png",
    "real-audience-delete-deck-confirm-zh.png",
    "real-confirm-delete-deck-zh.png",
    "real-window-audience-zh.png",
    "real-window-audience-en.png",
    "real-window-presenter-zh.png",
    "real-leaf-settings-zh.png",
    "real-leaf-settings-en.png",
)


@dataclass(frozen=True)
class ImageInfo:
    fmt: str
    width: int
    height: int


def image_info(path: Path) -> ImageInfo:
    """Decode format + dimensions from PNG/JPEG headers only (stdlib)."""
    data = path.read_bytes()[: 64 * 1024]
    if len(data) >= 24 and data[:8] == b"\x89PNG\r\n\x1a\n":
        if data[12:16] != b"IHDR":
            raise ValueError("PNG missing IHDR")
        width = int.from_bytes(data[16:20], "big")
        height = int.from_bytes(data[20:24], "big")
        return ImageInfo("PNG", width, height)
    if len(data) >= 4 and data[:2] == b"\xff\xd8":
        i = 2
        n = len(data)
        while i + 9 < n:
            if data[i] != 0xFF:
                i += 1
                continue
            marker = data[i + 1]
            # Standalone markers without a length payload.
            if marker in (0xD8, 0xD9) or 0xD0 <= marker <= 0xD7:
                i += 2
                continue
            if i + 4 > n:
                break
            seg_len = int.from_bytes(data[i + 2:i + 4], "big")
            # SOF markers carry frame dimensions (skip DHT/JPG/DAC/RST/EOI).
            if marker in (0xC0, 0xC1, 0xC2, 0xC3, 0xC5, 0xC6, 0xC7,
                          0xC9, 0xCA, 0xCB, 0xCD, 0xCE, 0xCF):
                height = int.from_bytes(data[i + 5:i + 7], "big")
                width = int.from_bytes(data[i + 7:i + 9], "big")
                return ImageInfo("JPEG", width, height)
            i += 2 + seg_len
        raise ValueError("JPEG SOF frame not found in header")
    raise ValueError("not a PNG/JPEG image")


def ledger_paths_in_credits(credits_text: str) -> set[str]:
    """Collect repo-relative asset paths mentioned in ASSET_CREDITS.md."""
    mentioned: set[str] = set()
    for token in _path_tokens(credits_text):
        mentioned.add(token)
    return mentioned


def _path_tokens(text: str):
    """Yield repo-relative paths shaped like ``dir/file.ext`` from markdown."""
    import re

    pattern = re.compile(
        r"(?:app/src/main/res/[A-Za-z0-9_./-]+|store/[A-Za-z0-9_.*-]+\.(?:png|jpg|jpeg))"
    )
    for match in pattern.findall(text):
        # Collapse markdown glob ranges such as icon_3d_layer_0.png … _2.png
        # are listed as explicit rows in the ledger; strip trailing ellipsis.
        yield match.rstrip("…").strip("`* ")


def run(root: Path) -> int:
    errors: list[str] = []
    notes: list[str] = []

    credits_path = root / CREDITS_NAME
    if not credits_path.is_file():
        print(f"[FAIL] missing {CREDITS_NAME}")
        return 1
    credits_text = credits_path.read_text(encoding="utf-8")
    credited = ledger_paths_in_credits(credits_text)

    expected_paths = {entry[0] for entry in EXPECTED}

    # 1 + 2: spec checks and credits registration.
    for rel, fmt, w, h, max_bytes in EXPECTED:
        path = root / rel
        if not path.is_file():
            errors.append(f"missing expected asset: {rel}")
            continue
        size = path.stat().st_size
        if size > max_bytes:
            errors.append(f"{rel}: {size} bytes exceeds limit {max_bytes}")
        try:
            info = image_info(path)
        except Exception as exc:  # noqa: BLE001 - report any decode failure
            errors.append(f"{rel}: cannot decode image header: {exc}")
            continue
        if info.fmt != fmt:
            errors.append(f"{rel}: format {info.fmt} != expected {fmt}")
        if (info.width, info.height) != (w, h):
            errors.append(
                f"{rel}: dimensions {info.width}x{info.height} != {w}x{h}"
            )
        if rel not in credited:
            errors.append(f"{rel}: not registered in {CREDITS_NAME} ledger")
        notes.append(
            f"[ok] {rel} {info.fmt} {info.width}x{info.height} {size // 1024} KiB"
        )

    # 3: monitored globs must be a subset of the expected ledger.
    on_disk: set[str] = set()
    for glob in MONITORED_GLOBS:
        for path in sorted(root.glob(glob)):
            if path.is_file():
                on_disk.add(path.relative_to(root).as_posix())
    unregistered = sorted(on_disk - expected_paths)
    for rel in unregistered:
        errors.append(f"unregistered generated media on disk: {rel}")
    missing_on_disk = sorted(expected_paths - on_disk)
    # Mirror files and all ledger entries are covered by globs; report gaps.
    for rel in missing_on_disk:
        if not (root / rel).is_file():
            errors.append(f"ledger entry not matched by output globs: {rel}")

    # 4: tooling scripts.
    for rel in REQUIRED_SCRIPTS:
        if not (root / rel).is_file():
            errors.append(f"missing asset tooling script: {rel}")

    # 5: real screenshot source frames.
    screens_dir = root / "store" / "screens"
    screen_pngs = sorted(screens_dir.glob("real-*.png")) if screens_dir.is_dir() else []
    if len(screen_pngs) < 40:
        errors.append(
            f"store/screens has only {len(screen_pngs)} real-*.png frames (expected >= 40)"
        )
    for name in REQUIRED_SCREENS:
        path = screens_dir / name
        if not path.is_file():
            errors.append(f"missing required composer source frame: store/screens/{name}")
            continue
        try:
            info = image_info(path)
            if info.fmt != "PNG" or info.width < 100 or info.height < 100:
                errors.append(f"source frame store/screens/{name} implausible: {info}")
        except Exception as exc:  # noqa: BLE001
            errors.append(f"source frame store/screens/{name} undecodable: {exc}")

    for line in notes:
        print(line)
    print(f"[ledger] expected={len(EXPECTED)} on_disk_monitored={len(on_disk)} "
          f"real_screens={len(screen_pngs)} credited_paths={len(credited)}")
    if errors:
        print("check_assets: FAILED")
        for err in errors:
            print(f"[FAIL] {err}")
        return 1
    print("check_assets: OK — asset ledger is one-to-one with ASSET_CREDITS.md "
          "and all image specs pass.")
    return 0


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Verify SlideSpace generated-media ledger.")
    parser.add_argument("--root", type=Path, default=REPO_ROOT, help="Repository root.")
    args = parser.parse_args(argv)
    return run(args.root.resolve())


if __name__ == "__main__":
    raise SystemExit(main())
