"""The creatures of the Skerry and its two bosses: low-poly shapes whose parts the client moves."""
import math

import numpy as np

from .color import BRASS, COAL, HEATHER, LEATHER, PARCHMENT, WHALEBONE, Ramp
from .material import Cloth, Light, Material, Metal, Painted, Wood
from .model import Model

GOLD = Metal(BRASS)
BONE = Material(WHALEBONE, 4.0, flecks=0.08)


def _sides(m, lo, hi, material, **kwargs):
    """The same box on both sides of the middle."""
    for side in (1, -1):
        m.box((side * lo[0], lo[1], lo[2]), (side * hi[0], hi[1], hi[2]), material, **kwargs)


def _taper(m, start, end, near, far, material, **kwargs):
    """A tapered piece between two points. near and far: half its width and half its height at either end."""
    start, end = np.asarray(start, float), np.asarray(end, float)
    ahead = (end - start) / np.linalg.norm(end - start)
    level = np.cross((0.0, 1.0, 0.0), ahead) if abs(ahead[1]) < 0.95 else np.array((1.0, 0.0, 0.0))
    level /= np.linalg.norm(level)
    upright = np.cross(ahead, level)

    def corner(a, b, c):
        wide, high = far if c else near
        return (end if c else start) + level * (wide if a else -wide) + upright * (high if b else -high)
    m.hull(corner, material, along=2, **kwargs)


# ------------------------------------------------------------ the Snuffer

PEWTER = Ramp('#2F3648', '#46516A', '#65728E', '#8C9AB6', '#B8C5DA', '#E8EFF9')
SOOT = Ramp('#0B0A12', '#151320', '#221F30', '#332F46', '#48435E', '#665F80')
SMOKE = Ramp('#2B2640', '#40395C', '#5A527C', '#7C739E', '#A39BC0', '#D0CAE2')
COLD = Ramp('#2A8FB4', '#55BFDE', '#8DE4F6', '#C2F6FF', '#ECFEFF', '#FFFFFF')
RIBBONS = 6


def snuffer():
    """A candle snuffer without a hand: a hollow bell with a cold little light in it, over ribbons of smoke."""
    m = Model(seed=830)
    pewter, dark, worn = Metal(PEWTER), Material(SOOT, 1.0, flecks=0.1), Metal(PEWTER, 4.0)
    m.part('bell', (0, 30, 0))
    m.cone((0, 21, 0), (0, 34, 0), 8.6, 4.4, pewter, caps='top', hollow=True)
    m.cone((0, 21, 0), (0, 33.4, 0), 8.2, 4.0, dark, caps='top', hollow=True)
    m.cone((0, 19.4, 0), (0, 21.4, 0), 9.8, 8.8, worn, caps='none', hollow=True)
    m.cone((0, 26.6, 0), (0, 28, 0), 7.2, 6.6, worn, caps='none', hollow=True)
    m.cone((0, 34, 0), (0, 36.4, 0), 4.6, 2.2, worn, caps='both')
    m.ring('x', (39, 0), 3.2, 1.1, -0.7, 0.7, pewter)
    # Its rim is chipped from years of use.
    for k, long in enumerate((2.6, 1.2, 3.2, 1.6, 2.2, 1.0, 3.0, 1.4)):
        turn = (k + 0.5) * math.tau / 8
        x, z = 9.1 * math.cos(turn), 9.1 * math.sin(turn)
        m.cone((x, 19.8, z), (x * 1.04, 19.8 - long, z * 1.04), 1.5, 0.0, worn, sides=4)

    # The handle trails behind like a tail.
    m.part('handle', (0, 31, 5), 'bell')
    m.box((-0.9, 30.2, 4.6), (0.9, 32, 17), pewter, along='z')
    m.box((-1.3, 29.8, 9), (1.3, 32.4, 10.6), worn)
    m.part('handle_end', (0, 31, 17), 'handle')
    m.box((-0.8, 30.3, 17), (0.8, 31.9, 25), pewter, along='z')
    m.ring('x', (31.1, 27.6), 3.0, 1.1, -0.7, 0.7, worn)

    m.part('light', (0, 24, 0), 'bell')
    m.cone((0, 20.4, 0), (0, 23.4, 0), 1.2, 2.6, Light(COLD, 3.0), sides=5)
    m.cone((0, 23.4, 0), (0, 29.4, 0), 2.6, 0.0, Light(COLD, 4.0), sides=5)

    for k in range(RIBBONS):
        turn = (k + 0.25) * math.tau / RIBBONS
        x, z = 5.6 * math.cos(turn), 5.6 * math.sin(turn)
        tops = ((22, 13.4, 1.9, 1.7, 2.6, 0.9), (13.4, 6, 1.7, 1.2, 2.2, 0.72), (6, 0, 1.2, 0.3, 1.6, 0.5))
        parent = 'bell'
        for name, (top, end, wide, narrow, tone, alpha) in zip('abc', tops):
            m.part(f'ribbon{k}{name}', (x, top, z), parent)
            _taper(m, (x, top, z), (x, end, z), (wide, 0.8), (narrow, 0.6 if name != 'c' else 0.2), Material(SMOKE, tone, flecks=0.1, alpha=alpha))
            parent = f'ribbon{k}{name}'
    return m


# ------------------------------------------------------------ the Wrecker

OILSKIN = Ramp('#0E1322', '#192036', '#262F4C', '#374364', '#536184', '#8290B0')
MUSTARD = Ramp('#6E470A', '#9A6810', '#CB8F1C', '#EFB534', '#FFD468', '#FFEBAE')
CORAL = Ramp('#120E18', '#201A2A', '#322A40', '#483E5A', '#645878', '#8A7EA0')
FALSE_LIGHT = Ramp('#5E9A10', '#8CCB1E', '#BDF03C', '#DCFF72', '#F2FFB8', '#FFFFFF')


def wrecker():
    """Once lured ships onto rocks. Under the brim of the hat hangs a false light where a face should be."""
    m = Model(seed=840)
    coat, trim, boots = Cloth(OILSKIN), Cloth(MUSTARD), Wood(COAL, grain=0.2)
    for name, side in (('right_leg', 1), ('left_leg', -1)):
        m.part(name, (side * 2.1, 12, 0))
        x = side * 2.1
        m.box((x - 1.8, 6, -1.8), (x + 1.8, 12, 1.8), Cloth(CORAL))
        m.box((x - 2.1, 0, -2.1), (x + 2.1, 7, 2.1), boots)
        m.box((x - 2.1, 0, -3.8), (x + 2.1, 2.2, -2.1), boots)
        m.box((x - 2.4, 6.2, -2.4), (x + 2.4, 7.6, 2.4), Wood(LEATHER, grain=0.2))
    m.part('body', (0, 12, 0))
    m.box((-4.6, 12, -2.6), (4.6, 24, 2.6), coat)
    m.box((-4.8, 11.4, -2.9), (4.8, 13, 2.9), Wood(LEATHER, grain=0.2))
    m.box((-1.2, 11.1, -3.4), (1.2, 13.3, -2.8), GOLD)
    m.box((-0.8, 13, -2.9), (0.8, 23, -2.5), trim)
    for y in (14.6, 17.4, 20.2):
        _sides(m, (1.4, y, -3.0), (2.4, y + 1, -2.5), GOLD)
    m.box((-5.8, 22, -3.4), (5.8, 24.6, 3.4), coat)
    # The collar stands up around the lantern.
    m.box((-5.2, 24, 2.2), (5.2, 28.4, 3.6), trim)
    _sides(m, (4.0, 24, -2.6), (5.2, 27.4, 2.4), trim)
    # The skirts of the coat, split at the back.
    for name, side in (('right_tail', 1), ('left_tail', -1)):
        m.part(name, (side * 2.4, 12.4, 1), 'body')
        m.box((side * 0.2, 3, 0.4), (side * 5.0, 12.4, 3.4), coat, along='y')
        m.box((side * 0.1, 2.2, 0.3), (side * 5.2, 3.6, 3.6), trim)
        m.box((side * 3.4, 3, -3.0), (side * 5.2, 12.4, 0.6), coat, along='y')
        m.box((side * 3.3, 2.2, -3.1), (side * 5.4, 3.6, 0.8), trim)

    m.part('head', (0, 24, 0), 'body')
    m.box((-3.6, 23.8, -3.6), (3.6, 25.4, 3.6), GOLD)
    m.box((-3.8, 31, -3.8), (3.8, 32.6, 3.8), GOLD)
    for side in (1, -1):
        for front in (-3.4, 2.4):
            m.box((side * 2.4, 25.4, front), (side * 3.4, 31, front + 1), GOLD, along='y')
    m.part('flame', (0, 25.4, 0), 'head')
    m.box((-2.3, 25.4, -2.3), (2.3, 29.4, 2.3), Light(FALSE_LIGHT, 3.0))
    m.box((-1.4, 29.4, -1.4), (1.4, 31, 1.4), Light(FALSE_LIGHT, 4.0))
    # Two dark slits make the light look at you.
    _sides(m, (0.5, 27, -2.6), (1.9, 28.4, -2.2), Material(SOOT, 0.0, flecks=0))
    m.part('hat', (0, 32, 0), 'head')
    m.box((-7.4, 31.6, -7.4), (7.4, 33, 7), coat)
    m.box((-7, 30.6, 5.6), (7, 32, 9), coat)
    m.box((-4.6, 33, -4.6), (4.6, 36.6, 4.6), coat)
    m.box((-4.8, 33, -4.8), (4.8, 34.2, 4.8), trim)
    m.box((-3.2, 36.6, -3.2), (3.2, 38, 3.4), coat)
    for x, z, size in ((-6.2, -6, 1.5), (-3.8, -6.8, 1.0), (5.8, -6.2, 1.2), (6.4, -2.8, 1.6), (6.0, 1.4, 1.0), (-6.4, 2.6, 1.4), (-6.6, -1.6, 0.9)):
        m.cone((x, 32.8, z), (x, 33 + size * 1.5, z), size, size * 0.55, BONE, sides=5)

    for name, side in (('right', 1), ('left', -1)):
        x = side * 6.8
        m.part(f'{name}_arm', (side * 5.6, 22.4, 0), 'body')
        m.box((x - 2.1, 17, -2.1), (x + 2.1, 23.8, 2.1), coat, along='y')
        m.part(f'{name}_hand', (x, 17.6, 0), f'{name}_arm')
        m.box((x - 1.9, 13.4, -1.9), (x + 1.9, 17.8, 1.9), coat, along='y')
        m.box((x - 2.4, 12.6, -2.4), (x + 2.4, 14.6, 2.4), trim)
        m.box((x - 1.6, 10.8, -1.6), (x + 1.6, 12.8, 1.6), boots)
    # A wand of black coral.
    m.part('wand', (6.8, 11.6, 0), 'right_hand')
    black = Wood(CORAL, grain=0.8)
    m.box((6.1, 10.9, -11), (7.5, 12.3, 2.6), black, along='z')
    m.box((7.2, 11.4, -7.4), (9.2, 12.4, -6.2), black)
    m.box((8.4, 11.6, -9.4), (9.4, 12.6, -6.2), black)
    m.box((4.8, 11.8, -4.6), (6.4, 12.8, -3.4), black)
    m.box((6.2, 11, -12.2), (7.4, 12.2, -11), Light(FALSE_LIGHT, 3.0))
    return m


# ------------------------------------------------------------ the Post Puffin

FEATHERS = Ramp('#14161E', '#22252F', '#333744', '#484D5C', '#666C7C', '#9097A6')
DOWN = Ramp('#A9B4C4', '#C8D2DE', '#E2E9F1', '#F4F8FC', '#FFFFFF', '#FFFFFF')
BILL = Ramp('#A33206', '#D44C0A', '#F56E14', '#FF9434', '#FFB968', '#FFDCAA')
STRIPE = Ramp('#B07A08', '#DCA014', '#FFC72E', '#FFDB66', '#FFEBA4', '#FFF8DC')
SLATE = Ramp('#26405C', '#355A80', '#4778A6', '#6497C4', '#8FB8DC', '#C2DAF0')


def post_puffin():
    """A round little bird with an enormous striped bill and a satchel full of letters."""
    m = Model(seed=850)
    black, white, orange = Cloth(FEATHERS), Cloth(DOWN, 3.4), Material(BILL, 3.0, flecks=0.06)
    m.part('body', (0, 5, 0.6))
    m.box((-3.8, 1.6, -3), (3.8, 9, 4), black)
    m.box((-3.2, 1.2, -3.6), (3.2, 8.4, 0.6), white)
    m.box((-3.2, 2.6, 3.4), (3.2, 8, 5), black)
    m.part('tail', (0, 3.4, 4.6), 'body')
    m.box((-2, 2.6, 4.4), (2, 3.8, 7.4), black)
    # The strap goes over one shoulder, and the satchel hangs on the other side.
    m.part('satchel', (3.8, 7.6, 0), 'body')
    strap = Wood(LEATHER, grain=0.2)
    m.box((-4.1, 7.6, -1.0), (4.1, 9.4, 0.4), strap)
    m.box((-4.1, 4.4, -1.0), (-3.6, 8, 0.4), strap)
    m.box((3.6, 5.8, -1.0), (5.2, 9.2, 0.4), strap)
    m.box((4.8, 2.4, -1.8), (6.4, 5.8, 2.4), Wood(LEATHER, 3.6, grain=0.2))
    m.box((4.7, 4.4, -2.0), (6.7, 6.2, 2.6), strap)
    m.box((6.5, 4.0, 0), (6.9, 5.0, 0.8), GOLD)
    m.box((5.2, 5.8, -1.2), (5.7, 7.4, 1.6), Cloth(PARCHMENT, 4.0))

    m.part('head', (0, 9, -0.4), 'body')
    m.box((-3.1, 8.6, -3.2), (3.1, 13.6, 2.8), black)
    _sides(m, (2.4, 9.2, -3.5), (3.4, 12.8, 0.9), white)
    m.box((-2.6, 9.0, -3.6), (2.6, 10.4, -2.6), white)
    _sides(m, (3.3, 10.8, -2.2), (3.6, 12, -1), Material(COAL, 0.0, flecks=0))
    _sides(m, (3.3, 12.0, -2.4), (3.65, 12.5, -0.8), orange)
    m.part('bill', (0, 10.8, -3.2), 'head')
    m.hull(lambda a, b, c: ((-1, 1)[a] * (1.7 if c else 1.0), 13.0 - (0 if c else 1.5) if b else 10.7, -3.2 if c else -5.4), Material(SLATE, 3.0, flecks=0))
    m.hull(lambda a, b, c: ((-1, 1)[a] * (1.5 if c else 1.2), (12.8 if c else 12.0) if b else 10.7, -5.0 if c else -6.2), Material(STRIPE, 3.0, flecks=0))
    m.hull(lambda a, b, c: ((-1, 1)[a] * (1.4 if c else 0.5), (12.2 if c else 10.6) if b else (10.7 if c else 9.8), -6.2 if c else -9.0), orange)
    m.part('bill_low', (0, 10.6, -3.2), 'head')
    m.hull(lambda a, b, c: ((-1, 1)[a] * (1.3 if c else 0.5), 10.7 if b else (9.0 if c else 10.2), -3.2 if c else -7.6), Material(BILL, 2.4, flecks=0))

    for name, side in (('right', 1), ('left', -1)):
        m.part(f'{name}_wing', (side * 3.8, 8, 0), 'body')
        m.hull(lambda a, b, c, s=side: (s * (3.6 + (1.1 if a else 0)), 8.4 if b else 3.6, (-2.0 if b else -1.0) if not c else 3.6), black)
        m.part(f'{name}_tip', (side * 4.2, 3.8, 1.2), f'{name}_wing')
        m.hull(lambda a, b, c, s=side: (s * (3.7 + (0.8 if a else 0)), 3.8 if b else 0.6, (-0.8 if b else 1.6) if not c else 3.6), black)
        m.part(f'{name}_foot', (side * 1.7, 1.8, 0))
        m.box((side * 1.2, 0.4, -0.4), (side * 2.2, 2, 0.6), orange, along='y')
        m.box((side * 0.4, 0, -2.8), (side * 3.0, 0.7, 0.8), orange)
    return m


# ------------------------------------------------------------ the Galehorn

FLEECE = Ramp('#9C8F7E', '#BDB19E', '#D9CFBE', '#EEE7DA', '#FBF8F0', '#FFFFFF')
SNOUT = Ramp('#5C4634', '#7A6048', '#9A7C60', '#B8997C', '#D4B89C', '#EAD6C0')
HORN = Ramp('#6A4212', '#925E1C', '#BC822C', '#DDA648', '#F2C878', '#FFE6B4')
HOOF = Ramp('#1E1A1C', '#2E282A', '#423A3C', '#5A5052', '#776C6E', '#9A9092')
PLUME = Ramp('#B4C0CE', '#D0DAE6', '#E8EFF6', '#F8FBFE', '#FFFFFF', '#FFFFFF')
TIP = Ramp('#24476A', '#336390', '#4A84B8', '#6CA6D6', '#9AC8EC', '#CDE6FA')
AMBER = Ramp('#8A4A00', '#C87808', '#FFA81E', '#FFC95A', '#FFE49C', '#FFFFFF')


def galehorn():
    """A cliff ram with the wings of a gull. They are spread out here, and folded by whoever draws it."""
    m = Model(seed=860)
    wool, skin, horn = Cloth(FLEECE, 3.2), Material(SNOUT, 3.0, flecks=0.08), Wood(HORN, grain=0.5)
    m.part('body', (0, 20, 0))
    m.box((-6, 14.6, -11), (6, 27, 11.6), wool)
    m.box((-6.8, 13.6, -13), (6.8, 28, -4), wool)
    m.box((-6.6, 15, 4.6), (6.6, 27.8, 13), wool)
    m.box((-4.4, 27, -10), (4.4, 28.8, 10), wool)
    m.part('tail', (0, 26.4, 12.6), 'body')
    m.box((-1.8, 21.6, 12.2), (1.8, 27, 15.2), wool)

    m.part('neck', (0, 24, -10), 'body')
    _taper(m, (0, 23.4, -9.6), (0, 35, -15), (4.8, 5.4), (3.6, 4.0), wool)
    m.part('head', (0, 34.6, -14.6), 'neck')
    m.box((-3.5, 32, -20.4), (3.5, 39, -12.6), wool)
    m.box((-2.7, 31.6, -25.6), (2.7, 36.8, -19.8), skin)
    m.box((-2.9, 31.2, -26.6), (2.9, 34.4, -24.6), Material(SNOUT, 4.0, flecks=0))
    _sides(m, (0.8, 33.0, -26.9), (1.9, 34.0, -26.4), Material(SNOUT, 0.0, flecks=0))
    _sides(m, (3.3, 35.0, -19.4), (3.8, 37.0, -17.2), Light(AMBER, 3.0))
    _sides(m, (3.6, 35.4, -18.6), (3.9, 36.6, -18.0), Material(HOOF, 0.0, flecks=0))
    m.box((-1.4, 26.6, -24.6), (1.4, 31.6, -22), wool, along='y')
    for side in (1, -1):
        m.box((side * 3.4, 34.8, -14.6), (side * 7.0, 36.4, -12.8), skin)
        # The horns leave the brow, sweep back and end in a point that turns up.
        for start, end, near, far in (((2.4, 38.0, -18.0), (4.0, 42.4, -12.6), 2.0, 1.8), ((4.0, 42.2, -13.0), (6.4, 43.2, -5.6), 1.8, 1.4),
                                      ((6.4, 43.1, -6.0), (8.4, 41.8, 0.2), 1.4, 0.9), ((8.4, 41.7, -0.2), (9.6, 44.2, 3.8), 0.9, 0.3)):
            _taper(m, (side * start[0], *start[1:]), (side * end[0], *end[1:]), (near, near), (far, far), horn)

    for name, x, z in (('front_right', 3.9, -8.6), ('front_left', -3.9, -8.6), ('back_right', 3.9, 9), ('back_left', -3.9, 9)):
        m.part(f'{name}_leg', (x, 16, z), 'body')
        m.box((x - 2.4, 7.6, z - 2.6), (x + 2.4, 17, z + 2.6), wool, along='y')
        m.part(f'{name}_shin', (x, 8.4, z), f'{name}_leg')
        m.box((x - 1.6, 2, z - 1.6), (x + 1.6, 8.8, z + 1.6), skin, along='y')
        m.box((x - 2, 0, z - 2.4), (x + 2, 2.4, z + 1.8), Material(HOOF, 3.0, flecks=0.05))

    white, blue = Cloth(PLUME, 2.8), Cloth(TIP, 3.0)
    for name, side in (('right', 1), ('left', -1)):
        def feathers(inner, outer, front, back, material, y=0.0, thick=0.7, s=side):
            """A flat piece of wing. inner and outer: x, front and back: z at the inner and at the outer end."""
            m.hull(lambda a, b, c: (s * (outer if a else inner), 26.0 + y + (thick if b else 0), (back if c else front)[a]), material, along=0)
        m.part(f'{name}_wing', (side * 6, 26, -6), 'body')
        _taper(m, (side * 5.4, 26.4, -6.6), (side * 20, 26.4, -8.4), (1.5, 1.5), (1.1, 1.1), white)
        feathers(5.6, 20, (-6.6, -8.4), (6.4, 5.4), white)
        feathers(7, 20, (4.8, 3.6), (9.4, 8.6), blue, -0.3, 0.6)
        m.part(f'{name}_fore', (side * 20, 26.2, -7.4), f'{name}_wing')
        _taper(m, (side * 19.6, 26.4, -8.4), (side * 34, 26.4, -6.0), (1.1, 1.1), (0.7, 0.7), white)
        feathers(20, 34, (-8.4, -6.0), (5.4, 5.6), white)
        feathers(20, 34, (3.6, 3.8), (8.6, 8.2), blue, -0.3, 0.6)
        m.part(f'{name}_pinion', (side * 34, 26.2, -4.4), f'{name}_fore')
        feathers(34, 41, (-6.0, -2.4), (5.6, 5.8), white)
        feathers(34, 48, (-4.4, 3.4), (8.2, 8.0), blue, -0.3, 0.6)

    # Somebody has made friends with it.
    m.part('saddle', (0, 28, 0), 'body')
    blanket, seat = Cloth(HEATHER), Wood(LEATHER, grain=0.25)
    m.box((-7.2, 19, -3.4), (7.2, 28.9, 5.2), blanket)
    m.box((-7.4, 18.4, -3.8), (7.4, 19.8, 5.6), GOLD)
    m.box((-4.2, 28.8, -3.6), (4.2, 30.4, 5.4), seat)
    m.box((-3.2, 30.2, -4.4), (3.2, 32, -2.8), seat)
    m.box((-4.2, 30.2, 4.2), (4.2, 31.8, 5.8), seat)
    m.box((-6.9, 13.2, -1.2), (6.9, 28, 0.6), seat)
    m.part('bridle', (0, 34.6, -20), 'head')
    m.box((-3.1, 31.0, -22.6), (3.1, 37.1, -21.4), seat)
    _sides(m, (3.0, 33, -22.9), (3.6, 34.6, -21.2), GOLD)
    return m


# ------------------------------------------------------------ the Netcaster

SHELL = Ramp('#5E1420', '#8A1E2A', '#BC3034', '#E24E44', '#F87C68', '#FFB8A4')
UNDER = Ramp('#B08A60', '#CFAA7C', '#E8CA9C', '#F8E3BE', '#FFF3DC', '#FFFFFF')
LURE = Ramp('#0E8C8A', '#1CBDB4', '#4CE6D6', '#92FBEA', '#D2FFF7', '#FFFFFF')
LEGS = 4


def netcaster():
    """A spider crab that dangles two little lights in front of its mouth, to see who comes."""
    m = Model(seed=870)
    shell, pale, limb = Material(SHELL, 3.0, flecks=0.12), Material(UNDER, 3.0, flecks=0.08), Material(SHELL, 2.2, flecks=0.08)
    m.part('body', (0, 11, 0))
    m.box((-9, 9.4, -7), (9, 14, 8.6), shell)
    m.box((-7, 9.6, -9), (7, 13.6, 10.6), shell)
    m.box((-6.6, 13.6, -5.4), (6.6, 16.6, 7), shell)
    m.box((-7.4, 7.6, -7.6), (7.4, 9.8, 9), pale)
    for x, y, z, high in ((0, 16.4, -2.8, 3.4), (0, 16.4, 3.4, 4.2), (4.2, 16.2, 0.4, 2.8), (-4.2, 16.2, 0.4, 2.8), (8, 13.4, -3.4, 2.4), (-8, 13.4, -3.4, 2.4),
                          (8, 13.4, 5, 2.8), (-8, 13.4, 5, 2.8)):
        m.cone((x, y, z), (x * 1.12, y + high, z + 0.6), 1.3, 0.0, pale, sides=4)
    # Four eyes in a row, and feelers over the mouth.
    for x, size in ((-5.2, 1.0), (-2, 1.4), (2, 1.4), (5.2, 1.0)):
        m.block((x, 12.2, -9.2), (size * 1.5, size * 1.5, 0.9), Light(LURE, 3.0))
    m.part('mouth', (0, 9.6, -8.4), 'body')
    _sides(m, (0.3, 7.0, -10), (2.6, 10, -8), pale)
    _sides(m, (2.6, 7.6, -9.6), (4.2, 9.8, -8), limb)

    for name, side in (('right', 1), ('left', -1)):
        m.part(f'{name}_lure', (side * 3.4, 15.6, -4.6), 'body')
        _taper(m, (side * 3.4, 15.4, -4.6), (side * 4.6, 24, -9), (0.8, 0.8), (0.5, 0.5), limb)
        m.part(f'{name}_bulb', (side * 4.6, 24, -9), f'{name}_lure')
        _taper(m, (side * 4.6, 24, -8.8), (side * 4.8, 23.6, -14.6), (0.5, 0.5), (0.35, 0.35), limb)
        m.box((side * 4.6, 19.6, -14.9), (side * 5.0, 23.6, -14.5), limb, along='y')
        m.block((side * 4.8, 18.4, -14.7), (3.0, 3.2, 3.0), Light(LURE, 4.0), turn=('y', 45))

        m.part(f'{name}_claw', (side * 6.4, 10.6, -8), 'body')
        _taper(m, (side * 6.4, 10.4, -7.4), (side * 11, 9.6, -14), (1.6, 1.6), (1.5, 1.5), limb)
        m.part(f'{name}_pincer', (side * 11, 9.6, -13.6), f'{name}_claw')
        m.box((side * 8.6, 7.4, -19), (side * 13, 12.2, -12.8), shell)
        _taper(m, (side * 12.2, 9.2, -18.6), (side * 10.4, 8.8, -26), (1.4, 1.9), (0.3, 0.5), pale)
        m.part(f'{name}_thumb', (side * 9.4, 9.8, -18.4), f'{name}_pincer')
        _taper(m, (side * 9.2, 10.4, -18.2), (side * 9.6, 10.0, -24.4), (1.0, 1.5), (0.3, 0.4), pale)

        for k in range(LEGS):
            z = -4.6 + 4.2 * k
            m.part(f'{name}_leg{k}', (side * 8, 11, z), 'body')
            _taper(m, (side * 8, 11, z), (side * 18.5, 19.6, z), (1.5, 1.6), (1.2, 1.3), limb)
            m.block((side * 18.5, 19.6, z), (3.2, 3.2, 3.2), shell)
            m.part(f'{name}_shin{k}', (side * 18.5, 19.6, z), f'{name}_leg{k}')
            _taper(m, (side * 18.5, 19.4, z), (side * 26, 8.6, z), (1.2, 1.2), (0.9, 0.9), limb)
            m.part(f'{name}_foot{k}', (side * 26, 8.6, z), f'{name}_shin{k}')
            _taper(m, (side * 26, 9, z), (side * 28.4, 0, z), (0.9, 0.9), (0.25, 0.25), pale)
    return m


# ------------------------------------------------------------ the Saltwyrm

BRINE = Ramp('#062F40', '#0B4A5E', '#13687E', '#208A9E', '#46B2C0', '#8CDFE2')
FOAM = Ramp('#6FAEB0', '#97CCC8', '#BDE4DC', '#DDF5EC', '#F2FCF8', '#FFFFFF')
SALT = Ramp('#C67C98', '#E2A2B6', '#F5C6D2', '#FFE2E8', '#FFF4F6', '#FFFFFF')
MAW = Ramp('#5A1230', '#821C42', '#AC2C56', '#D04870', '#EA7894', '#F8B0C0')


def _crystal(m, base, tip, wide, material):
    base, tip = np.asarray(base, float), np.asarray(tip, float)
    knee = base + (tip - base) * 0.62
    m.cone(base, knee, wide * 0.8, wide, material, sides=5, caps='none')
    m.cone(knee, tip, wide, 0.0, material, sides=5, caps='none')


def saltwyrm_head():
    """Its nose points north, and its neck begins at the back."""
    m = Model(seed=880)
    scales, pale, salt, shine = Material(BRINE, 2.8, flecks=0.16), Material(FOAM, 3.0, flecks=0.08), Material(SALT, 3.2, flecks=0.1), Light(SALT, 3.4)
    m.part('skull', (0, 9, 10))

    def slab(front, rear, material, **kwargs):
        """front and rear: z, half the width, lowest and highest y."""
        m.hull(lambda a, b, c: ((-1, 1)[a] * (rear if c else front)[1], (rear if c else front)[3 if b else 2], (rear if c else front)[0]), material, along=2, **kwargs)

    slab((-10, 9.4, 7, 17), (11, 9, 1.4, 17.4), scales)
    slab((-26, 6.2, 7.4, 13), (-10, 9.4, 7, 17), scales, skip=('south',))
    slab((-28, 4.4, 8, 11.6), (-26, 6.2, 7.4, 13), scales, skip=('south',))
    slab((-24, 1.0, 13, 14.2), (-6, 2.2, 16, 18.4), Material(BRINE, 4.0, flecks=0.1))
    slab((-25.6, 4.8, 6.9, 7.6), (6, 8.2, 6.4, 7.4), Material(MAW, 3.0, flecks=0))
    # Brows of salt over the eyes.
    for side in (1, -1):
        m.box((side * 7.0, 11.6, -12.6), (side * 9.9, 14.8, -7.4), Light(AMBER, 3.0))
        m.box((side * 9.4, 11.8, -10.6), (side * 10.1, 14.6, -9.4), Material(SOOT, 0.0, flecks=0))
        _taper(m, (side * 7.2, 15.6, -14.6), (side * 9.8, 17.0, -5), (1.6, 1.2), (2.2, 1.6), salt)
        m.box((side * 2.2, 10.2, -28.3), (side * 3.4, 11.2, -27), Material(SOOT, 0.0, flecks=0))
        # Fangs.
        _taper(m, (side * 4.4, 7.8, -22.6), (side * 4.2, 0.2, -21), (1.1, 1.1), (0.15, 0.15), BONE)
        _taper(m, (side * 5.8, 7.6, -17), (side * 5.8, 4, -16.4), (0.8, 0.8), (0.15, 0.15), BONE)
        _taper(m, (side * 6.8, 7.6, -11.6), (side * 6.8, 4.6, -11), (0.8, 0.8), (0.15, 0.15), BONE)
    # A crown of crystals.
    for base, tip, wide in (((0, 16.6, 0), (0, 29, 9), 2.4), ((4.6, 16.6, 2), (7.8, 26, 10), 2.0), ((-4.6, 16.6, 2), (-7.8, 26, 10), 2.0),
                            ((0, 16.6, -6.4), (0, 23, -1), 1.7), ((7.6, 15.4, 4), (14, 20.4, 11), 1.6), ((-7.6, 15.4, 4), (-14, 20.4, 11), 1.6)):
        _crystal(m, base, tip, wide, salt)
    _crystal(m, (2.6, 16.6, 5), (4.0, 23, 12), 1.2, shine)
    _crystal(m, (-2.6, 16.6, 5), (-4.0, 23, 12), 1.2, shine)

    m.part('jaw', (0, 6.4, 6), 'skull')
    slab((-24.6, 4.2, 3.6, 6.6), (6, 8.0, 0.6, 6.4), scales)
    slab((-24, 3.6, 6.2, 6.9), (4, 7.2, 6.0, 6.7), Material(MAW, 2.0, flecks=0))
    slab((-23, 3.4, 2.8, 4), (5, 6.4, -0.2, 1.4), pale)
    for side in (1, -1):
        _taper(m, (side * 3.4, 6.2, -23.2), (side * 3.4, 10.6, -23.6), (0.8, 0.8), (0.12, 0.12), BONE)
        _taper(m, (side * 5.2, 6.2, -14.4), (side * 5.2, 9, -14.6), (0.7, 0.7), (0.12, 0.12), BONE)

    # Two fins of skin between spines, which it spreads when it stares.
    web = Material(MAW, 3.4, flecks=0.06)
    for name, side in (('right', 1), ('left', -1)):
        m.part(f'{name}_frill', (side * 8.6, 10, 6), 'skull')
        ends = ((13, 22, 15), (19.4, 15.6, 17), (20.4, 7.6, 17.4), (15.6, 0.6, 16))
        root = np.array((side * 8.4, 10, 5.6))
        points = [np.array((side * x, y, z)) for x, y, z in ends]
        for point in points:
            _taper(m, root, point, (0.7, 0.7), (0.25, 0.25), BONE)
        for one, two in zip(points, points[1:]):
            valley = (one + two) / 2 * 0.9 + root * 0.1
            m.sheet((one * 0.96 + root * 0.04, valley, root + (0, 0.4, 0), root - (0, 0.4, 0)), web)
            m.sheet((valley, two * 0.96 + root * 0.04, root + (0, 0.4, 0), root - (0, 0.4, 0)), web)
    return m


def saltwyrm_segment():
    """One of the many pieces of its body, which are drawn smaller towards the tail."""
    m = Model(seed=881)
    scales, dark, pale = Material(BRINE, 2.8, flecks=0.16), Material(BRINE, 1.6, flecks=0.12), Material(FOAM, 3.0, flecks=0.08)
    salt = Material(SALT, 3.2, flecks=0.1)
    m.part('trunk', (0, 9, 0))
    m.cone((0, 9, -10), (0, 9, 10), 8.6, 7.8, scales, along=2)
    m.cone((0, 9, -4), (0, 9, 2), 9.2, 9.0, dark, along=2)
    m.box((-5, -0.4, -9.4), (5, 2.4, -3.2), pale)
    m.box((-5, -0.2, -2.6), (5, 2.4, 3.6), pale)
    m.box((-5, 0, 4.2), (5, 2.4, 9.8), pale)
    m.part('crest', (0, 16, 0), 'trunk')
    _crystal(m, (0, 16.6, -3), (0, 25.4, 4), 2.2, salt)
    _crystal(m, (3.6, 15.8, 1), (6.4, 21.4, 6), 1.5, salt)
    _crystal(m, (-3.6, 15.8, -1), (-6.4, 21, 4), 1.4, salt)
    _crystal(m, (0, 16.4, 5), (0, 20.6, 9), 1.2, Light(SALT, 3.4))
    for name, side in (('right', 1), ('left', -1)):
        m.part(f'{name}_fin', (side * 8.4, 7, -2), 'trunk')
        _taper(m, (side * 8, 7, -2), (side * 15, 4.6, 5.4), (0.7, 0.7), (0.2, 0.2), BONE)
        m.sheet(((side * 15, 4.6, 5.4), (side * 9.6, 5.4, 8.6), (side * 8.2, 7.2, -2.4), (side * 8.2, 6.6, 6)), Material(MAW, 3.4, flecks=0.06))
    return m


def saltwyrm_tail():
    m = Model(seed=882)
    scales, salt = Material(BRINE, 2.8, flecks=0.16), Material(SALT, 3.2, flecks=0.1)
    m.part('trunk', (0, 9, -8))
    m.cone((0, 9, -10), (0, 9, 8), 7.8, 3.6, scales, along=2)
    m.box((-3.4, 1.8, -9), (3.4, 4.2, -2), Material(FOAM, 3.0, flecks=0.08))
    m.part('club', (0, 9, 8), 'trunk')
    for tip, wide in (((0, 9, 25), 3.0), ((8.6, 11, 19), 2.2), ((-8.6, 11, 19), 2.2), ((3.4, 17.4, 18), 2.2), ((-3.8, 1.6, 18), 2.0), ((5, 2.6, 17), 1.6), ((-5, 16, 16), 1.8)):
        _crystal(m, (0, 9, 6.6), tip, wide, salt)
    _crystal(m, (0, 9, 7), (0, 13, 21), 1.8, Light(SALT, 3.6))
    return m


# ------------------------------------------------------------ what they throw

CORD = Ramp('#0E7C78', '#1CA89E', '#46D2C2', '#86F0DE', '#C8FFF2', '#FFFFFF')


def net_snare():
    """A net that has just been thrown, wrapped around the weights in its corners."""
    m = Model(seed=890)
    cord, weight = Light(CORD, 2.6), Material(UNDER, 3.4, flecks=0.05)
    m.part('net', (0, 0, 0))
    for k in range(4):
        turn = k * math.tau / 4 + math.tau / 8
        x, z = 7 * math.cos(turn), 7 * math.sin(turn)
        m.part(f'corner{k}', (0, 0, 0), 'net')
        _taper(m, (0, 0, 0), (x, z, 0), (0.45, 0.45), (0.35, 0.35), cord)
        m.block((x, z, 0), (2.2, 2.2, 2.2), weight, turn=('z', 45))
        nx, nz = 7 * math.cos(turn + math.tau / 4), 7 * math.sin(turn + math.tau / 4)
        for share in (0.4, 0.7, 1.0):
            _taper(m, (x * share, z * share, 0), (nx * share, nz * share, 0), (0.35, 0.35), (0.35, 0.35), cord)
    return m


def write(out):
    for build in (snuffer, wrecker, post_puffin, galehorn, netcaster, saltwyrm_head, saltwyrm_segment, saltwyrm_tail, net_snare):
        out.mesh(build.__name__, build)
