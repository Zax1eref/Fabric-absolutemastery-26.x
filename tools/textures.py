"""Draws all textures of The Absolute Mastery. Needs numpy and Pillow: python tools/textures.py"""
import os
import numpy as np
from PIL import Image

ASSETS = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../src/main/resources/assets/absolute-mastery')
ENTITY = ASSETS + '/textures/entity'
os.makedirs(ENTITY, exist_ok=True)
IVORY = [(58, 48, 44), (150, 134, 120), (214, 204, 192), (240, 236, 228), (255, 255, 255)]
SILVER = [(74, 80, 96), (128, 138, 158), (184, 194, 212), (226, 233, 244), (255, 255, 255)]
LEAF = [(22, 62, 20), (44, 112, 30), (88, 168, 44), (150, 214, 70), (222, 250, 140)]
GOLD = [(70, 38, 14), (150, 92, 24), (222, 162, 48), (255, 214, 104), (255, 246, 200)]
ICE = [(38, 84, 128), (84, 150, 196), (150, 210, 238), (214, 244, 255), (255, 255, 255)]


def ramp(t, colors):
    """A few flat steps between the colors, as pixel art has them."""
    t = np.round(np.clip(t, 0, 1) * 12) / 12 * (len(colors) - 1)
    i = np.minimum(t.astype(int), len(colors) - 2)
    c = np.array(colors, float)
    return c[i] * (1 - (t - i))[..., None] + c[i + 1] * (t - i)[..., None]


def halo(line, size, strength=0.45):
    """A soft shine around bright pixels."""
    out = line.copy()
    for dy in range(-size, size + 1):
        for dx in range(-size, size + 1):
            d = max(abs(dx), abs(dy))
            if d:
                y, x = np.mgrid[0:line.shape[0], 0:line.shape[1]]
                y, x = y - dy, x - dx
                ok = (y >= 0) & (x >= 0) & (y < line.shape[0]) & (x < line.shape[1])
                out[ok] = np.maximum(out[ok], line[y[ok], x[ok]] * strength * (1 - d / (size + 1)))
    return out


def save(name, rgb, alpha):
    Image.fromarray(np.dstack([rgb, alpha * 255]).clip(0, 255).astype(np.uint8)).save(name)


# ---------------------------------------------------------------- the pieces: tiles that are stretched over their sides, once for every material
T = 32
y, x = np.mgrid[0:T, 0:T]
cx = np.abs(x - 15.5)  # from the middle
edge = np.minimum.reduce([x, T - 1 - x, y, T - 1 - y])
grain = np.random.default_rng(1).random((T, T)) * 0.06


def cells(n, seed):
    """Stones of a wall: how bright each one is, and how far it is to the next one."""
    r = np.random.default_rng(seed)
    p = r.random((n, 2)) * T
    d = np.sort([np.minimum(np.abs(x - px), T - np.abs(x - px)) ** 2 + np.minimum(np.abs(y - py), T - np.abs(y - py)) ** 2 for px, py in p], axis=0) ** 0.5
    k = np.argmin([np.minimum(np.abs(x - px), T - np.abs(x - px)) ** 2 + np.minimum(np.abs(y - py), T - np.abs(y - py)) ** 2 for px, py in p], axis=0)
    return r.random(n)[k], d[1] - d[0]


def scales(size):
    row = y // size
    return np.hypot((x + row % 2 * size) % (2 * size) - size + 0.5, y % size) / size


stone, gap = cells(11, 4)
shard, crack = cells(7, 9)
wood = np.sin(x * 1.1 + 1.6 * np.sin(y * 0.2 + x // 8))
knot = np.hypot(x - 21, (y - 13) * 0.6)
wood[knot < 6] = np.sin(knot * 2.2)[knot < 6]
facet = ((x + y) // 8 % 2 + (x - y) // 8 % 2) / 2
swirl = np.sin(np.hypot(cx - 9, y % 16 - 8) * 1.5)
mail = np.minimum(np.abs(np.hypot(x % 8 - 3.5, y % 8 - 3.5) - 3), np.abs(np.hypot((x + 4) % 8 - 3.5, (y + 4) % 8 - 3.5) - 3))
rivet = np.hypot(cx - 11, np.abs(y - 15.5) - 11) < 1.6
stitch = (edge == 4) & ((x + y) % 5 < 3)
NONE = np.zeros((T, T))
# what a surface looks like: added to its brightness, and the light that comes out of it
LOOKS = {
    'porcelain': (NONE, None),
    'wood': (0.13 * wood - 0.05, 0.7 * (wood > 0.93) * (cx > 4)),
    'stone': (0.34 * stone - 0.2 - 0.4 * (gap < 1.2), 0.9 * (gap < 1) * (np.hypot(x - 16, y - 18) < 12)),
    'copper': (0.05 * (y % 4 < 2) + 0.4 * rivet - 0.08, 0.9 * (np.abs(np.abs(y - 15.5) - 6) < 0.9) * (cx < 9) + 0.9 * (np.abs(cx - 9) < 0.9) * (np.abs(y - 15.5) < 7)),
    'iron': (0.08 * ((x * 3 + y) % 7 < 2) + 0.35 * rivet - 0.05, 0.9 * (cx < 1) * (y > 5) * (y < 27)),
    'gold': (0.16 * swirl, 0.8 * (swirl > 0.93)),
    'diamond': (0.34 * facet - 0.1 + 0.3 * (np.abs((x + y) % 16 - 7.5) < 1), 0.5 * (np.abs((x - y) % 16 - 7.5) < 0.8)),
    'netherite': (0.24 * shard - 0.1 - 0.4 * (crack < 1.5), 1.0 * (crack < 1.1)),
    'leather': (0.14 * stone - 0.1 + 0.5 * stitch, 0.5 * stitch),
    'chain': (0.5 * (mail < 0.8) - 0.3, 0.35 * (mail < 0.5) * (cx < 6)),
    'sea': (0.45 * (scales(8) < 0.85) - 0.25 - 0.25 * scales(8), 0.6 * (np.abs(scales(8) - 0.95) < 0.09)),
}
# the surface, its rim, blades, crystals and leaves (of leather they are feathers)
COLORS = {
    'porcelain': (IVORY, GOLD, SILVER, ICE, LEAF),
    'wood': ([(44, 27, 14), (88, 56, 28), (134, 90, 46), (178, 128, 72), (218, 174, 112)], [(30, 18, 9), (58, 37, 18), (88, 58, 30), (120, 84, 46), (158, 118, 70)],
             [(84, 54, 28), (138, 96, 52), (186, 142, 88), (220, 184, 130), (246, 222, 176)], [(110, 50, 8), (176, 92, 16), (228, 146, 32), (255, 196, 84), (255, 236, 170)], LEAF),
    'stone': ([(38, 38, 42), (76, 76, 80), (116, 116, 120), (154, 154, 156), (196, 196, 194)], [(24, 28, 24), (46, 52, 44), (74, 82, 68), (108, 116, 98), (152, 160, 140)],
              [(48, 50, 56), (80, 84, 90), (112, 116, 122), (146, 150, 154), (190, 194, 194)], [(56, 60, 70), (98, 104, 118), (146, 154, 168), (192, 200, 210), (238, 242, 246)], [(26, 50, 20), (52, 84, 34), (86, 122, 52), (128, 160, 80), (180, 204, 124)]),
    'copper': ([(76, 30, 16), (138, 62, 34), (196, 102, 62), (232, 146, 100), (255, 202, 160)], [(14, 62, 54), (34, 110, 94), (76, 160, 136), (128, 204, 174), (190, 236, 212)],
               [(110, 44, 22), (176, 84, 48), (226, 130, 84), (250, 178, 130), (255, 226, 194)], [(20, 80, 70), (44, 132, 114), (90, 184, 158), (150, 224, 196), (214, 248, 230)], [(14, 62, 54), (34, 110, 94), (76, 160, 136), (128, 204, 174), (190, 236, 212)]),
    'iron': ([(50, 52, 58), (100, 104, 112), (158, 162, 170), (208, 212, 218), (250, 252, 255)], [(20, 22, 28), (42, 46, 56), (76, 82, 96), (120, 128, 144), (174, 182, 198)],
             [(70, 74, 84), (128, 134, 146), (184, 190, 200), (226, 230, 236), (255, 255, 255)], [(60, 66, 80), (112, 122, 140), (166, 178, 196), (212, 222, 234), (250, 252, 255)], LEAF),
    'gold': ([(98, 52, 10), (172, 106, 20), (232, 168, 36), (255, 214, 82), (255, 244, 176)], [(150, 120, 96), (198, 174, 146), (230, 214, 192), (246, 238, 224), (255, 255, 252)],
             [(150, 88, 18), (214, 148, 34), (250, 202, 70), (255, 232, 130), (255, 252, 214)], [(110, 8, 20), (172, 20, 36), (226, 52, 62), (255, 116, 112), (255, 200, 190)], GOLD),
    'diamond': ([(12, 66, 84), (30, 126, 142), (70, 194, 200), (146, 236, 232), (230, 255, 252)], [(70, 104, 136), (122, 160, 188), (178, 208, 226), (222, 240, 248), (255, 255, 255)],
                [(28, 110, 130), (68, 176, 188), (126, 226, 226), (188, 248, 244), (244, 255, 255)], [(20, 104, 128), (54, 174, 190), (112, 228, 228), (182, 250, 244), (255, 255, 255)], ICE),
    'netherite': ([(14, 11, 14), (31, 26, 30), (54, 46, 50), (82, 72, 74), (122, 108, 106)], [(36, 18, 10), (76, 42, 18), (130, 82, 32), (184, 130, 58), (232, 188, 108)],
                  [(16, 13, 16), (30, 26, 30), (50, 43, 47), (74, 64, 67), (118, 100, 94)], [(64, 10, 8), (140, 28, 10), (220, 78, 18), (255, 154, 46), (255, 234, 146)], [(64, 10, 8), (140, 28, 10), (220, 78, 18), (255, 154, 46), (255, 234, 146)]),
    'leather': ([(48, 25, 14), (94, 52, 29), (142, 85, 50), (184, 122, 78), (222, 168, 120)], [(116, 96, 72), (166, 144, 114), (206, 188, 158), (234, 220, 196), (252, 244, 228)],
                [(120, 108, 88), (170, 156, 132), (212, 200, 178), (238, 230, 214), (255, 252, 244)], ICE, [(70, 40, 24), (150, 112, 78), (214, 192, 160), (240, 228, 206), (255, 252, 244)]),
    'chain': ([(26, 28, 34), (58, 62, 70), (100, 106, 116), (150, 156, 166), (208, 214, 222)], [(44, 46, 54), (84, 88, 98), (130, 136, 148), (178, 184, 194), (230, 234, 240)],
              SILVER, ICE, LEAF),
    'sea': ([(12, 48, 50), (30, 94, 90), (66, 148, 134), (120, 198, 176), (194, 236, 214)], [(106, 82, 50), (158, 130, 86), (206, 180, 130), (236, 218, 174), (255, 246, 218)],
            [(30, 92, 100), (66, 146, 150), (118, 196, 192), (176, 230, 220), (236, 255, 248)], [(120, 30, 52), (186, 58, 84), (236, 106, 124), (255, 164, 170), (255, 222, 220)], [(20, 70, 50), (40, 118, 74), (80, 168, 104), (140, 212, 140), (206, 244, 190)]),
}


def draw(name):
    body, rim, blade, crystal, leaf = COLORS[name]
    look, veins = LOOKS[name]
    gear, gear_a = np.zeros((4 * T, 4 * T, 3)), np.zeros((4 * T, 4 * T))
    light, light_a = np.full((4 * T, 4 * T, 3), 255.0), np.zeros((4 * T, 4 * T))

    def tile(k, rgb=None, shine=None):
        at = slice(k // 4 * T, k // 4 * T + T), slice(k % 4 * T, k % 4 * T + T)
        if rgb is not None:
            gear[at], gear_a[at] = rgb, 1
        if shine is not None:
            light_a[at] = np.clip(shine, 0, 1)

    # PLATE: bevelled, with a seam and two lines of light that meet at the end
    t = 0.36 + 0.14 * (x + T - y) / T / 2 + grain
    t[edge < 2] = 0.8
    t[(edge < 2) & ((x > 29) | (y < 2))] = 0.12
    t[(edge == 2)] = 0.1
    if veins is None:
        t[(np.abs(cx - 10 + y * 0.12) < 0.8) & (edge > 2)] = 0.05
        line = ((np.abs(cx - (12 - y * 0.32)) < 1) & (y > 4) & (y < 28) | (np.abs(y - 27) < 1) & (cx < 4)).astype(float)
    else:
        line = veins * (edge > 3)
    rgb = ramp(t + 0.12 + look, body)
    rgb[edge < 3] = ramp(t, rim)[edge < 3]
    tile(0, rgb, halo(line, 2))
    # BLADE: dark in the middle, light along both edges and at the point
    t = 0.72 + 0.28 * (x < 16) - 0.3 * (np.abs(cx - 3) < 1) + grain + 0.7 * look
    tile(1, ramp(t, blade), np.clip((cx - 10.5) / 4, 0, 1) ** 1.4 + 0.9 * np.clip((y - 25) / 7, 0, 1) + 0.5 * (cx < 1) * (y < 24))
    # CRYSTAL: facets
    t = 0.3 + 0.35 * ((x + y // 2) % 16 < 8) + 0.3 * y / T + grain
    t[np.abs((x - y * 0.45) % 14 - 7) < 0.8] = 1
    tile(2, ramp(t, crystal), 0.16 + 0.5 * (cx > 14) + 0.45 * y / T)
    # VENT: light between slats
    slat = y % 8
    t = 0.5 - 0.09 * slat + grain + 0.5 * look
    t[cx > 12] = 0.62
    t[edge < 1] = 0.1
    tile(3, ramp(t, body), np.where((slat > 4) & (cx <= 12), 0.9, 0) * (0.65 + 0.35 * (slat == 6)))
    # CORE: a ring around a bright middle
    r = np.maximum(cx, np.abs(y - 15.5))
    t = 0.42 + 0.2 * (r > 12) - 0.3 * (np.abs(r - 11) < 1) + grain + look
    tile(4, ramp(t, body), halo((r < 5) * 1.0 + (np.abs(r - 9) < 1) * 0.75, 3))
    # LIGHT
    tile(5, ramp(np.full((T, T), 1.0), rim), np.full((T, T), 1.0))
    # ENERGY: nothing solid, clear at the edges and in the middle, fading towards the end
    fade = 1 - 0.45 * y / T
    tile(6, None, fade * (0.5 + 0.6 * np.clip((cx - 11) / 4, 0, 1) + 0.45 * np.clip(1 - cx / 3, 0, 1) + 0.12 * ((y + cx.astype(int)) % 8 < 2)))
    # EDGE: the narrow sides of a plate
    tile(7, ramp(0.5 + 0.42 * np.cos((x - 11) / 6) + 0.6 * look, rim), 0 * edge)
    # RING: only its rim
    tile(8, None, np.clip(1 - np.abs(np.hypot(x - 15.5, y - 15.5) - 14.2) / 1.7, 0, 1) * 0.8)
    # LEAF: a rib in the middle and veins that run off it
    t = 0.35 + 0.3 * y / T + 0.12 * (x < 16) + grain
    t[np.abs((y + cx * 0.8) % 7 - 3) < 0.7] = 0.8
    t[cx < 1] = 1
    tile(9, ramp(t, leaf), 0.75 * np.clip((cx - 12) / 3, 0, 1) + 0.6 * np.clip((y - 24) / 8, 0, 1))
    # the colors of the surface and of its rim from dark to bright, for what the game paints by itself
    tile(10, ramp(x / (T - 1), body))
    tile(11, ramp(x / (T - 1), rim))
    save(ENTITY + '/gear_%s.png' % name, gear, gear_a)
    save(ENTITY + '/gear_%s_light.png' % name, light, light_a)


for name in LOOKS:
    draw(name)

# ---------------------------------------------------------------- the icon: a star of all colors in a golden ring
N = 32
COLORS = [(0xFF, 0xC2, 0x3C), (0x4F, 0xA8, 0xFF), (0xFF, 0x3B, 0x30), (0x1F, 0xE0, 0xC4), (0x7C, 0xFF, 0x4F), (0x8A, 0x4D, 0xFF), (0xFF, 0x8B, 0x2B), (0x4F, 0xE9, 0xFF)]
y, x = np.mgrid[0:N, 0:N] - 15.5
r, angle = np.hypot(x, y), np.arctan2(x, -y) % (2 * np.pi)
k = np.round(angle / (np.pi / 4)).astype(int) % 8
off = np.abs((angle + np.pi / 8) % (np.pi / 4) - np.pi / 8) * r  # from the middle of the ray
length = np.where(k % 2 == 0, 15, 10)
ray = off < 3.4 * (1 - r / length)
rgb = ramp(0.3 - r / 70, [(8, 8, 16), (22, 22, 40), (40, 40, 70), (60, 60, 100), (90, 90, 140)])
ring = np.abs(r - 11.5) < 1.3
rgb[ring] = ramp(0.75 - (x + y) / 50, GOLD)[ring]
rgb[ray] = np.array(COLORS, float)[k][ray] * np.clip(1.25 - r / 24, 0.6, 1)[ray][:, None] + 255 * np.clip(0.75 - r / 9, 0, 1)[ray][:, None]
rgb[r < 2.6] = 255
Image.fromarray(rgb.clip(0, 255).astype(np.uint8)).resize((256, 256), Image.NEAREST).save(ASSETS + '/icon.png')
