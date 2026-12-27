"""The Skerry as a dimension: its air, its creatures and what is in its chests."""

ID = 'wizardingcraft:'


def write(out):
    out.data('wizardingcraft/dimension_type/skerrywick', {
        'ultrawarm': False, 'natural': True, 'coordinate_scale': 1.0, 'has_skylight': True, 'has_ceiling': False, 'ambient_light': 0.04,
        'monster_spawn_light_level': 0, 'monster_spawn_block_light_limit': 0, 'piglin_safe': False, 'bed_works': True,
        'respawn_anchor_works': False, 'has_raids': False, 'logical_height': 256, 'min_y': 0, 'height': 256,
        'infiniburn': '#minecraft:infiniburn_overworld', 'effects': 'minecraft:overworld'})
    out.data('wizardingcraft/dimension/skerrywick', {
        'type': ID + 'skerrywick',
        'generator': {'type': ID + 'skerry', 'biome_source': {'type': ID + 'skerry', 'sea': ID + 'skerry', 'woods': ID + 'gnarlwood'}}})
    out.data('wizardingcraft/worldgen/biome/skerry', _biome(
        {'sky_color': '#6FBBF5', 'fog_color': '#CDE9F6', 'water_color': '#2BA0D8', 'water_fog_color': '#0C4C70', 'grass_color': '#79C552', 'foliage_color': '#62B048'},
        'minecraft:music.overworld.cherry_grove', 0.8,
        {'creature': [_flock(ID + 'post_puffin', 10, 2, 4)],
         'water_creature': [_flock('dolphin', 2, 1, 2), _flock('squid', 2, 1, 3)],
         'water_ambient': [_flock('cod', 10, 3, 6), _flock('salmon', 5, 1, 4), _flock('tropical_fish', 8, 4, 8)]}))
    out.data('wizardingcraft/worldgen/biome/gnarlwood', _biome(
        {'sky_color': '#8FA6B0', 'fog_color': '#8E9F94', 'water_color': '#3F7F78', 'water_fog_color': '#16302C', 'grass_color': '#6C7F3E', 'foliage_color': '#596F34',
         'particle': {'options': {'type': 'minecraft:spore_blossom_air'}, 'probability': 0.004}},
        'minecraft:music.overworld.old_growth_taiga', 0.7,
        {'monster': [_flock(ID + 'netcaster', 20, 1, 3), _flock(ID + 'snuffer', 8, 1, 1), _flock(ID + 'wrecker', 1, 1, 1)],
         'creature': [_flock(ID + 'galehorn', 10, 2, 3)], 'ambient': [_flock('bat', 10, 2, 4)]}))

    for name, pools in CHESTS.items():
        out.data(f'wizardingcraft/loot_table/chests/{name}', {
            'type': 'minecraft:chest', 'random_sequence': f'{ID}chests/{name}',
            'pools': [{'rolls': {'min': low, 'max': high}, 'entries': [_entry(*entry) for entry in entries]} for (low, high), entries in pools]})


def _number(color):
    return int(color[1:], 16)


def _biome(effects, music, temperature, spawners):
    colors = {key: _number(value) if key.endswith('color') else value for key, value in effects.items()}
    kinds = ('monster', 'creature', 'ambient', 'axolotls', 'underground_water_creature', 'water_creature', 'water_ambient', 'misc')
    return {
        'has_precipitation': True, 'temperature': temperature, 'downfall': 0.6,
        'effects': {**colors,
                    'mood_sound': {'sound': 'minecraft:ambient.cave', 'tick_delay': 6000, 'block_search_extent': 8, 'offset': 2.0},
                    'music': {'sound': music, 'min_delay': 6000, 'max_delay': 18000, 'replace_current_music': False}},
        'spawners': {kind: spawners.get(kind, []) for kind in kinds},
        'spawn_costs': {}, 'carvers': {}, 'features': []}


def _flock(name, weight, low, high):
    return {'type': name if ':' in name else f'minecraft:{name}', 'weight': weight, 'minCount': low, 'maxCount': high}


# A page with this item name teaches some lesson, chosen when the chest is opened.
PAGE = ID + 'lesson_page'
GLIM = ID + 'glim'


def _entry(name, weight, low=1, high=1):
    entry = {'type': 'minecraft:item', 'name': name if ':' in name else f'minecraft:{name}', 'weight': weight}
    functions = []
    if high > 1:
        functions.append({'function': 'minecraft:set_count', 'count': {'min': low, 'max': high}})
    if name == PAGE:
        functions.append({'function': ID + 'random_lesson'})
    if functions:
        entry['functions'] = functions
    return entry


CHESTS = {
    'bookshop': [((2, 3), [(PAGE, 1)]), ((3, 5), [('book', 4, 1, 3), ('paper', 4, 2, 6), ('ink_sac', 2, 1, 2), ('writable_book', 1), (GLIM, 3, 1, 4)])],
    'academy': [((1, 2), [(PAGE, 1)]), ((4, 7), [(GLIM, 6, 2, 6), ('apple', 3, 1, 3), ('bread', 3, 1, 3), ('book', 2), ('candle', 2, 1, 3), (ID + 'ferry_token', 1), ('golden_apple', 1)])],
    'cottage': [((1, 1), [(PAGE, 1)]), ((4, 6), [('pumpkin_pie', 3, 1, 2), ('leather', 3, 1, 4), ('string', 3, 1, 5), ('iron_axe', 1), ('lead', 1), ('feather', 3, 1, 6), (GLIM, 3, 2, 5)])],
    'gnarlwood': [((2, 3), [(PAGE, 1)]), ((4, 7), [(GLIM, 5, 4, 12), ('phantom_membrane', 2, 1, 2), ('glow_berries', 3, 2, 6), ('spider_eye', 3, 1, 4), ('emerald', 2, 1, 4), ('diamond', 1, 1, 2),
                                                 ('echo_shard', 1)])],
}
