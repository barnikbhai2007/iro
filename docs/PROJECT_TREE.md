# Project tree

Everything marked **P1** exists. Later phases are the plan, and may split or merge files as they
are built. Names follow [WORLD_BIBLE.md](WORLD_BIBLE.md).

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
│   ├── generate_assets.py                      P1  writes every texture, model, blockstate and en_us.json
│   ├── requirements.txt                        P1  numpy and Pillow
│   └── assetgen/
│       ├── output.py, noise.py                 P1  saves files, seamless noise
│       ├── fx.py                               P1  paints the effect textures
│       ├── lang.py                             P1  every text in the game
│       └── models, icons, sigils, crests, menus                                           P2
│
├── src/main/resources/
│   ├── fabric.mod.json                         P1
│   ├── wizardingcraft.mixins.json              P1  common mixins, first ones arrive in P3
│   ├── assets/wizardingcraft/
│   │   ├── lang/en_us.json                     P1  generated
│   │   ├── textures/fx/                        P1  generated, high-resolution effect art
│   │   ├── icon.png                            P2
│   │   ├── blockstates/  models/  textures/    P2  generated
│   │   └── sounds.json                         P2  generated
│   └── data/wizardingcraft/
│       ├── tags/                               P3
│       ├── dimension/  dimension_type/         P6  the Skerry realm
│       ├── worldgen/biome/                     P6
│       ├── loot_table/                         P6
│       └── recipe/  advancement/               P8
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
│   │       ├── BroomControlPayload.java        P1  client → server
│   │       ├── SortingChoicePayload.java       P1  client → server
│   │       ├── TidewellTravelPayload.java      P1  client → server
│   │       ├── SyncWizardDataPayload.java      P1  server → client
│   │       ├── SpellVfxPayload.java            P1  server → client
│   │       └── MatchHudPayload.java            P1  server → client
│   ├── order/
│   │   ├── MagicOrder.java                     P1  the four Orders and their colours
│   │   ├── OrderPointsState.java               P1  saved world-wide points
│   │   └── OrderPerks.java                     P6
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
│   │   ├── ManaEngine.java, SpellTargeting.java                                           P3
│   │   ├── effect/                             P3  spells 1-10, one class each
│   │   │                                       P4  spells 11-20, one class each
│   │   └── clash/SpellClash.java, SpellClashManager.java                                  P4
│   ├── registry/                               P3  items, entities, components
│   │                                           P4  status effects, P6 blocks, P8 creative tab
│   ├── item/
│   │   ├── WandItem.java, WandKind.java, WandwrightBoxItem.java                           P3
│   │   ├── BroomItem.java, CinderItem.java, StormPaddleItem.java                          P5
│   │   ├── OrderRobesItem.java, KindlingLanternItem.java, FerryTokenItem.java             P6
│   │   └── artifact/                           P7  Fogweave Mantle, Soundings Chart, Ebbglass,
│   │                                               Moonsalt, Glimjar
│   ├── effect/                                 P4  Bleeding, Stonestill, Rimebound, Tomfoolery
│   ├── entity/
│   │   ├── spell/                              P3  bolts, Mirrorward, Safe Harbor, Wicklight
│   │   │                                       P4  Lantern Whale, crescents, Eclipse Lance
│   │   ├── OldFigureheadEntity.java            P4  training dummy
│   │   ├── galeball/                           P5  Cinder, Thunderhead, Straystar, bot flyers
│   │   ├── npc/                                P6  Maren Oake, Captain Ysolde Gannet, brewing master
│   │   └── creature/                           P7  Snuffer, Wrecker, Post Puffin, Galehorn,
│   │                                               Netcaster, Saltwyrm
│   ├── broom/
│   │   ├── BroomInput.java, BroomPilotable.java                                           P1
│   │   └── BroomEntity.java, BroomKind.java, BroomCalling.java                            P5
│   ├── galeball/
│   │   ├── MatchPhase.java, MatchAnnouncement.java                                        P1
│   │   ├── GaleballMatch.java, MatchManager.java, GaleballField.java, Gate.java           P5
│   │   └── ai/                                 P5  Runner, Gatekeeper and Stargazer pilots
│   ├── travel/
│   │   ├── Tidewell.java, TidewellNetwork.java, TidewellTravelService.java                P1
│   │   └── TidegatePortal.java                 P6
│   ├── block/                                  P6  glass floats, tideglass, braziers, banners,
│   │   │                                           Order doors, Tide-Columns, lectern, telescope
│   │   └── brewing/                            P7  Magical Cauldron, tidewell basin
│   ├── brewing/                                P7  cauldron recipes and the five brews
│   ├── world/
│   │   ├── build/                              P6  batched builder, shared by every structure
│   │   ├── academy/                            P6  one plan per room, plus the Clockwork Stair
│   │   ├── FieldPlan.java, WickmarketPlan.java, GnarlwoodPlan.java                        P6
│   │   └── SkerryRealm.java                    P6
│   ├── command/                                P8  /wiz and its branches
│   └── mixin/                                  P3  stun and hold checks, P7 invisibility
│
├── src/client/resources/
│   └── wizardingcraft.client.mixins.json       P1
├── src/client/java/com/wizardingcraft/client/
│   ├── WizardingCraftClient.java               P1  client entrypoint
│   ├── network/ClientPayloadReceivers.java     P1
│   ├── state/
│   │   ├── ClientWizardState.java              P1  smoothed mana, cooldowns, known spells
│   │   └── ClientMatchState.java               P1  match clock, banners, Straystar pulse
│   ├── vfx/
│   │   ├── SpellVfxDirector.java, WandTip.java                                            P1
│   │   ├── CameraShake.java, ScreenFlash.java, TransientLights.java                       P1
│   │   ├── engine/                             P1  the effects renderer
│   │   │   ├── FxStage.java, Fx.java               runs and draws everything
│   │   │   ├── FxCanvas.java                       sprites, ribbons, discs, ground decals, curtains
│   │   │   ├── FxTexture.java, Blend.java, Shape.java, Taper.java, Basis.java, Ease.java
│   │   │   ├── FxParticle.java, Debris.java        sparks, smoke, fire and flying blocks
│   │   │   └── GroundPatch.java                    lets pictures hug uneven ground
│   │   └── effect/                             P1  bolt, burst, explosion, shockwave, rune circle, helix,
│   │                                               clash and flame fan. P3-P7 add one class per new look
│   ├── mixin/
│   │   ├── CameraMixin.java, GameRendererMixin.java                                       P1
│   │   └── MouseMixin.java                     P3  scroll wheel for Driftgrasp and quick-cycle
│   ├── input/WizardKeybinds.java               P3  R wheel, V cycle, B call broom
│   ├── hud/SpellWheelHud.java, ActiveSpellHud.java                                        P3
│   ├── hud/MatchHud.java, ThrowArcPreview.java                                            P5
│   ├── screen/KindlingScreen.java              P6
│   ├── screen/TravelChartScreen.java, SoundingsChartOverlay.java                          P7
│   └── render/                                 P3-P7  entity models and renderers, per phase
│
├── src/test/java/com/wizardingcraft/           P1  config, save format, packets, quiz, spell table
└── src/gametest/java/com/wizardingcraft/       P1  the same systems on a real server, in a real world
```
