"""Textures for the spell effects renderer.

Most are plain white with the picture in the alpha channel, so one texture serves every spell and the
game tints it. They are smooth and high resolution on purpose: light has no pixels.
"""
import numpy as np
from PIL import Image, ImageDraw

from .noise import (TAU, blur, fbm, fbm3, grid, lerp, perlin, polar, ridged, smoothstep, worley)


def white(alpha):
    """A white texture whose alpha is the given 0 to 1 array."""
    alpha = np.clip(alpha, 0.0, 1.0)
    # A hair of noise hides the banding that eight bits would otherwise show in long gradients.
    dither = np.random.default_rng(1).random(alpha.shape) - 0.5
    a = np.clip(np.rint(alpha * 255 + dither * (alpha > 0.004)), 0, 255).astype(np.uint8)
    rgba = np.full(alpha.shape + (4,), 255, np.uint8)
    rgba[..., 3] = a
    return Image.fromarray(rgba, 'RGBA')


def colored(rgb, alpha):
    rgba = np.concatenate([np.clip(rgb, 0, 1), np.clip(alpha, 0, 1)[..., None]], -1)
    return Image.fromarray(np.rint(rgba * 255).astype(np.uint8), 'RGBA')


def falloff(r, tightness):
    """Bright pinpoint with a long faint skirt that reaches exactly zero at r = 1, like real light."""
    edge = 1.0 / (1.0 + (1.0 / tightness) ** 2)
    return np.clip((1.0 / (1.0 + (r / tightness) ** 2) - edge) / (1.0 - edge), 0, 1)


# ---------------------------------------------------------------- light

def glow():
    r, _, _, _ = polar(256)
    return white(falloff(r, 0.2) * smoothstep(1.0, 0.55, r) ** 0.6)


def soft():
    """Wide even haze, for lighting up fog and the area around a flame."""
    r, _, _, _ = polar(256)
    return white(np.clip(1 - r, 0, 1) ** 2.2)


def flare():
    size = 512
    r, angle, x, y = polar(size)
    out = falloff(r, 0.09) * 1.1

    def spike(px, py, reach, width):
        along, across = np.abs(px), np.abs(py)
        fade = np.clip(1 - along / reach, 0, 1) ** 2.4
        return fade * np.exp(-(across / (width * (0.15 + fade))) ** 1.4)

    out += spike(x, y, 1.0, 0.02) + 0.8 * spike(y, x, 0.8, 0.018)
    dx, dy = (x + y) * np.sqrt(0.5), (x - y) * np.sqrt(0.5)
    out += 0.4 * (spike(dx, dy, 0.5, 0.013) + spike(dy, dx, 0.5, 0.013))
    turn = angle / TAU + 0.5
    rays = np.clip(perlin(turn, np.zeros_like(turn) + 0.3, 46, 1, 5) + 0.15, 0, 1) ** 2
    out += rays * np.clip(1 - r / 0.75, 0, 1) ** 2.2 * 0.5
    out += np.exp(-((r - 0.42) / 0.018) ** 2) * 0.05
    return white(out * smoothstep(1.0, 0.85, r))


def spark():
    """A comet: hot head at the right, tapering tail to the left. Stretched along its velocity."""
    u, v = grid(256, 64)
    y = np.abs(v * 2 - 1)
    head = 0.86
    behind = np.clip(u / head, 0, 1)
    width = 0.04 + 0.34 * behind ** 2.2
    tail = np.exp(-(y / width) ** 2) * behind ** 1.8 * smoothstep(0.99, head, u)
    ball = falloff(np.hypot((u - head) * 7.0, y), 0.35)
    return white(np.maximum(tail, ball) * smoothstep(0.0, 0.1, u))


def shaft():
    """A beam of light seen from the side, for columns and god rays. Fades upward."""
    u, v = grid(128, 512)
    s = np.abs(u * 2 - 1)
    body = np.exp(-(s / 0.38) ** 2) * smoothstep(1.0, 0.7, s)
    motes = 0.72 + 0.28 * fbm(u, v, 6, 1, 3, 31)
    return white(body * motes * smoothstep(0.0, 0.55, v) * smoothstep(1.0, 0.93, v))


# ---------------------------------------------------------------- energy, seamless along v

def beam():
    u, v = grid(128, 512)
    s = u * 2 - 1
    centre = 0.10 * perlin(np.zeros_like(v), v, 1, 5, 3) + 0.04 * perlin(np.zeros_like(v), v, 1, 14, 4)
    d = np.abs(s - centre)
    plasma = 0.5 + 0.5 * fbm(u * 0.5 + 0.12 * fbm(u, v, 2, 6, 2, 9), v, 4, 10, 4, 12)
    core = np.exp(-(d / 0.085) ** 2)
    body = np.exp(-(d / 0.30) ** 2) * (0.25 + 0.75 * plasma)
    wisps = ridged(u + 0.10 * fbm(u, v, 2, 8, 2, 21), v, 3, 9, 3, 8) ** 2.2 * np.exp(-(s / 0.62) ** 2)
    return white((core + 0.62 * body + 0.55 * wisps) * smoothstep(1.0, 0.72, np.abs(s)))


def strand():
    u, v = grid(64, 256)
    s = np.abs(u * 2 - 1)
    pulse = 0.78 + 0.22 * perlin(np.zeros_like(v), v, 1, 7, 6)
    line = np.exp(-(s / 0.16) ** 2) + 0.42 * np.exp(-(s / 0.5) ** 2)
    return white(line * pulse * smoothstep(1.0, 0.8, s))


def wisp():
    """Torn, smoky ribbon used for trails, wind and fog."""
    u, v = grid(128, 512)
    s = u * 2 - 1
    warp = 0.22 * fbm(u, v, 2, 5, 3, 40)
    fibres = ridged(u + warp, v, 4, 3, 4, 44) ** 1.6
    mist = 0.5 + 0.5 * fbm(u + warp, v, 3, 6, 4, 47)
    envelope = np.exp(-(s / 0.55) ** 2) * smoothstep(1.0, 0.65, np.abs(s))
    return white((0.75 * fibres + 0.55 * mist ** 1.5) * envelope)


def caustics():
    u, v = grid(256, 256)
    u2 = u + 0.03 * fbm(u, v, 3, 3, 3, 60)
    v2 = v + 0.03 * fbm(u, v, 3, 3, 3, 61)
    total = np.zeros_like(u)
    for cells, seed, weight in ((5, 62, 1.0), (9, 63, 0.5)):
        f1, f2, _ = worley(u2, v2, cells, seed)
        total += weight * np.exp(-(f2 - f1) * 9.0)
    return white(blur(total, 0.8, wrap=True) * 0.8 + 0.05)


def facets():
    """Cut sea-glass: flat panes of differing brightness with bright bevelled joints."""
    u, v = grid(512, 512)
    f1, f2, owner = worley(u, v, 7, 71)
    shade = np.random.default_rng(72).random(49)[owner]
    slope = np.random.default_rng(73).random((49, 2))[owner] - 0.5
    sheen = (slope[..., 0] * (u * 7 % 1 - 0.5) + slope[..., 1] * (v * 7 % 1 - 0.5)) * 0.5
    joint = np.exp(-((f2 - f1) / 0.05) ** 2)
    bevel = np.exp(-((f2 - f1) / 0.16) ** 2) * 0.3
    return white(0.10 + 0.24 * shade + sheen * 0.35 + joint * 0.85 + bevel)


# ---------------------------------------------------------------- shapes on a plane

def ring():
    """Shock front: razor outer edge, streaks dragged along behind it."""
    r, angle, _, _ = polar(512)
    turn = angle / TAU + 0.5
    front = 0.9
    streaks = 0.5 + 0.5 * fbm(turn, r * 0.35, 40, 2, 3, 80)
    fine = np.clip(perlin(turn, r * 0.2, 130, 2, 83), 0, 1)
    behind = np.clip((front - r) / 0.62, 0, 1)
    trail = (r < front) * (1 - behind) ** 3.2 * (0.18 + 0.7 * streaks ** 2 + 0.45 * fine)
    edge = np.exp(-((r - front) / 0.012) ** 2) + 0.4 * np.exp(-((r - front) / 0.045) ** 2)
    return white((trail * 0.8 + edge) * smoothstep(1.0, 0.95, r))


def curtain():
    """Rays standing on a line and fading upward. Tiles sideways, so it can be bent into a ring."""
    u, v = grid(512, 128)
    height = 1 - v
    flat = np.zeros_like(u)
    rays = 0.5 + 0.5 * perlin(u, flat + 0.2, 26, 1, 160) + 0.35 * perlin(u, flat + 0.6, 71, 1, 161)
    tall = 0.45 + 0.55 * np.clip(rays, 0, 1)
    body = np.clip(1 - height / tall, 0, 1) ** 1.7 * (0.45 + 0.55 * np.clip(rays, 0, 1))
    line = np.exp(-(height / 0.045) ** 2)
    return white((body * 0.9 + line * 0.7) * smoothstep(0.0, 0.02, height))


def crescent():
    """A blade of light, sharp on the outside and feathered on the inside."""
    size = 512
    _, _, x, y = polar(size)
    outer = np.hypot(x + 0.35, y) - 1.15
    inner = np.hypot(x + 0.95, y * 0.93) - 1.42
    inside = (outer < 0) & (inner > 0)
    depth = np.clip(-outer / 0.33, 0, 1)
    turn = np.arctan2(y, x + 0.35) / TAU + 0.5
    grain = 0.55 + 0.45 * fbm(turn, depth * 0.3, 60, 2, 3, 91)
    blade = inside * ((1 - depth) ** 2.4 * grain + np.exp(-(depth / 0.035) ** 2) * 0.9)
    tips = smoothstep(1.0, 0.45, np.abs(y))
    haze = blur(blade * tips, 9) * 0.7
    return white(blade * tips + haze)


def scorch():
    r, angle, x, y = polar(256)
    turn = angle / TAU + 0.5
    ragged = r + 0.16 * fbm(turn, r * 0.4, 9, 2, 4, 95)
    soot = smoothstep(0.92, 0.25, ragged) * (0.75 + 0.25 * fbm((x + 1) / 2, (y + 1) / 2, 6, 6, 4, 96))
    shade = np.repeat((0.10 + 0.05 * fbm((x + 1) / 2, (y + 1) / 2, 9, 9, 3, 97))[..., None], 3, -1)
    return colored(shade * np.array([1.05, 0.95, 1.0]), soot * 0.88)


def cracks():
    """Glowing veins left in scorched ground."""
    r, _, x, y = polar(256)
    u, v = (x + 1) / 2, (y + 1) / 2
    f1, f2, _ = worley(u + 0.04 * fbm(u, v, 5, 5, 3, 98), v + 0.04 * fbm(u, v, 5, 5, 3, 99), 7, 100)
    veins = np.exp(-((f2 - f1) / 0.045) ** 2)
    return white((veins + blur(veins, 3) * 0.8) * smoothstep(0.8, 0.12, r + 0.1 * fbm(u, v, 4, 4, 2, 101)))


def frost():
    """Six-armed ice ferns grown over each other."""
    size = 1024
    image = Image.new('L', (size, size), 0)
    draw = ImageDraw.Draw(image)
    rng = np.random.default_rng(110)

    def fern(x, y, angle, length, width, depth):
        x2, y2 = x + np.cos(angle) * length, y + np.sin(angle) * length
        draw.line((x, y, x2, y2), fill=int(95 + 55 * depth), width=max(1, int(width)))
        if depth == 0:
            return
        steps = 7
        for i in range(1, steps):
            t = i / steps
            for side in (-1, 1):
                fern(lerp(x, x2, t), lerp(y, y2, t), angle + side * np.pi / 3,
                     length * 0.40 * (1.05 - t), width * 0.6, depth - 1)

    for i in range(9):
        cx, cy = (i % 3 + rng.random()) / 3 * size, (i // 3 + rng.random()) / 3 * size
        turn, reach = rng.random() * TAU, size * (0.15 + 0.15 * rng.random())
        for arm in range(6):
            fern(cx, cy, turn + arm * TAU / 6, reach, 7, 2)
    ferns = np.asarray(image.resize((512, 512), Image.LANCZOS)) / 255.0
    u, v = grid(512, 512)
    sheet = 0.16 + 0.12 * fbm(u, v, 4, 4, 5, 111)
    return white(np.clip(ferns + blur(ferns, 2.5) * 0.5, 0, 1) * 0.95 + sheet)


# ---------------------------------------------------------------- animation sheets, 4 x 4 frames

def _sheet(frame_size, paint):
    frames = [paint(i, i / 15.0) for i in range(16)]
    rows = [np.concatenate(frames[row * 4:row * 4 + 4], 1) for row in range(4)]
    return np.concatenate(rows, 0)


def smoke():
    size = 160
    _, _, x, y = polar(size)
    px, py = 0.8 * x + 0.6 * y, -0.6 * x + 0.8 * y

    def paint(index, t):
        radius = lerp(0.62, 1.0, t ** 0.55)
        z = np.full_like(x, t * 1.1 + 4)
        curl = fbm3(px * 1.1 + 40, py * 1.1 + 40, z, 3, 121)
        swell = fbm3(px * 1.9 + 0.5 * curl + 9, py * 1.9 - t * 0.7 + 0.5 * curl + 9, z, 6, 120, 0.56)
        r = np.hypot(x, y)
        density = np.clip(1 - r / radius + 0.62 * swell, 0, 1) * smoothstep(1.0, 0.72, r)
        density = blur(density, 1.1)
        thickness = blur(density, 6)
        light = np.gradient(thickness, axis=0) * 13 + np.gradient(thickness, axis=1) * 6
        shade = np.clip(0.70 + light + 0.30 * swell, 0.30, 1.0)
        # Holes open in the cloud as it thins, so it tears apart instead of just turning transparent.
        torn = smoothstep(0.02 + 0.42 * t, 0.42 + 0.42 * t, density)
        return np.dstack([shade, shade, shade, torn * (1 - t) ** 0.65 * smoothstep(-0.05, 0.08, t)])

    sheet = _sheet(size, paint)
    return colored(sheet[..., :3], sheet[..., 3])


def _heat(t):
    """Temperature 0 to 1 as the colour of burning gas."""
    stops = np.array([0.0, 0.22, 0.45, 0.68, 0.86, 1.0])
    ramp = np.array([(0.18, 0.03, 0.05), (0.62, 0.10, 0.05), (0.98, 0.36, 0.07),
                     (1.0, 0.68, 0.20), (1.0, 0.92, 0.58), (1.0, 1.0, 0.94)])
    return np.stack([np.interp(t, stops, ramp[:, c]) for c in range(3)], -1)


def fireball():
    size = 160
    r, _, x, y = polar(size)
    px, py = 0.8 * x + 0.6 * y, -0.6 * x + 0.8 * y

    def paint(index, t):
        radius = lerp(0.42, 0.98, 1 - (1 - t) ** 3)
        z = np.full_like(x, t * 1.4 + 3)
        curl = fbm3(px * 1.3 + 50, py * 1.3 + 50, z, 3, 131)
        n = fbm3(px * 2.3 + 0.7 * curl + 20, py * 2.3 + t * 0.7 + 0.7 * curl + 20, z, 6, 130, 0.56)
        body = np.clip(1.15 - r / radius + 0.75 * n, 0, 1) * smoothstep(1.0, 0.78, r)
        heat = np.clip(body * (1.75 - 1.35 * t) - 0.12 + 0.30 * n * (0.3 + t), 0, 1)
        alpha = smoothstep(0.03 + 0.10 * t, 0.30 + 0.35 * t, body) * smoothstep(1.02, 0.66, t)
        return np.dstack([_heat(heat), alpha])

    sheet = _sheet(size, paint)
    return colored(sheet[..., :3], sheet[..., 3])


def flame():
    """A licking tongue of fire. Loops, because the noise travels around a circle in time."""
    size = 160
    u, v = grid(size, size)
    x = u * 2 - 1
    height = 1 - v

    def paint(index, _):
        a = index / 16.0 * TAU
        z = np.sin(a) * 0.7 + 6 + np.zeros_like(x)
        drift = fbm3(x * 1.5 + 30 + np.cos(a) * 0.5, v * 1.7 + 30, z, 5, 140, 0.55)
        fine = fbm3(x * 4.0 + 60, v * 3.2 + 60 + np.cos(a) * 0.8, z * 1.5, 4, 141)
        sway = x + drift * 0.85 * height ** 1.05
        width = 0.66 * np.clip(1 - height, 0, 1) ** 0.72 * smoothstep(-0.03, 0.24, height)
        body = smoothstep(width, width * 0.10, np.abs(sway) + 0.22 * fine * height)
        heat = np.clip(body * (1.22 - 0.80 * height) + 0.20 * drift + 0.10 * fine, 0, 1)
        alpha = body * smoothstep(1.0, 0.78, height) * smoothstep(0.02, 0.10, height)
        return np.dstack([_heat(heat), alpha])

    sheet = _sheet(size, paint)
    return colored(sheet[..., :3], sheet[..., 3])


def shapes():
    """Small sprites, 8 to a row: things that scatter out of a spell."""
    cell, scale = 64, 8
    big = cell * scale
    names = []
    sheet = Image.new('L', (cell * 8, cell * 2), 0)

    def add(name, paint, soften=0.6, halo=0.0):
        tile = Image.new('L', (big, big), 0)
        paint(ImageDraw.Draw(tile), big / 2, big * 0.42)
        small = np.asarray(tile.resize((cell, cell), Image.LANCZOS)) / 255.0
        small = np.clip(blur(small, soften) + halo * blur(small, 4), 0, 1)
        i = len(names)
        sheet.paste(Image.fromarray((small * 255).astype(np.uint8)), ((i % 8) * cell, (i // 8) * cell))
        names.append(name)

    def star(points, inner, turn=-np.pi / 2):
        def paint(d, c, r):
            d.polygon([(c + np.cos(turn + i * np.pi / points) * r * (1 if i % 2 == 0 else inner),
                        c + np.sin(turn + i * np.pi / points) * r * (1 if i % 2 == 0 else inner))
                       for i in range(points * 2)], fill=255)
        return paint

    def petal(d, c, r):
        d.polygon([(c + r * 0.62 * np.sin(t) * (0.55 + 0.45 * np.cos(t * 0.5) ** 2) * (1 if t < np.pi else 1),
                    c - r * np.cos(t)) for t in np.linspace(0, TAU, 60)], fill=225)
        d.line((c, c + r * 0.9, c, c - r * 0.35), fill=150, width=10)

    def leaf(d, c, r):
        side = [(c + r * 0.5 * np.sin(np.pi * t) ** 0.8, c - r + 2 * r * t) for t in np.linspace(0, 1, 30)]
        d.polygon(side + [(2 * c - x, y) for x, y in reversed(side)], fill=215)
        d.line((c, c - r * 0.8, c, c + r), fill=110, width=12)
        for t in (0.3, 0.5, 0.7):
            y = c - r + 2 * r * t
            for s in (-1, 1):
                d.line((c, y, c + s * r * 0.33, y - r * 0.24), fill=120, width=8)

    def snowflake(d, c, r):
        for arm in range(6):
            a = arm * TAU / 6 + np.pi / 6
            px, py = np.cos(a), np.sin(a)
            d.line((c, c, c + px * r, c + py * r), fill=255, width=20)
            for t in (0.45, 0.72):
                for s in (-1, 1):
                    b = a + s * np.pi / 3
                    d.line((c + px * r * t, c + py * r * t, c + px * r * t + np.cos(b) * r * 0.3,
                            c + py * r * t + np.sin(b) * r * 0.3), fill=255, width=16)

    def feather(d, c, r):
        spine = [(c - r * 0.25 + r * 0.5 * t ** 1.5, c + r - 2 * r * t) for t in np.linspace(0, 1, 24)]
        for i, (x, y) in enumerate(spine[4:]):
            w = r * 0.42 * np.sin(np.pi * (i + 1) / 21) ** 0.7
            d.line((x, y, x - w, y - w * 0.8), fill=205, width=13)
            d.line((x, y, x + w, y - w * 0.5), fill=235, width=13)
        d.line(spine, fill=255, width=12)

    def heart(d, c, r):
        d.polygon([(c + r * 0.95 * np.sin(t) ** 3,
                    c - r * (0.80 * np.cos(t) - 0.33 * np.cos(2 * t) - 0.12 * np.cos(3 * t) - 0.05 * np.cos(4 * t)))
                   for t in np.linspace(0, TAU, 80)], fill=235)
        d.ellipse((c - r * 0.6, c - r * 0.6, c - r * 0.25, c - r * 0.25), fill=255)

    def bubble(d, c, r):
        d.ellipse((c - r, c - r, c + r, c + r), fill=36, outline=215, width=18)
        d.arc((c - r * 0.74, c - r * 0.74, c + r * 0.74, c + r * 0.74), 190, 265, fill=255, width=22)
        d.ellipse((c + r * 0.3, c + r * 0.34, c + r * 0.5, c + r * 0.54), fill=200)

    def droplet(d, c, r):
        d.polygon([(c + r * 0.55 * np.sin(t) * np.sin(t / 2) ** 1.4, c - r * np.cos(t)) for t in np.linspace(0, TAU, 60)],
                  fill=215)
        d.ellipse((c - r * 0.28, c + r * 0.25, c - r * 0.05, c + r * 0.55), fill=255)

    def curl(d, c, r):
        d.line([(c + r * 0.3 * np.sin(t * 2.2), c - r + 2 * r * t / 5.0) for t in np.linspace(0, 5, 60)], fill=240, width=52)

    def chip(d, c, r):
        d.polygon([(c - r * 0.55, c - r * 0.8), (c + r * 0.6, c - r * 0.6), (c + r * 0.5, c + r * 0.8), (c - r * 0.65, c + r * 0.55)],
                  fill=235)

    def shard(d, c, r):
        d.polygon([(c, c - r), (c + r * 0.34, c - r * 0.1), (c + r * 0.12, c + r), (c - r * 0.3, c + r * 0.2)], fill=170)
        d.polygon([(c, c - r), (c + r * 0.34, c - r * 0.1), (c + r * 0.02, c + r * 0.1)], fill=255)

    def zed(d, c, r):
        d.line((c - r * 0.6, c - r * 0.7, c + r * 0.6, c - r * 0.7, c - r * 0.6, c + r * 0.7, c + r * 0.6, c + r * 0.7),
               fill=255, width=58, joint='curve')

    def moon(d, c, r):
        d.ellipse((c - r, c - r, c + r, c + r), fill=245)
        d.ellipse((c - r * 0.45, c - r * 1.1, c + r * 1.35, c + r * 0.75), fill=0)

    def link(d, c, r):
        d.rounded_rectangle((c - r * 0.45, c - r, c + r * 0.45, c + r), r * 0.45, outline=245, width=54)

    add('sparkle', star(4, 0.13), 0.7, 0.7)
    add('star', star(5, 0.45), 0.6, 0.25)
    add('petal', petal)
    add('leaf', leaf)
    add('snowflake', snowflake, 0.5, 0.2)
    add('feather', feather)
    add('heart', heart)
    add('bubble', bubble)
    add('droplet', droplet)
    add('curl', curl)
    add('chip', chip)
    add('shard', shard)
    add('zed', zed)
    add('moon', moon)
    add('link', link)
    add('dot', lambda d, c, r: d.ellipse((c - r * 0.6, c - r * 0.6, c + r * 0.6, c + r * 0.6), fill=255), 3.0, 0.5)
    return white(np.asarray(sheet) / 255.0)


# ---------------------------------------------------------------- rune circles

class Circle:
    """Draws line art around a centre at four times the final size."""

    def __init__(self, size=1024, scale=2):
        self.size, self.big = size, size * scale
        self.image = Image.new('L', (self.big, self.big), 0)
        self.draw = ImageDraw.Draw(self.image)
        self.c = self.big / 2
        self.unit = self.big / 2 * 0.97

    def at(self, angle, radius):
        return self.c + np.cos(angle) * radius * self.unit, self.c + np.sin(angle) * radius * self.unit

    def ring(self, radius, width, level=255):
        r, w = radius * self.unit, width * self.unit
        self.draw.ellipse((self.c - r - w / 2, self.c - r - w / 2, self.c + r + w / 2, self.c + r + w / 2),
                          outline=level, width=max(1, round(w)))

    def arc(self, radius, width, start, end, level=255):
        r = radius * self.unit
        self.draw.arc((self.c - r, self.c - r, self.c + r, self.c + r), np.degrees(start), np.degrees(end),
                      fill=level, width=max(1, round(width * self.unit)))

    def line(self, points, width, level=255, closed=False):
        points = list(points) + ([points[0], points[1]] if closed else [])
        self.draw.line(points, fill=level, width=max(1, round(width * self.unit)), joint='curve')

    def fill(self, points, level=255):
        self.draw.polygon(points, fill=level)

    def dot(self, angle, radius, size, level=255, hollow=0.0):
        x, y = self.at(angle, radius)
        s = size * self.unit
        self.draw.ellipse((x - s, y - s, x + s, y + s), fill=0 if hollow else level, outline=level,
                          width=max(1, round((hollow or size) * self.unit)))

    def ticks(self, count, inner, outer, width, level=255, skip=None):
        for i in range(count):
            if skip and i % skip == 0:
                continue
            a = i * TAU / count
            self.draw.line((*self.at(a, inner), *self.at(a, outer)), fill=level, width=max(1, round(width * self.unit)))

    def star(self, points, step, radius, width, turn=-np.pi / 2, level=255):
        """A star polygon such as an octagram, drawn as one or more closed loops."""
        seen = set()
        for start in range(points):
            if start in seen:
                continue
            loop, i = [], start
            while i not in seen:
                seen.add(i)
                loop.append(self.at(turn + i * TAU / points, radius))
                i = (i + step) % points
            self.line(loop, width, level, closed=True)

    def rose(self, points, long, short, waist, turn=-np.pi / 2):
        """Compass rose with each point split into a lit and a shaded half."""
        for i in range(points):
            a = turn + i * TAU / points
            reach = long if i % 2 == 0 else short
            tip, middle = self.at(a, reach), self.at(a, 0.0)
            left, right = self.at(a - np.pi / points, waist), self.at(a + np.pi / points, waist)
            self.fill([tip, left, middle], 235)
            self.fill([tip, right, middle], 90)
            self.line([left, tip, right], 0.006, 255)

    def runes(self, count, radius, size, seed, level=255, width=0.0075):
        """A band of invented letters. Each is built from a stave and a few strokes on a small grid."""
        rng = np.random.default_rng(seed)
        nodes = [(0, 0), (0, 1), (0, 2), (1, 0), (1, 1), (1, 2)]
        for i in range(count):
            a = i * TAU / count
            strokes = [((0.5, 0), (0.5, 2))] if rng.random() < 0.7 else [((0, 0), (0, 2))]
            for _ in range(rng.integers(2, 4)):
                p, q = rng.choice(6, 2, replace=False)
                strokes.append((nodes[p], nodes[q]))
            out, along = np.array([np.cos(a), np.sin(a)]), np.array([-np.sin(a), np.cos(a)])

            def place(p):
                x, y = (p[0] - 0.5) * size * 0.62, (1 - p[1]) * size * 0.5
                q = out * (radius + y) + along * x
                return self.c + q[0] * self.unit, self.c + q[1] * self.unit

            for p, q in strokes:
                self.line([place(p), place(q)], width, level)
            if rng.random() < 0.4:
                x, y = place((rng.choice([-0.1, 1.1]), rng.choice([0.4, 1.6])))
                s = width * self.unit * 1.1
                self.draw.ellipse((x - s, y - s, x + s, y + s), fill=level)

    def texture(self, bloom=0.55):
        line = np.asarray(self.image.resize((self.size, self.size), Image.LANCZOS)) / 255.0
        halo = blur(line, self.size / 220) * 0.8 + blur(line, self.size / 60) * 0.9
        return white(np.clip(line + bloom * halo, 0, 1))


def circle_outer():
    """The band every circle shares: degree marks and two rows of runes, like a ship's compass card."""
    c = Circle()
    c.ring(0.985, 0.010)
    c.ring(0.955, 0.004)
    c.ticks(120, 0.925, 0.955, 0.0035, 200)
    c.ticks(24, 0.905, 0.955, 0.007)
    c.runes(44, 0.835, 0.085, 7)
    c.ring(0.770, 0.005)
    c.ring(0.750, 0.010)
    for i in range(8):
        a = i * TAU / 8
        c.dot(a, 0.985, 0.020, hollow=0.007)
        c.dot(a, 0.985, 0.007)
    return c.texture()


def circle_compass():
    c = Circle()
    c.ring(0.98, 0.006)
    c.star(8, 3, 0.965, 0.0075, level=210)
    c.ring(0.60, 0.005)
    c.ring(0.57, 0.010)
    c.runes(20, 0.505, 0.075, 19)
    c.ring(0.44, 0.006)
    c.rose(8, 0.42, 0.25, 0.10, 0.0)
    c.ring(0.10, 0.012)
    return c.texture()


def circle_ward():
    """Shields and shelters: a rosette of overlapping rings around a lantern."""
    c = Circle()
    c.ring(0.98, 0.009)
    for i in range(12):
        a = i * TAU / 12
        c.dot(a, 0.60, 0.355, level=170 if i % 2 else 235, hollow=0.0055)
    # The hollow dots above blank what they cover, so the rings are laid over again as plain outlines.
    for i in range(12):
        x, y = c.at(i * TAU / 12, 0.60)
        r = 0.355 * c.unit
        c.draw.ellipse((x - r, y - r, x + r, y + r), outline=170 if i % 2 else 235, width=max(1, round(0.0055 * c.unit)))
    for i in range(12):
        a = i * TAU / 12
        c.fill([c.at(a, 0.965), c.at(a - 0.035, 0.90), c.at(a, 0.835), c.at(a + 0.035, 0.90)], 245)
    middle = 0.485 * c.unit
    c.draw.ellipse((c.c - middle, c.c - middle, c.c + middle, c.c + middle), fill=0)
    c.ring(0.485, 0.010)
    c.runes(18, 0.415, 0.072, 23)
    c.ring(0.345, 0.006)
    c.ring(0.320, 0.010)

    def local(points):
        return [(c.c + x * c.unit, c.c + y * c.unit) for x, y in points]

    c.line(local([(-0.12, 0.17), (-0.155, -0.05), (-0.075, -0.17), (0.075, -0.17), (0.155, -0.05), (0.12, 0.17)]), 0.012, closed=True)
    c.line(local([(-0.06, -0.17), (0, -0.265), (0.06, -0.17)]), 0.010)
    c.fill(local([(0, -0.125), (0.052, 0.0), (0.048, 0.08), (0, 0.125), (-0.048, 0.08), (-0.052, 0.0)]))
    return c.texture()


def circle_lock():
    """Latchlift: the wards and tumblers of a great lock."""
    c = Circle()
    rng = np.random.default_rng(29)
    c.ring(0.98, 0.010)
    for i in range(36):
        a = i * TAU / 36
        depth = 0.05 + 0.10 * rng.random()
        half = TAU / 36 * 0.34
        c.fill([c.at(a - half, 0.965), c.at(a + half, 0.965), c.at(a + half, 0.965 - depth), c.at(a - half, 0.965 - depth)], 190)
    for radius, gaps in ((0.74, 5), (0.62, 3), (0.50, 4)):
        for i in range(gaps):
            start = i * TAU / gaps + radius * 7
            c.arc(radius, 0.032, start, start + TAU / gaps * 0.74, 225)
            c.dot(start, radius - 0.016, 0.026)
    c.ring(0.40, 0.007)
    c.dot(0, 0.0, 0.17, hollow=0.014)
    c.dot(-np.pi / 2, 0.045, 0.065)
    c.fill([(c.c - 0.035 * c.unit, c.c), (c.c + 0.035 * c.unit, c.c), (c.c + 0.06 * c.unit, c.c + 0.13 * c.unit), (c.c - 0.06 * c.unit, c.c + 0.13 * c.unit)])
    return c.texture()


def circle_tide():
    """Healing and movement: eight moon phases above interlaced waves."""
    c = Circle()
    c.ring(0.98, 0.008)
    c.ring(0.70, 0.006)
    for i in range(8):
        a = -np.pi / 2 + i * TAU / 8
        x, y = c.at(a, 0.84)
        r = 0.095 * c.unit
        c.draw.ellipse((x - r, y - r, x + r, y + r), fill=235)
        if i:
            shift = (i / 4.0 - 1.0) * 2 * r if i != 4 else 0
            side = r * 0.94
            c.draw.ellipse((x + shift - side, y - side, x + shift + side, y + side), fill=0)
            c.draw.ellipse((x - r, y - r, x + r, y + r), outline=150, width=max(1, round(0.004 * c.unit)))
    for phase in range(3):
        wave = [c.at(t, 0.56 + 0.085 * np.sin(t * 9 + phase * TAU / 3)) for t in np.linspace(0, TAU, 720)]
        c.line(wave, 0.009, 235 - phase * 40, closed=True)
    c.ring(0.42, 0.006)
    c.runes(16, 0.345, 0.07, 41)
    c.ring(0.27, 0.010)
    for arm in range(3):
        c.line([c.at(arm * TAU / 3 + t * 2.6, 0.025 + 0.215 * t) for t in np.linspace(0, 1, 60)], 0.016)
    return c.texture()


def circle_strike():
    """Attacks: hard angles and barbs pointing outward."""
    c = Circle()
    c.ring(0.98, 0.006)
    c.star(9, 4, 0.965, 0.007, level=215)
    for i in range(9):
        a = -np.pi / 2 + i * TAU / 9
        c.fill([c.at(a, 0.965), c.at(a - 0.07, 0.80), c.at(a, 0.845), c.at(a + 0.07, 0.80)], 245)
    c.ring(0.52, 0.010)
    c.runes(18, 0.455, 0.075, 53)
    c.ring(0.385, 0.005)
    c.star(3, 1, 0.37, 0.013)
    c.star(3, 1, 0.37, 0.007, turn=np.pi / 2, level=180)
    c.dot(0, 0.0, 0.075, hollow=0.013)
    c.dot(0, 0.0, 0.028)
    return c.texture()


def vignette():
    u, v = grid(512, 288)
    x, y = (u * 2 - 1), (v * 2 - 1)
    edge = np.clip((np.abs(x) ** 3.2 + np.abs(y) ** 3.2) ** (1 / 3.2), 0, 1.3)
    smoky = 0.09 * fbm(u, v, 5, 3, 4, 150)
    return white(smoothstep(0.42, 1.16, edge + smoky) ** 1.5)


# Everything else keeps to the inside of its picture and must not wrap round at the edges.
SEAMLESS = {'beam', 'strand', 'wisp', 'caustics', 'facets', 'frost', 'curtain'}

TEXTURES = {
    'glow': glow, 'soft': soft, 'flare': flare, 'spark': spark, 'shaft': shaft, 'curtain': curtain,
    'beam': beam, 'strand': strand, 'wisp': wisp, 'caustics': caustics, 'facets': facets,
    'ring': ring, 'crescent': crescent, 'scorch': scorch, 'cracks': cracks, 'frost': frost,
    'smoke': smoke, 'fireball': fireball, 'flame': flame, 'shapes': shapes, 'vignette': vignette,
    'circle_outer': circle_outer, 'circle_compass': circle_compass, 'circle_ward': circle_ward,
    'circle_lock': circle_lock, 'circle_tide': circle_tide, 'circle_strike': circle_strike,
}


def write(out):
    for name, paint in TEXTURES.items():
        out.image(f'textures/fx/{name}', paint, {'texture': {'blur': True, 'clamp': name not in SEAMLESS}})
