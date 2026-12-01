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


def cabin(B, x0, z0, W, D, h, wall=PLANK, base=COBBLE, roof="dark_oak", floor_y=0,
          door_x=None, ridge_extra=0, windows=True):
    """Timber cabin. Footprint x0..x0+W-1, z0..z0+D-1. Walls floor_y+1..floor_y+h. Gable roof, ridge along x."""
    x1, z1 = x0 + W - 1, z0 + D - 1
    fy = floor_y
    # foundation / floor
    B.fill(x0, fy, z0, x1, fy, z1, base)
    B.fill(x0 + 1, fy, z0 + 1, x1 - 1, fy, z1 - 1, DPLANK)
    # walls
    for y in range(fy + 1, fy + h + 1):
        for x in range(x0, x1 + 1):
            for z in (z0, z1):
                B.set(x, y, z, wall)
        for z in range(z0, z1 + 1):
            for x in (x0, x1):
                B.set(x, y, z, wall)
    # stone skirting
    for x in range(x0, x1 + 1):
        for z in (z0, z1):
            B.set(x, fy + 1, z, base)
    for z in range(z0, z1 + 1):
        for x in (x0, x1):
            B.set(x, fy + 1, z, base)
    # corner posts
    for x in (x0, x1):
        for z in (z0, z1):
            B.fill(x, fy + 1, z, x, fy + h, z, LOG)
    # timber framing: posts every 3 blocks
    for x in range(x0 + 3, x1, 3):
        if x != (door_x if door_x is not None else x0 + W // 2):
            B.fill(x, fy + 2, z0, x, fy + h, z0, LOG)
        B.fill(x, fy + 2, z1, x, fy + h, z1, LOG)
    for z in range(z0 + 3, z1, 3):
        B.fill(x0, fy + 2, z, x0, fy + h, z, LOG)
        B.fill(x1, fy + 2, z, x1, fy + h, z, LOG)
    # top beam
    for x in range(x0, x1 + 1):
        B.set(x, fy + h, z0, LOG_X)
        B.set(x, fy + h, z1, LOG_X)
    for z in range(z0 + 1, z1):
        B.set(x0, fy + h, z, LOG_Z)
        B.set(x1, fy + h, z, LOG_Z)
    # interior air
    B.fill(x0 + 1, fy + 1, z0 + 1, x1 - 1, fy + h, z1 - 1, AIR)
    # door
    dx = door_x if door_x is not None else x0 + W // 2
    B.set(dx, fy + 1, z0, door("north", "lower"))
    B.set(dx, fy + 2, z0, door("north", "upper"))
    # windows
    if windows and h >= 3:
        wy = fy + 2
        for x in range(x0 + 2, x1 - 1, 3):
            if abs(x - dx) > 1:
                B.set(x, wy, z0, GLASS)
            B.set(x, wy, z1, GLASS)
        for z in range(z0 + 2, z1 - 1, 3):
            B.set(x0, wy, z, GLASS_NS)
            B.set(x1, wy, z, GLASS_NS)
    # gable roof with 1-block overhang, ridge along x
    top = fy + h
    half_d = (D + 1) // 2
    for i in range(half_d + 1):
        y = top + i
        zn, zs = z0 - 1 + i, z1 + 1 - i
        if zn > zs:
            break
        for x in range(x0 - 1, x1 + 2):
            if zn == zs:
                B.set(x, y, zn, slab(roof))
            else:
                B.set(x, y, zn, stairs(roof, "south"))
                B.set(x, y, zs, stairs(roof, "north"))
        # gable ends
        if i >= 1:
            for z in range(zn + 1, zs):
                B.set(x0, y, z, wall)
                B.set(x1, y, z, wall)
        # attic air
        if i >= 1:
            for x in range(x0 + 1, x1):
                for z in range(zn + 1, zs):
                    B.set(x, y, z, AIR)
    ridge_y = top + (D - 1) // 2 + (1 if D % 2 == 1 else 0)
    if D % 2 == 0:
        ridge_y = top + D // 2
    # ridge cap
    zc = z0 + (D - 1) // 2
    return {"x0": x0, "x1": x1, "z0": z0, "z1": z1, "top": top, "ridge_y": top + (D + 1) // 2, "zc": zc, "door_x": dx}


def roof_totem(B, x, y, z, lvl):
    """The thing on the roof that scares dragons. Grows with level."""
    if lvl == 1:
        B.set(x, y, z, BONE)
        B.set(x, y + 1, z, BONE)
        B.set(x, y + 2, z, SKULL_N)
        B.set(x - 1, y, z, campfire())
        B.set(x + 1, y, z, campfire())
    elif lvl == 2:
        B.fill(x, y, z, x, y + 2, z, BONE)
        B.set(x, y + 3, z, SKULL_N)
        B.set(x - 1, y + 2, z, BONE_X)
        B.set(x + 1, y + 2, z, BONE_X)
        B.set(x - 2, y + 2, z, SKULL_N)
        B.set(x + 2, y + 2, z, SKULL_N)
        B.set(x - 2, y, z, campfire())
        B.set(x + 2, y, z, campfire())
        B.set(x - 1, y, z, fence(east=True))
        B.set(x + 1, y, z, fence(west=True))
    elif lvl == 3:
        # bell frame with bone horns and fire pans
        B.fill(x - 1, y, z, x - 1, y + 2, z, LOG)
        B.fill(x + 1, y, z, x + 1, y + 2, z, LOG)
        B.set(x - 1, y + 3, z, LOG_X); B.set(x, y + 3, z, LOG_X); B.set(x + 1, y + 3, z, LOG_X)
        B.set(x, y + 2, z, bell("east", "ceiling"))
        B.set(x - 2, y + 3, z, DBONE_X); B.set(x + 2, y + 3, z, DBONE_X)
        B.set(x - 3, y + 4, z, DBONE_WALL); B.set(x + 3, y + 4, z, DBONE_WALL)
        B.set(x, y + 4, z, SKULL_N)
        B.set(x - 3, y, z, SBRICK); B.set(x - 3, y + 1, z, campfire())
        B.set(x + 3, y, z, SBRICK); B.set(x + 3, y + 1, z, campfire())
    else:
        dragon_skull(B, x, y, z, big=(lvl == 5))


def dragon_skull(B, x, y, z, big):
    """A dragon skull sculpture of dragon bone, facing north (out over the door)."""
    # pedestal
    B.fill(x - 1, y, z - 1, x + 1, y, z + 1, DEEP)
    B.set(x, y + 1, z, DBONE)
    s = y + 2
    # cranium
    B.fill(x - 1, s, z - 1, x + 1, s + 1, z + 1, DBONE_Z)
    # snout
    B.fill(x - 1, s, z - 3, x + 1, s, z - 2, DBONE_Z)
    B.set(x, s + 1, z - 2, DBONE_Z)
    # eye sockets glow
    B.set(x - 1, s + 1, z - 1, "minecraft:shroomlight" if not big else "minecraft:ochre_froglight")
    B.set(x + 1, s + 1, z - 1, "minecraft:shroomlight" if not big else "minecraft:ochre_froglight")
    # teeth
    B.set(x - 1, s - 1, z - 3, DBONE_WALL); B.set(x + 1, s - 1, z - 3, DBONE_WALL)
    # horns sweeping back
    B.set(x - 2, s + 1, z + 1, DBONE_X); B.set(x + 2, s + 1, z + 1, DBONE_X)
    B.set(x - 2, s + 2, z + 2, DBONE_WALL); B.set(x + 2, s + 2, z + 2, DBONE_WALL)
    if big:
        B.set(x - 3, s + 2, z + 2, DBONE_X); B.set(x + 3, s + 2, z + 2, DBONE_X)
        B.set(x - 3, s + 3, z + 3, DBONE_WALL); B.set(x + 3, s + 3, z + 3, DBONE_WALL)
        B.set(x, s + 2, z, DBONE_Z); B.set(x, s + 2, z + 1, DBONE_WALL)
        # fire braziers either side
        for sx in (x - 4, x + 4):
            B.set(sx, y, z, DEEP); B.set(sx, y + 1, z, campfire(soul=True))
        # red scale banners hanging under the jaw
        B.set(x - 1, s - 1, z - 2, RED_SCALE); B.set(x + 1, s - 1, z - 2, RED_SCALE)
    else:
        for sx in (x - 3, x + 3):
            B.set(sx, y, z, DEEP); B.set(sx, y + 1, z, campfire())


def interior(B, c, lvl):
    x0, x1, z0, z1 = c["x0"], c["x1"], c["z0"], c["z1"]
    fy = 1
    B.set(x1 - 1, fy, z1 - 1, BARREL)
    B.set(x0 + 1, fy, z1 - 1, TABLE)
    if lvl >= 2:
        B.set(x1 - 1, fy, z1 - 2, BARREL)
        B.set(x0 + 1, fy, z1 - 2, GRIND)
    if lvl >= 3:
        B.set(x0 + 2, fy, z1 - 1, SMITH)
    # trophy wall: skulls on the back wall
    for x in range(x0 + 2, x1 - 1, 2):
        B.set(x, fy + 2, z1 - 1, SKULL_N)
    B.set((x0 + x1) // 2, c["top"], (z0 + z1) // 2, LANTERN_HANG)


def lodge(lvl):
    B = Build()
    # footprint grows with level
    W, D, h = {1: (7, 7, 4), 2: (9, 7, 4), 3: (11, 9, 5), 4: (11, 9, 5), 5: (13, 9, 5)}[lvl]
    margin = 1
    x0, z0 = margin + (3 if lvl >= 4 else 0), margin
    wall = PLANK
    base = COBBLE if lvl < 3 else SBRICK
    roof = "dark_oak" if lvl < 3 else "deepslate_tile"
    c = cabin(B, x0, z0, W, D, h, wall=wall, base=base, roof=roof)
    interior(B, c, lvl)

    # porch posts with lanterns
    dx = c["door_x"]
    B.set(dx - 1, 1, z0 - 1, fence())
    B.set(dx + 1, 1, z0 - 1, fence())
    B.set(dx - 1, 2, z0 - 1, LANTERN)
    B.set(dx + 1, 2, z0 - 1, LANTERN)

    # hay and a weapon rack outside on level 2+
    if lvl >= 2:
        B.set(c["x1"] + 1, 1, z0 + 1, HAY)
        B.set(c["x1"] + 1, 2, z0 + 1, HAY)
        B.set(c["x1"] + 1, 1, z0 + 2, BARREL)

    # chimney on level 2+
    if lvl >= 2:
        cx, cz = c["x1"] - 1, c["z1"]
        for y in range(1, c["ridge_y"] + 2):
            B.set(cx, y, cz + 1 if y < 1 else cz, MOSSY if y % 3 == 0 else COBBLE)
        B.set(cx, c["ridge_y"] + 2, cz, campfire())

    # trophies above door: dragon-bone horns from level 3
    if lvl >= 3:
        B.set(dx - 1, c["top"], z0 - 1, DBONE_WALL)
        B.set(dx + 1, c["top"], z0 - 1, DBONE_WALL)
        B.set(dx, c["top"], z0 - 1, WSKULL_N)

    # watch tower from level 4
    if lvl >= 4:
        tx0, tz0 = 0, z0 + 2
        th = 9 if lvl == 4 else 11
        B.fill(tx0, 0, tz0, tx0 + 2, 0, tz0 + 2, SBRICK)
        for y in range(1, th + 1):
            for (x, z) in [(tx0, tz0), (tx0 + 2, tz0), (tx0, tz0 + 2), (tx0 + 2, tz0 + 2)]:
                B.set(x, y, z, LOG)
            for (x, z) in [(tx0 + 1, tz0), (tx0, tz0 + 1), (tx0 + 2, tz0 + 1), (tx0 + 1, tz0 + 2)]:
                B.set(x, y, z, SBRICK if y <= 2 else (DPLANK if y % 4 else GLASS))
            B.set(tx0 + 1, y, tz0 + 1, st("minecraft:ladder", facing="east", waterlogged="false"))
        # tower door into the lodge side
        B.set(tx0 + 2, 1, tz0 + 1, AIR); B.set(tx0 + 2, 2, tz0 + 1, AIR)
        B.set(tx0 + 3, 1, tz0 + 1, AIR); B.set(tx0 + 3, 2, tz0 + 1, AIR)
        B.set(x0, 1, tz0 + 1, AIR); B.set(x0, 2, tz0 + 1, AIR)
        # platform
        py = th + 1
        B.fill(tx0 - 1, py, tz0 - 1, tx0 + 3, py, tz0 + 3, DPLANK)
        B.set(tx0 + 1, py, tz0 + 1, trapdoor("north", "top", "dark_oak", "false"))
        for x in range(tx0 - 1, tx0 + 4):
            for z in (tz0 - 1, tz0 + 3):
                B.set(x, py + 1, z, fence(east=x < tx0 + 3, west=x > tx0 - 1))
        for z in range(tz0, tz0 + 3):
            B.set(tx0 - 1, py + 1, z, fence(north=True, south=True))
            B.set(tx0 + 3, py + 1, z, fence(north=True, south=True))
        B.set(tx0 + 1, py + 1, tz0 - 1, bell("north", "floor"))
        B.set(tx0 - 1, py + 2, tz0 - 1, SOUL_LANTERN)
        B.set(tx0 + 3, py + 2, tz0 - 1, SOUL_LANTERN)
        if lvl == 5:
            # red dragon-scale flag
            B.fill(tx0 + 1, py + 1, tz0 + 3, tx0 + 1, py + 5, tz0 + 3, fence())
            B.fill(tx0 + 1, py + 3, tz0 + 4, tx0 + 1, py + 5, tz0 + 5, RED_WOOL)
            B.set(tx0 + 1, py + 4, tz0 + 5, BLACK_WOOL)

    # roof totem on the ridge, over the middle of the lodge
    tx = (c["x0"] + c["x1"]) // 2
    roof_totem(B, tx, c["ridge_y"], c["zc"], lvl)

    # hut block inside, just behind the door, facing the door
    anchor = (dx, 1, z0 + 2)
    B.set(*anchor, HUT)
    return B.b, anchor


if __name__ == "__main__":
    for lvl in range(1, 6):
        blocks, anchor = lodge(lvl)
        xs = [p[0] for p in blocks]; ys = [p[1] for p in blocks]; zs = [p[2] for p in blocks]
        print(lvl, len(blocks), (min(xs), max(xs)), (min(ys), max(ys)), (min(zs), max(zs)), anchor)
