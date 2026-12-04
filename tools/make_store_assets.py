#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""SlideSpace store-detail + marketing poster pipeline (WP9).

Composites the REAL Compose screens rendered by the Roborazzi screenshot tests
(``app/src/test/kotlin/.../screenshot/``) into exact-spec store media with the
SlideSpace palette (white liquid glass + deep brand teal ``#0B534D`` + laser
cyan ``#12B5AC`` from ``SlideTokens.kt``). No headset, no adb, no device
screenshots; every source frame is a deterministic JVM/Robolectric render
committed under ``store/screens/``.

Outputs (all JPEG, exact dimensions, <= 5 MiB):
  store/detail-1.jpg .. store/detail-5.jpg   2560x1440
    1 首页课件库 (real-audience-home-library-zh; S13 recent shelf)
    2 W1 观众窗翻页 + 激光 (real-window-audience-zh)
    3 W2 演讲者窗工作台 (real-window-presenter-zh)
    4 激光 / 聚光 (real-window-audience-en, spotlight frame)
    5 设置中英双语 + 零权限 (real-leaf-settings-zh/en)
  store/poster-2560x1440.jpg                 W1 laser + W1 spotlight + W2 window
  store/square-poster-1024.jpg               R1001 glass card + mark lockup

The brand-only vector posters first produced by ``tools/make_app_icons.py`` are
intentionally overwritten here by the screenshot-hero versions.

Regenerate the screenshot frames first (offline):

  JAVA_HOME=$HOME/.local/share/mise/installs/java/temurin-21 \\
  ANDROID_HOME=$HOME/Library/Android/sdk \\
  ./gradlew --offline :app:recordStoreScreens

Then build the JPGs with any Pillow-enabled interpreter:

  uv run --no-project --with pillow python3 -I tools/make_store_assets.py

The pipeline is original MIT-licensed tooling for SlideSpace (Copyright (c) 2026
Boulea7); the composition shape is adapted from the matrix sibling
musicspace-xr (MIT).
"""

from __future__ import annotations

import io
import math
import sys
from pathlib import Path

try:
    from PIL import Image, ImageDraw, ImageFilter, ImageFont
except ImportError:  # pragma: no cover
    sys.stderr.write(
        "ERROR: Pillow is required. Run with a Pillow-enabled interpreter "
        "or `uv run --no-project --with pillow python3 tools/make_store_assets.py`.\n"
    )
    raise SystemExit(2)

ROOT = Path(__file__).resolve().parent.parent
SCREENS_DIR = ROOT / "store" / "screens"
OUT_DIR = ROOT / "store"

W, H = 2560, 1440
SQ = 1024
MAX_BYTES = 5 * 1024 * 1024

# ---- SlideTokens.kt brand palette (RGB) ------------------------------------
PAPER_TOP = (248, 252, 252)      # #F8FCFC Paper1
PAPER_BOTTOM = (232, 240, 242)   # cool light gray
INK = (23, 42, 40)               # #172A28 Ink1
INK2 = (58, 79, 76)              # #3A4F4C Ink2
INK3 = (95, 114, 111)           # #5F726F Ink3
BRAND = (11, 83, 77)             # #0B534D BrandInk (primary deep teal)
BRAND_INK = (11, 110, 105)       # #0B6E69 LaserCyanInk
CYAN = (18, 181, 172)            # #12B5AC LaserCyan
CYAN_GLOW = (55, 224, 214)       # #37E0D6 LaserCyanGlow
RED_INK = (168, 51, 70)          # #A83346 LaserRedInk
AMBER_INK = (138, 90, 18)        # #8A5A12 LaserAmberInk
GREEN = (63, 122, 91)            # #3F7A5B Success
WHITE = (255, 255, 255)
SHADOW = (11, 63, 59)            # BrandInkStrong-tinted shadow

FOOTER_LEFT = "空间课件 SlideSpace · 开源 MIT · 零权限全离线双窗课件"
FOOTER_RIGHT = "github.com/Boulea7/slidespace-xr"


# --------------------------------------------------------------------------- #
# Fonts / text
# --------------------------------------------------------------------------- #

def font(size: int, weight: int = 700) -> ImageFont.FreeTypeFont | ImageFont.ImageFont:
    candidates = [
        Path("/System/Library/Fonts/PingFang.ttc"),
        Path("/System/Library/Fonts/Hiragino Sans GB.ttc"),
        Path("/System/Library/Fonts/STHeiti Medium.ttc"),
        Path("/usr/share/fonts/opentype/noto/NotoSansCJK-Regular.ttc"),
        Path("/usr/share/fonts/truetype/noto/NotoSansCJK-Regular.ttc"),
    ]
    for path in candidates:
        if not path.is_file():
            continue
        try:
            f = ImageFont.truetype(str(path), max(10, int(size)))
            try:
                f.set_variation_by_axes([weight])
            except Exception:
                try:
                    f.set_variation_by_name("Bold" if weight >= 600 else "Regular")
                except Exception:
                    pass
            return f
        except Exception:
            continue
    return ImageFont.load_default()


def text_size(draw: ImageDraw.ImageDraw, text: str, f) -> tuple[int, int]:
    box = draw.textbbox((0, 0), text, font=f)
    return box[2] - box[0], box[3] - box[1]


def draw_center(draw: ImageDraw.ImageDraw, cx: float, cy: float, text: str, f, fill) -> None:
    box = draw.textbbox((0, 0), text, font=f)
    w, h = box[2] - box[0], box[3] - box[1]
    draw.text((cx - w / 2 - box[0], cy - h / 2 - box[1]), text, font=f, fill=fill)


# Closing punctuation must never start a wrapped line (store text rule).
NO_LINE_START = set("，。、；：！？）】》」』”’、,.;:!?)]}%")


def wrap_text(draw: ImageDraw.ImageDraw, text: str, f, max_width: int) -> list[str]:
    """Greedy wrap: CJK chars break individually; Latin/digit runs stay atomic."""
    lines: list[str] = []
    current = ""
    i = 0
    n = len(text)
    while i < n:
        ch = text[i]
        if ch == "\n":
            lines.append(current.rstrip())
            current = ""
            i += 1
            continue
        if ch.isspace():
            token = " "
            i += 1
        elif ord(ch) > 0x2E7F:
            token = ch
            i += 1
        else:
            j = i
            while j < n and not text[j].isspace() and ord(text[j]) <= 0x2E7F:
                j += 1
            token = text[i:j]
            i = j
        candidate = current + token
        if (text_size(draw, candidate, f)[0] <= max_width or not current.strip()
                or token in NO_LINE_START):
            current = candidate
        else:
            lines.append(current.rstrip())
            current = token.lstrip() if token != " " else ""
    if current.strip():
        lines.append(current.rstrip())
    return lines


def draw_wrapped(draw: ImageDraw.ImageDraw, text: str, xy: tuple[int, int],
                 f, fill, max_width: int, line_gap: int = 10) -> int:
    x, y = xy
    for line in wrap_text(draw, text, f, max_width):
        draw.text((x, y), line, font=f, fill=fill)
        y += f.size + line_gap
    return y - line_gap


# --------------------------------------------------------------------------- #
# Canvas / glass / frames
# --------------------------------------------------------------------------- #

def gradient_image(size: tuple[int, int], top, bottom) -> Image.Image:
    w, h = size
    column = Image.new("RGB", (1, h))
    px = column.load()
    for y in range(h):
        t = y / max(1, h - 1)
        px[0, y] = tuple(int(top[i] + (bottom[i] - top[i]) * t) for i in range(3))  # type: ignore
    return column.resize((w, h), Image.Resampling.BILINEAR)


def new_canvas(size: tuple[int, int] = (W, H)) -> Image.Image:
    w, h = size
    canvas = gradient_image(size, PAPER_TOP, PAPER_BOTTOM).convert("RGBA")
    layer = Image.new("RGBA", size, (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    blobs = [
        ((-w * 0.12, -h * 0.28, w * 0.42, h * 0.5), CYAN, 30),
        ((w * 0.62, h * 0.55, w * 1.16, h * 1.25), BRAND, 26),
        ((w * 0.30, -h * 0.20, w * 0.86, h * 0.30), CYAN_GLOW, 18),
    ]
    for box, color, alpha in blobs:
        d.ellipse(box, fill=color + (alpha,))
    layer = layer.filter(ImageFilter.GaussianBlur(max(60, int(min(size) * 0.08))))
    canvas.alpha_composite(layer)
    return canvas


def rounded_mask(size: tuple[int, int], radius: int) -> Image.Image:
    m = Image.new("L", size, 0)
    ImageDraw.Draw(m).rounded_rectangle((0, 0, size[0] - 1, size[1] - 1),
                                        radius=radius, fill=255)
    return m


def composite_layer(canvas: Image.Image, painter) -> None:
    layer = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
    painter(ImageDraw.Draw(layer))
    canvas.alpha_composite(layer)


def glass_card(canvas: Image.Image, box: tuple[int, int, int, int], radius: int = 36,
               fill: tuple[int, int, int, int] = (255, 255, 255, 236),
               shadow: bool = True) -> None:
    x0, y0, x1, y1 = box
    w, h = x1 - x0, y1 - y0
    if shadow:
        sh = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
        sd = ImageDraw.Draw(sh)
        sd.rounded_rectangle((x0, y0 + 18, x1, y1 + 18), radius=radius,
                             fill=SHADOW + (64,))
        sh = sh.filter(ImageFilter.GaussianBlur(26))
        canvas.alpha_composite(sh)
    card = Image.new("RGBA", (w, h), fill)
    canvas.paste(card, (x0, y0), rounded_mask((w, h), radius))
    composite_layer(
        canvas,
        lambda d: d.rounded_rectangle(box, radius=radius, outline=(255, 255, 255, 235), width=4),
    )
    composite_layer(
        canvas,
        lambda d: d.rounded_rectangle(
            (x0 + 5, y0 + 5, x1 - 5, y1 - 5), radius=max(4, radius - 5),
            outline=BRAND + (22,), width=2,
        ),
    )


def contain_box(area: tuple[int, int, int, int], src_size: tuple[int, int]) -> tuple[int, int, int, int]:
    ax0, ay0, ax1, ay1 = area
    aw, ah = ax1 - ax0, ay1 - ay0
    ar = src_size[0] / src_size[1]
    fw, fh = aw, int(aw / ar)
    if fh > ah:
        fh, fw = ah, int(ah * ar)
    fx0 = ax0 + (aw - fw) // 2
    fy0 = ay0 + (ah - fh) // 2
    return fx0, fy0, fx0 + fw, fy0 + fh


def paste_screen(canvas: Image.Image, shot: Image.Image, box: tuple[int, int, int, int],
                 radius: int = 40) -> None:
    """Fit the whole real screenshot into ``box`` (caller passes a contain box)."""
    x0, y0, x1, y1 = box
    w, h = x1 - x0, y1 - y0
    sh = Image.new("RGBA", canvas.size, (0, 0, 0, 0))
    sd = ImageDraw.Draw(sh)
    sd.rounded_rectangle((x0, y0 + 22, x1, y1 + 22), radius=radius,
                         fill=SHADOW + (80,))
    sh = sh.filter(ImageFilter.GaussianBlur(30))
    canvas.alpha_composite(sh)

    fitted = shot.convert("RGBA").resize((w, h), Image.Resampling.LANCZOS)
    canvas.paste(fitted, (x0, y0), rounded_mask((w, h), radius))
    # White specular rim (the app's own glass edge language; never a dark stroke).
    composite_layer(
        canvas,
        lambda d: d.rounded_rectangle(box, radius=radius, outline=(255, 255, 255, 240), width=4),
    )
    composite_layer(
        canvas,
        lambda d: d.rounded_rectangle(
            (x0 + 5, y0 + 5, x1 - 5, y1 - 5), radius=max(4, radius - 5),
            outline=(255, 255, 255, 150), width=2,
        ),
    )


def frame_tag(canvas: Image.Image, x: int, y: int, text: str, bg=BRAND,
              size: int = 26, radius: int | None = None) -> None:
    """Small solid brand label chip pinned to a frame's top-left."""
    d = ImageDraw.Draw(canvas)
    f = font(size, 700)
    tw, th = text_size(d, text, f)
    pad_x, pad_y = 26, 14
    box = (x, y, x + tw + pad_x * 2, y + th + pad_y * 2)
    chip_radius = (box[3] - box[1]) // 2 if radius is None else radius
    d.rounded_rectangle(box, radius=chip_radius, fill=bg + (245,))
    draw_center(d, (box[0] + box[2]) / 2, (box[1] + box[3]) / 2 + 1, text, f, WHITE)


def detail_header(canvas: Image.Image, idx: int, zh: str, en: str) -> None:
    d = ImageDraw.Draw(canvas)
    badge = (110, 84, 206, 180)
    bg = gradient_image((96, 96), CYAN_GLOW, CYAN).convert("RGBA")
    canvas.paste(bg, (badge[0], badge[1]), rounded_mask((96, 96), 26))
    draw_center(d, 158, 133, f"{idx:02d}", font(46, 700), WHITE)
    d.text((238, 88), zh, font=font(70, 700), fill=INK)
    d.text((242, 192), en, font=font(34, 600), fill=BRAND_INK)
    layer = Image.new("RGBA", (W, 4), (0, 0, 0, 0))
    ld = ImageDraw.Draw(layer)
    ld.line([(110, 2), (2450, 2)], fill=BRAND + (26,), width=2)
    canvas.alpha_composite(layer)


def detail_footer(canvas: Image.Image) -> None:
    d = ImageDraw.Draw(canvas)
    f = font(27, 500)
    d.text((110, 1364), FOOTER_LEFT, font=f, fill=INK3)
    rw, _ = text_size(d, FOOTER_RIGHT, f)
    d.text((2450 - rw, 1364), FOOTER_RIGHT, font=f, fill=INK3)


def bullet_card(canvas: Image.Image, box: tuple[int, int, int, int],
                title: str, body: str, accent, glyph: str | None = None) -> None:
    glass_card(canvas, box, radius=36)
    d = ImageDraw.Draw(canvas)
    x0, y0, x1, y1 = box
    pad = 40
    ty = y0 + 34
    if glyph:
        tile = (x0 + pad, ty, x0 + pad + 84, ty + 84)
        tile_img = gradient_image((84, 84), WHITE, (238, 246, 246)).convert("RGBA")
        canvas.paste(tile_img, (tile[0], tile[1]), rounded_mask((84, 84), 24))
        gd = ImageDraw.Draw(canvas)
        draw_glyph(gd, glyph, (tile[0] + tile[2]) / 2, (tile[1] + tile[3]) / 2, 30, accent)
        tx = tile[2] + 28
    else:
        d.ellipse((x0 + pad, ty + 14, x0 + pad + 16, ty + 30), fill=accent)
        tx = x0 + pad + 34
    d.text((tx, ty + (6 if glyph else 0)), title, font=font(40, 700), fill=INK)
    body_y = ty + (96 if glyph else 56)
    draw_wrapped(d, body, (tx, body_y), font(28, 400), INK2,
                 max_width=x1 - tx - pad, line_gap=8)


def draw_glyph(d: ImageDraw.ImageDraw, kind: str, cx: float, cy: float, r: float, color) -> None:
    """Small original vector glyphs for bullet tiles (no emoji, no third-party art)."""
    w = 7
    if kind == "deck":
        # Stacked course cards with a play triangle.
        d.rounded_rectangle((cx - r * 0.8, cy - r * 0.7, cx + r * 0.55, cy + r * 0.7),
                             radius=10, outline=color, width=w)
        d.rounded_rectangle((cx - r * 0.55, cy - r * 0.45, cx + r * 0.8, cy + r * 0.95),
                             radius=10, outline=color, width=w)
        d.polygon([(cx - r * 0.12, cy - r * 0.28), (cx - r * 0.12, cy + r * 0.34),
                   (cx + r * 0.34, cy + r * 0.03)], fill=color)
    elif kind == "home":
        d.line([(cx - r, cy + r * 0.1), (cx, cy - r * 0.85), (cx + r, cy + r * 0.1)],
               fill=color, width=w, joint="curve")
        d.rounded_rectangle((cx - r * 0.62, cy + r * 0.05, cx + r * 0.62, cy + r * 0.95),
                            radius=8, outline=color, width=w)
        d.rectangle((cx - r * 0.14, cy + r * 0.42, cx + r * 0.14, cy + r * 0.95), fill=color)
    elif kind == "flip":
        # Two clearly separated rounded chevrons (< >); wide spacing keeps the
        # pair readable even at the 84px bullet-tile size.
        _chevron(d, cx - r * 0.66, cy, -1, r * 0.82, w, color)
        _chevron(d, cx + r * 0.66, cy, +1, r * 0.82, w, color)
    elif kind == "ray":
        d.ellipse((cx - r * 0.22, cy - r * 0.22, cx + r * 0.22, cy + r * 0.22), fill=color)
        for a in (-0.7, 0.0, 0.7):
            x0 = cx + math.cos(a) * r * 0.4
            y0 = cy + math.sin(a) * r * 0.4
            x1 = cx + math.cos(a) * r * 0.95
            y1 = cy + math.sin(a) * r * 0.95
            d.line([(x0, y0), (x1, y1)], fill=color, width=5)
    elif kind == "pulse":
        d.line([(cx - r, cy), (cx - r * 0.45, cy), (cx - r * 0.2, cy - r * 0.7),
                (cx + r * 0.1, cy + r * 0.7), (cx + r * 0.35, cy), (cx + r, cy)],
               fill=color, width=w, joint="curve")
    elif kind == "window":
        d.rounded_rectangle((cx - r, cy - r * 0.75, cx + r * 0.55, cy + r * 0.75),
                            radius=10, outline=color, width=w)
        d.rounded_rectangle((cx - r * 0.35, cy - r * 0.35, cx + r, cy + r * 0.95),
                            radius=10, outline=color, width=w)
    elif kind == "notes":
        d.rounded_rectangle((cx - r * 0.7, cy - r, cx + r * 0.7, cy + r),
                            radius=10, outline=color, width=w)
        for i, yy in enumerate((-0.45, -0.05, 0.35)):
            d.line([(cx - r * 0.4, cy + r * yy), (cx + r * (0.4 if i < 2 else 0.05), cy + r * yy)],
                   fill=color, width=5)
    elif kind == "timer":
        d.ellipse((cx - r * 0.8, cy - r * 0.6, cx + r * 0.8, cy + r * 1.0),
                  outline=color, width=w)
        d.line([(cx, cy - r * 0.6), (cx, cy - r * 1.05)], fill=color, width=w)
        d.line([(cx, cy + r * 0.2), (cx + r * 0.38, cy - r * 0.12)], fill=color, width=6)
    elif kind == "laser":
        d.ellipse((cx - r * 0.3, cy - r * 0.3, cx + r * 0.3, cy + r * 0.3), fill=color)
        d.ellipse((cx - r * 0.75, cy - r * 0.75, cx + r * 0.75, cy + r * 0.75),
                  outline=color, width=5)
        d.line([(cx + r * 0.55, cy - r * 0.55), (cx + r * 1.05, cy - r * 1.05)],
               fill=color, width=6)
    elif kind == "spot":
        d.ellipse((cx - r, cy - r, cx + r, cy + r), outline=color, width=w)
        d.ellipse((cx - r * 0.45, cy - r * 0.45, cx + r * 0.45, cy + r * 0.45),
                  outline=CYAN, width=5)
    elif kind == "fade":
        # Fading dot trail: one solid core plus two shrinking, alpha-faded
        # echoes (distinct from the concentric "spot" rings).
        d.ellipse((cx - r * 0.62, cy - r * 0.30, cx - r * 0.02, cy + r * 0.30), fill=color)
        for dx, rr, alpha in ((r * 0.30, r * 0.20, 170), (r * 0.62, r * 0.13, 90)):
            d.ellipse((cx + dx - rr, cy - rr, cx + dx + rr, cy + rr), fill=color + (alpha,))
    elif kind == "shield":
        pts = [(cx, cy - r), (cx + r * 0.82, cy - r * 0.6), (cx + r * 0.72, cy + r * 0.18),
               (cx, cy + r), (cx - r * 0.72, cy + r * 0.18), (cx - r * 0.82, cy - r * 0.6)]
        d.line(pts + [pts[0]], fill=color, width=w, joint="curve")
        d.line([(cx - r * 0.34, cy + r * 0.02), (cx - r * 0.08, cy + r * 0.3),
                (cx + r * 0.42, cy - r * 0.3)], fill=color, width=w, joint="curve")
    elif kind == "settings":
        d.ellipse((cx - r * 0.55, cy - r * 0.55, cx + r * 0.55, cy + r * 0.55),
                  outline=color, width=w)
        for k in range(8):
            a = k * math.pi / 4
            x0 = cx + math.cos(a) * r * 0.62
            y0 = cy + math.sin(a) * r * 0.62
            x1 = cx + math.cos(a) * r * 0.95
            y1 = cy + math.sin(a) * r * 0.95
            d.line([(x0, y0), (x1, y1)], fill=color, width=w)
    elif kind == "legal":
        d.rounded_rectangle((cx - r * 0.7, cy - r, cx + r * 0.7, cy + r), radius=10,
                            outline=color, width=w)
        d.line([(cx - r * 0.35, cy - r * 0.4), (cx + r * 0.35, cy - r * 0.4)], fill=color, width=6)
        d.line([(cx - r * 0.35, cy), (cx + r * 0.35, cy)], fill=color, width=6)
        d.line([(cx - r * 0.35, cy + r * 0.4), (cx + r * 0.1, cy + r * 0.4)], fill=color, width=6)
    elif kind == "lang":
        d.rounded_rectangle((cx - r, cy - r * 0.8, cx + r, cy + r * 0.8), radius=12,
                            outline=color, width=w)
        draw_center(d, cx, cy + 2, "文", font(int(r * 1.05), 700), color)
    else:
        d.ellipse((cx - r * 0.5, cy - r * 0.5, cx + r * 0.5, cy + r * 0.5), fill=color)


def _chevron(d: ImageDraw.ImageDraw, cx: float, cy: float, direction: int,
             size: float, width: int, fill) -> None:
    arm = size
    tip_x = cx + direction * arm * 0.5
    back_x = cx - direction * arm * 0.5
    y_top = cy - arm * 0.62
    y_bot = cy + arm * 0.62
    pts = [(back_x, y_top), (tip_x, cy), (back_x, y_bot)]
    d.line(pts, fill=fill, width=width, joint="curve")
    rr = width / 2.0
    for x, y in pts:
        d.ellipse((x - rr, y - rr, x + rr, y + rr), fill=fill)


def pill_text(canvas: Image.Image, box: tuple[int, int, int, int], text: str,
              bg, fg=WHITE, size: int = 30) -> None:
    x0, y0, x1, y1 = box
    d = ImageDraw.Draw(canvas)
    d.rounded_rectangle(box, radius=(y1 - y0) // 2, fill=bg)
    draw_center(d, (x0 + x1) / 2, (y0 + y1) / 2 + 1, text, font(size, 700), fg)


def load_shot(name: str) -> Image.Image:
    path = SCREENS_DIR / name
    if not path.exists():
        sys.stderr.write(
            f"ERROR: required screenshot not found: {path}\n"
            "       Generate the real Compose screens first:\n"
            "       JAVA_HOME=$HOME/.local/share/mise/installs/java/temurin-21 "
            "ANDROID_HOME=$HOME/Library/Android/sdk "
            "./gradlew --offline :app:recordStoreScreens\n"
        )
        raise SystemExit(2)
    img = Image.open(path)
    print(f"[..] {name:38s} {img.size[0]}x{img.size[1]}")
    return img


def save_jpg(image: Image.Image, path: Path) -> int:
    path.parent.mkdir(parents=True, exist_ok=True)
    rgb = image.convert("RGB")
    quality = 92
    while quality >= 55:
        buf = io.BytesIO()
        rgb.save(buf, format="JPEG", quality=quality, optimize=True)
        data = buf.getvalue()
        if len(data) <= MAX_BYTES or quality == 55:
            path.write_bytes(data)
            return len(data)
        quality -= 4
    raise RuntimeError(f"could not compress {path.name} under {MAX_BYTES} bytes")


# --------------------------------------------------------------------------- #
# Detail layouts (five store frames, 2560x1440)
# --------------------------------------------------------------------------- #

LEFT_FRAME_AREA = (110, 320, 1620, 1330)
RIGHT_CARDS_X = (1680, 2450)


def _three_cards(c: Image.Image, rows: list[tuple[str, tuple, str, str]], pill: str,
                 pill_bg=BRAND) -> None:
    x0, x1 = RIGHT_CARDS_X
    ry = 350
    for glyph, accent, title, body in rows:
        bullet_card(c, (x0, ry, x1, ry + 250), title, body, accent, glyph=glyph)
        ry += 292
    pill_text(c, (x0, 1262, x1, 1330), pill, pill_bg, size=28)
    detail_footer(c)


def render_detail_1(home: Image.Image) -> Image.Image:
    c = new_canvas()
    detail_header(c, 1, "导入 PDF，回到你的课件首页", "PDF import · hash library · home shelf")
    paste_screen(c, home, contain_box(LEFT_FRAME_AREA, home.size))
    _three_cards(c, [
        ("deck", BRAND, "PDF / SAF 与分享导入",
         "打开本地 PDF 或从文件分享进入；字节以 SHA-256 命名复制进私有库，同一文件导入三次只存一份、索引去重。"),
        ("home", BRAND_INK, "首页课件库与原创样片",
         "内置代码生成的原创 11 页中英双语样片；卡片显示页数、来源与续播位置，最近阅读一键回到上次页。"),
        ("shield", GREEN, "零权限 · 全离线",
         "Manifest 不声明任何 uses-permission、无 INTERNET；课件、笔记与设置只写应用私有目录。"),
    ], "真实 Compose JVM 渲染 · 非设备截图")
    return c


def render_detail_2(audience_laser: Image.Image) -> Image.Image:
    c = new_canvas()
    detail_header(c, 2, "W1 观众窗：四通道等价翻页", "Audience window · four equivalent channels")
    paste_screen(c, audience_laser, contain_box(LEFT_FRAME_AREA, audience_laser.size))
    _three_cards(c, [
        ("flip", BRAND, "翻页、跳转与回首页",
         "上一页 / 下一页、跳页、Home / End 与缩略图跳转；每次翻页持久化 dwell 与续播位置。"),
        ("ray", BRAND_INK, "手柄射线与键盘同路",
         "控制器射线经 LayoutCoordinates 逆映射到归一化画布；注视捏合、手柄、物理键盘分发同一意图。"),
        ("pulse", GREEN, "克制的触觉节拍",
         "翻页 32/220/12ms、激光锁定 40/180/18ms 等四档 cue；设置可关，平台不可用时静默降级。"),
    ], "PointerMath 归一化映射 · 像素级测试", pill_bg=BRAND_INK)
    return c


def render_detail_3(presenter: Image.Image) -> Image.Image:
    c = new_canvas()
    detail_header(c, 3, "W2 演讲者窗：备注、计时与缩略图", "Presenter window · notes · timer · thumbnails")
    paste_screen(c, presenter, contain_box(LEFT_FRAME_AREA, presenter.size))
    _three_cards(c, [
        ("window", BRAND, "同次更新的演讲台",
         "当前页大图、下一页预览、备注、dwell 计时与缩略图条在同一个状态流里一次重组。"),
        ("notes", BRAND_INK, "多行备注与防抖落盘",
         "中英多行备注经 500ms 防抖写入原子 JSON；定时 flush，异常截断后由 .bak 恢复。"),
        ("timer", RED_INK, "超时提醒与变色",
         "单页 dwell 可设 30 秒演练；超时计时转 OvertimeRed 并触发 60/120/24ms 触觉 cue。"),
    ], "1000×760dp 演讲者窗 · 与 W1 状态一致", pill_bg=AMBER_INK)
    return c


def render_detail_4(audience_spot: Image.Image) -> Image.Image:
    c = new_canvas()
    detail_header(c, 4, "激光与聚光：把注意力带到一页", "Laser pointer · spotlight · three colours")
    paste_screen(c, audience_spot, contain_box(LEFT_FRAME_AREA, audience_spot.size))
    _three_cards(c, [
        ("laser", BRAND_INK, "三色激光点",
         "品牌青 #12B5AC、暖红 #D24B5E、琥珀 #B97E1F；12dp 柔光晕加 2dp 实芯，瞄准 40%、按住全亮。"),
        ("spot", BRAND, "聚光半径全程可调",
         "半径为画布宽 8%–25%（默认 14%）；EvenOdd 挖空的浅白玻璃压暗圈外，圈内全亮加 1dp 光环，绝不用黑纱。"),
        ("fade", GREEN, "松手 3 秒淡出与减动效",
         "释放后光点保留并在 3 秒内线性淡出；系统减动效时静止；15 帧角点与三色像素断言锁定颜色。"),
    ], "Roborazzi 像素门 · 全帧无纯黑通道", pill_bg=BRAND_INK)
    return c


def render_detail_5(settings_zh: Image.Image, settings_en: Image.Image) -> Image.Image:
    c = new_canvas()
    detail_header(c, 5, "设置、双语与零权限承诺", "Settings · zh/en · zero permissions")
    paste_screen(c, settings_zh, contain_box((110, 290, 760, 1350), settings_zh.size), radius=40)
    paste_screen(c, settings_en, contain_box((800, 290, 1330, 1350), settings_en.size), radius=40)
    card_box = (1400, 330, 2450, 1330)
    glass_card(c, card_box, radius=40)
    d = ImageDraw.Draw(c)
    items = [
        (BRAND, "中英双语即时切换",
         "zh 默认与 en 全套键表；设置切换后两个窗口、法律页与测试文案都按同一键表重组。"),
        (BRAND_INK, "显示与触觉偏好",
         "三档字号经 LocalDensity、高对比玻璃、减少动效、触觉开关；激光三色与聚光半径 8%–25%（默认 14%）。"),
        (GREEN, "零权限 · 无 INTERNET",
         "AndroidManifest 零 uses-permission；仅可选 vr.headtracking 元数据；allowBackup=false。"),
        (AMBER_INK, "隐私与法律随包",
         "PRIVACY.md 与 assets/legal 内的 MIT、第三方声明、隐私政策；清空全部数据走二次确认。"),
    ]
    ty = 380
    title_f = font(40, 700)
    body_f = font(28, 400)
    for accent, title, body in items:
        d.ellipse((1440, ty + 12, 1460, ty + 32), fill=accent)
        d.text((1484, ty), title, font=title_f, fill=INK)
        draw_wrapped(d, body, (1484, ty + 62), body_f, INK2, max_width=920, line_gap=8)
        ty += 232
    detail_footer(c)
    return c


# --------------------------------------------------------------------------- #
# Marketing posters
# --------------------------------------------------------------------------- #

def render_wide_poster(laser: Image.Image, spotlight: Image.Image,
                       presenter: Image.Image) -> Image.Image:
    """2560x1440 hero: bilingual hook + W1 laser + W1 spotlight + W2 window."""
    c = new_canvas()
    d = ImageDraw.Draw(c)

    # Brand lockup: generated compliant icon tile + wordmark.
    icon_path = OUT_DIR / "icon-1024.png"
    if icon_path.exists():
        icon = Image.open(icon_path).convert("RGBA").resize((128, 128), Image.Resampling.LANCZOS)
        tile_box = (110, 112, 238, 240)
        sh = Image.new("RGBA", (W, H), (0, 0, 0, 0))
        sd = ImageDraw.Draw(sh)
        sd.rounded_rectangle((110, 126, 238, 254), radius=32, fill=SHADOW + (70,))
        sh = sh.filter(ImageFilter.GaussianBlur(18))
        c.alpha_composite(sh)
        c.paste(icon, (tile_box[0], tile_box[1]), rounded_mask((128, 128), 32))
        d.rounded_rectangle(tile_box, radius=32, outline=(255, 255, 255, 240), width=4)
    d.text((268, 118), "空间课件", font=font(60, 700), fill=INK)
    d.text((270, 190), "SlideSpace", font=font(32, 600), fill=BRAND_INK)

    # Hook title: 132px >= 6% of the 1440px height (86px floor).
    d.text((108, 300), "空间课件", font=font(132, 700), fill=BRAND)
    d.text((108, 452), "双窗开讲", font=font(132, 700), fill=BRAND_INK)
    d.text((114, 628), "Spatial dual-window PDF lecturer",
           font=font(36, 600), fill=INK2)
    draw_wrapped(d, "纯白液态玻璃双窗 · 离线演讲 · 激光聚光 · MIT 开源",
                 (114, 690), font(34, 400), INK2, max_width=880, line_gap=10)

    pills = [
        ("PDF/SAF 导入 · SHA-256 哈希去重", BRAND),
        ("W1 观众窗 + W2 演讲者窗 · 备注计时", BRAND_INK),
        ("三色激光 · 聚光半径 · 中英双语 · 零权限", GREEN),
    ]
    py = 800
    for text, bg in pills:
        pf = font(30, 700)
        tw, _ = text_size(d, text, pf)
        box = (110, py, 110 + tw + 72, py + 74)
        pill_text(c, box, text, bg, fg=WHITE, size=30)
        py += 92

    # Right-stage collage: W1 laser hero (exact 16:9 area), W1 spotlight inset
    # bottom-left, W2 presenter floating over the hero's lower-right.
    box_a = (1030, 170, 2470, 980)  # 1440x810 == 16:9
    paste_screen(c, laser, box_a, radius=44)
    frame_tag(c, box_a[0] + 26, box_a[1] + 24, "W1 观众窗 · 激光")

    box_c = (1030, 1020, 1606, 1344)  # 576x324 == 16:9
    paste_screen(c, spotlight, box_c, radius=36)
    frame_tag(c, box_c[0] + 18, box_c[1] + 16, "W1 · 聚光", size=24)

    # W2 floats below the W1 control bar (which ends around y=918 in this
    # scaled hero) and overlaps only the hero frame's bottom glass rim.
    area_b = (1680, 940, 2470, 1344)
    box_b = contain_box(area_b, presenter.size)
    paste_screen(c, presenter, box_b, radius=40)
    # Nearly squared chip with a tight inset fully covers the presenter frame's
    # own teal header logo at the top-left corner (no cyan sliver). The chip
    # uses the deep brand ink (never the near-black Ink1 text colour) so the
    # store art obeys the no-near-black-fill rule.
    frame_tag(c, box_b[0] + 10, box_b[1] + 14, "W2 演讲者窗", bg=BRAND, size=24, radius=10)

    detail_footer(c)
    return c


def render_square_poster() -> Image.Image:
    """1024x1024 square poster: R1001 glass card + mark lockup + hook + chip."""
    c = new_canvas((SQ, SQ))
    d = ImageDraw.Draw(c)

    layer1_path = ROOT / "app/src/main/res/drawable-nodpi/icon_3d_layer_1.png"
    layer2_path = ROOT / "app/src/main/res/drawable-nodpi/icon_3d_layer_2.png"
    if not layer1_path.exists() or not layer2_path.exists():
        raise SystemExit(
            "ERROR: R1001 layers missing; run tools/make_app_icons.py first "
            "(uv run --no-project --with pillow python3 -I tools/make_app_icons.py)."
        )
    art = Image.new("RGBA", (SQ, SQ), (0, 0, 0, 0))
    art.alpha_composite(Image.open(layer1_path).convert("RGBA"))
    art.alpha_composite(Image.open(layer2_path).convert("RGBA"))
    # Crop at alpha > 0 so the soft shadow tail is kept whole; a higher cut-off
    # leaves a visible hard rectangular edge where the shadow is truncated.
    crop_box = art.getchannel("A").point(lambda v: 255 if v > 0 else 0).getbbox()
    if crop_box is None:
        raise SystemExit("ERROR: R1001 card/mark layers produced no pixels.")
    art = art.crop(crop_box)
    hero_area = (104, 40, 920, 640)
    hb = contain_box(hero_area, art.size)
    hero = art.resize((hb[2] - hb[0], hb[3] - hb[1]), Image.Resampling.LANCZOS)
    c.alpha_composite(hero, (hb[0], hb[1]))

    draw_center(d, SQ / 2, 724, "空间课件", font(96, 700), BRAND)
    draw_center(d, SQ / 2, 818, "SlideSpace", font(52, 700), BRAND_INK)
    draw_center(d, SQ / 2, 884, "双窗开讲 · 激光聚光 · 离线 MIT", font(32, 400), INK2)
    chip = "PICO Space Program 参赛作品 · MIT 开源 · 零权限"
    cf = font(26, 700)
    cw, _ = text_size(d, chip, cf)
    box = ((SQ - cw - 80) / 2, 932, (SQ + cw + 80) / 2, 996)
    pill_text(c, box, chip, BRAND, fg=WHITE, size=26)
    return c


# --------------------------------------------------------------------------- #
# Main
# --------------------------------------------------------------------------- #

def main() -> int:
    shots = {
        # S13: detail-1 leads with the real recent-deck library shelf frame
        # (three rows + relative meta), matching the "home library / recent
        # continue" copy on detail-1.
        "home": load_shot("real-audience-home-library-zh.png"),
        "audience_laser": load_shot("real-window-audience-zh.png"),
        "presenter": load_shot("real-window-presenter-zh.png"),
        "audience_spot": load_shot("real-window-audience-en.png"),
        "settings_zh": load_shot("real-leaf-settings-zh.png"),
        "settings_en": load_shot("real-leaf-settings-en.png"),
    }
    jobs: list[tuple[str, Image.Image, tuple[int, int]]] = [
        ("detail-1.jpg", render_detail_1(shots["home"]), (W, H)),
        ("detail-2.jpg", render_detail_2(shots["audience_laser"]), (W, H)),
        ("detail-3.jpg", render_detail_3(shots["presenter"]), (W, H)),
        ("detail-4.jpg", render_detail_4(shots["audience_spot"]), (W, H)),
        ("detail-5.jpg", render_detail_5(shots["settings_zh"], shots["settings_en"]), (W, H)),
        ("poster-2560x1440.jpg",
         render_wide_poster(shots["audience_laser"], shots["audience_spot"], shots["presenter"]),
         (W, H)),
        ("square-poster-1024.jpg", render_square_poster(), (SQ, SQ)),
    ]
    ok = True
    for name, image, expected in jobs:
        path = OUT_DIR / name
        nbytes = save_jpg(image, path)
        with Image.open(path) as check:
            size_ok = check.size == expected
            fmt_ok = check.format == "JPEG"
        good = size_ok and fmt_ok and nbytes <= MAX_BYTES
        ok = ok and good
        print(f"[{'ok' if good else 'FAIL'}] store/{name} {expected[0]}x{expected[1]} "
              f"JPEG {nbytes // 1024} KiB")
    print("Store asset pipeline complete: five detail frames + hero posters from real Compose renders."
          if ok else "ERROR: one or more store assets failed verification.")
    return 0 if ok else 1


if __name__ == "__main__":
    raise SystemExit(main())
