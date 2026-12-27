"""Brooms, match gear and artifacts: everything held in the hand that is not a wand."""
from .color import (ASHWOOD, BRASS, COAL, COPPER, DARK_OAK, DRIFTWOOD, EMBER, HEATHER, LEATHER, OAK, PARCHMENT, ROPE, SEAGLASS,
                    SILVER, STARLIGHT, VERDIGRIS, WHALEBONE, Ramp)
from .material import Coal, Glass, Light, Material, Metal, Picture, Rope, Straw, Wood
from .model import Model
from .sprites import sprite
from .wands import NIGHT, PETREL, bar

WATER = Ramp('#0B3A7A', '#1560B0', '#2590E8', '#52B8FF', '#A2E0FF', '#F0FBFF')
VELVET = Ramp('#36104E', '#561E7A', '#7A33A8', '#9C50CC', '#BE7EE4', '#E2BCF6')
SPARK = Ramp('#1E4FC0', '#3C8CF0', '#7CC8FF', '#C4ECFF', '#FFFFFF', '#FFFFFF')
MIDDLE = (8, 8)


def handle(m, wood, start, bend, end, tip):
    """A broomstick that bends up at the front. Returns the height of its front end."""
    bar(m, bend, end, 2, wood)
    bar(m, start, bend + 0.6, 2, wood, turn=('x', 22.5), about=(8, 8, bend))
    bar(m, start - 2, start, 3, tip, turn=('x', 22.5), about=(8, 8, bend))


def sandpiper():
    """Short driftwood, a plank seat and a blunt barrel of straw."""
    m = Model(seed=21)
    wood, straw, rope = Wood(DRIFTWOOD), Straw(HEATHER), Rope(ROPE)
    handle(m, wood, -11, -4, 17, rope)
    bar(m, -3, 3, 3, rope)
    m.box((6, 9, 5), (10, 10, 12), Wood(LEATHER), along='z')
    m.box((3, 6, 13), (13, 7, 14), wood, along='x')
    bar(m, 16, 18, 4, Metal(VERDIGRIS))
    bar(m, 18, 20, 5, straw)
    bar(m, 20, 21, 6, rope)
    bar(m, 21, 27, 7, straw)
    bar(m, 27, 29, 5, straw)
    for side in (1, -1):
        m.block((8 + side * 3.5, 8, 24), (2, 4, 7), straw, turn=('y', side * 22.5), along='z')
        m.block((8, 8 + side * 3.5, 24), (4, 2, 7), straw, turn=('x', side * -22.5), along='z')
    return m


def stormpetrel():
    """Long ashwood with silver fittings and a forked tail edged with blue feathers."""
    m = Model(seed=22)
    wood, silver, straw, feather = Wood(ASHWOOD), Metal(SILVER), Straw(HEATHER), Straw(PETREL)
    handle(m, wood, -12, -4, 15, silver)
    bar(m, -3, 2, 3, Rope(LEATHER))
    bar(m, 2, 3, 4, silver)
    m.box((6, 9, 5), (10, 10, 12), Material(PETREL), along='z')
    m.box((6, 10, 11), (10, 11, 13), Material(PETREL), along='x')
    m.box((3, 7, 13), (13, 8, 14), silver, along='x')
    for x in (3, 12):
        m.box((x, 4, 12), (x + 1, 7, 13), silver, along='y')
        m.box((x, 4, 14), (x + 1, 7, 15), silver, along='y')
        m.box((x - 0.5, 3, 12), (x + 1.5, 4, 15), silver, along='z')
    bar(m, 15, 17, 4, silver)
    bar(m, 17, 20, 5, straw)
    for side in (1, -1):
        hinge = (8 + side, 8, 18)
        m.block((8 + side * 1.5, 8, 24), (3, 4, 12), straw, turn=('y', side * 22.5), about=hinge, along='z')
        m.block((8 + side * 3.5, 8, 23.5), (1, 5, 13), feather, turn=('y', side * 22.5), about=hinge, along='z')
        m.block((8 + side * 3.5, 8, 31), (1, 3, 2), Material(WHALEBONE), turn=('y', side * 22.5), about=hinge, along='z')
    return m


def peregrine():
    """Whalebone and gold, a falcon's beak in front and a folded wing behind."""
    m = Model(seed=23)
    bone, gold, glow = Wood(WHALEBONE, grain=0.6), Metal(BRASS), Light(STARLIGHT)
    handle(m, bone, -12, -4, 15, gold)
    m.block((8, 9.6, -13), (1, 1, 4), glow, turn=('x', 22.5), about=(8, 8, -4), along='z')
    for z in (-4, -1, 2):
        bar(m, z, z + 1, 3, gold)
    m.box((6, 9, 5), (10, 10, 12), Material(VELVET), along='z')
    m.box((6, 10, 11), (10, 12, 13), Material(VELVET), along='x')
    m.box((5.5, 8.5, 4.5), (10.5, 9.5, 12.5), gold, along='z')
    m.box((3, 7, 13), (13, 8, 14), gold, along='x')
    for x in (3, 12):
        m.box((x, 4, 12), (x + 1, 7, 13), gold, along='y')
        m.box((x, 4, 14), (x + 1, 7, 15), gold, along='y')
        m.box((x - 0.5, 3, 12), (x + 1.5, 4, 15), gold, along='z')
    bar(m, 15, 17, 5, gold)
    bar(m, 17, 26, 3, glow)
    pale, dark = Straw(WHALEBONE), Straw(VELVET)
    for side in (1, -1):
        for y, end in ((10, 25), (8, 28), (6, 26)):
            m.block((8 + side * 2.5, y, (17 + end) / 2), (1, 2, end - 17), pale, along='z')
            m.block((8 + side * 2.5, y, end + 1), (1, 2, 2), dark, along='z')
        m.block((8 + side * 3.5, 8, 21), (1, 3, 7), pale, turn=('y', side * 22.5), about=(8 + side * 3, 8, 18), along='z')
    m.block((8, 11.5, 22), (4, 1, 10), pale, along='z')
    m.block((8, 11.5, 28), (4, 1, 2), dark, along='z')
    return m


def cinder():
    """A live coal strapped into a wicker cage."""
    m = Model(seed=24)
    wicker = Rope(OAK)
    m.box((4, 4, 4), (12, 12, 12), Coal(COAL, EMBER, 0.72))
    m.box((3, 7, 3), (13, 9, 13), wicker, along='x')
    m.box((7, 3, 3), (9, 13, 13), wicker, along='y')
    m.box((3, 3, 7), (13, 13, 9), wicker, along='y')
    return m


def storm_paddle():
    """An oar cut down to a bat, wound with copper so that lightning lets go of it."""
    m = Model(seed=25)
    wood, copper = Wood(DRIFTWOOD), Metal(COPPER)

    def upright(y0, y1, wide, thick, material):
        m.box((8 - wide / 2, y0, 8 - thick / 2), (8 + wide / 2, y1, 8 + thick / 2), material, along='y')

    upright(-9, -7, 3, 3, copper)
    upright(-7, 1, 2, 2, Rope(LEATHER))
    upright(1, 2, 3, 3, copper)
    upright(2, 6, 2, 2, wood)
    upright(6, 8, 4, 2, wood)
    upright(8, 20, 6, 2, wood)
    upright(20, 22, 4, 2, wood)
    for y in (9, 14):
        upright(y, y + 2, 7, 3, copper)
    m.block((8, 23, 8), (2, 2, 2), Light(SPARK), turn=('z', 45))
    return m


def straystar():
    """A small star that still wears pieces of its gold shell."""
    m = Model(seed=26)
    light, gold = Light(STARLIGHT, 3.0), Metal(BRASS)
    m.block((8, 8, 8), (6, 6, 6), light)
    for axis in 'xyz':
        m.block((8, 8, 8), (6, 6, 6), light, turn=(axis, 45))
    for x, y, z in ((3.5, 8, 8), (12.5, 8, 8), (8, 3.5, 8), (8, 12.5, 8), (8, 8, 3.5), (8, 8, 12.5)):
        m.block((x, y, z), [1.5 if abs(c - 8) > 1 else 3 for c in (x, y, z)], gold)
    return m


def wandwrights_box():
    """A dark wooden case with gold corners and a glowing keyhole."""
    m = Model(seed=27)
    wood, gold = Wood(DARK_OAK), Metal(BRASS)
    m.box((1, 4, 5), (15, 8, 12), wood, along='x')
    m.box((1, 8, 5), (15, 11, 12), Wood(DARK_OAK, 4.0), along='x')
    for x in (3, 11):
        m.box((x, 3.5, 4.5), (x + 2, 11.5, 12.5), gold, along='y')
    m.box((6, 6, 4), (10, 10, 5), gold)
    m.box((7, 7, 3.5), (9, 9, 4), Light(STARLIGHT))
    m.box((5, 13, 8), (11, 14, 9), gold, along='x')
    for x in (5, 10):
        m.box((x, 11, 8), (x + 1, 13, 9), gold, along='y')
    return m


def ebbglass():
    """An hourglass of tide water in a gold frame, with a loop for a chain."""
    m = Model(seed=28)
    gold, glass, water = Metal(BRASS), Glass(SEAGLASS, 0.3, 0.75, 4.0), Light(WATER, 3.0)
    for y in (1, 13):
        m.box((4, y, 4), (12, y + 1, 12), gold)
    for x in (4, 11):
        for z in (4, 11):
            m.box((x, 2, z), (x + 1, 13, z + 1), gold, along='y')
    m.box((5.5, 2, 5.5), (10.5, 6, 10.5), glass)
    m.box((5.5, 9, 5.5), (10.5, 13, 10.5), glass)
    m.box((7, 6, 7), (9, 9, 9), glass)
    m.box((6, 2, 6), (10, 4, 10), water)
    m.box((6, 9, 6), (10, 11, 10), water)
    m.box((7.5, 4, 7.5), (8.5, 9, 8.5), water, along='y')
    m.box((6, 14, 7.5), (7, 17, 8.5), gold, along='y')
    m.box((9, 14, 7.5), (10, 17, 8.5), gold, along='y')
    m.box((6, 17, 7.5), (10, 18, 8.5), gold, along='x')
    return m


def glimjar(full=False):
    """A corked jar with a lamp's coil in it. A full one holds a ball of light and two sparks."""
    m = Model(seed=29)
    m.box((3, 1, 3), (13, 11, 13), Glass(SEAGLASS, 0.18, 0.85, 4.0))
    m.box((4, 11, 4), (12, 12, 12), Metal(BRASS))
    m.box((5, 12, 5), (11, 15, 11), Wood(LEATHER, 4.0), along='x')
    if full:
        m.block((8, 6, 8), (6, 6, 6), Light(EMBER, 4.0), turn=('y', 45))
        m.block((8, 6, 8), (4, 7, 4), Light(STARLIGHT, 5.0))
        for x, y, z in ((5, 9.5, 5.5), (11, 3, 10.5)):
            m.block((x, y, z), (1.5, 1.5, 1.5), Light(STARLIGHT, 4.0), turn=('y', 45))
    else:
        m.box((7.5, 7, 7.5), (8.5, 11, 8.5), Metal(BRASS))
        m.box((6.5, 6, 6.5), (9.5, 7, 9.5), Metal(BRASS))
    return m


CHART = '''
    33333333333333
    34444444444443
    344K4444444443
    34KRK44aaa4443
    344K4aabbbaa43
    34444abhhhbba4
    3444abhhihhba4
    344aabhiihhba4
    344abbhhhhbba4
    34aabhhhbbaa43
    34abbhhbbaa443
    344aabbaaa4W43
    34444aaa444443
    33333333333333'''


def soundings_chart():
    """A sea chart in a gold frame."""
    m = Model(seed=30)
    chart = sprite(CHART, PARCHMENT, ('#7CC4F0', '#4C9FE0', '#2F7CC8'), ('#2F8A3A', '#58B848', '#8ADA62'), size=None, K='#6E4C22', R='#D8322A', W='#D8322A')
    gold = Metal(BRASS)
    m.box((1, 1, 7.5), (15, 15, 8.5), Picture(chart), only=('north', 'south'))
    for low, high, along in (((1, 0, 7), (15, 1, 9), 'x'), ((1, 15, 7), (15, 16, 9), 'x'), ((0, 1, 7), (1, 15, 9), 'y'), ((15, 1, 7), (16, 15, 9), 'y')):
        m.box(low, high, gold, along=along)
    for x in (0.5, 13.5):
        for y in (0.5, 13.5):
            m.box((x, y, 6.5), (x + 2, y + 2, 9.5), gold)
    return m


BROOMS = {'sandpiper_broom': sandpiper, 'stormpetrel_broom': stormpetrel, 'peregrine_broom': peregrine}
TRINKETS = {'cinder': cinder, 'straystar': straystar, 'wandwrights_box': wandwrights_box, 'ebbglass': ebbglass,
            'glimjar': glimjar, 'soundings_chart': soundings_chart}
TOOLS = {'storm_paddle': storm_paddle}
