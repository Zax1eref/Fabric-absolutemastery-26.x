"""Draws the screen of The Absolute Mastery: everything is white and gets its color in the game. Needs numpy and Pillow: python tools/interface.py"""
import math
import os
import numpy as np
from PIL import Image, ImageDraw, ImageFilter

GUI = os.path.join(os.path.dirname(os.path.abspath(__file__)), '../src/main/resources/assets/absolute-mastery/textures/gui')
os.makedirs(GUI + '/icon', exist_ok=True)


def save(name, alpha, light=1.0):
    """The game may shrink and stretch them, so they are smoothed."""
    alpha = np.asarray(alpha, float)
    rgb = np.broadcast_to(np.asarray(light, float) * 255, alpha.shape)
    Image.fromarray(np.dstack([rgb, rgb, rgb, alpha * 255]).clip(0, 255).astype(np.uint8)).save(GUI + '/' + name + '.png')
    with open(GUI + '/' + name + '.png.mcmeta', 'w', newline='\n') as meta:
        meta.write('{"texture": {"blur": true, "clamp": true}}\n')


def blur(a, radius):
    return np.asarray(Image.fromarray((np.clip(a, 0, 1) * 255).astype(np.uint8)).filter(ImageFilter.GaussianBlur(radius)), float) / 255


def turned(points, degrees, x=12, y=12):
    c, s = math.cos(math.radians(degrees)), math.sin(math.radians(degrees))
    return [(x + (px - x) * c - (py - y) * s, y + (px - x) * s + (py - y) * c) for px, py in points]


class Pen:
    """Draws on a field of 24 by 24, much finer than it is saved."""
    FINE = 32

    def __init__(self, turn=0):
        self.image = Image.new('L', (24 * self.FINE,) * 2)
        self.draw = ImageDraw.Draw(self.image)
        self.turn = turn

    def at(self, points):
        return [(x * self.FINE, y * self.FINE) for x, y in turned(points, self.turn)]

    def area(self, *points, light=1.0):
        self.draw.polygon(self.at(points), fill=int(light * 255))

    def line(self, *points, width=1.8, light=1.0):
        p, r = self.at(points), width * self.FINE / 2
        self.draw.line(p, fill=int(light * 255), width=int(2 * r), joint='curve')
        for x, y in p:
            self.draw.ellipse((x - r, y - r, x + r, y + r), fill=int(light * 255))

    def disc(self, x, y, r, light=1.0):
        self.area(*[(x + r * math.sin(a / 32 * math.pi), y + r * math.cos(a / 32 * math.pi)) for a in range(64)], light=light)

    def arc(self, x, y, r, start, end, width=1.8, light=1.0, flat=1.0):
        """From the top, clockwise, in degrees."""
        steps = max(2, int(abs(end - start) / 4))
        angles = [math.radians(start + (end - start) * i / steps) for i in range(steps + 1)]
        self.line(*[(x + r * math.sin(a), y - r * flat * math.cos(a)) for a in angles], width=width, light=light)

    def smooth(self, *points, light=1.0):
        """An area whose corners are round, except where a point is given twice."""
        out, n = [], len(points)
        for i in range(n):
            a, b, c, d = (np.array(points[(i + k) % n], float) for k in (-1, 0, 1, 2))
            if (b == c).all():
                continue
            for t in np.linspace(0, 1, 12, endpoint=False):
                out.append(tuple(0.5 * (2 * b + (c - a) * t + (2 * a - 5 * b + 4 * c - d) * t ** 2 + (3 * b - a - 3 * c + d) * t ** 3)))
        self.area(*out, light=light)

    def pixels(self, size):
        return np.asarray(self.image.resize((size, size), Image.LANCZOS), float) / 255


# ---------------------------------------------------------------- the icons
def unarmed(p):
    for i, top in enumerate((7.2, 5.6, 5.4, 6.6)):
        x = 4.6 + i * 3.7
        p.smooth((x, top), (x + 1.6, top - 1), (x + 3.2, top), (x + 3.2, 12), (x, 12), light=1 - 0.14 * (i % 2))
    p.smooth((4.4, 12.6), (4.4, 12.6), (19.2, 12.6), (19.2, 12.6), (19, 17), (16.6, 21.4), (16.6, 21.4), (7.4, 21.4), (7.4, 21.4), (5, 17), light=0.62)
    p.line((5.6, 14.2), (12.6, 14.2), (14.4, 16.4), width=3)


def blades(p):
    p.turn = 45
    p.area((12, -1.6), (14.4, 2), (14.4, 15.4), (12, 15.4))
    p.area((12, -1.6), (9.6, 2), (9.6, 15.4), (12, 15.4), light=0.6)
    p.area((6, 15.2), (18, 15.2), (16.6, 17.6), (7.4, 17.6))
    p.line((12, 18), (12, 22), width=2, light=0.8)
    p.disc(12, 23.4, 1.6)


def heavy(p):
    p.turn = 20
    p.line((12, 2.4), (12, 22.6), width=2, light=0.75)
    for side in (-1, 1):
        p.smooth(*[(12 + side * x, y) for x, y in ((1.4, 5), (1.4, 5), (5, 4.4), (8.6, 1.6), (8.6, 1.6), (10.6, 7.6), (8.6, 13.6), (8.6, 13.6), (5, 10.8), (1.4, 10.2), (1.4, 10.2))], light=1 if side > 0 else 0.62)


def polearms(p):
    p.turn = 45
    p.line((12, 7), (12, 24.6), width=1.7, light=0.75)
    p.area((12, -1.4), (14.1, 4), (12, 9)), p.area((12, -1.4), (9.9, 4), (12, 9), light=0.62)
    for side in (-1, 1):
        p.smooth(*[(12 + side * x, y) for x, y in ((0, 11.6), (0, 11.6), (4.6, 9.6), (5.6, 1.8), (5.6, 1.8), (7.2, 5), (6.4, 11.4), (0, 14), (0, 14))], light=1 if side > 0 else 0.7)


def archery(p):
    p.turn = 45
    p.arc(12, 16.2, 12, -62, 62, width=2)
    p.line((1.4, 10.6), (12, 17.6), (22.6, 10.6), width=0.8, light=0.7)
    p.line((12, 1), (12, 19), width=1.3)
    p.area((12, -3.6), (14.6, 2), (9.4, 2))
    p.line((9.8, 21), (12, 18.6), (14.2, 21), width=1.3)


def blocking(p):
    outline = ((12, 1.6), (12, 1.6), (16, 3.8), (20.6, 4.4), (20.6, 4.4), (20.2, 13), (12, 22.6), (12, 22.6), (3.8, 13), (3.4, 4.4), (3.4, 4.4), (8, 3.8))
    p.smooth(*outline)
    p.smooth(*[(12 + (x - 12) * 0.79, 11.6 + (y - 11.6) * 0.79) for x, y in outline], light=0)
    p.area((12, 5.6), (17, 7.2), (16.4, 12.6), (12, 18.4)), p.area((12, 5.6), (7, 7.2), (7.6, 12.6), (12, 18.4), light=0.5)


def mining(p):
    p.turn = 45
    p.line((12, 4), (12, 23.6), width=2, light=0.7)
    p.smooth((-0.6, 9.4), (-0.6, 9.4), (4.6, 3.4), (12, 1.4), (19.4, 3.4), (24.6, 9.4), (24.6, 9.4), (18.6, 6.6), (12, 5.8), (5.4, 6.6))
    p.area((10, 0.6), (14, 0.6), (14.4, 7), (9.6, 7), light=0.8)


def woodcutting(p):
    p.area((10.6, 18), (13.4, 18), (13.8, 23), (10.2, 23), light=0.6)
    for top, bottom, wide in ((9.6, 19, 9), (5, 13.6, 7.2), (0.8, 8.4, 5.2)):
        p.area((12, top), (12 + wide, bottom), (12, bottom - 1.2))
        p.area((12, top), (12 - wide, bottom), (12, bottom - 1.2), light=0.6)


def digging(p):
    p.turn = 45
    p.line((12, 3), (12, 14), width=1.9, light=0.75)
    p.line((8.6, 0), (15.4, 0), (12, 4), (8.6, 0), width=1.6)
    p.smooth((7.4, 12.6), (7.4, 12.6), (12, 13.6), (12, 13.6), (12, 25.6), (12, 25.6), (7.6, 20.6), light=0.62)
    p.smooth((16.6, 12.6), (16.6, 12.6), (12, 13.6), (12, 13.6), (12, 25.6), (12, 25.6), (16.4, 20.6))


def farming(p):
    p.turn = 14
    p.line((12, 9), (12, 24), width=1.3, light=0.75)
    p.smooth((12, -0.6), (12, -0.6), (13.9, 3), (12, 6.4), (12, 6.4), (10.1, 3))
    for i in range(4):
        for side in (-1, 1):
            y = 4 + i * 4
            p.smooth(*[(12 + side * dx, y + dy) for dx, dy in ((0.7, 5), (0.7, 5), (1.6, 1.4), (5.6, -1.6), (5.6, -1.6), (5, 2.6))], light=1 if side > 0 else 0.66)


def fishing(p):
    p.arc(14, 3.4, 2, 0, 360, width=1.4)
    p.line((14, 5.6), (14, 15), width=2)
    p.arc(9, 15, 5, 90, 262, width=2)
    p.area((3, 9), (6.6, 14.6), (2.8, 16.4)), p.area((3, 9), (3.4, 14.6), (2, 16), light=0.7)
    p.arc(18.8, 18.6, 1.5, 0, 360, width=0.9, light=0.7), p.arc(20.6, 13.4, 1, 0, 360, width=0.8, light=0.55)


def running(p):
    p.smooth((9.4, 3.4), (9.4, 3.4), (15.4, 2.6), (15.4, 2.6), (15.4, 10), (18.6, 13), (22.6, 15), (22.8, 18), (22.8, 18), (9, 18), (9, 18), (8.6, 12))
    p.area((8.8, 19), (23, 19), (22.4, 21.4), (8.8, 21.4), light=0.62)
    for y, x in ((5.4, 2.6), (10, 0.8), (14.6, 2.4), (19.6, 1)):
        p.line((x, y), (6.4, y), width=1.3, light=0.7)


def swimming(p):
    for i, light in enumerate((1, 0.8, 0.55)):
        y = 7 + i * 5.6
        p.line(*[(1.6 + x * 0.26, y + 1.7 * math.sin(x * 0.26 * math.pi / 5.2 + i * 1.1)) for x in range(81)], width=2.1, light=light)


def acrobatics(p):
    p.disc(12, 3.4, 2.4)
    for i, light in enumerate((1, 0.72, 0.45)):
        y = 9 + i * 4.6
        p.line((5.4, y + 4), (12, y - 1), (18.6, y + 4), width=2.3, light=light)
    p.line((3, 23), (8, 23), width=1.3, light=0.7), p.line((16, 23), (21, 23), width=1.3, light=0.7)


def stealth(p):
    p.smooth((0.8, 12), (0.8, 12), (6, 6.6), (12, 4.8), (18, 6.6), (23.2, 12), (23.2, 12), (18, 17.4), (12, 19.2), (6, 17.4))
    p.smooth((3.8, 12), (3.8, 12), (7.4, 8.4), (12, 7), (16.6, 8.4), (20.2, 12), (20.2, 12), (16.6, 15.6), (12, 17), (7.4, 15.6), light=0)
    p.disc(12, 12, 3.9), p.disc(13.2, 10.8, 1.3, light=0)
    p.line((3.6, 22), (20.4, 2), width=4.4, light=0), p.line((3.6, 22), (20.4, 2), width=1.8)


def building(p):
    def cube(x, y, r):
        w, h = r * 0.866, r / 2
        p.area((x, y - r), (x + w, y - h), (x, y), (x - w, y - h))
        p.area((x - w, y - h), (x, y), (x, y + r), (x - w, y + h), light=0.62)
        p.area((x + w, y - h), (x, y), (x, y + r), (x + w, y + h), light=0.34)
    cube(6.6, 16.6, 5.4), cube(17.4, 16.6, 5.4), cube(12, 7, 5.4)


ICONS = unarmed, blades, heavy, polearms, archery, blocking, mining, woodcutting, digging, farming, fishing, running, swimming, acrobatics, stealth, building


for drawing in ICONS:
    pen = Pen()
    # a little smaller, or what is turned would be cut
    drawing(pen)
    shape = pen.pixels(80)
    solid = np.zeros((96, 96))
    solid[8:88, 8:88] = shape
    save('icon/' + drawing.__name__, solid + 0.4 * blur(solid, 3.5) * (1 - solid))

# ---------------------------------------------------------------- hexagons, standing on a point
N = 192
y, x = (np.mgrid[0:N, 0:N] + 0.5) / N * 2 - 1
hexagon = np.maximum(np.abs(x) / 0.866, np.abs(x) * 0.5 / 0.866 + np.abs(y))  # 1 on a hexagon that fills the picture
soft = 2.5 / N


def inside(d, at):
    return np.clip((at - d) / soft + 0.5, 0, 1)


save('hex', inside(hexagon, 0.86))
save('hex_shine', inside(hexagon, 0.84) * np.clip(0.15 + 0.85 * (y + 0.8) / 1.6, 0, 1) ** 1.5)
rim = inside(hexagon, 0.88) - inside(hexagon, 0.815)
thin = inside(hexagon, 0.75) - inside(hexagon, 0.725)
edge = rim + 0.5 * thin * (np.abs(y) < 0.36)
save('hex_edge', edge + 0.7 * blur(edge, 6) * (1 - edge))

# ---------------------------------------------------------------- circles
N = 640
y, x = (np.mgrid[0:N, 0:N] + 0.5) / N * 2 - 1
r, angle = np.hypot(x, y), np.degrees(np.arctan2(x, -y)) % 360
soft = 2.5 / N


def circle(at, width, *arcs):
    """Parts are given in degrees; without any it is whole."""
    line = np.clip((width / 2 - np.abs(r - at)) / soft + 0.5, 0, 1)
    return line * np.any([(angle >= a) & (angle < b) for a, b in arcs], axis=0) if arcs else line


def every(step, long, offset=0):
    return [(a + offset, a + offset + long) for a in np.arange(0, 360, step)]


ring = np.maximum.reduce([
    circle(0.95, 0.006), circle(0.905, 0.035, *every(3, 0.7)) * 0.55, circle(0.89, 0.065, *every(30, 0.9)),
    circle(0.83, 0.022, (8, 82), (128, 202), (248, 322)), circle(0.83, 0.006) * 0.5, circle(0.975, 0.02, (20, 50), (140, 170), (260, 290))])
save('ring', ring + 0.55 * blur(ring, 5) * (1 - ring))
orbit = np.maximum.reduce([circle(0.93, 0.05, (0, 74), (120, 194), (240, 314)), circle(0.84, 0.018, *every(12, 6)) * 0.7, circle(0.76, 0.012) * 0.5])
save('orbit', np.asarray(Image.fromarray(((orbit + 0.6 * blur(orbit, 9) * (1 - orbit)).clip(0, 1) * 255).astype(np.uint8)).resize((256, 256), Image.LANCZOS)) / 255)
rays = np.clip(np.cos(np.radians(angle * 9)) * 0.5 + np.cos(np.radians(angle * 5 + 40)) * 0.5, 0, 1) ** 1.6 * np.clip(1 - r, 0, 1) ** 1.3
save('rays', rays[::2, ::2])
save('glow', (np.clip(1 - r, 0, 1) ** 2.2)[::5, ::5])

# ---------------------------------------------------------------- one light of a gauge, a streak of light, bands and panels
y, x = (np.mgrid[0:32, 0:32] + 0.5) / 16 - 1
bar = np.clip((0.56 - np.abs(x)) * 16 + 0.5, 0, 1) * np.clip((0.5 - np.abs(y)) * 16 + 0.5, 0, 1)
save('light', bar + 0.45 * blur(bar, 3) * (1 - bar))
y, x = (np.mgrid[0:32, 0:512] + 0.5) / np.array([16, 256])[:, None, None] - 1
save('beam', np.clip(1 - np.abs(x), 0, 1) ** 0.8 * (np.exp(-(y * 9) ** 2) + 0.45 * np.exp(-(y * 2.6) ** 2) * (1 - np.abs(x)) ** 1.5))
save('band', np.repeat(np.sin(np.clip((1 - np.abs(x[:4])) * 1.5, 0, 1) * np.pi / 2) ** 2, 2, axis=0))
W, H = 288, 56
y, x = np.mgrid[0:H, 0:W] + 0.5
end = W - 10 - y * 0.6
card = np.clip(end - x, 0, 1)
save('card', card * np.clip(1.15 - (x / W) ** 2 * 0.75, 0, 1))
save('card_edge', card * np.maximum.reduce([(y > H - 3) * 1.0, (y < 2) * 0.4, (np.abs(end - x - 2) < 1.5) * 0.8]) * np.clip(0.15 + x / W, 0, 1))
W, H, CUT = 384, 468, 36
y, x = np.mgrid[0:H, 0:W] + 0.5
d = np.minimum.reduce([x, y, W - x, H - y, (x + W * 0 + y - CUT) * 0.707, ((W - x) + (H - y) - CUT) * 0.707])
save('panel', np.clip(d - 4, 0, 1) * (0.86 + 0.14 * (y.astype(int) % 6 < 3)))
corner = (np.minimum(x, W - x) < 70) & (np.minimum(y, H - y) < 70)
line = np.clip(1.5 - np.abs(d - 5), 0, 1) * 0.55 + np.clip(2.6 - np.abs(d - 5), 0, 1) * corner
save('panel_edge', np.clip(line + 0.6 * blur(line, 5) * (1 - np.clip(line, 0, 1)), 0, 1))
y, x = (np.mgrid[0:180, 0:320] + 0.5) / np.array([90, 160])[:, None, None] - 1
save('edges', np.clip(np.maximum(np.abs(x) * 1.05, np.abs(y)) - 0.5, 0, 1) ** 2 * 2.4)

# ---------------------------------------------------------------- what is behind everything: a honeycomb that fades away
W, H, SIZE = 960, 540, 26.0
y, x = np.mgrid[0:H, 0:W].astype(float)
best = np.full((H, W), 9.0)
wide, high = SIZE * 1.732, SIZE * 3
for ox, oy in ((0, 0), (wide / 2, high / 2)):
    dx, dy = (x - ox + wide / 2) % wide - wide / 2, (y - oy + high / 2) % high - high / 2
    best = np.minimum(best, np.maximum(np.abs(dx) / 0.866, np.abs(dx) * 0.5 / 0.866 + np.abs(dy)) / SIZE)
cells = np.clip((best - 0.93) * 26, 0, 1)
noise = np.random.default_rng(3).random((H // 27 + 1, W // 48 + 1))
noise = np.asarray(Image.fromarray((noise * 255).astype(np.uint8)).resize((W, H), Image.BICUBIC), float) / 255
save('honeycomb', cells * np.clip(noise * 1.5 - 0.35, 0, 1))
