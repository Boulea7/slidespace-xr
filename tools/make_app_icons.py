#!/usr/bin/env python3
# -*- coding: utf-8 -*-
"""SlideSpace app launcher icon + PXRC-Package-R1001 spatial 3D icon pipeline.

Original SlideSpace artwork drawn with Pillow vector primitives (no third-party
art): an opaque white-to-cool-gray background with a #12B5AC cyan light pool
(layer_0), a pure-white liquid-glass 16:9 card with a 1dp gradient reflective
rim and a soft cool shadow (layer_1), and the original front mark — a cyan
laser dot inside a spotlight ring flanked by the two page-flip chevrons
(layer_2). The front mark is auto-fitted into a safe rect that keeps >= 15%
padding from the card on every side, so the Vibe Lab starter checker
(``vibelab-starter/tools/make_icon.py --check``) reports PASS (the hard FAIL
line is 8%, the PASS line is 12%).

Outputs:
  app/src/main/res/drawable-nodpi/icon_3d_layer_0.png .. icon_3d_layer_2.png
      Six R1001 colour layers (1024x1024) — the SPEC-pinned canonical paths
      (SPEC §6/§11 evidence table).
  app/src/main/res/drawable/icon_3d_layer_0.png .. icon_3d_sdf_2.png
      Byte-identical mirror of the six layers. The Vibe Lab starter checker
      (``vibelab-starter/tools/make_icon.py --check``) hard-codes
      ``app/src/main/res/drawable/``; ``values/drawables_3d.xml`` references
      ``@drawable/icon_3d_*`` which resolves from either qualifier folder.
  app/src/main/res/drawable-nodpi/icon_3d_sdf_0.png .. icon_3d_sdf_2.png
      Grayscale depth/SDF masks in the same role order as values/drawables_3d.xml.
  app/src/main/res/mipmap-xxxhdpi/ic_spatial_launcher.png
      192x192 flat launcher icon = flattened three-layer stack.
  store/icon-1024.png / store/icon-1024.jpg
      1024x1024 store form icon (PNG master + JPEG <= 4 MiB).
  store/poster-2560x1440.jpg / store/square-poster-1024.jpg
      Brand vector posters (the richer screenshot hero frames are produced by
      tools/make_store_assets.py and overwrite these).

Run with any Pillow-enabled interpreter, e.g. ephemeral uv:

  uv run --no-project --with pillow python3 -I tools/make_app_icons.py

or a local virtualenv that has Pillow installed.

Then verify the R1001 margin/opacity contract with the Vibe Lab starter
checker (``vibelab-starter/tools/make_icon.py --check --root <repo-root>``);
the checker reports FAIL=0 for this pipeline.

The script is MIT-licensed original tooling for the MIT-licensed SlideSpace
project (Copyright (c) 2026 Boulea7); the pipeline shape is adapted from the
matrix sibling musicspace-xr (MIT).
"""

from __future__ import annotations

import argparse
import io
import shutil
import sys
from pathlib import Path

try:
    from PIL import Image, ImageDraw, ImageFilter, ImageFont
except ImportError:  # pragma: no cover
    sys.stderr.write(
        "ERROR: Pillow is required. Run with a Pillow-enabled interpreter "
        "or `uv run --no-project --with pillow python3 tools/make_app_icons.py`.\n"
    )
    raise SystemExit(2)

ROOT = Path(__file__).resolve().parent.parent
S = 1024

# ---- SlideTokens.kt brand palette (RGB) -----------------------------------
WHITE = (255, 255, 255)
BG_TOP = (255, 255, 255)          # Paper2 / CanvasPaper
BG_BOTTOM = (232, 238, 240)       # cool light gray (#E8EEF0)
BRAND_INK = (11, 83, 77)          # #0B534D
BRAND_INK_STRONG = (8, 63, 59)    # #083F3B
LASER_CYAN = (18, 181, 172)       # #12B5AC default laser
LASER_GLOW = (55, 224, 214)       # #37E0D6 glow only
SPOT_GLASS = (244, 246, 250)      # #F4F6FA spotlight outside glass
SHADOW_TINT = (11, 63, 59)        # cool brand-ink shadow

# Shared 1024-canvas geometry. The layer_1 card is a strict 16:9 rectangle
# centred on the canvas; its alpha>=128 bbox is what make_icon --check measures
# (the rim extends a few px). MARK_SAFE insets 15% of the nominal card on every
# axis; the front mark is auto-fitted into it.
CARD_BOX = (128, 288, 896, 736)   # 768 x 448 = 16:9, centre (512, 512)
CARD_RADIUS = 96
CARD_W = CARD_BOX[2] - CARD_BOX[0]
CARD_H = CARD_BOX[3] - CARD_BOX[1]
MARK_SAFE = (
    int(round(CARD_BOX[0] + 0.15 * CARD_W)),
    int(round(CARD_BOX[1] + 0.15 * CARD_H)),
    int(round(CARD_BOX[2] - 0.15 * CARD_W)),
    int(round(CARD_BOX[3] - 0.15 * CARD_H)),
)

JPG_ICON_MAX = 4 * 1024 * 1024
JPG_POSTER_MAX = 5 * 1024 * 1024


# --------------------------------------------------------------------------- #
# Helpers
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


def vertical_gradient(size: tuple[int, int], top, bottom) -> Image.Image:
    w, h = size
    column = Image.new("RGB", (1, h))
    px = column.load()
    for y in range(h):
        t = y / max(1, h - 1)
        px[0, y] = tuple(int(top[i] + (bottom[i] - top[i]) * t) for i in range(3))  # type: ignore
    return column.resize((w, h), Image.Resampling.BILINEAR)


def rounded_mask(size: tuple[int, int], radius: int) -> Image.Image:
    m = Image.new("L", size, 0)
    ImageDraw.Draw(m).rounded_rectangle((0, 0, size[0] - 1, size[1] - 1),
                                        radius=radius, fill=255)
    return m


def alpha_bbox(image: Image.Image, threshold: int = 128):
    alpha = image.convert("RGBA").getchannel("A")
    return alpha.point(lambda v: 255 if v >= threshold else 0).getbbox()


def fit_mark_into(mark: Image.Image, safe_box: tuple[int, int, int, int]) -> Image.Image:
    """Crop the mark to its alpha>=128 bbox, scale to fit ``safe_box`` and
    centre it on a fresh 1024 transparent layer (guarantees the margin)."""
    bbox = alpha_bbox(mark)
    if bbox is None:
        return mark
    cropped = mark.crop(bbox)
    sx0, sy0, sx1, sy1 = safe_box
    safe_w, safe_h = sx1 - sx0, sy1 - sy0
    scale = min(safe_w / cropped.width, safe_h / cropped.height)
    new_w = max(1, int(round(cropped.width * scale)))
    new_h = max(1, int(round(cropped.height * scale)))
    scaled = cropped.resize((new_w, new_h), Image.Resampling.LANCZOS)
    out = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    out.alpha_composite(scaled, (sx0 + (safe_w - new_w) // 2, sy0 + (safe_h - new_h) // 2))
    return out


def save_png(image: Image.Image, path: Path) -> int:
    path.parent.mkdir(parents=True, exist_ok=True)
    image.save(path, format="PNG", optimize=True)
    return path.stat().st_size


def save_jpg(image: Image.Image, path: Path, max_bytes: int) -> int:
    path.parent.mkdir(parents=True, exist_ok=True)
    rgb = image.convert("RGB")
    quality = 92
    while quality >= 55:
        buf = io.BytesIO()
        rgb.save(buf, format="JPEG", quality=quality, optimize=True)
        data = buf.getvalue()
        if len(data) <= max_bytes or quality == 55:
            path.write_bytes(data)
            return len(data)
        quality -= 4
    raise RuntimeError(f"could not compress {path.name} under {max_bytes} bytes")


# --------------------------------------------------------------------------- #
# Layer 0: opaque white -> cool-gray gradient + cyan light pool
# --------------------------------------------------------------------------- #

def render_background() -> Image.Image:
    img = vertical_gradient((S, S), BG_TOP, BG_BOTTOM).convert("RGBA")
    glow = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow)
    # Signature #12B5AC light pool (top-left) and a faint cool brand-ink bounce
    # (bottom-right); blurred so the layer stays a soft lighting field.
    gd.ellipse((-160, -200, 620, 560), fill=LASER_CYAN + (46,))
    gd.ellipse((560, 560, 1340, 1340), fill=BRAND_INK + (26,))
    gd.ellipse((620, -220, 1120, 260), fill=LASER_GLOW + (22,))
    glow = glow.filter(ImageFilter.GaussianBlur(130))
    img.alpha_composite(glow)
    # The base gradient is fully opaque and compositing keeps alpha == 255.
    return img


# --------------------------------------------------------------------------- #
# Layer 1: pure white liquid-glass 16:9 card + reflective rim + soft shadow
# --------------------------------------------------------------------------- #

def render_card_layer() -> Image.Image:
    layer = Image.new("RGBA", (S, S), (0, 0, 0, 0))
    x0, y0, x1, y1 = CARD_BOX

    # Soft cool drop shadow; peak alpha stays below the 128 bbox threshold so
    # the checker measures the card itself.
    # Fully transparent base carries the tint colour so the blur never mixes
    # black into the soft edge (non-premultiplied RGBA blur darkens fringes).
    shadow = Image.new("RGBA", (S, S), SHADOW_TINT + (0,))
    sd = ImageDraw.Draw(shadow)
    sd.rounded_rectangle((x0, y0 + 24, x1, y1 + 24), radius=CARD_RADIUS,
                         fill=SHADOW_TINT + (88,))
    shadow = shadow.filter(ImageFilter.GaussianBlur(28))
    layer.alpha_composite(shadow)

    # Pure white liquid-glass card with a barely-there cool vertical gradient.
    card = vertical_gradient((CARD_W, CARD_H), WHITE, (240, 248, 248)).convert("RGBA")
    layer.paste(card, (x0, y0), rounded_mask((CARD_W, CARD_H), CARD_RADIUS))

    d = ImageDraw.Draw(layer)
    # 1dp-equivalent gradient reflective edge: bright white outer rim plus a
    # faint cyan inner hairline (never a dark stroke).
    d.rounded_rectangle(CARD_BOX, radius=CARD_RADIUS,
                        outline=(255, 255, 255, 240), width=6)
    d.rounded_rectangle((x0 + 10, y0 + 10, x1 - 10, y1 - 10),
                        radius=CARD_RADIUS - 10, outline=LASER_CYAN + (40,), width=2)
    # Top specular sheen.
    # White zero-alpha base (not black) so the blur stays white, then clip the
    # sheen to the rounded card so no rectangular fringe leaks past the corners.
    sheen = Image.new("RGBA", (CARD_W, CARD_H), WHITE + (0,))
    shd = ImageDraw.Draw(sheen)
    shd.rounded_rectangle((0, 0, CARD_W - 1, int(CARD_H * 0.42)),
                          radius=CARD_RADIUS, fill=(255, 255, 255, 60))
    sheen = sheen.filter(ImageFilter.GaussianBlur(18))
    clip = rounded_mask((CARD_W, CARD_H), CARD_RADIUS)
    sheen.putalpha(Image.composite(sheen.getchannel("A"), Image.new("L", sheen.size, 0), clip))
    layer.alpha_composite(sheen, (x0, y0))
    return layer


# --------------------------------------------------------------------------- #
# Layer 2: original cyan laser dot + spotlight ring + double flip arrows
# --------------------------------------------------------------------------- #

def _chevron(d: ImageDraw.ImageDraw, cx: float, cy: float, direction: int,
             size: float, width: int, fill) -> None:
    """Rounded page-flip chevron. direction=-1 points left, +1 points right."""
    arm = size
    tip_x = cx + direction * arm * 0.5
    back_x = cx - direction * arm * 0.5
    y_top = cy - arm * 0.62
    y_bot = cy + arm * 0.62
    pts = [(back_x, y_top), (tip_x, cy), (back_x, y_bot)]
    d.line(pts, fill=fill, width=width, joint="curve")
    r = width / 2.0
    for x, y in (pts[0], pts[1], pts[2]):
        d.ellipse((x - r, y - r, x + r, y + r), fill=fill)


def radial_glow(size: int, center: tuple[float, float], radius: float,
                color: tuple[int, int, int], peak_alpha: int, steps: int = 28) -> Image.Image:
    """Smooth radial glow whose alpha falls to exactly 0 at ``radius``.

    Unlike a blurred hard ellipse this has no rectangular/cut edge when the
    layer is later cropped to the stroke bbox for safe-fit scaling.
    """
    layer = Image.new("RGBA", (size, size), (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    cx, cy = center
    for i in range(steps, 0, -1):
        t = i / steps  # 1 at the outer edge, ~0 at the centre
        r = radius * t
        alpha = int(round(peak_alpha * (1.0 - t) ** 2))
        if alpha <= 0:
            continue
        d.ellipse((cx - r, cy - r, cx + r, cy + r), fill=color + (alpha,))
    return layer.filter(ImageFilter.GaussianBlur(max(2, radius * 0.03)))


def render_mark_layer() -> Image.Image:
    mark = Image.new("RGBA", (S, S), (0, 0, 0, 0))

    # Soft cyan radial halo behind the laser dot / ring (smooth falloff, no
    # hard crop edge).
    mark.alpha_composite(radial_glow(S, (512, 512), 196, LASER_GLOW, 78))

    d = ImageDraw.Draw(mark)

    # Spotlight ring: deep brand-ink structural circle with a cyan inner accent.
    d.ellipse((512 - 128, 512 - 128, 512 + 128, 512 + 128),
              outline=BRAND_INK + (255,), width=16)
    d.ellipse((512 - 104, 512 - 104, 512 + 104, 512 + 104),
              outline=LASER_CYAN + (255,), width=6)

    # Double page-flip arrows flanking the ring (the W1 prev/next language).
    _chevron(d, 300, 512, direction=-1, size=92, width=26, fill=BRAND_INK + (255,))
    _chevron(d, 724, 512, direction=+1, size=92, width=26, fill=BRAND_INK + (255,))

    # Laser dot: cyan solid core with a bright centre glint.
    d.ellipse((512 - 34, 512 - 34, 512 + 34, 512 + 34), fill=LASER_CYAN + (255,))
    d.ellipse((500, 500, 524, 524), fill=(255, 255, 255, 235))

    return fit_mark_into(mark, MARK_SAFE)


# --------------------------------------------------------------------------- #
# SDF / depth masks
# --------------------------------------------------------------------------- #

def render_sdf_background() -> Image.Image:
    m = Image.new("L", (S, S), 0)
    d = ImageDraw.Draw(m)
    d.ellipse((32, 32, S - 32, S - 32), fill=255)
    m = m.filter(ImageFilter.GaussianBlur(30))
    return m.convert("RGB")


def render_sdf_card() -> Image.Image:
    m = Image.new("L", (S, S), 0)
    d = ImageDraw.Draw(m)
    d.rounded_rectangle(CARD_BOX, radius=CARD_RADIUS, fill=255)
    m = m.filter(ImageFilter.GaussianBlur(16))
    return m.convert("RGB")


def render_sdf_mark(mark_layer: Image.Image) -> Image.Image:
    m = mark_layer.getchannel("A").filter(ImageFilter.GaussianBlur(10))
    return m.convert("RGB")


# --------------------------------------------------------------------------- #
# Brand vector posters (the screenshot hero posters overwrite these later)
# --------------------------------------------------------------------------- #

def _poster_canvas(size: tuple[int, int]) -> Image.Image:
    w, h = size
    paper_top = (248, 252, 252)
    paper_bottom = (232, 240, 242)
    canvas = vertical_gradient(size, paper_top, paper_bottom).convert("RGBA")
    layer = Image.new("RGBA", size, (0, 0, 0, 0))
    d = ImageDraw.Draw(layer)
    d.ellipse((-w * 0.12, -h * 0.28, w * 0.42, h * 0.5), fill=LASER_CYAN + (30,))
    d.ellipse((w * 0.62, h * 0.55, w * 1.16, h * 1.25), fill=BRAND_INK + (24,))
    d.ellipse((w * 0.30, -h * 0.20, w * 0.86, h * 0.30), fill=LASER_GLOW + (18,))
    layer = layer.filter(ImageFilter.GaussianBlur(max(60, int(min(size) * 0.08))))
    canvas.alpha_composite(layer)
    return canvas


def _pill(canvas: Image.Image, box: tuple[int, int, int, int], text: str, bg, size: int) -> None:
    d = ImageDraw.Draw(canvas)
    d.rounded_rectangle(box, radius=(box[3] - box[1]) // 2, fill=bg)
    draw_center(d, (box[0] + box[2]) / 2, (box[1] + box[3]) / 2 + 1,
                text, font(size, 700), WHITE)


def render_wide_poster(launcher: Image.Image) -> Image.Image:
    w, h = 2560, 1440
    c = _poster_canvas((w, h))
    d = ImageDraw.Draw(c)

    # Brand lockup.
    icon = launcher.convert("RGBA").resize((132, 132), Image.Resampling.LANCZOS)
    c.paste(icon, (110, 118), rounded_mask((132, 132), 32))
    d.rounded_rectangle((110, 118, 242, 250), radius=32, outline=(255, 255, 255, 240), width=4)
    d.text((272, 122), "空间课件", font=font(62, 700), fill=BRAND_INK)
    d.text((274, 196), "SlideSpace", font=font(34, 600), fill=(11, 110, 105))

    # Big title (>= 6% of canvas height = 86px; here 148px).
    d.text((110, 360), "空间课件", font=font(148, 700), fill=BRAND_INK)
    d.text((110, 520), "双窗开讲", font=font(148, 700), fill=LASER_CYAN)
    d.text((114, 712), "Pure-white liquid-glass dual-window PDF lecturer",
           font=font(40, 600), fill=(58, 79, 76))

    pills = [
        ("PDF 课件 · SAF/分享导入 · SHA-256 私有副本", BRAND_INK),
        ("W1 观众窗 + W2 演讲者窗 · 备注计时缩略图", (11, 110, 105)),
        ("激光聚光 · 中英双语 · 零权限全离线 MIT", (63, 122, 91)),
    ]
    py = 838
    for text, bg in pills:
        pf = font(32, 700)
        tw, _ = text_size(d, text, pf)
        box = (110, py, 110 + tw + 72, py + 76)
        _pill(c, box, text, bg, 32)
        py += 92

    # Enlarged icon artwork in a glass frame on the right.
    art = launcher.convert("RGBA").resize((980, 980), Image.Resampling.LANCZOS)
    frame = (1330, 250, 2380, 1300)
    sh = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    sd = ImageDraw.Draw(sh)
    sd.rounded_rectangle((frame[0], frame[1] + 24, frame[2], frame[3] + 24),
                         radius=64, fill=SHADOW_TINT + (70,))
    sh = sh.filter(ImageFilter.GaussianBlur(34))
    c.alpha_composite(sh)
    glass = Image.new("RGBA", (frame[2] - frame[0], frame[3] - frame[1]), (255, 255, 255, 232))
    c.paste(glass, (frame[0], frame[1]), rounded_mask((frame[2] - frame[0], frame[3] - frame[1]), 64))
    art_box = (frame[0] + 35, frame[1] + 35, frame[2] - 35, frame[3] - 35)
    aw, ah = art_box[2] - art_box[0], art_box[3] - art_box[1]
    fitted = art.resize((min(aw, ah), min(aw, ah)), Image.Resampling.LANCZOS)
    c.alpha_composite(fitted, (art_box[0] + (aw - fitted.width) // 2,
                               art_box[1] + (ah - fitted.height) // 2))
    d.rounded_rectangle(frame, radius=64, outline=(255, 255, 255, 240), width=5)

    f = font(27, 500)
    d.text((110, 1364), "空间课件 SlideSpace · 开源 MIT · 全离线", font=f, fill=(95, 114, 111))
    right = "github.com/Boulea7/slidespace-xr"
    rw, _ = text_size(d, right, f)
    d.text((2450 - rw, 1364), right, font=f, fill=(95, 114, 111))
    return c


def render_square_poster(launcher: Image.Image) -> Image.Image:
    sq = 1024
    c = _poster_canvas((sq, sq))
    d = ImageDraw.Draw(c)
    art = launcher.convert("RGBA").resize((620, 620), Image.Resampling.LANCZOS)
    c.alpha_composite(art, ((sq - 620) // 2, 70))
    draw_center(d, sq / 2, 760, "空间课件", font(96, 700), BRAND_INK)
    draw_center(d, sq / 2, 852, "SlideSpace", font(52, 700), (11, 110, 105))
    chip = "PICO Space Program 参赛作品 · MIT 开源 · 零权限"
    cf = font(28, 700)
    cw, _ = text_size(d, chip, cf)
    _pill(c, ((sq - cw - 80) / 2, 906, (sq + cw + 80) / 2, 970), chip, BRAND_INK, 28)
    return c


# --------------------------------------------------------------------------- #
# Main
# --------------------------------------------------------------------------- #

def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(description="Generate SlideSpace R1001 layers, icon and brand posters.")
    parser.add_argument("--root", type=Path, default=ROOT, help="Repository root.")
    args = parser.parse_args(argv)
    root = args.root.resolve()
    drawable_nodpi = root / "app/src/main/res/drawable-nodpi"
    drawable = root / "app/src/main/res/drawable"
    mipmap = root / "app/src/main/res/mipmap-xxxhdpi/ic_spatial_launcher.png"
    store = root / "store"

    background = render_background()
    card = render_card_layer()
    mark = render_mark_layer()

    launcher = background.copy()
    launcher.alpha_composite(card)
    launcher.alpha_composite(mark)

    layer_jobs = [
        ("icon_3d_layer_0.png", background),
        ("icon_3d_layer_1.png", card),
        ("icon_3d_layer_2.png", mark),
        ("icon_3d_sdf_2.png", render_sdf_background()),
        ("icon_3d_sdf_1.png", render_sdf_card()),
        ("icon_3d_sdf_0.png", render_sdf_mark(mark)),
    ]
    ok = True
    for name, image in layer_jobs:
        path = drawable_nodpi / name
        nbytes = save_png(image, path)
        with Image.open(path) as check:
            size_ok = check.size == image.size
        if not size_ok:
            ok = False
        print(f"[{'ok' if size_ok else 'FAIL'}] {path.relative_to(root)} "
              f"{image.size[0]}x{image.size[1]} PNG {nbytes // 1024} KiB")
        # Byte-identical mirror for the starter make_icon.py --check contract,
        # which only scans res/drawable/.
        mirror = drawable / name
        mirror.parent.mkdir(parents=True, exist_ok=True)
        shutil.copyfile(path, mirror)
        print(f"[ok]   mirror  {mirror.relative_to(root)} ({nbytes // 1024} KiB)")

    for path, image in [
        (mipmap, launcher.resize((192, 192), Image.Resampling.LANCZOS)),
        (store / "icon-1024.png", launcher),
    ]:
        nbytes = save_png(image, path)
        with Image.open(path) as check:
            size_ok = check.size == image.size or path.name == "ic_spatial_launcher.png"
        if not size_ok:
            ok = False
        print(f"[{'ok' if size_ok else 'FAIL'}] {path.relative_to(root)} "
              f"{image.size[0]}x{image.size[1]} PNG {nbytes // 1024} KiB")

    jpg_bytes = save_jpg(launcher, store / "icon-1024.jpg", JPG_ICON_MAX)
    with Image.open(store / "icon-1024.jpg") as check:
        jpg_ok = check.size == (S, S) and jpg_bytes <= JPG_ICON_MAX
    ok = ok and jpg_ok
    print(f"[{'ok' if jpg_ok else 'FAIL'}] store/icon-1024.jpg 1024x1024 JPEG {jpg_bytes // 1024} KiB")

    wide = render_wide_poster(launcher)
    wide_bytes = save_jpg(wide, store / "poster-2560x1440.jpg", JPG_POSTER_MAX)
    with Image.open(store / "poster-2560x1440.jpg") as check:
        wide_ok = check.size == (2560, 1440) and wide_bytes <= JPG_POSTER_MAX
    ok = ok and wide_ok
    print(f"[{'ok' if wide_ok else 'FAIL'}] store/poster-2560x1440.jpg 2560x1440 JPEG {wide_bytes // 1024} KiB")

    square = render_square_poster(launcher)
    sq_bytes = save_jpg(square, store / "square-poster-1024.jpg", JPG_POSTER_MAX)
    with Image.open(store / "square-poster-1024.jpg") as check:
        sq_ok = check.size == (1024, 1024) and sq_bytes <= JPG_POSTER_MAX
    ok = ok and sq_ok
    print(f"[{'ok' if sq_ok else 'FAIL'}] store/square-poster-1024.jpg 1024x1024 JPEG {sq_bytes // 1024} KiB")

    # Self-measured margin contract (same metric as make_icon.py --check).
    card_bbox = alpha_bbox(card)
    mark_bbox = alpha_bbox(mark)
    if card_bbox and mark_bbox:
        cx0, cy0, cx1, cy1 = card_bbox
        mx0, my0, mx1, my1 = mark_bbox
        pads = (
            (mx0 - cx0) / (cx1 - cx0) * 100,
            (cx1 - mx1) / (cx1 - cx0) * 100,
            (my0 - cy0) / (cy1 - cy0) * 100,
            (cy1 - my1) / (cy1 - cy0) * 100,
        )
        print(f"[margin] card bbox={card_bbox} mark bbox={mark_bbox}")
        print(f"[margin] padding L/R/T/B = {pads[0]:.1f}% / {pads[1]:.1f}% / "
              f"{pads[2]:.1f}% / {pads[3]:.1f}% (contract: every side >= 12%)")
        if min(pads) < 8:
            ok = False
            print("[FAIL] margin contract violated (< 8% on some side)")
        elif min(pads) < 12:
            print("[WARN] margin in the 8-12% band")
        else:
            print("[ok] margin contract PASS (>= 12% every side)")

    print("SlideSpace icon pipeline complete." if ok else "ERROR: icon verification failed.")
    return 0 if ok else 1


if __name__ == "__main__":
    raise SystemExit(main())
