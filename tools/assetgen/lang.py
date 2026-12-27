"""Every word the player reads, in English."""

ORDERS = {
    'kiln': 'Order of the Kiln',
    'briar': 'Order of the Briar',
    'comet': 'Order of the Comet',
    'tide': 'Order of the Tide',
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

# The Kindling Lantern asks these. Each answer leans towards one Order; which one is decided in code.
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


def write(out):
    words = {}

    def add(kind, name, text):
        words[f'{kind}.wizardingcraft.{name}'] = text

    for name, text in ORDERS.items():
        add('order', name, text)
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
