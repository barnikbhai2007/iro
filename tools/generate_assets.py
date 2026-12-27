#!/usr/bin/env python3
"""Makes every texture, model, blockstate, language file, loot table, recipe, advancement and tag of Wizarding Craft.

    python3 -m pip install -r tools/requirements.txt
    python3 tools/generate_assets.py

The results go straight into src/main/resources. Running it again gives the same files, byte for
byte, so only real changes show up in git.

To redo only some parts, name them: effects, menus, items, creatures, keepers, beasts, skins,
blocks, words, data, world, recipes, advancements.

    python3 tools/generate_assets.py items blocks
"""
import argparse
import time

from assetgen import advancements, beasts, blocks, creatures, data, fx, items, keepers, lang, menus, recipes, skins, world
from assetgen.output import Output

PARTS = {'effects': fx, 'menus': menus, 'items': items, 'creatures': creatures, 'keepers': keepers, 'beasts': beasts, 'skins': skins, 'blocks': blocks,
         'words': lang, 'data': data, 'world': world, 'recipes': recipes, 'advancements': advancements}


def main():
    options = argparse.ArgumentParser(description='Makes the art and data files of Wizarding Craft.')
    options.add_argument('parts', nargs='*', metavar='part', help='what to redo: ' + ', '.join(PARTS) + '. Everything if left out.')
    options.add_argument('--times', action='store_true', help='show which pictures and models took longest')
    chosen = options.parse_args()
    unknown = [part for part in chosen.parts if part not in PARTS]
    if unknown:
        options.error(f"there is no part called {', '.join(unknown)}")
    start = time.perf_counter()
    out = Output()
    for name, part in PARTS.items():
        if not chosen.parts or name in chosen.parts:
            part.write(out)
    slowest = out.save(complete=not chosen.parts)
    print(f'Done in {time.perf_counter() - start:.0f} s.')
    if chosen.times:
        print('\n'.join(f'{seconds:6.1f} s  {name}' for seconds, name in slowest[:25]))


if __name__ == '__main__':
    main()
