# Project tree

The number says in which phase a file was made. Names follow [WORLD_BIBLE.md](WORLD_BIBLE.md).

Code that touches rendering, input or screens lives in `src/client`. Everything else lives in
`src/main` and runs on dedicated servers too.

```text
iro/
├── build.gradle                                P1  Loom, split client/common sources, unit tests
├── settings.gradle                             P1
├── gradle.properties                           P1  every version number
├── gradlew, gradlew.bat, gradle/wrapper/       P1
├── README.md                                   P1
├── docs/
│   ├── WORLD_BIBLE.md                          P1  names, palette, spell table, match rules
│   ├── PROJECT_TREE.md                         P1  this file
│   ├── PHASES.md                               P1  what each phase has to deliver
│   └── SHOWCASE_CHECKLIST.md                   P8  shot list and in-game test checklist
├── tools/
│   ├── generate_assets.py                      P1  writes every texture, model, blockstate, loot table and text
│   ├── requirements.txt                        P1  numpy and Pillow
│   └── assetgen/
│       ├── output.py, noise.py                 P1  saves files in parallel, seamless noise
│       ├── color.py                            P2  the palette: six tones per material
│       ├── sprites.py, icons.py, sigils.py     P2  pixel art: item icons, spell sigils, crests
│       ├── surfaces.py                         P2  16x16 building textures, the tideglass picture
│       ├── model.py, material.py               P2  boxes to models, with baked and shaded textures
│       ├── wands.py, gear.py, displays.py      P2  wands, brooms, artifacts and how they are held
│       ├── props.py, fixtures.py, blocks.py    P2  furniture, banners and gates, all blockstates
│       ├── creatures.py                        P4  whatever moves by itself: figurehead, whale, P5 stormclouds
│       │                                           and spectators
│       ├── skins.py                            P5  the skins of the computer players, P6 robes
│       ├── academy.py, keepers.py              P6  House doors, stair, Great Lamp, the people of the Skerry
│       ├── beasts.py                           P7  Snuffer, Wrecker, Post Puffin, Galehorn, Netcaster, Saltwyrm
│       ├── world.py                            P6  the realm: dimension, biomes, what lies in its chests
│       ├── menus.py                            P2  parchment, spell wheel, HUD, chart, mod icon
│       ├── fx.py                               P1  the effect textures
│       ├── data.py                             P2  drops, tags, P3 how magic hurts
│       ├── recipes.py, advancements.py         P8  what can be made, and the page of advancements
│       └── lang.py                             P1  every text in the game
│
├── src/main/resources/
│   ├── fabric.mod.json                         P1
│   ├── wizardingcraft.mixins.json              P1  common mixins
│   ├── assets/wizardingcraft/
│   │   ├── lang/en_us.json                     P1  generated
│   │   ├── textures/fx/                        P1  generated effect art
│   │   ├── icon.png                            P2  generated
│   │   ├── blockstates/  models/  textures/    P2  generated
│   │   └── geometry/                           P2  generated, shapes for things that move
│   ├── data/minecraft/tags/                    P2  generated
│   └── data/wizardingcraft/
│       ├── loot_table/blocks/                  P2  generated
│       ├── damage_type/  tags/                 P3  generated
│       ├── dimension/  dimension_type/         P6  the Skerry realm
│       ├── worldgen/biome/                     P6
│       ├── loot_table/chests/                  P6
│       └── recipe/  advancement/               P8  generated
│
├── src/main/java/com/wizardingcraft/
│   ├── WizardingCraft.java                     P1  common entrypoint
│   ├── config/
│   │   ├── WizardingConfig.java                P1
│   │   ├── ConfigManager.java                  P1  loads, repairs and saves the JSON file
│   │   └── ParticleDensity.java                P1
│   ├── data/
│   │   ├── WizardData.java                     P1  per-player record and its save format
│   │   ├── WizardAttachments.java              P1  attachment type
│   │   └── WizardDataManager.java              P1  changes, join/respawn handling, syncing
│   ├── network/
│   │   ├── WizardingNetworking.java            P1  registers all packets and server receivers
│   │   ├── WizardPacketCodecs.java             P1
│   │   └── payload/
│   │       ├── CastSpellPayload.java           P1  client → server
│   │       ├── SelectSpellPayload.java         P1  client → server
│   │       ├── ReleaseSpellPayload.java, ScrollSpellPayload.java, FavoriteSpellPayload.java   P3
│   │       ├── BroomControlPayload.java        P1  client → server
│   │       ├── CallBroomPayload.java, ReachPayload.java   P5  client → server
│   │       ├── SortingChoicePayload.java       P1  client → server
│   │       ├── TidewellTravelPayload.java      P1  client → server
│   │       ├── SyncWizardDataPayload.java      P1  server → client
│   │       ├── SpellVfxPayload.java            P1  server → client
│   │       ├── FloatingTextPayload.java        P4  server → client
│   │       ├── CrowdPayload.java               P5  server → client
│   │       ├── MatchHudPayload.java            P1  server → client
│   │       └── SkyMoodPayload.java             P8  server → client
│   ├── house/
│   │   ├── House.java                          P1  the four Houses and their colours
│   │   ├── HousePointsState.java               P1  saved world-wide points
│   │   ├── HousePerks.java, HouseStandings.java                                           P6  gifts, who is ahead
│   │   └── HouseClothes.java                   P6  robes and jerseys
│   ├── sorting/
│   │   ├── SortingQuiz.java                    P1  scoring
│   │   ├── SortingService.java                 P1  ceremony rules
│   │   └── KindlingCeremony.java               P6  drumroll, fireworks, robes
│   ├── spell/
│   │   ├── SpellCatalog.java                   P1  all 20 definitions
│   │   ├── SpellDefinition.java, SpellPage.java, CastMode.java, SpellCooldown.java        P1
│   │   ├── SpellFocus.java                     P1  what makes an item a wand
│   │   ├── SpellCastService.java               P1  server checks for every cast
│   │   ├── SpellCastCallback.java, SpellCastContext.java, SpellCastResult.java, CastRefusal.java  P1
│   │   ├── SpellVfx.java, VfxType.java         P1  sends visuals to nearby players
│   │   ├── VfxPoint.java, RuneCircle.java      P1  effects can be pinned to a wand or a creature
│   │   ├── SpellEffect.java, SpellEffects.java, BoltImpact.java                           P3  what a spell does
│   │   ├── BoltFlight.java, SpellTarget.java   P4  how a bolt flies, whoever wants to know what struck them
│   │   ├── HeldSpell.java, HeldSpells.java     P3  spells that last while the key is down
│   │   ├── SpellTargeting.java, SpellAims.java, SpellTimers.java, SoundMix.java           P3
│   │   ├── effect/                             P3  spells 1-10, one class each
│   │   │                                       P4  spells 11-20, one class each
│   │   └── clash/SpellClash.java, SpellClashes.java, SpellDuelist.java                    P4  bolts that lock
│   ├── mana/ManaEngine.java, ManaFlow.java     P3  spending, resting and coming back
│   ├── registry/
│   │   ├── ModBlocks.java                      P2  every block and its item
│   │   ├── ModBlockEntities.java, ModEntities.java                                        P2
│   │   ├── ModItems.java, ModComponents.java, ModAttributes.java, ModStatusEffects.java   P3
│   │   ├── ModDamageTypes.java, ModTags.java, ModLoot.java                                P3
│   │   └── ModCriteria.java                    P8
│   ├── advancement/Deed.java, DeedCriterion.java                                          P8  what the game itself does not notice
│   ├── showcase/
│   │   ├── Kit.java                            P8  /wiz kit
│   │   ├── Encounter.java, Stage.java          P8  /wiz boss, and where it happens
│   │   └── CinematicMood.java, CinematicSky.java                                          P8  /wiz cinematic
│   ├── loot/RandomLessonLootFunction.java      P3  writes a random spell on a found page
│   ├── item/
│   │   ├── WandItem.java, WandKind.java, WandBond.java, WandwrightBoxItem.java            P3
│   │   ├── LessonPageItem.java                 P3
│   │   ├── BroomItem.java, CinderItem.java, BallItem.java, StormPaddleItem.java           P5
│   │   ├── FerryTokenItem.java                 P6
│   │   ├── BrewItem.java, ThrownBrewItem.java  P7
│   │   └── artifact/                           P7  Fogweave Mantle, Soundings Chart, Ebbglass,
│   │                                               Moonsalt, Glimjar
│   ├── effect/                                 P3  RestraintEffect holds Stonestill and P4 Rimebound,
│   │                                               P4  Bleeding, Tomfoolery, P7 the brews, net and salt
│   ├── entity/
│   │   ├── spell/                              P3  bolts, Safe Harbor
│   │   │                                       P4  Lantern Whale
│   │   ├── SeatEntity.java                     P2  holds whoever sits on a bench or chair
│   │   ├── OldFigureheadEntity.java            P4  training dummy
│   │   ├── galeball/                           P5  Cinder, Thunderhead, Straystar and its path, computer players
│   │   ├── keeper/                             P6  Maren Oake, Captain Ysolde Gannet, Tobiah Fenn
│   │   ├── ThrownBrewEntity.java               P7
│   │   └── creature/                           P7  Snuffer, Wrecker, Post Puffin, Galehorn,
│   │                                               Netcaster and its net, Saltwyrm and its body
│   ├── broom/
│   │   ├── BroomInput.java, BroomPilotable.java                                           P1
│   │   ├── BroomEntity.java, BroomKind.java, BroomFlight.java                             P5  how brooms fly
│   │   └── BroomCalling.java, BroomErrand.java, BroomLedger.java                          P5  how they come when called
│   ├── galeball/
│   │   ├── MatchPhase.java, MatchAnnouncement.java                                        P1
│   │   ├── GateKind.java                       P2  the three gates, their size and worth
│   │   ├── GaleballMatch.java, Matches.java, Team.java, Position.java                     P5  the rules
│   │   ├── GaleballField.java, GaleballFields.java, Gate.java                             P5  where it is played
│   │   ├── CinderFlight.java, Carrying.java, Reaching.java                                P5  throwing, holding, grabbing
│   │   ├── Crowd.java                          P5  cheers, horn and fireworks
│   │   └── ai/                                 P5  Runner, Gatekeeper and Stargazer pilots
│   ├── travel/
│   │   ├── Tidewell.java, TidewellNetwork.java, TidewellTravelService.java                P1
│   │   ├── TidegateTravel.java                 P6  opening a gate, crossing over and coming home
│   │   └── SkerryWell.java, Tidewells.java     P7  the wells of the Skerry, naming and finding wells
│   ├── post/                                   P7  letters by puffin: addresses, flights, the office
│   ├── light/                                  P7  lamps that can be put out, and lit again
│   ├── clockwork/                              P6  how the Clockwork Stair turns and carries people
│   ├── block/
│   │   ├── PropBlock.java, FacingPropBlock.java, Support.java, Shapes.java                P2
│   │   ├── RunBlock.java, RunPart.java         P2  tables and benches that join into one
│   │   ├── BenchBlock.java, ArmchairBlock.java, Sittable.java                             P2
│   │   ├── GlassFloatBlock.java, BrazierBlock.java, BrassLampBlock.java, TideglassBlock.java  P2
│   │   ├── HouseBannerBlock.java, ShipBellBlock.java, HarborCrateBlock.java               P2
│   │   ├── HeatherBlock.java, FeastPlatterBlock.java, GaleballMastBlock.java, GateBlock.java  P2
│   │   ├── WicklightBlock.java, Latched.java   P3  the light a flame gives, doors that Latchlift opens
│   │   ├── RimeIceBlock.java                   P4  ice that cracks and melts by itself
│   │   ├── entity/                             P2  what floats, banners and gates need to be drawn
│   │   ├── HouseDoorBlock.java, TideColumnBlock.java, ClockworkStairBlock.java            P6
│   │   ├── KindlingLanternBlock.java, CormorantLecternBlock.java, BrassTelescopeBlock.java    P6
│   │   ├── GreatLampBlock.java, TidegateStoneBlock.java, TidegateVeilBlock.java           P6
│   │   └── MagicalCauldronBlock.java, TidewellBlock.java, DousedLightBlock.java, GlimlightBlock.java    P7
│   ├── brewing/                                P7  ingredients and the five brews
│   ├── world/
│   │   ├── build/                              P5  batched builder, shared by every structure, P6 the mason's
│   │   │                                           toolbox: roofs, domes, turrets, trees, furniture
│   │   ├── academy/                            P6  one plan per building
│   │   ├── market/                             P6  the harbour street, its shops and what they show
│   │   ├── realm/                              P6  terrain and generator of the Skerry, bridges, the Gnarlwood
│   │   ├── FieldPlan.java                      P5  the Galeball field with its stands
│   │   ├── Site.java                           P6  /wiz spawn academy|market
│   │   └── SkerryRealm.java                    P4  where the academy's ground is, P6 the realm itself
│   ├── command/                                P5  /wiz spawn, /wiz galeball, P6 /wiz tp, kindle and house,
│   │                                           P8 kit, boss and cinematic
│   └── mixin/                                  P3  held creatures, locks and furnaces, P5 paddle swings,
│                                                   P6 House gifts, P7 invisibility
│
├── src/client/resources/
│   └── wizardingcraft.client.mixins.json       P1
├── src/client/java/com/wizardingcraft/client/
│   ├── WizardingCraftClient.java               P1  client entrypoint
│   ├── network/ClientPayloadReceivers.java     P1
│   ├── state/
│   │   ├── ClientWizardState.java              P1  smoothed mana, cooldowns, known spells
│   │   ├── ClientMatchState.java               P1  match clock, banners, Straystar pulse
│   │   ├── BallWatch.java                      P5  where the balls are and who has the Cinder
│   │   └── BroomCamera.java                    P5  leaning into turns, wider view at speed
│   ├── vfx/
│   │   ├── SpellVfxDirector.java, WandTip.java                                            P1
│   │   ├── CameraShake.java, ScreenFlash.java, TransientLights.java                       P1
│   │   ├── ScreenGloom.java, FloatingTexts.java                                           P4
│   │   ├── AimGuide.java, LastLightSky.java    P5  the way of a throw, the sky of the last half minute
│   │   ├── sky/                                P8  golden evenings, the river of stars, a sun that glides
│   │   ├── engine/                             P1  the effects renderer
│   │   │   ├── FxStage.java, Fx.java               runs and draws everything
│   │   │   ├── FxCanvas.java                       sprites, ribbons, discs, ground decals, curtains
│   │   │   ├── FxTexture.java, Blend.java, Shape.java, Taper.java, Basis.java, Ease.java
│   │   │   ├── FxParticle.java, Debris.java        sparks, smoke, fire and flying blocks
│   │   │   └── GroundPatch.java                    lets pictures hug uneven ground
│   │   └── effect/                             P1  burst, explosion, shockwave, rune circle, helix, clash and
│   │                                               flame fan. P3 the looks of spells 1-10, P4 of
│   │                                               spells 11-20. P5-P7 one class per new look
│   │       └── bolt/                           P4  how each kind of bolt looks in flight
│   ├── mixin/
│   │   ├── CameraMixin.java, GameRendererMixin.java                                       P1
│   │   ├── MouseMixin.java, MinecraftClientMixin.java                                     P3  wheel, scrolling and casting
│   │   └── BipedEntityModelMixin.java, HeldItemRendererMixin.java, LivingEntityRendererMixin.java   P3
│   ├── input/WizardKeybinds.java, WandInput.java, SpellWheel.java                         P3
│   ├── input/BroomControls.java, BallReach.java                                           P5
│   ├── sound/WindSound.java                    P5  wind that rises with your speed
│   ├── hud/SpellWheelHud.java, ActiveSpellHud.java, SpellIcons.java                       P3
│   ├── hud/ClashHud.java                       P4  who is winning a clash
│   ├── hud/MatchHud.java, BallHud.java         P5  scoreboard, banners, pointers, power of a throw
│   ├── screen/KindlingScreen.java              P6
│   ├── state/TelescopeView.java, clockwork/StairNoise.java                                P6
│   ├── hud/MantleHud.java, SoundingsHud.java   P7
│   ├── screen/ParchmentListScreen.java, TravelChartScreen.java, PostScreen.java           P7
│   └── render/
│       ├── WizardRenderers.java                P2  layers and renderers of all blocks and entities
│       ├── model/                              P2  block and item models with glowing and glass parts
│       ├── mesh/                               P2  our own shapes, made of parts that can be posed
│       ├── block/                              P2  floats that bob, banners that wave, goal gates
│       ├── entity/                             P3  raised wand arms, creatures held still, P4 the
│       │                                           Lantern Whale and the Old Figurehead, P5 brooms,
│       │                                           balls, computer players and their cloaks
│       ├── CrowdRenderer.java, ScreenSpace.java                                           P5
│       └── entity/creature/                    P7  how each creature moves, walks, swims and flies
│
├── src/test/java/com/wizardingcraft/           P1  config, save format, packets, quiz, spell table
└── src/gametest/java/com/wizardingcraft/       P1  the same systems and the blocks in a real world, and
                                                    a check that nothing lacks a picture, model, name or drop
```
