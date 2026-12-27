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

# One line each, for the spell wheel and for lesson pages.
SPELL_TEXTS = {
    'wicklight': 'A warm flame off your wand tip that lights the way. Cast again to pinch it out.',
    'unhand': 'Cracks like a loosed rope and throws whatever the target is holding four blocks aside.',
    'bellstrike': 'Tolls like a great bell. Knocks the target back and leaves it dazed.',
    'driftgrasp': 'Hold to lift a creature, an item or a loose block. Scroll to push or pull it. Let go mid-swing to fling it.',
    'mirrorward': 'Hold to raise a pane of sea-glass that throws arrows, fireballs and spells back.',
    'safe_harbor': 'A lamp-house of light. Hostile creatures and projectiles stay out, friends inside slowly heal.',
    'hearthroar': 'A fan of furnace flame. Lights campfires, furnaces and candles, and melts ice.',
    'breakwater': 'An arcing jet of seawater. Puts out fires, shoves creatures back and fills cauldrons.',
    'latchlift': 'Opens iron doors, trapdoors and locked chests. Cast again to shut a door.',
    'stonestill': 'Bands of runes hold the target still: no moving, no jumping, no attacking.',
    'lantern_whale': 'Hold, then let go: a glowing whale swims out ahead and scatters the dark things in its way.',
    'shoreshatter': 'A white-hot ball that bursts like a wave against a cliff.',
    'fogstep': 'Hold to send a shape of fog ahead, let go to be where it stands.',
    'lodecall': 'Calls dropped items, the Cinder or your own broom straight to you.',
    'squall': 'A wall of wind that throws everything in front of you back.',
    'rimebind': 'Locks the target in ice and freezes the water it crosses.',
    'mendlight': 'Mends a friend, or yourself if you sneak. Cures poison and wither.',
    'tomfoolery': 'A wave of confetti that shrinks hostile creatures and makes them forget their quarrel.',
    'thresher': 'Three crescent blades in quick succession. The cuts go on bleeding.',
    'eclipse_lance': 'The light goes out, and then so does the target. Forbidden.',
}

PAGES = {'duel': 'Duelling', 'craft': 'Everyday Magic'}

WANDS = {
    'driftwood': ('Washed up smooth. It likes company.', 'Stronger Lantern Whale and Unhand'),
    'ashwood': ('Listens twice before it speaks.', 'Wards last longer and return sooner'),
    'blackthorn': ('Warm to the touch. Do not wave it about.', 'Stronger fighting and storm spells'),
    'lodestar': ('Nobody made it. It fell.', 'Brightest of all, and hard to outlast in a clash'),
}

# How magic kills: by nobody in particular, by somebody, and by somebody whose wand has a name.
DEATHS = {
    'bolt': ('%1$s was struck down by magic', '%1$s was struck down by %2$s', '%1$s was struck down by %2$s using %3$s'),
    'flame': ('%1$s stood too close to the hearth', '%1$s was roasted by %2$s', '%1$s was roasted by %2$s using %3$s'),
    'brine': ('%1$s was scalded by seawater', '%1$s was scalded by %2$s', '%1$s was scalded by %2$s using %3$s'),
    'blast': ('%1$s was dashed against the shore', '%1$s was dashed to pieces by %2$s', '%1$s was dashed to pieces by %2$s using %3$s'),
    'bleed': ('%1$s bled out after a fight with %2$s', '%1$s bled out', '%1$s bled out'),
    'thunderclap': ('%1$s was struck by a Thunderhead', '%1$s was struck by a Thunderhead that %2$s sent', '%1$s was struck by a Thunderhead that %2$s sent with %3$s'),
    'eclipse': ('%1$s went out like a light', '%1$s was put out by %2$s', '%1$s was put out by %2$s using %3$s'),
    'chill': ('%1$s lost all warmth', '%1$s was snuffed out by %2$s', '%1$s was snuffed out by %2$s'),
    'fang': ('%1$s was bitten in two', '%1$s was swallowed by %2$s', '%1$s was swallowed by %2$s'),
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

# The title and the text of every advancement.
ADVANCEMENTS = {
    'root': ('Wizarding Craft', 'Hold a wand of your own'),
    'first_lesson': ('Do Try This at Home', 'Learn a spell from a lesson page'),
    'every_spell': ('Top of the Class', 'Know all twenty spells'),
    'clash': ('After You. No, After You', 'Win a spell clash'),
    'brew': ('Stir Until It Glows', 'Finish a brew in a Magical Cauldron'),
    'every_brew': ('A Full Stillroom Shelf', 'Get hold of all five brews'),
    'broom': ('Feet Off the Ground', 'Ride a broom'),
    'match': ('Home Before the Horn', 'Win a Galeball match'),
    'straystar': ('Quick Hands', 'Catch the Straystar in a match'),
    'skerry': ('Mind the Tide', 'Reach the Skerry'),
    'kindled': ('It Knows Where You Belong', 'Let the Kindling Lantern choose your House'),
    'tidewell': ('In at One End, Out at the Other', 'Travel by tidewell'),
    'mantle': ('Who Said That?', 'Get hold of a Fogweave Mantle'),
    'every_artifact': ('Deep Pockets', 'Own the Fogweave Mantle, the Soundings Chart, an Ebbglass, a Glimjar and some Moonsalt'),
    'galehorn': ('Manners Make the Galehorn', 'Bow to a Galehorn and win its trust'),
    'post': ('Signed, Sealed, Slightly Damp', 'Have a puffin deliver a parcel for you'),
    'snuffer': ('Lights Back On', 'Defeat a Snuffer'),
    'wrecker': ('Out of the Fog', 'Defeat a Wrecker in a duel'),
    'stare': ('A Taste of Its Own Gaze', "Throw a Saltwyrm's stare back at it"),
    'saltwyrm': ('Worth Its Salt', 'Defeat a Saltwyrm'),
    'lodestar': ('Three Become One', 'Make or find the Lodestar'),
}

MESSAGES = {
    'cast.refused.no_wand': 'You need a wand in hand to cast %s',
    'cast.refused.not_learned': "You haven't learned %s yet",
    'cast.refused.forbidden': '%s is forbidden on this server',
    'cast.refused.stilled': "You can't lift a finger, let alone cast %s",
    'cast.refused.on_cooldown': '%s is still recovering',
    'cast.refused.not_enough_mana': 'Not enough mana for %s',
    'travel.refused.too_far': 'Step into a lit tidewell to travel',
    'travel.refused.unknown': "You haven't found that tidewell yet",
    'travel.refused.unreachable': 'The way to that tidewell is closed',
    'kindling.result': 'The lantern burns for you',
    'kindling.title': 'The Kindling',
    'kindling.progress': 'Question %s of %s',
    'kindling.thinking': 'The lantern thinks about you...',
    'kindling.has_house': 'You already belong to %s. The lantern asks again.',
    'house.standings': 'How the Houses stand:',
    'house.standing': '%s: %s points',
    'house.kiln.perk': 'Your spells burn hotter: 15% more damage, and two more hearts when it gets tight',
    'house.briar.perk': 'Good brews last a fifth longer for you, and you need less rest after the sharpest spells',
    'house.comet.perk': '30 more mana, and it comes back a fifth faster',
    'house.tide.perk': 'A quarter more defence, and neither poison nor hunger can touch you',
    'block.house_door.closed': 'This door only opens for %s. Or for those who know Latchlift.',
    'travel.no_arch': 'The arch is not closed all around',
    'item.ferry_token.hint': 'Hold it against an arch of tidegate stone',
    'item.robes.mana': 'All four pieces together: 50 more mana',
    'telescope.hint': 'Scroll to look closer. Sneak to step back.',
    'lesson.learned': 'You have learned %s',
    'lesson.known': 'You already know %s',
    'wand.chosen': '%s has chosen you',
    'wheel.no_wand': 'Take a wand in hand to open the spell wheel',
    'wheel.locked': 'Not learned yet',
    'wheel.hint': 'Scroll to turn the page. Right-click a spell to mark it as a favourite.',
    'key.category': 'Wizarding Craft',
    'key.spell_wheel': 'Spell Wheel (hold)',
    'key.next_favorite': 'Next Favourite Spell',
    'key.call_broom': 'Call Broom',
    'itemGroup.main': 'Wizarding Craft',
    'attribute.max_mana': 'Max Mana',
    'attribute.mana_regeneration': 'Mana per Second',
    'effect.stonestill': 'Stonestill',
    'effect.rimebound': 'Rimebound',
    'effect.tomfoolery': 'Tomfoolery',
    'effect.bleeding': 'Bleeding',
    'effect.fairwind': 'Fairwind',
    'effect.mummery': 'Mummery',
    'effect.calm': 'Calm Water',
    'effect.slumber': 'Slumber',
    'effect.netted': 'Netted',
    'effect.salted': 'Crusted in Salt',
    'attribute.disguise': 'Borrowed Face',
    'message.critical': 'Critical!',
    'message.slipped': 'Missed!',
    'message.cauldron.empty': 'Fill it with a bucket of water, or with Breakwater',
    'message.cauldron.cold': 'The water is cold. A fire or a campfire has to burn under it.',
    'message.cauldron.warming': 'The water is getting warm...',
    'message.cauldron.bare': 'It boils. Drop the ingredients in.',
    'message.cauldron.more': 'Inside: %s. Something is still missing.',
    'message.cauldron.stir': 'Inside: %s. Stir it with your wand!',
    'message.cauldron.done': '%s is ready. Bottles left: %s',
    'message.cauldron.bottle': 'Fill it into glass bottles',
    'message.cauldron.refused': 'That does not go with what is inside',
    'message.ebbglass.empty': 'The glass has nothing to remember yet',
    'message.tidewell.named': 'This tidewell is called %s now',
    'message.tidewell.dark': '%s. Scatter moonsalt into it to travel.',
    'message.tidewell.lit': '%s. Step into the light!',
    'message.glimjar.nothing': 'There is no lamp near enough to catch',
    'tooltip.fogweave_mantle': 'Wear it, and nobody sees you: not your armour, not what you hold',
    'tooltip.soundings_chart': 'Everything alive within 80 blocks answers it',
    'tooltip.soundings_chart.use': 'Hold it to unfold it',
    'tooltip.ebbglass': 'Turn it over to be where you were five seconds ago, as well as you were then',
    'tooltip.moonsalt': 'Scatter it into a tidewell, then step into the light',
    'tooltip.glimjar': 'Draws in the light of every lamp near by',
    'tooltip.glimjar.full': '%s lights inside. Use it to pour them out again.',
    'tooltip.brew.drink': 'Drink it',
    'tooltip.brew.throw': 'Throw it',
    'chart.echoes': '%s echoes',
    'message.galehorn.still': 'Stand still...',
    'message.galehorn.shy': 'You moved, and it shied away',
    'message.galehorn.trust': 'It bows to you. You may ride it!',
    'message.saltwyrm.look_away': 'Look away! Or hold up a mirror...',
    'message.saltwyrm.mirrored': 'It has seen its own eyes!',
    'message.post.tamed': 'Your puffin! Give it something to carry.',
    'message.post.sent': 'Off it goes, to %s',
    'message.post.nothing': 'Hold what you want to send',
    'message.post.not_now': 'The puffin cannot take that now',
    'message.post.received': 'A puffin brings you %s from %s',
    'message.post.returned': 'Your puffin comes back with %s. Nobody was there.',
    'post.title': 'Who gets this?',
    'post.nobody': 'You know nobody you could send this to',
    'post.person': 'to their hands',
    'post.well': 'laid beside the tidewell',
    'travel.title': 'Where does the tide take you?',
    'travel.alone': 'You have not found another tidewell yet',
    'travel.here': 'You are here',
    'travel.away': '%s blocks %s',
    'travel.wind.n': 'north',
    'travel.wind.ne': 'northeast',
    'travel.wind.e': 'east',
    'travel.wind.se': 'southeast',
    'travel.wind.s': 'south',
    'travel.wind.sw': 'southwest',
    'travel.wind.w': 'west',
    'travel.wind.nw': 'northwest',
    'place.lamp_hall': 'Lamp Hall',
    'place.stillroom': 'Stillroom',
    'place.lantern_gallery': 'Lantern Gallery',
    'place.kiln_loft': 'Kiln Loft',
    'place.glasshouse': 'Glasshouse',
    'place.observatory': 'Observatory',
    'place.cellars': 'Tide Cellars',
    'place.wickmarket': 'Wickmarket',
    'place.field': 'Galeball Field',
    'place.gnarlwood': 'Gnarlwood Ring',
    'clash.push': 'Click fast!',
    'command.kit.showcase': '%s has everything for a showcase, and knows all twenty spells',
    'command.kit.seeker': '%s is dressed for a Galeball match',
    'command.boss.wrecker': 'A Wrecker steps out of the fog',
    'command.boss.snuffers': 'The lights are going out',
    'command.boss.saltwyrm': 'Something is coming closer, under the ground',
    'command.boss.dismissed': 'All %s of them are gone again',
    'command.boss.dismissed.one': 'It is gone again',
    'command.boss.nobody': 'There was nobody to send away',
    'command.boss.peaceful': 'They stay away in peaceful worlds. %s',
    'command.boss.peaceful.change': '[Make it normal]',
    'command.boss.harmless': 'In your game mode they leave you alone. %s',
    'command.boss.harmless.change': '[Fight in survival]',
    'command.click': 'Click to run %s',
    'command.cinematic.golden_hour': 'The sun is going down, and stays there',
    'command.cinematic.starry_night': 'The stars are coming out, and stay there',
    'command.cinematic.storm': 'A storm is coming up, and it stays',
    'command.cinematic.end': 'Time and weather go on as before',
    'command.cinematic.nothing': 'Time and weather already go their own way',
    'command.galeball.no_field': 'There is no Galeball field near. %s',
    'command.galeball.no_field.build': '[Raise one here]',
    'command.galeball.no_field.build.hint': 'Click to run /wiz spawn field',
    'command.galeball.running': 'A match is already being played on this field. %s',
    'command.galeball.running.stop': '[Stop it]',
    'command.galeball.running.stop.hint': 'Click to run /wiz galeball stop',
    'command.galeball.stopped': 'The match is over.',
    'command.galeball.none': 'Nobody is playing on this field.',
    'message.galeball.victory': '%s wins, %s to %s, and earns %s House points',
    'message.galeball.draw': 'A draw: %s to %s',
    'galeball.position.stargazer': 'Stargazer',
    'galeball.position.runner': 'Runner',
    'galeball.position.gatekeeper': 'Gatekeeper',
    'galeball.banner.kickoff': 'Kickoff!',
    'galeball.banner.goal': '%s scores!',
    'galeball.banner.own_goal': '%s scores!',
    'galeball.banner.straystar_sighted': 'The Straystar is out!',
    'galeball.banner.straystar_caught': '%s has the Straystar!',
    'galeball.banner.last_light': 'Last Light',
    'galeball.banner.victory': '%s wins!',
    'galeball.banner.draw': 'A draw!',
    'galeball.banner.points': '+%s',
    'galeball.banner.points_by': '+%s  %s',
    'galeball.banner.own_goal_by': '+%s  Own goal: %s',
    'galeball.banner.double': 'Every goal counts double',
    'galeball.banner.catch': 'Right-click to catch it',
    'galeball.banner.house_points': '+%s House points',
    'galeball.get_ready': 'Get ready',
    'galeball.you_are': 'You are the %s',
    'galeball.advice.throw': 'Fly into it. Hold right-click to throw it',
    'galeball.advice.bat': 'Left-click: bat a Thunderhead away',
    'galeball.advice.catch': 'Right-click it when you are close: +50',
    'galeball.advice.guard': 'Stay in front of your three gates',
    'galeball.advice.pass': 'Catch it. Hold right-click to throw it',
    'galeball.double': 'x2',
    'tooltip.cinder': 'A live coal in a wicker cage. It does not burn those who hold it well.',
    'tooltip.cinder.throw': 'Hold to wind up, let go to throw',
    'tooltip.thunderhead': 'Follows whoever flies. Rumbles before it strikes.',
    'tooltip.straystar': 'A fallen star that does not care for being caught',
    'tooltip.storm_paddle': 'Swing it at a Thunderhead to send it to somebody else',
    'command.spawn.busy': 'Something is still being built. Wait until it stands.',
    'command.spawn.academy': 'Skerrywick rises before you...',
    'command.spawn.academy.progress': 'Skerrywick rises',
    'command.spawn.academy.done': 'Welcome to Skerrywick. The Lamp Hall is straight ahead.',
    'command.spawn.market': 'The Wickmarket lights its lamps...',
    'command.spawn.market.progress': 'The Wickmarket rises',
    'command.spawn.market.done': 'Welcome to the Wickmarket. Brooms on your left, wands on your right.',
    'command.spawn.field': 'A Galeball field rises out of the ground...',
    'command.spawn.field.done': 'The field is ready. Ring the ship\'s bell at the gateway to start a match.',
    'command.tp.academy': 'To the academy',
    'command.tp.hall': 'To the Lamp Hall',
    'command.tp.gallery': 'To the balcony of the lighthouse',
    'command.tp.market': 'To the Wickmarket',
    'command.tp.field': 'To the Galeball field',
    'command.tp.gnarlwood': 'To the Gnarlwood',
    'command.tp.home': 'Back to where you came from',
    'command.tp.no_realm': 'This world has no Skerry',
    'command.tp.not_away': 'You are not in the Skerry',
    'command.house.set': '%s belongs to %s now',
    'message.figurehead.still': 'The Old Figurehead stands still',
    'message.figurehead.answers': 'The Old Figurehead shoots back what hits it',
    'message.figurehead.duels': 'The Old Figurehead duels: its bolts meet yours',
    'message.figurehead.total': 'Total %s',
    'tooltip.old_figurehead.story': 'Has been hit by worse.',
    'tooltip.old_figurehead.use': 'Use it with an empty hand: stand still, shoot back or duel',
    'tooltip.old_figurehead.take': 'Sneak and hit it to take it down',
    'tooltip.spell.cost': '%s mana',
    'tooltip.spell.cost.held': '%s mana each second while held',
    'tooltip.spell.cost.then_held': '%s mana, then %s each second while held',
    'tooltip.spell.cooldown': '%s s to recover',
    'tooltip.wand.mana': '%s mana cost',
    'tooltip.wand.cooldown': '%s recovery time',
    'tooltip.wand.velocity': '%s bolt speed',
    'tooltip.wand.chose': 'It chose %s',
    'tooltip.wandwrights_box': 'The wand inside has already made up its mind',
    'message.broom.none': 'No broom of yours answers',
    'tooltip.broom.sandpiper': 'Patient, sturdy, and never yet late for breakfast',
    'tooltip.broom.stormpetrel': 'Happiest when everybody else has gone indoors',
    'tooltip.broom.peregrine': 'Burns a gold line across the sky when it is let loose',
    'tooltip.broom.speed': '%s blocks a second',
    'tooltip.broom.boost': '%s with a boost',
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
    'mown_turf': 'Mown Turf',
    'pale_mown_turf': 'Pale Mown Turf',
    'glass_float': 'Glass Float',
    'brass_brazier': 'Brass Brazier',
    'brass_lamp': 'Brass Lamp',
    'wicklight': 'Wicklight',
    'doused_light': 'Doused Light',
    'glimlight': 'Glimlight',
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
    'rime_ice': 'Rime Ice',
    'galeball_mast': 'Galeball Mast',
    'clockwork_stair': 'Clockwork Stair',
    'great_lamp': 'Great Lamp',
    'low_gate': 'Low Gate',
    'middle_gate': 'Middle Gate',
    'crown_gate': 'Crown Gate',
}

HOUSE_BLOCKS = {'shield': 'Shield', 'banner': 'Banner', 'armchair': 'Armchair', 'awning': 'Awning', 'tide_column': 'Tide-Column', 'door': 'Door'}

ITEMS = {
    'driftwood_wand': 'Driftwood & Storm-Petrel Plume',
    'ashwood_wand': 'Ashwood & Moonhare Whisker',
    'blackthorn_wand': 'Blackthorn & Ember Coal',
    'lodestar_wand': 'The Lodestar',
    'wandwrights_box': "Wandwright's Box",
    'lesson_page': 'Lesson Page',
    'lesson_page.of': 'Lesson Page: %s',
    'old_figurehead': 'Old Figurehead',
    'sandpiper_broom': 'Sandpiper',
    'stormpetrel_broom': 'Stormpetrel',
    'peregrine_broom': 'Peregrine',
    'cinder': 'The Cinder',
    'straystar': 'The Straystar',
    'thunderhead': 'Thunderhead',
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
    'kelpmend_tonic.does': 'Heals at once and gives four golden hearts',
    'fairwind_cordial.does': 'Three minutes of luck: you are quick, your spells hit hard, and much misses you',
    'mummers_draught.does': 'Three minutes with a face that is not yours',
    'calmwater_philtre.does': 'Monsters around it forget their anger for 20 seconds',
    'lullwater.does': 'Everything around it sleeps for 10 seconds',
    'heather_straw': 'Heather Straw',
    'fogthread': 'Fogthread',
    'star_splinter': 'Star Splinter',
    'saltwyrm_fang': 'Saltwyrm Fang',
}

HOUSE_CLOTHES = {'hood': 'Hood', 'robes': 'Robes', 'leggings': 'Leggings', 'boots': 'Boots', 'jersey': 'Match Jersey'}

THINGS = {'old_figurehead': 'Old Figurehead', 'lantern_whale': 'Lantern Whale', 'safe_harbor': 'Safe Harbor', 'spell_bolt': 'Spell',
          'broom': 'Broom', 'cinder': 'The Cinder', 'thunderhead': 'Thunderhead', 'straystar': 'The Straystar', 'flyer': 'Galeball Player',
          'thrown_brew': 'Thrown Brew', 'net_snare': 'Thrown Net'}

SHOPS = {
    'wands': "Oake's Wands",
    'brooms': 'Gannet & Gale',
    'robes': 'Thread & Tide',
    'tea': 'The Warm Kettle',
    'books': 'Dog-Eared Books',
    'sweets': 'Sugar Shoals',
    'post': 'Puffin Post',
    'herbs': 'Moss & Mortar',
}

# What keepers say to whoever comes in.
GREETINGS = {
    'maren_oake': ['Come in, %s! Mind the shavings.', 'There you are, %s. One of these wands keeps asking for you.', "Not that one, %s. It bites."],
    'ysolde_gannet': ['Fair wind, %s! What are you flying?', 'Storm coming in, %s. Perfect day for it.', 'Boots off the counter, %s.'],
    'tobiah_fenn': ['Smell that, %s? That is progress.', 'Sleeves up, %s. Your eyebrows are at your own risk.', 'If it turns green, %s, run.'],
}

# The computer players: five for every House, in the order of the faces in skins.py.
FLYERS = [
    'Rook Emberly', 'Sable Ashdown', 'Tamsin Coalfell', 'Bram Kettleby', 'Marigold Flint',
    'Hazel Thornley', 'Odo Bramwell', 'Fern Hollis', 'Pippa Quickset', 'Wick Mossop',
    'Lyra Penumbra', 'Caspian Vane', 'Ione Starling', 'Quill Merriday', 'Orrin Nightjar',
    'Nell Saltmarsh', 'Finn Harrower', 'Coral Tidewell', 'Mab Driftwood', 'Perrin Shoal',
]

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
        add('house', f'{name}.short', plain)
        for kind, thing in HOUSE_BLOCKS.items():
            add('block', f'{name}_{kind}', f'{plain} {thing}')
        for kind, thing in HOUSE_CLOTHES.items():
            add('item', f'{name}_{kind}', f'{plain} {thing}')
    for name, text in BLOCKS.items():
        add('block', name, text)
    for name, text in ITEMS.items():
        add('item', name, text)
    for name, text in THINGS.items():
        add('entity', name, text)
    for number, text in enumerate(FLYERS, 1):
        add('galeball', f'name.{number}', text)
    for name, text in SHOPS.items():
        add('shop', name, text)
    for name, lines in GREETINGS.items():
        for number, text in enumerate(lines):
            add('entity', f'{name}.greeting.{number}', text)
    for name, text in CREATURES.items():
        add('entity', name, text)
        add('item', f'{name}_spawn_egg', f'{text} Spawn Egg')
    for name, text in SPELLS.items():
        add('spell', name, text)
        add('spell', f'{name}.description', SPELL_TEXTS[name])
    for name, text in PAGES.items():
        add('page', name, text)
    for name, (story, gift) in WANDS.items():
        add('tooltip', f'wand.{name}.story', story)
        add('tooltip', f'wand.{name}.gift', gift)
    for name, texts in DEATHS.items():
        for ending, text in zip(('.player', '', '.item'), texts):
            add('death.attack', name + ending, text)
    for key, text in MESSAGES.items():
        kind, name = key.split('.', 1)
        add(kind, name, text)
    for name, (title, text) in ADVANCEMENTS.items():
        add('advancements', f'{name}.title', title)
        add('advancements', f'{name}.description', text)
    for number, (question, answers) in enumerate(QUESTIONS, 1):
        add('kindling', f'question.{number}', question)
        for letter, answer in enumerate(answers, 1):
            add('kindling', f'question.{number}.answer.{letter}', answer)
    out.json('lang/en_us', words)
