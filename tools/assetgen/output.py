"""Collects everything the generator makes and writes it into the mod's resources."""
import io
import json
import time
from concurrent.futures import ProcessPoolExecutor
from pathlib import Path

from .displays import framed

RESOURCES = Path(__file__).resolve().parents[2] / 'src/main/resources'
ASSETS = 'assets/wizardingcraft/'

# The generator owns these folders completely: whatever it did not make on this run is deleted.
OWNED = (*(ASSETS + folder for folder in ('textures', 'models', 'blockstates', 'geometry', 'lang')),
         'data/wizardingcraft/loot_table', 'data/wizardingcraft/tags', 'data/wizardingcraft/damage_type', 'data/wizardingcraft/recipe',
         'data/wizardingcraft/advancement', 'data/minecraft/tags')


def _png(image):
    buffer = io.BytesIO()
    image.save(buffer, 'PNG', optimize=True)
    return buffer.getvalue()


def _text(data, indent=2):
    separators = (',', ':') if indent is None else None
    return (json.dumps(data, indent=indent, separators=separators, ensure_ascii=False) + '\n').encode()


# Jobs run in several processes. Each returns the files it made.

def _paint(path, paint, args):
    return {path + '.png': _png(paint(*args) if callable(paint) else paint)}


def _sculpt(path, build, args, poses, fit, options):
    model = build(*args)
    data = model.vanilla(f'wizardingcraft:{path}', display=framed(model, poses) if fit else poses, **options)
    return {f'textures/{path}.png': _png(model.image()), f'models/{path}.json': _text(data)}


def _weave(name, build, args):
    model = build(*args)
    data = {'credit': 'Made by tools/generate_assets.py', **model.mesh()}
    return {f'textures/entity/{name}.png': _png(model.image()), f'geometry/{name}.json': _text(data, None)}


def _work(job):
    task, *args = job
    start = time.perf_counter()
    try:
        made = task(*args)
    except Exception as error:
        raise RuntimeError(f'{args[0]}: {error}') from error
    return args[0], made, time.perf_counter() - start


class Output:
    def __init__(self):
        self._jobs = []
        self._files = {}

    def image(self, path, paint, meta=None, args=()):
        """Adds a picture, given either as an image or as a function that paints one."""
        self._jobs.append((_paint, path, paint, args))
        if meta:
            self.json(path + '.png.mcmeta', meta)

    def model(self, path, build, args=(), poses=None, fit=False, **options):
        """Adds a block or item model together with its texture. fit: scale it to fill an inventory slot."""
        self._jobs.append((_sculpt, path, build, args, poses, fit, options))

    def mesh(self, name, build, args=()):
        """Adds a shape in our own format, for creatures and other things that move."""
        self._jobs.append((_weave, name, build, args))

    def json(self, path, data):
        self._add(ASSETS + (path if path.endswith('.mcmeta') else path + '.json'), _text(data))

    def data(self, path, data):
        """Adds a file the server reads, such as a loot table. The path starts below the data folder."""
        self._add(f'data/{path}.json', _text(data))

    def _add(self, name, content):
        if name in self._files:
            raise ValueError(f'{name} is made twice')
        self._files[name] = content

    def save(self, complete=True):
        """Runs all jobs and writes what changed. complete: also delete files that were not made this time."""
        slowest = []
        with ProcessPoolExecutor() as pool:
            for name, made, seconds in pool.map(_work, self._jobs):
                slowest.append((seconds, name))
                for path, data in made.items():
                    self._add(ASSETS + path, data)
        changed = sum(self._write(RESOURCES / name, data) for name, data in self._files.items())
        removed = self._delete_leftovers() if complete else 0
        size = sum(len(data) for data in self._files.values()) / 1e6
        print(f'{len(self._files)} files, {size:.1f} MB. {changed} changed, {removed} removed.')
        return sorted(slowest, reverse=True)

    @staticmethod
    def _write(path, data):
        if path.exists() and path.read_bytes() == data:
            return False
        path.parent.mkdir(parents=True, exist_ok=True)
        path.write_bytes(data)
        return True

    def _delete_leftovers(self):
        removed = 0
        for folder in OWNED:
            for path in sorted((RESOURCES / folder).rglob('*'), reverse=True):
                if path.is_file() and path.relative_to(RESOURCES).as_posix() not in self._files:
                    path.unlink()
                    removed += 1
                elif path.is_dir() and not any(path.iterdir()):
                    path.rmdir()
        return removed
