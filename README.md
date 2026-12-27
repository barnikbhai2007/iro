# Wizarding Craft

A Fabric mod for Minecraft Java Edition 1.21.1. Study magic at **Skerrywick**, a school built into a
lighthouse on a storm-beaten sea stack: cast twenty spells, duel beam against beam, fly in Galeball
matches, and keep the lamps lit.

The setting, names and art are original. [docs/WORLD_BIBLE.md](docs/WORLD_BIBLE.md) describes the
world and holds every name, colour and number. [docs/PROJECT_TREE.md](docs/PROJECT_TREE.md) lists
the files and the phase each one belongs to, and [docs/PHASES.md](docs/PHASES.md) says what each
phase has to deliver.

## Build and run

You need Java 21. Gradle downloads everything else on the first run.

```sh
./gradlew build        # compiles, runs the tests, writes build/libs/wizardingcraft-<version>.jar
./gradlew runClient    # starts the game with the mod
./gradlew runServer    # starts a dedicated server with the mod
./gradlew runGametest  # tests the server side in a real world, without opening a window
```

To play it in a normal launcher, install Fabric Loader 0.16 or newer for 1.21.1, then put the jar
and [Fabric API](https://modrinth.com/mod/fabric-api) 0.104 or newer in your `mods` folder.

## Controls

Open a **Wandwright's Box** to get the wand that suits you, then hold it.

| Key | What it does |
|---|---|
| Right-click | Casts the chosen spell. Keep it held for spells that last, such as Mirrorward and Driftgrasp |
| Hold `R` | Opens the spell wheel. Point at a spell and let go to choose it, scroll to turn the page, right-click to mark a favourite |
| `V`, or Shift + scroll | Steps through your favourites |
| Scroll during Driftgrasp | Moves what you are holding nearer or further away |
| Right-click fast in a clash | Pushes the knot between two spells towards your opponent |

You start with five spells. *Lesson Pages* teach the others. They lie in shipwrecks, dungeons, libraries
and other old chests, and every one of them is in the creative menu.

To practise, put up an **Old Figurehead**. It shows the damage and the name of every spell that hits it.
Right-click it with an empty hand to choose what it does: stand still, send bolts back, or duel you so
that the spells clash. Nothing it casts hurts. Sneak and hit it to take it down.

## Redraw the art

Every texture, model, blockstate, block drop and text is made by a script. The results are already in the
repository, so you only need this after changing the script. It takes a few seconds.

```sh
python3 -m pip install -r tools/requirements.txt
python3 tools/generate_assets.py
```

It owns the `textures`, `models`, `blockstates`, `geometry` and `lang` folders inside
`src/main/resources/assets/wizardingcraft`, and the loot tables and tags inside `src/main/resources/data`.
Files placed there by hand are deleted on the next run.

## Settings

`config/wizardingcraft.json` is created on first launch. Changes apply the next time the game starts.

| Option | Default | Meaning |
|---|---|---|
| `shoreshatterBlockDamage.insideAcademy` | `false` | Whether Shoreshatter breaks blocks inside the academy |
| `shoreshatterBlockDamage.outsideAcademy` | `true` | Whether it breaks blocks anywhere else |
| `allowForbiddenSpellsInSurvival` | `true` | Whether Eclipse Lance works outside creative mode |
| `spellParticleDensity` | `"high"` | `low`, `medium` or `high`. Read by each player's own game |
| `enableSpellClash` | `true` | Whether opposing bolts lock together when they meet |
| `galeballMatchDurationSeconds` | `300` | Match length, from 60 to 3600 |

Camera shake follows Minecraft's *Distortion Effects* slider, and screen glows are softened by *Hide
Lightning Flashes*. Both are in the Accessibility settings.

## Progress

- [x] **Phase 1.** Project setup, config, networking, saved player data, effects engine
- [x] **Phase 2.** Asset generator: textures, 3D models, icons, menus, texts. All decorative blocks
- [x] **Phase 3.** Wands, mana, spell wheel, spells 1 to 10
- [x] **Phase 4.** Spells 11 to 20, spell clashes, training dummy
- [ ] **Phase 5.** Brooms and Galeball, with bots for solo matches
- [ ] **Phase 6.** The academy, the realm, the moving stair, Houses and shops
- [ ] **Phase 7.** Brewing, artifacts and creatures
- [ ] **Phase 8.** Commands, creative tab, recipes, showcase checklist
