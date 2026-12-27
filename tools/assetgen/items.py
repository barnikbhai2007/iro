"""Every item that is not a block: sculpted wands, brooms and gear, and flat 16x16 icons."""
from . import gear, icons, wands
from .displays import BROOM, PADDLE, TOOL, TRINKET, WAND
from .lang import CREATURES

ID = 'wizardingcraft:item/'

# Icons that lie on top of another one, so that the game can tint them on their own.
LAYERS = {'lesson_page_sign': 'lesson_page'}

# Poses of single trinkets that differ from the common ones.
SPECIAL = getattr(gear, 'POSES', {})


def write(out):
    for name, build in wands.WANDS.items():
        out.model(f'item/{name}', build, (), WAND, True)
    for name, build in gear.BROOMS.items():
        out.model(f'item/{name}', build, (), BROOM, True)
    for name, build in gear.TOOLS.items():
        out.model(f'item/{name}', build, (), PADDLE if name == 'storm_paddle' else TOOL, True)
    for name, build in gear.TRINKETS.items():
        # A full jar is another model, which the game takes when the jar says that it is full.
        changes = {'overrides': [{'predicate': {ID + 'full': 1}, 'model': f'{ID}{name}_full'}]} if name == 'glimjar' else None
        out.model(f'item/{name}', build, (), SPECIAL.get(name, TRINKET), True, extra=changes)
    out.model('item/glimjar_full', gear.glimjar, (True,), TRINKET, True)
    for name in CREATURES:
        out.json(f'models/item/{name}_spawn_egg', {'parent': 'minecraft:item/template_spawn_egg'})
    for name, image in icons.every().items():
        out.image(f'textures/item/{name}', image)
        if name not in LAYERS:
            layers = [name, *(top for top, under in LAYERS.items() if under == name)]
            out.json(f'models/item/{name}', {'parent': 'minecraft:item/generated',
                                             'textures': {f'layer{n}': ID + layer for n, layer in enumerate(layers)}})
