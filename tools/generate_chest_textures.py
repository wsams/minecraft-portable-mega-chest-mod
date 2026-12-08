#!/usr/bin/env python3
"""Generate Mega Chest block textures.

Wood is fully opaque (no outer wireframe border). Metal is a solid grayscale
atlas used by 3D corner/lock elements with dye tinting. Run from repo root:

  python3 tools/generate_chest_textures.py
"""

from __future__ import annotations

from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / "src/main/resources/assets/portablemegachest/textures/block"
SIZE = 32

WOOD_LIGHT = (210, 162, 104, 255)
WOOD_MID = (184, 132, 78, 255)
WOOD_DARK = (128, 82, 44, 255)
WOOD_SHADOW = (96, 58, 30, 255)
WOOD_DEEP = (72, 42, 20, 255)

METAL_HI = (255, 255, 255, 255)
METAL = (230, 230, 230, 255)
METAL_MID = (190, 190, 190, 255)
METAL_LO = (120, 120, 120, 255)
METAL_EDGE = (70, 70, 70, 255)

PREVIEW_GOLD = (230, 180, 34, 255)


def wood_base(kind: str) -> Image.Image:
    """Edge-to-edge wood panels — no dark outer frame (trim is 3D geometry)."""
    img = Image.new("RGBA", (SIZE, SIZE), WOOD_LIGHT)
    px = img.load()

    for y in range(SIZE):
        for x in range(SIZE):
            if (x * 5 + y * 3) % 11 == 0:
                px[x, y] = WOOD_MID if (x + y) % 2 == 0 else WOOD_LIGHT

    if kind in ("front", "side"):
        # Lid area
        for y in range(0, 10):
            for x in range(SIZE):
                px[x, y] = WOOD_MID if y in (0, 9) else WOOD_LIGHT
                if (x * 5 + y * 3) % 11 == 0:
                    px[x, y] = WOOD_MID
        # Lid seam
        for x in range(SIZE):
            px[x, 10] = WOOD_DEEP
            px[x, 11] = WOOD_SHADOW
        # Center stile
        for y in range(SIZE):
            px[15, y] = WOOD_DARK
            px[16, y] = WOOD_SHADOW
        # Lower body subtle stripes
        for y in range(13, SIZE, 3):
            for x in range(SIZE):
                if x in (15, 16):
                    continue
                if px[x, y][0] >= WOOD_LIGHT[0] - 5:
                    px[x, y] = WOOD_MID
    elif kind == "top":
        for y in range(5, SIZE, 5):
            for x in range(SIZE):
                px[x, y] = WOOD_MID
        for y in range(SIZE):
            px[15, y] = WOOD_DARK
            px[16, y] = WOOD_SHADOW
    else:
        for y in range(SIZE):
            for x in range(SIZE):
                px[x, y] = WOOD_SHADOW
        for y in range(4, SIZE, 4):
            for x in range(SIZE):
                px[x, y] = WOOD_DEEP

    return img


def metal_atlas() -> Image.Image:
    """Opaque metal tile with bevel — used by corner cubes and lock."""
    img = Image.new("RGBA", (SIZE, SIZE), METAL_MID)
    px = img.load()
    draw = ImageDraw.Draw(img)
    draw.rectangle([0, 0, SIZE - 1, SIZE - 1], outline=METAL_EDGE)
    draw.rectangle([1, 1, SIZE - 2, SIZE - 2], fill=METAL)
    draw.line([(1, 1), (SIZE - 3, 1)], fill=METAL_HI)
    draw.line([(1, 1), (1, SIZE - 3)], fill=METAL_HI)
    draw.line([(2, SIZE - 2), (SIZE - 2, SIZE - 2)], fill=METAL_LO)
    draw.line([(SIZE - 2, 2), (SIZE - 2, SIZE - 2)], fill=METAL_LO)
    # Soft center highlight
    for y in range(8, 24):
        for x in range(8, 24):
            px[x, y] = METAL_HI if (x + y) % 7 == 0 else METAL
    return img


def metal_lock() -> Image.Image:
    """Opaque lock face for the front latch plate."""
    img = Image.new("RGBA", (SIZE, SIZE), METAL_MID)
    px = img.load()
    draw = ImageDraw.Draw(img)
    draw.rectangle([0, 0, SIZE - 1, SIZE - 1], fill=METAL_MID, outline=METAL_EDGE)
    draw.rectangle([2, 2, SIZE - 3, SIZE - 3], fill=METAL)
    draw.line([(2, 2), (SIZE - 4, 2)], fill=METAL_HI)
    # Keyhole
    cx, cy = SIZE // 2, SIZE // 2 + 2
    for y in range(cy - 3, cy + 2):
        for x in range(cx - 2, cx + 3):
            px[x, y] = METAL_EDGE
    for y in range(cy + 1, cy + 8):
        px[cx, y] = METAL_EDGE
        px[cx - 1, y] = METAL_EDGE
    # Shackle hint at top
    for x, y in (
        (cx - 6, 6), (cx - 5, 4), (cx - 3, 3), (cx, 3), (cx + 3, 3), (cx + 5, 4), (cx + 6, 6),
        (cx - 6, 7), (cx + 6, 7), (cx - 6, 8), (cx + 6, 8),
    ):
        if 0 <= x < SIZE and 0 <= y < SIZE:
            px[x, y] = METAL_HI
    return img


def tint(img: Image.Image, rgb: tuple[int, int, int, int]) -> Image.Image:
    out = img.copy()
    px = out.load()
    tr, tg, tb, _ = rgb
    w, h = out.size
    for y in range(h):
        for x in range(w):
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
    for kind, name in (
        ("front", "mega_chest_front.png"),
        ("side", "mega_chest_side.png"),
        ("top", "mega_chest_top.png"),
        ("bottom", "mega_chest_bottom.png"),
    ):
        save(name, wood_base(kind))

    metal = metal_atlas()
    lock = metal_lock()
    save("mega_chest_metal.png", metal)
    save("mega_chest_lock.png", lock)

    # Remove obsolete transparent trim overlays if present
    for obsolete in (
        "mega_chest_front_trim.png",
        "mega_chest_side_trim.png",
        "mega_chest_top_trim.png",
        "mega_chest_bottom_trim.png",
    ):
        path = OUT / obsolete
        if path.exists():
            path.unlink()
            print(f"removed {path.relative_to(ROOT)}")

    preview_dir = ROOT / "branding"
    preview_dir.mkdir(parents=True, exist_ok=True)
    wood = wood_base("front")
    # Composite preview: wood + gold-tinted lock plate hint
    gold_lock = tint(lock, PREVIEW_GOLD).resize((10, 12), Image.Resampling.NEAREST)
    preview = wood.copy()
    preview.paste(gold_lock, (11, 14), gold_lock)
    preview.resize((256, 256), Image.Resampling.NEAREST).save(preview_dir / "mega_chest_front_preview.png")
    print("wrote branding/mega_chest_front_preview.png")


if __name__ == "__main__":
    main()
