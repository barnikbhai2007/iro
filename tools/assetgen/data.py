"""What the server needs to know about blocks: what they drop, which tool breaks them, and which family they belong to."""
from .blocks import CUBES, STAIRS, WALLS
from .color import HOUSES

ID = 'wizardingcraft:'

STONE = [name for name in CUBES if name.split('_')[-1] in ('limewash', 'bricks', 'tiles')] + ['limewash_pillar', 'brass_plating']
SHAPES = {'stairs': [f'{name}_stairs' for name in STAIRS], 'slabs': [f'{name}_slab' for name in STAIRS], 'walls': [f'{name}_wall' for name in WALLS]}
GATES = ['low_gate', 'middle_gate', 'crown_gate']
SEAGLASS = ['leaded_seaglass', 'leaded_seaglass_pane', 'tideglass', 'glass_float']
METAL = ['brass_railing', 'brass_brazier', 'brass_lamp', 'place_setting', 'feast_platter', 'ship_bell', 'galeball_mast', *GATES]
WOOD = ['deck_planks', 'hall_table', 'hall_bench', 'stillroom_shelf', 'herb_rack', 'harbor_crate']


def _each_house(kind):
    return [f'{house}_{kind}' for house in HOUSES]


def write(out):
    shaped = [name for names in SHAPES.values() for name in names]
    deck = [name for name in shaped if name.startswith('deck')]
    pickaxe = STONE + [name for name in shaped if name not in deck] + METAL + _each_house('shield')
    axe = WOOD + deck + _each_house('armchair') + _each_house('awning') + _each_house('banner')
    rest = SEAGLASS + ['heather', 'rope_coil']

    for name in pickaxe + axe + rest:
        out.data(f'wizardingcraft/loot_table/blocks/{name}', _drops(name, name in SHAPES['slabs']))

    def tag(path, names):
        out.data(f'minecraft/tags/{path}', {'replace': False, 'values': [ID + name for name in names]})

    tag('block/mineable/pickaxe', pickaxe)
    tag('block/mineable/axe', axe)
    tag('block/impermeable', ['leaded_seaglass', 'tideglass'])
    tag('block/small_flowers', ['heather'])
    tag('item/small_flowers', ['heather'])
    for kind in ('block', 'item'):
        for family, names in SHAPES.items():
            tag(f'{kind}/{family}', names)
        tag(f'{kind}/planks', ['deck_planks'])
        tag(f'{kind}/fences', ['brass_railing'])


def _drops(name, slab):
    entry = {'type': 'minecraft:item', 'name': ID + name}
    if slab:
        # A double slab is two of them.
        entry['functions'] = [
            {'function': 'minecraft:set_count', 'count': 2, 'conditions': [
                {'condition': 'minecraft:block_state_property', 'block': ID + name, 'properties': {'type': 'double'}}]},
            {'function': 'minecraft:explosion_decay'},
        ]
    pool = {'rolls': 1, 'entries': [entry]}
    if not slab:
        pool['conditions'] = [{'condition': 'minecraft:survives_explosion'}]
    return {'type': 'minecraft:block', 'random_sequence': f'{ID}blocks/{name}', 'pools': [pool]}
