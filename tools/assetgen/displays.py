"""How models are placed in hands, menus, frames and on the ground."""
import numpy as np

from .model import turned


def pose(rotation=(0, 0, 0), translation=(0, 0, 0), scale=1.0):
    scale = (scale,) * 3 if isinstance(scale, (int, float)) else scale
    return {'rotation': list(rotation), 'translation': list(translation), 'scale': list(scale)}


# In the first person the wand runs from the lower right corner towards the crosshair.
# In the third person it continues the line of sight while the arm hangs at the player's side.
WAND = {
    'firstperson_righthand': pose((13, 16, 0), (-1.4, 2.6, -3.0), 0.55),
    'firstperson_lefthand': pose((13, 16, 0), (-1.4, 2.6, -3.0), 0.55),
    'thirdperson_righthand': pose((74, 0, 0), (0, 6.0, 1.0), 0.65),
    'thirdperson_lefthand': pose((74, 0, 0), (0, 6.0, 1.0), 0.65),
    'gui': pose((82, -45, 62), (0.9, 0.9, 0), 0.50),
    'ground': pose((0, 0, 0), (0, 3, 0), 0.32),
    'fixed': pose((82, -45, 62), (0.9, 0.9, 0), 0.50),
    'head': pose((0, 0, 0), (0, 14, 0), 0.5),
}

# Brooms are carried upright beside the player and drawn from corner to corner in menus.
BROOM = {
    'firstperson_righthand': pose((62, 12, -8), (3.4, 5.0, -5.0), 0.50),
    'firstperson_lefthand': pose((62, 12, -8), (3.4, 5.0, -5.0), 0.50),
    'thirdperson_righthand': pose((160, 0, 0), (0, 3.0, 1.0), 0.72),
    'thirdperson_lefthand': pose((160, 0, 0), (0, 3.0, 1.0), 0.72),
    'gui': pose((82, -45, 70), (0.6, 0.6, 0), 0.40),
    'ground': pose((0, 0, 0), (0, 3, 0), 0.45),
    'fixed': pose((82, -45, 70), (0.6, 0.6, 0), 0.44),
    'head': pose((0, 0, 0), (0, 14, 0), 0.6),
}

# Tools modelled standing up, held like a sword.
TOOL = {
    'firstperson_righthand': pose((0, -90, -24), (0.4, 3.0, 0.6), 0.44),
    'firstperson_lefthand': pose((0, 90, 24), (0.4, 3.0, 0.6), 0.44),
    'thirdperson_righthand': pose((0, -90, 10), (0, 6.5, 0.5), 0.78),
    'thirdperson_lefthand': pose((0, 90, -10), (0, 6.5, 0.5), 0.78),
    'gui': pose((0, 24, -45), (-1.4, -1.4, 0), 0.72),
    'ground': pose((0, 0, 0), (0, 3, 0), 0.5),
    'fixed': pose((0, 180, -45), (0, 0, 0), 0.75),
    'head': pose((0, 0, 0), (0, 14, 0), 0.8),
}

# Things about the size of a fist.
TRINKET = {
    'firstperson_righthand': pose((4, 28, 0), (0.6, 3.4, 0.4), 0.44),
    'firstperson_lefthand': pose((4, 28, 0), (0.6, 3.4, 0.4), 0.44),
    'thirdperson_righthand': pose((70, 0, 0), (0, 3.0, 1.4), 0.46),
    'thirdperson_lefthand': pose((70, 0, 0), (0, 3.0, 1.4), 0.46),
    'gui': pose((22, 212, 0), (0, 0, 0), 0.92),
    'ground': pose((0, 0, 0), (0, 3, 0), 0.42),
    'fixed': pose((0, 180, 0), (0, 0, 0), 0.8),
    'head': pose((0, 180, 0), (0, 13, 0), 0.8),
}

# Blocks, placed the way the game places its own.
BLOCK = {
    'firstperson_righthand': pose((0, 45, 0), (0, 0, 0), 0.40),
    'firstperson_lefthand': pose((0, 225, 0), (0, 0, 0), 0.40),
    'thirdperson_righthand': pose((75, 45, 0), (0, 2.5, 0), 0.375),
    'thirdperson_lefthand': pose((75, 45, 0), (0, 2.5, 0), 0.375),
    'gui': pose((30, 225, 0), (0, 0, 0), 0.625),
    'ground': pose((0, 0, 0), (0, 3, 0), 0.25),
    'fixed': pose((0, 0, 0), (0, 0, 0), 0.5),
    'head': pose((0, 180, 0), (0, 13, 0), 1.0),
}


def adjusted(base, **changes):
    """A copy of a set of poses with some of them replaced."""
    return {**base, **changes}


# The head of the paddle is so big that it has to stay further out of the way.
PADDLE = adjusted(TOOL, firstperson_righthand=pose((0, -90, -20), (1.7, 2.2, 0.4), 0.34),
                  firstperson_lefthand=pose((0, 90, 20), (1.7, 2.2, 0.4), 0.34))


def framed(model, poses, fill=0.94, largest=1.2):
    """Scales and centres a model so that it fills an inventory slot and an item frame."""
    poses = dict(poses)
    corners = np.concatenate([f.corners for s in model.solids for f in s.faces]) - 8
    for name, share in (('gui', fill), ('fixed', fill)):
        x, y, z = poses[name]['rotation']
        placed = corners @ (turned('x', x) @ turned('y', y) @ turned('z', z)).T
        lo, hi = placed.min(0), placed.max(0)
        scale = min(largest, 16 * share / max(hi[0] - lo[0], hi[1] - lo[1]))
        shift = -(lo + hi) / 2 * scale
        poses[name] = pose((x, y, z), [round(float(shift[0]), 2), round(float(shift[1]), 2), 0], round(float(scale), 3))
    return poses
