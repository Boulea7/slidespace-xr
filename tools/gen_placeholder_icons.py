#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""
gen_placeholder_icons.py - Deterministic WP1 scaffold icon generator for SlideSpace.

Pure Python standard library (zlib + struct only; no Pillow, no network).
It draws the original SlideSpace brand mark with simple distance-field
primitives and writes reproducible PNG assets:

  app/src/main/res/drawable-nodpi/icon_3d_layer_0.png   1024x1024 opaque background
  app/src/main/res/drawable-nodpi/icon_3d_layer_1.png   1024x1024 liquid-glass card
  app/src/main/res/drawable-nodpi/icon_3d_layer_2.png   1024x1024 brand mark
  app/src/main/res/drawable-nodpi/icon_3d_sdf_0..2.png  1024x1024 grayscale masks
  app/src/main/res/mipmap-xxxhdpi/ic_spatial_launcher.png 192x192 flat composite
  store/icon-1024.png                                   1024x1024 flat composite

These are explicit WP1 placeholders so the scaffold builds and the manifest
resource contract is closed. WP9 replaces them with the full PXRC-R1001
three-layer pipeline (tools/make_app_icons.py + starter make_icon.py --check).

Run from the repository root (or anywhere; paths resolve from this file):
    python3 -I tools/gen_placeholder_icons.py
"""

from __future__ import annotations

import math
import struct
import zlib
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
RES = ROOT / "app" / "src" / "main" / "res"
STORE = ROOT / "store"

# Brand tokens mirrored from app/src/main/kotlin/io/github/boulea7/slidespace/tokens/SlideTokens.kt
BRAND_INK = (0x0B, 0x53, 0x4D)       # #0B534D
BRAND_INK_STRONG = (0x08, 0x3F, 0x3B)  # #083F3B
LASER_CYAN = (0x12, 0xB5, 0xAC)      # #12B5AC
LASER_GLOW = (0x37, 0xE0, 0xD6)       # #37E0D6
PAPER_TOP = (0xFF, 0xFF, 0xFF)        # #FFFFFF
PAPER_BOTTOM = (0xE8, 0xEE, 0xF0)    # cool light gray
CARD_TOP = (0xFF, 0xFF, 0xFF)
CARD_BOTTOM = (0xF2, 0xF7, 0xF7)      # Paper0


# ---------------------------------------------------------------------------
# PNG writer
# ---------------------------------------------------------------------------

def _chunk(kind: bytes, data: bytes) -> bytes:
    return (
        struct.pack(">I", len(data))
        + kind
        + data
        + struct.pack(">I", zlib.crc32(kind + data) & 0xFFFFFFFF)
    )


def write_rgba_png(path: Path, width: int, height: int, pixels: bytearray) -> None:
    """Write an 8-bit RGBA PNG; pixels is width*height*4 bytes."""
    raw = bytearray()
    stride = width * 4
    for y in range(height):
        raw.append(0)  # filter type 0 (None) per scanline
        raw.extend(pixels[y * stride:(y + 1) * stride])
    compressed = zlib.compress(bytes(raw), 9)
    png = b"\x89PNG\r\n\x1a\n"
    png += _chunk(b"IHDR", struct.pack(">IIBBBBB", width, height, 8, 6, 0, 0, 0))
    png += _chunk(b"IDAT", compressed)
    png += _chunk(b"IEND", b"")
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(png)


def write_gray_png(path: Path, width: int, height: int, gray: bytearray) -> None:
    """Write an 8-bit grayscale PNG; gray is width*height bytes."""
    raw = bytearray()
    for y in range(height):
        raw.append(0)
        raw.extend(gray[y * width:(y + 1) * width])
    compressed = zlib.compress(bytes(raw), 9)
    png = b"\x89PNG\r\n\x1a\n"
    png += _chunk(b"IHDR", struct.pack(">IIBBBBB", width, height, 8, 0, 0, 0, 0))
    png += _chunk(b"IDAT", compressed)
    png += _chunk(b"IEND", b"")
    path.parent.mkdir(parents=True, exist_ok=True)
    path.write_bytes(png)


# ---------------------------------------------------------------------------
# Tiny raster canvas with source-over alpha blending and AA primitives
# ---------------------------------------------------------------------------

class RgbaCanvas:
    def __init__(self, size: int):
        self.s = size
        self.buf = bytearray(size * size * 4)

    def blend(self, x: float, y: float, color: tuple[int, int, int], coverage: float) -> None:
        """Blend color with coverage (0..1) at pixel index (x, y).

        Callers pass the loop pixel index plus a 0.5 center offset; truncation
        maps that back to the integer pixel index (all coordinates are >= 0).
        """
        ix = int(x)
        iy = int(y)
        if ix < 0 or iy < 0 or ix >= self.s or iy >= self.s:
            return
        cov = max(0.0, min(1.0, coverage))
        if cov <= 0.0:
            return
        r, g, b, a = color[0], color[1], color[2], 255
        idx = (iy * self.s + ix) * 4
        sa = cov * (a / 255.0)
        da = self.buf[idx + 3] / 255.0
        out_a = sa + da * (1.0 - sa)
        if out_a <= 0.0:
            return
        self.buf[idx] = int((r * sa + self.buf[idx] * da * (1.0 - sa)) / out_a)
        self.buf[idx + 1] = int((g * sa + self.buf[idx + 1] * da * (1.0 - sa)) / out_a)
        self.buf[idx + 2] = int((b * sa + self.buf[idx + 2] * da * (1.0 - sa)) / out_a)
        self.buf[idx + 3] = int(out_a * 255)

    def fill_vertical_gradient(self, top: tuple[int, int, int], bottom: tuple[int, int, int]) -> None:
        for y in range(self.s):
            t = y / max(1, self.s - 1)
            r = int(top[0] + (bottom[0] - top[0]) * t)
            g = int(top[1] + (bottom[1] - top[1]) * t)
            b = int(top[2] + (bottom[2] - top[2]) * t)
            row = y * self.s * 4
            for x in range(self.s):
                i = row + x * 4
                self.buf[i] = r
                self.buf[i + 1] = g
                self.buf[i + 2] = b
                self.buf[i + 3] = 255

    def radial_glow(self, cx: float, cy: float, radius: float,
                    color: tuple[int, int, int], max_alpha: float) -> None:
        x0 = max(0, int(cx - radius) - 1)
        x1 = min(self.s, int(cx + radius) + 2)
        y0 = max(0, int(cy - radius) - 1)
        y1 = min(self.s, int(cy + radius) + 2)
        for y in range(y0, y1):
            for x in range(x0, x1):
                d = math.hypot(x + 0.5 - cx, y + 0.5 - cy) / radius
                if d >= 1.0:
                    continue
                cov = max_alpha * (1.0 - d) ** 2
                self.blend(x + 0.5, y + 0.5, color, cov)

    def rounded_rect(self, x0: float, y0: float, x1: float, y1: float,
                     radius: float, color: tuple[int, int, int], alpha: float = 1.0) -> None:
        r = min(radius, (x1 - x0) / 2, (y1 - y0) / 2)
        cx = (x0 + x1) / 2
        cy = (y0 + y1) / 2
        hw = (x1 - x0) / 2 - r
        hh = (y1 - y0) / 2 - r
        px0 = max(0, int(math.floor(x0)) - 1)
        px1 = min(self.s, int(math.ceil(x1)) + 1)
        py0 = max(0, int(math.floor(y0)) - 1)
        py1 = min(self.s, int(math.ceil(y1)) + 1)
        for y in range(py0, py1):
            for x in range(px0, px1):
                qx = abs(x + 0.5 - cx) - hw
                qy = abs(y + 0.5 - cy) - hh
                ax = max(qx, 0.0)
                ay = max(qy, 0.0)
                dist = math.hypot(ax, ay) + min(max(qx, qy), 0.0) - r
                cov = max(0.0, min(1.0, 0.5 - dist)) * alpha
                if cov > 0.0:
                    self.blend(x + 0.5, y + 0.5, color, cov)

    def rounded_rect_stroke(self, x0: float, y0: float, x1: float, y1: float,
                            radius: float, width: float,
                            color: tuple[int, int, int], alpha: float = 1.0) -> None:
        """Stroke the boundary of a rounded rectangle with AA."""
        r = min(radius, (x1 - x0) / 2, (y1 - y0) / 2)
        cx = (x0 + x1) / 2
        cy = (y0 + y1) / 2
        hw = (x1 - x0) / 2 - r
        hh = (y1 - y0) / 2 - r
        pad = width / 2 + 2
        px0 = max(0, int(math.floor(x0)) - 2)
        px1 = min(self.s, int(math.ceil(x1)) + 2)
        py0 = max(0, int(math.floor(y0)) - 2)
        py1 = min(self.s, int(math.ceil(y1)) + 2)
        for y in range(py0, py1):
            for x in range(px0, px1):
                qx = abs(x + 0.5 - cx) - hw
                qy = abs(y + 0.5 - cy) - hh
                sdf = math.hypot(max(qx, 0.0), max(qy, 0.0)) + min(max(qx, qy), 0.0) - r
                dist = abs(sdf) - width / 2
                cov = max(0.0, min(1.0, 0.5 - dist)) * alpha
                if cov > 0.0:
                    self.blend(x + 0.5, y + 0.5, color, cov)

    def circle(self, cx: float, cy: float, radius: float,
               color: tuple[int, int, int], alpha: float = 1.0,
               stroke: float = 0.0) -> None:
        outer = radius + stroke + 2
        x0 = max(0, int(cx - outer) - 1)
        x1 = min(self.s, int(cx + outer) + 2)
        y0 = max(0, int(cy - outer) - 1)
        y1 = min(self.s, int(cy + outer) + 2)
        for y in range(y0, y1):
            for x in range(x0, x1):
                d = math.hypot(x + 0.5 - cx, y + 0.5 - cy)
                if stroke > 0.0:
                    dist = abs(d - radius) - stroke / 2
                    cov = max(0.0, min(1.0, 0.5 - dist)) * alpha
                else:
                    dist = d - radius
                    cov = max(0.0, min(1.0, 0.5 - dist)) * alpha
                if cov > 0.0:
                    self.blend(x + 0.5, y + 0.5, color, cov)

    def segment(self, x0: float, y0: float, x1: float, y1: float,
                width: float, color: tuple[int, int, int], alpha: float = 1.0) -> None:
        pad = width / 2 + 2
        bx0 = max(0, int(min(x0, x1) - pad) - 1)
        bx1 = min(self.s, int(max(x0, x1) + pad) + 2)
        by0 = max(0, int(min(y0, y1) - pad) - 1)
        by1 = min(self.s, int(max(y0, y1) + pad) + 2)
        dx = x1 - x0
        dy = y1 - y0
        length_sq = dx * dx + dy * dy or 1.0
        for y in range(by0, by1):
            for x in range(bx0, bx1):
                px = x + 0.5
                py = y + 0.5
                t = ((px - x0) * dx + (py - y0) * dy) / length_sq
                t = max(0.0, min(1.0, t))
                qx = x0 + t * dx
                qy = y0 + t * dy
                dist = math.hypot(px - qx, py - qy) - width / 2
                cov = max(0.0, min(1.0, 0.5 - dist)) * alpha
                if cov > 0.0:
                    self.blend(px, py, color, cov)

    def chevron(self, cx: float, cy: float, size: float, direction: int,
                width: float, color: tuple[int, int, int], alpha: float = 1.0) -> None:
        # direction = -1 points left (<), +1 points right (>)
        self.segment(cx + direction * size * 0.55, cy - size * 0.62,
                     cx - direction * size * 0.45, cy, width, color, alpha)
        self.segment(cx - direction * size * 0.45, cy,
                     cx + direction * size * 0.55, cy + size * 0.62, width, color, alpha)


class GrayCanvas:
    """Grayscale coverage mask (0 black .. 255 white)."""

    def __init__(self, size: int):
        self.s = size
        self.buf = bytearray(size * size)

    def paint(self, x: float, y: float, coverage: float) -> None:
        ix = int(x)
        iy = int(y)
        if ix < 0 or iy < 0 or ix >= self.s or iy >= self.s:
            return
        cov = max(0.0, min(1.0, coverage))
        idx = iy * self.s + ix
        self.buf[idx] = max(self.buf[idx], int(cov * 255))

    def rounded_rect(self, x0, y0, x1, y1, radius) -> None:
        r = min(radius, (x1 - x0) / 2, (y1 - y0) / 2)
        cx = (x0 + x1) / 2
        cy = (y0 + y1) / 2
        hw = (x1 - x0) / 2 - r
        hh = (y1 - y0) / 2 - r
        for y in range(max(0, int(y0) - 1), min(self.s, int(y1) + 2)):
            for x in range(max(0, int(x0) - 1), min(self.s, int(x1) + 2)):
                qx = abs(x + 0.5 - cx) - hw
                qy = abs(y + 0.5 - cy) - hh
                dist = math.hypot(max(qx, 0.0), max(qy, 0.0)) + min(max(qx, qy), 0.0) - r
                self.paint(x + 0.5, y + 0.5, max(0.0, min(1.0, 0.5 - dist)))

    def circle(self, cx, cy, radius, stroke=0.0) -> None:
        outer = radius + stroke + 2
        for y in range(max(0, int(cy - outer) - 1), min(self.s, int(cy + outer) + 2)):
            for x in range(max(0, int(cx - outer) - 1), min(self.s, int(cx + outer) + 2)):
                d = math.hypot(x + 0.5 - cx, y + 0.5 - cy)
                if stroke > 0.0:
                    dist = abs(d - radius) - stroke / 2
                else:
                    dist = d - radius
                self.paint(x + 0.5, y + 0.5, max(0.0, min(1.0, 0.5 - dist)))

    def segment(self, x0, y0, x1, y1, width) -> None:
        pad = width / 2 + 2
        dx = x1 - x0
        dy = y1 - y0
        length_sq = dx * dx + dy * dy or 1.0
        for y in range(max(0, int(min(y0, y1) - pad) - 1), min(self.s, int(max(y0, y1) + pad) + 2)):
            for x in range(max(0, int(min(x0, x1) - pad) - 1), min(self.s, int(max(x0, x1) + pad) + 2)):
                px = x + 0.5
                py = y + 0.5
                t = max(0.0, min(1.0, ((px - x0) * dx + (py - y0) * dy) / length_sq))
                dist = math.hypot(px - (x0 + t * dx), py - (y0 + t * dy)) - width / 2
                self.paint(px, py, max(0.0, min(1.0, 0.5 - dist)))

    def chevron(self, cx, cy, size, direction, width) -> None:
        self.segment(cx + direction * size * 0.55, cy - size * 0.62,
                     cx - direction * size * 0.45, cy, width)
        self.segment(cx - direction * size * 0.45, cy,
                     cx + direction * size * 0.55, cy + size * 0.62, width)


# ---------------------------------------------------------------------------
# Brand art (design space 1024; coordinates scale with canvas size)
# ---------------------------------------------------------------------------

def card_rect(s: int) -> tuple[float, float, float, float, float]:
    """16:9 glass card centered with >=12% safe margin for the mark."""
    w = s * 0.75
    h = w * 9 / 16
    x0 = (s - w) / 2
    y0 = (s - h) / 2
    return x0, y0, x0 + w, y0 + h, s * 0.047


def draw_background(c: RgbaCanvas) -> None:
    s = c.s
    c.fill_vertical_gradient(PAPER_TOP, PAPER_BOTTOM)
    # Brand teal light pool behind the card.
    c.radial_glow(s * 0.5, s * 0.52, s * 0.42, LASER_CYAN, 0.16)
    c.radial_glow(s * 0.72, s * 0.30, s * 0.22, LASER_GLOW, 0.10)


def draw_card(c: RgbaCanvas) -> None:
    s = c.s
    x0, y0, x1, y1, r = card_rect(s)
    # Soft cool shadow under the card (light, never near-black).
    c.rounded_rect(x0 + s * 0.006, y0 + s * 0.018, x1 + s * 0.006, y1 + s * 0.018,
                   r, (0x0B, 0x3F, 0x3B), alpha=0.08)
    # White liquid-glass card body (near-white cool paper) with a soft white sheen.
    c.rounded_rect(x0, y0, x1, y1, r, CARD_BOTTOM, alpha=1.0)
    c.rounded_rect(x0, y0, x1, y1, r, CARD_TOP, alpha=0.35)
    # 1.5dp-style rim: faint brand-ink hairline stroke (not a filled tint).
    c.rounded_rect_stroke(x0 + s * 0.003, y0 + s * 0.003, x1 - s * 0.003, y1 - s * 0.003,
                          max(2.0, r - s * 0.003), max(2.0, s * 0.006),
                          (0x0B, 0x53, 0x4D), alpha=0.22)
    # Bright top edge highlight.
    c.segment(x0 + r, y0 + s * 0.008, x1 - r, y0 + s * 0.008,
              max(2.0, s * 0.006), (0xFF, 0xFF, 0xFF), alpha=0.95)


def draw_mark(c: RgbaCanvas) -> None:
    s = c.s
    cx = s * 0.5
    cy = s * 0.50
    # Spotlight ring (outer glow + crisp cyan ring).
    c.circle(cx, cy, s * 0.150, LASER_CYAN, alpha=0.16, stroke=s * 0.030)
    c.circle(cx, cy, s * 0.150, LASER_CYAN, alpha=0.92, stroke=s * 0.011)
    # Flip arrows in brand ink on the card.
    c.chevron(s * 0.300, cy, s * 0.115, -1, s * 0.026, BRAND_INK, alpha=0.95)
    c.chevron(s * 0.700, cy, s * 0.115, +1, s * 0.026, BRAND_INK_STRONG, alpha=0.95)
    # Laser dot: cyan halo + solid core + white highlight.
    c.circle(cx, cy, s * 0.052, LASER_GLOW, alpha=0.55)
    c.circle(cx, cy, s * 0.027, LASER_CYAN, alpha=1.0)
    c.circle(cx - s * 0.008, cy - s * 0.008, s * 0.009, (0xFF, 0xFF, 0xFF), alpha=0.95)


def draw_composite(size: int) -> RgbaCanvas:
    c = RgbaCanvas(size)
    draw_background(c)
    draw_card(c)
    draw_mark(c)
    return c


def draw_layer(layer: int, size: int) -> RgbaCanvas:
    c = RgbaCanvas(size)
    if layer == 0:
        draw_background(c)
    elif layer == 1:
        draw_card(c)
    else:
        draw_mark(c)
    return c


def draw_sdf(mask: int, size: int) -> GrayCanvas:
    g = GrayCanvas(size)
    if mask == 0:
        # Background depth mask: full coverage.
        g.buf = bytearray(b"\xff") * (size * size)
        return g
    if mask == 1:
        x0, y0, x1, y1, r = card_rect(size)
        g.rounded_rect(x0, y0, x1, y1, r)
    else:
        cx = size * 0.5
        cy = size * 0.50
        g.circle(cx, cy, size * 0.150, stroke=size * 0.011)
        g.chevron(size * 0.300, cy, size * 0.115, -1, size * 0.026)
        g.chevron(size * 0.700, cy, size * 0.115, +1, size * 0.026)
        g.circle(cx, cy, size * 0.027)
    return g


def main() -> int:
    n = 0
    for layer in (0, 1, 2):
        c = draw_layer(layer, 1024)
        out = RES / "drawable-nodpi" / f"icon_3d_layer_{layer}.png"
        write_rgba_png(out, 1024, 1024, c.buf)
        print(f"wrote {out.relative_to(ROOT)} (1024x1024 RGBA)")
        n += 1
    for mask in (0, 1, 2):
        g = draw_sdf(mask, 1024)
        out = RES / "drawable-nodpi" / f"icon_3d_sdf_{mask}.png"
        write_gray_png(out, 1024, 1024, g.buf)
        print(f"wrote {out.relative_to(ROOT)} (1024x1024 gray)")
        n += 1
    launcher = draw_composite(192)
    out = RES / "mipmap-xxxhdpi" / "ic_spatial_launcher.png"
    write_rgba_png(out, 192, 192, launcher.buf)
    print(f"wrote {out.relative_to(ROOT)} (192x192 RGBA)")
    n += 1
    store_icon = draw_composite(1024)
    out = STORE / "icon-1024.png"
    write_rgba_png(out, 1024, 1024, store_icon.buf)
    print(f"wrote {out.relative_to(ROOT)} (1024x1024 RGBA)")
    n += 1
    print(f"gen_placeholder_icons: {n} PNGs written deterministically.")
    return 0


if __name__ == "__main__":
    raise SystemExit(main())
