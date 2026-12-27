# Wizarding Craft

A Fabric mod for Minecraft Java Edition 1.21.1. Study magic at **Skerrywick**, a school built into a
lighthouse on a storm-beaten sea stack: cast twenty spells, duel beam against beam, fly in Galeball
matches, and keep the lamps lit.

The setting, names and art are original. [docs/WORLD_BIBLE.md](docs/WORLD_BIBLE.md) describes the
world and holds every name, colour and number. [docs/PROJECT_TREE.md](docs/PROJECT_TREE.md) lists
the files and the phase each one belongs to, and [docs/PHASES.md](docs/PHASES.md) says what each
phase has to deliver. If you want to film it, start with
[docs/SHOWCASE_CHECKLIST.md](docs/SHOWCASE_CHECKLIST.md).

## Build and run

You need Java 21. Gradle downloads everything else on the first run.

```sh
./gradlew build        # compiles, runs the tests, writes build/libs/wizardingcraft-<version>.jar
./gradlew runClient    # starts the game with the mod
./gradlew runServer    # starts a dedicated server with the mod
./gradlew runGametest  # tests the server side in a real world, without opening a window
```

To play it in a normal launcher, install Fabric Loader 0.16 or newer for 1.21.1, then put the jar
and [Fabric API](https://modrinth.com/mod/fabric-api) 0.104 or newer in your `mods` folder. Sodium, Iris and shader packs
may be there, too.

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

## Flying

Click with a broom in your hand to get on it. *Sandpiper* is slow and easy, *Stormpetrel* is fast, and
*Peregrine* needs a steady hand.

| Key | On a broom |
|---|---|
| `W` / `S` | Speeds up / brakes and hovers. The broom goes where you look |
| Space / Ctrl | Lifts you straight up / gives you a burst of speed |
| Shift | Lets you jump off. High up you fall slowly for three seconds |
| `B`, or Shift + Lodecall | Calls your broom to you, wherever you left it |

Shift + right-click on a broom puts it back into your bag.

## Galeball

Four riders against four, over a field with three gates at each end. The low gate is worth 5 points, the
middle one 10 and the crown gate 20.

1. `/wiz spawn field` lets a field rise out of the ground in front of you. It takes about four seconds.
2. Ring the bell in one of the gateways, or type `/wiz galeball start solo`. Computer players take every
   position that is still free. Everybody else on the field joins in with `/wiz galeball start multiplayer`.
3. `/wiz galeball stop` ends the match early.

- **The Cinder:** fly into it, or right-click it, to catch it. Hold right-click to wind up, look where it
  should go, and let go. The dotted line shows its way. Right-click a rival who carries it to snatch it.
- **Thunderheads** rumble for a second before they strike. Swing the *Storm Paddle* at one and it goes for the
  nearest rival instead.
- **The Straystar** comes out some time after the start. The gauge under the score fills up as you get closer.
  Come at it from the side and right-click it: that is worth 50 points and starts *Last Light*, the last half
  minute, in which every goal counts double.

## The Skerry

The academy stands in a sea world of its own, together with the harbour market, a Galeball field and the edge
of the Gnarlwood. `/wiz tp academy` takes you there, and `/wiz tp home` back to where you were. Other places are
`hall`, `gallery`, `market`, `field` and `gnarlwood`.

Without commands you need a *Tidegate*: build a frame out of Tidegate Stone, at least one block wide and two high
inside, and use a *Ferry Token* on it.

`/wiz spawn academy` and `/wiz spawn market` build the same buildings in front of you in any other world.

- **The Kindling.** Right-click the lantern on the dais of the Lamp Hall and answer five questions. It names your
  House, dresses you in its robes and gives you its gift for good. A full set of robes also holds 50 mana.
- **The Clockwork Stair** in the lighthouse swings round every 20 seconds and carries whoever stands on it.
- **Common rooms** open for their members. *Latchlift* opens them for everybody else.
- **Tide-Columns** and the lectern in the Lamp Hall show the House points. Won matches add to them.
- **The market** takes *Glims*. Every keeper changes gold, emeralds and diamonds into them. Maren Oake has wands
  and Lesson Pages, Captain Ysolde Gannet brooms and everything for Galeball.

| House | Gift |
|---|---|
| Kiln | Spells hurt 15% more. Two more hearts while you are below half your health |
| Briar | Good potion effects last 20% longer. *Thresher* needs less rest |
| Comet | 30 more mana, and it comes back 20% faster |
| Tide | A quarter tougher. Poison and hunger do nothing to you |

## Brews

1. Set a *Magical Cauldron* over a fire or a campfire and fill it with a bucket of water, or with *Breakwater*.
2. When it boils, drop the ingredients in, in any order.
3. Stir with a wand (right-click), three times, and fill the brew into glass bottles. One pot fills three.

| Brew | Ingredients | What it does |
|---|---|---|
| Kelpmend Tonic | mushroom, honey bottle, glistering melon | Heals, and adds four golden hearts |
| Fairwind Cordial | gold ingot, glowstone, blaze powder, rabbit's foot | Three minutes in which everything goes right |
| Mummer's Draught | spider eye, kelp, sugar | You wear a stranger's face for three minutes |
| Calmwater Philtre | pink petals, sugar, ghast tear | Throw it: enemies forget what they were angry about |
| Lullwater | poppy, fermented spider eye, phantom membrane | Throw it: whoever breathes it in falls asleep |

## Artifacts

- **Fogweave Mantle.** Wear it and nobody sees you, neither your armour nor what you hold.
- **Soundings Chart.** Hold it to see everybody and everything that moves around you.
- **Ebbglass.** Takes you back to where you were five seconds ago, as well as you were then.
- **Moonsalt.** Scatter it into a *Tidewell* and step into the light to travel to any other well you know.
- **Glimjar.** Draws in the light of every lamp near by, and pours it out again.

## Creatures

- **Post Puffin.** Win it over with raw fish. Right-click it with something in your hand to send that to a player or
  to a Tidewell. It also rides on your shoulder.
- **Galehorn.** Offer it heather and stand still for three seconds while it walks around you. Then ride it, leap with
  the jump key, and beat its wings with the jump key while you are in the air. Look down to dive.
- **Snuffer.** Puts out every lamp it passes, chills you and drinks your warmth. Arrows ring off it, but a *Lantern
  Whale* burns it.
- **Netcaster.** Rears up before it throws its net. Step aside.
- **Wrecker.** A duelist who fogsteps, raises a Mirrorward and answers with Bellstrike and Eclipse Lance. Meet the
  lance with a bolt of your own to lock wands.
- **Saltwyrm.** Look away when its eyes light up, or raise a *Mirrorward* and let it see itself.

## Without creative mode

Everything has a recipe, or is found, bought or brewed. As soon as you pick up the main ingredient the recipe
book shows what it is good for. A way to begin:

1. *Star Splinters* are in everything magical: one gold ingot with four amethyst shards around it.
2. A splinter with leather and planks makes a *Wandwright's Box*, and with a feather and a stripped oak log a
   *Driftwood Wand*.
3. Copper, stone bricks and amethyst make *Tidegate Stone*, and copper with gold nuggets *Ferry Tokens*. That is the
   way to the Skerry, where heather for brooms grows and the market sells the rest.
4. The *Lodestar* takes a *Saltwyrm Fang*, a nether star and the three other wands.

The page *Wizarding Craft* among the advancements has 21 things to do.

## For videos

| Command | What it does |
|---|---|
| `/wiz kit showcase` | The best wand, broom and all artifacts in your hotbar, all 20 spells learned |
| `/wiz kit seeker` | Peregrine, Storm Paddle, a Cinder and flying clothes in your House colours |
| `/wiz cinematic golden_hour`, `starry_night` or `storm` | Sun, stars and weather glide there within eight seconds and stay. `/wiz cinematic end` lets them go |
| `/wiz boss spawn wrecker`, `snuffers` or `saltwyrm` | A fight begins in front of you. `/wiz boss dismiss` ends it |

They work for operators and in worlds with cheats, like all `/wiz` commands. The bosses leave you alone in creative mode.

## Redraw the art

Every texture, model, blockstate, block drop, recipe, advancement and text is made by a script. The results are already in the
repository, so you only need this after changing the script. It takes a few seconds.

```sh
python3 -m pip install -r tools/requirements.txt
python3 tools/generate_assets.py
```

It owns the `textures`, `models`, `blockstates`, `geometry` and `lang` folders inside
`src/main/resources/assets/wizardingcraft`, and the loot tables, recipes, advancements
and tags inside `src/main/resources/data`.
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
| `galeballMatchDurationSeconds` | `300` | How long a match lasts at most, from 60 to 3600. Catching the Straystar ends it sooner |

Camera shake follows Minecraft's *Distortion Effects* slider, and screen glows are softened by *Hide
Lightning Flashes*. Both are in the Accessibility settings.

## Progress

- [x] **Phase 1.** Project setup, config, networking, saved player data, effects engine
- [x] **Phase 2.** Asset generator: textures, 3D models, icons, menus, texts. All decorative blocks
- [x] **Phase 3.** Wands, mana, spell wheel, spells 1 to 10
- [x] **Phase 4.** Spells 11 to 20, spell clashes, training dummy
- [x] **Phase 5.** Brooms and Galeball, with computer players for solo matches
- [x] **Phase 6.** The academy, the realm, the moving stair, Houses and shops
- [x] **Phase 7.** Brewing, artifacts and creatures
- [x] **Phase 8.** Commands, creative tab, recipes, advancements, showcase checklist
