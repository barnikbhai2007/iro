"""What the surfaces of models are made of.

Textures are painted at the game's own size, sixteen texels to a block, in the six tones of a ramp. A
material says which tone each texel gets: 3 is the plain colour, 4 and 5 are lighter, 2 to 0 darker. The
model then adds lit and shaded edges in whole tones, so every texture stays as flat and clear as the game's.
"""
import numpy as np

from .color import Ramp, rgb
from .noise import perlin3

AXES = {'x': 0, 'y': 1, 'z': 2}


class Spot:
    """The texels of one face, with everything a material may want to know about them.

    p       places in the model, (h, w, 3)
    q       the same places before the piece was turned, so that patterns turn with it
    n, m    outward direction in the model, and before turning
    local   places within the piece from 0 to 1
    size    size of the piece
    edge    texels to the left, right, top and bottom of the face, (h, w) each
    along   the axis that grain runs along
    """

    def __init__(self, p, q, n, m, local, center, size, edge, seed, along):
        self.p, self.q, self.n, self.m = p, q, n, m
        self.local, self.center, self.size, self.edge = local, center, size, edge
        self.seed, self.along = seed, along
        self.rng = np.random.default_rng(seed)

    @property
    def shape(self):
        return self.p.shape[:2]

    @property
    def cut(self):
        """Whether this face is the cut end of the grain."""
        return abs(self.m[self.along]) > 0.7

    @property
    def rim(self):
        """Texels from each place to the nearest edge of the face."""
        return np.minimum.reduce(self.edge)

    @property
    def across(self):
        """Place along the direction that lies in the face and crosses the grain."""
        axis = next(a for a in range(3) if a != self.along and abs(self.m[a]) < 0.7)
        return self.q[..., axis]

    def noise(self, scale, seed=0, stretch=1.0):
        """Noise from about -1 to 1 with features `scale` units across, drawn out along the grain."""
        c = self.q / scale
        c[..., self.along] /= stretch
        return perlin3(c[..., 0] + 31.7, c[..., 1] + 17.3, c[..., 2] + 11.9, 1000 + seed, 32)

    def some(self, share):
        """Picks a share of the texels at random."""
        return self.rng.random(self.shape) < share


class Material:
    """Plain painted surface with a few darker and lighter flecks."""
    glows = False
    ao = 1.0
    edge = 1.0  # tones that a lit edge is lighter and a shaded edge darker

    def __init__(self, ramp, tone=3.0, flecks=0.14, alpha=1.0, edge=None):
        self.ramp = ramp if isinstance(ramp, Ramp) else Ramp(*ramp)
        self.tone, self.flecks, self.alpha = tone, flecks, alpha
        if edge is not None:
            self.edge = edge

    def tones(self, spot):
        return self.tone - 1.0 * spot.some(self.flecks) + 1.0 * spot.some(self.flecks * 0.5)

    def paint(self, spot, light):
        """Returns colour and alpha for each texel. `light` is a number of tones to add."""
        return self.pick(self.tones(spot) + light), np.full(spot.shape, float(self.alpha))

    def pick(self, tones):
        last = len(self.ramp.stops) - 1
        return self.ramp.stops[np.clip(np.floor(tones + 0.5), 0, last).astype(int)].copy()


class Wood(Material):
    """Streaks along the grain, rings on cut ends."""

    def __init__(self, ramp, tone=3.0, grain=1.0, edge=None):
        super().__init__(ramp, tone, edge=edge)
        self.grain = grain

    def tones(self, spot):
        if spot.cut:
            return self.tone - 1.0 * (spot.rim % 2 < 1) + 0.0
        streak = spot.noise(1.35, 1, 4.5)
        return self.tone + self.grain * (1.0 * (streak > 0.34) - 1.0 * (streak < -0.26))


class Metal(Material):
    """Smooth, with a slanted band of shine and a glint in the lit corner."""

    def tones(self, spot):
        left, right, top, bottom = spot.edge
        wide = np.min([left + right, top + bottom]) >= 3
        shine = ((left + top) % 7 >= 2) & ((left + top) % 7 <= 3) if wide else np.zeros(spot.shape, bool)
        return self.tone + 1.0 * shine + 1.0 * ((left < 0.5) & (top < 0.5) & (left + right >= 2))


class Rope(Material):
    """Turns of cord wound round the grain axis."""
    edge = 0.0

    def __init__(self, ramp, pitch=3, tone=3.0):
        super().__init__(ramp, tone)
        self.pitch = pitch

    def tones(self, spot):
        if spot.cut:
            return self.tone - 1.0 * (spot.rim % 2 < 1)
        turn = np.floor(spot.q[..., spot.along] + 0.5 * np.floor(spot.across)) % self.pitch
        return self.tone + 1.0 - turn * 2.0 / (self.pitch - 1) * 0.99


class Straw(Material):
    """Stalks or feathers: each line along the axis has a tone of its own."""
    edge = 0.0

    def __init__(self, ramp, tone=3.0, axis=None):
        super().__init__(ramp, tone)
        self.axis = axis and AXES[axis]

    def tones(self, spot):
        grain = spot.along
        if self.axis is not None:
            spot.along = self.axis
        streak = spot.noise(0.9, 3, 6.0) if not spot.cut else spot.noise(0.9, 3)
        spot.along = grain
        return self.tone + 1.0 * (streak > 0.18) - 1.0 * (streak < -0.12) - 1.0 * (streak < -0.42)


class Cloth(Material):
    """Even colour without flecks."""

    def __init__(self, ramp, tone=3.0, edge=None):
        super().__init__(ramp, tone, flecks=0, edge=edge)


class Stone(Material):
    def __init__(self, ramp, tone=3.0, edge=None):
        super().__init__(ramp, tone, edge=edge)

    def tones(self, spot):
        blotch = spot.noise(2.6, 6)
        return self.tone + 1.0 * (blotch > 0.30) - 1.0 * (blotch < -0.24)


class Glass(Material):
    """See-through, with solid edges and a slanted glint."""
    ao = 0.0

    def __init__(self, ramp, alpha=0.36, rim=0.9, tone=3.0):
        super().__init__(ramp, tone, alpha=alpha)
        self.rim = rim

    def paint(self, spot, light):
        left, right, top, bottom = spot.edge
        glint = ((left + top) >= 2) & ((left + top) <= 3) & (left > 0) & (top > 0) & (np.min([left + right, top + bottom]) >= 3)
        rim = spot.rim < 1
        return self.pick(self.tone + light + 2.0 * glint), np.where(rim, self.rim, np.where(glint, 0.75, self.alpha))


class Light(Material):
    """Burns at full strength: palest in the middle."""
    glows = True
    ao = 0.0
    edge = 0.0

    def __init__(self, ramp, tone=4.0, alpha=1.0):
        super().__init__(ramp, tone, alpha=alpha)

    def tones(self, spot):
        left, right, top, bottom = spot.edge
        room = min(np.min(left + right), np.min(top + bottom))
        return self.tone + (1.0 * (spot.rim >= 1) if room >= 2 else 0.0)


class Coal(Material):
    """Dark lumps with fire showing through the cracks."""
    glows = True
    edge = 0.0

    def __init__(self, crust, fire, heat=0.45):
        super().__init__(crust, 2.0)
        self.fire, self.heat = fire, heat

    def paint(self, spot, light):
        color, alpha = super().paint(spot, light)
        crack = spot.noise(1.7, 9)
        for depth, tone in ((0.0, 2), (0.16, 3), (0.32, 4)):
            color[crack > 0.42 - self.heat + depth] = self.fire.stops[tone]
        return color, alpha


class Painted(Material):
    """Another material with some of its texels painted over: pairs of a test and a colour or material."""

    def __init__(self, under, *rules):
        super().__init__(under.ramp, under.tone, edge=under.edge)
        self.under, self.rules, self.ao = under, rules, under.ao

    def paint(self, spot, light):
        color, alpha = self.under.paint(spot, light)
        for where, over in self.rules:
            mask = where(spot)
            if mask is not None and np.any(mask):
                if isinstance(over, Material):
                    c, a = over.paint(spot, light)
                    color[mask], alpha[mask] = c[mask], a[mask]
                else:
                    color[mask] = rgb(over) if isinstance(over, str) else over
        return color, alpha


class Cutout(Material):
    """Another material with holes in it: only texels that pass the test are kept."""

    def __init__(self, under, keep):
        super().__init__(under.ramp, under.tone, edge=0.0)
        self.under, self.keep, self.ao, self.glows = under, keep, 0.0, under.glows

    def paint(self, spot, light):
        color, alpha = self.under.paint(spot, light)
        return color, np.where(self.keep(spot), alpha, 0.0)


class Picture(Material):
    """Shows a picture across each face, texel for texel where the sizes match."""
    ao = 0.0
    edge = 0.0

    def __init__(self, image, glows=False):
        super().__init__(('#808080',) * 6)
        self.pixels = np.asarray(image.convert('RGBA'), float) / 255
        self.glows = glows

    def paint(self, spot, light):
        left, right, top, bottom = spot.edge
        high, wide = self.pixels.shape[:2]
        x = np.clip((left + 0.5) / (left + right + 1) * wide, 0, wide - 1).astype(int)
        y = np.clip((top + 0.5) / (top + bottom + 1) * high, 0, high - 1).astype(int)
        texel = self.pixels[y, x]
        return texel[..., :3], texel[..., 3]


class Shared:
    """Uses a picture made elsewhere, such as an animated flame, instead of the model's own texture.

    uv: the part of the picture to show on every face, in texture units from 0 to 16.
    """
    alpha = 1.0

    def __init__(self, texture, uv=(0, 0, 16, 16), glows=False):
        self.texture, self.uv, self.glows = texture, uv, glows
