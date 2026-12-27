"""Every word the player reads, in English."""

HOUSES = {
    'kiln': 'House Kiln',
    'briar': 'House Briar',
    'comet': 'House Comet',
    'tide': 'House Tide',
}

SPELLS = {
    'wicklight': 'Wicklight',
    'unhand': 'Unhand',
    'bellstrike': 'Bellstrike',
    'driftgrasp': 'Driftgrasp',
    'mirrorward': 'Mirrorward',
    'safe_harbor': 'Safe Harbor',
    'hearthroar': 'Hearthroar',
    'breakwater': 'Breakwater',
    'latchlift': 'Latchlift',
    'stonestill': 'Stonestill',
    'lantern_whale': 'Lantern Whale',
    'shoreshatter': 'Shoreshatter',
    'fogstep': 'Fogstep',
    'lodecall': 'Lodecall',
    'squall': 'Squall',
    'rimebind': 'Rimebind',
    'mendlight': 'Mendlight',
    'tomfoolery': 'Tomfoolery',
    'thresher': 'Thresher',
    'eclipse_lance': 'Eclipse Lance',
}

# The Kindling Lantern asks these. Each answer leans towards one House; which one is decided in code.
QUESTIONS = [
    ('A storm puts out every light in the harbour. What do you reach for?', [
        "Flint. I'll light the first one myself.",
        'The old rope path. I know it by touch.',
        'The sky. The stars never went out.',
        'The nearest hand.',
    ]),
    ('A locked chest washes ashore. It is humming.', [
        "Learn the tune. It's probably the key.",
        'Fetch a hammer.',
        'Find out who is missing it.',
        'Sit with it until it trusts me.',
    ]),
    ('Which of these would you keep on your windowsill?', [
        'A shell that remembers voices',
        'A splinter of a fallen star',
        'A thorn that leans toward danger',
        'A coal that never goes cold',
    ]),
    ("Your rival's broom fails in mid-air. You have one heartbeat.", [
        'Call up a vine and snare their sleeve.',
        'Get underneath them.',
        'Dive, and argue about it later.',
        "Work out where they'll land. Be there.",
    ]),
    ('The Great Lamp grants you one gift.', [
        'A fire that answers to me',
        'A map of the whole sky',
        'A light others can follow home',
        'A door nobody else has noticed',
    ]),
]

MESSAGES = {
    'cast.refused.no_wand': 'You need a wand in hand to cast %s',
    'cast.refused.not_learned': "You haven't learned %s yet",
    'cast.refused.forbidden': '%s is forbidden on this server',
    'cast.refused.on_cooldown': '%s is still recovering',
    'cast.refused.not_enough_mana': 'Not enough mana for %s',
    'travel.refused.too_far': 'Step into a lit tidewell to travel',
    'travel.refused.unknown': "You haven't found that tidewell yet",
    'travel.refused.unreachable': 'The way to that tidewell is closed',
    'kindling.result': 'The lantern burns for you',
}


BLOCKS = {
    'limewash': 'Limewash',
    'limewash_bricks': 'Limewash Bricks',
    'mossy_limewash_bricks': 'Mossy Limewash Bricks',
    'cracked_limewash_bricks': 'Cracked Limewash Bricks',
    'carved_limewash': 'Carved Limewash',
    'limewash_pillar': 'Limewash Pillar',
    'limewash_brick_stairs': 'Limewash Brick Stairs',
    'limewash_brick_slab': 'Limewash Brick Slab',
    'limewash_brick_wall': 'Limewash Brick Wall',
    'saltworn_bricks': 'Salt-Worn Bricks',
    'mossy_saltworn_bricks': 'Mossy Salt-Worn Bricks',
    'saltworn_brick_stairs': 'Salt-Worn Brick Stairs',
    'saltworn_brick_slab': 'Salt-Worn Brick Slab',
    'saltworn_brick_wall': 'Salt-Worn Brick Wall',
    'verdigris_tiles': 'Verdigris Tiles',
    'verdigris_tile_stairs': 'Verdigris Tile Stairs',
    'verdigris_tile_slab': 'Verdigris Tile Slab',
    'harbor_tiles': 'Harbor Tiles',
    'harbor_tile_stairs': 'Harbor Tile Stairs',
    'harbor_tile_slab': 'Harbor Tile Slab',
    'deck_planks': 'Deck Planks',
    'deck_stairs': 'Deck Stairs',
    'deck_slab': 'Deck Slab',
    'brass_plating': 'Brass Plating',
    'brass_railing': 'Brass Railing',
    'leaded_seaglass': 'Leaded Sea-Glass',
    'leaded_seaglass_pane': 'Leaded Sea-Glass Pane',
    'tideglass': 'Tideglass',
    'heather': 'Heather',
    'glass_float': 'Glass Float',
    'brass_brazier': 'Brass Brazier',
    'brass_lamp': 'Brass Lamp',
    'kindling_lantern': 'Kindling Lantern',
    'kindling_pedestal': 'Kindling Pedestal',
    'cormorant_lectern': 'Cormorant Lectern',
    'hall_table': 'Hall Table',
    'hall_bench': 'Hall Bench',
    'place_setting': 'Place Setting',
    'feast_platter': 'Feast Platter',
    'magical_cauldron': 'Magical Cauldron',
    'stillroom_shelf': 'Stillroom Shelf',
    'herb_rack': 'Herb Rack',
    'brass_telescope': 'Brass Telescope',
    'ship_bell': "Ship's Bell",
    'rope_coil': 'Coil of Rope',
    'harbor_crate': 'Harbor Crate',
    'tidewell': 'Tidewell',
    'tidegate_stone': 'Tidegate Stone',
    'tidegate_veil': 'Tidegate',
    'galeball_mast': 'Galeball Mast',
    'low_gate': 'Low Gate',
    'middle_gate': 'Middle Gate',
    'crown_gate': 'Crown Gate',
}

HOUSE_BLOCKS = {'shield': 'Shield', 'banner': 'Banner', 'armchair': 'Armchair', 'awning': 'Awning', 'tide_column': 'Tide-Column'}

ITEMS = {
    'driftwood_wand': 'Driftwood & Storm-Petrel Plume',
    'ashwood_wand': 'Ashwood & Moonhare Whisker',
    'blackthorn_wand': 'Blackthorn & Ember Coal',
    'lodestar_wand': 'The Lodestar',
    'wandwrights_box': "Wandwright's Box",
    'lesson_page': 'Lesson Page',
    'sandpiper_broom': 'Sandpiper',
    'stormpetrel_broom': 'Stormpetrel',
    'peregrine_broom': 'Peregrine',
    'cinder': 'The Cinder',
    'straystar': 'The Straystar',
    'storm_paddle': 'Storm Paddle',
    'flying_goggles': 'Flying Goggles',
    'flying_breeches': 'Flying Breeches',
    'flying_boots': 'Flying Boots',
    'fogweave_mantle': 'Fogweave Mantle',
    'soundings_chart': 'Soundings Chart',
    'ebbglass': 'Ebbglass',
    'moonsalt': 'Moonsalt',
    'glimjar': 'Glimjar',
    'ferry_token': 'Ferry Token',
    'glim': 'Glim',
    'kelpmend_tonic': 'Kelpmend Tonic',
    'fairwind_cordial': 'Fairwind Cordial',
    'mummers_draught': "Mummer's Draught",
    'calmwater_philtre': 'Calmwater Philtre',
    'lullwater': 'Lullwater',
    'heather_straw': 'Heather Straw',
    'fogthread': 'Fogthread',
    'star_splinter': 'Star Splinter',
    'saltwyrm_fang': 'Saltwyrm Fang',
}

HOUSE_CLOTHES = {'hood': 'Hood', 'robes': 'Robes', 'leggings': 'Leggings', 'boots': 'Boots', 'jersey': 'Match Jersey'}

CREATURES = {
    'snuffer': 'Snuffer',
    'wrecker': 'Wrecker',
    'post_puffin': 'Post Puffin',
    'galehorn': 'Galehorn',
    'netcaster': 'Netcaster',
    'saltwyrm': 'Saltwyrm',
    'maren_oake': 'Maren Oake',
    'ysolde_gannet': 'Captain Ysolde Gannet',
    'tobiah_fenn': 'Tobiah Fenn',
}


def write(out):
    words = {}

    def add(kind, name, text):
        words[f'{kind}.wizardingcraft.{name}'] = text

    for name, text in HOUSES.items():
        add('house', name, text)
        plain = text.removeprefix('House ')
        for kind, thing in HOUSE_BLOCKS.items():
            add('block', f'{name}_{kind}', f'{plain} {thing}')
        for kind, thing in HOUSE_CLOTHES.items():
            add('item', f'{name}_{kind}', f'{plain} {thing}')
    for name, text in BLOCKS.items():
        add('block', name, text)
    for name, text in ITEMS.items():
        add('item', name, text)
    for name, text in CREATURES.items():
        add('entity', name, text)
        add('item', f'{name}_spawn_egg', f'{text} Spawn Egg')
    for name, text in SPELLS.items():
        add('spell', name, text)
    for key, text in MESSAGES.items():
        kind, name = key.split('.', 1)
        add(kind, name, text)
    for number, (question, answers) in enumerate(QUESTIONS, 1):
        add('kindling', f'question.{number}', question)
        for letter, answer in enumerate(answers, 1):
            add('kindling', f'question.{number}.answer.{letter}', answer)
    out.json('lang/en_us', words)
