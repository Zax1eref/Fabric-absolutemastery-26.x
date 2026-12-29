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


# ---------------------------------------------------------------- the pieces: tiles that are stretched over their sides
T = 32
gear, gear_a = np.zeros((4 * T, 4 * T, 3)), np.zeros((4 * T, 4 * T))
light, light_a = np.full((4 * T, 4 * T, 3), 255.0), np.zeros((4 * T, 4 * T))
y, x = np.mgrid[0:T, 0:T]
cx = np.abs(x - 15.5)  # from the middle
edge = np.minimum.reduce([x, T - 1 - x, y, T - 1 - y])
grain = np.random.default_rng(1).random((T, T)) * 0.06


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
t[(np.abs(cx - 10 + y * 0.12) < 0.8) & (edge > 2)] = 0.05
line = ((np.abs(cx - (12 - y * 0.32)) < 1) & (y > 4) & (y < 28) | (np.abs(y - 27) < 1) & (cx < 4)).astype(float)
rgb = ramp(t + 0.12, IVORY)
rgb[edge < 3] = ramp(t, GOLD)[edge < 3]
tile(0, rgb, halo(line, 2))
# BLADE: dark in the middle, light along both edges and at the point
t = 0.72 + 0.28 * (x < 16) - 0.3 * (np.abs(cx - 3) < 1) + grain
tile(1, ramp(t, SILVER), np.clip((cx - 10.5) / 4, 0, 1) ** 1.4 + 0.9 * np.clip((y - 25) / 7, 0, 1) + 0.5 * (cx < 1) * (y < 24))
# CRYSTAL: facets
t = 0.3 + 0.35 * ((x + y // 2) % 16 < 8) + 0.3 * y / T + grain
t[np.abs((x - y * 0.45) % 14 - 7) < 0.8] = 1
tile(2, ramp(t, ICE), 0.16 + 0.5 * (cx > 14) + 0.45 * y / T)
# VENT: light between slats
slat = y % 8
t = 0.5 - 0.09 * slat + grain
t[cx > 12] = 0.62
t[edge < 1] = 0.1
tile(3, ramp(t, IVORY), np.where((slat > 4) & (cx <= 12), [0.5, 0.9, 1][1], 0) * (0.65 + 0.35 * (slat == 6)))
# CORE: a ring around a bright middle
r = np.maximum(cx, np.abs(y - 15.5))
t = 0.42 + 0.2 * (r > 12) - 0.3 * (np.abs(r - 11) < 1) + grain
tile(4, ramp(t, IVORY), halo((r < 5) * 1.0 + (np.abs(r - 9) < 1) * 0.75, 3))
# LIGHT
tile(5, ramp(np.full((T, T), 1.0), GOLD), np.full((T, T), 1.0))
# ENERGY: nothing solid, clear at the edges and in the middle, fading towards the end
fade = 1 - 0.45 * y / T
tile(6, None, fade * (0.5 + 0.6 * np.clip((cx - 11) / 4, 0, 1) + 0.45 * np.clip(1 - cx / 3, 0, 1) + 0.12 * ((y + cx.astype(int)) % 8 < 2)))
# EDGE: the narrow sides of a plate
tile(7, ramp(0.5 + 0.42 * np.cos((x - 11) / 6) + 0 * grain, GOLD), 0 * edge)
# RING: only its rim
tile(8, None, np.clip(1 - np.abs(np.hypot(x - 15.5, y - 15.5) - 14.2) / 1.7, 0, 1) * 0.8)
# LEAF: a rib in the middle and veins that run off it
t = 0.35 + 0.3 * y / T + 0.12 * (x < 16) + grain
t[np.abs((y + cx * 0.8) % 7 - 3) < 0.7] = 0.8
t[cx < 1] = 1
tile(9, ramp(t, LEAF), 0.75 * np.clip((cx - 12) / 3, 0, 1) + 0.6 * np.clip((y - 24) / 8, 0, 1))
save(ENTITY + '/gear.png', gear, gear_a)
save(ENTITY + '/gear_light.png', light, light_a)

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
