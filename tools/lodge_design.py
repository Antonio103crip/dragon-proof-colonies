"""
Design of the Dragon Hunter's Lodge, levels 1-5, as voxel dictionaries.

Coordinates: x = east, y = up, z = south. Front (door) faces north (z = 0 side).
Layer y = 0 is the foundation, sunk into the ground.
Each design returns (blocks: dict[(x,y,z)] -> state string, anchor: (x,y,z)).
A state string looks like "minecraft:dark_oak_stairs[facing=south,half=bottom]".
"""

AIR = "minecraft:air"


def st(name, **props):
    if not props:
        return name
    inner = ",".join(f"{k}={v}" for k, v in sorted(props.items()))
    return f"{name}[{inner}]"


LOG = st("minecraft:dark_oak_log", axis="y")
LOG_X = st("minecraft:dark_oak_log", axis="x")
LOG_Z = st("minecraft:dark_oak_log", axis="z")
PLANK = "minecraft:spruce_planks"
DPLANK = "minecraft:dark_oak_planks"
COBBLE = "minecraft:cobblestone"
MOSSY = "minecraft:mossy_cobblestone"
SBRICK = "minecraft:stone_bricks"
DEEP = "minecraft:polished_deepslate"
GLASS = st("minecraft:glass_pane", north="false", south="false", east="true", west="true", waterlogged="false")
GLASS_NS = st("minecraft:glass_pane", north="true", south="true", east="false", west="false", waterlogged="false")
BONE = st("minecraft:bone_block", axis="y")
BONE_X = st("minecraft:bone_block", axis="x")
BONE_Z = st("minecraft:bone_block", axis="z")
DBONE = st("iceandfire:dragon_bone_block", axis="y")
DBONE_X = st("iceandfire:dragon_bone_block", axis="x")
DBONE_Z = st("iceandfire:dragon_bone_block", axis="z")
DBONE_WALL = st("iceandfire:dragon_bone_wall", up="true", north="none", south="none", east="none", west="none", waterlogged="false")
RED_SCALE = "iceandfire:dragonscale_red"
RED_WOOL = "minecraft:red_wool"
BLACK_WOOL = "minecraft:black_wool"
CHAIN = st("minecraft:chain", axis="y", waterlogged="false")
IRON_BARS = st("minecraft:iron_bars", north="false", south="false", east="false", west="false", waterlogged="false")
SKULL_N = st("minecraft:skeleton_skull", rotation="8")   # looks north
SKULL_S = st("minecraft:skeleton_skull", rotation="0")
WSKULL_N = st("minecraft:wither_skeleton_skull", rotation="8")
LANTERN_HANG = st("minecraft:lantern", hanging="true", waterlogged="false")
LANTERN = st("minecraft:lantern", hanging="false", waterlogged="false")
SOUL_LANTERN = st("minecraft:soul_lantern", hanging="false", waterlogged="false")
HAY = st("minecraft:hay_block", axis="y")
BARREL = st("minecraft:barrel", facing="up", open="false")
TABLE = "minecraft:fletching_table"
SMITH = "minecraft:smithing_table"
GRIND = st("minecraft:grindstone", face="floor", facing="north")


def campfire(soul=False, facing="north"):
    return st("minecraft:soul_campfire" if soul else "minecraft:campfire",
              facing=facing, lit="true", signal_fire="false", waterlogged="false")


def stairs(material, facing, half="bottom", shape="straight"):
    return st(f"minecraft:{material}_stairs", facing=facing, half=half, shape=shape, waterlogged="false")


def slab(material, typ="bottom"):
    return st(f"minecraft:{material}_slab", type=typ, waterlogged="false")


def fence(material="dark_oak", **conn):
    c = {d: "false" for d in ("north", "south", "east", "west")}
    c.update({k: "true" for k, v in conn.items() if v})
    return st(f"minecraft:{material}_fence", waterlogged="false", **c)


def door(facing, half, hinge="left", material="spruce"):
    return st(f"minecraft:{material}_door", facing=facing, half=half, hinge=hinge, open="false", powered="false")


def trapdoor(facing, half="top", material="spruce", open_="true"):
    return st(f"minecraft:{material}_trapdoor", facing=facing, half=half, open=open_, powered="false", waterlogged="false")


def bell(facing="north", attachment="floor"):
    return st("minecraft:bell", attachment=attachment, facing=facing, powered="false")


def banner_wall(color, facing):
    return st(f"minecraft:{color}_wall_banner", facing=facing)


HUT = st("dragonproofcolonies:blockhutdragonhunterlodge", facing="north")
TROPHY_MOUNT = st("dragonproofcolonies:trophy_mount", facing="north")
TROPHY_PEDESTAL = st("dragonproofcolonies:trophy_pedestal", facing="north")
CASE_GLASS = "minecraft:glass"


class Build:
    def __init__(self):
        self.b = {}

    def set(self, x, y, z, s):
        self.b[(x, y, z)] = s

    def fill(self, x0, y0, z0, x1, y1, z1, s):
        for x in range(min(x0, x1), max(x0, x1) + 1):
            for y in range(min(y0, y1), max(y0, y1) + 1):
                for z in range(min(z0, z1), max(z0, z1) + 1):
                    self.b[(x, y, z)] = s

    def get(self, x, y, z):
        return self.b.get((x, y, z), AIR)



# ---------------------------------------------------------------------------
# Version 2: weathered hunter's lodge after the reference picture.
# Gable end faces the front (north), ridge runs front-to-back (along z).
# ---------------------------------------------------------------------------

STONE_MIX = ["minecraft:cobblestone", "minecraft:mossy_cobblestone", "minecraft:cobblestone",
             "minecraft:stone", "minecraft:cobblestone", "minecraft:andesite"]
WOOD_WALL = "minecraft:spruce_planks"
FRAME = st("minecraft:dark_oak_log", axis="y")
FRAME_X = st("minecraft:dark_oak_log", axis="x")
FRAME_Z = st("minecraft:dark_oak_log", axis="z")
STRIPPED_X = st("minecraft:stripped_spruce_log", axis="x")
STRIPPED_Z = st("minecraft:stripped_spruce_log", axis="z")
STUMP = st("minecraft:spruce_log", axis="y")
ANVIL = st("minecraft:chipped_anvil", facing="west")
BREWING = st("minecraft:brewing_stand", has_bottle_0="true", has_bottle_1="true", has_bottle_2="false")
CANDLES = st("minecraft:candle", candles="3", lit="true", waterlogged="false")
SPEAR = st("minecraft:lightning_rod", facing="up", powered="false", waterlogged="false")
HIDE = "minecraft:crimson"  # trapdoor material for hides / wing membrane


def h(x, y, z):
    """Deterministic pseudo-random int for weathering."""
    v = (x * 73856093) ^ (y * 19349663) ^ (z * 83492791)
    return v & 0x7fffffff


def stone(x, y, z):
    return STONE_MIX[h(x, y, z) % len(STONE_MIX)]


def shingle(x, y, z, facing, half="bottom"):
    mat = "dark_oak" if h(x, y, z) % 5 else "spruce"
    return stairs(mat, facing, half)


def hide_panel(facing):
    return trapdoor(facing, "top", "crimson", "true")


def wall_banner(facing):
    return st("minecraft:white_wall_banner", facing=facing)


def hall(B, x0, z0, W, D, stone_rows, wood_rows, porch=0):
    """Main hall. Footprint x0..x1, z0..z1. Floor at y=0. Returns geometry info."""
    x1, z1 = x0 + W - 1, z0 + D - 1
    top = stone_rows + wood_rows
    B.fill(x0, 0, z0, x1, 0, z1, SBRICK)
    B.fill(x0 + 1, 0, z0 + 1, x1 - 1, 0, z1 - 1, "minecraft:spruce_planks")
    for y in range(1, top + 1):
        for x in range(x0, x1 + 1):
            for z in (z0, z1):
                B.set(x, y, z, stone(x, y, z) if y <= stone_rows else WOOD_WALL)
        for z in range(z0, z1 + 1):
            for x in (x0, x1):
                B.set(x, y, z, stone(x, y, z) if y <= stone_rows else WOOD_WALL)
    # timber frame on the wooden part
    for x in (x0, x1):
        for z in (z0, z1):
            B.fill(x, 1, z, x, top, z, FRAME)
    for x in range(x0 + 2, x1 - 1, 2):
        B.fill(x, stone_rows + 1, z1, x, top, z1, FRAME)
    for z in range(z0 + 2, z1 - 1, 3):
        B.fill(x0, stone_rows + 1, z, x0, top, z, FRAME)
        B.fill(x1, stone_rows + 1, z, x1, top, z, FRAME)
    for x in range(x0, x1 + 1):
        B.set(x, top, z0, FRAME_X); B.set(x, top, z1, FRAME_X)
        B.set(x, stone_rows, z0, stone(x, stone_rows, z0))
    for z in range(z0 + 1, z1):
        B.set(x0, top, z, FRAME_Z); B.set(x1, top, z, FRAME_Z)
    B.fill(x0 + 1, 1, z0 + 1, x1 - 1, top, z1 - 1, AIR)

    # door in the middle of the gable front, open, with frame posts
    dx = x0 + W // 2
    B.set(dx, 1, z0, door("north", "lower", material="spruce").replace("open=false", "open=true"))
    B.set(dx, 2, z0, door("north", "upper", material="spruce").replace("open=false", "open=true"))
    B.fill(dx - 1, 1, z0, dx - 1, top, z0, FRAME)
    B.fill(dx + 1, 1, z0, dx + 1, top, z0, FRAME)
    B.set(dx, 3, z0, FRAME_X)

    # windows: front, sides, back; lit from inside
    wy = stone_rows + 1
    for x in (x0 + 1, x1 - 1):
        if abs(x - dx) > 1:
            B.set(x, wy, z0, GLASS)
    for z in range(z0 + 3, z1 - 1, 3):
        B.set(x0, wy, z, GLASS_NS); B.set(x1, wy, z, GLASS_NS)
        B.set(x0 + 1, wy - 1, z, LANTERN)
        B.set(x1 - 1, wy - 1, z, LANTERN)
    B.set(dx, wy, z1, GLASS)

    # steep gable roof, ridge along z, 1 overhang at sides, porch overhang at the front
    half = (W + 1) // 2
    gz = z0 - porch           # front gable sits at the front of the porch
    zf, zb = gz - 1, z1 + 1
    for i in range(half + 1):
        y = top + 1 + i
        xw, xe = x0 - 1 + i, x1 + 1 - i
        if xw > xe:
            break
        for z in range(zf, zb + 1):
            if xw == xe:
                B.set(xw, y, z, slab("dark_oak"))
            else:
                B.set(xw, y, z, shingle(xw, y, z, "east"))
                B.set(xe, y, z, shingle(xe, y, z, "west"))
            if xw + 1 <= xe - 1 and i >= 0:
                # underside of the overhangs stays open; inside is attic
                pass
        # gable walls with frame
        for x in range(xw + 1, xe):
            for z in (gz, z1):
                B.set(x, y, z, WOOD_WALL if (x - x0) % 2 else FRAME)
            for z in range(gz + 1, z1):
                B.set(x, y, z, AIR)
        # a second row of shingles from below to make the roof look thick
        if 0 < i:
            for z in range(zf, zb + 1):
                for xx in (xw - 1, xe + 1):
                    if B.get(xx, y - 1, z) == AIR and x0 - 1 <= xx <= x1 + 1:
                        pass
    ridge_y = top + 1 + (W - 1) // 2 if W % 2 else top + 1 + W // 2
    apex_y = top + 1 + (W // 2)
    # beam across the gable front like in the picture
    for x in range(x0, x1 + 1):
        cur = B.get(x, top + 2, gz)
        if cur != AIR and "_stairs" not in cur:
            B.set(x, top + 2, gz, FRAME_X)

    return {"x0": x0, "x1": x1, "z0": z0, "z1": z1, "top": top, "dx": dx, "apex_y": apex_y,
            "zf": gz, "gz": gz, "stone_rows": stone_rows}


def porch(B, c, depth):
    x0, x1, z0, top = c["x0"], c["x1"], c["z0"], c["top"]
    zf = z0 - depth
    for x in (x0, x1):
        B.fill(x, 0, zf, x, top, zf, FRAME)
        B.set(x, top, zf, FRAME)
    for x in range(x0, x1 + 1):
        B.set(x, top, zf, FRAME_X)
    B.fill(x0 + 1, 0, zf, x1 - 1, 0, z0 - 1, "minecraft:spruce_planks")
    # steps down to the yard
    B.set(c["dx"], 0, zf - 1, stairs("stone_brick", "south"))
    B.set(c["dx"] - 1, 0, zf - 1, stairs("stone_brick", "south"))
    B.set(c["dx"] + 1, 0, zf - 1, stairs("stone_brick", "south"))
    # lantern on a bracket by the door
    B.set(c["dx"] + 2, 3, z0 - 1, LANTERN_HANG)
    B.set(c["dx"] + 2, 4, z0 - 1, FRAME_Z)


def chimney(B, c, top_extra=3):
    x = c["x1"] + 1
    z = c["z1"] - 2
    for y in range(0, c["apex_y"] + top_extra):
        B.set(x, y, z, SBRICK if h(x, y, z) % 3 else "minecraft:cracked_stone_bricks")
    B.set(x, c["apex_y"] + top_extra, z, campfire())  # smoke


def gable_skull(B, c, real_bone, big):
    """Dragon skull mounted on the front gable, looking out over the yard."""
    x = c["dx"]
    y = c["apex_y"] - 2
    z = c["gz"] - 1
    if big:
        y = c["apex_y"] - 3
    bone = DBONE_Z if real_bone else BONE_Z
    bone_x = DBONE_X if real_bone else BONE_X
    horn = DBONE_WALL if real_bone else fence("birch")
    B.set(x, y, z, bone); B.set(x, y + 1, z, bone)
    B.set(x, y, z - 1, bone)  # snout
    B.set(x, y - 1, z - 1, horn if real_bone else "minecraft:bone_block")
    if big:
        # Level 5: a mount for a REAL Ice and Fire dragon head (the player hangs their own),
        # framed by dragon-bone horns. The space in front stays clear for the head.
        mz = c["gz"]
        B.set(x, y, mz, TROPHY_MOUNT)
        for yy in range(y - 1, y + 3):
            for xx in range(x - 2, x + 3):
                for zz in (mz - 1, mz - 2, mz - 3):
                    B.set(xx, yy, zz, AIR)
        B.set(x - 2, y, mz, bone_x); B.set(x + 2, y, mz, bone_x)
        B.set(x - 3, y + 1, mz, bone_x); B.set(x + 3, y + 1, mz, bone_x)
        B.set(x - 3, y + 2, mz - 1, horn); B.set(x + 3, y + 2, mz - 1, horn)
        return
    else:
        B.set(x - 1, y + 1, z, horn); B.set(x + 1, y + 1, z, horn)
        B.set(x - 1, y + 2, z, horn); B.set(x + 1, y + 2, z, horn)


def ridge_spikes(B, c, real_bone):
    """Bone spikes along the ridge: the 'keep away' signal on the roof."""
    x = c["dx"]
    y = c["apex_y"] + 1
    for z in range(c["z0"] + 1, c["z1"], 2):
        B.set(x, y, z, DBONE_WALL if real_bone else fence("birch"))
    B.set(x, y, c["z1"], SKULL_N if not real_bone else WSKULL_N)


def wing_hide(B, c):
    """A dragon-wing hide draped over the west side window."""
    x = c["x0"] - 1
    zc = c["z0"] + 3
    top = c["top"]
    for dz in range(-1, 3):
        length = 3 if dz in (0, 1) else 2
        for k in range(length):
            B.set(x, top - k, zc + dz, hide_panel("west"))


def yard(B, c, lvl):
    x0, x1, zf = c["x0"], c["x1"], c["zf"]
    yz = zf - 6  # yard front edge
    # workbench with bottles and candles, east of the door
    tx = c["dx"] + 2
    B.set(tx, 1, zf - 2, slab("spruce", "top")); B.set(tx + 1, 1, zf - 2, slab("spruce", "top"))
    B.set(tx, 2, zf - 2, BREWING); B.set(tx + 1, 2, zf - 2, CANDLES)
    B.set(tx + 2, 1, zf - 2, BARREL)
    B.set(tx + 2, 1, zf - 3, st("minecraft:barrel", facing="north", open="false"))
    # spears leaning on the wall west of the door
    sx = c["dx"] - 2
    for k, xx in enumerate((sx, sx - 1)):
        B.set(xx, 1, zf - 1, fence("spruce"))
        B.set(xx, 2, zf - 1, fence("spruce"))
        B.set(xx, 3, zf - 1, SPEAR)
    if lvl >= 2:
        wall_bannerpos = (c["dx"] - 1, 3, c["z0"] - 1)
        B.set(*wall_bannerpos, wall_banner("north"))
    if lvl >= 3:
        # rail fence around the yard with a hide drying on it
        for x in range(x0 - 2, x1 + 3):
            if abs(x - c["dx"]) > 1:
                B.set(x, 1, yz, fence("spruce", east=True, west=True))
                B.set(x, 2, yz, STRIPPED_X if x % 3 == 0 else fence("spruce", east=True, west=True))
        for z in range(yz + 1, zf):
            B.set(x0 - 2, 1, z, fence("spruce", north=True, south=True))
            B.set(x1 + 2, 1, z, fence("spruce", north=True, south=True))
        for x in range(x0 - 1, x0 + 3):
            B.set(x, 2, yz - 1, hide_panel("north"))
            B.set(x, 1, yz - 1, hide_panel("north") if x % 2 else AIR)
    if lvl >= 4:
        # anvil on a stump and a chopping block
        B.set(x1 + 1, 1, zf - 3, STUMP); B.set(x1 + 1, 2, zf - 3, ANVIL)
        B.set(x1 + 1, 1, zf - 5, STUMP)
        B.set(x0 - 1, 1, zf - 3, st("minecraft:stripped_spruce_log", axis="y"))
        B.set(x0 - 1, 2, zf - 3, GRIND)
    if lvl >= 5:
        # fire braziers at the yard gate
        for gx in (c["dx"] - 2, c["dx"] + 2):
            B.set(gx, 1, yz, SBRICK)
            B.set(gx, 2, yz, campfire())


def egg_case(B, c):
    """Glass display case on the porch for a REAL dragon egg (the player puts their own)."""
    px, pz = c["x0"] + 1, c["z0"] - 1
    B.set(px, 1, pz, TROPHY_PEDESTAL)
    B.set(px, 2, pz, AIR)
    for (gx, gz) in ((px - 1, pz), (px + 1, pz), (px, pz - 1)):
        B.set(gx, 2, gz, CASE_GLASS)
    B.set(px, 3, pz, CASE_GLASS)


def lean_to(B, c):
    """Low shed against the west wall, like the side roof in the picture."""
    x0, z0, z1 = c["x0"], c["z0"], c["z1"]
    sx0 = x0 - 3
    B.fill(sx0, 0, z0 + 1, x0 - 1, 0, z1 - 1, "minecraft:spruce_planks")
    for z in (z0 + 1, z1 - 1):
        B.fill(sx0, 1, z, sx0, 3, z, FRAME)
    for z in range(z0 + 2, z1 - 1):
        B.set(sx0, 1, z, stone(sx0, 1, z))
        B.set(sx0, 2, z, WOOD_WALL if z % 3 else GLASS_NS)
    for z in range(z0, z1 + 1):
        B.set(sx0 - 1, 3, z, shingle(sx0 - 1, 3, z, "east"))
        B.set(sx0, 4, z, shingle(sx0, 4, z, "east"))
        B.set(sx0 + 1, 4, z, shingle(sx0 + 1, 4, z, "east"))
        B.set(sx0 + 2, 5, z, shingle(sx0 + 2, 5, z, "east"))
    B.fill(sx0 + 1, 1, z0 + 2, x0 - 1, 3, z1 - 2, AIR)
    B.set(sx0 + 1, 1, z1 - 2, BARREL); B.set(sx0 + 1, 1, z1 - 3, HAY)
    B.set(sx0 + 1, 1, z0 + 2, SMITH)
    # doorway from the hall
    B.set(x0, 1, z0 + 2, AIR); B.set(x0, 2, z0 + 2, AIR)


def interior(B, c, lvl):
    x0, x1, z0, z1 = c["x0"], c["x1"], c["z0"], c["z1"]
    B.set(x1 - 1, 1, z1 - 1, BARREL)
    B.set(x0 + 1, 1, z1 - 1, TABLE)
    B.set(x0 + 1, 1, z1 - 2, GRIND)
    for x in range(x0 + 2, x1 - 1, 2):
        B.set(x, 3, z1 - 1, SKULL_N)
    B.set(c["dx"], c["top"], (z0 + z1) // 2, LANTERN_HANG)


def lodge(lvl):
    B = Build()
    W, D, srows, wrows, prch = {1: (7, 9, 2, 2, 0), 2: (7, 9, 2, 2, 2), 3: (9, 11, 2, 3, 2),
                                4: (9, 11, 2, 3, 2), 5: (11, 13, 3, 3, 3)}[lvl]
    x0 = 4 if lvl >= 4 else 2
    z0 = 9
    c = hall(B, x0, z0, W, D, srows, wrows, porch=prch)
    if prch:
        porch(B, c, prch)
    interior(B, c, lvl)
    chimney(B, c)
    gable_skull(B, c, real_bone=lvl >= 3, big=lvl >= 5)
    ridge_spikes(B, c, real_bone=lvl >= 3)
    if lvl >= 3:
        wing_hide(B, c)
    if lvl >= 4:
        lean_to(B, c)
    yard(B, c, lvl)
    if lvl >= 5:
        egg_case(B, c)
    anchor = (c["dx"], 1, z0 + 2)
    B.set(*anchor, HUT)
    return B.b, anchor


def banners(lvl):
    """Block-entity data for banners: positions -> pattern list (beige cloth, red dragon-skull mark, torn edge)."""
    out = {}
    blocks, _ = lodge(lvl)
    for pos, s in blocks.items():
        if "wall_banner" in s:
            out[pos] = [("minecraft:skull", "red"), ("minecraft:triangles_bottom", "gray"), ("minecraft:border", "brown")]
    return out


if __name__ == "__main__":
    for lvl in range(1, 6):
        blocks, anchor = lodge(lvl)
        xs = [p[0] for p in blocks]; ys = [p[1] for p in blocks]; zs = [p[2] for p in blocks]
        print(lvl, len(blocks), (min(xs), max(xs)), (min(ys), max(ys)), (min(zs), max(zs)), anchor)
