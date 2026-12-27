"""Faces and flying clothes for the computer players, on the same 64 x 64 sheet that the game's own players have."""
import numpy as np
from PIL import Image

from .color import BRASS, HOUSES, LEATHER, SEAGLASS, WHALEBONE, Ramp

# The dark cloth that goes with every House.
NIGHT = Ramp('#151824', '#212638', '#303750', '#424B6A', '#5B6688', '#818DAE')

# Where the net of each box starts on the sheet, and its width, height and depth.
HEAD, HAT = (0, 0, 8, 8, 8), (32, 0, 8, 8, 8)
BODY, JACKET = (16, 16, 8, 12, 4), (16, 32, 8, 12, 4)
ARMS = ((40, 16, 4, 12, 4), (32, 48, 4, 12, 4))
SLEEVES = ((40, 32, 4, 12, 4), (48, 48, 4, 12, 4))
LEGS = ((0, 16, 4, 12, 4), (16, 48, 4, 12, 4))

BREECHES = Ramp('#8F7F5C', '#B8A67C', '#D8C79C', '#EEE0B9', '#FAF1D4', '#FFFBEA')

SKINS = [Ramp(*tones) for tones in (
    ('#A3623E', '#C98459', '#E8A878', '#F7C396', '#FFD9B5', '#FFE9D2'),
    ('#5A2F18', '#7A4424', '#9A5B33', '#B67344', '#CF8E5E', '#E4AC80'),
    ('#A8705A', '#D09A80', '#EFBFA3', '#FCD6BD', '#FFE6D5', '#FFF3EA'),
    ('#3A1E12', '#55301D', '#70432A', '#8A5738', '#A5704D', '#BF8C68'),
    ('#8A5530', '#B07342', '#D09258', '#E5AD73', '#F3C692', '#FBDDB6'))]
HAIRS = {
    'copper': Ramp('#5E1E08', '#8C3411', '#B84F1C', '#DA6E2E', '#F09050', '#FFB884'),
    'raven': Ramp('#0E0E14', '#1A1A24', '#292936', '#3B3B4B', '#525266', '#74748C'),
    'straw': Ramp('#8A6218', '#B98A2B', '#DDB044', '#F3CD66', '#FFE391', '#FFF3C6'),
    'chestnut': Ramp('#2F170B', '#4A2814', '#693B1F', '#87502D', '#A66B42', '#C48B62'),
    'silver': Ramp('#5F6672', '#878F9C', '#AFB7C2', '#D0D6DD', '#E8ECF0', '#FFFFFF'),
}
EYES = ('#2C6E9E', '#4A2B14', '#3D7A34', '#2B1A12', '#6B4A9C')

# For every House five people: skin, hair, how it is worn, and eyes.
PEOPLE = {
    'kiln': ((0, 'copper', 'short', 0), (1, 'raven', 'tail', 1), (2, 'chestnut', 'long', 2), (3, 'raven', 'short', 3), (4, 'straw', 'swept', 0)),
    'briar': ((2, 'straw', 'long', 2), (3, 'raven', 'tail', 3), (0, 'chestnut', 'short', 2), (4, 'copper', 'long', 1), (1, 'raven', 'swept', 1)),
    'comet': ((2, 'silver', 'swept', 4), (1, 'raven', 'long', 1), (0, 'raven', 'short', 4), (4, 'chestnut', 'tail', 2), (3, 'raven', 'swept', 3)),
    'tide': ((0, 'straw', 'swept', 0), (4, 'chestnut', 'short', 1), (3, 'raven', 'long', 3), (2, 'copper', 'tail', 0), (1, 'chestnut', 'swept', 2)),
}

# Small badges for the chest: # is the trim colour, + a lighter one.
BADGES = {
    'kiln': ('.#..', '###.', '#++#', '.##.'),
    'briar': ('#..#', '#..#', '####', '.##.'),
    'comet': ('#..#', '##+#', '.##.', '.#..'),
    'tide': ('.##.', '#++#', '####', '#..#'),
}


class _Sheet:
    def __init__(self, seed):
        self.pixels = np.zeros((64, 64, 4))
        self.rng = np.random.default_rng(seed)

    def face(self, box, side):
        """The part of the sheet that shows one side of a box: rows from the top, columns from the left as seen from outside."""
        u, v, w, h, d = box
        x, y, wide, high = {
            'top': (u + d, v, w, d), 'bottom': (u + d + w, v, w, d), 'right': (u, v + d, d, h), 'front': (u + d, v + d, w, h),
            'left': (u + d + w, v + d, d, h), 'back': (u + 2 * d + w, v + d, w, h)}[side]
        return self.pixels[y:y + high, x:x + wide]

    def paint(self, box, side, ramp, tone, rows=slice(None), columns=slice(None), flecks=0.35):
        """Fills part of a side. The further round it is, the darker."""
        area = self.face(box, side)[rows, columns]
        shade = {'top': 0.6, 'bottom': -1.2, 'right': -0.35, 'left': -0.35, 'front': 0.0, 'back': -0.5}[side]
        noise = self.rng.choice((0.0, 0.0, 0.0, -1.0, 1.0), area.shape[:2]) * flecks
        area[..., :3] = ramp.at((tone + shade + noise) / 5)
        area[..., 3] = 1.0

    def around(self, box, ramp, tone, rows, sides=('right', 'front', 'left', 'back'), **options):
        for side in sides:
            self.paint(box, side, ramp, tone, rows, **options)

    def all(self, box, ramp, tone):
        for side in ('top', 'bottom', 'right', 'front', 'left', 'back'):
            self.paint(box, side, ramp, tone)

    def dot(self, box, side, row, column, color):
        self.face(box, side)[row, column] = (*_rgb(color), 1.0)

    def image(self):
        return Image.fromarray((self.pixels * 255).round().astype(np.uint8), 'RGBA')


def _rgb(color):
    return [int(color[i:i + 2], 16) / 255 for i in (1, 3, 5)] if isinstance(color, str) else color


def _head(sheet, skin, hair, style, eyes):
    sheet.all(HEAD, skin, 3.0)
    # The face: brows, eyes, a nose that is only a shade darker, and a smile.
    for column in (1, 6):
        sheet.dot(HEAD, 'front', 4, column, '#FFFFFF')
    for column in (2, 5):
        sheet.dot(HEAD, 'front', 4, column, eyes)
        sheet.dot(HEAD, 'front', 3, column, hair.stops[1])
    for column in (1, 6):
        sheet.dot(HEAD, 'front', 3, column, hair.stops[1])
        sheet.dot(HEAD, 'front', 5, column, skin.at(0.5) * 0.6 + np.array([0.95, 0.45, 0.4]) * 0.4)
    for column in (3, 4):
        sheet.dot(HEAD, 'front', 5, column, skin.stops[2])
        sheet.dot(HEAD, 'front', 6, column, skin.stops[1])
    # Hair.
    sheet.paint(HEAD, 'top', hair, 3.0)
    depth = {'short': 3, 'swept': 4, 'tail': 4, 'long': 8}[style]
    sheet.paint(HEAD, 'back', hair, 3.0, slice(0, max(depth, 5)))
    for side, front in (('right', slice(4, 8)), ('left', slice(0, 4))):
        sheet.paint(HEAD, side, hair, 3.0, slice(0, depth))
        # In front of the ear it is shorter.
        sheet.paint(HEAD, side, skin, 3.0, slice(3, 8), front)
    sheet.paint(HEAD, 'front', hair, 3.0, slice(0, 2))
    if style == 'swept':
        sheet.paint(HEAD, 'front', hair, 3.2, slice(2, 3), slice(0, 5))
    elif style == 'long':
        sheet.paint(HEAD, 'front', hair, 2.8, slice(2, 7), slice(0, 1))
        sheet.paint(HEAD, 'front', hair, 2.8, slice(2, 7), slice(7, 8))
        for side in ('right', 'left', 'back'):
            sheet.paint(HAT, side, hair, 3.0, slice(4, 8), slice(None) if side == 'back' else slice(0, 5) if side == 'right' else slice(3, 8))
    elif style == 'tail':
        sheet.paint(HAT, 'back', hair, 3.4, slice(3, 8), slice(3, 5))
        sheet.paint(HAT, 'back', LEATHER, 3.0, slice(4, 5), slice(3, 5))
    else:
        sheet.paint(HEAD, 'front', hair, 2.8, slice(2, 3), slice(0, 1))
        sheet.paint(HEAD, 'front', hair, 2.8, slice(2, 3), slice(7, 8))


def _goggles(sheet):
    """Pushed up onto the forehead."""
    for side in ('right', 'left', 'back'):
        sheet.paint(HAT, side, LEATHER, 2.6, slice(1, 2))
    sheet.paint(HAT, 'front', BRASS, 3.0, slice(0, 3), slice(0, 8), flecks=0.0)
    for start in (1, 5):
        sheet.paint(HAT, 'front', SEAGLASS, 3.4, slice(1, 2), slice(start, start + 2), flecks=0.0)
        sheet.dot(HAT, 'front', 1, start, '#FFFFFF')
    for column in (0, 3, 4, 7):
        sheet.dot(HAT, 'front', 0, column, LEATHER.stops[2])
        sheet.dot(HAT, 'front', 2, column, LEATHER.stops[2])


def _clothes(sheet, house):
    cloth, trim = HOUSES[house].cloth, HOUSES[house].trim
    # The jersey, with a collar, a stripe and the badge.
    sheet.all(BODY, cloth, 3.0)
    sheet.around(BODY, cloth, 2.2, slice(8, 10))
    sheet.around(BODY, trim, 3.0, slice(6, 7), flecks=0.1)
    sheet.paint(BODY, 'front', trim, 3.2, slice(0, 1), slice(2, 6), flecks=0.0)
    sheet.paint(BODY, 'back', trim, 3.2, slice(0, 1), slice(1, 7), flecks=0.0)
    for row, line in enumerate(BADGES[house]):
        for column, cell in enumerate(line):
            if cell != '.':
                sheet.dot(BODY, 'front', 2 + row, 2 + column, trim.stops[4 if cell == '#' else 5])
    # On the back a broad bar, so that a House can be told from behind.
    sheet.paint(BODY, 'back', trim, 3.2, slice(2, 5), slice(2, 6), flecks=0.0)
    sheet.around(BODY, LEATHER, 2.4, slice(10, 11), flecks=0.2)
    sheet.around(BODY, BREECHES, 2.8, slice(11, 12))
    sheet.paint(BODY, 'front', BRASS, 3.6, slice(10, 11), slice(3, 5), flecks=0.0)
    for arm, sleeve in zip(ARMS, SLEEVES):
        sheet.all(arm, cloth, 3.0)
        sheet.around(arm, trim, 3.0, slice(7, 8), flecks=0.0)
        sheet.around(arm, LEATHER, 3.0, slice(8, 12))
        sheet.paint(arm, 'bottom', LEATHER, 3.0)
        # Padded shoulders.
        sheet.paint(sleeve, 'top', trim, 3.0, flecks=0.0)
        sheet.around(sleeve, trim, 2.8, slice(0, 2), flecks=0.1)
    for leg in LEGS:
        sheet.all(leg, BREECHES, 3.0)
        sheet.around(leg, BREECHES, 2.4, slice(5, 6))
        sheet.around(leg, WHALEBONE, 3.4, slice(6, 7), flecks=0.0)
        sheet.around(leg, LEATHER, 2.4, slice(7, 12))
        sheet.around(leg, LEATHER, 1.0, slice(11, 12), flecks=0.0)
        sheet.paint(leg, 'bottom', LEATHER, 1.4)


def _beard(sheet, hair, long):
    sheet.paint(HEAD, 'front', hair, 3.0, slice(6, 8))
    sheet.paint(HEAD, 'front', hair, 2.6, slice(5, 7), slice(0, 1))
    sheet.paint(HEAD, 'front', hair, 2.6, slice(5, 7), slice(7, 8))
    sheet.dot(HEAD, 'front', 6, 3, '#B0604E')
    sheet.dot(HEAD, 'front', 6, 4, '#8E4438')
    for side, front in (('right', slice(5, 8)), ('left', slice(0, 3))):
        sheet.paint(HEAD, side, hair, 2.8, slice(5, 8), front)
    if long:
        sheet.paint(JACKET, 'front', hair, 3.0, slice(0, 2), slice(2, 6))
        sheet.paint(JACKET, 'front', hair, 2.6, slice(2, 3), slice(3, 5))


def _brim(sheet, look, rows, band=None):
    """A hat: the outer box of the head down to a line, with a brighter brim and perhaps a band above it."""
    sheet.paint(HAT, 'top', look, 3.4)
    sheet.around(HAT, look, 3.0, slice(0, rows))
    sheet.around(HAT, look, 4.2, slice(rows - 1, rows), flecks=0.0)
    if band is not None:
        sheet.around(HAT, band, 3.0, slice(rows - 2, rows - 1), flecks=0.0)


def _dress(sheet, top, sleeves, trousers, shoes, hands, belt=None):
    sheet.all(BODY, top, 3.0)
    sheet.around(BODY, top, 2.2, slice(8, 9))
    if belt is not None:
        sheet.around(BODY, belt, 3.0, slice(9, 10), flecks=0.1)
    sheet.around(BODY, trousers, 2.8, slice(10, 12))
    for arm in ARMS:
        sheet.all(arm, sleeves, 3.0)
        sheet.around(arm, sleeves, 2.0, slice(8, 9), flecks=0.0)
        sheet.around(arm, hands, 3.0, slice(9, 12))
        sheet.paint(arm, 'bottom', hands, 2.6)
    for leg in LEGS:
        sheet.all(leg, trousers, 3.0)
        sheet.around(leg, shoes, 2.6, slice(9, 12))
        sheet.paint(leg, 'bottom', shoes, 1.4)


OILSKIN = Ramp('#8A5A06', '#C98A10', '#F5B820', '#FFD54A', '#FFE98C', '#FFF7CC')
NAVY = Ramp('#101A38', '#1B2B58', '#294080', '#3B58A6', '#5B7AC8', '#8FA8E4')
LINEN = Ramp('#9C8F78', '#C9BDA4', '#EAE2CF', '#F8F3E6', '#FFFDF6', '#FFFFFF')
GREENS = Ramp('#1E4A1C', '#2F6E2A', '#46943C', '#66B858', '#93D683', '#C4F0B6')
PLUMS = Ramp('#3E1438', '#642458', '#8E3A7E', '#B457A2', '#D585C4', '#EFBCE4')
STRAW_HAT = Ramp('#7A5414', '#A87A26', '#D4A33C', '#EDC25C', '#FADB8A', '#FFF0C0')
# The six that Mummer's Draught knows.
FISHER, BAKER, SAILOR, LAMPKEEPER, GARDENER, WEAVER = range(6)


def mummer(face):
    """Somebody from the harbour, whom nobody looks at twice."""
    sheet = _Sheet(1200 + face)
    if face == FISHER:
        skin, hair = SKINS[0], HAIRS['chestnut']
        _dress(sheet, OILSKIN, OILSKIN, OILSKIN, NAVY, skin)
        for row in (2, 5, 8):
            sheet.dot(BODY, 'front', row, 4, NAVY.stops[1])
        _head(sheet, skin, hair, 'short', EYES[0])
        _beard(sheet, hair, False)
        _brim(sheet, OILSKIN, 3)
    elif face == BAKER:
        skin, hair = SKINS[2], HAIRS['copper']
        _dress(sheet, LINEN, LINEN, NAVY, LEATHER, skin)
        # The apron, with flour on it.
        sheet.paint(JACKET, 'front', Ramp('#A8322E', '#C84A40', '#E46A58', '#F48C76', '#FFB49E', '#FFDCCF'), 3.0, slice(3, 12), slice(1, 7), flecks=0.0)
        for row, column in ((5, 2), (7, 5), (9, 3)):
            sheet.dot(JACKET, 'front', row, column, '#FFFFFF')
        _head(sheet, skin, hair, 'long', EYES[2])
        _brim(sheet, LINEN, 2)
    elif face == SAILOR:
        skin, hair = SKINS[3], HAIRS['raven']
        _dress(sheet, LINEN, LINEN, NAVY, LEATHER, skin, LEATHER)
        for row in (1, 3, 5, 7):
            sheet.around(BODY, NAVY, 3.0, slice(row, row + 1), flecks=0.0)
            for arm in ARMS:
                sheet.around(arm, NAVY, 3.0, slice(row, row + 1), flecks=0.0)
        _head(sheet, skin, hair, 'short', EYES[3])
        _brim(sheet, Ramp('#7E1420', '#B0202E', '#DC3A40', '#F2605E', '#FF9088', '#FFC8C0'), 2)
    elif face == LAMPKEEPER:
        skin, hair = SKINS[4], HAIRS['silver']
        _dress(sheet, NAVY, NAVY, NIGHT, LEATHER, skin, BRASS)
        for row in (3, 5, 7):
            for column in (2, 5):
                sheet.dot(BODY, 'front', row, column, BRASS.stops[4])
        _head(sheet, skin, hair, 'short', EYES[1])
        _beard(sheet, hair, True)
        _brim(sheet, NAVY, 3, BRASS)
    elif face == GARDENER:
        skin, hair = SKINS[1], HAIRS['raven']
        _dress(sheet, LINEN, LINEN, GREENS, LEATHER, skin)
        sheet.paint(BODY, 'front', GREENS, 3.0, slice(4, 12), slice(1, 7))
        for side in ('front', 'back'):
            for column in (1, 6):
                sheet.paint(BODY, side, GREENS, 3.4, slice(0, 4), slice(column, column + 1), flecks=0.0)
        sheet.paint(BODY, 'back', GREENS, 3.0, slice(5, 12), slice(1, 7))
        sheet.paint(BODY, 'front', GREENS, 1.6, slice(6, 8), slice(3, 5), flecks=0.0)
        _head(sheet, skin, hair, 'tail', EYES[1])
        _brim(sheet, STRAW_HAT, 3, GREENS)
    else:
        skin, hair = SKINS[4], HAIRS['chestnut']
        _dress(sheet, PLUMS, PLUMS, NIGHT, LEATHER, skin)
        _head(sheet, skin, hair, 'swept', EYES[4])
        # A shawl over head and shoulders, held by a pin.
        for side in ('right', 'left', 'back'):
            sheet.paint(HAT, side, SEAGLASS, 2.8)
        sheet.paint(HAT, 'top', SEAGLASS, 3.0)
        sheet.paint(HAT, 'front', SEAGLASS, 3.4, slice(0, 1))
        for column in (0, 7):
            sheet.paint(HAT, 'front', SEAGLASS, 3.0, slice(0, 8), slice(column, column + 1))
        sheet.around(JACKET, SEAGLASS, 2.8, slice(0, 4))
        sheet.around(JACKET, SEAGLASS, 4.4, slice(4, 5), flecks=0.0)
        for sleeve in SLEEVES:
            sheet.paint(sleeve, 'top', SEAGLASS, 3.0)
            sheet.around(sleeve, SEAGLASS, 2.8, slice(0, 4))
        sheet.dot(JACKET, 'front', 1, 3, BRASS.stops[4])
        sheet.dot(JACKET, 'front', 1, 4, BRASS.stops[3])
    return sheet.image()


def flyer(house, face):
    skin, hair, style, eyes = PEOPLE[house][face]
    sheet = _Sheet(1000 + 10 * list(HOUSES).index(house) + face)
    _clothes(sheet, house)
    _head(sheet, SKINS[skin], HAIRS[hair], style, EYES[eyes])
    _goggles(sheet)
    return sheet.image()


# ---------------------------------------------------------------- clothes that players wear, on the game's sheets for armour

ARM, LEG = ARMS[0], LEGS[0]


def _hood(sheet, cloth, trim):
    sheet.all(HEAD, cloth, 2.7)
    sheet.around(HEAD, cloth, 1.9, slice(6, 8))
    # Open for the face, with a hem around it and a clasp under the chin.
    sheet.face(HEAD, 'front')[2:7, 1:7] = 0
    sheet.paint(HEAD, 'front', trim, 3.2, slice(1, 2), slice(1, 7), flecks=0.0)
    for column in (0, 7):
        sheet.paint(HEAD, 'front', trim, 2.8, slice(1, 8), slice(column, column + 1), flecks=0.0)
    sheet.paint(HEAD, 'front', BRASS, 3.4, slice(7, 8), slice(3, 5), flecks=0.0)


def _badge(sheet, house, trim, row, column):
    for i, line in enumerate(BADGES[house]):
        for j, cell in enumerate(line):
            if cell != '.':
                sheet.dot(BODY, 'front', row + i, column + j, trim.stops[4 if cell == '#' else 5])


def robes(house, layer):
    """A dark coat, with hood, shoulders, cuffs and hem in the colour of the House."""
    cloth, trim = HOUSES[house].cloth, HOUSES[house].trim
    sheet = _Sheet(2000 + 10 * list(HOUSES).index(house) + layer)
    if layer == 2:
        # The skirt of the coat.
        sheet.around(BODY, NIGHT, 2.6, slice(8, 12))
        sheet.all(LEG, NIGHT, 2.6)
        sheet.around(LEG, trim, 3.0, slice(7, 8), flecks=0.0)
        sheet.around(LEG, cloth, 3.0, slice(8, 12), flecks=0.15)
        return _armour(sheet)
    _hood(sheet, cloth, trim)
    sheet.all(BODY, NIGHT, 2.8)
    sheet.around(BODY, cloth, 3.0, slice(0, 4), flecks=0.15)
    sheet.around(BODY, trim, 3.0, slice(4, 5), flecks=0.0)
    sheet.paint(BODY, 'top', cloth, 3.0)
    sheet.paint(BODY, 'front', cloth, 2.6, slice(5, 12), slice(3, 5), flecks=0.0)
    for row in (6, 10):
        sheet.dot(BODY, 'front', row, 5, BRASS.stops[4])
    sheet.around(BODY, LEATHER, 2.6, slice(8, 9), flecks=0.2)
    sheet.paint(BODY, 'front', BRASS, 3.8, slice(8, 9), slice(3, 5), flecks=0.0)
    sheet.all(ARM, NIGHT, 2.8)
    sheet.paint(ARM, 'top', cloth, 3.0)
    sheet.around(ARM, cloth, 3.0, slice(0, 4), flecks=0.15)
    sheet.around(ARM, trim, 3.0, slice(4, 5), flecks=0.0)
    sheet.around(ARM, cloth, 3.0, slice(8, 10), flecks=0.0)
    sheet.face(ARM, 'bottom')[...] = 0
    for side in ('right', 'front', 'left', 'back'):
        sheet.face(ARM, side)[10:] = 0
    sheet.around(LEG, LEATHER, 2.6, slice(8, 12))
    sheet.around(LEG, cloth, 3.0, slice(7, 8), flecks=0.0)
    sheet.around(LEG, LEATHER, 1.0, slice(11, 12), flecks=0.0)
    sheet.paint(LEG, 'bottom', LEATHER, 1.4)
    return _armour(sheet)


def jersey(house):
    cloth, trim = HOUSES[house].cloth, HOUSES[house].trim
    sheet = _Sheet(2100 + list(HOUSES).index(house))
    sheet.all(BODY, cloth, 3.0)
    sheet.around(BODY, trim, 3.0, slice(6, 7), flecks=0.1)
    sheet.around(BODY, trim, 3.2, slice(0, 1), flecks=0.0)
    _badge(sheet, house, trim, 2, 2)
    sheet.paint(BODY, 'back', trim, 3.2, slice(2, 5), slice(2, 6), flecks=0.0)
    sheet.around(BODY, LEATHER, 2.4, slice(10, 11), flecks=0.2)
    sheet.all(ARM, cloth, 3.0)
    sheet.around(ARM, trim, 2.8, slice(0, 2), flecks=0.1)
    sheet.paint(ARM, 'top', trim, 3.0, flecks=0.0)
    sheet.around(ARM, trim, 3.0, slice(7, 8), flecks=0.0)
    sheet.around(ARM, LEATHER, 3.0, slice(8, 12))
    sheet.paint(ARM, 'bottom', LEATHER, 3.0)
    return _armour(sheet)


def flying_clothes(layer):
    sheet = _Sheet(2200 + layer)
    if layer == 1:
        _goggles(sheet)
        sheet.around(LEG, LEATHER, 2.6, slice(5, 12))
        sheet.around(LEG, BRASS, 3.2, slice(6, 7), flecks=0.0)
        sheet.around(LEG, LEATHER, 1.0, slice(11, 12), flecks=0.0)
        sheet.paint(LEG, 'bottom', LEATHER, 1.4)
    else:
        sheet.around(BODY, LEATHER, 2.4, slice(10, 11), flecks=0.2)
        sheet.around(BODY, BREECHES, 2.8, slice(11, 12))
        sheet.all(LEG, BREECHES, 3.0)
        sheet.around(LEG, BREECHES, 2.2, slice(5, 6))
        sheet.around(LEG, WHALEBONE, 3.4, slice(9, 10), flecks=0.0)
    return _armour(sheet)


def _armour(sheet):
    return sheet.image().crop((0, 0, 64, 32))


def write(out):
    for house in HOUSES:
        for layer in (1, 2):
            out.image(f'textures/models/armor/{house}_layer_{layer}', robes, args=(house, layer))
        out.image(f'textures/models/armor/{house}_jersey_layer_1', jersey, args=(house,))
    for layer in (1, 2):
        out.image(f'textures/models/armor/flying_layer_{layer}', flying_clothes, args=(layer,))
    for house, people in PEOPLE.items():
        for face in range(len(people)):
            out.image(f'textures/entity/flyer/{house}_{face}', flyer, args=(house, face))
    for face in range(6):
        out.image(f'textures/entity/mummer/{face}', mummer, args=(face,))
