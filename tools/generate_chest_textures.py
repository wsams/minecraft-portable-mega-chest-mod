#!/usr/bin/env python3
"""Generate Mega Chest trim textures and trim model elements.

Trim art is drawn at block-pixel scale: `mega_chest_metal.png` and
`mega_chest_lock.png` are 16x16 "face templates" sampled with vanilla
auto-UVs, so one texel always covers one block pixel. The metal template
holds four mirrored 5x5 corner plates; the lock template holds the padlock
front as seen on the north face.

The script rewrites the trim elements of `mega_chest.json` and
`mega_shulker_box.json` (the body element and texture map are kept), emits
the `_base` / `_lid` split models used by placed blocks (base in the chunk
mesh, lid animated by the block entity renderer), points the blockstates at
the `_base` models, writes the Mega Furnace models (vanilla furnace body under
the same trim), and can render previews. Run from repo root:

  python3 tools/generate_chest_textures.py [--preview DIR]
"""

from __future__ import annotations

import argparse
import json
import re
import zipfile
from pathlib import Path

from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parents[1]
ASSETS = ROOT / "common/src/main/resources/assets/portablemegachest"
TEXTURES = ASSETS / "textures/block"
MODELS = ASSETS / "models/block"
BLOCKSTATES = ASSETS / "blockstates"

CAP = 5  # corner cap edge length in block pixels
# Lid/base seam height in block pixels; must match MegaLidAnimation.LID_SPLIT_Y.
LID_SPLIT_Y = 11
WOODS = [
    "oak", "spruce", "birch", "jungle", "acacia", "dark_oak", "mangrove",
    "cherry", "bamboo", "crimson", "warped", "pale_oak", "poplar",
]

# Grayscale palette (multiplied by tier/dye tint in game).
HI = 255
LIGHT = 236
BASE = 214
MID = 184
SHADE = 156
DARK = 120
EDGE = 92

# Texel in each template reserved for the uniform colour of side/step faces.
METAL_SIDE_UV = [7, 7, 8, 8]
LOCK_SIDE_UV = [0, 0, 1, 1]


# ---------------------------------------------------------------- textures

def plate_mask(x: int, y: int) -> bool:
    """Corner plate texel (block corner at 0,0) minus the stepped chamfer."""
    return 0 <= x < CAP and 0 <= y < CAP and x + y <= 2 * CAP - 4


# 5x5 top-left plate; None = chamfered away. Mirrored into all four corners.
PLATE = [
    [HI, LIGHT, LIGHT, LIGHT, MID],
    [LIGHT, BASE, BASE, HI, SHADE],
    [LIGHT, BASE, HI, BASE, SHADE],
    [LIGHT, HI, BASE, SHADE, None],
    [MID, SHADE, SHADE, None, None],
]


def metal_template() -> Image.Image:
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    px = img.load()
    for y in range(CAP):
        for x in range(CAP):
            value = PLATE[y][x]
            assert (value is not None) == plate_mask(x, y)
            if value is None:
                continue
            for tx, ty in ((x, y), (15 - x, y), (x, 15 - y), (15 - x, 15 - y)):
                px[tx, ty] = (value, value, value, 255)
    u0, v0, u1, v1 = METAL_SIDE_UV
    for y in range(v0, v1):
        for x in range(u0, u1):
            px[x, y] = (MID, MID, MID, 255)
    return img


# Lock parts in north-face view coordinates: (u1, v1, u2, v2, depth1, depth2).
# depth 0 is flush with the block face; the wood body sits at depth 1.
HASP = [(6, 3, 10, 5, 0.75, 1)]
STAPLE = [(7, 4, 9, 7, 0, 0.75)]
SHACKLE = [
    (6, 5, 10, 6, 0.25, 0.75),
    (6, 6, 7, 8, 0.25, 0.75),
    (9, 6, 10, 8, 0.25, 0.75),
]
BODY = [
    (6, 8, 10, 9, 0, 1),
    (5, 9, 11, 12, 0, 1),
    (6, 12, 10, 13, 0, 1),
]
LOCK_PARTS = HASP + STAPLE + SHACKLE + BODY

# Front view of the lock, back to front, one row per texel row v=0..15.
LOCK_ROWS = {
    3: {6: MID, 7: LIGHT, 8: LIGHT, 9: MID},
    4: {6: SHADE, 7: HI, 8: LIGHT, 9: SHADE},
    5: {6: LIGHT, 7: LIGHT, 8: BASE, 9: LIGHT},
    6: {6: BASE, 7: BASE, 8: MID, 9: BASE},
    7: {6: MID, 9: MID},
    8: {6: HI, 7: LIGHT, 8: LIGHT, 9: LIGHT},
    9: {5: HI, 6: BASE, 7: EDGE, 8: EDGE, 9: BASE, 10: MID},
    10: {5: LIGHT, 6: BASE, 7: EDGE, 8: EDGE, 9: BASE, 10: MID},
    11: {5: LIGHT, 6: BASE, 7: BASE, 8: BASE, 9: BASE, 10: SHADE},
    12: {6: MID, 7: SHADE, 8: SHADE, 9: SHADE},
}


def lock_template() -> Image.Image:
    img = Image.new("RGBA", (16, 16), (MID, MID, MID, 255))
    px = img.load()
    u0, v0, u1, v1 = LOCK_SIDE_UV
    for y in range(v0, v1):
        for x in range(u0, u1):
            px[x, y] = (SHADE, SHADE, SHADE, 255)
    for v, row in LOCK_ROWS.items():
        for u, value in row.items():
            px[u, v] = (value, value, value, 255)
    return img


# ------------------------------------------------------------------ models

DIRS = {
    "north": (2, -1),
    "south": (2, 1),
    "west": (0, -1),
    "east": (0, 1),
    "down": (1, -1),
    "up": (1, 1),
}


def auto_uv(face: str, frm, to) -> list[float]:
    x1, y1, z1 = frm
    x2, y2, z2 = to
    return {
        "down": [x1, 16 - z2, x2, 16 - z1],
        "up": [x1, z1, x2, z2],
        "north": [16 - x2, 16 - y2, 16 - x1, 16 - y1],
        "south": [x1, 16 - y2, x2, 16 - y1],
        "west": [z1, 16 - y2, z2, 16 - y1],
        "east": [16 - z2, 16 - y2, 16 - z1, 16 - y1],
    }[face]


def corner_boxes() -> list[tuple[tuple[int, int, int], tuple[int, int, int]]]:
    """Shell boxes for the corner at the origin (three chamfered 5x5 plates)."""
    boxes = []
    rows = [(0, 3, CAP), (3, 4, CAP - 1), (4, 5, CAP - 2)]
    for a1, a2, length in rows:
        boxes.append(((0, a1, 0), (length, a2, 1)))  # z = 0 plate, rows along y
    for a1, a2, length in [(1, 3, CAP), (3, 4, CAP - 1), (4, 5, CAP - 2)]:
        boxes.append(((0, 0, a1), (1, length, a2)))  # x = 0 plate, rows along z
        boxes.append(((1, 0, a1), (length, 1, a2)))  # y = 0 plate, rows along z
    return boxes


def mirrored(box, flips):
    lo, hi = box
    out_lo, out_hi = [], []
    for axis in range(3):
        a, b = lo[axis], hi[axis]
        if flips[axis]:
            a, b = 16 - b, 16 - a
        out_lo.append(a)
        out_hi.append(b)
    return tuple(out_lo), tuple(out_hi)


def trim_boxes():
    boxes = []
    for fx in (False, True):
        for fy in (False, True):
            for fz in (False, True):
                boxes.extend(mirrored(b, (fx, fy, fz)) for b in corner_boxes())
    return boxes


def body_y_range(part: str | None) -> tuple[int, int]:
    return {None: (1, 15), "base": (1, LID_SPLIT_Y), "lid": (LID_SPLIT_Y, 15)}[part]


def in_part(lo, part: str | None) -> bool:
    if part is None:
        return True
    return (lo[1] >= LID_SPLIT_Y) == (part == "lid")


def solid_voxels(boxes, part: str | None = None) -> set[tuple[int, int, int]]:
    y1, y2 = body_y_range(part)
    solid = {(x, y, z) for x in range(1, 15) for y in range(y1, y2) for z in range(1, 15)}
    for lo, hi in boxes:
        for x in range(lo[0], hi[0]):
            for y in range(lo[1], hi[1]):
                for z in range(lo[2], hi[2]):
                    solid.add((x, y, z))
    return solid


def face_hidden(face: str, lo, hi, solid) -> bool:
    axis, sign = DIRS[face]
    plane = hi[axis] if sign > 0 else lo[axis] - 1
    if not 0 <= plane < 16:
        return False
    others = [a for a in range(3) if a != axis]
    for i in range(lo[others[0]], hi[others[0]]):
        for j in range(lo[others[1]], hi[others[1]]):
            v = [0, 0, 0]
            v[axis], v[others[0]], v[others[1]] = plane, i, j
            if tuple(v) not in solid:
                return False
    return True


def on_block_face(face: str, lo, hi) -> bool:
    axis, sign = DIRS[face]
    return hi[axis] == 16 if sign > 0 else lo[axis] == 0


def num(v):
    return int(v) if float(v).is_integer() else v


def trim_elements(part: str | None = None) -> list[dict]:
    boxes = [b for b in trim_boxes() if in_part(b[0], part)]
    solid = solid_voxels(boxes, part)
    elements = []
    for index, (lo, hi) in enumerate(boxes):
        faces = {}
        for face in DIRS:
            if face_hidden(face, lo, hi, solid):
                continue
            if on_block_face(face, lo, hi):
                faces[face] = {
                    "uv": auto_uv(face, lo, hi),
                    "texture": "#metal",
                    "tintindex": 0,
                    "cullface": face,
                }
            else:
                faces[face] = {"uv": METAL_SIDE_UV, "texture": "#metal", "tintindex": 0}
        if faces:
            element = {"from": list(lo), "to": list(hi), "faces": faces}
            if index == 0:
                element["comment"] = "Corner trim: chamfered 5x5 plates, generated by tools/generate_chest_textures.py"
            elements.append(element)
    return elements


def lock_elements(split: bool = False) -> list[dict]:
    """Lock parts; in the split lid the lock swings away from the base, so keep its back faces."""
    elements = []
    for index, (u1, v1, u2, v2, d1, d2) in enumerate(LOCK_PARTS):
        lo = (16 - u2, 16 - v2, d1)
        hi = (16 - u1, 16 - v1, d2)
        faces = {}
        for face in DIRS:
            if face == "south" and d2 == 1 and not split:
                continue  # pressed against the wood body
            if face == "north":
                entry = {"uv": auto_uv(face, lo, hi), "texture": "#lock", "tintindex": 0}
                if d1 == 0:
                    entry["cullface"] = "north"
            else:
                entry = {"uv": LOCK_SIDE_UV, "texture": "#lock", "tintindex": 0}
            faces[face] = entry
        element = {"from": [num(c) for c in lo], "to": [num(c) for c in hi], "faces": faces}
        if index == 0:
            element["comment"] = "Padlock on hasp + staple (north face), generated by tools/generate_chest_textures.py"
        elements.append(element)
    return elements


def dump_model(path: Path, model: dict) -> None:
    text = json.dumps(model, indent=2)
    text = re.sub(r"\[\s+([-\d.,\s]+?)\s+\]", lambda m: "[" + ", ".join(m.group(1).split()).replace(",,", ",") + "]", text)
    path.write_text(text + "\n")
    count = f" ({len(model['elements'])} elements)" if "elements" in model else ""
    print(f"wrote {path.relative_to(ROOT)}{count}")


def split_body(body: dict, part: str) -> dict:
    """Body slab for one part; side faces keep the full-body texture mapping (16 texels over 14 px)."""
    y1, y2 = body_y_range(part)
    out = json.loads(json.dumps(body))
    out["from"][1] = y1
    out["to"][1] = y2
    v1 = round(16 - (y2 - 1) * 16 / 14, 4)
    v2 = round(16 - (y1 - 1) * 16 / 14, 4)
    for face, spec in out["faces"].items():
        if face in ("north", "south", "west", "east"):
            spec["uv"] = [0, num(v1), 16, num(v2)]
    out["comment"] = f"Body {part} (split at y={LID_SPLIT_Y} for the animated lid)"
    return out


def write_model(name: str) -> dict:
    path = MODELS / name
    model = json.loads(path.read_text())
    body = model["elements"][0]
    model["elements"] = [body] + trim_elements() + lock_elements()
    dump_model(path, model)

    stem = name.removesuffix(".json")
    base = {k: v for k, v in model.items() if k != "elements"}
    base["elements"] = [split_body(body, "base")] + trim_elements("base")
    dump_model(MODELS / f"{stem}_base.json", base)
    lid = {k: v for k, v in model.items() if k != "elements"}
    lid["elements"] = [split_body(body, "lid")] + trim_elements("lid") + lock_elements(split=True)
    dump_model(MODELS / f"{stem}_lid.json", lid)
    return model


def write_split_children() -> None:
    """`_base` / `_lid` children of every textured mega_chest variant (woods + ender)."""
    for stem in [f"mega_chest_{wood}" for wood in WOODS] + ["mega_ender_chest"]:
        full = json.loads((MODELS / f"{stem}.json").read_text())
        for part in ("base", "lid"):
            child = {"parent": f"portablemegachest:block/mega_chest_{part}"}
            if "textures" in full:
                child["textures"] = full["textures"]
            dump_model(MODELS / f"{stem}_{part}.json", child)


def smelting_filter_icon() -> Image.Image:
    """Smelting Filter item: a sheet with a 3x3 ghost-slot grid over a small hopper funnel."""
    img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    draw = ImageDraw.Draw(img)
    draw.rectangle([2, 1, 13, 14], fill=(237, 230, 210, 255), outline=(156, 148, 128, 255))
    draw.line([3, 13, 12, 13], fill=(214, 205, 182, 255))
    for gx in (4, 7, 10):
        for gy in (3, 6):
            draw.rectangle([gx, gy, gx + 1, gy + 1], fill=(224, 122, 31, 255))
    for row, (x1, x2) in enumerate([(4, 11), (5, 10), (6, 9), (7, 8)]):
        draw.line([x1, 9 + row, x2, 9 + row], fill=(74, 74, 74, 255) if row else (110, 110, 110, 255))
    return img


def write_furnace_models() -> None:
    """Mega furnace: vanilla furnace body inset 1px under the tinted corner trim (no padlock, no lid)."""
    for stem, front in (("mega_furnace", "furnace_front"), ("mega_furnace_on", "furnace_front_on")):
        body_faces = {
            face: {"uv": [0, 0, 16, 16], "texture": f"#{key}"}
            for face, key in (("north", "front"), ("south", "side"), ("west", "side"),
                              ("east", "side"), ("up", "top"), ("down", "bottom"))
        }
        model = {
            "parent": "minecraft:block/block",
            "textures": {
                "particle": "minecraft:block/furnace_side",
                "front": f"minecraft:block/{front}",
                "side": "minecraft:block/furnace_side",
                "top": "minecraft:block/furnace_top",
                "bottom": "minecraft:block/furnace_top",
                "metal": "portablemegachest:block/mega_chest_metal",
            },
            "elements": [
                {
                    "comment": "Vanilla furnace body, inset 1px so metal sits proud without leaving the block",
                    "from": [1, 1, 1],
                    "to": [15, 15, 15],
                    "faces": body_faces,
                }
            ] + trim_elements(),
        }
        dump_model(MODELS / f"{stem}.json", model)


def point_blockstates_at_base() -> None:
    pattern = re.compile(r'"portablemegachest:block/(mega_chest_[a-z_]+?|mega_ender_chest|mega_shulker_box)(_base)?"')
    for name in ("mega_chest.json", "mega_ender_chest.json", "mega_shulker_box.json"):
        path = BLOCKSTATES / name
        path.write_text(pattern.sub(lambda m: f'"portablemegachest:block/{m.group(1)}_base"', path.read_text()))
        print(f"wrote {path.relative_to(ROOT)}")


# ----------------------------------------------------------------- preview

SHADE_BY_FACE = {"up": 1.0, "down": 0.5, "north": 0.8, "south": 0.8, "east": 0.6, "west": 0.6}


def vanilla_texture(name: str) -> Image.Image:
    jar = Path.home() / ".gradle/caches/neoformruntime/artifacts/minecraft_26.3_client.jar"
    with zipfile.ZipFile(jar) as zf:
        with zf.open(f"assets/minecraft/textures/block/{name}.png") as fh:
            return Image.open(fh).convert("RGBA")


def face_quad(face, lo, hi):
    x1, y1, z1 = lo
    x2, y2, z2 = hi
    return {
        "north": [(x2, y2, z1), (x1, y2, z1), (x1, y1, z1), (x2, y1, z1)],
        "south": [(x1, y2, z2), (x2, y2, z2), (x2, y1, z2), (x1, y1, z2)],
        "west": [(x1, y2, z1), (x1, y2, z2), (x1, y1, z2), (x1, y1, z1)],
        "east": [(x2, y2, z2), (x2, y2, z1), (x2, y1, z1), (x2, y1, z2)],
        "up": [(x1, y2, z1), (x2, y2, z1), (x2, y2, z2), (x1, y2, z2)],
        "down": [(x1, y1, z2), (x2, y1, z2), (x2, y1, z1), (x1, y1, z1)],
    }[face]


def render(model: dict, textures: dict, tint, view: str, scale: int = 24) -> Image.Image:
    import math

    yaw, pitch = {"front": (0.0, 0.0), "iso": (-35.0, 28.0), "iso_low": (40.0, -20.0)}[view]
    cy, sy = math.cos(math.radians(yaw)), math.sin(math.radians(yaw))
    cp, sp = math.cos(math.radians(pitch)), math.sin(math.radians(pitch))

    def project(p):
        x, y, z = p[0] - 8, p[1] - 8, p[2] - 8
        x, z = x * cy - z * sy, x * sy + z * cy
        y, z = y * cp - z * sp, y * sp + z * cp
        return -x, -y, z  # viewer stands north of the block, so east is on screen left

    cells = []
    for element in model["elements"]:
        lo, hi = element["from"], element["to"]
        for face, spec in element["faces"].items():
            quad = face_quad(face, lo, hi)
            pq = [project(p) for p in quad]
            ax, ay = pq[1][0] - pq[0][0], pq[1][1] - pq[0][1]
            bx, by = pq[3][0] - pq[0][0], pq[3][1] - pq[0][1]
            if ax * by - ay * bx <= 0:
                continue
            tex = textures[spec["texture"].lstrip("#")]
            tint_on = "tintindex" in spec
            u1, v1, u2, v2 = spec["uv"]
            n = 8
            for i in range(n):
                for j in range(n):
                    s0, s1, t0, t1 = i / n, (i + 1) / n, j / n, (j + 1) / n

                    def at(s, t):
                        top = [quad[0][k] + (quad[1][k] - quad[0][k]) * s for k in range(3)]
                        bot = [quad[3][k] + (quad[2][k] - quad[3][k]) * s for k in range(3)]
                        return [top[k] + (bot[k] - top[k]) * t for k in range(3)]

                    sc, tc = (s0 + s1) / 2, (t0 + t1) / 2
                    w, h = tex.size
                    tu = min(w - 1, int((u1 + (u2 - u1) * sc) / 16 * w))
                    tv = min(h - 1, int((v1 + (v2 - v1) * tc) / 16 * h))
                    r, g, b, a = tex.getpixel((tu, tv))
                    if a == 0:
                        continue
                    if tint_on:
                        r, g, b = r * tint[0] // 255, g * tint[1] // 255, b * tint[2] // 255
                    f = SHADE_BY_FACE[face]
                    color = (int(r * f), int(g * f), int(b * f), 255)
                    corners = [project(at(s0, t0)), project(at(s1, t0)), project(at(s1, t1)), project(at(s0, t1))]
                    depth = sum(c[2] for c in corners) / 4
                    cells.append((depth, corners, color))

    cells.sort(key=lambda c: -c[0])
    size = 16 * scale * 2
    img = Image.new("RGBA", (size, size), (40, 44, 52, 255))
    draw = ImageDraw.Draw(img)
    for _, corners, color in cells:
        pts = [(size / 2 + c[0] * scale * 1.4, size / 2 + c[1] * scale * 1.4) for c in corners]
        draw.polygon(pts, fill=color, outline=color)
    return img


def preview(out_dir: Path, model: dict, metal: Image.Image, lock: Image.Image) -> None:
    out_dir.mkdir(parents=True, exist_ok=True)
    tiers = {"gold": (230, 180, 34), "iron": (216, 216, 216), "diamond": (92, 219, 205), "netherite": (76, 72, 76)}
    oak = vanilla_texture("oak_planks")
    textures = {"front": oak, "side": oak, "top": oak, "bottom": oak, "metal": metal, "lock": lock}
    for tier, rgb in tiers.items():
        row = [render(model, textures, rgb, v) for v in ("front", "iso", "iso_low")]
        sheet = Image.new("RGBA", (sum(i.width for i in row), row[0].height))
        x = 0
        for im in row:
            sheet.paste(im, (x, 0))
            x += im.width
        path = out_dir / f"mega_chest_{tier}.png"
        sheet.save(path)
        print(f"wrote {path}")


def main() -> None:
    parser = argparse.ArgumentParser()
    parser.add_argument("--preview", type=Path, help="also render preview sheets into this directory")
    args = parser.parse_args()

    metal = metal_template()
    lock = lock_template()
    metal.save(TEXTURES / "mega_chest_metal.png")
    lock.save(TEXTURES / "mega_chest_lock.png")
    print("wrote mega_chest_metal.png, mega_chest_lock.png")
    smelting_filter_icon().save(ASSETS / "textures/item/smelting_filter.png")
    print("wrote smelting_filter.png")

    chest = write_model("mega_chest.json")
    write_model("mega_shulker_box.json")
    write_split_children()
    write_furnace_models()
    point_blockstates_at_base()

    if args.preview:
        preview(args.preview, chest, metal, lock)


if __name__ == "__main__":
    main()
