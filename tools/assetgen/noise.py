"""Noise and image maths shared by everything that paints pixels. All of it is deterministic."""
from functools import lru_cache

import numpy as np

TAU = np.pi * 2.0


def grid(width, height):
    """Pixel centres as two arrays, u to the right and v downwards, both 0 to 1."""
    return np.meshgrid((np.arange(width) + 0.5) / width, (np.arange(height) + 0.5) / height)


def polar(size):
    """Radius (1 at the middle of each edge) and angle of every pixel in a square."""
    u, v = grid(size, size)
    x, y = u * 2 - 1, v * 2 - 1
    return np.hypot(x, y), np.arctan2(y, x), x, y


def smoothstep(low, high, x):
    t = np.clip((x - low) / (high - low), 0.0, 1.0)
    return t * t * (3 - 2 * t)


def lerp(a, b, t):
    return a + (b - a) * t


def _fade(t):
    return t * t * t * (t * (t * 6 - 15) + 10)


def perlin(u, v, period_x, period_y, seed):
    """Gradient noise that tiles over the unit square, about -1 to 1."""
    angle = np.random.default_rng(seed).random((period_y, period_x)) * TAU
    x, y = u * period_x, v * period_y
    x0, y0 = np.floor(x).astype(int), np.floor(y).astype(int)
    fx, fy = x - x0, y - y0

    def corner(dx, dy):
        a = angle[(y0 + dy) % period_y, (x0 + dx) % period_x]
        return np.cos(a) * (fx - dx) + np.sin(a) * (fy - dy)

    sx, sy = _fade(fx), _fade(fy)
    top = lerp(corner(0, 0), corner(1, 0), sx)
    bottom = lerp(corner(0, 1), corner(1, 1), sx)
    return lerp(top, bottom, sy) * 1.5


def _slopes(size, seed):
    grads = np.random.default_rng(seed).normal(size=(size, size, size, 3))
    return grads / np.linalg.norm(grads, axis=-1, keepdims=True)


_few_slopes = lru_cache(maxsize=96)(_slopes)


def perlin3(x, y, z, seed, size=64):
    """Gradient noise over three free coordinates. Repeats every `size` units. Small sizes are kept for reuse."""
    grads = _few_slopes(size, seed) if size <= 32 else _slopes(size, seed)
    x0, y0, z0 = (np.floor(c).astype(int) for c in (x, y, z))
    fx, fy, fz = x - x0, y - y0, z - z0

    def corner(dx, dy, dz):
        g = grads[(z0 + dz) % size, (y0 + dy) % size, (x0 + dx) % size]
        return g[..., 0] * (fx - dx) + g[..., 1] * (fy - dy) + g[..., 2] * (fz - dz)

    sx, sy, sz = _fade(fx), _fade(fy), _fade(fz)
    layers = []
    for dz in (0, 1):
        top = lerp(corner(0, 0, dz), corner(1, 0, dz), sx)
        bottom = lerp(corner(0, 1, dz), corner(1, 1, dz), sx)
        layers.append(lerp(top, bottom, sy))
    return lerp(layers[0], layers[1], sz) * 1.6


def fbm(u, v, period_x, period_y, octaves, seed, gain=0.5):
    """Several sizes of tiling noise added up, about -1 to 1."""
    total, weight, amount = 0.0, 0.0, 1.0
    for octave in range(octaves):
        total = total + amount * perlin(u, v, period_x << octave, period_y << octave, seed + octave * 101)
        weight += amount
        amount *= gain
    return total / weight


def fbm3(x, y, z, octaves, seed, gain=0.5):
    total, weight, amount = 0.0, 0.0, 1.0
    for octave in range(octaves):
        total = total + amount * perlin3(x, y, z, seed + octave * 101)
        weight += amount
        amount *= gain
        # Turning each octave hides the square grid that the noise is built on.
        x, y, z = (1.6 * x + 1.2 * y) + 5.2, (-1.2 * x + 1.6 * y) + 1.3, z * 2.0 + 2.8
    return total / weight


def ridged(u, v, period_x, period_y, octaves, seed):
    """Thin bright creases on black, 0 to 1. Good for energy and cracks."""
    total, weight, amount = 0.0, 0.0, 1.0
    for octave in range(octaves):
        crease = 1.0 - np.abs(perlin(u, v, period_x << octave, period_y << octave, seed + octave * 57))
        total = total + amount * np.clip(crease, 0, 1) ** 4
        weight += amount
        amount *= 0.55
    return total / weight


def worley(u, v, cells, seed):
    """Distances to the nearest and second nearest scattered point, and the nearest one's number."""
    points = np.random.default_rng(seed).random((cells, cells, 2))
    x, y = u * cells, v * cells
    x0, y0 = np.floor(x).astype(int), np.floor(y).astype(int)
    first = np.full(u.shape, 9.0)
    second = np.full(u.shape, 9.0)
    owner = np.zeros(u.shape, int)
    for dy in (-1, 0, 1):
        for dx in (-1, 0, 1):
            cx, cy = (x0 + dx) % cells, (y0 + dy) % cells
            p = points[cy, cx]
            d = np.hypot(x0 + dx + p[..., 0] - x, y0 + dy + p[..., 1] - y)
            closer = d < first
            second = np.where(closer, first, np.minimum(second, d))
            owner = np.where(closer, cy * cells + cx, owner)
            first = np.where(closer, d, first)
    return first, second, owner


def blur(image, radius, wrap=False):
    """Gaussian blur of a 2D array."""
    if radius <= 0:
        return image
    reach = max(1, int(np.ceil(radius * 3)))
    kernel = np.exp(-0.5 * (np.arange(-reach, reach + 1) / radius) ** 2)
    kernel /= kernel.sum()
    out = image.astype(float)
    for axis in (0, 1):
        pad = [(0, 0), (0, 0)]
        pad[axis] = (reach, reach)
        padded = np.pad(out, pad, mode='wrap' if wrap else 'constant')
        out = np.apply_along_axis(lambda line: np.convolve(line, kernel, mode='valid'), axis, padded)
    return out
