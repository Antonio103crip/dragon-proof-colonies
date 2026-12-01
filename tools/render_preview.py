"""Isometric preview renders of the lodge designs (approximate colours, no textures)."""
import sys
from PIL import Image, ImageDraw, ImageFont
from lodge_design import lodge

COLORS = {
    "dark_oak_log": (62, 46, 30), "spruce_planks": (114, 84, 49), "dark_oak_planks": (66, 43, 20),
    "cobblestone": (122, 122, 122), "mossy_cobblestone": (100, 118, 90), "stone_bricks": (125, 125, 125),
    "polished_deepslate": (72, 72, 76), "glass_pane": (170, 210, 230), "bone_block": (225, 220, 200),
    "dragon_bone_block": (236, 228, 196), "dragon_bone_wall": (236, 228, 196), "dragonscale_red": (160, 30, 30),
    "red_wool": (170, 40, 35), "black_wool": (25, 25, 30), "chain": (60, 64, 75), "iron_bars": (120, 120, 125),
    "skeleton_skull": (215, 215, 210), "wither_skeleton_skull": (40, 40, 40), "lantern": (250, 200, 90),
    "soul_lantern": (90, 220, 230), "hay_block": (200, 170, 40), "barrel": (120, 85, 45),
    "fletching_table": (180, 160, 120), "smithing_table": (60, 60, 70), "grindstone": (140, 140, 140),
    "campfire": (255, 140, 30), "soul_campfire": (70, 210, 230), "dark_oak_stairs": (66, 43, 20),
    "dark_oak_slab": (66, 43, 20), "dark_oak_fence": (66, 43, 20), "spruce_door": (100, 72, 40),
    "spruce_trapdoor": (100, 72, 40), "dark_oak_trapdoor": (66, 43, 20), "bell": (230, 190, 60),
    "ladder": (150, 115, 70), "shroomlight": (255, 170, 80), "ochre_froglight": (250, 230, 150),
    "blockhutdragonhunterlodge": (200, 40, 40),
    "deepslate_tile_stairs": (58, 58, 64), "deepslate_tile_slab": (58, 58, 64),
}
SMALL = ("fence", "lantern", "skull", "campfire", "_wall", "chain", "pane", "bell", "ladder", "door", "trapdoor", "grindstone", "bars")
HALF = ("slab", "stairs")


def name_of(state):
    return state.split("[")[0].split(":")[1]


def shade(c, f):
    return tuple(max(0, min(255, int(v * f))) for v in c)


def render(blocks, view, scale=26):
    # view 0: from north-west (front), view 1: from south-east (back)
    pts = []
    for (x, y, z), s in blocks.items():
        if s.endswith(":air"):
            continue
        if view == 1:
            x, z = -x, -z
        pts.append((x, y, z, s))
    # painter's order: far (small x+z) first, low y first
    pts.sort(key=lambda p: (p[0] + p[2], p[1]))
    W, H = 1400, 1300
    img = Image.new("RGB", (W, H), (205, 225, 240))
    d = ImageDraw.Draw(img)
    ox, oy = W // 2, H // 2 + 40
    for x, y, z, s in pts:
        n = name_of(s)
        col = COLORS.get(n, (200, 0, 200))
        h = 1.0
        inset = 0.0
        if any(k in n for k in HALF) and "stairs" not in n:
            h = 0.5
        if any(k in n for k in SMALL):
            inset = 0.3
            if "door" in n:
                inset = 0.0
        # cube corners in iso; camera from -x,-z (front-left)
        def P(px, py, pz):
            sx = ox + (px - pz) * scale * 0.866
            sy = oy + (px + pz) * scale * 0.5 - py * scale
            return (sx, sy)
        x0, x1 = x + inset, x + 1 - inset
        z0, z1 = z + inset, z + 1 - inset
        y0, y1 = y, y + h
        # camera sees the +x (east), +z (south) and top faces
        top = [P(x0, y1, z0), P(x1, y1, z0), P(x1, y1, z1), P(x0, y1, z1)]
        east = [P(x1, y0, z0), P(x1, y1, z0), P(x1, y1, z1), P(x1, y0, z1)]
        south = [P(x0, y0, z1), P(x1, y0, z1), P(x1, y1, z1), P(x0, y1, z1)]
        d.polygon(east, fill=shade(col, 0.72), outline=shade(col, 0.5))
        d.polygon(south, fill=shade(col, 0.88), outline=shade(col, 0.6))
        d.polygon(top, fill=shade(col, 1.08), outline=shade(col, 0.7))
    bbox = Image.eval(img, lambda v: v).convert('RGB')
    bg = Image.new('RGB', img.size, (205, 225, 240))
    from PIL import ImageChops
    box = ImageChops.difference(img, bg).getbbox()
    if box:
        pad = 30
        img = img.crop((max(0, box[0]-pad), max(0, box[1]-pad), min(W, box[2]+pad), min(H, box[3]+pad)))
    return img


def sheet(out_prefix):
    try:
        font = ImageFont.truetype("/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf", 30)
    except OSError:
        font = ImageFont.load_default()
    for lvl in range(1, 6):
        blocks, anchor = lodge(lvl)
        a = render({(-x, y, -z): s for (x, y, z), s in blocks.items()}, 0)
        b = render(blocks, 0)
        w = a.width + b.width + 40
        h = max(a.height, b.height) + 60
        S = Image.new("RGB", (w, h), (205, 225, 240))
        S.paste(a, (0, 60)); S.paste(b, (a.width + 40, 60))
        D = ImageDraw.Draw(S)
        D.text((20, 15), f"Уровень {lvl}: вход", fill=(20, 20, 20), font=font)
        D.text((a.width + 60, 15), f"Уровень {lvl}: сзади", fill=(20, 20, 20), font=font)
        S.save(f"{out_prefix}{lvl}.png")


if __name__ == "__main__":
    sheet(sys.argv[1] if len(sys.argv) > 1 else "preview_")
