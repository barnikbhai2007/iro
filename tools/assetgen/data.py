"""What the server reads: what blocks drop, which tool breaks them, which family things belong to, and how magic hurts."""
from .blocks import CUBES, STAIRS, WALLS
from .color import HOUSES

ID = 'wizardingcraft:'

STONE = [name for name in CUBES if name.split('_')[-1] in ('limewash', 'bricks', 'tiles')] + ['limewash_pillar', 'brass_plating']
SHAPES = {'stairs': [f'{name}_stairs' for name in STAIRS], 'slabs': [f'{name}_slab' for name in STAIRS], 'walls': [f'{name}_wall' for name in WALLS]}
GATES = ['low_gate', 'middle_gate', 'crown_gate']
SEAGLASS = ['leaded_seaglass', 'leaded_seaglass_pane', 'tideglass', 'glass_float']
METAL = ['brass_railing', 'brass_brazier', 'brass_lamp', 'place_setting', 'feast_platter', 'ship_bell', 'galeball_mast', *GATES,
         'kindling_lantern', 'kindling_pedestal', 'cormorant_lectern', 'brass_telescope', 'clockwork_stair', 'great_lamp', 'tidegate_stone', 'magical_cauldron',
         'tidewell']
TURF = ['mown_turf', 'pale_mown_turf']
WOOD = ['deck_planks', 'hall_table', 'hall_bench', 'stillroom_shelf', 'herb_rack', 'harbor_crate']

# How each kind of magic hurts, and which of the game's own rules it follows.
DAMAGE = {
    'bolt': {'effects': 'hurt', 'exhaustion': 0.1, 'tags': ['bypasses_armor', 'bypasses_cooldown']},
    'flame': {'effects': 'burning', 'exhaustion': 0.1, 'tags': ['is_fire']},
    'brine': {'effects': 'drowning', 'exhaustion': 0.0, 'tags': ['bypasses_armor']},
    'blast': {'effects': 'hurt', 'exhaustion': 0.1, 'tags': ['is_explosion', 'bypasses_cooldown']},
    'bleed': {'effects': 'hurt', 'exhaustion': 0.0, 'tags': ['bypasses_armor', 'bypasses_cooldown', 'no_knockback']},
    'thunderclap': {'effects': 'hurt', 'exhaustion': 0.1, 'tags': ['bypasses_cooldown', 'no_knockback']},
    'eclipse': {'effects': 'hurt', 'exhaustion': 0.0, 'tags': [
        'bypasses_armor', 'bypasses_cooldown', 'bypasses_effects', 'bypasses_enchantments', 'bypasses_resistance', 'bypasses_shield']},
}
# Too great to be held still or lifted.
UNYIELDING = ['minecraft:ender_dragon', 'minecraft:wither', 'minecraft:elder_guardian', 'minecraft:warden', {'id': '#c:bosses', 'required': False},
              *(f'wizardingcraft:{name}' for name in ('maren_oake', 'ysolde_gannet', 'tobiah_fenn'))]

# What can be put out and lit again without being broken.
LAMPS = [*(f'minecraft:{name}' for name in ('torch', 'wall_torch', 'soul_torch', 'soul_wall_torch', 'lantern', 'soul_lantern', 'jack_o_lantern')),
         '#minecraft:candles', '#minecraft:candle_cakes', 'wizardingcraft:brass_lamp', 'wizardingcraft:brass_brazier']

# Made of darkness, so that lamplight burns them.
LIGHT_SHY = [{'id': 'wizardingcraft:snuffer', 'required': False}]


def _each_house(kind):
    return [f'{house}_{kind}' for house in HOUSES]


def write(out):
    shaped = [name for names in SHAPES.values() for name in names]
    deck = [name for name in shaped if name.startswith('deck')]
    pickaxe = STONE + [name for name in shaped if name not in deck] + METAL + _each_house('shield') + _each_house('tide_column') + _each_house('door')
    axe = WOOD + deck + _each_house('armchair') + _each_house('awning') + _each_house('banner')
    rest = SEAGLASS + ['heather', 'rope_coil']

    for name in pickaxe + axe + TURF + rest:
        # A House door is nine blocks, but only one door.
        only = {'part': '4'} if name.endswith('_door') else None
        out.data(f'wizardingcraft/loot_table/blocks/{name}', _drops(name, name in SHAPES['slabs'], only))

    def tag(path, names):
        out.data(f'minecraft/tags/{path}', {'replace': False, 'values': [ID + name for name in names]})

    tag('block/mineable/pickaxe', pickaxe)
    tag('block/mineable/axe', axe)
    tag('block/mineable/shovel', TURF)
    tag('block/dirt', TURF)
    tag('block/impermeable', ['leaded_seaglass', 'tideglass'])
    tag('block/ice', ['rime_ice'])
    tag('block/small_flowers', ['heather'])
    tag('item/small_flowers', ['heather'])
    for kind in ('block', 'item'):
        for family, names in SHAPES.items():
            tag(f'{kind}/{family}', names)
        tag(f'{kind}/planks', ['deck_planks'])
        tag(f'{kind}/fences', ['brass_railing'])

    followers = {}
    for name, rules in DAMAGE.items():
        out.data(f'wizardingcraft/damage_type/{name}', {
            'message_id': f'wizardingcraft.{name}', 'scaling': 'when_caused_by_living_non_player',
            'exhaustion': rules['exhaustion'], 'effects': rules['effects']})
        for rule in rules['tags']:
            followers.setdefault(rule, []).append(name)
    for rule, names in followers.items():
        tag(f'damage_type/{rule}', names)
    out.data('wizardingcraft/tags/block/lamps', {'replace': False, 'values': LAMPS})
    out.data('wizardingcraft/tags/entity_type/unyielding', {'replace': False, 'values': UNYIELDING})
    out.data('wizardingcraft/tags/entity_type/light_shy', {'replace': False, 'values': LIGHT_SHY})


def _drops(name, slab, only=None):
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
    if only:
        pool['conditions'].append({'condition': 'minecraft:block_state_property', 'block': ID + name, 'properties': only})
    return {'type': 'minecraft:block', 'random_sequence': f'{ID}blocks/{name}', 'pools': [pool]}
