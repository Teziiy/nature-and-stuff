"""
Turns a folder of raw in-game frames into a graded, framed animated WebP: crop, colour grade, bloom, vignette, a
field-journal frame (parchment rim, moss keyline, firefly-gold glow, rounded corners), a specimen-tag speed badge
worked out from the real tick spacing, an optional name label, and small print.
"""
from pathlib import Path

import numpy as np
from PIL import Image, ImageDraw, ImageFilter

from style import (DISPLAY_I, FOREST, GOLD, INK, LABEL_R, MOSS, PARCHMENT, font, rounded_mask, save_webp, tag)

TICKS_PER_SECOND = 20


def speed_badge(ticks_per_frame, ms_per_frame):
    """Honest label from how fast game time plays back."""
    speed = (ticks_per_frame / TICKS_PER_SECOND) / (ms_per_frame / 1000)
    if speed >= 2.95:
        return f"TIME LAPSE  {round(speed)}x"
    if speed > 1.2:
        return f"SPED UP  {speed:.1f}x".replace(".0x", "x")
    if speed < 0.85:
        return f"SLOW MO  {speed:.2g}x"
    return "REAL TIME"


def grade(img, warmth=1.0, bloom=0.28, contrast=1.07, sat=1.10, vignette=0.30, lift=0.0, gamma=1.0):
    arr = np.asarray(img.convert("RGB"), np.float32) / 255
    if gamma != 1.0:
        arr = arr ** (1 / gamma)
    arr = np.clip(0.5 + (arr - 0.5) * contrast + lift, 0, 1)
    lum = (arr * [0.2126, 0.7152, 0.0722]).sum(-1, keepdims=True)
    arr = np.clip(lum + (arr - lum) * sat, 0, 1)
    # split tone: honey highlights, teal-green shadows (a woodland look)
    arr[..., 0] += (lum[..., 0] - 0.5) * 0.05 * warmth
    arr[..., 1] += (0.5 - lum[..., 0]) * 0.012 * warmth
    arr[..., 2] -= (lum[..., 0] - 0.5) * 0.06 * warmth
    arr = np.clip(arr, 0, 1)
    if bloom:
        bright = np.clip((arr - 0.6) / 0.4, 0, 1)
        b = Image.fromarray((bright * 255).astype(np.uint8), "RGB").filter(ImageFilter.GaussianBlur(img.width / 55))
        arr = np.clip(arr + np.asarray(b, np.float32) / 255 * bloom, 0, 1)
    if vignette:
        h, w = arr.shape[:2]
        yy, xx = np.mgrid[0:h, 0:w].astype(np.float32)
        r = ((xx - w / 2) / (w / 2)) ** 2 + ((yy - h / 2) / (h / 2)) ** 2
        arr *= np.clip(1 - vignette * r ** 1.5, 0.35, 1)[..., None]
    return Image.fromarray((np.clip(arr, 0, 1) * 255).astype(np.uint8), "RGB")


def crop_box(src_w, src_h, aspect, cx=0.5, cy=0.5, zoom=1.0):
    w = src_w / zoom
    h = w / aspect
    if h > src_h / zoom:
        h = src_h / zoom
        w = h * aspect
    x = min(max(cx * src_w - w / 2, 0), src_w - w)
    y = min(max(cy * src_h - h / 2, 0), src_h - h)
    return (int(x), int(y), int(x + w), int(y + h))


_FRAME_CACHE = {}


def _frame_parts(w, h, radius, glow_px):
    key = (w, h, radius, glow_px)
    if key in _FRAME_CACHE:
        return _FRAME_CACHE[key]
    rim = 5
    W, H = w + 2 * (rim + glow_px), h + 2 * (rim + glow_px)
    under = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    # firefly-gold glow
    halo = Image.new("RGBA", (W, H), (0, 0, 0, 0))
    ImageDraw.Draw(halo).rounded_rectangle((glow_px, glow_px, W - glow_px - 1, H - glow_px - 1), radius + rim, fill=GOLD + (150,))
    under.alpha_composite(halo.filter(ImageFilter.GaussianBlur(glow_px / 2.2)))
    # parchment rim with a moss keyline inside it
    d = ImageDraw.Draw(under)
    d.rounded_rectangle((glow_px, glow_px, W - glow_px - 1, H - glow_px - 1), radius + rim, fill=PARCHMENT + (255,))
    d.rounded_rectangle((glow_px + 2, glow_px + 2, W - glow_px - 3, H - glow_px - 3), radius + rim - 2, outline=MOSS + (255,), width=1)
    over = Image.new("RGBA", (w, h), (0, 0, 0, 0))
    ImageDraw.Draw(over).rounded_rectangle((0, 0, w - 1, h - 1), radius, outline=FOREST + (200,), width=2)
    parts = (under, over, rounded_mask(w, h, radius), rim)
    _FRAME_CACHE[key] = parts
    return parts


def _labels(body, badge, note, name):
    w, h = body.size
    s = max(15, w // 46)
    if badge:
        body.alpha_composite(tag(badge, size=s), (int(w * 0.018), int(w * 0.018)))
    if name:
        f = font(DISPLAY_I, int(s * 1.35))
        d = ImageDraw.Draw(body)
        x, y = int(w * 0.024), h - int(s * 1.35) - int(w * 0.03)
        for dx, dy in ((2, 2), (1, 1)):
            d.text((x + dx, y + dy), name, font=f, fill=(0, 0, 0, 150))
        d.text((x, y), name, font=f, fill=PARCHMENT + (240,))
    if note:
        f = font(LABEL_R, max(11, w // 74))
        d = ImageDraw.Draw(body)
        tw = f.getlength(note)
        x, y = w - tw - w * 0.02, h - f.size - w * 0.018
        d.text((x + 1, y + 1), note, font=f, fill=(0, 0, 0, 170))
        d.text((x, y), note, font=f, fill=(255, 255, 255, 220))
    return body


def frame_it(img, badge=None, note=None, name=None, radius=18, glow_px=14):
    w, h = img.size
    under, over, mask, rim = _frame_parts(w, h, radius, glow_px)
    canvas = under.copy()
    body = img.convert("RGBA")
    _labels(body, badge, note, name)
    body.alpha_composite(over)
    body.putalpha(mask)
    canvas.alpha_composite(body, (glow_px + rim, glow_px + rim))
    return canvas


def plain(img, badge=None, note=None, name=None):
    """Gallery version: no frame (Modrinth frames gallery images itself), just the labels."""
    return _labels(img.convert("RGBA"), badge, note, name).convert("RGB")


def load_frames(folder, first=0, last=None, every=1):
    folder = Path(folder)
    files = sorted(p for p in folder.glob("*.png"))
    files = files[first:last][::every]
    ticks = int((folder / "ticks.txt").read_text().strip()) if (folder / "ticks.txt").exists() else 1
    return [Image.open(p).convert("RGB") for p in files], ticks * every


def make_clip(folder, out, width, aspect, ms=50, first=0, last=None, every=1, cx=0.5, cy=0.5, zoom=1.0, zoom_end=None,
              badge=True, note=None, name=None, quality=70, grade_args=None, hold_last=0, framed=True, boomerang=False):
    frames, ticks = load_frames(folder, first, last, every)
    n = len(frames)
    label = speed_badge(ticks, ms) if badge else None
    out_frames = []
    for i, f in enumerate(frames):
        z = zoom if zoom_end is None else zoom + (zoom_end - zoom) * (i / max(1, n - 1))
        box = crop_box(f.width, f.height, aspect, cx, cy, z)
        g = grade(f.crop(box), **(grade_args or {}))
        g = g.resize((width, int(round(width / aspect))), Image.LANCZOS)
        out_frames.append(frame_it(g, label, note, name) if framed else plain(g, label, note, name))
    if hold_last:
        out_frames += [out_frames[-1]] * hold_last
    size = save_webp(out_frames, out, ms, quality=quality)
    print(f"{Path(out).name}: {len(out_frames)} frames, {size // 1024} KB, badge={label!r}")
    return size
