"""The keepers of Skerrywick: people with a trade, each made of a few boxes that the client moves."""
import numpy as np

from .color import BRASS, COAL, COPPER, DRIFTWOOD, HEATHER, LEATHER, OAK, SEAGLASS, SILVER, VERDIGRIS, Ramp
from .creatures import COAT
from .material import Cloth, Glass, Material, Metal, Painted, Straw, Wood
from .model import Model

GOLD = Metal(BRASS)
FAIR = Ramp('#8A5A3C', '#B07A54', '#D09C74', '#E8BA92', '#F6D0AC', '#FDE6CC')
TAN = Ramp('#5E3A24', '#7E5234', '#A06E48', '#C08C60', '#D8A87C', '#ECC8A0')
RUDDY = Ramp('#8C4E3A', '#B06A50', '#D28C6C', '#EAAC8C', '#F8C8AA', '#FFDFCA')
MOSS = Ramp('#24481E', '#35662B', '#4C8A3C', '#67AC50', '#8ACA6C', '#B4E494')
RUSSET = Ramp('#4E2016', '#6E3020', '#92432C', '#B45C3C', '#CE7C58', '#E6A684')
SCARF = Ramp('#6E1420', '#981E2C', '#C42E3C', '#E04A50', '#F07872', '#FCAEA2')
GINGER = Ramp('#6E2A0C', '#984012', '#C25A1C', '#E0782E', '#F2984C', '#FFC07C')
LINEN = Ramp('#8C8474', '#B0A894', '#CEC6B0', '#E6E0CC', '#F6F2E4', '#FFFFFF')
NIGHT = Ramp('#120E14', '#1E1820', '#2C242E', '#3E3440', '#564A58', '#786C7A')
TROUSERS = Ramp('#2E241C', '#44362A', '#5C4A3A', '#76604C', '#927A62', '#B09A80')


def _front(columns, rows):
    """Texels of the front of a head, counted from its upper left corner."""
    def shows(spot):
        left, _, top, _ = spot.edge
        return (spot.m[2] < -0.7) & np.isin(left, columns) & np.isin(top, rows)
    return shows


def _face(skin, iris, lips):
    return Painted(Material(skin, 3.4, flecks=0.05), (_front((1, 6), (4,)), '#FFFFFF'), (_front((2, 5), (4,)), iris), (_front((3, 4), (6,)), lips),
                   (_front((0, 7), (5,)), skin.stops[2]))


def _both(m, lo, hi, material, **kwargs):
    """The same box on both sides of the middle."""
    for side in (1, -1):
        m.box((side * lo[0], lo[1], lo[2]), (side * hi[0], hi[1], hi[2]), material, **kwargs)


def _arms(m, sleeve, forearm, hand, reach=4.0, wide=1.9):
    """Two arms that bend at the elbow. What a hand holds is added by whoever calls this."""
    for name, side in (('right', 1), ('left', -1)):
        x = side * (reach + wide)
        m.part(f'{name}_arm', (side * (reach + 1), 22, 0), 'body')
        m.box((x - wide, 17, -wide), (x + wide, 23.6, wide), sleeve, along='y')
        m.part(f'{name}_hand', (x, 17.4, 0), f'{name}_arm')
        m.box((x - wide + 0.15, 13, -wide + 0.15), (x + wide - 0.15, 17.6, wide - 0.15), forearm, along='y')
        m.box((x - wide + 0.35, 11.6, -wide + 0.35), (x + wide - 0.35, 13.2, wide - 0.35), hand)


def maren_oake():
    """The wandwright: silver hair with a wand through the bun, half a workshop in the pocket of the apron."""
    m = Model(seed=810)
    skirt, wool, apron, hair = Cloth(RUSSET), Cloth(MOSS), Wood(LEATHER, grain=0.3), Wood(SILVER, grain=0.8, edge=0.0)
    m.part('skirt', (0, 0, 0))
    _both(m, (0.8, 0, -4.8), (3.4, 1.6, -3.0), Wood(LEATHER, grain=0.2))
    m.box((-5.2, 0, -3.6), (5.2, 3, 3.6), skirt, along='y')
    m.box((-4.8, 3, -3.2), (4.8, 8, 3.2), skirt, along='y')
    m.box((-4.3, 8, -2.7), (4.3, 12, 2.7), skirt, along='y')
    m.box((-3.4, 3.4, -3.9), (3.4, 12, -3.1), apron)
    m.part('body', (0, 12, 0))
    m.box((-4, 12, -2.3), (4, 24, 2.3), wool)
    m.box((-4.2, 11.6, -2.6), (4.2, 12.8, 2.6), apron)
    m.box((-2.8, 12, -3.0), (2.8, 19.5, -2.3), apron)
    m.box((-2.5, 13, -3.8), (2.5, 16, -3.0), apron)
    for k, wood in enumerate((DRIFTWOOD, OAK, COAL)):
        x = -1.6 + 1.6 * k
        m.box((x - 0.45, 15, -3.7), (x + 0.45, 20 - k % 2, -3.05), Wood(wood), along='y')
    m.box((-1.8, 22.6, -2.7), (1.8, 24.2, -1.4), Cloth(LINEN))
    _both(m, (2.2, 14, -2.7), (3.0, 24.2, -2.2), Cloth(HEATHER))
    m.part('head', (0, 24, 0), 'body')
    m.box((-4, 24, -4), (4, 32, 4), _face(FAIR, '#4C7A3A', '#C77A66'))
    m.box((-0.7, 26.2, -4.9), (0.7, 27.7, -4), Material(FAIR, 3.6, flecks=0))
    for side in (1, -1):
        for lo, hi in (((0.7, 28.9), (3.5, 29.4)), ((0.7, 26.6), (3.5, 27.1)), ((0.7, 27.1), (1.2, 28.9)), ((3.0, 27.1), (3.5, 28.9))):
            m.box((side * lo[0], lo[1], -4.7), (side * hi[0], hi[1], -4.25), GOLD)
    m.box((-0.7, 28.2, -4.7), (0.7, 28.7, -4.3), GOLD)
    m.box((-4.4, 30, -4.4), (4.4, 32.6, 4.4), hair)
    m.box((-4.4, 25, 1.4), (4.4, 30, 4.4), hair, along='y')
    _both(m, (3.8, 27, -2.6), (4.5, 30, 1.4), hair, along='y')
    m.box((-2.3, 31.8, 0.6), (2.3, 35.4, 4.8), hair)
    m.box((-5.4, 33.2, 2.4), (5.4, 34, 3.2), Wood(DRIFTWOOD), turn=('z', 22.5), about=(0, 33.6, 2.8), along='x')
    _arms(m, wool, wool, Material(FAIR, 3.4, flecks=0.05), 3.6, 1.7)
    m.part('wand', (5.3, 12.2, 0), 'right_hand')
    m.box((4.7, 11.6, -9), (5.9, 12.8, 1.4), Wood(DRIFTWOOD), along='z')
    m.box((4.5, 11.4, -0.6), (6.1, 13, 2.8), Wood(OAK), along='z')
    m.box((4.5, 11.4, -1.2), (6.1, 13, -0.6), GOLD)
    m.part('cloth', (-5.3, 12, 0), 'left_hand')
    m.box((-6.9, 10.4, -1.6), (-3.7, 12.2, 1.6), Cloth(SCARF))
    return m


def ysolde_gannet():
    """The captain: sea boots, a blue coat with brass buttons, and a gannet's feather on the hat."""
    m = Model(seed=820)
    coat, boots, braid = Cloth(COAT), Wood(COAL, grain=0.2), Wood(NIGHT, grain=0.8, edge=0.0)
    for name, side in (('right_leg', 1), ('left_leg', -1)):
        m.part(name, (side * 2, 12, 0))
        x = side * 2.1
        m.box((x - 1.9, 6, -1.9), (x + 1.9, 12, 1.9), Cloth(LINEN))
        m.box((x - 2.1, 0, -2.1), (x + 2.1, 7, 2.1), boots)
        m.box((x - 2.1, 0, -3.4), (x + 2.1, 2.2, -2.1), boots)
        m.box((x - 2.5, 6.4, -2.5), (x + 2.5, 8, 2.5), Wood(LEATHER, grain=0.2))
    m.part('body', (0, 12, 0))
    m.box((-4.3, 12, -2.4), (4.3, 24, 2.4), coat)
    m.box((-4.9, 5.4, 0.2), (4.9, 12.4, 3.2), coat, along='y')
    _both(m, (1.4, 5.4, -3.0), (4.9, 12.4, 0.2), coat, along='y')
    m.box((-4.5, 11.6, -2.7), (4.5, 13.2, 2.7), Wood(LEATHER, grain=0.2))
    m.box((-1, 11.4, -3.1), (1, 13.4, -2.6), GOLD)
    for y in (15, 17.6, 20.2):
        _both(m, (1.2, y, -2.8), (2.2, y + 1, -2.3), GOLD)
    m.box((-0.5, 13.2, -2.5), (0.5, 22, -2.35), Cloth(LINEN))
    m.box((-3.4, 22, -3.1), (3.4, 25, 3.1), Cloth(SCARF))
    m.box((0.6, 16.5, -3.6), (2.8, 23, -2.9), Cloth(SCARF), along='y')
    for side in (1, -1):
        m.box((side * 3.6, 23, -2.6), (side * 6.6, 24.4, 2.6), GOLD)
    m.part('head', (0, 24, 0), 'body')
    m.box((-4, 24, -4), (4, 32, 4), _face(TAN, '#2C6FB0', '#9A4E3E'))
    m.box((-0.8, 26, -5), (0.8, 27.8, -4), Material(TAN, 3.6, flecks=0))
    m.box((-4.4, 25.5, 0.6), (4.4, 31, 4.4), braid, along='y')
    _both(m, (3.7, 28, -3), (4.4, 31, 0.8), braid, along='y')
    m.box((-1.4, 15, 4), (1.4, 26, 6.2), braid, along='y')
    m.box((-1.7, 16.4, 3.8), (1.7, 17.6, 6.4), Cloth(SCARF))
    m.box((4.0, 25.6, -0.6), (4.8, 27.2, 0.4), GOLD)
    m.box((-6.6, 30.6, -6), (6.6, 31.8, 6), coat)
    m.box((-4.4, 31.8, -4.4), (4.4, 35.2, 4.4), coat)
    m.box((-4.6, 31.8, -4.6), (4.6, 33, 4.6), GOLD)
    m.box((4.4, 32, -1), (5.2, 39, 1.6), Cloth(LINEN), turn=('x', -22.5), about=(4.8, 32, 0), along='y')
    m.box((4.35, 39, -1), (5.25, 41, 1.4), braid, turn=('x', -22.5), about=(4.8, 32, 0), along='y')
    _arms(m, coat, coat, Material(TAN, 3.4, flecks=0.05), 4.2, 1.9)
    _both(m, (4.0, 13.2, -2.1), (8.2, 14.6, 2.1), GOLD)
    # Her broom, which she never puts down.
    m.part('broom', (6.1, 12.4, 0), 'right_hand')
    m.rod('y', (6.1, 0), 0.7, 0.4, 25, Wood(DRIFTWOOD))
    m.box((4.8, 24.4, -1.3), (7.4, 26.4, 1.3), GOLD)
    m.box((4.0, 26.4, -2.1), (8.2, 32, 2.1), Straw(HEATHER), along='y')
    m.box((4.4, 32, -1.7), (7.8, 35.6, 1.7), Straw(HEATHER), along='y')
    return m


def _stains(spot):
    return spot.some(0.1)


def _spills(spot):
    return spot.some(0.07) & (spot.edge[2] > 3)


def tobiah_fenn():
    """The master of the stillroom: a great red beard, goggles on a bald head, and a ladle that has seen everything."""
    m = Model(seed=830)
    shirt, beard = Cloth(LINEN), Wood(GINGER, grain=1.0, edge=0.0)
    apron = Painted(Wood(LEATHER, grain=0.25), (_stains, VERDIGRIS.stops[3]), (_spills, '#8A4FD0'))
    for name, side in (('right_leg', 1), ('left_leg', -1)):
        m.part(name, (side * 2.6, 11, 0))
        x = side * 2.7
        m.box((x - 2.2, 3, -2.2), (x + 2.2, 11, 2.2), Cloth(TROUSERS))
        m.box((x - 2.4, 0, -2.4), (x + 2.4, 4, 2.4), Wood(LEATHER, grain=0.2))
        m.box((x - 2.4, 0, -3.8), (x + 2.4, 2.2, -2.4), Wood(LEATHER, grain=0.2))
    m.part('body', (0, 11, 0))
    m.box((-5.6, 10.6, -3.8), (5.6, 19.6, 3.6), shirt)
    m.box((-5.0, 19.6, -3.0), (5.0, 24, 3.0), shirt)
    m.box((-4.8, 4.4, -4.5), (4.8, 18.6, -3.7), apron)
    m.box((-5.9, 12.4, -4.1), (5.9, 13.8, 3.9), Wood(LEATHER, grain=0.2))
    _both(m, (2.6, 18.4, -4.0), (3.8, 24.3, -2.9), Wood(LEATHER, grain=0.2))
    m.part('head', (0, 24, 0), 'body')
    m.box((-4, 24, -4), (4, 32, 4), _face(RUDDY, '#3C6E8C', '#A8523E'))
    m.box((-1, 26, -5.4), (1, 28, -4), Material(RUDDY, 4.2, flecks=0))
    _both(m, (4, 26.6, -1), (4.9, 29, 1.2), Material(RUDDY, 3.4, flecks=0))
    m.box((-4.5, 21, -5.4), (4.5, 26.2, -2.4), beard, along='y')
    m.box((-3.2, 18.6, -5.0), (3.2, 21, -3), beard, along='y')
    m.box((-3.2, 25.4, -5.6), (3.2, 26.8, -4.0), beard)
    _both(m, (3.6, 25, -3), (4.6, 30, 3.8), beard, along='y')
    m.box((-4.5, 24.6, 3.4), (4.5, 29.6, 4.6), beard, along='y')
    m.box((-4.3, 29.4, -4.3), (4.3, 30.8, 4.3), Wood(LEATHER, grain=0.2))
    for side in (1, -1):
        m.box((side * 0.5, 28.9, -5.6), (side * 3.7, 31.7, -4.1), Metal(COPPER))
        m.box((side * 1.1, 29.4, -5.9), (side * 3.1, 31.2, -5.4), Glass(SEAGLASS, 0.85, 1.0, 4.0))
    _arms(m, shirt, Material(RUDDY, 3.4, flecks=0.05), Material(RUDDY, 3.6, flecks=0.05), 5.0, 2.1)
    _both(m, (5.0, 16.6, -2.4), (9.2, 18, 2.4), shirt)
    m.part('ladle', (7.1, 12.2, 0), 'right_hand')
    m.box((6.6, 11.8, -12), (7.6, 12.8, 3), Wood(OAK), along='z')
    m.box((5.4, 9.6, -15.4), (8.8, 12.8, -12), Metal(COPPER))
    return m


def write(out):
    out.mesh('maren_oake', maren_oake)
    out.mesh('ysolde_gannet', ysolde_gannet)
    out.mesh('tobiah_fenn', tobiah_fenn)
