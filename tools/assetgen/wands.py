"""The four wands. The tip points to -z, so in the hand they point where the player looks."""
from .color import ASHWOOD, BLACKTHORN, BRASS, COAL, DRIFTWOOD, EMBER, IRON, LEATHER, ROPE, SEAGLASS, SILVER, STARLIGHT, VERDIGRIS, WHALEBONE, Ramp
from .material import Coal, Light, Material, Metal, Painted, Picture, Rope, Wood
from .model import Model
from .sprites import sprite

MOONSTONE = Ramp('#3C5CB4', '#6E94E4', '#A5C6FA', '#D3E8FF', '#F2F9FF', '#FFFFFF')
PETREL = Ramp('#1E2A44', '#33456B', '#4E6796', '#7590C0', '#A9C0E2', '#F2F7FF')
NIGHT = Ramp('#0E1450', '#1B2683', '#2C40C0', '#4A66EE', '#8FA6FF', '#DCE4FF')

FEATHER = '''
    ..122333..
    0122233355
    5555555544
    0112222333
    ..011222..'''


def bar(m, z0, z1, thick, material, x=8.0, y=8.0, **turn):
    """A square bar along the wand."""
    m.box((x - thick / 2, y - thick / 2, z0), (x + thick / 2, y + thick / 2, z1), material, along='z', **turn)


def driftwood():
    """Bleached wood that steps up along its length, a rope grip and a storm-petrel feather."""
    m = Model(seed=11)
    wood, copper = Wood(DRIFTWOOD), Metal(VERDIGRIS)
    bar(m, 22, 24, 4, wood)
    bar(m, 14, 22, 3, Rope(ROPE))
    bar(m, 12, 14, 4, copper)
    bar(m, 5, 12, 3, wood)
    bar(m, -1, 6, 3, wood, y=9)
    bar(m, -6, 0, 2, wood, y=9.5)
    bar(m, -7, -5, 3, copper, y=9.5)
    bar(m, -9, -7, 2, Light(SEAGLASS), y=9.5, turn=('z', 45))
    m.box((10, 5.5, 13), (10, 10.5, 23), Picture(sprite(FEATHER, PETREL, size=None)), turn=('y', 22.5), about=(10, 8, 13), only=('east', 'west'))
    m.tip = (8, 9.5, -9)
    return m


def ashwood():
    """Straight and pale, with silver rings, a crescent moon for a pommel and a moonstone tip."""
    m = Model(seed=12)
    wood, silver, stone = Wood(ASHWOOD), Metal(SILVER), Light(MOONSTONE)
    m.ring('x', (8, 25), 4, 1.6, 7, 9, silver, parts=(0, 4, 5, 6, 7))
    m.block((8, 8, 25), (2, 2, 2), stone, turn=('x', 45))
    bar(m, 12, 21, 3, Wood(ASHWOOD, 2.0))
    bar(m, 11, 12, 4, silver)
    bar(m, 2, 11, 2, wood)
    bar(m, 1, 2, 3, silver)
    bar(m, -6, 1, 2, wood)
    bar(m, -7, -6, 3, silver)
    bar(m, -9, -7, 2, stone, turn=('z', 45))
    m.tip = (8, 8, -9)
    return m


def blackthorn():
    """Dark and crooked, with thorns, a leather grip and a live coal at the end."""
    m = Model(seed=13)
    wood, iron = Wood(BLACKTHORN), Metal(IRON)
    bar(m, 22, 25, 3, Coal(COAL, EMBER, 0.62))
    bar(m, 21, 22, 4, iron)
    bar(m, 13, 21, 3, Rope(LEATHER))
    bar(m, 12, 13, 4, iron)
    bar(m, 6, 12, 3, wood)
    bar(m, 0, 7, 2.5, wood, turn=('x', 22.5), about=(8, 8, 7))
    bar(m, -5, 1, 2.5, wood, y=10.7)
    bar(m, -10, -4, 2, wood, y=10.7, turn=('x', -22.5), about=(8, 10.7, -4))
    m.block((8, 11, 7), (1, 4, 1), wood, turn=('x', 45), about=(8, 9, 7))
    m.block((5.6, 10.7, -1), (4, 1, 1), wood, turn=('y', 45), about=(7, 10.7, -1))
    m.block((10.4, 9.4, 3), (4, 1, 1), wood, turn=('y', -45), about=(9, 9.4, 3))
    bar(m, -12, -10, 1.6, Light(EMBER), y=10.7, turn=('x', -22.5), about=(8, 10.7, -4))
    m.tip = (8, 7.8, -11)
    return m


def lodestar():
    """Whalebone and gold, with a fallen star floating between four gold claws."""
    m = Model(seed=14)
    bone, gold = Wood(WHALEBONE, grain=0.6), Metal(BRASS)
    band = Painted(Material(NIGHT, flecks=0), (lambda s: (s.edge[0] + s.edge[2] * 2) % 5 == 2, '#FFE97F'))
    m.block((8, 8, 24), (3, 3, 3), gold, turn=('z', 45))
    m.block((8, 8, 24), (3, 3, 3), gold)
    bar(m, 18, 22.5, 3, bone)
    bar(m, 17, 18, 4, gold)
    bar(m, 13, 17, 3, band)
    bar(m, 12, 13, 4, gold)
    bar(m, 3, 12, 2, bone)
    bar(m, 2, 3, 3, gold)
    bar(m, -5, 2, 2, bone)
    bar(m, -6, -5, 4, gold)
    for dx, dy in ((1, 0), (-1, 0), (0, 1), (0, -1)):
        m.block((8 + dx * 2.5, 8 + dy * 2.5, -8), (1, 1, 4), gold, turn=('y', -22.5 * dx) if dx else ('x', 22.5 * dy), about=(8 + dx * 2, 8 + dy * 2, -6), along='z')
    star = Light(STARLIGHT)
    m.block((8, 8, -9), (2.4, 2.4, 2.4), star, turn=('z', 45))
    m.block((8, 8, -9), (2.4, 2.4, 2.4), star, turn=('x', 45))
    m.tip = (8, 8, -10.5)
    return m


WANDS = {'driftwood_wand': driftwood, 'ashwood_wand': ashwood, 'blackthorn_wand': blackthorn, 'lodestar_wand': lodestar}
