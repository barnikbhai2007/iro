"""Things that move or are too big for a block model: goal gates and banners. They use our own mesh format."""
import math

import numpy as np

from .color import BRASS, EMBER, HOUSES, SEAGLASS, STARLIGHT, VERDIGRIS
from .material import Glass, Light, Metal
from .model import Model
from .sigils import emblem
from .sprites import paste, picture

GOLD, GREEN = Metal(BRASS), Metal(VERDIGRIS)

# Half the opening of each gate, in blocks. The match code uses the same numbers.
GATES = {'low_gate': 2.5, 'middle_gate': 2.0, 'crown_gate': 1.5}


def gate(radius, crown):
    """An eight-sided goal ring that stands on the mast. The middle of its foot is at the origin."""
    m = Model(seed=round(radius * 100))
    inner, thick = radius * 16, 6
    middle = (0, inner + thick, 0)
    side = 2 * (inner + thick) * math.tan(math.pi / 8)
    lamp = Light(STARLIGHT, 3.0)
    for k in range(8):
        turn = {'turn': ('z', k * 45), 'about': middle}
        # A green rail, a line of light along its inside, and a gold joint with a lamp at its end.
        m.block((0, middle[1] + inner + thick / 2, 0), (side - 8, thick, thick), GREEN, along='x', **turn)
        m.block((0, middle[1] + inner - 0.5, 0), (side - 12, 1, 2), lamp, along='x', **turn)
        joint = {'turn': ('z', (k + 0.5) * 45), 'about': middle}
        reach = (inner + thick / 2) / math.cos(math.pi / 8)
        m.block((0, middle[1] + reach, 0), (8, 8, 8), GOLD, **joint)
        m.block((0, middle[1] + reach + 5, 0), (3, 2, 3), lamp, **joint)
    m.box((-5, 0, -5), (5, 2, 5), GOLD)
    top = middle[1] + inner + thick
    if crown:
        m.box((-4, top, -4), (4, top + 2, 4), GOLD)
        m.box((-3, top + 2, -3), (3, top + 10, 3), Glass(SEAGLASS, 0.3, 0.8, 4.0))
        m.box((-1.5, top + 3, -1.5), (1.5, top + 8, 1.5), Light(EMBER, 3.0))
        m.box((-4, top + 10, -4), (4, top + 12, 4), GREEN)
        m.box((-2, top + 12, -2), (2, top + 14, 2), GREEN)
        m.box((-1, top + 14, -1), (1, top + 18, 1), GOLD, along='y')
    else:
        # A collar carries the next piece of the mast.
        m.box((-5, top - 1, -5), (5, top + 4, 5), GOLD)
    return m


def banner_pole(house):
    """The rail a banner hangs from, held off the wall (south) by a bracket. The origin is the middle of the rail."""
    m = Model(seed=170)
    trim = Metal(HOUSES[house].trim)
    m.box((-14, -1, -1), (14, 1, 1), GOLD, along='x')
    for side in (1, -1):
        m.block((side * 15.5, 0, 0), (3, 4, 4), trim)
        m.block((side * 9, 0, 2.8), (2, 2, 3.6), GOLD, along='z')
        m.block((side * 9, 0, 4.1), (4, 6, 1), GOLD, along='y')
    return m


CLOTH_SIZE = (24, 52)


def banner_cloth(house):
    """A House's long banner: plain cloth with a border, the House's animal and a swallow's tail."""
    look = HOUSES[house]
    wide, high = CLOTH_SIZE
    y, x = np.mgrid[0:high, 0:wide]
    from_side = np.minimum(x, wide - 1 - x)
    foot = high - 1 - np.maximum(0, from_side - 3)
    tones = np.where(x < wide / 2, 3, 2)
    color = look.cloth.stops[tones]

    def trim(where, tone):
        color[where] = look.trim.stops[tone]

    trim((from_side == 1) & (y < foot - 1), 3)
    trim(np.isin(foot - y, (1, 2)) & (from_side > 0), 3)
    trim(np.isin(y, (4, 26)) & (from_side > 1), 3)
    trim(np.isin(y, (5, 27)) & (from_side > 1), 2)
    # Three rows of small studs below the animal.
    for row, middles in ((32, (8, 16)), (37, (12,)), (42, (8, 16))):
        for middle in middles:
            spread = np.abs(x + 0.5 - middle) + np.abs(y - row)
            trim(spread < 2, 3)
            trim(spread < 1, 4)
    edge = (from_side == 0) | (y == foot)
    color[edge] = look.cloth.stops[0]
    color[y == 0] = look.cloth.stops[1]
    cloth = picture(np.dstack([color, (y <= foot) * 1.0]))
    return paste(cloth, emblem(house), 4, 8)
