"""The moving parts of the academy: the four House doors, the Clockwork Stair, the Great Lamp and the water in the Tide-Columns."""
import math

from .color import BRASS, COAL, EMBER, HEATHER, HOUSES, IRON, OAK, SEAGLASS, SILVER, STARLIGHT, VERDIGRIS, WHALEBONE, Ramp
from .creatures import PALE
from .material import Cloth, Glass, Light, Material, Metal, Wood
from .model import Model
from .props import slab
from .sigils import small_emblem
from .sprites import paste, sprite

GOLD, GREEN = Metal(BRASS), Metal(VERDIGRIS)
STAR = Light(STARLIGHT, 3.4)
WATER = Ramp('#1152A3', '#1F78D0', '#38A6F5', '#5FBDFB', '#9ADBFF', '#D8F3FF')
VINE = Ramp('#2A4A1C', '#3A6626', '#4C8230', '#5F9E3A', '#7DBB50', '#A2D676')

# ---------------------------------------------------------------- doors, 3 x 3 blocks around the origin


def kiln_door():
    """Two leaves of black iron with the fire showing through."""
    m = Model(seed=180)
    iron, dark, fire = Metal(IRON), Metal(COAL), Light(EMBER, 3.0)
    for name, side in (('left', -1), ('right', 1)):
        m.part(name, (side * 24, 0, 0))

        def span(a, b, y0, y1, z0, z1, material, **more):
            m.box((min(side * a, side * b), y0, z0), (max(side * a, side * b), y1, z1), material, **more)
        span(0.2, 24, -24, 24, -1.5, 1.5, iron, along='y')
        for y in (-22, 17):
            span(1, 24, y, y + 5, -2.5, 2.5, dark, along='x')
        for y in (-13, -6, 5, 12):
            span(9, 21, y, y + 3, -2, 2, fire)
        span(21, 24, -24, 24, -3, 3, GOLD, along='y')
        for y in (-19.5, 19.5):
            m.block((side * 6, y, 0), (2, 2, 6), GOLD)
        for front in (-1, 1):
            m.block((side * 4, 0, front * 4), (2, 12, 2), GOLD)
            for y in (-5, 5):
                m.block((side * 4, y, front * 2.5), (2, 2, 3), GOLD)
    return m


def briar_door():
    """A thicket of eight thorny vines. The game curls them up to open it."""
    m = Model(seed=181)
    stem, leaf, thorn = Material(VINE, 2.6), Material(HOUSES['briar'].cloth, 3.0), Material(WHALEBONE, 3.0)
    flower, heart = Material(HEATHER, 4.0), Light(STARLIGHT, 3.0)
    for side, word in ((-1, 'left'), (1, 'right')):
        for row in range(4):
            y, depth = -18 + row * 12, 1.8 if (row % 2 == 0) == (side > 0) else -1.8
            m.part(f'{word}_{row}', (side * 25, y, depth))
            reach = 25
            for thick, length in ((6, 18), (4.6, 17), (3.2, 16)):
                m.box((min(side * reach, side * (reach - length)), y - thick / 2, depth - thick / 2),
                      (max(side * reach, side * (reach - length)), y + thick / 2, depth + thick / 2), stem, along='x')
                reach -= length - 1
            for k, (at, up) in enumerate(((17, 1), (8, -1), (0, 1), (-9, -1), (-17, 1))):
                m.block((side * at, y + up * 3.4, depth), (2, 4, 2), thorn, turn=('z', 20 * side * up))
                m.block((side * (at - 4), y - up * 3.6, depth - 1.5 + k % 2 * 3), (6, 1.4, 5), leaf, turn=('z', -24 * side * up))
            for front in (-1, 1):
                m.block((side * (4 if row % 2 else 13), y + 1, depth + front * 3.4), (5, 5, 2), flower, turn=('z', 45))
                m.block((side * (4 if row % 2 else 13), y + 1, depth + front * 4.4), (2, 2, 1.4), heart)
    return m


def comet_door():
    """Four panels of night sky behind an astrolabe that has to turn before they part."""
    m = Model(seed=182)
    night, trim = Material(HOUSES['comet'].cloth, 2.2), Metal(HOUSES['comet'].trim)
    for number, (sx, sy) in enumerate(((-1, 1), (1, 1), (1, -1), (-1, -1))):
        m.part(f'panel_{number}', (0, 0, 0))

        def quarter(x0, x1, y0, y1, z0, z1, material, **more):
            m.box((min(sx * x0, sx * x1), min(sy * y0, sy * y1), z0), (max(sx * x0, sx * x1), max(sy * y0, sy * y1), z1), material, **more)
        quarter(0.1, 24, 0.1, 24, -1.5, 1.5, night)
        quarter(0.1, 24, 0.1, 1.6, -2.2, 2.2, trim, along='x')
        quarter(0.1, 1.6, 1.6, 24, -2.2, 2.2, trim, along='y')
        quarter(22, 24, 1.6, 24, -2.2, 2.2, trim, along='y')
        quarter(1.6, 22, 22, 24, -2.2, 2.2, trim, along='x')
        for x, y, size in ((17, 6, 2), (12, 18, 1.4), (19, 17, 2.4), (6, 20, 1.6), (20, 11, 1.2)):
            m.block((sx * x, sy * y, 0), (size, size, 4), STAR, turn=('z', 45))
    for name, radius, width, metal in (('outer', 16, 2.4, GOLD), ('inner', 10.5, 1.8, Metal(SILVER))):
        m.part(name, (0, 0, 0))
        for z0, z1 in ((-4, -2.3), (2.3, 4)):
            m.ring('z', (0, 0, 0), radius, width, z0, z1, metal)
        for k in range(4):
            spot = {'turn': ('z', k * 90 + (0 if name == 'outer' else 45)), 'about': (0, 0, 0)}
            m.block((0, radius - width / 2, 0), (3.4, 3.4, 9.4), STAR if name == 'inner' and k == 0 else GOLD, **spot)
    m.part('star', (0, 0, 0))
    for angle in (0, 45):
        m.block((0, 0, 0), (8, 8, 10), STAR, turn=('z', angle))
    return m


def tide_door():
    """A brass pipe that lets water fall. The game slides the streams aside and lets the foam run down."""
    m = Model(seed=183)
    water, foam = Glass(WATER, 0.62, 0.85, 3.0), Light(PALE, 4.0)
    m.rod('x', (0, 22, 0), 3.4, -24, 24, GOLD)
    for x in (-21, -7, 7, 21):
        m.rod('x', (x, 22, 0), 4.4, x - 1.5, x + 1.5, GREEN)
    m.box((-24, -24, -4), (24, -22, 4), GOLD, along='x')
    m.box((-23, -22.4, -3), (23, -21.6, 3), Light(WATER, 3.6))
    for number in range(8):
        middle = (number - 3.5) * 6
        m.part(f'stream_{number}', (middle, 0, 0))
        thick = 2.4 if number % 2 else 1.8
        m.box((middle - 3, -22, -thick), (middle + 3, 19, thick), water, skip=('up', 'down'))
    for number in range(8):
        middle = (number - 3.5) * 6
        m.part(f'foam_{number}', (middle, 0, 0))
        for k in range(4):
            wide = (2, 1.4, 2.6, 1.8)[(k + number) % 4]
            m.block((middle + (number * 5 % 3 - 1), -18 + k * 12, 0), (wide, 6, 5.4), foam)
    return m


# ---------------------------------------------------------------- the Clockwork Stair

INNER, OUTER, RISE = 56, 152, 96
TREADS = 24


def stair_flight(outwards):
    """One flight that leads to the front, from the shaft in the middle to the galleries. It climbs outwards or inwards."""
    m = Model(seed=190)
    wood, runner = Wood(OAK), Cloth(SEAGLASS, 2.4)
    tread = (OUTER - INNER) / TREADS

    def height(z):
        share = (-z - INNER) / (OUTER - INNER)
        return RISE * (share if outwards else 1 - share)
    m.part('steps', (0, 0, 0))
    for k in range(TREADS):
        front = -INNER - (k + 1) * tread
        top = height(front + tread / 2)
        m.box((-19, top - 3, front), (19, top, front + tread + 0.6), wood, along='x')
        m.box((-10, top, front), (10, top + 0.4, front + tread + 0.6), runner, skip=('down',))
    middle, length = (-(INNER + OUTER) / 2, RISE / 2), RISE * math.sqrt(2)
    lean = 45 if outwards else -45
    for side in (-20.5, 20.5):
        m.block((side, middle[1] - 5, middle[0]), (4, 8, length + 4), GOLD, turn=('x', lean), along='z')
        m.block((side, middle[1] + 16, middle[0]), (3, 3, length - 4), GOLD, turn=('x', lean), along='z')
        for k in range(1, 8):
            z = -INNER - k * 12
            m.box((side - 1, height(z) - 4, z - 1), (side + 1, height(z) + 16, z + 1), GREEN, along='y')
        for z in (-INNER + 1, -OUTER - 1):
            foot = height(max(-OUTER, min(-INNER, z)))
            m.box((side - 2.5, foot - 6, z - 2.5), (side + 2.5, foot + 19, z + 2.5), wood, along='y')
            m.box((side - 3, foot + 19, z - 3), (side + 3, foot + 20.5, z + 3), GOLD)
            m.box((side - 2, foot + 20.5, z - 2), (side + 2, foot + 26, z + 2), STAR)
            m.box((side - 2.6, foot + 26, z - 2.6), (side + 2.6, foot + 27.5, z + 2.6), GOLD)
    # The arm that carries it, and the cogwheel on the shaft that turns it.
    m.part('gear', (0, 0, 0))
    hub = height(-INNER) - 14
    m.ring('y', (0, hub, 0), 32, 7, hub - 3, hub + 3, GOLD)
    for k in range(12):
        m.block((0, hub, 33), (6, 5, 5), GREEN, turn=('y', k * 30), about=(0, hub, 0))
    for side in (-14, 14):
        m.box((side - 2, hub - 2, -INNER - 6), (side + 2, hub + 2, -24), GOLD, along='z')
    return m


def stair_rail():
    """A piece of railing, one block long. It faces the front."""
    m = Model(seed=191)
    m.box((-8, 0, -1), (8, 1.5, 1), GREEN, along='x')
    m.box((-8, 13.5, -1.5), (8, 16, 1.5), GOLD, along='x')
    for x in (-6, -2, 2, 6):
        m.box((x - 0.75, 1.5, -0.75), (x + 0.75, 13.5, 0.75), GREEN if x in (-2, 2) else GOLD, along='y')
    return m


def clockwork_stair():
    """The works at the foot of the shaft."""
    m = Model(seed=192)
    slab(m, 7.5, 0, 3, GREEN)
    slab(m, 5, 3, 5, GOLD)
    m.ring('y', (8, 8, 8), 7, 2, 7, 9, GOLD)
    for angle in (-45, -22.5, 0, 22.5):
        turn = {'turn': ('y', angle), 'about': (8, 8, 8)} if angle else {}
        for z in (1, 15):
            m.block((8, 8, z), (2, 2, 2), GOLD, **turn)
    slab(m, 2, 5, 14, Metal(SILVER))
    slab(m, 5, 14, 16, GREEN)
    return m


# ---------------------------------------------------------------- the Great Lamp

def lamp_stand():
    """What the block model shows. Everything above it turns."""
    m = Model(seed=193)
    slab(m, 8, 0, 3, GREEN)
    slab(m, 5, 3, 12, GOLD)
    for side in ('x', 'z'):
        at = {'x': ((2, 5, 6.5), (14, 10, 9.5)), 'z': ((6.5, 5, 2), (9.5, 10, 14))}[side]
        m.box(*at, GREEN)
    slab(m, 7, 12, 15, GOLD)
    slab(m, 6, 15, 16, GREEN)
    return m


def great_lamp():
    m = Model(seed=194)
    m.part('cage', (0, 0, 0))
    lens = Glass(STARLIGHT, 0.2, 0.7, 4.2)
    m.ring('y', (0, 0, 0), 20, 5, 16, 19, GOLD)
    m.ring('y', (0, 0, 0), 20, 5, 55, 58, GOLD)
    for k in range(8):
        turn = {'turn': ('y', k * 45), 'about': (0, 0, 0)}
        corner = {'turn': ('y', (k + 0.5) * 45), 'about': (0, 0, 0)}
        m.box((-6.5, 19, -18.4), (6.5, 55, -17.4), lens, **turn)
        m.box((-1.5, 19, -21.5), (1.5, 55, -18.5), GOLD, along='y', **corner)
        if k % 4 == 0:
            # A thick eye of glass on two sides, where the beams come from.
            for radius, reach, material in ((8, 1.0, GOLD), (6, 2.0, Light(STARLIGHT, 3.0)), (3, 3.0, Light(PALE, 5.0))):
                for angle in (0, 45):
                    m.block((0, 37, -19 - reach / 2), (radius * 2 * 0.93, radius * 0.77, reach + 0.2 * angle / 45), material, **turn)
                    m.block((0, 37, -19 - reach / 2), (radius * 0.77, radius * 2 * 0.93, reach + 0.2 * angle / 45), material, **turn)
                    break
                m.block((0, 37, -19 - reach / 2), (radius * 1.4, radius * 1.4, reach + 0.1), material, **turn)
    m.cone((0, 58, 0), (0, 70, 0), 22, 4, GREEN)
    m.block((0, 72, 0), (6, 6, 6), GOLD, turn=('y', 45))
    m.part('star', (0, 37, 0))
    m.block((0, 37, 0), (12, 12, 12), STAR)
    m.part('spark', (0, 37, 0))
    m.block((0, 37, 0), (11, 11, 11), Light(PALE, 5.0), turn=('y', 45))
    return m


def tide_water():
    """One block of a House's points, dyed by the game."""
    m = Model(seed=195)
    m.part('water', (0, 0, 0))
    m.box((-3.9, 0, -3.9), (3.9, 16, 3.9), Light(PALE, 3.6), skip=('down',))
    m.part('surface', (0, 0, 0))
    m.box((-3.9, -0.6, -3.9), (3.9, 0.8, 3.9), Light(PALE, 5.0))
    return m


# ---------------------------------------------------------------- icons

DOOR = '''
    ................
    ....aaaaaaaa....
    ...aeddddddca...
    ..aed443333dca..
    ..ad44333332ca..
    ..ad43333332ca..
    ..ad43333332ca..
    ..ad43333332ca..
    ..ad43333332ca..
    ..ad43333332ca..
    ..ad43333332ca..
    ..ad43333332ca..
    ..ad43333322ca..
    ..ad33333221ca..
    ..aaaaaaaaaaaa..
    ................'''


def door_icon(house):
    look = HOUSES[house]
    return paste(sprite(DOOR, look.cloth, BRASS), small_emblem(house), 4, 4)


DOORS = {'kiln': kiln_door, 'briar': briar_door, 'comet': comet_door, 'tide': tide_door}


def blocks(b):
    """Everything of this file. Doors have no block model, only a picture that broken pieces take their colour from."""
    for house, build in DOORS.items():
        name = f'{house}_door'
        b.out.mesh(name, build)
        b.out.json(f'models/block/{name}', {'textures': {'particle': f'wizardingcraft:item/{name}'}})
        b.state(name, {'': {'model': f'wizardingcraft:block/{name}'}})
    b.out.mesh('flight_outwards', stair_flight, (True,))
    b.out.mesh('flight_inwards', stair_flight, (False,))
    b.out.mesh('stair_rail', stair_rail)
    b.out.mesh('great_lamp', great_lamp)
    b.out.mesh('tide_water', tide_water)
    b.facing('clockwork_stair', clockwork_stair)
    b.single('great_lamp', lamp_stand)
