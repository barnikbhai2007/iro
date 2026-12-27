"""Collects everything the generator makes and writes it into the mod's assets folder."""
import io
import json
from concurrent.futures import ProcessPoolExecutor
from pathlib import Path

ASSETS = Path(__file__).resolve().parents[2] / 'src/main/resources/assets/wizardingcraft'

# The generator owns these folders completely: whatever it did not make on this run is deleted.
OWNED = ('textures', 'models', 'blockstates', 'lang')


def _paint(job):
    path, paint, args = job
    image = paint(*args) if callable(paint) else paint
    buffer = io.BytesIO()
    image.save(buffer, 'PNG', optimize=True)
    return path, buffer.getvalue()


class Output:
    def __init__(self):
        self._pictures = []
        self._files = {}

    def image(self, path, paint, meta=None, args=()):
        """Adds a picture, given either as an image or as a function that paints one."""
        self._pictures.append((path + '.png', paint, args))
        if meta:
            self.json(path + '.png.mcmeta', meta)

    def json(self, path, data):
        name = path if path.endswith('.mcmeta') else path + '.json'
        if name in self._files:
            raise ValueError(f'{name} is made twice')
        self._files[name] = (json.dumps(data, indent=2, ensure_ascii=False) + '\n').encode()

    def save(self):
        with ProcessPoolExecutor() as pool:
            for path, data in pool.map(_paint, self._pictures, chunksize=4):
                if path in self._files:
                    raise ValueError(f'{path} is made twice')
                self._files[path] = data
        changed = sum(self._write(ASSETS / name, data) for name, data in self._files.items())
        removed = self._delete_leftovers()
        size = sum(len(data) for data in self._files.values()) / 1e6
        print(f'{len(self._files)} files, {size:.1f} MB. {changed} changed, {removed} removed.')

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
            for path in sorted((ASSETS / folder).rglob('*'), reverse=True):
                if path.is_file() and path.relative_to(ASSETS).as_posix() not in self._files:
                    path.unlink()
                    removed += 1
                elif path.is_dir() and not any(path.iterdir()):
                    path.rmdir()
        return removed
