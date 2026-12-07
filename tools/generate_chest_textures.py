#!/usr/bin/env python3
"""Generate Mega Chest block textures inspired by branding/portable-mega-chest-logo.jpg.

Wood stays fixed. Trim overlays are grayscale + alpha so dye tinting only
recolors metal (corner caps, bands, lock). Run from repo root:

  python3 tools/generate_chest_textures.py
"""

from __future__ import annotations

from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "src/main/resources/assets/portablemegachest/textures/block"
SIZE = 32

# Logo-inspired wood (tan plank + darker beams)
WOOD_LIGHT = (210, 162, 104, 255)
WOOD_MID = (184, 132, 78, 255)
WOOD_DARK = (128, 82, 44, 255)
WOOD_SHADOW = (96, 58, 30, 255)
WOOD_DEEP = (72, 42, 20, 255)

# Grayscale metal for tint multiply
METAL_HI = (255, 255, 255, 255)
METAL = (230, 230, 230, 255)
METAL_MID = (190, 190, 190, 255)
METAL_LO = (130, 130, 130, 255)
METAL_EDGE = (85, 85, 85, 255)
CLEAR = (0, 0, 0, 0)

# Preview gold matching DEFAULT_COLOR 0xFFE6B422
PREVIEW_GOLD = (230, 180, 34, 255)


def new_rgba() -> Image.Image:
    return Image.new("RGBA", (SIZE, SIZE), CLEAR)


def put(px, x: int, y: int, color: tuple[int, int, int, int]) -> None:
    if 0 <= x < SIZE and 0 <= y < SIZE:
        px[x, y] = color


def wood_base(kind: str) -> Image.Image:
    img = Image.new("RGBA", (SIZE, SIZE), WOOD_MID)
    px = img.load()
    draw = ImageDraw.Draw(img)

    # Soft plank grain (sparse, not noisy)
    for y in range(SIZE):
        for x in range(SIZE):
            if (x * 5 + y * 3) % 11 == 0:
                px[x, y] = WOOD_LIGHT if (x + y) % 2 == 0 else WOOD_MID

    # Heavy outer frame like the logo beams
    for i in range(3):
        draw.rectangle([i, i, SIZE - 1 - i, SIZE - 1 - i], outline=WOOD_DARK if i < 2 else WOOD_SHADOW)

    # Fill inner panel
    draw.rectangle([3, 3, SIZE - 4, SIZE - 4], fill=WOOD_LIGHT)

    if kind in ("front", "side"):
        # Lid band
        for y in range(3, 10):
            for x in range(3, SIZE - 3):
                px[x, y] = WOOD_MID if y in (3, 9) else WOOD_LIGHT
        # Lid seam
        for x in range(3, SIZE - 3):
            px[x, 10] = WOOD_DEEP
            px[x, 11] = WOOD_SHADOW
        # Center stile
        for y in range(3, SIZE - 3):
            px[15, y] = WOOD_DARK
            px[16, y] = WOOD_SHADOW
        # Lower body slight shade stripes (subtle)
        for y in range(13, SIZE - 3, 3):
            for x in range(4, 15):
                if px[x, y] == WOOD_LIGHT:
                    px[x, y] = WOOD_MID
            for x in range(17, SIZE - 4):
                if px[x, y] == WOOD_LIGHT:
                    px[x, y] = WOOD_MID
    elif kind == "top":
        for y in range(6, SIZE - 3, 5):
            for x in range(3, SIZE - 3):
                px[x, y] = WOOD_MID
        for y in range(3, SIZE - 3):
            px[15, y] = WOOD_DARK
            px[16, y] = WOOD_SHADOW
    else:
        draw.rectangle([3, 3, SIZE - 4, SIZE - 4], fill=WOOD_SHADOW)
        for y in range(5, SIZE - 4, 4):
            for x in range(4, SIZE - 4):
                px[x, y] = WOOD_DEEP

    # Recessed corners where metal caps sit
    for cx, cy in ((0, 0), (SIZE - 5, 0), (0, SIZE - 5), (SIZE - 5, SIZE - 5)):
        draw.rectangle([cx, cy, cx + 4, cy + 4], fill=WOOD_DEEP)

    return img


def draw_corner_cap(px, ox: int, oy: int, corner: str) -> None:
    # 5x5 two-tier cap
    for y in range(5):
        for x in range(5):
            put(px, ox + x, oy + y, METAL_MID)
    # Bevel / pyramid feel
    for y in range(1, 4):
        for x in range(1, 4):
            put(px, ox + x, oy + y, METAL)
    if corner == "tl":
        put(px, ox + 1, oy + 1, METAL_HI)
        put(px, ox + 2, oy + 1, METAL_HI)
        put(px, ox + 1, oy + 2, METAL_HI)
        put(px, ox + 3, oy + 3, METAL_LO)
        put(px, ox + 4, oy + 4, METAL_EDGE)
    elif corner == "tr":
        put(px, ox + 3, oy + 1, METAL_HI)
        put(px, ox + 2, oy + 1, METAL_HI)
        put(px, ox + 3, oy + 2, METAL_HI)
        put(px, ox + 1, oy + 3, METAL_LO)
        put(px, ox + 0, oy + 4, METAL_EDGE)
    elif corner == "bl":
        put(px, ox + 1, oy + 3, METAL_HI)
        put(px, ox + 1, oy + 2, METAL_HI)
        put(px, ox + 2, oy + 3, METAL_HI)
        put(px, ox + 3, oy + 1, METAL_LO)
        put(px, ox + 4, oy + 0, METAL_EDGE)
    else:
        put(px, ox + 3, oy + 3, METAL_HI)
        put(px, ox + 2, oy + 3, METAL_HI)
        put(px, ox + 3, oy + 2, METAL_HI)
        put(px, ox + 1, oy + 1, METAL_LO)
        put(px, ox + 0, oy + 0, METAL_EDGE)
    # Outline
    for i in range(5):
        put(px, ox + i, oy, METAL_EDGE)
        put(px, ox + i, oy + 4, METAL_EDGE)
        put(px, ox, oy + i, METAL_EDGE)
        put(px, ox + 4, oy + i, METAL_EDGE)


def draw_h_band(px, x0: int, x1: int, y: int) -> None:
    for x in range(x0, x1 + 1):
        put(px, x, y, METAL_HI)
        put(px, x, y + 1, METAL_LO)


def draw_v_band(px, x: int, y0: int, y1: int) -> None:
    for y in range(y0, y1 + 1):
        put(px, x, y, METAL)
        put(px, x + 1, y, METAL_LO)


def draw_lock(px, cx: int, cy: int) -> None:
    # Shackle
    for x, y in (
        (cx - 3, cy - 5), (cx - 2, cy - 6), (cx - 1, cy - 6), (cx, cy - 6),
        (cx + 1, cy - 6), (cx + 2, cy - 6), (cx + 3, cy - 5),
        (cx - 3, cy - 4), (cx + 3, cy - 4),
        (cx - 3, cy - 3), (cx + 3, cy - 3),
    ):
        put(px, x, y, METAL_HI if y <= cy - 5 else METAL_MID)

    # Body
    for y in range(cy - 2, cy + 6):
        for x in range(cx - 4, cx + 5):
            put(px, x, y, METAL_MID)
    for y in range(cy - 1, cy + 5):
        for x in range(cx - 3, cx + 4):
            put(px, x, y, METAL)
    # Top highlight
    for x in range(cx - 3, cx + 4):
        put(px, x, cy - 1, METAL_HI)
    # Edge
    for x in range(cx - 4, cx + 5):
        put(px, x, cy - 2, METAL_EDGE)
        put(px, x, cy + 5, METAL_EDGE)
    for y in range(cy - 2, cy + 6):
        put(px, cx - 4, y, METAL_EDGE)
        put(px, cx + 4, y, METAL_EDGE)
    # Keyhole
    put(px, cx, cy + 1, METAL_EDGE)
    put(px, cx, cy + 2, METAL_EDGE)
    put(px, cx - 1, cy + 1, METAL_EDGE)
    put(px, cx + 1, cy + 1, METAL_EDGE)
    put(px, cx, cy + 3, METAL_EDGE)
    put(px, cx, cy + 4, METAL_EDGE)


def trim_overlay(kind: str) -> Image.Image:
    img = new_rgba()
    px = img.load()

    draw_corner_cap(px, 0, 0, "tl")
    draw_corner_cap(px, SIZE - 5, 0, "tr")
    draw_corner_cap(px, 0, SIZE - 5, "bl")
    draw_corner_cap(px, SIZE - 5, SIZE - 5, "br")

    # Bands just inside the caps (logo edge reinforcements)
    draw_h_band(px, 5, SIZE - 6, 5)
    draw_h_band(px, 5, SIZE - 6, SIZE - 7)
    draw_v_band(px, 5, 7, SIZE - 8)
    draw_v_band(px, SIZE - 7, 7, SIZE - 8)

    if kind == "front":
        draw_lock(px, SIZE // 2 - 1, 18)
    elif kind == "top":
        # Small center boss on the lid
        for y in range(13, 19):
            for x in range(13, 19):
                put(px, x, y, METAL_MID)
        for y in range(14, 18):
            for x in range(14, 18):
                put(px, x, y, METAL)
        put(px, 15, 15, METAL_HI)
        put(px, 16, 15, METAL_HI)
        put(px, 15, 16, METAL_HI)

    return img


def tint_trim(trim: Image.Image, rgb: tuple[int, int, int, int]) -> Image.Image:
    """Multiply grayscale trim by a color (same as Minecraft dye tint)."""
    out = trim.copy()
    px = out.load()
    tr, tg, tb, _ = rgb
    for y in range(SIZE):
        for x in range(SIZE):
            r, g, b, a = px[x, y]
            if a == 0:
                continue
            px[x, y] = ((r * tr) // 255, (g * tg) // 255, (b * tb) // 255, a)
    return out


def save(name: str, img: Image.Image) -> None:
    path = OUT / name
    img.save(path, format="PNG")
    print(f"wrote {path.relative_to(ROOT)}")


def main() -> None:
    OUT.mkdir(parents=True, exist_ok=True)
    faces = (
        ("front", "mega_chest_front.png", "mega_chest_front_trim.png"),
        ("side", "mega_chest_side.png", "mega_chest_side_trim.png"),
        ("top", "mega_chest_top.png", "mega_chest_top_trim.png"),
        ("bottom", "mega_chest_bottom.png", "mega_chest_bottom_trim.png"),
    )
    for kind, wood_name, trim_name in faces:
        wood = wood_base(kind)
        trim = trim_overlay(kind)
        save(wood_name, wood)
        save(trim_name, trim)

    # Dev preview: wood + gold-tinted trim (not shipped as a block texture)
    preview_dir = ROOT / "branding"
    preview_dir.mkdir(parents=True, exist_ok=True)
    wood = wood_base("front")
    gold = tint_trim(trim_overlay("front"), PREVIEW_GOLD)
    preview = Image.alpha_composite(wood, gold).resize((256, 256), Image.Resampling.NEAREST)
    preview_path = preview_dir / "mega_chest_front_preview.png"
    preview.save(preview_path)
    print(f"wrote {preview_path.relative_to(ROOT)}")


if __name__ == "__main__":
    main()
