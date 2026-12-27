"""Menus and the heads-up display, in the plain style of the game's own interface. One texel is one pixel of it.

Pictures go into the interface atlas, so the code draws them by name. Panels, buttons and plates are cut into
nine parts by the game: corners keep their size while the edges and the middle repeat.
"""
import numpy as np
from PIL import Image, ImageOps

from .color import BRASS, COAL, EMBER, HOUSES, IRON, PARCHMENT, SALTWORN, SEAGLASS, SILVER, STARLIGHT, VERDIGRIS, WHALEBONE, Ramp, rgb
from .sigils import SIGILS, crest, emblem, sigil, small_crest
from .sprites import paste, picture, sprite

FOLDER = 'textures/gui/sprites'
NAVY = Ramp('#0C1030', '#151B47', '#1F2860', '#2C3880', '#4254AC', '#7389DC')
MANA = Ramp('#0A2C66', '#1457B8', '#1F86EA', '#45B4FF', '#94DCFF', '#FFFFFF')
SEA = Ramp('#0B2540', '#113A5C', '#175274', '#20708E', '#38A0AE', '#8CE3DA')


def bevel(ramp, light=4, shade=2):
    """The two tones of an edge: one for its top and left, one for its bottom and right."""
    return ramp.stops[light], ramp.stops[shade]


def box(width, height, *layers, fill=None, alpha=1.0, cut=1):
    """A plate seen from the front. layers: one pixel each, from the outside in, as one tone or a bevel."""
    y, x = np.mgrid[0:height, 0:width]
    right, bottom = width - 1 - x, height - 1 - y
    side, end = np.minimum(x, right), np.minimum(y, bottom)
    depth = np.minimum(np.minimum(side, end), side + end - cut)
    lit = np.minimum(x, y) <= np.minimum(right, bottom)
    out = np.zeros((height, width, 4))
    if fill is not None:
        out[depth >= len(layers)] = (*fill, alpha)
    for step, layer in enumerate(layers):
        light, shade = layer if isinstance(layer, tuple) else (layer, layer)
        out[(depth == step) & lit] = (*light, 1)
        out[(depth == step) & ~lit] = (*shade, 1)
    return out


GOLD_EDGE = (BRASS.stops[0], bevel(BRASS), bevel(BRASS, 3, 1), BRASS.stops[0])


# ---------------------------------------------------------------- panels

STUD = '''
    .000000.
    04444430
    04333320
    043hi320
    043gh320
    04333320
    03222220
    .000000.'''


def paper(sheet, where, seed):
    """Fills part of a sheet with parchment: one plain tone with a few flecks."""
    rng = np.random.default_rng(seed)
    spots = rng.random(where.shape)
    tones = np.full(where.shape, 3)
    # Each fleck is two pixels long, which looks like fibre and not like noise.
    tones[(spots < 0.012) | (np.roll(spots, 1, 1) < 0.012)] = 2
    tones[(spots > 0.988) | (np.roll(spots, 1, 1) > 0.988)] = 4
    sheet[where] = np.dstack([PARCHMENT.stops[tones], np.ones(where.shape)])[where]


def panel(size=56, corner=20):
    """The parchment that every menu is written on: a gold rim, a stud in each corner and a small curl beside it."""
    layers = (*GOLD_EDGE, PARCHMENT.stops[1], bevel(PARCHMENT, 5, 2))
    sheet = box(size, size, *layers, fill=PARCHMENT.stops[3], cut=2)
    inside = np.zeros((size, size), bool)
    inside[len(layers):-len(layers), len(layers):-len(layers)] = True
    paper(sheet, inside, 1)
    curl = np.zeros((size, size), bool)
    curl[8, 10:18] = curl[9, 18] = curl[10, 18] = curl[11, 17] = curl[11, 16] = curl[10, 15] = True
    curl |= curl.T
    curl[10, 10] = curl[11, 11] = curl[12, 12] = True
    for turned in (curl, curl[::-1], curl[:, ::-1], curl[::-1, ::-1]):
        sheet[turned] = (*BRASS.stops[2], 1)
    out = picture(sheet)
    stud = sprite(STUD, BRASS, size=8, g=SEAGLASS.stops[2], h=SEAGLASS.stops[3], i=SEAGLASS.stops[5])
    for x in (0, size - 8):
        for y in (0, size - 8):
            out = paste(out, stud, x, y)
    return out


def button(state, width=200, height=20):
    """A strip of parchment in a gold rim. state: idle, hover or off."""
    rim = {'idle': bevel(BRASS), 'hover': bevel(BRASS, 5, 4), 'off': bevel(IRON, 3, 2)}[state]
    line = {'idle': BRASS.stops[0], 'hover': WHALEBONE.stops[5], 'off': IRON.stops[0]}[state]
    tone = {'idle': PARCHMENT.stops[2], 'hover': PARCHMENT.stops[3], 'off': SALTWORN.stops[2]}[state]
    edge = {'idle': bevel(PARCHMENT, 3, 1), 'hover': bevel(PARCHMENT, 5, 2), 'off': bevel(SALTWORN, 3, 1)}[state]
    return picture(box(width, height, line, rim, edge, fill=tone))


DIAMOND = '''
    ....0....
    ...040...
    ..04430..
    .0443320.
    ..03320..
    ...020...
    ....0....'''


def divider(width=161, height=7):
    """A gold line with a small diamond in the middle, to put under headings."""
    sheet = np.zeros((height, width, 4))
    sheet[3, 4:-4], sheet[4, 4:-4] = (*BRASS.stops[3], 1), (*BRASS.stops[1], 1)
    for x in (4, width - 7):
        sheet[2:5, x:x + 3] = (*BRASS.stops[3], 1)
        sheet[5, x:x + 3] = (*BRASS.stops[1], 1)
    return paste(picture(sheet), sprite(DIAMOND, BRASS, size=None), width // 2 - 4, 0)


def ribbon(width=32, height=16):
    """A dark, see-through plate for names on the screen."""
    return picture(box(width, height, COAL.stops[1], bevel(BRASS, 3, 1), fill=NAVY.stops[1], alpha=0.8))


# ---------------------------------------------------------------- the spell wheel

def rings(size, *bands):
    """A round plate. bands: (outer radius, tone or bevel, alpha), from the largest to the smallest."""
    y, x = np.mgrid[0:size, 0:size] + 0.5 - size / 2
    r = np.hypot(x, y)
    lit = x + y < 0
    out = np.zeros((size, size, 4))
    for radius, layer, alpha in bands:
        light, shade = layer if isinstance(layer, tuple) else (layer, layer)
        out[(r < radius) & lit] = (*light, alpha)
        out[(r < radius) & ~lit] = (*shade, alpha)
    return out, x, y, r


SLOTS, SLOT_RADIUS = 10, 70


def wheel_disc(size=192):
    """A round sheet of parchment in a gold hoop, with a dark middle for the name of the chosen spell."""
    line = BRASS.stops[0]
    sheet, x, y, r = rings(size, (96, line, 1), (95, bevel(BRASS), 1), (91, bevel(BRASS, 3, 1), 1), (89, line, 1),
                           (88, PARCHMENT.stops[1], 1), (87, PARCHMENT.stops[3], 1))
    paper(sheet, r < 86, 2)
    # A thin line between two slots, and a stud where it meets the hoop.
    for k in range(SLOTS):
        angle = (k + 0.5) * 2 * np.pi / SLOTS - np.pi / 2
        ahead, off = x * np.cos(angle) + y * np.sin(angle), np.abs(y * np.cos(angle) - x * np.sin(angle))
        sheet[(off < 0.7) & (ahead > 52) & (ahead < 84)] = (*PARCHMENT.stops[2], 1)
        near = np.hypot(x - 91.5 * np.cos(angle), y - 91.5 * np.sin(angle))
        sheet[near < 4.4] = (*line, 1)
        sheet[near < 3.3] = (*SEAGLASS.stops[3], 1)
        sheet[(near < 3.3) & (x - 91.5 * np.cos(angle) + y - 91.5 * np.sin(angle) > 1)] = (*SEAGLASS.stops[1], 1)
    hub, _, _, _ = rings(size, (47, line, 1), (46, bevel(BRASS), 1), (43.5, line, 1), (42.5, NAVY.stops[1], 1), (41, NAVY.stops[2], 1))
    sheet[r < 47] = hub[r < 47]
    return picture(sheet)


def wheel_slot(state, size=26):
    """The frame a sigil sits in. state: idle, hover, chosen or locked."""
    line, rim, fill = {
        'idle': (BRASS.stops[0], bevel(BRASS), NAVY.stops[2]),
        'hover': (WHALEBONE.stops[5], bevel(BRASS, 5, 4), NAVY.stops[3]),
        'chosen': (SEAGLASS.stops[0], bevel(SEAGLASS), NAVY.stops[3]),
        'locked': (IRON.stops[0], bevel(IRON, 3, 2), COAL.stops[2]),
    }[state]
    return picture(box(size, size, line, rim, rim, line, fill=fill))


NEEDLE = '''
    .....00.....
    ....0430....
    ...044320...
    ..04433220..
    .0443322220.
    .0000000000.'''


# ---------------------------------------------------------------- heads-up display

MANA_WIDTH = 96


def mana_frame(width=MANA_WIDTH + 6, height=11):
    """A slim gold frame for the mana bar. The light inside is drawn over its dark middle."""
    return picture(box(width, height, BRASS.stops[0], bevel(BRASS), BRASS.stops[0], fill=NAVY.stops[0], alpha=0.75))


def mana_fill(width=MANA_WIDTH, height=5, frames=16):
    """Blue light in four plain rows, with a pale glint that runs along it."""
    strip = np.ones((height * frames, width, 4))
    y, x = np.mgrid[0:height, 0:width]
    base = np.array([4, 3, 3, 2, 1])[y]
    for n in range(frames):
        glint = (x + y - n * 32 // frames) % 32
        tones = np.clip(base + (glint < 5) + (glint == 2) * (y < 4), 0, 5)
        strip[n * height:(n + 1) * height, :, :3] = MANA.stops[tones]
    return picture(strip)


def spell_badge(size=32):
    """The frame in the corner of the screen with the spell in hand. The dark track inside its rim is for the cooldown."""
    line = BRASS.stops[0]
    return picture(box(size, size, line, bevel(BRASS), line, COAL.stops[1], COAL.stops[1], line, fill=NAVY.stops[2]))


def scoreboard(width=200, height=28):
    """The match board: two frames for the teams and a clock between them. The code paints the team colours behind it."""
    frame = picture(box(76, 20, BRASS.stops[0], bevel(BRASS), BRASS.stops[0]))
    clock = picture(box(56, height, BRASS.stops[0], bevel(BRASS), bevel(BRASS, 3, 1), BRASS.stops[0], fill=NAVY.stops[1], cut=2))
    board = Image.new('RGBA', (width, height))
    for x in (0, width - 76):
        board = paste(board, frame, x, 4)
    return paste(board, clock, (width - 56) // 2, 0)


def plate(width=70, height=14):
    """White inside of a team's frame, to be tinted in the House's colour."""
    tones = np.array([1.0] * 2 + [0.88] * (height - 4) + [0.72] * 2)
    sheet = np.ones((height, width, 4))
    sheet[..., :3] = tones[:, None, None]
    return picture(sheet)


# White, because it takes on the colour of whatever it points at.
POINTER = """
    ....0....
    ...050...
    ..05550..
    .0555550.
    055545550
    0554.4550
    054...450
    04.....40
    0.......0"""


def announcement(width=192, height=30):
    """The ribbon that carries goal and match messages. Light grey, tinted by the code."""
    y, x = np.mgrid[0:height, 0:width]
    side = np.minimum(x, width - 1 - x)
    out = np.zeros((height, width, 4))

    def lay(where, tone):
        out[where] = (tone, tone, tone, 1)

    # Two folded ends with a notch, then the band in front of them.
    tail = (y >= 7) & (y < 29) & (side < 30) & (side >= 7 - np.abs(y - 18) * 7 // 11)
    lay(tail, 0.62)
    lay(tail & (side >= 20), 0.38)
    band = (side >= 20) & (y >= 1) & (y < 23)
    lay(band, 0.9)
    lay(band & (y < 3), 1.0)
    lay(band & (y >= 20), 0.72)
    return picture(out)


def announcement_trim(width=192, height=30):
    """Gold lines and studs that lie on the ribbon and keep their colour."""
    sheet = np.zeros((height, width, 4))
    for row, tone in ((3, 4), (4, 2), (18, 3), (19, 1)):
        sheet[row, 20:-20] = (*BRASS.stops[tone], 1)
    out = picture(sheet)
    for x in (24, width - 33):
        out = paste(out, sprite(DIAMOND, BRASS, size=None), x, 8)
    return out


# ---------------------------------------------------------------- the Soundings Chart

def chart_disc(size=176):
    """The dial of the Soundings Chart: a dark sea with three rings and a cross, to draw echoes on."""
    line = BRASS.stops[0]
    sheet, x, y, r = rings(size, (88, line, 1), (87, bevel(BRASS), 1), (83, bevel(BRASS, 3, 1), 1), (81, line, 1),
                           (80, SEA.stops[0], 0.92), (79, SEA.stops[1], 0.92))
    checks = ((x + size) // 8 + (y + size) // 8) % 2 == 0
    sheet[(r < 79) & checks] = (*(SEA.stops[1] * 0.7 + SEA.stops[2] * 0.3), 0.92)
    marks = (np.abs(x) < 1) | (np.abs(y) < 1)
    for radius in (26, 52):
        marks |= np.abs(r - radius) < 0.6
    sheet[marks & (r < 79)] = (*SEA.stops[3], 0.92)
    for k in range(8):
        angle = k * np.pi / 4
        near = np.maximum(np.abs(x - 84 * np.cos(angle)), np.abs(y - 84 * np.sin(angle)))
        if k % 2 == 0:
            sheet[near < 5] = (*line, 1)
            sheet[near < 4] = (*(EMBER if k == 6 else SEAGLASS).stops[3], 1)
            sheet[near < 2] = (*(EMBER if k == 6 else SEAGLASS).stops[5], 1)
    return picture(sheet)


def ripple(size=128):
    """A white ring with a faint wake, for the echo that runs over the chart."""
    y, x = np.mgrid[0:size, 0:size] + 0.5 - size / 2
    r = np.hypot(x, y)
    alpha = np.select([r >= 63, r >= 61, r >= 54, r >= 44], [0, 1.0, 0.35, 0.15], 0)
    return picture(np.dstack([np.ones((size, size, 3)), alpha]))


BLIPS = {
    'you': (STARLIGHT, '''
        ...........
        .....4.....
        ....444....
        ....443....
        ...44333...
        ...44333...
        ..4443332..
        ..444.332..
        .444...322.
        .43.....22.
        ...........'''),
    'player': (MANA, '''
        ...........
        ....444....
        ...44333...
        ...43333...
        ...33332...
        ....332....
        ..4443332..
        .444333332.
        .443333322.
        .333333222.
        ...........'''),
    'keeper': (BRASS, '''
        ...........
        .....4.....
        ....444....
        ...44433...
        ..4443333..
        .444333332.
        ..4333332..
        ..433K332..
        ..433K332..
        ..333K322..
        ...........'''),
    'creature': (HOUSES['briar'].cloth, '''
        ...........
        ...44.33...
        ...43.33...
        .44.....33.
        .43.444.33.
        ...44433...
        ..4443333..
        ..4433333..
        ..433.332..
        ...........
        ...........'''),
    'hostile': (Ramp('#5A0A12', '#96141E', '#CF2A2E', '#F2524A', '#FF8E7E', '#FFD0C6'), '''
        ...........
        ...44433...
        ..4443333..
        ..4443333..
        ..4KK3KK3..
        ..4KK3KK2..
        ..4433332..
        ...3K3K2...
        ...3K3K2...
        ...........
        ...........'''),
    'treasure': (STARLIGHT, '''
        ...........
        .....4.....
        .....4.....
        ....444....
        ...44433...
        .444443333.
        ...44333...
        ....333....
        .....3.....
        .....2.....
        ...........'''),
}


def blip(kind):
    """What answers the chart's ripple."""
    ramp, art = BLIPS[kind]
    return sprite(art, ramp, outline=True, size=11, K=ramp.stops[0])


# ---------------------------------------------------------------- the spell clash

CLASH_WIDTH = 176


def clash_frame(width=CLASH_WIDTH + 8, height=17):
    """The frame of the bar that shows who is winning. The code paints both colours into its dark middle."""
    return picture(box(width, height, *GOLD_EDGE, fill=NAVY.stops[0], alpha=0.85, cut=2))


def clash_knot(size=19):
    """A four-pointed star, for the place where the two spells meet."""
    y, x = np.abs(np.mgrid[0:size, 0:size] - size // 2)
    reach = np.sqrt(x) + np.sqrt(y)
    out = np.zeros((size, size, 4))
    for edge, tone in ((3.75, BRASS.stops[0]), (3.0, STARLIGHT.stops[2]), (2.5, STARLIGHT.stops[3]), (1.8, STARLIGHT.stops[5])):
        out[reach <= edge] = (*tone, 1)
    return picture(out)


# The right button is the one that casts.
MOUSE = {
    'mouse_up': '''
        ..0000000..
        .044303330.
        04443033330
        04433033330
        04433033330
        04433033330
        00000000000
        04433333330
        04433333330
        04333333330
        04333333320
        04333333320
        03333333220
        .033322220.
        ..0000000..''',
    'mouse_down': '''
        ..0000000..
        .04430dddc.
        044430defda
        044330cdeda
        044330cddca
        044330bccca
        00000000000
        04433333330
        04433333330
        04333333330
        04333333320
        04333333320
        03333333220
        .033322220.
        ..0000000..''',
}


# ---------------------------------------------------------------- small signs

SIGNS = {
    'mana': ((MANA,), '''
        .........
        ....4....
        ...443...
        ..44333..
        ..45333..
        ..43332..
        ..33322..
        ...222...
        .........'''),
    'cooldown': ((SILVER, BRASS, STARLIGHT), '''
        .........
        .eeedddc.
        ..4jjj3..
        ...4j3...
        ....j....
        ...4j3...
        ..4jjj3..
        .dddcccb.
        .........'''),
    'lock': ((SILVER, BRASS), '''
        .........
        ...444...
        ..4...3..
        ..4...3..
        .eeedddc.
        .eddaddc.
        .dddaddc.
        .dcccccb.
        .........'''),
    'favorite': ((STARLIGHT,), '''
        .........
        ....4....
        ....4....
        .4443333.
        ..44333..
        ...433...
        ..43.32..
        ..3...2..
        .........'''),
    'forbidden': ((BLIPS['hostile'][0],), '''
        .........
        .44...33.
        .444.333.
        ..44433..
        ...433...
        ..43333..
        .433.332.
        .33...22.
        .........'''),
}


def sign(kind):
    ramps, art = SIGNS[kind]
    return sprite(art, *ramps, outline=True, size=9)


# ---------------------------------------------------------------- the Kindling and the telescope

FLAME = '''
    .......1........
    .......21.......
    ......221.......
    ......2321......
    .....23321......
    ...1.233321.....
    ..12.2343321....
    ..1222344332.1..
    ..12333443332 1.
    ..123344d4333211
    ..12344ded433221
    ..12344eee443321
    ...1234eed44321.
    ...12334dd4321..
    ....1223333221..
    ......111111....'''


def flame(lit):
    art = FLAME.replace(' 1.', '.1.')
    return sprite(art, EMBER if lit else SALTWORN, STARLIGHT if lit else SALTWORN)


def eyepiece():
    """What one sees with an eye to the telescope: a round picture in a brass ring, in big pixels."""
    size = 64
    y, x = np.mgrid[0:size, 0:size] + 0.5
    away = np.hypot(x - size / 2, y - size / 2)
    turn = np.degrees(np.arctan2(y - size / 2, x - size / 2)) % 45
    picture_ = np.zeros((size, size, 4))
    picture_[..., 3] = np.select([away < 23, away < 25, away < 27], [0.0, 0.16, 0.38], 1.0)
    ring = (away >= 27) & (away < 31)
    tone = np.select([away < 28, away < 30], [0.35, 0.72], 0.45) + 0.12 * np.sign(size - x - y)
    picture_[ring, :3] = BRASS.at(np.clip(tone, 0, 1))[ring]
    rivets = ring & (away >= 28) & (away < 30) & (np.abs(turn - 22.5) < 2.2)
    picture_[rivets, :3] = BRASS.at(np.array(1.0))
    outside = away >= 31
    picture_[outside, :3] = COAL.at(np.array(0.0))
    return picture(picture_).resize((256, 256), Image.NEAREST)


# ---------------------------------------------------------------- the mod's own icon

LIGHTHOUSE = '''
    NNNNNNNNNNNNNNNNNNNNNNNNNNNN
    NNNNNNNNNNNNNNNNNNNNNNNNNNNN
    NNNYNNNNNNNNNjiNNNNNNNNYNNNN
    NNNNNNNNNNNNNjiNNNNNNNYYYNNN
    NNNNNNNNNNNNqppoNNNNNNNYNNNN
    ZZNNNNNNNNNqpppooNNNNNNNNNZZ
    ZZZZZNNNNNqppppoooNNNNNZZZZZ
    ZZZZZZZZNNNkLLLLiNNNZZZZZZZZ
    ZZZZZZZZZZZkLLLLiZZZZZZZZZZZ
    ZZZZZZZZZZZkLLLLiZZZZZZZZZZZ
    ZZZZZZZZNNNkLLLLiNNNZZZZZZZZ
    ZZZZZNNNNNkkjjjjiiNNNNNZZZZZ
    ZZNNNNNNNNN443332NNNNNNNNNZZ
    NNNNNNNNNNN443332NNNNNNNNNNN
    NNNYNNNNNNNeedddcNNNNNNNNNNN
    NNNNNNNNNNNeedddcNNNNNNYNNNN
    NNNNNNNNNNN443332NNNNNNNNNNN
    MMMMMMMMMM44433332MMMMMMMMMM
    MMMMMMMMMMeeeddddcMMMMMMMMMM
    MMMMMMMMMMeeeddddcMMMMMMMMMM
    MMMMMMMMMM444DD332MMMMMMMMMM
    MMMMMMMwww444DD332vvMMMMMMMM
    MMMMMwwwwvvvvvvvvvvvuuMMMMMM
    CCCBwwwvvvvvvvvvvvuuuuBCCCBB
    BBBCCvvvvuuuuuuuuuuuuCCBBBBC
    BBBBBCCCBBBBCCCCBBBBBBCCCBBB
    CCBBBBBBBBCCBBBBBBCCBBBBBBCC
    BBBBCCCBBBBBBBCCCBBBBBBBCCBB'''


def mod_icon():
    """A lighthouse at night, drawn at 32x32 and enlarged without smoothing."""
    red = Ramp('#5E1408', '#96260F', '#CC3F1C', '#EE5F31', '#FF9468', '#FFD3BC')
    view = sprite(LIGHTHOUSE, WHALEBONE, red, BRASS, VERDIGRIS, SALTWORN, size=28, N='#1B2358', M='#28367E', Y='#FFE97F', Z='#F4DA7C',
                  L='#FFF9D2', D='#4A2A14', B='#1C6FD0', C='#5DB8F5')
    icon = paste(picture(box(32, 32, BRASS.stops[0], bevel(BRASS), fill=NAVY.stops[1], cut=2)), view, 2, 2)
    return icon.resize((512, 512), Image.NEAREST)


def slices(width, height, border):
    return {'gui': {'scaling': {'type': 'nine_slice', 'width': width, 'height': height, 'border': border}}}


# Status effects that look like the spell they come from.
EFFECTS = {'stonestill': 'stonestill', 'rimebound': 'rimebind', 'tomfoolery': 'tomfoolery'}
BLOOD = Ramp('#4A0712', '#7F1024', '#B01F3A', '#D93A55', '#F47C90', '#FFD3DA')
DROP = '''
    ................
    ........3.......
    .......43.......
    .......433......
    ......4433......
    ......44333.....
    .....444333.....
    .....4433333....
    ....45433333....
    ....454333332...
    ...4543333332...
    ...4443333322...
    ....433333222...
    ....333332222...
    ......322222....
    ................'''


GOLD_LEAF = Ramp('#8A4B08', '#D98A12', '#FFC62E', '#FFE27A', '#FFF3B0', '#FFFFFF')
PLUM = Ramp('#3C0F6E', '#6A24B0', '#9A45E8', '#C583FF', '#E8CBFF', '#FFFFFF')
ROSE = Ramp('#7E1246', '#BE2C70', '#F2589C', '#FF93C2', '#FFCDE2', '#FFFFFF')
NIGHT_BLUE = Ramp('#141E63', '#2B3FA8', '#4668E0', '#7D9BFA', '#C2D0FF', '#FFFFFF')
SALT_PINK = Ramp('#7A3B55', '#C46C8C', '#F0A8BE', '#FFD3DF', '#FFF0F4', '#FFFFFF')


def _net():
    """Cords that cross, with knots, inside a round rim."""
    rows = []
    for y in range(16):
        row = ''
        for x in range(16):
            out = (x - 7.5) ** 2 + (y - 7.5) ** 2
            rising, falling = (x + y) % 5 == 0, (x - y) % 5 == 0
            row += '.' if out > 54 else 'b' if out > 40 else '4' if rising and falling else '3' if rising or falling else '.'
        rows.append(row)
    return '\n'.join(rows)


# What a brew does: a sail in the wind, a mask, a heart on the water, and the moon. What creatures do: a net, and salt.
BREW_EFFECTS = {
    'netted': (_net(), Ramp('#5B3A1C', '#8C6B3E', '#B79559', '#D8C08A', '#FFF0C8', '#FFFFFF'), Ramp('#5B3A1C', '#8C6B3E', '#A8854C', '#D8C08A', '#F0DDB0', '#FFFFFF')),
    'salted': ('''
    ................
    .......44.......
    ......4432......
    ......4432..4...
    ..4...4432.443..
    .443..4432.4432.
    .4432.4432.4432.
    .4432.4432.4432.
    .4432.4432.4432.
    .4432444324432..
    ..443444324432..
    ..4434443244322.
    .54434443243332.
    .33333333333332.
    ..222222222222..
    ................''', SALT_PINK),
    'fairwind': ('''
    ................
    .......a........
    .......a3.......
    ......3a33......
    .....33a333.....
    ....433a3333....
    ...4433a33333...
    ..44333a333332..
    .443333a3333322.
    .......a........
    .bbbbbbabbbbbbb.
    ..bccccccccccb..
    ...bccccccccb...
    ................
    3344..3344..3344
    ..33334433334433''', GOLD_LEAF, Ramp('#5B3413', '#8A5426', '#B87A3E', '#D9A05C', '#EFC489', '#FBE3BC')),
    'mummery': ('''
    ................
    ..4........ddd..
    .444444444ddddd.
    .44333333dddddd.
    .43333333dddddc.
    .43..3333dd..dc.
    .4....333d....c.
    .43333333dddddc.
    .33333333dddddc.
    .333.333ddd.dcc.
    ..33......d.cc..
    ..333....ddccc..
    ...333333dccc...
    ....33333ccc....
    ......333c......
    ................''', PLUM, Ramp('#8A4B08', '#C97A12', '#FFC62E', '#FFE27A', '#FFF3B0', '#FFFFFF')),
    'calm': ('''
    ................
    ...333..333.....
    ..3443333333....
    .344333333332...
    .343333333332...
    .333333333332...
    ..3333333332....
    ...33333332.....
    ....333332......
    .....3332.......
    ......32........
    ................
    .bb...bbb...bbb.
    b..bbb..bbbb...b
    .cc...ccc...ccc.
    c..ccc..cccc...c''', ROSE, Ramp('#0F3C8A', '#3F9BF2', '#7CC4FF', '#CBEBFF', '#FFFFFF', '#FFFFFF')),
    'slumber': ('''
    ................
    .....333...4444.
    ...3332......4..
    ..3332......4...
    ..332......4444.
    .3332...........
    .332....444.....
    .332......4.....
    .332.....4......
    .3332....444....
    .33332..........
    ..333332.....2..
    ..3333333333322.
    ...333333333322.
    .....33333322...
    ................''', NIGHT_BLUE),
}


def brew_icon(effect):
    art, *ramps = BREW_EFFECTS[effect]
    return ImageOps.expand(sprite(art, *ramps, outline=True), 1, (0, 0, 0, 0))


def effect_icon(spell):
    """A spell's sigil in the size the game uses for its effect icons."""
    return ImageOps.expand(sigil(spell).convert('RGBA'), 1, (0, 0, 0, 0))


def write(out):
    def add(name, paint, *args, meta=None):
        out.image(f'{FOLDER}/{name}', paint, meta=meta, args=args)

    for spell in SIGILS:
        add(f'sigil/{spell}', sigil, spell)
    for effect, spell in EFFECTS.items():
        out.image(f'textures/mob_effect/{effect}', effect_icon, args=(spell,))
    for effect in BREW_EFFECTS:
        out.image(f'textures/mob_effect/{effect}', brew_icon, args=(effect,))
    out.image('textures/mob_effect/bleeding', ImageOps.expand(sprite(DROP, BLOOD, outline=True), 1, (0, 0, 0, 0)))
    for house in HOUSES:
        add(f'crest/{house}', crest, house)
        add(f'crest_small/{house}', small_crest, house)
        add(f'emblem/{house}', emblem, house)
    add('panel', panel, meta=slices(56, 56, 20))
    for state in ('idle', 'hover', 'off'):
        add(f'button_{state}', button, state, meta=slices(200, 20, 4))
    add('divider', divider)
    add('ribbon', ribbon, meta=slices(32, 16, 3))
    add('wheel/disc', wheel_disc)
    add('wheel/needle', sprite(NEEDLE, EMBER, size=None))
    for state in ('idle', 'hover', 'chosen', 'locked'):
        add(f'wheel/slot_{state}', wheel_slot, state)
    add('hud/mana_frame', mana_frame)
    add('hud/mana_fill', mana_fill, meta={'animation': {'frametime': 2, 'width': MANA_WIDTH, 'height': 5}})
    add('hud/spell_badge', spell_badge)
    add('hud/scoreboard', scoreboard)
    add('hud/team_plate', plate)
    add('hud/pointer', sprite(POINTER, SILVER, size=None))
    add('hud/announcement', announcement)
    add('hud/announcement_trim', announcement_trim)
    add('hud/clash_frame', clash_frame)
    add('hud/clash_knot', clash_knot)
    for name, art in MOUSE.items():
        add(f'hud/{name}', sprite(art, SILVER, STARLIGHT, size=None))
    add('chart/disc', chart_disc)
    add('chart/ripple', ripple)
    for kind in BLIPS:
        add(f'chart/{kind}', blip, kind)
    for kind in SIGNS:
        add(f'sign/{kind}', sign, kind)
    add('kindling/flame', flame, True)
    add('kindling/wick', flame, False)
    add('hud/eyepiece', eyepiece)
    out.image('icon', mod_icon)
