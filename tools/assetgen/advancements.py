"""The page of advancements. What they are called and what they say stands in lang.py."""
ID = 'wizardingcraft:'
WANDS = ('driftwood_wand', 'ashwood_wand', 'blackthorn_wand', 'lodestar_wand')
BREWS = ('kelpmend_tonic', 'fairwind_cordial', 'mummers_draught', 'calmwater_philtre', 'lullwater')
ARTIFACTS = ('fogweave_mantle', 'soundings_chart', 'ebbglass', 'glimjar', 'moonsalt')


def _deed(name):
    return {name: {'trigger': ID + 'deed', 'conditions': {'deed': name}}}


def _has(*items):
    return {f'has_{item}': {'trigger': 'minecraft:inventory_changed', 'conditions': {'items': [{'items': ID + item}]}} for item in items}


def _about(trigger, entity):
    return {entity: {'trigger': 'minecraft:' + trigger, 'conditions': {'entity': {'type': ID + entity}}}}


# Name: what comes before it, its picture, its frame, what has to happen, and whether one of those things is enough.
PAGE = {
    'root': (None, 'driftwood_wand', 'task', _has(*WANDS), True),
    'first_lesson': ('root', 'lesson_page', 'task', _deed('learned_spell'), False),
    'every_spell': ('first_lesson', 'cormorant_lectern', 'challenge', _deed('knows_every_spell'), False),
    'clash': ('root', 'blackthorn_wand', 'goal', _deed('won_clash'), False),
    'brew': ('root', 'magical_cauldron', 'task', _deed('brewed'), False),
    'every_brew': ('brew', 'fairwind_cordial', 'goal', _has(*BREWS), False),
    'broom': ('root', 'sandpiper_broom', 'task', {'rides': {'trigger': 'minecraft:started_riding', 'conditions': {
        'player': [{'condition': 'minecraft:entity_properties', 'entity': 'this', 'predicate': {'vehicle': {'type': ID + 'broom'}}}]}}}, False),
    'match': ('broom', 'storm_paddle', 'goal', _deed('won_match'), False),
    'straystar': ('broom', 'straystar', 'goal', _deed('caught_straystar'), False),
    'skerry': ('root', 'ferry_token', 'task', {'arrives': {'trigger': 'minecraft:changed_dimension', 'conditions': {'to': ID + 'skerrywick'}}}, False),
    'kindled': ('skerry', 'kindling_lantern', 'task', _deed('kindled'), False),
    'tidewell': ('skerry', 'moonsalt', 'task', _deed('travelled_by_well'), False),
    'mantle': ('skerry', 'fogweave_mantle', 'task', _has('fogweave_mantle'), False),
    'every_artifact': ('mantle', 'soundings_chart', 'goal', _has(*ARTIFACTS), False),
    'galehorn': ('skerry', 'heather', 'task', _about('tame_animal', 'galehorn'), False),
    'post': ('skerry', 'post_puffin_spawn_egg', 'task', _deed('puffin_delivered'), False),
    'snuffer': ('skerry', 'brass_lamp', 'task', _about('player_killed_entity', 'snuffer'), False),
    'wrecker': ('snuffer', 'glim', 'goal', _about('player_killed_entity', 'wrecker'), False),
    'stare': ('wrecker', 'tideglass', 'goal', _deed('mirrored_stare'), False),
    'saltwyrm': ('wrecker', 'saltwyrm_fang', 'challenge', _about('player_killed_entity', 'saltwyrm'), False),
    'lodestar': ('saltwyrm', 'lodestar_wand', 'challenge', _has('lodestar_wand'), False),
}


def write(out):
    for name, (parent, icon, frame, criteria, one_is_enough) in PAGE.items():
        display = {
            'icon': {'id': ID + icon}, 'frame': frame,
            'title': {'translate': f'advancements.wizardingcraft.{name}.title'},
            'description': {'translate': f'advancements.wizardingcraft.{name}.description'}}
        if parent is None:
            display |= {'background': ID + 'textures/block/saltworn_bricks_0.png', 'show_toast': False, 'announce_to_chat': False}
        out.data(f'wizardingcraft/advancement/{name}', {
            **({'parent': ID + parent} if parent else {}), 'display': display, 'criteria': criteria,
            'requirements': [list(criteria)] if one_is_enough else [[criterion] for criterion in criteria]})
