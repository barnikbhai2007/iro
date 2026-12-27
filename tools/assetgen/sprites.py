"""Pixel art drawn as text, one letter per pixel, so that anyone can change an icon in a text editor.

A dot is empty. The other letters pick a tone from the ramps given to `sprite`: 0-5 from the first ramp
(0 is its dark line, 3 the plain colour, 5 the glint), a-f from the second, g-l from the third, m-r from
the fourth and s-x from the fifth. Capital letters stand for single colours.
"""
import numpy as np
from PIL import Image

from .color import Ramp, rgb

TONES = ('012345', 'abcdef', 'ghijkl', 'mnopqr', 'stuvwx')


def sprite(art, *ramps, outline=False, size=16, **single):
    """Turns a drawing into a picture. outline: adds a dark line around everything that has room for one."""
    rows = [row.strip() for row in art.strip().splitlines()]
    wrong = [f'row {n} has {len(row)}' for n, row in enumerate(rows) if len(row) != len(rows[0])]
    if wrong or size and (len(rows) != size or len(rows[0]) != size):
        raise ValueError(f'the drawing is {len(rows[0])}x{len(rows)}: {", ".join(wrong)}')
    ink, line = {}, {}
    for letters, ramp in zip(TONES, ramps):
        tones = ramp.stops if isinstance(ramp, Ramp) else [rgb(tone) for tone in ramp]
        for letter, tone in zip(letters, tones):
            ink[letter], line[letter] = tone, tones[0]
    for letter, tone in single.items():
        ink[letter] = line[letter] = rgb(tone) if isinstance(tone, str) else tone
    sheet = np.zeros((len(rows), len(rows[0]), 4))
    for y, row in enumerate(rows):
        for x, letter in enumerate(row):
            if letter != '.':
                sheet[y, x] = (*ink[letter], 1)
    if outline:
        for y, row in enumerate(rows):
            for x, letter in enumerate(row):
                near = [rows[v][u] for u, v in ((x, y + 1), (x, y - 1), (x + 1, y), (x - 1, y)) if 0 <= u < len(row) and 0 <= v < len(rows)]
                touched = [n for n in near if n != '.']
                if letter == '.' and touched:
                    sheet[y, x] = (*line[touched[0]], 1)
    return picture(sheet)


def picture(sheet):
    return Image.fromarray(np.rint(np.clip(sheet, 0, 1) * 255).astype(np.uint8), 'RGBA')


def paste(under, over, x, y):
    """Lays one picture on another and returns the result."""
    out = under.copy()
    out.alpha_composite(over, (x, y))
    return out
