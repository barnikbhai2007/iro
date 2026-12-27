# Build plan

What each phase has to deliver before it counts as done. Names, colours and numbers come from
[WORLD_BIBLE.md](WORLD_BIBLE.md), files are listed in [PROJECT_TREE.md](PROJECT_TREE.md).

Rules for every phase:

- Nothing is left as a stub. Every class, packet, recipe, loot table, model and texture is finished.
- No silent casts: every spell has several vanilla sounds layered at different pitches.
- It has to look good on video. Effects use the renderer in `client/vfx`, not plain particles.
- Drawing goes through normal game layers, so Sodium, Iris and shader packs keep working.
- Unit tests, server tests and a scripted client run pass before anything is pushed.

## Phase 1: foundation

Gradle project, entrypoints, config file, all eight packets, saved player data, effects engine.

## Phase 2: art

`tools/generate_assets.py` draws all textures, models, blockstates, loot tables, tags and the language file,
low poly and in Minecraft's own simple style.

- Hero items are built from several boxes with slanted parts, never flat sprites: four wands, three
  brooms, the Straystar, the Cinder, the Storm Paddle, the Kindling Lantern and the artifacts.
- Wands point forward along the crosshair in first and third person.
- Blocks: glass float (light 14, no gravity, flickering flame), goal mast with octagonal gates in three
  sizes, waving House banners, shields with 32x32 crests, furniture that joins up and can be sat on,
  academy building blocks, and the living tideglass vault.
- 16x16 item icons and spell sigils, 32x32 crests: light from the top left, few clean tones, a dark line of
  the same hue and no pure black.
- GUI art: parchment with gold corners for the spell wheel, the Kindling, the Soundings Chart and
  tidewell travel. Mana bar, active-spell badge and match scoreboard.
- Creatures, keepers and worn robes are modelled in the phase that animates them.

## Phase 3: wands and spells 1 to 10

- Four wands with their stats, and the Wandwright's Box that picks one to suit its owner.
- Mana: 100, or 150 in House robes. Comes back at 12 per second after 1.5 s without casting.
- Right-click casts. Mirrorward, Driftgrasp, Lantern Whale and Fogstep are held.
- Hold `R` for the spell wheel (two pages, sigils, cost, cooldown sweep, release to choose).
  `V` or Shift + scroll steps through favourites.
- HUD at the bottom right: sigil, name, cooldown ring, glowing mana bar.
- Survival players learn the spells they do not start with from Lesson Pages, found in old chests.

## Phase 4: spells 11 to 20 and clashes

- Two opposing bolts lock for 2.5 s with sparks, camera rumble and a rising chime. Faster clicking or the
  Lodestar wins, and the loser is thrown back by an explosion. Works between players and against Wreckers.
- The Old Figurehead: a practice dummy that shows damage and spell names and sends practice bolts back.

## Phase 5: brooms and Galeball

- Flight: W speeds up, S brakes and hovers, looking up or down climbs or dives, Space lifts, Ctrl boosts
  with speed lines and whistling wind. Smooth roll up to 28 degrees, a gentle bob when still, 3 s of slow
  falling after jumping off in mid-air. Shift + Lodecall or `B` calls your broom.
- Field 96 x 56 with four House stands. Goals are counted when the ball crosses the plane of a gate, and
  set off fireworks, a horn, cheering and a banner on the HUD.
- The Cinder is carried under the arm. Hold right-click to charge a throw, with a preview of its arc.
- Two Thunderheads that rumble for a second before they strike. A Storm Paddle sends them at the nearest rival.
- The Straystar flies smooth curves, sheds sparkles within 18 blocks and is caught within 2.5 blocks.
- `/wiz galeball start solo` gives a full 4 v 4 match with computer players in every position.

## Phase 6: the Skerry

- Tidegate arch and Ferry Token lead to the realm: academy, field, water, keeper's cottage, Wickmarket and
  the edge of the Gnarlwood.
- `/wiz spawn academy` builds the academy over about 40 ticks with a progress bar and puts you on the causeway.
- Lamp Hall 42 x 23 x 20 (an odd width, so that the aisle has a middle): four set tables, 24 bobbing floats, living ceiling, dais with lectern and pedestal,
  four Tide-Columns that show the real House points.
- Clockwork Stair: three stairs that swing every 20 s and carry whoever stands on them.
- Four House common rooms that open to members or to Latchlift, duelling deck, stillroom with a brewing master,
  lantern gallery with a brass telescope, market with two traders.
- The Kindling: five questions, drumroll, title, fireworks, robes and a lasting perk.

## Phase 7: brews, artifacts and creatures

- Cauldron brewing: heat it, fill it, drop ingredients in, stir with a wand, bottle it. Five brews.
- Fogweave Mantle, Soundings Chart, Ebbglass, Moonsalt and Tidewells, Glimjar.
- Snuffer, Wrecker, Post Puffin, Galehorn, Netcaster and the Saltwyrm, each with its own many-part model.

## Phase 8: showcase tools

- The whole `/wiz` command set: `kit`, `spawn`, `tp`, `galeball`, `kindle`, `house`, `boss`, `cinematic`.
- One creative tab in order: wands, brooms and sport, robes and artifacts, brews and ingredients, academy
  blocks, spawn eggs.
- Survival recipes, advancements, final build and run checks, and a checklist for filming.
- `kit` gives nothing twice and loses nothing. `boss spawn` tells you why nobody comes in a peaceful world.
- `cinematic` glides there in 160 ticks, also between two ticks, and gives back the game rules it found.
- Low sun turns the light golden, and clear nights show the river of stars, over the Skerry always a little and
  wherever a sky is held for a shot completely.
- Every recipe can be laid out on a crafting table without getting in the way of another one.
- Runs next to Sodium 0.8.15 and Iris 1.8.14. With Complementary Reimagined smoke and rings look like smoke and rings,
  and the river of stars stays in the sky.
