"""Furniture and fittings of the academy, the harbour and the market. Fronts face north."""
import numpy as np

from .color import (BRASS, COAL, DARK_OAK, DRIFTWOOD, EMBER, HEATHER, HOUSES, IRON, LEATHER, LIMEWASH, OAK, ROPE, SALTWORN, SEAGLASS,
                    SILVER, STARLIGHT, VERDIGRIS, WAX, WHALEBONE, Ramp)
from .material import Cloth, Coal, Glass, Light, Material, Metal, Painted, Picture, Rope, Shared, Stone, Straw, Wood
from .model import Model
from .sigils import crest
from .sprites import sprite
from .surfaces import BLOSSOM, MOSS

MIDDLE = (8, 8)
GOLD, GREEN, STEEL, PEWTER = Metal(BRASS), Metal(VERDIGRIS), Metal(IRON), Metal(SILVER)
STONE, SALT_STONE = Stone(LIMEWASH), Stone(SALTWORN)
TIMBER, DARK = Wood(OAK), Wood(DARK_OAK)
CORNERS = ((-1, -1), (-1, 1), (1, -1), (1, 1))
AMBER = Ramp('#7A3E0A', '#C27A1C', '#F2B33C', '#FFD978', '#FFF0BE', '#FFFFFF')
FISH = Ramp('#1F3F6E', '#33659E', '#5490CC', '#86BCE8', '#C2E2F8', '#FFFFFF')
ICE = Ramp('#6E9CC4', '#93BFE0', '#B8DCF2', '#D8EFFB', '#F0FAFF', '#FFFFFF')


def fire(m, y, tall=16, texture='lamp_flame'):
    """Two crossed sheets of moving flame in the middle of the block. tall: cuts off the tip where there is a roof."""
    wide, high = (16, 32) if texture == 'brazier_flame' else (8, 16)
    tall = min(tall, high)
    look = Shared(f'wizardingcraft:block/{texture}', (0, 16 - 16 * tall / high, 16, 16), glows=True)
    for angle in (45, -45):
        m.box((8 - wide / 2, y, 8), (8 + wide / 2, y + tall, 8), look, turn=('y', angle), about=(8, y, 8), only=('north', 'south'))


def post(m, spread, y0, y1, thick, material):
    """Four upright bars, one in each corner."""
    for x, z in CORNERS:
        m.box((8 + x * spread - thick / 2, y0, 8 + z * spread - thick / 2), (8 + x * spread + thick / 2, y1, 8 + z * spread + thick / 2), material, along='y')


def slab(m, half, y0, y1, material, **more):
    """A square plate in the middle of the block."""
    m.box((8 - half, y0, 8 - half), (8 + half, y1, 8 + half), material, **more)


# ---------------------------------------------------------------- light

def glass_float():
    """A fisherman's glass float in its net, with a flame living inside. It hangs in the air by itself."""
    m = Model(seed=101)
    net = Rope(ROPE)
    slab(m, 5, 2, 12, Glass(SEAGLASS, 0.25, 0.7, 4.0))
    m.box((2.8, 6.5, 2.8), (13.2, 7.5, 13.2), net, along='x', skip=('up', 'down'))
    m.box((7.5, 1.8, 2.8), (8.5, 12.2, 13.2), net, along='y', skip=('east', 'west'))
    m.box((2.8, 1.8, 7.5), (13.2, 12.2, 8.5), net, along='y', skip=('north', 'south'))
    slab(m, 2, 12, 13, GOLD)
    slab(m, 1, 13, 15, GOLD)
    slab(m, 1, 2, 4, Material(WAX))
    fire(m, 4, 8)
    return m


def brass_brazier(lit):
    """A bowl of coals on a stone foot."""
    m = Model(seed=102)
    slab(m, 5, 0, 2, STONE)
    slab(m, 2, 2, 6, GOLD)
    slab(m, 6, 6, 8, GOLD)
    for side in (1, 13):
        m.box((1, 8, side), (15, 12, side + 2), GOLD, along='x')
        m.box((side, 8, 3), (side + 2, 12, 13), GOLD, along='z')
    slab(m, 5, 8, 11, Coal(COAL, EMBER, 0.55) if lit else Stone(COAL))
    if lit:
        fire(m, 10, 22, 'brazier_flame')
    return m


def brass_lamp(hanging):
    """A square lantern with a copper hat."""
    m = Model(seed=103)
    y = 1 if hanging else 0
    slab(m, 3, y, y + 1, GOLD)
    slab(m, 2.5, y + 1, y + 7, Glass(AMBER, 0.35, 0.35, 4.0))
    post(m, 2.5, y + 1, y + 7, 1, GOLD)
    slab(m, 3.5, y + 7, y + 8, GREEN)
    slab(m, 2, y + 8, y + 10, GREEN)
    slab(m, 0.5, y + 1, y + 2, Material(WAX))
    fire(m, y + 1, 6)
    if hanging:
        slab(m, 0.5, 11, 16, STEEL)
    else:
        m.box((6.5, 10, 7.5), (9.5, 12, 8.5), Painted(GOLD), along='x')
    return m


def kindling_lantern():
    """The Kindling Lantern: a storm lamp old enough to have a face."""
    m = Model(seed=104)
    slab(m, 6, 0, 2, GOLD)
    slab(m, 5, 2, 10, Glass(AMBER, 0.35, 0.35, 4.0))
    post(m, 5, 2, 10, 2, GOLD)
    fire(m, 2, 8)
    # Two frowning eyes and a crooked mouth, cut from brass.
    for side in (1, -1):
        m.block((8 + side * 2.2, 8.4, 2.6), (4, 1, 1), GOLD, turn=('z', side * 22.5), along='x')
        m.block((8 + side * 2.2, 6.8, 2.7), (2, 1, 1), Light(STARLIGHT))
    m.box((5, 4, 2), (11, 5, 3), GOLD, along='x')
    for x in (5, 7.5, 10):
        m.box((x, 3, 2), (x + 1, 4, 3), GOLD)
    slab(m, 7, 10, 12, GREEN)
    slab(m, 5, 12, 14, GREEN)
    slab(m, 3, 14, 15, GREEN)
    for x in (5, 10):
        m.box((x, 15, 7.5), (x + 1, 18, 8.5), GOLD, along='y')
    m.box((5, 18, 7.5), (11, 19, 8.5), GOLD, along='x')
    return m


# ---------------------------------------------------------------- the Lamp Hall

def kindling_pedestal():
    """A stone stand with a star in each of its sides."""
    m = Model(seed=110)
    slab(m, 7, 0, 2, STONE)
    slab(m, 6, 2, 3, STONE)
    slab(m, 4, 3, 12, STONE)
    slab(m, 5, 4, 5, GOLD)
    slab(m, 5, 10, 11, GOLD)
    slab(m, 6, 12, 14, STONE)
    slab(m, 7, 14, 16, STONE)
    for x, z in ((0, 1), (0, -1), (1, 0), (-1, 0)):
        m.block((8 + x * 4, 7.5, 8 + z * 4), (1 if x else 3, 3, 1 if z else 3), Light(STARLIGHT), turn=('x' if x else 'z', 45))
    return m


def cormorant_lectern():
    """A brass cormorant drying its wings, with an open book resting on them."""
    m = Model(seed=111)
    slab(m, 5, 0, 2, DARK)
    slab(m, 2, 2, 8, DARK)
    slab(m, 3, 8, 9, DARK)
    m.box((6, 8, 6), (10, 15, 10), GOLD, turn=('x', 22.5), along='y')
    m.box((7, 13, 4), (9, 18, 6), GOLD, turn=('x', -22.5), along='y')
    m.box((6.5, 17, 2), (9.5, 20, 5), GOLD)
    m.box((7.5, 17.5, -2), (8.5, 18.5, 2), Metal(EMBER), along='z')
    for side in (1, -1):
        m.block((8 + side * 1.6, 18.8, 3.4), (1, 1, 1), Light(STARLIGHT))
        m.block((8 + side * 5, 12, 9), (7, 6, 1), Straw(BRASS, axis='y'), turn=('z', side * 22.5), along='y')
        m.block((8 + side * 3.5, 16, 11), (7, 1, 9), Material(LEATHER), turn=('x', 22.5), about=(8, 16, 11), along='x')
        m.block((8 + side * 3, 17, 11), (6, 1, 7), PAGE, turn=('x', 22.5), about=(8, 16, 11), along='x')
    return m


PAGE = Painted(Material(WAX, flecks=0), (lambda s: (s.edge[2] % 2 == 1) & (s.edge[0] > 0) & (s.edge[1] > 0) & (s.m[1] > 0.7), '#8C7B55'))


def hall_table(ends):
    """One block of a long table. ends: which sides stop here, any of 'w' and 'e'."""
    m = Model(seed=112)
    m.box((0, 14, 1), (16, 16, 15), TIMBER, along='x')
    cloth = HOUSES['tide'].cloth
    runner = Painted(Cloth(cloth, edge=0), (lambda s: (s.edge[2] == 0) | (s.edge[3] == 0), Material(BRASS, flecks=0)))
    m.box((0, 15, 5), (16, 16.05, 11), runner, along='x', only=('up',))
    m.box((0, 12, 6), (16, 14, 10), DARK, along='x')
    for side in ends:
        x = 1 if side == 'w' else 12
        m.box((x, 2, 5), (x + 3, 12, 11), DARK, along='y')
        m.box((x, 0, 2), (x + 3, 2, 14), DARK, along='z')
    return m


def hall_bench(ends):
    m = Model(seed=113)
    m.box((0, 7, 3), (16, 9, 13), TIMBER, along='x')
    m.box((0, 5, 7), (16, 7, 9), DARK, along='x')
    for side in ends:
        x = 1 if side == 'w' else 13
        m.box((x, 0, 4), (x + 2, 7, 12), DARK, along='y')
    return m


def place_setting():
    """A silver plate with bread and cheese, a goblet, a knife and a fork."""
    m = Model(seed=114)
    m.box((3, 0, 4), (11, 1, 12), PEWTER)
    m.box((4, 0.5, 5), (10, 1.1, 11), Metal(SILVER, 4.0), only=('up',))
    m.block((6, 2, 7), (4, 2, 3), Wood(HEATHER), turn=('y', 22.5))
    m.block((8.5, 1.8, 9.5), (2, 1.6, 2), Material(STARLIGHT, 2.0), turn=('y', 45))
    m.box((12, 0, 3), (15, 1, 6), GOLD)
    m.box((13, 1, 4), (14, 2, 5), GOLD)
    m.box((12, 2, 3), (15, 5, 6), GOLD)
    m.box((12.5, 5, 3.5), (14.5, 5.05, 5.5), Material(('#5C0E2A', '#8A1638', '#B82248', '#DC3A5C', '#F26C84', '#FFC0CA')), only=('up',))
    m.box((1, 0, 5), (2, 0.5, 12), PEWTER, along='z')
    m.box((12, 0, 7), (13, 0.5, 13), PEWTER, along='z')
    return m


def feast_platter():
    """A roast fish on a silver dish with lemon and herbs."""
    m = Model(seed=115)
    m.box((1, 0, 3), (15, 1, 13), PEWTER, along='x')
    m.box((2, 0.5, 4), (14, 1.1, 12), Metal(SILVER, 4.0), only=('up',))
    roast = Material(('#6A2E0C', '#9A4C14', '#C87422', '#E89C38', '#FFC766', '#FFE8B0'), flecks=0.3)
    m.box((4, 1, 6), (12, 4, 10), roast, along='x')
    m.box((2, 1, 6.5), (4, 3, 9.5), roast)
    m.box((12, 1.5, 7.5), (14, 3, 8.5), roast)
    m.box((14, 1, 6.5), (15, 4, 9.5), roast)
    m.box((3, 2, 6.4), (4, 3, 6.5), Material(COAL, 1.0))
    for x, turn in ((4, 22.5), (7.5, -22.5), (11, 45)):
        m.block((x, 1.6, 11), (2, 1.2, 1), Material(('#8A6A08', '#C49A10', '#EFC91E', '#FFE24A', '#FFF08C', '#FFFFFF'), flecks=0), turn=('y', turn))
    for x, turn in ((4, -22.5), (7, 22.5), (10, -45), (12.5, 22.5)):
        m.block((x, 1.4, 5), (2, 0.8, 1), Material(MOSS), turn=('y', turn))
    return m


def tide_column(part, house):
    """A glass pipe that fills with a House's points. The water is drawn by the game."""
    look = HOUSES[house]
    trim, cloth = Metal(look.trim), Metal(look.cloth)
    m = Model(seed=116)
    bottom, top = 0, 16
    if part == 'lower':
        slab(m, 7.5, 0, 2, STONE)
        slab(m, 6.5, 2, 4, cloth)
        slab(m, 6, 4, 5, trim)
        bottom = 5
    if part == 'upper':
        slab(m, 6, 11, 12, trim)
        slab(m, 6.5, 12, 14, cloth)
        slab(m, 4, 14, 15, cloth)
        m.block((8, 16, 8), (3, 3, 3), GOLD, turn=('y', 45))
        top = 11
    slab(m, 5, bottom, top, Glass(SEAGLASS, 0.18, 0.3, 4.0), skip=('up', 'down'))
    post(m, 5, bottom, top, 1, GOLD)
    if part == 'middle':
        for side in (2.5, 12.5):
            m.box((2.5, 7, side), (13.5, 9, side + 1), GOLD, along='x')
            m.box((side, 7, 3.5), (side + 1, 9, 12.5), GOLD, along='z')
    return m


# ---------------------------------------------------------------- the stillroom

def magical_cauldron():
    """A fat iron pot with a gold band. The brew inside is drawn by the game."""
    m = Model(seed=120)
    pot = Metal(('#17181C', '#2A2C33', '#40434C', '#5A5E69', '#7C818E', '#ABB0BC'))
    for x, z in CORNERS:
        m.block((8 + x * 4.5, 1.5, 8 + z * 4.5), (3, 3, 3), pot)
    slab(m, 6, 2, 4, pot)
    m.ring('y', MIDDLE, 7.5, 2, 3, 12, pot)
    m.ring('y', MIDDLE, 8, 2.5, 12, 14, pot)
    m.ring('y', MIDDLE, 7.8, 1, 7, 9, GOLD)
    for side in (-1, 1):
        m.block((8 + side * 8.5, 10, 8), (1, 4, 6), STEEL)
        m.block((8, 8, 8 + side * 7.8), (3, 3, 1), GOLD, turn=('z', 45))
    return m


def bottle(m, x, y, z, wide, tall, ramp):
    m.box((x - wide / 2, y, z - wide / 2), (x + wide / 2, y + tall, z + wide / 2), Light(ramp, 3.0))
    m.box((x - 0.5, y + tall, z - 0.5), (x + 0.5, y + tall + 1, z + 0.5), Material(WHALEBONE))
    m.box((x - 0.5, y + tall + 1, z - 0.5), (x + 0.5, y + tall + 2, z + 0.5), Material(LEATHER))


BREWS = {'green': Ramp('#0E5418', '#1B8A2C', '#35C447', '#7BEE6E', '#D2FFB8', '#FFFFFF'), 'pink': Ramp('#7E1246', '#BE2C70', '#F2589C', '#FF93C2', '#FFCDE2', '#FFFFFF'),
         'purple': Ramp('#3C0F6E', '#6A24B0', '#9A45E8', '#C583FF', '#E8CBFF', '#FFFFFF'), 'blue': FISH, 'gold': STARLIGHT, 'aqua': SEAGLASS, 'ember': EMBER}


def stillroom_shelf():
    """Two shelves of glowing bottles against the wall behind them (south)."""
    m = Model(seed=121)
    m.box((0, 0, 15), (16, 16, 16), DARK, along='x')
    for y in (0, 8):
        m.box((0, y, 9), (16, y + 1, 15), TIMBER, along='x')
    for y, row in ((1, ((2.5, 3, 4, 'green'), (6.5, 2, 5, 'gold'), (10, 3, 3, 'pink'), (13.5, 2, 5, 'blue'))),
                   (9, ((2.5, 2, 5, 'ember'), (6, 3, 3, 'aqua'), (9.5, 2, 4, 'purple'), (13, 3, 4, 'green')))):
        for x, wide, tall, tone in row:
            bottle(m, x, y, 12, wide, tall - 1, BREWS[tone])
    return m


def herb_rack():
    """Bundles drying under a beam."""
    m = Model(seed=122)
    m.box((0, 13, 7), (16, 15, 9), DARK, along='x')
    for x in (1, 14):
        m.box((x, 15, 7.5), (x + 1, 16, 8.5), STEEL, along='y')
    for x, look, tall in ((2.5, MOSS, 7), (6, BLOSSOM, 5), (9.5, HEATHER, 7), (13, MOSS, 5)):
        bush = Straw(look)
        m.box((x - 0.5, 10, 7.5), (x + 0.5, 13, 8.5), Rope(ROPE), along='y')
        m.box((x - 1.5, 10 - tall, 6.5), (x + 1.5, 10, 9.5), bush, along='y')
        m.box((x - 1, 9 - tall, 7), (x + 1, 10 - tall, 9), bush, along='y')
    return m


# ---------------------------------------------------------------- the lantern gallery, the deck and the harbour

def brass_telescope():
    """A long brass glass on wooden legs, looking up and to the north."""
    m = Model(seed=130)
    leg = Wood(DRIFTWOOD)
    for axis, angle in (('x', 22.5), ('x', -22.5), ('z', 22.5), ('z', -22.5)):
        m.box((7, 0, 7), (9, 12, 9), leg, turn=(axis, angle), about=(8, 12, 8), along='y')
    slab(m, 2, 11, 13, GOLD)

    def tube(z0, z1, thick, material):
        m.box((8 - thick / 2, 15 - thick / 2, z0), (8 + thick / 2, 15 + thick / 2, z1), material, turn=('x', 22.5), about=(8, 15, 8), along='z')

    tube(-10, -8, 6, GOLD)
    tube(-8, 1, 5, GOLD)
    tube(1, 10, 4, Material(LEATHER))
    tube(10, 11, 5, GOLD)
    tube(11, 16, 3, GOLD)
    tube(16, 17, 4, GOLD)
    tube(-10.1, -10, 4, Light(FISH, 3.0))
    return m


def ship_bell():
    m = Model(seed=131)
    m.box((7, 14, 1), (9, 16, 15), DARK, along='z')
    slab(m, 1, 12, 14, STEEL)
    slab(m, 2, 11, 12, GOLD)
    slab(m, 3, 6, 11, GOLD)
    slab(m, 4, 4, 6, GOLD)
    slab(m, 1, 2, 4, STEEL)
    slab(m, 0.5, -1, 2, Rope(ROPE))
    return m


def rope_coil():
    m = Model(seed=132)
    rope = Rope(ROPE)
    m.ring('y', MIDDLE, 7, 2.5, 0, 2.5, rope)
    m.ring('y', MIDDLE, 6, 2.5, 2.5, 5, rope)
    return m


def harbor_crate(filled):
    m = Model(seed=133)
    plank = Painted(TIMBER, (lambda s: (s.edge[2] % 4 == 3) & (abs(s.m[1]) < 0.7), Material(OAK, 1.0, flecks=0)))
    m.box((1, 0, 1), (15, 1, 15), TIMBER, along='x')
    for side in (1, 14):
        m.box((1, 1, side), (15, 13, side + 1), plank, along='x')
        m.box((side, 1, 2), (side + 1, 13, 14), plank, along='z')
    post(m, 7, 0, 14, 2, DARK)
    if filled:
        m.box((2, 8, 2), (14, 11, 14), Material(ICE, flecks=0.4), only=('up',))
        for x, z, angle in ((5.5, 5, 22.5), (10, 7.5, -22.5), (6.5, 11, 0)):
            turn = {'turn': ('y', angle), 'about': (x, 12, z)} if angle else {}
            m.block((x, 11.8, z), (6, 2, 3), Metal(FISH), along='x', **turn)
            m.block((x + 3.8, 11.8, z), (2, 3, 1), Metal(FISH, 2.0), **turn)
    return m


def awning(house):
    """Striped canvas over a stall, sloping down to the front."""
    m = Model(seed=134)
    canvas = Cloth(HOUSES[house].cloth, edge=0)
    stripes = Painted(canvas, (lambda s: np.floor(s.q[..., 0] / 4) % 2 == 1, Cloth(WHALEBONE, edge=0)))
    fringe = Painted(stripes)
    m.box((0, 9, -1), (16, 10, 17), stripes, turn=('x', -22.5), about=(8, 9.5, 8), along='z')
    m.box((0, 2, 0), (16, 6, 1), fringe, along='y')
    for x in range(0, 16, 4):
        m.box((x + 1, 1, 0), (x + 3, 2, 1), fringe, along='y')
    m.box((0, 11, 14.5), (16, 12.5, 16), DARK, along='x')
    return m


def brass_railing(part):
    """Post and rail for balconies and moving stairs, joined up like a fence."""
    m = Model(seed=135)

    def pole(x):
        m.box((x - 1, 0, 7), (x + 1, 14, 9), GOLD, along='y')
        m.box((x - 1.5, 14, 6.5), (x + 1.5, 16, 9.5), GOLD, along='x')

    if part == 'whole':
        pole(2)
        pole(14)
        m.box((3, 12, 7), (13, 14, 9), DARK, along='x')
        m.box((3, 2, 7.5), (13, 3, 8.5), GOLD, along='x')
        for x in (5, 7.5, 10):
            m.box((x, 3, 7.5), (x + 1, 12, 8.5), GOLD, along='y')
    elif part == 'post':
        pole(8)
    else:
        m.box((7, 12, 0), (9, 14, 7), DARK, along='z')
        m.box((7.5, 2, 0), (8.5, 3, 7), GOLD, along='z')
        for z in (1, 4):
            m.box((7.5, 3, z), (8.5, 12, z + 1), GOLD, along='y')
    return m


def armchair(house):
    look = HOUSES[house]
    m = Model(seed=136)
    cloth, trim = Cloth(look.cloth), Material(look.trim)
    post(m, 5.5, 0, 2, 2, DARK)
    m.box((1, 2, 1), (15, 6, 15), cloth, along='x')
    m.box((4, 6, 1), (12, 8, 11), Cloth(look.cloth, 4.0))
    for x in (1, 12):
        m.box((x, 6, 1), (x + 3, 11, 12), cloth, along='z')
        m.box((x, 11, 1), (x + 3, 12, 12), trim, along='z')
    m.box((1, 6, 12), (15, 18, 15), cloth, along='x')
    m.box((2, 18, 12), (14, 20, 15), trim, along='x')
    return m


# ---------------------------------------------------------------- travel

def tidewell(lit):
    """A round stone basin. Lit wells hold moonlight instead of water."""
    m = Model(seed=140)
    m.ring('y', MIDDLE, 7.5, 2, 0, 7, SALT_STONE)
    m.ring('y', MIDDLE, 8, 2.5, 7, 9, STONE)
    look = Shared('wizardingcraft:block/well_moonlight' if lit else 'wizardingcraft:block/well_water', (2, 2, 14, 14), glows=lit)
    m.box((2.45, 7.5, 2.45), (13.55, 7.5, 13.55), look, only=('up',))
    m.box((3, 0, 3), (13, 1, 13), SALT_STONE)
    for x, z in ((0, 1), (0, -1), (1, 0), (-1, 0)):
        m.block((8 + x * 7, 9.5, 8 + z * 7), (2, 1, 2), Light(STARLIGHT) if lit else GOLD)
    return m


def galeball_mast(part):
    """The copper mast that carries the three gates."""
    m = Model(seed=141)
    bottom = 0
    if part == 'base':
        slab(m, 8, 0, 3, STONE)
        slab(m, 6, 3, 5, STONE)
        slab(m, 5, 5, 7, GOLD)
        bottom = 7
    slab(m, 3, bottom, 16, GREEN, along='y')
    slab(m, 4, 10 if part == 'base' else 6, 12 if part == 'base' else 9, GOLD)
    return m


# ---------------------------------------------------------------- the Houses

def raised(m, image, front, back, material, corner=(0, 0)):
    """Gives a flat picture a body: boxes behind it that follow its outline. corner: its lower left, seen from the front."""
    solid = np.asarray(image)[..., 3] > 127
    high, wide = solid.shape
    spans = [(np.flatnonzero(row).min(), np.flatnonzero(row).max() + 1) if row.any() else None for row in solid]
    x0, y0 = corner
    start = 0
    for row in range(1, high + 1):
        if row == high or spans[row] != spans[start]:
            if spans[start]:
                left, right = spans[start]
                m.box((x0 + wide - right, y0 + high - row, front), (x0 + wide - left, y0 + high - start, back), material, along='x', skip=('north', 'south'))
            start = row
    m.box((x0, y0, front), (x0 + wide, y0 + high, front), Picture(image), only=('north',))


def house_shield(house):
    """The House's crest on a wall, two blocks wide."""
    m = Model(seed=150)
    raised(m, crest(house), 13, 16, Metal(HOUSES[house].trim, 2.0, edge=0), (-8, -8))
    return m


GATE_STONE = '''
    4444444444444442
    4333343333333331
    4333333333333331
    4333333333343331
    4334333333333331
    2222222222222221
    aeeaaaaaaaeeaaaa
    cddcaaaecccddcaa
    adcccaaccaadcccc
    aabbbccbaaaabbbb
    2222222222222221
    4444444444444442
    4333333333343331
    4334333333333331
    4333333334333331
    2111111111111111'''


def tidegate_stone(lit):
    """Pale stone with a wave of brass let into it. The wave shines once the gate is open."""
    m = Model(seed=160)
    brass = Ramp('#8A5A20', '#B9811F', '#E2AC2E', '#F9CF4A', '#FFE98A', '#FFFFFF')
    slab(m, 8, 0, 16, Picture(sprite(GATE_STONE, LIMEWASH, brass)), skip=('up', 'down'))
    slab(m, 8, 0, 16, STONE, only=('up', 'down'))
    if lit:
        wave = '\n'.join(''.join(letter if letter in 'abcdef' else '.' for letter in row.strip()) for row in GATE_STONE.strip().splitlines())
        shine = Picture(sprite(wave, LIMEWASH, Ramp('#23B5A5', '#4AE3CC', '#7CF0DC', '#9AF9E6', '#C8FFF4', '#FFFFFF')), glows=True)
        m.box((-0.02, 0, -0.02), (16.02, 16, 16.02), shine, skip=('up', 'down'))
    return m


def small_gate(name):
    """A goal gate as it looks in the inventory."""
    m = Model(seed=142)
    radius = {'low_gate': 7, 'middle_gate': 6, 'crown_gate': 5}[name]
    y = radius + 2
    m.ring('z', (8, y), radius, 1.6, 7, 9, GREEN)
    for x, up in ((0, 1), (0, -1), (1, 0), (-1, 0)):
        m.block((8 + x * radius, y + up * radius, 8), (3, 3, 3), GOLD)
    m.box((7, 0, 7), (9, 2, 9), GOLD)
    return m
