"""Low-poly modelling: a few boxes, one small texture per model, and two writers.

Block and item models are plain vanilla JSON that opens in Blockbench, so their boxes are turned around
one axis in steps of 22.5 degrees. Creatures use our own mesh format, which allows any turn.
Units are sixteenths of a block and so are texels. Up is +y and the front is -z.
"""
import math

import numpy as np
from PIL import Image

from .material import AXES, Material, Shared, Spot
from .noise import TAU

# Outward direction, then the corners top-left, bottom-left, bottom-right and top-right as the game reads them.
SIDES = {
    'down': ((0, -1, 0), ((0, 0, 1), (0, 0, 0), (1, 0, 0), (1, 0, 1))),
    'up': ((0, 1, 0), ((0, 1, 0), (0, 1, 1), (1, 1, 1), (1, 1, 0))),
    'north': ((0, 0, -1), ((1, 1, 0), (1, 0, 0), (0, 0, 0), (0, 1, 0))),
    'south': ((0, 0, 1), ((0, 1, 1), (0, 0, 1), (1, 0, 1), (1, 1, 1))),
    'west': ((-1, 0, 0), ((0, 1, 0), (0, 0, 0), (0, 0, 1), (0, 1, 1))),
    'east': ((1, 0, 0), ((1, 1, 1), (1, 0, 1), (1, 0, 0), (1, 1, 0))),
}
OCTAGON = 2 * math.tan(math.radians(22.5))


def turned(axis, degrees):
    """Rotation matrix around one axis, the way the game turns model parts."""
    c, s = math.cos(math.radians(degrees)), math.sin(math.radians(degrees))
    a = AXES[axis]
    b, d = (a + 1) % 3, (a + 2) % 3
    m = np.eye(3)
    m[b, b], m[b, d], m[d, b], m[d, d] = c, -s, s, c
    return m


def vec(*xyz):
    return np.array(xyz[0] if len(xyz) == 1 else xyz, float)


class Face:
    """A flat outline seen from outside, with its corners running anticlockwise from the top left."""

    def __init__(self, solid, name, corners, normal, down=None):
        self.solid, self.name = solid, name
        self.corners = np.asarray(corners, float)
        self.normal = np.asarray(normal, float)
        # Picture axes on the face. Boxes give theirs, other shapes point the picture's bottom downhill.
        if down is None:
            down = self.corners[1] - self.corners[0]
        down = down - self.normal * np.dot(down, self.normal)
        self.v = down / np.linalg.norm(down)
        self.u = np.cross(self.v, self.normal)
        self.hidden = False
        self.patch = None


class Solid:
    """A convex piece of one material. `turn` and `origin` say how it was rotated from its own frame."""

    def __init__(self, material, faces, center, size, along, seed, turn=None, origin=(0, 0, 0), box=None, spin=None, solid=True, walls=None):
        self.material, self.center, self.size, self.along, self.seed = material, vec(center), vec(size), along, seed
        self.turn = np.eye(3) if turn is None else turn
        self.origin = vec(origin)
        self.box, self.spin = box, spin
        self.occludes = solid and getattr(material, 'ao', 1) > 0.5
        self.faces = [Face(self, name, self.place(np.asarray(c, float)), self.turn @ vec(n), None if d is None else self.turn @ vec(d))
                      for name, c, n, d in faces]
        # The planes that bound it, which also count for sides that are left open.
        walls = walls or [(n, np.asarray(c, float)[0]) for _, c, n, _ in faces]
        self.normals = np.array([self.turn @ vec(n) for n, _ in walls])
        self.reach = np.array([n @ self.place(vec(at)) for n, (_, at) in zip(self.normals, walls)])

    def place(self, points):
        return (points - self.origin) @ self.turn.T + self.origin

    def unplace(self, points):
        return (points - self.origin) @ self.turn + self.origin

    def contains(self, points, margin=0.0):
        inside = np.ones(points.shape[:-1], bool)
        for n, d in zip(self.normals, self.reach):
            inside &= points @ n < d - margin
        return inside


class Part:
    """A piece of a creature that moves as one. The pivot is where it is attached."""

    def __init__(self, name, pivot, parent):
        self.name, self.pivot, self.parent = name, vec(pivot), parent
        self.solids, self.children = [], []


class Model:
    def __init__(self, density=1, seed=1):
        """density: texels per unit."""
        self.density, self.seed = density, seed
        self.root = Part('root', (0, 0, 0), None)
        self.parts = {'root': self.root}
        self.current = self.root
        self.texture = None
        self._count = 0

    # ------------------------------------------------------------ building

    @property
    def solids(self):
        return [s for part in self.parts.values() for s in part.solids]

    def part(self, name, pivot, parent=None):
        """Starts a new moving part. Everything added after this belongs to it."""
        parent = self.parts[parent] if parent else self.root
        self.current = self.parts[name] = Part(name, pivot, parent)
        parent.children.append(self.current)
        return self.current

    def _add(self, *args, **kwargs):
        self._count += 1
        solid = Solid(*args, seed=self.seed * 1000 + self._count, **kwargs)
        self.current.solids.append(solid)
        return solid

    def box(self, lo, hi, material, turn=None, about=None, along=None, skip=(), only=None):
        """A box from one corner to the other. turn: axis and degrees, about: the point it turns around."""
        lo, hi = np.minimum(vec(lo), vec(hi)), np.maximum(vec(lo), vec(hi))
        size = hi - lo
        along = AXES[along] if along else int(np.argmax(size))
        faces, walls = [], []
        for name, (normal, picks) in SIDES.items():
            walls.append((normal, hi if sum(normal) > 0 else lo))
            if name in skip or only and name not in only:
                continue
            flat = min(size[a] for a in range(3) if not normal[a]) < 1e-6
            if not flat:
                faces.append((name, [np.where(p, hi, lo) for p in picks], normal, None))
        about = (lo + hi) / 2 if about is None else vec(about)
        matrix = turned(*turn) if turn else None
        return self._add(material, faces, (lo + hi) / 2, size, along, turn=matrix, origin=about,
                         box=(lo, hi), spin=(turn[0], turn[1], about) if turn else None, solid=min(size) > 0.01, walls=walls)

    def block(self, center, size, material, **kwargs):
        """A box given by its middle and its size."""
        half = vec(size) / 2
        return self.box(vec(center) - half, vec(center) + half, material, **kwargs)

    def rod(self, axis, center, radius, start, end, material, caps=True):
        """An eight-sided bar along an axis, made of four crossing boxes.

        center: the two other coordinates, in x-y-z order. radius: from the middle to a flat side.
        """
        a = AXES[axis]
        skip = () if caps else (('west', 'east'), ('down', 'up'), ('north', 'south'))[a]
        b, c = [i for i in range(3) if i != a]
        side = radius * OCTAGON / 2
        for k, (w, h, angle) in enumerate(((radius, side, 0), (side, radius, 0), (radius, side, 45), (radius, side, -45))):
            lo, hi, mid = np.zeros(3), np.zeros(3), np.zeros(3)
            slip = 0.012 * k  # keeps the overlapping ends from flickering
            lo[a], hi[a] = start + slip, end - slip
            lo[b], hi[b] = center[0] - w, center[0] + w
            lo[c], hi[c] = center[1] - h, center[1] + h
            mid[a], mid[b], mid[c] = (start + end) / 2, center[0], center[1]
            self.box(lo, hi, material, turn=(axis, angle) if angle else None, about=mid, along=axis, skip=skip)

    def ring(self, axis, center, radius, width, start, end, material, parts=range(8)):
        """An eight-sided hoop. radius: from the middle to the outside, width: how thick the hoop is."""
        a = AXES[axis]
        b, c = [i for i in range(3) if i != a]
        half = radius * OCTAGON / 2
        for k in parts:
            quarter, tilt = divmod(k, 2)
            lo, hi, mid = np.zeros(3), np.zeros(3), np.zeros(3)
            mid[a], mid[b], mid[c] = (start + end) / 2, center[0], center[1]
            slip = 0.012 * tilt
            lo[a], hi[a] = start + slip, end - slip
            out, over = ((b, 1), c) if quarter == 0 else ((c, 1), b) if quarter == 1 else ((b, -1), c) if quarter == 2 else ((c, -1), b)
            near, far = sorted((out[1] * (radius - width), out[1] * radius))
            lo[out[0]], hi[out[0]] = mid[out[0]] + near, mid[out[0]] + far
            lo[over], hi[over] = mid[over] - half, mid[over] + half
            self.box(lo, hi, material, turn=(axis, 45 if a != 1 else -45) if tilt else None, about=mid, along='xyz'[over])

    def cone(self, base, tip, bottom, top, material, sides=8, squash=1.0, phase=0.5, caps='both', along=1, hollow=False):
        """Creatures only: a straight-sided cone or cylinder between two points. Things can be seen inside a hollow one."""
        base, tip = vec(base), vec(tip)
        up = tip - base
        length = np.linalg.norm(up)
        up = up / length
        side = np.cross(up, vec(0, 0, 1) if abs(up[2]) < 0.9 else vec(1, 0, 0))
        side /= np.linalg.norm(side)
        turn = np.stack([side, up, np.cross(side, up)], 1)
        angles = (np.arange(sides) + phase) * TAU / sides
        ring = np.stack([np.cos(angles), np.zeros(sides), np.sin(angles) * squash], 1)
        scale = 1 / math.cos(math.pi / sides)
        low, high = ring * bottom * scale, ring * top * scale + vec(0, length, 0)
        faces = []
        for i in range(sides):
            j = (i + 1) % sides
            # Seen from outside, the next corner round is on the left.
            corners = [high[j], low[j], low[i], high[i]]
            if top < 1e-6:
                corners = [high[i], low[j], low[i]]
            elif bottom < 1e-6:
                corners = [high[j], low[i], high[i]]
            normal = np.cross(corners[1] - corners[0], corners[2] - corners[0])
            middle = (low[i] + low[j] + high[i] + high[j]) / 4
            if np.dot(normal, middle * vec(1, 0, 1)) < 0:
                corners, normal = corners[::-1], -normal
            faces.append((f'side{i}', corners, normal / np.linalg.norm(normal), (0, -1, 0)))
        ends = [('bottom', low, (0, -1, 0), (0, 0, 1)), ('top', high[::-1], (0, 1, 0), (0, 0, 1))]
        walls = [(normal, np.asarray(c)[0] + base) for _, c, normal, _ in faces + ends]
        faces += [end for end, width in zip(ends, (bottom, top)) if caps in ('both', end[0]) and width > 1e-6]
        wide = max(bottom, top)
        faces = [(n, np.asarray(c) + base, normal, down) for n, c, normal, down in faces]
        return self._add(material, faces, base + vec(0, length / 2, 0), (wide * 2, length, wide * 2 * squash), along, turn=turn, origin=base,
                         walls=walls, solid=not hollow)

    def hull(self, corners, material, turn=None, about=None, along=1, skip=()):
        """Creatures only: a box whose eight corners can sit anywhere, for wedges and tapered limbs.

        corners: maps each of (x, y, z) in 0/1 to a point, or a function that does.
        """
        at = corners if callable(corners) else lambda *k: corners[k]
        points = {(x, y, z): vec(at(x, y, z)) for x in (0, 1) for y in (0, 1) for z in (0, 1)}
        every = np.array(list(points.values()))
        middle = every.mean(0)
        faces, walls = [], []
        for name, (_, picks) in SIDES.items():
            c = [points[p] for p in picks]
            normal = np.cross(c[2] - c[0], c[1] - c[3])
            if np.linalg.norm(normal) < 1e-6:
                continue
            normal = normal / np.linalg.norm(normal)
            if np.dot(normal, np.mean(c, 0) - middle) < 0:
                normal = -normal
            walls.append((normal, c[0]))
            if name not in skip:
                faces.append((name, c, normal, c[1] + c[2] - c[0] - c[3]))
        lo, hi = every.min(0), every.max(0)
        matrix = turned(*turn) if isinstance(turn, tuple) else turn
        return self._add(material, faces, middle, hi - lo, along, turn=matrix, origin=middle if about is None else vec(about), walls=walls)

    def sheet(self, corners, material, along=1):
        """Creatures only: a flat four-cornered sheet with a picture on both sides, for fins and cloth."""
        c = [vec(p) for p in corners]
        normal = np.cross(c[2] - c[0], c[1] - c[3])
        normal /= np.linalg.norm(normal)
        down = c[1] + c[2] - c[0] - c[3]
        every = np.array(c)
        lo, hi = every.min(0), every.max(0)
        front = ('front', c, normal, down)
        back = ('back', c[::-1], -normal, down)
        return self._add(material, [front, back], (lo + hi) / 2, np.maximum(hi - lo, 0.01), along, solid=False)

    # ------------------------------------------------------------ painting

    def bake(self):
        """Paints every visible face and packs them into one texture."""
        if self.texture is not None:
            return self
        blockers = [s for s in self.solids if s.occludes]
        patches = []
        for solid in self.solids:
            for number, face in enumerate(solid.faces):
                if isinstance(solid.material, Shared):
                    continue
                patch = self._paint(solid, face, number, blockers)
                if patch is not None:
                    patches.append((face, patch))
        self.texture = _pack(patches)
        for solid in self.solids:
            solid.faces = [f for f in solid.faces if not f.hidden]
        return self

    def _paint(self, solid, face, number, blockers):
        x, y = face.corners @ face.u, face.corners @ face.v
        x0, y0, wide, high = x.min(), y.min(), np.ptp(x), np.ptp(y)
        w, h = max(1, round(wide * self.density)), max(1, round(high * self.density))
        gu, gv = np.meshgrid((np.arange(w) + 0.5) / w, (np.arange(h) + 0.5) / h)
        level = np.dot(face.corners[0], face.normal)
        p = (x0 + gu * wide)[..., None] * face.u + (y0 + gv * high)[..., None] * face.v + level * face.normal
        # Texels outside a slanted outline copy the nearest place inside it.
        p = _pull_inside(p, face)
        above = p + face.normal * 0.03
        covered = np.zeros((h, w), bool)
        for other in blockers:
            if other is not solid:
                covered |= other.contains(above, 0.004)
        if not solid.occludes and solid.material.alpha < 1:
            # Panes of the same glass melt together.
            for other in self.solids:
                if other is not solid and other.material is solid.material:
                    covered |= other.contains(above, 0.004)
        if covered.all():
            face.hidden = True
            return None

        own = solid.unplace(p)
        lo = solid.center - solid.size / 2
        local = np.clip((own - lo) / np.maximum(solid.size, 1e-6), 0, 1)
        left, top = gu * w - 0.5, gv * h - 0.5
        edge = (left, w - 1 - left, top, h - 1 - top)
        spot = Spot(p, own, face.normal, solid.turn.T @ face.normal, local, solid.center, solid.size, edge,
                    solid.seed * 16 + number, solid.along)
        material = solid.material
        light = material.edge * _edges(*edge)
        if material.ao:
            light = light - material.ao * _touching(above, face, solid, blockers)
        color, alpha = material.paint(spot, light)
        return np.dstack([np.clip(color, 0, 1), np.clip(alpha, 0, 1)])

    # ------------------------------------------------------------ writing

    def vanilla(self, texture, display=None, parent=None, extra=None, flat_light=False, particle=None, ambient=None):
        """The model as a block or item JSON file. `texture` is the id its picture is saved under."""
        self.bake()
        height, width = self.texture.shape[:2]
        names = {'0': texture}
        elements = []
        for solid in self.solids:
            if solid.box is None:
                raise ValueError('only boxes can be written as a block model')
            lo, hi = solid.box
            if lo.min() < -16.001 or hi.max() > 32.001:
                raise ValueError(f'box from {lo} to {hi} leaves the space a model may use')
            element = {'from': _tidy(lo), 'to': _tidy(hi)}
            if solid.spin:
                axis, angle, about = solid.spin
                if angle not in (-45, -22.5, 22.5, 45):
                    raise ValueError(f'{angle} degrees is not allowed in a block model')
                element['rotation'] = {'angle': angle, 'axis': axis, 'origin': _tidy(about)}
            if solid.material.glows:
                element['shade'] = False
            faces = {}
            for face in solid.faces:
                if isinstance(solid.material, Shared):
                    key = next((k for k, v in names.items() if v == solid.material.texture), str(len(names)))
                    names[key] = solid.material.texture
                    entry = {'uv': _tidy(solid.material.uv), 'texture': f'#{key}'}
                else:
                    x, y, w, h = face.patch
                    entry = {'uv': _tidy((x / width * 16, y / height * 16, (x + w) / width * 16, (y + h) / height * 16)), 'texture': '#0'}
                if solid.material.glows:
                    entry['tintindex'] = GLOW
                elif solid.material.alpha < 1:
                    entry['tintindex'] = GLASS
                cull = _cull_side(solid, face)
                if cull:
                    entry['cullface'] = cull
                faces[face.name] = entry
            if faces:
                element['faces'] = faces
                elements.append(element)
        names['particle'] = particle or texture
        data = {'credit': 'Made by tools/generate_assets.py'}
        if parent:
            data['parent'] = parent
        if ambient is not None:
            data['ambientocclusion'] = ambient
        if flat_light:
            data['gui_light'] = 'front'
        data['texture_size'] = [width, height]
        data['textures'] = names
        data['elements'] = elements
        if display:
            data['display'] = display
        data.update(extra or {})
        return data

    def mesh(self):
        """The model as parts and quads for our own mesh loader."""
        self.bake()
        height, width = self.texture.shape[:2]

        def write(part):
            solid, glow, glass = [], [], []
            for piece in part.solids:
                for face in piece.faces:
                    x, y, w, h = face.patch
                    fu, fv = face.corners @ face.u, face.corners @ face.v
                    u = (x + (fu - fu.min()) / max(np.ptp(fu), 1e-9) * w) / width
                    v = (y + (fv - fv.min()) / max(np.ptp(fv), 1e-9) * h) / height
                    points = [[*(c - part.pivot), a, b] for c, a, b in zip(face.corners, u, v)]
                    target = glow if piece.material.glows else glass if piece.material.alpha < 1 else solid
                    for quad in _quads(len(points)):
                        target.append([*(round(float(n), 4) for n in face.normal), *(round(float(n), 5) for i in quad for n in points[i])])
            data = {'name': part.name, 'pivot': _tidy(part.pivot - (part.parent.pivot if part.parent else 0))}
            if solid:
                data['quads'] = solid
            if glow:
                data['glow'] = glow
            if glass:
                data['glass'] = glass
            if part.children:
                data['children'] = [write(child) for child in part.children]
            return data

        return write(self.root)

    def bounds(self):
        corners = np.concatenate([f.corners for s in self.solids for f in s.faces])
        return corners.min(0), corners.max(0)

    def image(self):
        self.bake()
        return Image.fromarray(np.rint(self.texture * 255).astype(np.uint8), 'RGBA')


# Tint numbers that mark special faces: lit by themselves, and see-through. GlowingModel in the client looks for them.
GLOW, GLASS = 15, 14


def _quads(count):
    """Splits an outline into four-cornered pieces. A leftover triangle repeats its last corner."""
    out, start = [], 1
    while start < count - 1:
        third = min(start + 2, count - 1)
        out.append((0, start, start + 1, third))
        start += 2
    return out


def _tidy(values):
    return [int(v) if float(v).is_integer() else round(float(v), 4) for v in values]


def _edges(left, right, top, bottom):
    """One tone up along the top and left edges and one down along the others, on faces with room for it."""
    lit = (left < 1) & (left + right >= 1) | (top < 1) & (top + bottom >= 1)
    dark = (right < 1) & (left + right >= 2) | (bottom < 1) & (top + bottom >= 2)
    return lit * 1.0 - dark * 1.0


def _touching(points, face, solid, blockers):
    """1 for texels right beside another piece that stands on this face, else 0."""
    near = np.zeros(points.shape[:2], bool)
    for other in blockers:
        if other is not solid:
            for step in (face.u, -face.u, face.v, -face.v):
                near |= other.contains(points + step, 0.004)
    return near * 1.0


def _cull_side(solid, face):
    """Faces on the edge of the block space can be skipped when a solid block covers them."""
    if solid.spin or not (solid.box[0].min() >= 0 and solid.box[1].max() <= 16):
        return None
    axis = int(np.argmax(np.abs(face.normal)))
    edge = 16 if face.normal[axis] > 0 else 0
    return face.name if abs(face.corners[0][axis] - edge) < 1e-6 else None


def _pull_inside(p, face):
    count = len(face.corners)
    middle = face.corners.mean(0)
    for i in range(count):
        a, b = face.corners[i], face.corners[(i + 1) % count]
        inward = np.cross(face.normal, b - a)
        length = np.linalg.norm(inward)
        if length < 1e-9:
            continue
        inward /= length
        if np.dot(middle - a, inward) < 0:
            inward = -inward
        short = np.minimum((p - a) @ inward - 0.02, 0)
        p = p - short[..., None] * inward
    return p


def _pack(patches):
    """Puts the painted faces on a texture whose sides are powers of two, with a border copied around each."""
    order = sorted(range(len(patches)), key=lambda i: (-patches[i][1].shape[0], -patches[i][1].shape[1], i))
    area = sum((p.shape[0] + 2) * (p.shape[1] + 2) for _, p in patches)
    widest = max((p.shape[1] + 2 for _, p in patches), default=1)
    width = height = 16
    while True:
        if width >= widest and width * height >= area:
            places = _shelves([patches[i][1].shape[:2] for i in order], width, height)
            if places:
                break
        if width <= height:
            width *= 2
        else:
            height *= 2
    sheet = np.zeros((height, width, 4))
    for i, (x, y) in zip(order, places):
        face, patch = patches[i]
        h, w = patch.shape[:2]
        sheet[y:y + h + 2, x:x + w + 2] = np.pad(patch, ((1, 1), (1, 1), (0, 0)), mode='edge')
        face.patch = (x + 1, y + 1, w, h)
    return sheet


def _shelves(shapes, width, height):
    """Rows of patches, tallest first. A patch may stack on a shorter one if there is room above it."""
    skyline = [0] * width
    places = []
    for h, w in shapes:
        h, w = h + 2, w + 2
        best = None
        x = 0
        while x + w <= width:
            y = max(skyline[x:x + w])
            if y + h <= height and (best is None or y < best[1]):
                best = (x, y)
            x += 1
        if best is None:
            return None
        x, y = best
        skyline[x:x + w] = [y + h] * w
        places.append(best)
    return places
