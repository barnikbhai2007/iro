"""What can be made at a crafting table, a stonecutter or a furnace, and when the recipe book shows it."""
from .lang import HOUSES

ID = 'wizardingcraft:'
DYES = {'kiln': 'orange', 'briar': 'lime', 'comet': 'purple', 'tide': 'light_blue'}

# In all tables '~' stands for something of ours and '#' for one of the game's tags, and '|' begins the next row. Whoever
# finds the thing that is named first sees the recipe in their book.
SPLINTER = '~star_splinter'
COPPER = 'copper_ingot'
SHAPED = {
    # What magic is made of.
    'heather_straw': (3, 'misc', 'HHH', {'H': '~heather'}),
    'fogthread': (2, 'misc', ' S |SMS| S ', {'M': 'phantom_membrane', 'S': 'string'}),
    'star_splinter': (1, 'misc', ' A |AGA| A ', {'A': 'amethyst_shard', 'G': 'gold_ingot'}),
    'ferry_token': (2, 'misc', ' N |NCN| N ', {'C': COPPER, 'N': 'gold_nugget'}),

    # Wands.
    'wandwrights_box': (1, 'equipment', 'LLL|PSP|PPP', {'S': SPLINTER, 'L': 'leather', 'P': '#planks'}),
    'driftwood_wand': (1, 'equipment', '  S| F |L  ', {'S': SPLINTER, 'F': 'feather', 'L': 'stripped_oak_log'}),
    'ashwood_wand': (1, 'equipment', '  S| F |L  ', {'S': SPLINTER, 'F': 'rabbit_hide', 'L': 'stripped_birch_log'}),
    'blackthorn_wand': (1, 'equipment', '  S| F |L  ', {'S': SPLINTER, 'F': 'blaze_powder', 'L': 'stripped_dark_oak_log'}),
    'lodestar_wand': (1, 'equipment', 'SNS|DAB|SFS', {'F': '~saltwyrm_fang', 'N': 'nether_star', 'S': SPLINTER,
                                                      'D': '~driftwood_wand', 'A': '~ashwood_wand', 'B': '~blackthorn_wand'}),
    'old_figurehead': (1, 'equipment', ' W |PLP| D ', {'L': '#logs', 'W': '#wool', 'P': '#planks', 'D': '#wooden_slabs'}),

    # Brooms and everything for Galeball.
    'sandpiper_broom': (1, 'equipment', '  K|HK |HH ', {'H': '~heather_straw', 'K': 'stick'}),
    'stormpetrel_broom': (1, 'equipment', ' M |CBC| M ', {'B': '~sandpiper_broom', 'M': 'phantom_membrane', 'C': COPPER}),
    'peregrine_broom': (1, 'equipment', 'FSF|GBG|FSF', {'B': '~stormpetrel_broom', 'S': SPLINTER, 'G': 'gold_ingot', 'F': 'feather'}),
    'cinder': (1, 'equipment', ' K |KCK| K ', {'C': 'coal_block', 'K': 'stick'}),
    'thunderhead': (1, 'equipment', ' W |WRW| W ', {'R': 'lightning_rod', 'W': 'gray_wool'}),
    'straystar': (1, 'equipment', ' D |DSD| D ', {'S': SPLINTER, 'D': 'glowstone_dust'}),
    'storm_paddle': (1, 'equipment', ' PC| PP|K  ', {'C': COPPER, 'P': '#planks', 'K': 'stick'}),
    'flying_goggles': (1, 'equipment', 'LLL|G G', {'L': 'leather', 'G': 'glass_pane'}),
    'flying_breeches': (1, 'equipment', 'LLL|W W|W W', {'L': 'leather', 'W': 'white_wool'}),
    'flying_boots': (1, 'equipment', 'W W|L L', {'L': 'leather', 'W': 'white_wool'}),
    'galeball_mast': (4, 'building', 'P|P|P', {'P': '~brass_plating'}),
    'low_gate': (1, 'building', 'CCC|C C| M ', {'M': '~galeball_mast', 'C': COPPER}),
    'middle_gate': (1, 'building', 'GCG|C C| M ', {'M': '~galeball_mast', 'C': COPPER, 'G': 'gold_ingot'}),
    'crown_gate': (1, 'building', 'GSG|C C| M ', {'M': '~galeball_mast', 'S': SPLINTER, 'C': COPPER, 'G': 'gold_ingot'}),

    # Artifacts.
    'fogweave_mantle': (1, 'equipment', 'F F|FSF|FFF', {'F': '~fogthread', 'S': SPLINTER}),
    'soundings_chart': (1, 'equipment', 'PIP|PCP|PSP', {'C': 'compass', 'S': SPLINTER, 'I': 'ink_sac', 'P': 'paper'}),
    'ebbglass': (1, 'equipment', 'GLG|SCS|GLG', {'C': 'clock', 'S': SPLINTER, 'G': 'gold_ingot', 'L': 'glass'}),
    'glimjar': (1, 'equipment', ' C |GSG|GGG', {'S': SPLINTER, 'C': COPPER, 'G': 'glass'}),

    # Blocks that do something.
    'tidegate_stone': (4, 'building', 'BCB|CAC|BCB', {'A': 'amethyst_shard', 'C': COPPER, 'B': 'stone_bricks'}),
    'tidewell': (1, 'misc', 'BSB|BWB|BBB', {'S': SPLINTER, 'W': 'water_bucket', 'B': '~saltworn_bricks'}),
    'magical_cauldron': (1, 'misc', 'CSC|CKC', {'K': 'cauldron', 'S': SPLINTER, 'C': COPPER}),
    'kindling_lantern': (1, 'misc', 'CSC|CLC|CCC', {'L': 'lantern', 'S': SPLINTER, 'C': COPPER}),
    'cormorant_lectern': (1, 'misc', ' C |CLC', {'L': 'lectern', 'C': COPPER}),
    'brass_telescope': (1, 'misc', ' P | C |K K', {'P': 'spyglass', 'C': COPPER, 'K': 'stick'}),
    'ship_bell': (1, 'misc', 'CCC|CKC| N ', {'C': COPPER, 'K': 'stick', 'N': 'iron_nugget'}),
    'clockwork_stair': (1, 'misc', 'LPL|PCP|LPL', {'C': 'clock', 'P': '~brass_plating', 'L': '~limewash_brick_stairs'}),
    'great_lamp': (1, 'misc', 'GGG|GLG|CCC', {'L': 'sea_lantern', 'G': 'glass', 'C': COPPER}),

    # Furniture.
    'kindling_pedestal': (1, 'building', 'LLL| L |LLL', {'L': '~limewash'}),
    'hall_table': (2, 'building', 'PPP|K K|K K', {'P': '~deck_planks', 'K': 'stick'}),
    'hall_bench': (2, 'building', 'PPP|K K', {'P': '~deck_planks', 'K': 'stick'}),
    'place_setting': (2, 'building', ' G |CBC', {'B': 'bowl', 'G': 'glass_bottle', 'C': COPPER}),
    'feast_platter': (1, 'building', 'BHA|CCC', {'H': 'cooked_chicken', 'B': 'bread', 'A': 'apple', 'C': COPPER}),
    'stillroom_shelf': (1, 'building', 'PPP|BBB|PPP', {'P': '~deck_planks', 'B': 'glass_bottle'}),
    'herb_rack': (1, 'building', 'KKK|HFH', {'H': '~heather', 'F': 'fern', 'K': 'stick'}),
    'harbor_crate': (1, 'building', 'PKP|K K|PKP', {'P': '~deck_planks', 'K': 'stick'}),
    'rope_coil': (2, 'building', 'SSS|S S|SSS', {'S': 'string'}),
    'brass_brazier': (1, 'building', 'C C|CFC| C ', {'C': COPPER, 'F': '#coals'}),
    'brass_lamp': (2, 'building', ' C |GTG| C ', {'C': COPPER, 'T': 'torch', 'G': 'glass_pane'}),
    'glass_float': (2, 'building', ' S |SGS| S ', {'G': 'glass', 'S': 'string'}),

    # What the academy is built of.
    'limewash': (8, 'building', 'SSS|SBS|SSS', {'B': 'bone_meal', 'S': 'stone'}),
    'limewash_bricks': (4, 'building', 'LL|LL', {'L': '~limewash'}),
    'carved_limewash': (1, 'building', 'S|S', {'S': '~limewash_brick_slab'}),
    'limewash_pillar': (2, 'building', 'L|L', {'L': '~limewash'}),
    'saltworn_bricks': (8, 'building', 'SSS|SKS|SSS', {'K': 'dried_kelp', 'S': 'stone_bricks'}),
    'verdigris_tiles': (8, 'building', 'BCB|CBC|BCB', {'C': COPPER, 'B': 'brick'}),
    'harbor_tiles': (8, 'building', 'SLS|LSL|SLS', {'L': 'lapis_lazuli', 'S': 'stone'}),
    'deck_planks': (8, 'building', 'PPP|PSP|PPP', {'P': '#planks', 'S': 'string'}),
    'brass_plating': (4, 'building', 'CC|CC', {'C': COPPER}),
    'brass_railing': (6, 'building', 'CKC|CKC', {'C': COPPER, 'K': 'stick'}),
    'leaded_seaglass': (8, 'building', 'GGG|GCG|GGG', {'G': 'glass', 'C': COPPER}),
    'leaded_seaglass_pane': (16, 'building', 'GGG|GGG', {'G': '~leaded_seaglass'}),
    'tideglass': (8, 'building', 'GGG|GSG|GGG', {'G': '~leaded_seaglass', 'S': SPLINTER}),
    'mown_turf': (4, 'building', 'GG|GG', {'G': 'grass_block'}),
    'pale_mown_turf': (8, 'building', 'TTT|TBT|TTT', {'T': '~mown_turf', 'B': 'bone_meal'}),
}

# The same for every House, from its wool (W) or its dye (D).
OF_EACH_HOUSE = {
    'hood': (1, 'equipment', 'WWW|WSW', {'S': 'string'}),
    'robes': (1, 'equipment', 'WSW|WWW|WWW', {'S': 'string'}),
    'leggings': (1, 'equipment', 'WWW|WSW|W W', {'S': 'string'}),
    'boots': (1, 'equipment', 'WSW|W W', {'S': 'string'}),
    'jersey': (1, 'equipment', 'W W|LWL|WWW', {'L': 'leather'}),
    'shield': (1, 'building', 'DPD|PPP| P ', {'P': '#planks'}),
    'banner': (1, 'building', 'KKK|WWW|WWW', {'K': 'stick'}),
    'armchair': (1, 'building', 'W  |WWW|P P', {'P': '#planks'}),
    'awning': (2, 'building', 'WWW|K K', {'K': 'stick'}),
    'tide_column': (1, 'building', 'CDC|GSG|CGC', {'S': SPLINTER, 'C': COPPER, 'G': 'glass'}),
    'door': (1, 'redstone', 'PDP|PPP|PPP', {'P': '~deck_planks'}),
}

SHAPELESS = {
    'moonsalt': ('~moonsalt', 4, 'misc', ['glowstone_dust', 'amethyst_shard', 'bone_meal']),
    'magenta_dye_from_heather': ('magenta_dye', 1, 'misc', ['~heather']),
    'mossy_limewash_bricks': ('~mossy_limewash_bricks', 1, 'building', ['~limewash_bricks', 'vine']),
    'mossy_limewash_bricks_from_moss_block': ('~mossy_limewash_bricks', 1, 'building', ['~limewash_bricks', 'moss_block']),
    'mossy_saltworn_bricks': ('~mossy_saltworn_bricks', 1, 'building', ['~saltworn_bricks', 'vine']),
    'mossy_saltworn_bricks_from_moss_block': ('~mossy_saltworn_bricks', 1, 'building', ['~saltworn_bricks', 'moss_block']),
}

# Stairs and slabs are named after their block, more or less. Only bricks also make walls.
FAMILIES = {'limewash_bricks': 'limewash_brick', 'saltworn_bricks': 'saltworn_brick', 'verdigris_tiles': 'verdigris_tile',
            'harbor_tiles': 'harbor_tile', 'deck_planks': 'deck'}
WALLED = ('limewash_bricks', 'saltworn_bricks')
CUTS = {
    'limewash': ['limewash_bricks', 'limewash_pillar', 'carved_limewash', 'limewash_brick_stairs', 'limewash_brick_slab', 'limewash_brick_wall'],
    'limewash_bricks': ['carved_limewash', 'limewash_brick_stairs', 'limewash_brick_slab', 'limewash_brick_wall'],
    'saltworn_bricks': ['saltworn_brick_stairs', 'saltworn_brick_slab', 'saltworn_brick_wall'],
    'verdigris_tiles': ['verdigris_tile_stairs', 'verdigris_tile_slab'],
    'harbor_tiles': ['harbor_tile_stairs', 'harbor_tile_slab'],
}


def _id(name):
    return ID + name[1:] if name.startswith('~') else 'minecraft:' + name


def _ingredient(name):
    return {'tag': 'minecraft:' + name[1:]} if name.startswith('#') else {'item': _id(name)}


def _wanted(name):
    return '#minecraft:' + name[1:] if name.startswith('#') else _id(name)


def write(out):
    def recipe(name, first, shelf, data):
        """Writes a recipe, and what makes the recipe book show it."""
        out.data(f'wizardingcraft/recipe/{name}', data)
        out.data(f'wizardingcraft/advancement/recipes/{shelf}/{name}', {
            'parent': 'minecraft:recipes/root',
            'criteria': {
                'has_the_recipe': {'trigger': 'minecraft:recipe_unlocked', 'conditions': {'recipe': ID + name}},
                'has_what_it_takes': {'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'items': _wanted(first)}]}}},
            'requirements': [['has_the_recipe', 'has_what_it_takes']],
            'rewards': {'recipes': [ID + name]}})

    def shaped(name, count, shelf, rows, key, group=None):
        assert set(rows) - set(' |') == set(key), f'{name}: {rows} does not go with {sorted(key)}'
        assert len({len(row) for row in rows.split('|')}) == 1, f'{name}: rows of different lengths'
        recipe(name, next(iter(key.values())), shelf, {
            'type': 'minecraft:crafting_shaped', 'category': shelf, **({'group': ID + group} if group else {}),
            'pattern': rows.split('|'), 'key': {letter: _ingredient(thing) for letter, thing in key.items()},
            'result': {'id': ID + name, 'count': count}})

    for name, (count, shelf, rows, key) in SHAPED.items():
        shaped(name, count, shelf, rows, key)
    for house in HOUSES:
        colors = {'W': f'{DYES[house]}_wool', 'D': f'{DYES[house]}_dye'}
        for kind, (count, shelf, rows, key) in OF_EACH_HOUSE.items():
            shaped(f'{house}_{kind}', count, shelf, rows, {**{letter: thing for letter, thing in colors.items() if letter in rows}, **key}, kind)
    for block, family in FAMILIES.items():
        shaped(f'{family}_stairs', 4, 'building', 'B  |BB |BBB', {'B': f'~{block}'})
        shaped(f'{family}_slab', 6, 'building', 'BBB', {'B': f'~{block}'})
        if block in WALLED:
            shaped(f'{family}_wall', 6, 'building', 'BBB|BBB', {'B': f'~{block}'})
    for name, (made, count, shelf, parts) in SHAPELESS.items():
        recipe(name, parts[0], shelf, {
            'type': 'minecraft:crafting_shapeless', 'category': shelf, 'ingredients': [_ingredient(part) for part in parts],
            'result': {'id': _id(made), 'count': count}})
    for block, shapes in CUTS.items():
        for shape in shapes:
            recipe(f'{shape}_from_{block}_stonecutting', f'~{block}', 'building', {
                'type': 'minecraft:stonecutting', 'ingredient': _ingredient(f'~{block}'),
                'result': {'id': ID + shape, 'count': 2 if shape.endswith('_slab') else 1}})
    recipe('cracked_limewash_bricks', '~limewash_bricks', 'building', {
        'type': 'minecraft:smelting', 'category': 'blocks', 'ingredient': _ingredient('~limewash_bricks'),
        'result': {'id': ID + 'cracked_limewash_bricks'}, 'experience': 0.1, 'cookingtime': 200})
