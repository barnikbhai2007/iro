"""Colours. Bright, clean and few: every material gets six tones of one hue, dark line first."""
import colorsys

import numpy as np


def rgb(value):
    """'#RRGGBB' to three numbers from 0 to 1."""
    value = value.lstrip('#')
    return np.array([int(value[i:i + 2], 16) / 255 for i in (0, 2, 4)])


def hex_of(color):
    return '#' + ''.join(f'{int(round(float(np.clip(c, 0, 1)) * 255)):02X}' for c in color)


def mix(a, b, t):
    a, b = (rgb(c) if isinstance(c, str) else np.asarray(c) for c in (a, b))
    return a + (b - a) * t


def shift(color, hue=0.0, saturation=1.0, value=1.0):
    """Turns the hue by a share of the circle and scales saturation and brightness."""
    h, s, v = colorsys.rgb_to_hsv(*(rgb(color) if isinstance(color, str) else np.clip(color, 0, 1)))
    return np.array(colorsys.hsv_to_rgb((h + hue) % 1.0, min(1.0, s * saturation), min(1.0, v * value)))


def _towards(color, target, amount):
    """Moves a hue the short way round towards another, for warm lights and cool shadows."""
    h, s, v = colorsys.rgb_to_hsv(*np.clip(color, 0, 1))
    away = ((target - h + 0.5) % 1.0) - 0.5
    return np.array(colorsys.hsv_to_rgb((h + np.clip(away, -amount, amount)) % 1.0, s, v))


class Ramp:
    """Tones of one material from its outline up to its brightest highlight."""

    def __init__(self, *stops):
        self.stops = np.array([rgb(s) if isinstance(s, str) else s for s in stops])

    @classmethod
    def around(cls, base, contrast=1.0, warm=0.12, cool=0.70):
        """Builds a ramp from one colour. Shadows drift to a cool hue and highlights to a warm one."""
        base = rgb(base) if isinstance(base, str) else base
        tones = []
        for step, (value, saturation) in enumerate(((0.26, 1.35), (0.44, 1.28), (0.70, 1.12), (1.0, 1.0), (1.22, 0.86), (1.45, 0.62))):
            value = 1 + (value - 1) * contrast
            color = shift(base, 0, saturation, 1)
            color = _towards(color, cool if step < 3 else warm, abs(step - 3) * 0.018)
            grown = color * value
            # Once a channel is full, more light shows as a paler colour.
            over = max(0.0, grown.max() - 1.0)
            tones.append(np.clip(grown + over * 0.5, 0, 1))
        return cls(*tones)

    def at(self, t):
        """Colour for a brightness of 0 to 1. Takes arrays."""
        t = np.clip(np.asarray(t, float), 0, 1) * (len(self.stops) - 1)
        low = np.floor(t).astype(int).clip(0, len(self.stops) - 2)
        part = (t - low)[..., None]
        return self.stops[low] * (1 - part) + self.stops[low + 1] * part

    @property
    def outline(self):
        return self.stops[0]


class House:
    """A House wears two colours: its cloth, and a trim that its emblem and piping are made of."""

    def __init__(self, name, cloth, trim):
        self.name, self.cloth, self.trim = name, Ramp(*cloth), Ramp(*trim)


# Every ramp has six tones: a dark line of the same hue, two shades, the colour itself, a light and a glint.
HOUSES = {h.name: h for h in (
    House('kiln', ('#5E1F02', '#A63D06', '#DB640F', '#FA8A1E', '#FFB454', '#FFE0A8'), ('#111114', '#232328', '#35353D', '#4A4A54', '#686874', '#9393A0')),
    House('briar', ('#17400C', '#2B6E14', '#43A01F', '#66C92F', '#9BE45C', '#D3F9A2'), ('#6B6147', '#A79B79', '#D6CBA8', '#F4EDD3', '#FFFBEE', '#FFFFFF')),
    House('comet', ('#2A0F5C', '#4A2196', '#6D37C9', '#9259EE', '#B88DFC', '#E2CCFF'), ('#6B3A08', '#AB6B14', '#DE9F23', '#F9C93B', '#FFE673', '#FFF9CC')),
    House('tide', ('#0A2C66', '#1152A3', '#1C7BD6', '#38A6F5', '#7FCFFF', '#CBEEFF'), ('#4F6B80', '#8FAEC2', '#C4DAE8', '#EAF5FC', '#FFFFFF', '#FFFFFF')),
)}

# Woods
DRIFTWOOD = Ramp('#46341F', '#6F5535', '#9A7A50', '#C09F70', '#DCC096', '#F2DFBE')
ASHWOOD = Ramp('#54431F', '#8C7440', '#BA9F62', '#DCC587', '#F0DEA9', '#FCF3D0')
BLACKTHORN = Ramp('#150D08', '#2A1B10', '#412A1A', '#5C3E27', '#7B5638', '#A07A55')
OAK = Ramp('#3B270F', '#604419', '#876229', '#AC8242', '#C9A05C', '#E3C384')
DARK_OAK = Ramp('#1E1208', '#352210', '#4E331A', '#694725', '#865E35', '#A87F50')
HEATHER = Ramp('#5C420E', '#8E6C1C', '#BF962F', '#E2BD4A', '#F7DC78', '#FFF3BA')
# Stone
LIMEWASH = Ramp('#77736A', '#A19C91', '#C2BDB0', '#DDD8CB', '#EFEBE0', '#FCFAF3')
SALTWORN = Ramp('#4F5254', '#6E7274', '#8D9192', '#A8ACAB', '#C2C5C3', '#DDDFDC')
HARBOR = Ramp('#1F2833', '#333F4F', '#4A596D', '#64768C', '#8496AB', '#AFBDCD')
# Metal
BRASS = Ramp('#6B3506', '#A9670F', '#D9981F', '#F5C132', '#FFE063', '#FFF8BF')
COPPER = Ramp('#5E2814', '#934225', '#C05C38', '#E27F58', '#F6A582', '#FFD5C2')
VERDIGRIS = Ramp('#1B4A3D', '#2F6F5B', '#43947B', '#5CB696', '#86D6B4', '#C0F5DD')
IRON = Ramp('#1F2124', '#3B3E43', '#5C6066', '#81868D', '#ABB0B6', '#DDE0E4')
SILVER = Ramp('#4B5058', '#7F868F', '#ACB3BB', '#D5DADF', '#F1F4F7', '#FFFFFF')
# Made by hand
ROPE = Ramp('#503A16', '#806029', '#AD8740', '#D2AE62', '#ECD08E', '#FCEDC0')
LEATHER = Ramp('#3A1A0C', '#602E16', '#8C4826', '#B46438', '#D58652', '#EFB083')
PARCHMENT = Ramp('#6E4C22', '#A98148', '#D6B373', '#EFD5A0', '#FAEAC6', '#FFFAE8')
WHALEBONE = Ramp('#6C6855', '#A09B83', '#CBC6AE', '#EAE7D6', '#FBF9EF', '#FFFFFF')
WAX = Ramp('#8C7B55', '#C2B083', '#E4D7B0', '#F8F0D5', '#FFFCEC', '#FFFFFF')
COAL = Ramp('#0B0B0D', '#1A1A1E', '#2B2B31', '#404048', '#5E5E68', '#878792')
# Light
SEAGLASS = Ramp('#0B5049', '#14867B', '#20B8A8', '#4AE3CC', '#9AF9E6', '#EBFFFA')
STARLIGHT = Ramp('#8A5A08', '#D09A18', '#FFCF3A', '#FFE97F', '#FFF9CB', '#FFFFFF')
EMBER = Ramp('#6E1400', '#B83A04', '#EB6A0C', '#FF9A26', '#FFD04F', '#FFF7B8')

# The two colours of every spell, as listed in docs/WORLD_BIBLE.md and SpellCatalog.
SPELL_COLORS = {
    'wicklight': ('#FFE7A8', '#FFB347'),
    'unhand': ('#FF9D3C', '#FFE1A6'),
    'bellstrike': ('#E9B44C', '#FFF3C9'),
    'driftgrasp': ('#C7B2FF', '#8F6BFF'),
    'mirrorward': ('#8CF0DC', '#E6FFFA'),
    'safe_harbor': ('#57B8FF', '#D7F0FF'),
    'hearthroar': ('#FF6F2C', '#FFC857'),
    'breakwater': ('#2C8DFF', '#BFE6FF'),
    'latchlift': ('#E3C567', '#FFF6D1'),
    'stonestill': ('#AEBBC7', '#EDF3F7'),
    'lantern_whale': ('#D9F4FF', '#FFEFC2'),
    'shoreshatter': ('#FFF1D6', '#FF7B3A'),
    'fogstep': ('#C3CFDA', '#3A4654'),
    'lodecall': ('#FFC94A', '#FFF0B8'),
    'squall': ('#DDF1F4', '#9CC9D1'),
    'rimebind': ('#9FE3FF', '#F2FCFF'),
    'mendlight': ('#FFB4C9', '#FFE9C2'),
    'tomfoolery': ('#FF6FB5', '#5EE0C4'),
    'thresher': ('#DCE3EC', '#A3213F'),
    'eclipse_lance': ('#FFF4D6', '#1B1430'),
}
