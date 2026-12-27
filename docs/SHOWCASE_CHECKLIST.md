# Showcase checklist

What to type for every shot, and what to try once before you film. Each command works from the chat.
You need operator rights or a world with cheats.

## Set up

1. Put `wizardingcraft-<version>.jar` and Fabric API into the `mods` folder. Sodium, Iris and a shader pack
   are optional. Sodium 0.8.15, Iris 1.8.14 and Complementary Reimagined have been tried together with this mod.
   With them spells light up their surroundings, and that looks best at dusk and at night.
2. Make a new **creative** world with cheats on and the difficulty on **Normal**. The three bosses do not
   appear in peaceful worlds.
3. Quiet the game, so that no text covers a shot:

   ```
   /gamerule announceAdvancements false
   /gamerule sendCommandFeedback false
   /gamerule doMobSpawning false
   ```

4. Type `/wiz kit showcase`. Your hotbar now holds the Lodestar, a Peregrine, the Fogweave Mantle, the Soundings
   Chart, an Ebbglass, a Glimjar, Moonsalt and a Fairwind Cordial. You know all 20 spells and every tidewell of the
   Skerry. Whatever was in your hotbar moves into your bag.

`F1` hides the hotbar, the mana bar, the chat and all pop-ups. `F5` shows you from outside.

## Commands at a glance

| Command | What it does |
|---|---|
| `/wiz kit showcase` or `seeker` | Everything for a showcase, or for a Galeball match in your House colours |
| `/wiz cinematic golden_hour`, `starry_night`, `storm` | The sky glides there within eight seconds and stays |
| `/wiz cinematic end` | Time and weather go on as before |
| `/wiz boss spawn wrecker`, `snuffers`, `saltwyrm` | A fight begins in front of you, with an entrance |
| `/wiz boss dismiss` | All of them are gone again, for the next take |
| `/wiz tp academy`, `hall`, `gallery`, `market`, `field`, `gnarlwood`, `home` | Takes you there, or back |
| `/wiz spawn academy`, `market`, `field` | Builds it in front of you, in any world |
| `/wiz galeball start solo` or `multiplayer`, `/wiz galeball stop` | Starts or ends a match |
| `/wiz kindle` | The Kindling Lantern asks you its five questions |
| `/wiz house set <house>`, `/wiz house points <house> add <number>` | Changes your House, or its points |

## Shot list

- [ ] **The academy at sunset.** `/wiz cinematic golden_hour`, then `/wiz tp academy`. Walk along the causeway, or
      circle the lighthouse on the Peregrine (double-tap space in creative works, too).
- [ ] **The academy rises.** In a flat world look at an empty place and type `/wiz spawn academy`.
- [ ] **The Lamp Hall.** `/wiz tp hall`. Look up: light ripples through the ceiling as if the hall lay under the sea. Best at night.
- [ ] **The Kindling.** Right-click the lantern on the dais, or type `/wiz kindle`. The ceremony ends with your House
      in large letters, fireworks and your robes.
- [ ] **The spell wheel.** Hold `R` with the wand in your hand and scroll through its pages.
- [ ] **Twenty spells.** Put up an *Old Figurehead* in the open. It shows the name and the damage of everything that
      hits it. *Hearthroar*, *Shoreshatter*, *Thresher*, *Squall* and *Lantern Whale* fill the most of the picture.
- [ ] **A spell clash.** `/wiz boss spawn wrecker` in survival mode. When the light in its hand grows dark and
      gold, answer with *Eclipse Lance* and click as fast as you can. The *Old Figurehead* does it, too, if you set
      it to duel.
- [ ] **The lights go out.** At night in a lit place: `/wiz boss spawn snuffers`. Drive them off with
      *Lantern Whale*.
- [ ] **The Saltwyrm.** `/wiz boss spawn saltwyrm` in an open field. It comes up right under you, so keep moving.
      Hold up *Mirrorward* while its eyes glow.
- [ ] **Galeball.** `/wiz tp field`, `/wiz kit seeker`, `/wiz galeball start solo`. Best shots: a throw through the
      crown gate, a Thunderhead hit with the paddle, and the chase after the Straystar at the end.
- [ ] **Vanish.** Put on the *Fogweave Mantle* in `F5` view.
- [ ] **Five seconds back.** Fly a loop, then use the *Ebbglass*.
- [ ] **All lamps out.** `/wiz tp market` at night, then draw the light in with the *Glimjar* and pour it out again.
- [ ] **Travel by tidewell.** Scatter *Moonsalt* into the well of the Lamp Hall and pick a place on the chart.
- [ ] **A brew.** In the stillroom beside the Lamp Hall. Water, three ingredients, three stirs with the wand.
- [ ] **A flying mount.** `/wiz tp gnarlwood`. Offer a *Galehorn* heather, stand still while it walks around you, then ride.
- [ ] **The night sky.** `/wiz cinematic starry_night`, then `/wiz tp gallery`. The river of stars rises in the
      south-east. Every few seconds a star falls.
- [ ] **The storm.** `/wiz cinematic storm`, then `/wiz tp market`. The lightning sets nothing on fire.
- [ ] Done: `/wiz cinematic end`, `/wiz boss dismiss`, `/wiz tp home`.

## Try once before you film

| Do this | You should see |
|---|---|
| Open the creative menu, last tab | *Wizarding Craft*: wands, brooms, robes and artifacts, brews, blocks, spawn eggs |
| Hold a wand | Mana bar and spell icon at the lower right |
| Cast all 20 spells at a wall | Each has a look and a sound of its own, and no purple-black squares |
| Press `B` with your broom out of sight | It comes flying |
| Start a solo match and wait | Three computer players on your side, four on the other, score at the top |
| Stand on a stair in the lighthouse for 20 s | It swings round and takes you along |
| `/wiz cinematic storm` | Dark within eight seconds, rain, lightning around you |
| Open the advancements with `L` | A page called *Wizarding Craft* |
| Open a crafting table with copper and amethyst in your bag | Our recipes in the recipe book |
| Quit and come back | House, spells, mana, points and buildings are as you left them |

## If it stutters

- Lower the render distance first. The Skerry looks complete from 10 chunks on.
- Set `spellParticleDensity` in `config/wizardingcraft.json` to `medium` and restart the game.
- Wait a few seconds after `/wiz tp` and `/wiz spawn academy`, until the land around you has been drawn.
