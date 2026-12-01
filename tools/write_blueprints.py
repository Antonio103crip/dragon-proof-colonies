"""
Writes the Dragon Hunter's Lodge blueprints (Structurize .blueprint, gzipped NBT)
and the structure pack around them into src/main/resources/blueprints/.

Run:  python3 tools/write_blueprints.py
"""
import json
import os
import re
import sys

import nbtlib
from nbtlib import Compound, List, String, Int, Short, Byte, IntArray
from PIL import Image, ImageDraw

sys.path.insert(0, os.path.dirname(__file__))
from lodge_design import lodge, AIR  # noqa: E402

ROOT = os.path.join(os.path.dirname(__file__), "..", "src", "main", "resources", "blueprints",
                    "dragonproofcolonies", "dragonhunters")
CATEGORY = "military"
SCHEMATIC = "dragonhunterlodge"
BUILDING_ID = "dragonproofcolonies:dragonhunterlodge"
DATA_VERSION = 3955  # Minecraft 1.21.1
KEEP = "structurize:blocksubstitution"  # "leave whatever terrain is here"

STATE_RE = re.compile(r"^([a-z0-9_.-]+:[a-z0-9_/.-]+)(?:\[(.*)\])?$")


def parse_state(s):
    m = STATE_RE.match(s)
    if not m:
        raise ValueError(s)
    name, props = m.group(1), m.group(2)
    tag = Compound({"Name": String(name)})
    if props:
        tag["Properties"] = Compound({k: String(v) for k, v in (p.split("=") for p in props.split(","))})
    return tag


def to_int32(v):
    v &= 0xFFFFFFFF
    return v - (1 << 32) if v & 0x80000000 else v


def pack_blocks(flat):
    ints = []
    for i in range(0, len(flat) - 1, 2):
        ints.append(to_int32((flat[i] & 0xFFFF) << 16 | (flat[i + 1] & 0xFFFF)))
    if len(flat) % 2 == 1:
        ints.append(to_int32((flat[-1] & 0xFFFF) << 16))
    return ints


def unpack_blocks(ints, n):
    out = []
    for v in ints:
        v &= 0xFFFFFFFF
        out.append((v >> 16) & 0xFFFF)
        out.append(v & 0xFFFF)
    return out[:n]


def build_blueprint(level):
    blocks, anchor = lodge(level)
    xs = [p[0] for p in blocks]; ys = [p[1] for p in blocks]; zs = [p[2] for p in blocks]
    mx, my, mz = min(xs), min(ys), min(zs)
    # one block of clearance around, so the builder clears the site
    mx -= 1; mz -= 1
    sx, sy, sz = max(xs) - mx + 2, max(ys) - my + 1, max(zs) - mz + 2
    ax, ay, az = anchor[0] - mx, anchor[1] - my, anchor[2] - mz

    palette, index = [], {}

    def idx(state):
        if state not in index:
            index[state] = len(palette)
            palette.append(state)
        return index[state]

    idx(AIR)
    flat = []
    for y in range(sy):
        for z in range(sz):
            for x in range(sx):
                s = blocks.get((x + mx, y + my, z + mz))
                if s is None:
                    s = KEEP if y == 0 else AIR
                flat.append(idx(s))

    path = f"{CATEGORY}/{SCHEMATIC}{level}.blueprint"
    hut_te = Compound({
        "id": String("minecolonies:colonybuilding"),
        "x": Short(ax), "y": Short(ay), "z": Short(az),
        "pos": Compound({"x": Int(0), "y": Int(64), "z": Int(0)}),
        "mirror": Byte(0), "inWarehouse": Byte(0), "colony": Int(0),
        "inventory": List[Compound]([Compound({"empty": Byte(1)}) for _ in range(27)]),
        "type": String(BUILDING_ID), "version": Int(0), "pack": String(""), "tagSIze": Int(0),
        "path": String(path), "Item": String(""),
        "blueprintDataProvider": Compound({
            "corner1": Compound({"x": Int(-ax), "y": Int(-ay), "z": Int(-az)}),
            "corner2": Compound({"x": Int(sx - 1 - ax), "y": Int(sy - 1 - ay), "z": Int(sz - 1 - az)}),
            "path": String(path),
            "schematicName": String(f"{SCHEMATIC}{level}"),
            "posTagMap": List[Compound]([Compound({
                "tagPos": Compound({"x": Int(0), "y": Int(-ay), "z": Int(0)}),
                "tagNameList": List[Compound]([Compound({"tagName": String("groundlevel")})]),
            })]),
            "pack": String(""),
        }),
    })

    tile_entities = [hut_te]
    for (bx, by, bz), state in blocks.items():
        if "wall_banner" in state:
            tile_entities.append(Compound({
                "id": String("minecraft:banner"),
                "x": Short(bx - mx), "y": Short(by - my), "z": Short(bz - mz),
                "patterns": List[Compound]([
                    Compound({"pattern": String("minecraft:skull"), "color": String("red")}),
                    Compound({"pattern": String("minecraft:triangles_bottom"), "color": String("gray")}),
                    Compound({"pattern": String("minecraft:border"), "color": String("brown")}),
                ]),
            }))

    required = ["minecolonies", "dragonproofcolonies"]
    if any(s.startswith("iceandfire:") for s in palette):
        required.append("iceandfire")

    root = Compound({
        "version": Byte(1),
        "size_x": Short(sx), "size_y": Short(sy), "size_z": Short(sz),
        "palette": List[Compound]([parse_state(s) for s in palette]),
        "blocks": IntArray(pack_blocks(flat)),
        "tile_entities": List[Compound](tile_entities),
        "entities": List[Compound]([]),
        "required_mods": List[String]([String(m) for m in required]),
        "name": String(f"{SCHEMATIC}{level}.blueprint"),
        "architects": List[String]([String("Claude"), String("Antonio103crip")]),
        "mcversion": Int(DATA_VERSION),
        "optional_data": Compound({"structurize": Compound({
            "primary_offset": Compound({"x": Int(ax), "y": Int(ay), "z": Int(az)})})}),
    })
    return root, (sx, sy, sz), (ax, ay, az), palette, flat


def verify(path, size, anchor, palette, flat):
    f = nbtlib.load(path)
    sx, sy, sz = int(f["size_x"]), int(f["size_y"]), int(f["size_z"])
    assert (sx, sy, sz) == size, (sx, sy, sz, size)
    got = unpack_blocks([int(v) for v in f["blocks"]], sx * sy * sz)
    assert got == flat, "block data round-trip mismatch"
    pal = [str(p["Name"]) for p in f["palette"]]
    ax, ay, az = anchor
    i = (ay * sz + az) * sx + ax
    assert pal[got[i]] == "dragonproofcolonies:blockhutdragonhunterlodge", pal[got[i]]
    po = f["optional_data"]["structurize"]["primary_offset"]
    assert (int(po["x"]), int(po["y"]), int(po["z"])) == anchor


def icon(path, disabled=False):
    img = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    shield = (150, 30, 30, 255) if not disabled else (90, 90, 90, 255)
    bone = (236, 228, 196, 255) if not disabled else (170, 170, 170, 255)
    d.polygon([(8, 6), (56, 6), (56, 34), (32, 60), (8, 34)], fill=shield, outline=(40, 10, 10, 255))
    # dragon skull
    d.rectangle([20, 16, 44, 34], fill=bone)
    d.rectangle([24, 34, 40, 42], fill=bone)
    d.rectangle([24, 22, 29, 27], fill=shield)
    d.rectangle([35, 22, 40, 27], fill=shield)
    d.polygon([(20, 16), (12, 6), (24, 14)], fill=bone)
    d.polygon([(44, 16), (52, 6), (40, 14)], fill=bone)
    img.save(path)


def main():
    os.makedirs(os.path.join(ROOT, CATEGORY), exist_ok=True)
    meta = {
        "icon": "dragonhunters.png",
        "name": "Dragon Hunters",
        "authors": ["Antonio103crip", "Claude"],
        "desc": "Хижина охотника на драконов: пока она стоит, дикие драконы обходят колонию стороной.",
        "mods": ["structurize", "minecolonies", "dragonproofcolonies"],
        "version": "1",
        "pack-format": "1",
    }
    with open(os.path.join(ROOT, "pack.json"), "w", encoding="utf-8") as fh:
        json.dump(meta, fh, ensure_ascii=False, indent=2)
    icon(os.path.join(ROOT, "dragonhunters.png"))
    icon(os.path.join(ROOT, CATEGORY, "icon.png"))
    icon(os.path.join(ROOT, CATEGORY, "icon_disabled.png"), disabled=True)

    for level in range(1, 6):
        root, size, anchor, palette, flat = build_blueprint(level)
        path = os.path.join(ROOT, CATEGORY, f"{SCHEMATIC}{level}.blueprint")
        nbtlib.File(root, gzipped=True).save(path)
        verify(path, size, anchor, palette, flat)
        print(f"level {level}: size {size}, anchor {anchor}, palette {len(palette)}, ok")


if __name__ == "__main__":
    main()
