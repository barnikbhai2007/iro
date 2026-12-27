"""Creatures and other things with a body: low-poly shapes in our own mesh format, which the client moves."""
import math

import numpy as np

from .color import BRASS, COAL, DARK_OAK, DRIFTWOOD, HOUSES, OAK, ROPE, STARLIGHT, WHALEBONE, Ramp
from .displays import BLOCK, adjusted, pose
from .material import Cloth, Light, Material, Metal, Painted, Rope, Wood
from .model import Model

GOLD = Metal(BRASS)
CARVED = Wood(DRIFTWOOD, grain=0.6)
COAT = Ramp('#101C48', '#1A2E72', '#27449E', '#375EC4', '#5C86E0', '#9DBBF7')
BLUSH = '#D98A5E'

# How the dummy stands in menus and hands.
STANDING = adjusted(BLOCK, gui=pose((14, 205, 0), scale=0.5), fixed=pose((0, 180, 0), scale=0.5),
                    firstperson_righthand=pose((0, 200, 0), (1.0, 2.0, 0), 0.32), firstperson_lefthand=pose((0, 200, 0), (1.0, 2.0, 0), 0.32),
                    thirdperson_righthand=pose((70, 0, 0), (0, 3.0, 1.0), 0.34), thirdperson_lefthand=pose((70, 0, 0), (0, 3.0, 1.0), 0.34),
                    ground=pose((0, 0, 0), (0, 3, 0), 0.3))


# ------------------------------------------------------------ the practice dummy

def _face(spot):
    """Which carved feature each texel of the head's front shows: eyes, then cheeks."""
    left, _, top, _ = spot.edge
    return left, top, spot.m[2] < -0.7


def _eyes(spot):
    left, top, front = _face(spot)
    return front & np.isin(left, (1, 5)) & (top == 3)


def _brows(spot):
    left, top, front = _face(spot)
    return front & np.isin(left, (0, 1, 5, 6)) & (top == 2)


def _cheeks(spot):
    left, top, front = _face(spot)
    return front & np.isin(left, (0, 6)) & (top == 4)


def _worn(spot):
    """Paint that has come off along the edges."""
    return (spot.rim < 1) & spot.some(0.14)


def old_figurehead(x=0, y=0, z=0):
    """A ship's figurehead on a mast stump: a carved captain who holds a lantern out in front."""
    m = Model(seed=700)

    def box(lo, hi, material, **kwargs):
        if 'about' in kwargs:
            kwargs['about'] = np.add(kwargs['about'], (x, y, z))
        m.box(np.add(lo, (x, y, z)), np.add(hi, (x, y, z)), material, **kwargs)

    beam, post = Wood(DARK_OAK), Wood(OAK)
    coat = Cloth(COAT)
    beard = Wood(WHALEBONE, grain=1.0, edge=0.0)

    # The stand stays where it is.
    m.part('stand', (x, y, z))
    box((-8, 0, -2), (8, 2, 2), beam)
    box((-2, 0, -8), (2, 2, 8), beam)
    box((-3, 2, -3), (3, 4, 3), GOLD)

    # Everything from here on sways.
    m.part('figure', (x, y + 3, z))
    box((-2, 4, -2), (2, 13, 2), post)
    box((-2.6, 7, -2.6), (2.6, 10, 2.6), Rope(ROPE), along='y')
    box((-5, 12, -3.5), (5, 14, 3.5), GOLD)
    box((-4.5, 14, -3), (4.5, 23, 3), Painted(coat, (_worn, CARVED)))
    box((-1.5, 14, -3.4), (1.5, 23, -3), Cloth(WHALEBONE))
    for side in (1, -1):
        box((side * 4.5, 21.5, -2.2), (side * 7, 23.5, 2.2), GOLD)
        box((side * 4.6, 16.5, -1.6), (side * 6.8, 21.5, 1.6), coat, along='y')
        # The forearms reach forward to the lantern.
        box((side * 4.4, 16.4, -6.2), (side * 6.4, 18.6, 1.4), coat, along='z')
        box((side * 2.4, 16.6, -8.2), (side * 6.3, 18.4, -6.2), CARVED, along='x')
    box((-3.5, 23.5, -3.5), (3.5, 30.5, 3.5), Painted(CARVED, (_cheeks, BLUSH), (_brows, WHALEBONE.stops[2]), (_eyes, COAL.stops[0])))
    box((-0.8, 26.4, -4.6), (0.8, 28, -3.5), CARVED)
    box((-3.8, 22, -4.4), (3.8, 25.6, -1), beard, along='y')
    box((-2.4, 20, -4.2), (2.4, 22, -2.4), beard, along='y')
    box((-2.4, 25.6, -4.7), (2.4, 26.6, -3.4), beard)
    # A cocked hat.
    box((-4, 30, -4), (4, 32, 4), coat)
    box((-6.5, 30.4, -4.8), (6.5, 34, -3.6), coat)
    box((-6.6, 33.4, -4.9), (6.6, 34.4, -3.5), GOLD)
    box((-1.2, 31.2, -5.2), (1.2, 33.6, -4.6), Light(STARLIGHT, 3.0))
    box((-4.4, 30.4, 3.2), (4.4, 33, 4.4), coat)

    m.part('lantern', (x, y + 21, z - 7), 'figure')
    box((-2.4, 18.4, -9.4), (2.4, 19.4, -4.6), GOLD)
    box((-2.4, 24, -9.4), (2.4, 25, -4.6), GOLD)
    box((-1, 25, -8), (1, 26.4, -6), GOLD)
    for side in (1, -1):
        for front in (-9.2, -5.6):
            box((side * 1.4, 19.4, front), (side * 2.2, 24, front + 0.8), GOLD, along='y')
    m.part('lamp', (x, y + 21, z - 7), 'lantern')
    box((-1.5, 19.4, -8.5), (1.5, 24, -5.5), Light(PALE, 4.0))
    return m


# White, so that the client can give it the colour of any spell.
PALE = Ramp('#6A6A6A', '#8C8C8C', '#B0B0B0', '#D2D2D2', '#EEEEEE', '#FFFFFF')


# ------------------------------------------------------------ the lantern whale

SKIN = Ramp('#1F6FB0', '#3F97D8', '#74BEF0', '#A9DCFA', '#D6F1FF', '#FFFFFF')
CREAM = Ramp('#C9A45C', '#E3C47E', '#F6DFA4', '#FFEFC2', '#FFF8E0', '#FFFFFF')


def lantern_whale():
    """A whale made of lamplight. Its nose points north, and lit windows run along its sides."""
    m = Model(seed=710)
    back, rib = Material(SKIN, 2.0, alpha=0.72), Material(SKIN, 3.0, flecks=0, alpha=0.85)
    throat = Painted(Material(CREAM, 3.0, flecks=0, alpha=0.75), (lambda spot: np.floor(spot.q[..., 0]) % 3 == 0, CREAM.stops[1]))
    lamp = Light(CREAM, 4.0)

    def slab(front, rear, material, **kwargs):
        """A tapered piece. front and rear: z, half width at the bottom and the top, lowest and highest y."""
        def corner(px, py, pz):
            place, low, high, floor, roof = rear if pz else front
            half = high if py else low
            return (half if px else -half, roof if py else floor, place)
        m.hull(corner, material, along=2, **kwargs)

    # Head and trunk. The last number pairs are the lowest and the highest point.
    slab((-46, 3, 5, -3, 5), (-36, 10, 9, -5, 10), back)
    slab((-36, 10, 9, -5, 10), (-16, 14, 11, -6, 14), back, skip=('north',))
    slab((-16, 14, 11, -6, 14), (8, 13, 9, -6, 14), back, skip=('north',))
    slab((-45, 3, 4, -6, -3), (-34, 8, 10, -11, -5), throat)
    slab((-34, 8, 10, -11, -5), (-14, 9, 14, -13, -6), throat, skip=('north',))
    slab((-14, 9, 14, -13, -6), (8, 7, 13, -10, -6), throat, skip=('north',))
    m.hull(lambda a, b, c: ((-1, 1)[a] * (0.4 if b else 1.4), 20 if b and c else 18 if b else 13, (8 if b else 10) if c else (4 if b else -2)), back)
    # The windows, and an eye on each side.
    for side in (1, -1):
        for place, high in ((-14, 5), (-6, 5), (2, 5)):
            m.box((side * 12, high - 2.5, place - 1.8), (side * 14.3, high + 2, place + 1.8), rib)
            m.box((side * 14.3, high - 1.5, place - 0.9), (side * 14.7, high + 1, place + 0.9), lamp)
        m.box((side * 11, -2, -28), (side * 12.8, 0.6, -25.4), Light(STARLIGHT, 3.0))
    # The lamp in its belly shines through.
    m.block((0, 1, -10), (9, 9, 9), lamp, turn=('y', 45))

    for name, side in (('left_fin', -1), ('right_fin', 1)):
        m.part(name, (side * 12, -5, -18))
        m.hull(lambda a, b, c, s=side: (s * (11 + (16 if a else 0)), -5.6 - (3 if a else 0) + (1.6 if b else 0) * (0.5 if a else 1),
                                        -18 + (9 if c else -4) * (0.55 if a else 1) + (12 if a else 0)), back, along=0)

    m.part('loin', (0, 3, 8))
    slab((8, 13, 9, -6, 14), (26, 6, 4.5, -2, 9), back, skip=('north',))
    slab((8, 7, 13, -10, -6), (24, 3, 6, -4, -2), throat, skip=('north',))
    m.part('tail', (0, 3.5, 26), 'loin')
    slab((26, 6, 4.5, -2, 9), (42, 1.8, 1.4, 2, 5), back, skip=('north',))
    m.part('fluke', (0, 3.5, 41), 'tail')
    for side in (1, -1):
        m.hull(lambda a, b, c, s=side: (s * (0.5 + (17 if a else 0)), 2.8 + (1.6 if b else 0) * (0.5 if a else 1),
                                        40 + (11 if c else 0) * (0.5 if a else 1) + (7 if a else 0)), back, along=0)
    return m


def write(out):
    out.mesh('old_figurehead', old_figurehead)
    out.model('item/old_figurehead', old_figurehead, (8, -9, 8), STANDING, True)
    out.mesh('lantern_whale', lantern_whale)
