# World bible

The single source of truth for names, shapes, colours and numbers. Code, the asset
generator and the language file all follow this document.

## The place

**Skerrywick** is a school of magic built into a lighthouse on a storm-beaten sea stack.
Its Great Lamp burns with a fallen star. Magic here is made of light, weather and tide.
Students keep the lamps lit, and the things that hunt in the dark want them out.

**The look.** Pale limewashed stone, verdigris copper roofs, brass fittings, sea-glass,
rope and driftwood. Warm lamplight against teal and violet skies. Silhouettes are round and
nautical: domes, buoys, bells, sails and spirals.

**The style.** Low poly and simple, in Minecraft's own manner. Icons and signs are 16x16, House
crests 32x32. Models are made of few boxes, set at 22.5 or 45 degrees where something slants.
Every material has six tones of one clean, bright hue, with a dark line of that hue around it and
never pure black. Only bare light (glows and shafts) is smooth. Everything else is pixels.

## The four Houses

Full names are *House Kiln*, *House Briar*, *House Comet* and *House Tide*.

| House | Mascot | Cloth | Shadow | Light | Trim | Perk |
|---|---|---|---|---|---|---|
| **Kiln** | fire salamander | `#FA8A1E` orange | `#A63D06` | `#FFB454` | `#4A4A54` charcoal | +15% spell damage, +2 hearts below 50% health |
| **Briar** | hare | `#66C92F` green | `#2B6E14` | `#9BE45C` | `#F4EDD3` cream | +20% potion duration, shorter *Thresher* cooldown |
| **Comet** | moon moth | `#9259EE` purple | `#4A2196` | `#B88DFC` | `#F9C93B` gold | +30 max mana, +20% mana regeneration |
| **Tide** | sea turtle | `#38A6F5` blue | `#1152A3` | `#7FCFFF` | `#EAF5FC` white | +25% defence, immune to poison and hunger |

**Joining a House.** The *Kindling Lantern* asks five questions. When the last is answered
its flame takes the colour of the House that fits you.

**House points** are shown in the Lamp Hall by four *Tide-Columns*: glass pipes that fill with
glowing water as points come in.

## Materials

| Material | Hex | Used for |
|---|---|---|
| Driftwood | `#C09F70` | Driftwood wand, Sandpiper broom |
| Ashwood | `#DCC587` | Ashwood wand, Stormpetrel broom |
| Blackthorn | `#5C3E27` | Blackthorn wand |
| Whalebone | `#EAE7D6` | Lodestar wand, Peregrine broom |
| Heather straw | `#E2BD4A` | Broom tails |
| Limewash | `#DDD8CB` | Academy walls |
| Salt-worn brick | `#A8ACAB` | Foundations and accents |
| Harbour slate | `#64768C` | Floors and lower roofs |
| Deck timber | `#AC8242` | Floors, tables, piers |
| Verdigris | `#5CB696` | Roofs, gutters, goal masts |
| Brass | `#F5C132` | Fittings, bells, coins |
| Sea-glass | `#4AE3CC` | Windows, floats, wand light |

`tools/assetgen/color.py` holds all six tones of each one.

## Wands

| Id | Name | Silhouette | Bonus | Mana | Cooldown | Velocity |
|---|---|---|---|---|---|---|
| `driftwood_wand` | Driftwood & Storm-Petrel Plume | bleached stepped rod, rope grip, a dangling feather | +20% *Lantern Whale* and *Unhand* power | 1.0x | 1.0x | 1.1x |
| `ashwood_wand` | Ashwood & Moonhare Whisker | straight and pale, silver rings, crescent pommel, moonstone tip | faster wards, *Mirrorward* lasts +2 s | 0.9x | 0.85x | 1.0x |
| `blackthorn_wand` | Blackthorn & Ember Coal | dark and crooked, thorn spurs, a live coal at the end | +25% combat and elemental damage | 1.1x | 1.0x | 1.2x |
| `lodestar_wand` | The Lodestar | whalebone and gold, a fallen star floating between four gold claws | brightest effects, advantage in clashes | 0.75x | 0.7x | 1.35x |

The **Wandwright's Box** opens with a gold swirl and a chime, and holds one wand chosen for you.

## Spells

The wheel has two pages of ten. *Upkeep* is mana per second while the spell is held.

| # | Id | Name | Page | Cast | Mana | Cooldown | Colours |
|---|---|---|---|---|---|---|---|
| 1 | `wicklight` | Wicklight | Craft | tap, toggles | 5 | 0.5 s | `#FFE7A8` `#FFB347` |
| 2 | `unhand` | Unhand | Duel | tap | 15 | 2.0 s | `#FF9D3C` `#FFE1A6` |
| 3 | `bellstrike` | Bellstrike | Duel | tap | 18 | 2.5 s | `#E9B44C` `#FFF3C9` |
| 4 | `driftgrasp` | Driftgrasp | Craft | hold | 8/s upkeep | 0.5 s | `#C7B2FF` `#8F6BFF` |
| 5 | `mirrorward` | Mirrorward | Duel | hold | 12 + 6/s upkeep | 1.5 s | `#8CF0DC` `#E6FFFA` |
| 6 | `safe_harbor` | Safe Harbor | Duel | tap | 45 | 15.0 s | `#57B8FF` `#D7F0FF` |
| 7 | `hearthroar` | Hearthroar | Duel | tap | 16 | 2.0 s | `#FF6F2C` `#FFC857` |
| 8 | `breakwater` | Breakwater | Craft | tap | 14 | 1.5 s | `#2C8DFF` `#BFE6FF` |
| 9 | `latchlift` | Latchlift | Craft | tap | 10 | 1.5 s | `#E3C567` `#FFF6D1` |
| 10 | `stonestill` | Stonestill | Craft | tap | 25 | 6.0 s | `#AEBBC7` `#EDF3F7` |
| 11 | `lantern_whale` | Lantern Whale | Duel | charge | 40 | 10.0 s | `#D9F4FF` `#FFEFC2` |
| 12 | `shoreshatter` | Shoreshatter | Duel | tap | 35 | 6.0 s | `#FFF1D6` `#FF7B3A` |
| 13 | `fogstep` | Fogstep | Craft | charge | 22 | 3.5 s | `#C3CFDA` `#3A4654` |
| 14 | `lodecall` | Lodecall | Craft | tap | 12 | 2.0 s | `#FFC94A` `#FFF0B8` |
| 15 | `squall` | Squall | Craft | tap | 18 | 3.0 s | `#DDF1F4` `#9CC9D1` |
| 16 | `rimebind` | Rimebind | Duel | tap | 24 | 5.0 s | `#9FE3FF` `#F2FCFF` |
| 17 | `mendlight` | Mendlight | Craft | tap | 28 | 8.0 s | `#FFB4C9` `#FFE9C2` |
| 18 | `tomfoolery` | Tomfoolery | Craft | tap | 20 | 7.0 s | `#FF6FB5` `#5EE0C4` |
| 19 | `thresher` | Thresher | Duel | tap | 30 | 5.0 s | `#DCE3EC` `#A3213F` |
| 20 | `eclipse_lance` | Eclipse Lance | Duel | tap, 0.4 s windup | 80 | 18.0 s | `#FFF4D6` `#1B1430` |

What each one does:

1. **Wicklight** hangs a warm flame off the wand tip that lights the area around you. Cast again to pinch it out.
2. **Unhand** cracks like a loosed rope. 4 damage, knockback, and the target's held item is thrown four blocks aside.
3. **Bellstrike** tolls a ring of bronze sound down its path. 7 damage, launch, Slowness IV and Weakness II for 3.5 s.
4. **Driftgrasp** lifts a creature, dropped item or loose block within 16 blocks. Scroll sets the distance from 3 to 14 blocks. Let go mid-swing to fling it.
5. **Mirrorward** raises a pane of faceted sea-glass two blocks ahead that sends arrows, fireballs and spells back along your aim. It holds for up to 6 s.
6. **Safe Harbor** plants a domed lamp-house of light, 7 blocks in radius, for 10 s. Hostile creatures and projectiles stay out, allies inside heal slowly.
7. **Hearthroar** opens an 8-block fan of furnace flame. 3 damage, then burns for 6 s. Lights campfires and furnaces, melts ice.
8. **Breakwater** throws an arcing jet of seawater. Puts out fires, shoves creatures back, fills cauldrons. 10 damage to Endermen, Blazes and whatever else cannot stand water.
9. **Latchlift** turns the tumblers of iron doors, trapdoors, House doors and locked chests inside widening brass rings. Cast it again to shut them.
10. **Stonestill** wraps a target in grey rune bands. No moving, jumping or attacking for 5 s.
11. **Lantern Whale** calls a whale made of lamplight that breaches forward for 18 blocks. Scatters the undead, deals 30 damage to Snuffers, and clears Darkness and Blindness within 12 blocks.
12. **Shoreshatter** lobs a white-hot orb that bursts with an expanding ring and a camera kick. 14 area damage. Block damage follows the config and is off inside the academy.
13. **Fogstep** shows a fog silhouette up to 24 blocks away while held. Release to fold into fog and step out there.
14. **Lodecall** pulls dropped items, the Cinder or your bound broom from up to 48 blocks along a gold arc.
15. **Squall** blasts a 10-block cone of wind that throws creatures and projectiles away.
16. **Rimebind** freezes water for 15 s and holds a struck creature in clear ice for 4 s.
17. **Mendlight** heals 6 health to the ally you aim at, or to you while sneaking, and clears Poison and Wither.
18. **Tomfoolery** looses a wave of confetti. Hostile creatures shrink, hop about and forget who they were chasing for 6 s.
19. **Thresher** sends three crescent cuts at crossing angles. 6 damage each, then Bleeding at 2 damage per second for 4 s.
20. **Eclipse Lance** gathers for 0.4 s, dims the screen, then fires a line of darkness edged in white gold. Kills ordinary creatures outright and deals 80 to bosses. *Forbidden.*

**Spell clash.** When two opposing bolts meet they lock into a crackling tether for 2.5 s. Each
side keeps its own spell's colour, and the white-hot knot between them creeps toward whoever is
losing. Clicking faster, or holding the Lodestar, pushes it. The loser is thrown back when it lands.

**The Old Figurehead.** A carved figure from the bow of a ship, set on a stand to practise on, with a lantern
in its arms that takes the colour of the last spell. Numbers float up from every hit. It can stand still, send
bolts back, or duel. What it casts never hurts.

## Brooms

| Id | Name | Silhouette | Speed | Accel | Turn | Boost |
|---|---|---|---|---|---|---|
| `sandpiper_broom` | Sandpiper | short driftwood shaft, blunt straw tail | 16 b/s | 0.8 | fast | 1.3x |
| `stormpetrel_broom` | Stormpetrel | swept ashwood shaft, forked tail | 23 b/s | 1.1 | sharp | 1.45x |
| `peregrine_broom` | Peregrine | whalebone spine, folded-wing tail, brass footrests | 31 b/s | 1.5 | razor sharp | 1.6x, comet trail |

## Galeball

Two teams of four race on brooms over a 96 x 56 field ringed by four House stands.

- **Masts and gates.** Each end has one copper mast carrying three octagonal gates stacked like
  lighthouse storeys. They get smaller and worth more as they climb: low gate 5 points, middle
  gate 10, crown gate 20.
- **The Cinder.** A glowing coal in a wicker cage. Carry it, pass it, or throw it through a gate.
- **Thunderheads.** Two small living stormclouds that stalk flyers, rumble for a second, then
  strike. Swat them at someone else with a *Storm Paddle*.
- **The Straystar.** A palm-sized fallen star that streaks around the field trailing sparks and
  bolts when chased clumsily. Catching it earns 50 points and starts **Last Light**.
- **Last Light.** The field lamps go out, every gate glows, and goals count double for the
  final 30 seconds. The match ends when the lamps come back.

Positions: two *Runners*, one *Gatekeeper*, one *Stargazer*.

## Places

| Id | Place | What it is |
|---|---|---|
| `skerrywick` | The Skerry | The realm: sea stacks, causeways and the academy. Reached through a *Tidegate* arch lit with a *Ferry Token* |
| causeway | The Causeway | Arched stone approach over the surf, lined with brass braziers |
| lamp_hall | The Lamp Hall | Four long tables under 24 drifting glass floats and a tideglass vault that shows an aurora through moving water |
| clockwork_stair | The Clockwork Stair | Three brass bridge-arms that swing around the lamp shaft every 20 s and join different floors |
| kiln_loft | Kiln Loft | Kiln common room, behind a furnace door |
| briar_glasshouse | Briar Glasshouse | Briar common room, behind a living thorn gate |
| comet_observatory | Comet Observatory | Comet common room, behind an astrolabe lock |
| tide_cellars | Tide Cellars | Tide common room, behind a curtain of falling water |
| duelling_deck | The Duelling Deck | A ship's deck raised on trestles, with an *Old Figurehead* to practise on |
| stillroom | The Stillroom | Cauldrons, drying racks and the brewing master |
| lantern_gallery | The Lantern Gallery | The top of the lighthouse: the Great Lamp and a brass telescope |
| wickmarket | Wickmarket | Harbour street of shops. Trade is in *Glims*, brass-rimmed pearl coins |
| gnarlwood | The Gnarlwood | Wind-bent forest on the far stack |

Keepers: **Maren Oake**, wandwright. **Captain Ysolde Gannet**, brooms and match gear. **Tobiah Fenn**, brewing master.

## Brews

| Name | Ingredients | Effect |
|---|---|---|
| **Kelpmend Tonic** | mushroom, honey bottle, glistering melon | Instant Health II, Absorption II |
| **Fairwind Cordial** | gold ingot, glowstone, blaze powder, rabbit's foot | 3 min of Luck V, Speed II, sure critical hits, 35% chance to slip projectiles |
| **Mummer's Draught** | spider eye, kelp, sugar | 3 min disguise with a hidden nameplate |
| **Calmwater Philtre** | pink petals, sugar, ghast tear | splash, hostile creatures lose interest for 20 s |
| **Lullwater** | poppy, fermented spider eye, phantom membrane | splash, creatures sleep for 10 s |

## Artifacts

- **Fogweave Mantle.** A cloak of woven fog. Hides you, your armour and what you hold.
- **Soundings Chart.** A brass-framed sea chart with an island on it. Every two seconds it sends out a ripple,
  and each living thing within 80 blocks answers with a named echo.
- **Ebbglass.** A tide-glass on a chain. Turn it and the water runs upward, returning your
  position, health and mana to where they were 5 seconds ago. 30 s cooldown.
- **Moonsalt and Tidewells.** Scatter moonsalt into a tidewell and the pool lights up
  silver-blue. Step in and choose any well you have found.
- **Glimjar.** A stoppered jar. Uncork it to draw in nearby lights, and again to pour them out.

## Lesson pages

Every wizard starts with Wicklight, Unhand, Mirrorward, Hearthroar and Lodecall. A *Lesson Page*
teaches one more spell to whoever reads it. Its sigil is stamped on the page.

Maren Oake sells them, and they turn up in the chests of the Skerry. Out in the wider world they lie in
shipwrecks, underwater ruins, buried treasure, dungeons, cartographers' houses, stronghold libraries and
woodland mansions. Only ancient cities still keep the page for Eclipse Lance.

## Creatures

| Name | Silhouette | Behaviour |
|---|---|---|
| **Snuffer** | a tilted pewter candle-snuffer bell, hollow inside, over long smoke ribbons | puts out torches and lanterns it passes, chills, darkens and drains anyone within 8 blocks, ignores arrows |
| **Wrecker** | oilskin longcoat, barnacled brim, a false lantern where the face should be | duelist: fogsteps, raises Mirrorward, casts Bellstrike and Eclipse Lance |
| **Post Puffin** | round, satchel strap, oversized striped bill | tameable, rides on your shoulder, delivers an item or letter |
| **Galehorn** | cliff ram with swept horns and gull wings | offer heather and stand still for 3 s while it circles you, then ride and glide |
| **Netcaster** | eight-legged spider crab with lure lights on its shell | spits a knotted net that snares |
| **Saltwyrm** | long serpent of brine and salt crystal | boss: its stare crusts you in salt, its lunge poisons, drops a *Saltwyrm Fang* |

## Commands

Everything sits under `/wiz`, for operators only.

| Command | Choices |
|---|---|
| `kit` | `showcase`, `seeker`, for yourself or for the players you name |
| `spawn` | `academy`, `market`, `field` |
| `tp` | `academy`, `hall`, `gallery`, `market`, `field`, `gnarlwood`, `home` |
| `galeball` | `start solo`, `start multiplayer`, `stop` |
| `kindle` | for yourself or for the players you name |
| `house` | `set <house>`, `points <house> add` or `set <number>` |
| `boss` | `spawn wrecker`, `snuffers` or `saltwyrm`, `dismiss` |
| `cinematic` | `golden_hour`, `starry_night`, `storm`, `end` |

## What magic is made of

*Star Splinters* are in everything that does magic, copper stands for brass, and *Fogthread* and heather straw hold
together what flies or hides. Glims, Lesson Pages, heather and the Saltwyrm Fang cannot be made. They are earned, found
or picked.

## Sky

The evenings of the Skerry are golden, and at midnight a river of stars stands over it from the south-east to the
north-west, made of squares as large as those of the moon. Stars fall now and then.
