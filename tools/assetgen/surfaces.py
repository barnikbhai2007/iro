"""16x16 textures for walls, roofs and floors, and the moving pictures: flames, water and tideglass."""
import numpy as np
from PIL import Image

from .color import BRASS, EMBER, HARBOR, LIMEWASH, OAK, SALTWORN, SEAGLASS, VERDIGRIS, Ramp
from .noise import TAU, grid, perlin
from .sprites import picture, sprite

SIZE = 16
MOSS = Ramp('#2C4A16', '#3F6A1E', '#558A2A', '#6FA83A', '#8FC552', '#B4DE78')
MOWN = Ramp('#2E7A24', '#3C912C', '#4CA636', '#5EB943', '#78CC55', '#9BE074')
MOWN_LIGHT = Ramp('#4F9C2E', '#64B23A', '#7AC648', '#90D757', '#AAE571', '#C8F297')
NIGHT_WATER = Ramp('#13245E', '#1A3F8F', '#2268C4', '#2FA0DE', '#6ADCEB', '#D2FFF4')


def shade(ramp, tones, alpha=None):
    """Colours in quarter tones: 3 is the plain colour of the ramp, 5 its glint and 0 its dark line."""
    color = ramp.at(np.round(np.clip(tones, 0, 5) * 4) / 20)
    return picture(np.dstack([color, np.ones(tones.shape) if alpha is None else alpha]))


def flecks(seed, amount=0.35, share=0.4, shape=(SIZE, SIZE)):
    """Small differences between single texels, so that large walls do not look like plastic."""
    rng = np.random.default_rng(seed)
    return np.where(rng.random(shape) < share, rng.choice((-1.0, 1.0), shape), 0.0) * amount


def bricks(wide, high, shift, seed, tone=3.0, joint=1.1, spread=0.25):
    """Courses of bricks. Each has a lit top, a shaded foot and joints to the right and below."""
    rng = np.random.default_rng(seed)
    tones = np.zeros((SIZE, SIZE))
    moods = rng.choice((-1.0, 0.0, 1.0), (SIZE // high, SIZE // wide)) * spread
    for y in range(SIZE):
        row, v = divmod(y, high)
        for x in range(SIZE):
            column, u = divmod((x + row * shift) % SIZE, wide)
            if v == high - 1 or u == wide - 1:
                tones[y, x] = joint
            else:
                tones[y, x] = tone + moods[row, column] + 0.75 * (v == 0) - 0.75 * (v == high - 2) + 0.25 * (u == 0) - 0.25 * (u == wide - 2)
    return tones


def limewash_bricks(version):
    return bricks(16, 8, 8, 100 + version) + flecks(110 + version, 0.25)


def saltworn_bricks(version):
    return bricks(8, 4, 4, 120 + version, spread=0.4) + flecks(130 + version, 0.25, 0.25)


def grown_over(tones, ramp, seed, amount=0.3):
    """Moss creeping over a wall from its joints."""
    u, v = grid(SIZE, SIZE)
    growth = perlin(u, v, 4, 4, seed) + 0.5 * perlin(u, v, 8, 8, seed + 1) + 0.35 * (tones < 1.6)
    moss = growth > 0.55 - amount
    wall = np.asarray(shade(ramp, tones), float) / 255
    green = np.asarray(shade(MOSS, 2.6 + 2.2 * growth + flecks(seed + 2, 0.5)), float) / 255
    return picture(np.where(moss[..., None], green, wall))


def cracked_limewash_bricks(version):
    tones = limewash_bricks(version)
    rng = np.random.default_rng(140 + version)
    for x, y, steps in ((4 + 5 * version, 0, 9), (12 - 6 * version, 8, 7)):
        for _ in range(steps):
            tones[y % 16, x % 16] = 0.8
            if rng.random() < 0.35:
                tones[y % 16, (x + 1) % 16] = min(tones[y % 16, (x + 1) % 16] + 0.6, 4.2)
            x += rng.choice((-1, 0, 1))
            y += 1 if rng.random() < 0.8 else 0
    return tones


def limewash(version):
    """Plaster. Most of it is plain; every other version has a few worn spots."""
    u, v = grid(SIZE, SIZE)
    tones = 3.25 + 0.25 * np.sign(perlin(u, v, 3, 3, 150)) + flecks(151 + version, 0.25, 0.2)
    if version:
        worn = perlin(u, v, 3, 3, 160 + version) > 0.42
        tones = np.where(worn, 2.25, tones)
        tones = np.where(worn & ~np.roll(worn, 1, 0), 1.75, tones)
    return tones


CARVED = '''
    4444444444444442
    4333333333333331
    4311111111111131
    4312222222222431
    4312222332222431
    4312222342222431
    4312223443222431
    4312334444332431
    4312344443332431
    4312223432222431
    4312222332222431
    4312222332222431
    4312222222222431
    4314444444444431
    4333333333333331
    2111111111111111'''


def pillar_side():
    """Shallow flutes from top to bottom."""
    return np.tile(np.array([1.5, 3.25, 4, 3.25, 2.25, 3.25, 4, 3.25, 2.25, 3.25, 4, 3.25, 2.25, 3.25, 3.5, 1.5]), (SIZE, 1)) + flecks(170, 0.25, 0.25)


def pillar_top():
    edge = np.minimum.reduce(np.meshgrid(*[np.minimum(np.arange(16), 15 - np.arange(16))] * 2))
    return np.choose(np.minimum(edge, 7), [2.0, 3.75, 3.25, 2.0, 3.5, 3.25, 3.25, 3.25]) + flecks(171, 0.25, 0.25)


SCALE = '''
    33333333
    34333332
    34333332
    34333332
    34433322
    14443221
    .144321.
    ..1111..'''


def verdigris_tiles(version):
    """Round copper scales, each row lying over the one below it."""
    rng = np.random.default_rng(180 + version)
    scale = [row.strip() for row in SCALE.strip().splitlines()]
    tones = np.full((SIZE, SIZE), 1.5)
    for row in (3, 2, 1, 0, -1):
        for column in range(2):
            mood = rng.choice((-0.5, 0.0, 0.25)) if 0 <= row < 2 else 0
            for v, line in enumerate(scale):
                for u, letter in enumerate(line):
                    if letter != '.':
                        y, x = row * 8 + v - 2, (column * 8 + u + (row % 2) * 4) % 16
                        if 0 <= y < 16:
                            tones[y, x] = int(letter) + (mood if letter != '1' else 0) - 0.75 * (v < 2)
    return tones


def harbor_tiles(version):
    """Square slates."""
    return bricks(8, 8, 0, 190 + version, tone=2.75, joint=1.0, spread=0.4) + flecks(195 + version, 0.25, 0.3)


def deck_planks(version):
    """Four boards with their ends and nails in different places."""
    rng = np.random.default_rng(200 + version)
    tones = np.zeros((SIZE, SIZE))
    for board in range(4):
        mood, end = rng.choice((-0.25, 0.0, 0.25)), int(rng.integers(0, 16))
        streak = np.repeat(rng.choice((-0.25, 0.0, 0.0, 0.25), 8), 2)
        for v in range(4):
            tones[board * 4 + v] = 3.0 + mood + np.roll(streak, v * 5) + (0.5, 0.0, -0.25, -1.75)[v]
        if board % 2 == version % 2:
            tones[board * 4:board * 4 + 3, end] = 1.25
            tones[board * 4 + 1, (end + 2) % 16] = tones[board * 4 + 1, (end - 2) % 16] = 1.5
    return tones


def turf(version):
    """Grass cut short: blades that all lie the same way, a texel wide."""
    rng = np.random.default_rng(170 + version)
    tones = 2.6 + 0.5 * np.repeat(rng.choice((-1.0, 0.0, 1.0), (8, SIZE)), 2, axis=0)
    return tones + flecks(180 + version, 0.5, 0.3)


def brass_plating():
    x, y = np.meshgrid(np.arange(16), np.arange(16))
    tones = 3.0 + 1.0 * np.isin((x + y) % 16, (6, 7, 10))
    tones[(x == 0) | (y == 0)] = 4.0
    tones[(x == 15) | (y == 15)] = 1.25
    tones[(x == 1) & (y > 0) & (y < 15) | (y == 1) & (x > 0) & (x < 15)] = 3.0
    for u, v in ((2, 2), (12, 2), (2, 12), (12, 12)):
        tones[v:v + 2, u:u + 2] = 4.75, 3.0
        tones[v + 2, u:u + 2] = 1.75
    return tones


def leaded_seaglass():
    """Diamond panes of sea-glass between thin brass bars."""
    x, y = np.meshgrid(np.arange(16), np.arange(16))
    bar = ((x + y) % 8 == 7) | ((x - y) % 8 == 0)
    glass = 3.0 + 1.0 * (((x + y) // 8 + (x - y) // 8) % 2) + 1.0 * ((x + y) % 8 == 1)
    pane = np.asarray(shade(SEAGLASS, glass, np.full((16, 16), 0.45)), float) / 255
    lead = np.asarray(shade(BRASS, np.where((x + y) % 8 == 7, 3.0, 2.0)), float) / 255
    return picture(np.where(bar[..., None], lead, pane))


FROST = Ramp('#3C86C8', '#6DB2E8', '#97D0F8', '#BCE4FF', '#E2F5FF', '#FFFFFF')
# Each picture shows one crack more than the last.
CRACKS = (((3, 0), (4, 2), (4, 4), (6, 6), (6, 8), (8, 9), (9, 11)),
          ((15, 5), (13, 6), (11, 6), (10, 8), (8, 9), (6, 10), (4, 12), (3, 14), (1, 15)),
          ((8, 9), (10, 11), (12, 12), (13, 14), (14, 15), (6, 6), (8, 4), (9, 2), (11, 0), (4, 4), (2, 5), (0, 6)))


def rime_ice(cracks):
    """Clear ice with slanted glints, and up to three cracks."""
    x, y = np.meshgrid(np.arange(16), np.arange(16))
    tones = 2.5 + 0.5 * np.isin((x + y) % 16, (3, 4, 9)) + flecks(230, 0.25, 0.25)
    alpha = np.full((16, 16), 0.72)
    for crack in CRACKS[:cracks]:
        for (x0, y0), (x1, y1) in zip(crack, crack[1:]):
            steps = max(abs(x1 - x0), abs(y1 - y0), 1)
            if steps > 3:
                continue
            for step in range(steps + 1):
                u, v = round(x0 + (x1 - x0) * step / steps), round(y0 + (y1 - y0) * step / steps)
                tones[v, u], alpha[v, u] = 5.0, 0.95
    return shade(FROST, tones, alpha)


HEATHERS = ('''
    ................
    ................
    ......3.........
    .....343...3....
    .3...232..343...
    343...3...232...
    232..343...3....
    .3...232..343...
    343...3...232.3.
    232..343...3.343
    .3...2c2..34.232
    .c...c...b2..3..
    .bc..c..bc..343.
    ..bc.bc.b..cb2..
    ...bcbcbc.cb....
    ....bbcbbcb.....''', '''
    ................
    ....3...........
    ...343.....3....
    ...232....343...
    ....3.3...232...
    .3.343343..3....
    343232232.343.3.
    232.3..3..232343
    .3.343343..3.232
    343232232.343.3.
    232.b..c..23.343
    .3..bc.c..c..2c2
    .bc..b.cb.c..c..
    ..bc.bc.bc..cb..
    ...bcbbcb.ccb...
    ....bbcbcbbb....''')
BLOSSOM = Ramp('#5B1A6E', '#8A2E9E', '#B64CC8', '#D877E4', '#F0ACF6', '#FFFFFF')
STEMS = Ramp('#23420F', '#356418', '#4A8A22', '#66AE34')


# ---------------------------------------------------------------- moving pictures

def stack(frames):
    sheet = Image.new('RGBA', (frames[0].width, frames[0].height * len(frames)))
    for n, frame in enumerate(frames):
        sheet.paste(frame, (0, n * frame.height))
    return sheet


def flame(ramp, wide, high, count=8):
    """A flame that licks upward: pale in the middle, then the ramp's darker tones towards its edge."""
    width, height = (8, 16) if wide <= 8 else (16, 32)
    x, y = np.meshgrid(np.arange(width) + 0.5 - width / 2, height - np.arange(height) - 0.5)
    frames = []
    for n in range(count):
        t = n / count
        up = y / high
        sway = np.sin(TAU * (t - up * 0.9)) * 0.9 * up * wide / 6
        flicker = perlin((x / width + 0.5) % 1, (y / height - t) % 1, 3, 4, 700)
        half = wide / 2 * np.sqrt(np.clip(up * 6, 0, 1)) * np.clip(1.06 - up, 0, 1) ** 0.75
        depth = half + flicker * wide * 0.16 * np.clip(up * 2, 0, 1) - np.abs(x - sway)
        tones = np.clip(1.6 + depth / wide * 11, 0, 5) - 0.6 * np.clip(up - 0.45, 0, 1)
        frames.append(shade(ramp, np.round(tones), (depth > 0) * 1.0))
    return stack(frames)


def pool(ramp, low=2.0, high=2.6, alpha=1.0, swirl=False, seed=0, count=16):
    """Water seen from above. swirl: it turns around the middle."""
    u, v = grid(SIZE, SIZE)
    frames = []
    for n in range(count):
        t = n / count
        if swirl:
            x, y = u - 0.5, v - 0.5
            r = np.hypot(x, y)
            turn = (np.arctan2(y, x) / TAU + 1.4 * r + t) % 1.0
            value = 0.5 + 0.5 * np.sin(turn * TAU * 2) + 0.4 * perlin(turn, (r * 1.4) % 1.0, 4, 3, seed) - 0.5 * (r > 0.42)
        else:
            value = 0.5 + 0.7 * perlin(u, (v + t) % 1.0, 2, 3, seed) + 0.7 * perlin((u + t) % 1.0, v, 3, 2, seed + 1)
        frames.append(shade(ramp, np.round((low + high * np.clip(value, 0, 1)) * 2) / 2, np.full(u.shape, alpha)))
    return stack(frames)


def tideglass(count=24, size=64):
    """One picture for four by four blocks: bands of light in a night sky seen through moving water."""
    u, v = grid(size, size)
    frames = []
    for n in range(count):
        t = n / count
        bend = 0.05 * np.sin(TAU * (2 * u + t)) + 0.03 * np.sin(TAU * (3 * u - 2 * v - t))
        band = np.sin(TAU * (2 * (v + bend) + u + 0.35 * perlin(u, v, 2, 2, 60)))
        glow = np.clip(band, 0, 1) ** 1.5 * (0.7 + 0.6 * perlin((u + t) % 1.0, v, 4, 2, 61))
        ripple = perlin((u + t) % 1.0, (v + 0.5 * np.sin(TAU * t) * 0.1) % 1.0, 8, 8, 62)
        tones = 1.0 + 0.8 * perlin(u, v, 2, 2, 63) + 3.4 * glow + 0.7 * (ripple > 0.36)
        frames.append(shade(NIGHT_WATER, np.round(tones * 2) / 2))
    return stack(frames)


MOONFIRE = Ramp('#1B3CA8', '#2F66DC', '#5AA0FA', '#9AD0FF', '#D8F1FF', '#FFFFFF')
FLAMES = {'lamp_flame': (EMBER, 5, 9), 'brazier_flame': (EMBER, 13, 22), 'moon_flame': (MOONFIRE, 5, 9)}
GREY = Ramp('#707070', '#8E8E8E', '#ACACAC', '#CACACA', '#E8E8E8', '#FFFFFF')
POOLS = {
    # Grey ones are coloured by the game: the brew by what is in it, the column by its House.
    'brew_surface': dict(ramp=GREY, low=1.5, high=3.0, swirl=True, seed=80),
    'column_water': dict(ramp=GREY, low=2.0, high=2.5, seed=81),
    'well_water': dict(ramp=Ramp('#0F3C8A', '#1857B8', '#2478DC', '#3F9BF2', '#7CC4FF', '#CBEBFF'), seed=82),
    'well_moonlight': dict(ramp=MOONFIRE, low=1.5, high=3.5, seed=83),
    'tidegate_veil': dict(ramp=SEAGLASS, low=1.5, high=2.5, alpha=0.75, seed=84),
}

PLAIN = {
    **{f'limewash_{n}': (LIMEWASH, limewash, n) for n in range(4)},
    **{f'limewash_bricks_{n}': (LIMEWASH, limewash_bricks, n) for n in range(4)},
    **{f'cracked_limewash_bricks_{n}': (LIMEWASH, cracked_limewash_bricks, n) for n in range(2)},
    'limewash_pillar': (LIMEWASH, pillar_side),
    'limewash_pillar_top': (LIMEWASH, pillar_top),
    **{f'saltworn_bricks_{n}': (SALTWORN, saltworn_bricks, n) for n in range(3)},
    **{f'verdigris_tiles_{n}': (VERDIGRIS, verdigris_tiles, n) for n in range(2)},
    **{f'harbor_tiles_{n}': (HARBOR, harbor_tiles, n) for n in range(2)},
    **{f'deck_planks_{n}': (OAK, deck_planks, n) for n in range(3)},
    'brass_plating': (BRASS, brass_plating),
    **{f'mown_turf_{n}': (MOWN, turf, n) for n in range(3)},
    **{f'pale_mown_turf_{n}': (MOWN_LIGHT, turf, n) for n in range(3)},
}


def still():
    """All pictures that do not move, by name."""
    made = {name: shade(ramp, make(*args)) for name, (ramp, make, *args) in PLAIN.items()}
    for n in range(2):
        made[f'mossy_limewash_bricks_{n}'] = grown_over(limewash_bricks(n), LIMEWASH, 210 + n)
        made[f'heather_{n}'] = sprite(HEATHERS[n], BLOSSOM, STEMS)
    made['mossy_saltworn_bricks'] = grown_over(saltworn_bricks(0), SALTWORN, 220)
    made['carved_limewash'] = sprite(CARVED, LIMEWASH)
    made['leaded_seaglass'] = leaded_seaglass()
    for cracks in range(4):
        made[f'rime_ice_{cracks}'] = rime_ice(cracks)
    return made


def write(out):
    for name, image in still().items():
        out.image(f'textures/block/{name}', image)
    out.image('textures/block/tideglass', tideglass, meta=moving(4, blend=True))
    for name, look in FLAMES.items():
        small = look[1] <= 8
        out.image(f'textures/block/{name}', flame, args=look, meta=moving(2, width=8 if small else 16, height=16 if small else 32))
    for name, look in POOLS.items():
        out.image(f'textures/block/{name}', _pool, args=(look,), meta=moving(3, blend=True))


def _pool(look):
    return pool(**look)


def moving(ticks, blend=False, **size):
    return {'animation': {'frametime': ticks, 'interpolate': blend, **size}}
