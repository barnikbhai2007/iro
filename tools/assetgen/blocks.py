"""Every block: its models, which model each state uses, and how it looks as an item."""
from . import academy, fixtures, props, surfaces
from .color import HOUSES
from .displays import BLOCK, adjusted, pose

ID = 'wizardingcraft:block/'
TURNS = {'north': 0, 'east': 90, 'south': 180, 'west': 270}

# Block names, and the names of the textures that take turns on them with how often each comes up.
CUBES = {
    'limewash': {'limewash_0': 12, 'limewash_1': 1, 'limewash_2': 1, 'limewash_3': 1},
    'limewash_bricks': {'limewash_bricks_0': 6, 'limewash_bricks_1': 2, 'limewash_bricks_2': 2, 'limewash_bricks_3': 2},
    'mossy_limewash_bricks': {'mossy_limewash_bricks_0': 1, 'mossy_limewash_bricks_1': 1},
    'cracked_limewash_bricks': {'cracked_limewash_bricks_0': 1, 'cracked_limewash_bricks_1': 1},
    'carved_limewash': {'carved_limewash': 1},
    'saltworn_bricks': {'saltworn_bricks_0': 4, 'saltworn_bricks_1': 2, 'saltworn_bricks_2': 2},
    'mossy_saltworn_bricks': {'mossy_saltworn_bricks': 1},
    'verdigris_tiles': {'verdigris_tiles_0': 2, 'verdigris_tiles_1': 1},
    'harbor_tiles': {'harbor_tiles_0': 1, 'harbor_tiles_1': 1},
    'deck_planks': {'deck_planks_0': 1, 'deck_planks_1': 1, 'deck_planks_2': 1},
    'brass_plating': {'brass_plating': 1},
    'leaded_seaglass': {'leaded_seaglass': 1},
    'tideglass': {'tideglass': 1},
    'mown_turf': {'mown_turf_0': 1, 'mown_turf_1': 1, 'mown_turf_2': 1},
    'pale_mown_turf': {'pale_mown_turf_0': 1, 'pale_mown_turf_1': 1, 'pale_mown_turf_2': 1},
}
STAIRS = {'limewash_brick': 'limewash_bricks', 'saltworn_brick': 'saltworn_bricks', 'verdigris_tile': 'verdigris_tiles',
          'harbor_tile': 'harbor_tiles', 'deck': 'deck_planks'}
WALLS = {'limewash_brick': 'limewash_bricks', 'saltworn_brick': 'saltworn_bricks'}

# Poses for things that stand on a floor, hang on a wall and lie on a table.
STANDING = adjusted(BLOCK, gui=pose((24, 212, 0), scale=0.7), fixed=pose((0, 180, 0), scale=0.6))
MOUNTED = adjusted(BLOCK, gui=pose((0, 180, 0), scale=0.8), fixed=pose((0, 180, 0), scale=0.7))
LYING = adjusted(BLOCK, gui=pose((38, 212, 0), scale=0.8), fixed=pose((-90, 0, 0), scale=0.7))


class _Blocks:
    def __init__(self, out):
        self.out = out

    # ------------------------------------------------------------ files

    def flat(self, name, parent, **textures):
        """A model that puts textures on one of the game's own shapes."""
        self.out.json(f'models/block/{name}', {'parent': f'minecraft:block/{parent}', 'textures': {k: ID + v for k, v in textures.items()}})

    def carve(self, name, build, *args, poses=STANDING, **options):
        """A sculpted model."""
        options.setdefault('ambient', False)
        self.out.model(f'block/{name}', build, args, poses, True, **options)

    def item(self, name, model=None):
        self.out.json(f'models/item/{name}', {'parent': ID + (model or name)})

    def state(self, name, variants):
        self.out.json(f'blockstates/{name}', {'variants': variants})

    def parts(self, name, parts):
        self.out.json(f'blockstates/{name}', {'multipart': parts})

    # ------------------------------------------------------------ shapes of states

    def single(self, name, build, *args, item=True, **options):
        self.carve(name, build, *args, **options)
        self.state(name, {'': {'model': ID + name}})
        if item:
            self.item(name)

    def facing(self, name, build, *args, item=True, **options):
        """Sculpted with its front to the north, then turned."""
        self.carve(name, build, *args, **options)
        self.state(name, {f'facing={side}': turn(name, angle) for side, angle in TURNS.items()})
        if item:
            self.item(name)


def turn(name, y=0, x=0, lock=False, weight=None):
    entry = {'model': ID + name}
    if x % 360:
        entry['x'] = x % 360
    if y % 360:
        entry['y'] = y % 360
    if lock and (x % 360 or y % 360):
        entry['uvlock'] = True
    if weight and weight > 1:
        entry['weight'] = weight
    return entry


def write(out):
    surfaces.write(out)
    b = _Blocks(out)
    _building(b)
    _lights(b)
    _furniture(b)
    _houses(b)
    _travel(b)
    _harbour(b)
    _sport(b)
    academy.blocks(b)


# ---------------------------------------------------------------- walls, roofs and floors

def _building(b):
    for name, pictures in CUBES.items():
        for picture in pictures:
            b.flat(picture, 'cube_all', all=picture)
        choices = [turn(picture, weight=often) for picture, often in pictures.items()]
        b.state(name, {'': choices if len(choices) > 1 else choices[0]})
        first = next(iter(pictures))
        b.item(name, first)
    b.flat('limewash_pillar', 'cube_column', side='limewash_pillar', end='limewash_pillar_top')
    b.flat('limewash_pillar_horizontal', 'cube_column_horizontal', side='limewash_pillar', end='limewash_pillar_top')
    b.state('limewash_pillar', {'axis=x': turn('limewash_pillar_horizontal', 90, 90), 'axis=y': turn('limewash_pillar'),
                                'axis=z': turn('limewash_pillar_horizontal', 0, 90)})
    b.item('limewash_pillar')
    for name, block in STAIRS.items():
        pictures = list(CUBES[block].items())[:2]
        _stairs(b, f'{name}_stairs', pictures)
        _slab(b, f'{name}_slab', block, pictures)
    for name, block in WALLS.items():
        _wall(b, f'{name}_wall', next(iter(CUBES[block])))
    _pane(b, 'leaded_seaglass_pane', 'leaded_seaglass', 'brass_plating')
    _railing(b)
    for n in range(2):
        b.flat(f'heather_{n}', 'cross', cross=f'heather_{n}')
    b.state('heather', {'': [turn('heather_0'), turn('heather_1')]})
    b.out.json('models/item/heather', {'parent': 'minecraft:item/generated', 'textures': {'layer0': ID + 'heather_0'}})
    for cracks in range(4):
        b.flat(f'rime_ice_{cracks}', 'cube_all', all=f'rime_ice_{cracks}')
    b.state('rime_ice', {f'age={cracks}': {'model': f'{ID}rime_ice_{cracks}'} for cracks in range(4)})


def _named(name, pictures):
    """One model name per texture: the first keeps the plain name."""
    return [(name if n == 0 else f'{name}_{n}', picture, often) for n, (picture, often) in enumerate(pictures)]


def _stairs(b, name, pictures):
    models = _named(name, pictures)
    for model, picture, _ in models:
        for suffix, shape in (('', 'stairs'), ('_inner', 'inner_stairs'), ('_outer', 'outer_stairs')):
            b.flat(model + suffix, shape, bottom=picture, side=picture, top=picture)
    states = {}
    for side, base in (('east', 0), ('south', 90), ('west', 180), ('north', 270)):
        for half in ('bottom', 'top'):
            for shape in ('straight', 'inner_left', 'inner_right', 'outer_left', 'outer_right'):
                left = shape.endswith('left')
                x = 180 if half == 'top' else 0
                y = base
                if shape != 'straight':
                    y += (0 if left else 90) if half == 'top' else (-90 if left else 0)
                suffix = '' if shape == 'straight' else '_inner' if shape.startswith('inner') else '_outer'
                states[f'facing={side},half={half},shape={shape}'] = [turn(model + suffix, y, x, True, often) for model, _, often in models]
    b.state(name, states)
    b.item(name)


def _slab(b, name, block, pictures):
    models = _named(name, pictures)
    for model, picture, _ in models:
        b.flat(model, 'slab', bottom=picture, side=picture, top=picture)
        b.flat(model + '_top', 'slab_top', bottom=picture, side=picture, top=picture)
    b.state(name, {
        'type=bottom': [turn(model, weight=often) for model, _, often in models],
        'type=double': [turn(picture, weight=often) for picture, often in CUBES[block].items()],
        'type=top': [turn(model + '_top', weight=often) for model, _, often in models],
    })
    b.item(name)


def _wall(b, name, picture):
    b.flat(f'{name}_post', 'template_wall_post', wall=picture)
    b.flat(f'{name}_side', 'template_wall_side', wall=picture)
    b.flat(f'{name}_side_tall', 'template_wall_side_tall', wall=picture)
    b.flat(f'{name}_inventory', 'wall_inventory', wall=picture)
    parts = [{'when': {'up': 'true'}, 'apply': turn(f'{name}_post')}]
    for side, angle in TURNS.items():
        for height, suffix in (('low', '_side'), ('tall', '_side_tall')):
            parts.append({'when': {side: height}, 'apply': turn(name + suffix, angle, lock=True)})
    b.parts(name, parts)
    b.item(name, f'{name}_inventory')


def _pane(b, name, picture, edge):
    for suffix in ('post', 'side', 'side_alt', 'noside', 'noside_alt'):
        textures = {'pane': picture} if suffix.startswith('no') else {'pane': picture, 'edge': edge}
        b.flat(f'{name}_{suffix}', f'template_glass_pane_{suffix}', **textures)
    parts = [{'apply': turn(f'{name}_post')}]
    for side, suffix, angle in (('north', 'side', 0), ('east', 'side', 90), ('south', 'side_alt', 0), ('west', 'side_alt', 90)):
        parts.append({'when': {side: 'true'}, 'apply': turn(f'{name}_{suffix}', angle)})
    for side, suffix, angle in (('north', 'noside', 0), ('east', 'noside_alt', 0), ('south', 'noside_alt', 90), ('west', 'noside', 270)):
        parts.append({'when': {side: 'false'}, 'apply': turn(f'{name}_{suffix}', angle)})
    b.parts(name, parts)
    b.out.json(f'models/item/{name}', {'parent': 'minecraft:item/generated', 'textures': {'layer0': ID + picture}})


def _railing(b):
    b.carve('brass_railing_post', props.brass_railing, 'post')
    b.carve('brass_railing_side', props.brass_railing, 'side')
    parts = [{'apply': turn('brass_railing_post')}]
    parts += [{'when': {side: 'true'}, 'apply': turn('brass_railing_side', angle)} for side, angle in TURNS.items()]
    b.parts('brass_railing', parts)
    b.carve('brass_railing_inventory', props.brass_railing, 'whole')
    b.item('brass_railing', 'brass_railing_inventory')


# ---------------------------------------------------------------- lights

def _lights(b):
    # Invisible, like the game's own light block.
    for name in ('wicklight', 'doused_light', 'glimlight'):
        b.out.json(f'blockstates/{name}', {'variants': {'': {'model': 'minecraft:block/air'}}})
    b.single('glass_float', props.glass_float)
    for lit in (True, False):
        b.carve('brass_brazier' if lit else 'brass_brazier_unlit', props.brass_brazier, lit)
    b.state('brass_brazier', {'lit=false': turn('brass_brazier_unlit'), 'lit=true': turn('brass_brazier')})
    b.item('brass_brazier')
    b.carve('brass_lamp', props.brass_lamp, False)
    b.carve('brass_lamp_hanging', props.brass_lamp, True)
    b.state('brass_lamp', {'hanging=false': turn('brass_lamp'), 'hanging=true': turn('brass_lamp_hanging')})
    b.item('brass_lamp')
    b.facing('kindling_lantern', props.kindling_lantern)


# ---------------------------------------------------------------- the Lamp Hall, the stillroom and the gallery

def _furniture(b):
    b.single('kindling_pedestal', props.kindling_pedestal)
    b.facing('cormorant_lectern', props.cormorant_lectern)
    for name, build in (('hall_table', props.hall_table), ('hall_bench', props.hall_bench)):
        models = {'single': '', 'left': '_left', 'middle': '_middle', 'right': '_right'}
        ends = {'single': 'we', 'left': 'w', 'middle': '', 'right': 'e'}
        for part, suffix in models.items():
            b.carve(name + suffix, build, ends[part])
        b.state(name, {f'axis={axis},part={part}': turn(name + suffix, 0 if axis == 'x' else 90)
                       for axis in 'xz' for part, suffix in models.items()})
        b.item(name)
    b.facing('place_setting', props.place_setting, poses=LYING)
    b.facing('feast_platter', props.feast_platter, poses=LYING)
    b.single('magical_cauldron', props.magical_cauldron)
    b.facing('stillroom_shelf', props.stillroom_shelf)
    b.facing('herb_rack', props.herb_rack)
    b.facing('brass_telescope', props.brass_telescope)


# ---------------------------------------------------------------- things in House colours

def _houses(b):
    for house in HOUSES:
        b.facing(f'{house}_shield', props.house_shield, house, poses=MOUNTED, flat_light=True)
        b.facing(f'{house}_armchair', props.armchair, house)
        b.facing(f'{house}_awning', props.awning, house)
        column = f'{house}_tide_column'
        for part in ('lower', 'middle', 'upper'):
            b.carve(f'{column}_{part}', props.tide_column, part, house)
        b.state(column, {f'part={part}': turn(f'{column}_{part}') for part in ('lower', 'middle', 'upper')})
        b.item(column, f'{column}_lower')
        # The game draws the pole and the waving cloth. The block model only gives the particles.
        banner = f'{house}_banner'
        b.out.image(f'textures/entity/{banner}', fixtures.banner_cloth, args=(house,))
        b.out.mesh(f'{banner}_pole', fixtures.banner_pole, (house,))
        b.out.json(f'models/block/{banner}', {'textures': {'particle': f'wizardingcraft:item/{banner}'}})
        b.state(banner, {'': {'model': ID + banner}})


# ---------------------------------------------------------------- travel, the harbour and the match field

def _travel(b):
    b.carve('tidewell', props.tidewell, False)
    b.carve('tidewell_lit', props.tidewell, True)
    b.state('tidewell', {'lit=false': turn('tidewell'), 'lit=true': turn('tidewell_lit')})
    b.item('tidewell')
    b.carve('tidegate_stone', props.tidegate_stone, False, poses=BLOCK)
    b.carve('tidegate_stone_lit', props.tidegate_stone, True, poses=BLOCK)
    b.state('tidegate_stone', {'lit=false': turn('tidegate_stone'), 'lit=true': turn('tidegate_stone_lit')})
    b.item('tidegate_stone')
    face = {'uv': [0, 0, 16, 16], 'texture': '#veil', 'tintindex': 15}
    b.out.json('models/block/tidegate_veil', {
        'textures': {'veil': ID + 'tidegate_veil', 'particle': ID + 'tidegate_veil'},
        'elements': [{'from': [0, 0, 6.5], 'to': [16, 16, 9.5], 'shade': False, 'faces': {'north': face, 'south': face}}],
    })
    b.state('tidegate_veil', {'axis=x': turn('tidegate_veil'), 'axis=z': turn('tidegate_veil', 90)})


def _harbour(b):
    b.facing('ship_bell', props.ship_bell)
    b.single('rope_coil', props.rope_coil)
    b.carve('harbor_crate', props.harbor_crate, False)
    b.carve('harbor_crate_filled', props.harbor_crate, True)
    b.state('harbor_crate', {'filled=false': turn('harbor_crate'), 'filled=true': turn('harbor_crate_filled')})
    b.item('harbor_crate', 'harbor_crate_filled')


def _sport(b):
    b.carve('galeball_mast', props.galeball_mast, 'pole')
    b.carve('galeball_mast_base', props.galeball_mast, 'base')
    b.state('galeball_mast', {'base=false': turn('galeball_mast'), 'base=true': turn('galeball_mast_base')})
    b.item('galeball_mast', 'galeball_mast_base')
    for name, radius in fixtures.GATES.items():
        b.out.mesh(name, fixtures.gate, (radius, name == 'crown_gate'))
        b.out.json(f'models/block/{name}', {'textures': {'particle': ID + 'galeball_mast'}})
        b.state(name, {'': {'model': ID + name}})
        b.out.model(f'item/{name}', props.small_gate, (name,), MOUNTED, True, flat_light=True)
