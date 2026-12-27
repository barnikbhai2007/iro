"""Textures for the spell effects renderer, in the same pixel style as everything else.

Most are white with the picture in the alpha channel, so one texture serves every spell and the game tints it.
Bare light (glow, haze, shafts, the dark screen edge) is smooth. Whatever has a shape is made of pixels, with only
a few steps of brightness.
"""
import math

import numpy as np

from .color import EMBER, Ramp
from .noise import TAU, fbm, grid, perlin, polar, ridged, smoothstep, worley
from .sprites import picture, sprite

GREYS = Ramp('#303030', '#6A6A6A', '#969696', '#C4C4C4', '#FFFFFF', '#FFFFFF')


def light(alpha, steps=None):
    """A white picture whose alpha is the given 0 to 1 array, smooth or in a few steps."""
    alpha = np.clip(alpha, 0, 1)
    if steps:
        alpha = np.round(alpha * steps) / steps
    return picture(np.dstack([np.ones(alpha.shape + (3,)), alpha]))


def middle(width, height=None):
    """Pixel positions counted from the middle of the picture, x to the right and y down."""
    height = height or width
    y, x = np.mgrid[0:height, 0:width] + 0.5
    return x - width / 2, y - height / 2


# ---------------------------------------------------------------- light

def falloff(r, tightness):
    """Bright pinpoint with a long faint skirt that reaches exactly zero at r = 1, like real light."""
    edge = 1.0 / (1.0 + (1.0 / tightness) ** 2)
    return np.clip((1.0 / (1.0 + (r / tightness) ** 2) - edge) / (1.0 - edge), 0, 1)


def glow():
    r, _, _, _ = polar(128)
    return light(falloff(r, 0.2) * smoothstep(1.0, 0.55, r) ** 0.6)


def soft():
    """Wide even haze, for lighting up fog and the area around a flame."""
    r, _, _, _ = polar(128)
    return light(np.clip(1 - r, 0, 1) ** 2.2)


def shaft():
    """A beam of light seen from the side, for columns. Fades upward."""
    u, v = grid(32, 128)
    s = np.abs(u * 2 - 1)
    return light(np.exp(-(s / 0.38) ** 2) * smoothstep(1.0, 0.7, s) * smoothstep(0.0, 0.55, v) * smoothstep(1.0, 0.93, v))


def vignette():
    u, v = grid(256, 144)
    edge = np.clip((np.abs(u * 2 - 1) ** 3.2 + np.abs(v * 2 - 1) ** 3.2) ** (1 / 3.2), 0, 1.3)
    return light(smoothstep(0.42, 1.16, edge) ** 1.5)


def flare(size=64):
    """A star of light: four long rays, four short ones and a solid middle. The rays thin out and dim towards their ends."""
    x, y = middle(size)
    r = np.hypot(x, y)
    out = np.select([r < 5, r < 7.6, r < 10.5], [1.0, 0.6, 0.25], 0.0)
    slant_x, slant_y = (x + y) * math.sqrt(0.5), (x - y) * math.sqrt(0.5)
    for along, across, reach, wide in ((x, y, 32, 3.6), (y, x, 32, 3.6), (slant_x, slant_y, 18, 2.8), (slant_y, slant_x, 18, 2.8)):
        out_there = np.abs(along) / reach
        thin = np.maximum(wide * (1 - out_there), 0.75) * (out_there < 1)
        dim = np.select([out_there < 0.42, out_there < 0.62, out_there < 0.82], [1.0, 0.75, 0.5], 0.25)
        out = np.maximum(out, dim * np.select([np.abs(across) < thin * 0.6, np.abs(across) < thin], [1.0, 0.5], 0.0))
    return light(out)


def spark():
    """A comet: hot head at the right, tapering tail to the left. Stretched along its velocity."""
    art = ('........1111122.', '1111222333444444', '........1111122.')
    return light(np.array([[0.0 if mark == '.' else int(mark) / 4 for mark in row] for row in art]))


# ---------------------------------------------------------------- energy, seamless along v

def beam():
    """A bolt: a solid core that wanders by a pixel now and then, in a ragged coat."""
    x, _ = middle(16, 64)
    u, v = grid(16, 64)
    line = np.zeros_like(v)
    d = np.abs(x - np.round(1.5 * perlin(line, v, 1, 5, 3)))
    coat = 3.6 + 2.2 * perlin(u * 0.25, v, 1, 9, 12)
    loose = (perlin(u, v, 4, 16, 8) > 0.34) & (d < 7)
    return light(np.select([d < 1.6, d < 2.6, d < coat, loose], [1.0, 0.75, 0.4, 0.4], 0.0))


def strand():
    """A thin thread of light."""
    x, _ = middle(8, 32)
    u, v = grid(8, 32)
    swell = perlin(np.zeros_like(v), v, 1, 4, 6)
    return light(np.select([np.abs(x) < 1, np.abs(x) < 2, np.abs(x) < 2.6 + swell], [1.0, 0.6, 0.25], 0.0))


def wisp():
    """Torn ribbon of mist, for trails and wind."""
    u, v = grid(16, 64)
    side = np.abs(u * 2 - 1)
    fibres = 0.5 + 0.9 * perlin(u, v, 3, 3, 44) + 0.5 * perlin(u, v, 6, 8, 45)
    return light(np.clip(fibres, 0, 1) * smoothstep(1.0, 0.2, side), 4)


def caustics():
    """The net of light on the bottom of shallow water."""
    u, v = grid(32, 32)
    near, far, _ = worley(u, v, 4, 62)
    return light(np.select([far - near < 0.10, far - near < 0.22], [1.0, 0.45], 0.08))


def facets():
    """Cut sea-glass: flat panes of differing brightness with bright joints."""
    u, v = grid(48, 48)
    near, far, owner = worley(u, v, 5, 71)
    shade = np.random.default_rng(72).choice((0.12, 0.2, 0.3), 25)[owner]
    return light(np.where(far - near < 0.07, 0.9, np.where(far - near < 0.16, shade + 0.15, shade)))


def curtain():
    """Rays standing on a line and fading upward. Tiles sideways, so it can be bent into a ring."""
    rng = np.random.default_rng(160)
    tall = np.repeat(rng.choice((3, 5, 7, 9, 12, 15), 32), 2)
    y = 15 - np.mgrid[0:16, 0:64][0]
    share = y / tall
    return light(np.select([y == 0, share < 0.3, share < 0.65, share < 1], [1.0, 0.7, 0.4, 0.18], 0.0))


# ---------------------------------------------------------------- shapes on a plane

def ring(size=128):
    """Shock front: a solid line with broken streaks dragged along behind it."""
    x, y = middle(size)
    r, turn = np.hypot(x, y), np.arctan2(y, x) / TAU + 0.5
    front = 0.9 * size / 2
    streak = np.random.default_rng(80).choice((3, 6, 9, 14, 20), 72)[np.floor(turn * 72).astype(int) % 72]
    behind = front - r
    return light(np.select([(behind > -1) & (behind < 1.2), (behind > 0) & (behind < 3), (behind > 0) & (behind < streak * 0.6), (behind > 0) & (behind < streak)],
                           [1.0, 0.6, 0.35, 0.18], 0.0))


def crescent():
    """A blade of light, sharp on the outside and feathered on the inside."""
    _, _, x, y = polar(64)
    outer, inner = np.hypot(x + 0.35, y) - 1.15, np.hypot(x + 0.95, y * 0.93) - 1.42
    depth = np.clip(-outer / 0.33, 0, 1)
    return light((outer < 0) * (inner > 0) * np.select([depth < 0.16, depth < 0.4, depth < 0.7], [1.0, 0.65, 0.35], 0.15) * (np.abs(y) < 0.95))


def scorch(size=48):
    """Burnt ground: dark in the middle and loose specks towards the rim."""
    u, v = grid(size, size)
    r, _, _, _ = polar(size)
    ragged = r + 0.28 * perlin(u, v, 6, 6, 95) + 0.16 * perlin(u, v, 16, 16, 96)
    tone = 0.09 + 0.05 * (perlin(u, v, 12, 12, 97) > 0.2)
    alpha = np.select([ragged < 0.45, ragged < 0.68, ragged < 0.82], [0.9, 0.65, 0.35], 0.0)
    return picture(np.dstack([tone * 1.1, tone * 0.95, tone, alpha * (r < 1)]))


def cracks(size=48):
    """Glowing veins left in scorched ground."""
    u, v = grid(size, size)
    r, _, _, _ = polar(size)
    near, far, _ = worley(u, v, 6, 100)
    reach = r + 0.2 * perlin(u, v, 5, 5, 101)
    return light(np.select([(far - near < 0.13) & (reach < 0.5), (far - near < 0.13) & (reach < 0.78)], [1.0, 0.5], 0.0))


def frost(size=64):
    """Six-armed ice ferns, over a thin even sheet of white."""
    out = np.full((size, size), 0.18)
    rng = np.random.default_rng(110)

    def stroke(x, y, angle, length, level):
        for step in np.arange(0, length, 0.5):
            px, py = int(x + math.cos(angle) * step) % size, int(y + math.sin(angle) * step) % size
            out[py, px] = max(out[py, px], level)

    for n in range(6):
        x, y = (n % 3 + 0.2 + 0.6 * rng.random()) * size / 3, (n // 3 + 0.2 + 0.6 * rng.random()) * size / 2
        turn, reach = rng.random() * TAU / 6, rng.uniform(9, 15)
        for arm in range(6):
            angle = turn + arm * TAU / 6
            stroke(x, y, angle, reach, 0.95)
            for share in (0.4, 0.7):
                for side in (-1, 1):
                    stroke(x + math.cos(angle) * reach * share, y + math.sin(angle) * reach * share, angle + side * TAU / 6, reach * 0.3, 0.6)
    return light(out)


def hoarfrost(size=64):
    """A round patch of frost on the ground: ferns that grow out from the middle over a thin white sheet."""
    u, v = grid(size, size)
    r, _, _, _ = polar(size)
    ragged = r + 0.24 * perlin(u, v, 7, 7, 115)
    out = np.select([ragged < 0.5, ragged < 0.8], [0.45, 0.25], 0.0)
    rng = np.random.default_rng(116)

    def stroke(x, y, angle, length, level):
        for step in np.arange(0, length, 0.5):
            px, py = int(x + math.cos(angle) * step), int(y + math.sin(angle) * step)
            if 0 <= px < size and 0 <= py < size:
                out[py, px] = max(out[py, px], level)

    for arm in range(8):
        angle, reach = (arm + 0.3 * rng.uniform(-1, 1)) * TAU / 8, size * rng.uniform(0.36, 0.48)
        stroke(size / 2, size / 2, angle, reach, 1.0)
        for share in (0.35, 0.55, 0.75):
            for side in (-1, 1):
                stroke(size / 2 + math.cos(angle) * reach * share, size / 2 + math.sin(angle) * reach * share, angle + side * TAU / 7,
                       reach * 0.42 * (1.15 - share), 0.8)
    return light(out * (r < 0.98))


# ---------------------------------------------------------------- animation sheets, 4 x 4 frames

def film(paint):
    frames = [paint(n / 16) for n in range(16)]
    return picture(np.concatenate([np.concatenate(frames[row * 4:row * 4 + 4], 1) for row in range(4)], 0))


def puff(size, spread, seed):
    """A cloud built from balls. Returns how far every pixel lies in front of its middle plane, and how bright it is."""
    x, y = middle(size)
    rng = np.random.default_rng(seed)
    front, lit = np.full((size, size), -1.0), np.zeros((size, size))
    for n in range(8):
        angle = n * TAU / 7 + rng.random()
        away = 0 if n == 7 else spread * size * 0.22 * (0.8 + 0.4 * rng.random())
        reach = size * (0.15 + 0.05 * rng.random()) * (0.6 + 0.55 * spread) * (1.35 if n == 7 else 1)
        px, py = math.cos(angle) * away, math.sin(angle) * away
        depth = reach ** 2 - (x - px) ** 2 - (y - py) ** 2
        height = np.sqrt(np.clip(depth, 0, None))
        closer = (depth > 0) & (height > front)
        front = np.where(closer, height, front)
        lit = np.where(closer, (height * 0.55 - (x - px) * 0.45 - (y - py) * 0.7) / reach, lit)
    return front, lit


def holes(size, seed):
    """Noise from 0 to 1. Pixels vanish one after another as a cloud thins, instead of the whole cloud fading."""
    u, v = grid(size, size)
    value = perlin(u, v, 5, 5, seed) + 0.6 * perlin(u, v, 11, 11, seed + 1)
    return np.argsort(np.argsort(value, None)).reshape(size, size) / size ** 2


def smoke(size=32):
    order = holes(size, 120)

    def paint(t):
        front, lit = puff(size, 0.45 + 0.75 * t ** 0.6, 121)
        tone = np.select([lit > 0.75, lit > 0.3, lit > -0.15], [1.0, 0.86, 0.7], 0.55)
        there = (front > 0) & (order > np.clip((t - 0.35) / 0.65, 0, 1) ** 1.4)
        return np.dstack([tone, tone, tone, there * np.round((0.95 - 0.55 * t) * 5) / 5])

    return film(paint)


def fireball(size=32):
    order = holes(size, 130)
    fire = Ramp('#3A1A16', '#8A2408', *EMBER.stops[2:])

    def paint(t):
        front, lit = puff(size, 0.3 + 0.9 * (1 - (1 - t) ** 2.5), 131)
        heat = 5.4 - 5.6 * t + 1.3 * lit - 1.2 * order * t
        there = (front > 0) & (order > np.clip((t - 0.45) / 0.55, 0, 1) ** 1.3)
        return np.dstack([fire.stops[np.clip(np.round(heat), 0, 5).astype(int)], there * 1.0])

    return film(paint)


def flame(size=32):
    """A licking tongue of fire that loops."""
    x, _ = middle(size)
    up = 1 - (np.mgrid[0:size, 0:size][0] + 0.5) / size
    u, v = grid(size, size)

    def paint(t):
        sway = np.sin(TAU * (t - up)) * 3.2 * up
        lick = perlin(u, (v - 0.0 + t) % 1.0, 4, 4, 140)
        half = 11 * np.sqrt(np.clip(up * 5, 0, 1)) * np.clip(1 - up, 0, 1) ** 0.8
        depth = half + 4.0 * lick * np.clip(up * 2, 0, 1) - np.abs(x - sway)
        heat = np.clip(np.round(1.4 + depth * 0.42 - 0.8 * up), 1, 5).astype(int)
        return np.dstack([EMBER.stops[heat], (depth > 0) * 1.0])

    return film(paint)


# Things that scatter out of a spell, in the order of the Shape enum.
SHAPES = {
    'sparkle': '...2.... ...3.... ...4.... 2344432. ...4.... ...3.... ...2.... ........',
    'star': '...44... ...43... 44444333 .444333. ..4433.. .444333. .44..33. 43....32',
    'petal': '........ ..44.... .4443... .44433.. ..44333. ...3332. ....22.. ........',
    'leaf': '......4. ...4443. ..44343. .443433. .434333. .34333.. .2333... 2.......',
    'snowflake': '...43... .4.43.3. ..4433.. 44444333 44443333 ..4433.. .4.43.3. ...43...',
    'feather': '.....44. ....444. ...4434. ..44343. ..43433. ..3433.. ..433... .3......',
    'heart': '........ .44..33. 44443333 44443333 .444333. ..4433.. ...43... ........',
    'bubble': '..3333.. .3....3. 3.44...2 3.4....2 3......2 3......2 .3....2. ..2222..',
    'droplet': '...4.... ...4.... ..443... ..443... .44433.. .44333.. .43333.. ..332...',
    'curl': '..44.... ...44... ....44.. ...33... ..33.... ...44... ....44.. ...33...',
    'chip': '........ .44444.. .444433. .444333. .443333. ..33333. ........ ........',
    'shard': '....4... ...443.. ...443.. ..4433.. ..4333.. ..4332.. ...32... ...2....',
    'zed': '........ .444444. ....443. ...443.. ..443... .443.... .444333. ........',
    'moon': '..444... .443.... 443..... 443..... 443..... .4433..3 ..44333. ...333..',
    'link': '..4443.. .44..33. .4....3. .4....3. .4....3. .4....3. .43..33. ..3333..',
    'dot': '........ ..4444.. .444443. .444433. .444333. .443333. ..3333.. ........',
}


def shapes():
    """The small shapes on one sheet, 8 to a row."""
    tiles = [np.asarray(sprite('\n'.join(art.split()), GREYS, size=8), float) / 255 for art in SHAPES.values()]
    return picture(np.concatenate([np.concatenate(tiles[row * 8:row * 8 + 8], 1) for row in range(2)], 0))


# ---------------------------------------------------------------- rune circles

GLYPHS = [glyph.split() for glyph in (
    '..#.. .#.#. #...# .#.#. ..#..', '#...# .#.#. ..#.. ..#.. ..#..', '#.#.# #.#.# .###. ..#.. ..#..', '..#.. .###. #.#.# ..#.. ..#..',
    '###.. ..#.. ..#.. ..#.. ..###', '#...# ##..# #.#.# #..## #...#', '..#.. .###. ..#.. #.#.# .###.', '.###. #...# ..... #...# .###.',
    '#..#. #.#.. ##... #.#.. #..#.', '..### .#... ###.. .#... ..###', '#.#.. #.#.. ##### ..#.# ..#.#', '..#.. ..#.. #.#.# .###. ..#..')]


class Circle:
    """Draws crisp lines around the middle of a square."""

    def __init__(self, size):
        self.x, self.y = middle(size)
        self.r, self.angle = np.hypot(self.x, self.y), np.arctan2(self.y, self.x)
        self.alpha = np.zeros((size, size))
        self.half = size // 2

    def paint(self, where, level=1.0):
        self.alpha[where] = level

    def ring(self, radius, wide=1.0, level=1.0):
        self.paint(np.abs(self.r - radius) < wide / 2, level)

    def line(self, a, b, wide=1.0, level=1.0):
        (ax, ay), (bx, by) = a, b
        dx, dy = bx - ax, by - ay
        t = np.clip(((self.x - ax) * dx + (self.y - ay) * dy) / (dx * dx + dy * dy), 0, 1)
        self.paint(np.hypot(self.x - ax - t * dx, self.y - ay - t * dy) < wide / 2, level)

    def shape(self, *points, level=1.0):
        """A filled polygon without dents."""
        sides = [(bx - ax) * (self.y - ay) - (by - ay) * (self.x - ax) for (ax, ay), (bx, by) in zip(points, points[1:] + points[:1])]
        self.paint(np.all([s >= 0 for s in sides], 0) | np.all([s <= 0 for s in sides], 0), level)

    def disc(self, x, y, radius, level=1.0):
        self.paint(np.hypot(self.x - x, self.y - y) < radius, level)

    def stamp(self, rows, x, y):
        """Lays a small drawing in # marks with its middle at x, y."""
        left, top = round(self.half + x - len(rows[0]) / 2), round(self.half + y - len(rows) / 2)
        for v, row in enumerate(rows):
            for u, mark in enumerate(row):
                if mark != '.':
                    self.alpha[top + v, left + u] = 0.55 if mark == '+' else 1.0

    def picture(self):
        return light(self.alpha)


def spot(angle, radius):
    return math.cos(angle) * radius, math.sin(angle) * radius


def circle_outer():
    """The band every circle shares: two hoops with a row of signs between them."""
    c = Circle(96)
    c.ring(46.6, 1.6)
    c.ring(37.4, 1.3)
    for n, glyph in enumerate(GLYPHS):
        c.stamp(glyph, *spot(n * TAU / 12, 42))
    for n in range(12):
        c.disc(*spot((n + 0.5) * TAU / 12, 42), 1.2, 0.7)
    return c.picture()


def circle_compass():
    """The usual one: a compass rose with a lit and a shaded half in each point."""
    c = Circle(72)
    c.ring(34.6, 1.4)
    c.ring(20, 1.0, 0.6)
    for start, reach, waist in ((TAU / 8, 19, 5), (0, 33, 6.5)):
        for n in range(4):
            angle = start + n * TAU / 4
            for side, level in ((-1, 1.0), (1, 0.45)):
                c.shape((0, 0), spot(angle, reach), spot(angle + side * TAU / 8, waist), level=level)
    return c.picture()


LANTERN = ('....#####.... ....#...#.... ....#...#.... ...#######... ..#########.. .###########. ..##.....##.. ..#...#...#.. ..#..###..#.. '
           '..#..###..#.. ..#..###..#.. ..#...#...#.. ..##.....##.. .###########. ..#########..').split()
KEYHOLE = '..###.. .#####. .#####. .#####. ..###.. ..###.. ..###.. .#####. .#####.'.split()
WAVE = ('.......#####....... .....########...... ....####...###..... ...####......##.... ..####....##.##.... ..####....##.##.... '
        '..####.....###..... .#####............. .######.......###.. ########....######. ################### ................... '
        '.###...###...###... ##.##.##.##.##.##.# #...###...###...###').split()


def circle_ward():
    """Shields and shelters: two crossed squares around a lantern."""
    c = Circle(72)
    c.ring(34.6, 1.4)
    for start in (0, TAU / 8):
        corners = [spot(start + n * TAU / 4, 33.5) for n in range(4)]
        for a, b in zip(corners, corners[1:] + corners[:1]):
            c.line(a, b, 1.5)
    c.paint(c.r < 15.5, 0)
    c.ring(15.4, 1.4)
    c.stamp(LANTERN, 0, 0)
    return c.picture()


def circle_harbor():
    """The floor of a Safe Harbor, as fine as the blocks it lies on: a big ward with a band of signs around it."""
    c = Circle(192)
    c.ring(94.6, 2.4)
    c.ring(82.4, 1.6)
    for n in range(24):
        c.stamp(GLYPHS[n % 12], *spot(n * TAU / 24, 88.4))
        c.disc(*spot((n + 0.5) * TAU / 24, 88.4), 1.3, 0.7)
    for start in (0, TAU / 8):
        corners = [spot(start + n * TAU / 4, 81) for n in range(4)]
        for a, b in zip(corners, corners[1:] + corners[:1]):
            c.line(a, b, 1.8)
    for n in range(8):
        c.disc(*spot((n + 0.5) * TAU / 8, 62), 3.2)
        c.disc(*spot((n + 0.5) * TAU / 8, 62), 1.6, 0.0)
    c.ring(44, 1.2, 0.6)
    c.paint(c.r < 24, 0)
    c.ring(24, 2.2)
    c.stamp([''.join(mark * 2 for mark in row) for row in LANTERN for _ in range(2)], 0, 0)
    return c.picture()


def circle_lock():
    """Latchlift: the wards and tumblers of a great lock."""
    c = Circle(72)
    c.ring(34.6, 1.4)
    for n in range(16):
        angle = n * TAU / 16
        c.line(spot(angle, 34), spot(angle, 31 if n % 2 else 28.5), 2.2, 0.8)
    for radius, gaps in ((24, 4), (18.5, 3), (13, 2)):
        share = (c.angle / TAU * gaps + radius * 0.13) % 1
        c.paint((np.abs(c.r - radius) < 1.5) & (share < 0.78))
    c.stamp(KEYHOLE, 0, 0)
    return c.picture()


def circle_tide():
    """Healing and movement: the moon from new to full and back, around a wave."""
    c = Circle(72)
    for n in range(8):
        x, y = spot(n * TAU / 8 - TAU / 4, 27.5)
        c.disc(x, y, 4.6)
        if n:
            # The shadow slides across the moon from one side to the other.
            c.disc(x + (n - 4) * 2.1, y, 3.4 if n == 4 else 3.9, 0.0)
    c.ring(34.6, 1.4)
    c.ring(20.4, 1.4)
    c.stamp(WAVE, 0, 0)
    return c.picture()


def circle_strike():
    """Attacks: barbs that point outward and a wheel of four blades."""
    c = Circle(72)
    c.ring(34.6, 1.4)
    c.ring(21, 1.2)
    for n in range(8):
        angle = n * TAU / 8
        c.shape(spot(angle, 33), spot(angle - 0.16, 24.5), spot(angle + 0.16, 24.5))
    for n in range(4):
        angle = n * TAU / 4
        c.shape((0, 0), spot(angle, 19), spot(angle + 0.75, 8))
        c.shape((0, 0), spot(angle, 19), spot(angle - 0.12, 7), level=0.5)
    c.disc(0, 0, 2.2, 0.0)
    return c.picture()


def plain():
    """Nothing but white. Flat faces of low-poly shapes get their colour from the code."""
    return light(np.ones((4, 4)))


def runes():
    """A strip of runes between two rules, for bands that go round something. Twelve runes long."""
    rows = np.zeros((11, 12 * 8))
    rows[[0, 10]] = 1
    for n, glyph in enumerate(GLYPHS):
        for y, row in enumerate(glyph):
            for x, mark in enumerate(row):
                rows[y + 3, n * 8 + x + 1] = mark == '#'
    return light(np.pad(rows, ((2, 3), (0, 0))))


# These repeat, so they may run over the edge of their picture. Everything else keeps inside.
SEAMLESS = {'beam', 'strand', 'wisp', 'caustics', 'facets', 'frost', 'curtain', 'plain', 'runes'}
# The smooth ones. FxTexture has the same list.
SMOOTH = {'glow', 'soft', 'shaft', 'vignette'}

TEXTURES = {
    'glow': glow, 'soft': soft, 'flare': flare, 'spark': spark, 'shaft': shaft, 'curtain': curtain,
    'beam': beam, 'strand': strand, 'wisp': wisp, 'caustics': caustics, 'facets': facets,
    'ring': ring, 'crescent': crescent, 'scorch': scorch, 'cracks': cracks, 'frost': frost, 'hoarfrost': hoarfrost,
    'smoke': smoke, 'fireball': fireball, 'flame': flame, 'shapes': shapes, 'vignette': vignette,
    'circle_outer': circle_outer, 'circle_compass': circle_compass, 'circle_ward': circle_ward,
    'circle_harbor': circle_harbor, 'circle_lock': circle_lock, 'circle_tide': circle_tide, 'circle_strike': circle_strike,
    'plain': plain, 'runes': runes,
}


def write(out):
    for name, paint in TEXTURES.items():
        out.image(f'textures/fx/{name}', paint, {'texture': {'blur': name in SMOOTH, 'clamp': name not in SEAMLESS}})
