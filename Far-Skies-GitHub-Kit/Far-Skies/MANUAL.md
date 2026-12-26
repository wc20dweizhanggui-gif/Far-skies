# Cubism • Far Skies 1.4.0

An independent Fabric fork of Coolpick's Cubism 0.5.1 for Minecraft Java 26.4 and 26.4.1. The source archive contains the changes, generated resources, asset generators, tests and overlay builder. The game, the original input JAR, Fabric and optional mods are separate.

## Start a voyage

1. Use Java 25 and a Fabric profile for 26.4 or 26.4.1. Tests used Fabric Loader 0.20.1 and Fabric API 0.169.4. Match the API download to the game version.
2. Back up your worlds. Keep only one Cubism JAR in mods, the new Far Skies release. It uses the same mod ID as the original and previous release. The Fabric metadata version is 0.5.1+farskies.5.
3. In Create New World, open the World tab and select **Far Skies • Infinite Galaxy**. An experimental world warning is expected. Start a new save to use this mode. The preset has no planet editor. Keep the mod installed for these saves.
4. In Creative, search Tools for **Kestrel Flight Core**. With commands enabled use `/give @s farskies:kestrel`. In Survival, place an amethyst shard at top center, iron ingots either side of a compass in the middle row, and redstone dust either side of a fire charge in the bottom row.
5. In Survival, pack **4 coal blocks, 2 lapis lazuli blocks and 2 copper blocks** for a first discovery at the default multiplier. Raw copper blocks work too. Surveys are optional. Right-click with the core in a clear 3 × 3 space. Steer with the mouse and WASD. Jump lifts, Sprint boosts and aiming down with Forward descends. Use Sneak to dismount near the ground. The craft folds away and the core is reusable. Slow falling on exit lasts a short time.
6. In Survival, rise to Y 160 before jumping. Keep the core selected. Press **V** aboard or use the core again. Choose **+ Scan next** then **Explore**. A new signal has an automatic approach. The planet appears against the stars, fills the view, and gives way to the atmosphere. The game resumes above the surface once the landing area loads. Press **V** to skip. Loading a new world may take longer than the sequence.
7. Hearth and the visited worlds stay on the chart. Page through the log to select a numbered destination. Choose a face or the last recorded site on return. The surface position is saved when leaving sufficiently far from the edges. The ship may use a fallback approach when needed.
8. To survey, dismount and sneak while using the core on a solid surface or in water. On foot, use **V → Pilot handbook → Field notes** to view the current planet. You can skip all surveys by default.
9. Press **V** on foot or select **Flight settings** on the chart. Toggle the sequence, score, chase camera, instruments, fast atmosphere and orbital soft focus. Flight view limits the effective client render distance only aboard the ship. Try 4 chunks for a slower machine. Rebind V in Minecraft Controls. Preferences are in `config/farskies.properties`.

## Moon prospecting

A bare moon has no ordinary biome regions. Its slate wastes, basalt caldera, chalk escarpment or rust ridges follow the world's seed. Each face has its own craters, rock bands and sparse ore lenses. There are no generated oceans, structures or ordinary vegetation. Minecraft needs a biome key, so the debug screen reports `minecraft:the_void`.

- Scan a face to get a bearing to copper, coal, iron, lapis, redstone or gold. Follow the signed X and Z offsets relative to the scan location, then count down from the original surface. Open Field notes again to refresh the offset. No automatic digging or ore creation takes place.
- Each 64- or 80-block face has four small deposits. A 96- or 112-block face has nine. Deposit centers lie 0–3 blocks below the surface. A loaded deposit is skipped when its center has been mined. Unloaded deposits are predictions. Prospection never orders new chunks.
- Log three distinct faces on a moon or three biomes elsewhere. Survival gives 5 XP for the first entry and 35 XP plus one lapis block for the third. The second advances the log. Repeated scans give no extra reward. In a six-world system, completing all six surveys gives another 100 XP. A limited selection of biomes may leave some journals unfinished.
- To try a 64-block moon, use seed `731096432` in a fresh 1.4 Infinite Galaxy. The first signal is Vesainis.

## Expedition rules

These rules apply on the server in Far Skies worlds. Creative bypasses the restrictions. Existing saves that have no values set will use the defaults. Use V on foot or Flight settings aboard and open Pilot handbook. It shows the current costs, altitude and next survey. The fuel multiplier applies to all three materials. Each pilot should install the same release as the server.

| Action | Coal blocks | Lapis blocks | Copper blocks |
|---|---:|---:|---:|
| Launch on Hearth | 1 | 0 | 0 |
| Launch on another planet | 0 | 0 | 0 |
| Cruise, hover or boost | 0 | 0 | 0 |
| Change faces on this world | 1 | 1 | 0 |
| Visit a charted planet or another six-world destination | 2 | 1 | 1 |
| Discover a new Infinite Galaxy signal | 3 | 2 | 2 |
| Return from another planet to Hearth using Last site | 0 | 0 | 0 |

### Packing the Kestrel

Use the hotbar or main inventory. Offhand items, containers and equipment are excluded. The three chart icons show how many whole blocks you carry and how many the selected route requires. Orange marks a shortage. The counts already include complete groups of ore. The button tells you what to do next.

- **Coal** powers the engine. Craft nine coal into a coal block. Loose coal, coal ore and charcoal do not count.
- **Lapis** powers navigation. Use a block of lapis lazuli or three lapis ore blocks per unit.
- **Copper** is consumed on interplanetary trips. One ordinary unweathered, unwaxed copper block, one block of raw copper or three copper ore blocks supply one unit. Cut, weathered and waxed variants are excluded.
- Regular and deepslate ore of the same mineral can share a group of three. Storage blocks are used before ores. The ship never spends an incomplete group. You can leave Silk Touch ores at home if you prefer to save them. Loose minerals and ingots must be crafted into blocks first.

A first expedition can use 36 coal, 18 lapis lazuli and 18 raw copper crafted into blocks. For a return visit to an already charted world from the ground on Hearth, pack 3 coal blocks, 1 lapis block and 1 copper block. Off-world, return to Hearth for free using Last site.

Launch on ground or at the water surface. Damage locks takeoff and the jump drive for ten seconds. Surveys are optional unless the owner enables the survey rule. With the rule enabled, each pilot scans Hearth once before discovering the first signal and records one biome or one rocky face at the latest discovery before unlocking the next one. Returning home keeps your progress.

A launch consumes coal blocks after boarding succeeds. A jump checks eligibility before loading a destination and again at completion. Keep the core in hand and leave enough supplies until you arrive. A failed or interrupted jump, including after taking damage, costs no jump supplies. Selecting the same planet and arriving within two blocks of your current position cancels the local jump without charge. Skipping the cutscene does not skip the server checks. 

### World controls

Set these values in Minecraft Game Rules when creating the world or use the commands below with the appropriate permission. The local settings page cannot bypass them.

| Default command | Allowed values and effect |
|---|---|
| `/gamerule farskies:expedition true` | Set false for the previous unrestricted flight rules |
| `/gamerule farskies:fuel_multiplier 1` | 0–4. Multiplies every material. Zero turns off all material costs |
| `/gamerule farskies:jump_height 96` | 0–240 blocks above the base surface. Default Y 160. Zero removes the altitude check |
| `/gamerule farskies:damage_lock 10` | 0–60 seconds after taking damage |
| `/gamerule farskies:survey_gate false` | Set true to require one personal scan before the next new discovery |

**Upgrading a 1.3 galaxy** — Keep a complete backup. When opening a previous voyage log, this version preserves charted addresses and any next signal whose dimension folder already exists. It switches the former default survey requirement off once. If you preferred mandatory scans, re-enable the rule after the first load. New rolls start beyond the preserved addresses.

For longer expeditions try multiplier 2, jump height 144 and damage lock 20. The basic return stays free.

## Shader and performance setup

Fabric API is required. All other mods listed here are optional and separate. Iris needs Sodium. Use versions suited to the exact Minecraft release. For the tested combinations see TESTS.md. V → Pilot handbook → Renderer lists installed versions. It detects mods and does not install or change them.

- **Space sky** controls the Iris sky in orbit. Auto uses the pack sky with Cubism-aware packs and fades to stars when the pack lacks the cube sky integration. Pack keeps the shader pack sky even in orbit. Stars forces the orbital backdrop. It affects the clear sky behind the planet and leaves closer geometry, the ship and HUD alone.
- **Isolated depth** is off by default. The normal path draws after Iris finishes with a read-only depth test. It skips a full-frame depth copy and avoids direct access to the pack's private sky targets. Turn isolation on to use a private depth copy if a pack hides the planet. The mod tries isolation on a direct-pass exception.
- **Shader edits** allows the inherited Cubism modifications to supported packs. Turn it off and restart if a pack fails to compile. For recovery with the game closed, set `packEdits=false` in `config/farskies.properties` and use `spaceSky=auto`. Original shader pack files remain unchanged.
- Flight view caps only the effective client view while mounted. Try four chunks and Fast atmosphere on a slower machine. Orbital soft focus adds one color copy while high above the surface. Disable only this effect to remove that cost.

## World generation

Infinite Galaxy generates one planet per new signal. World seed and address determine its terrain noise, face width, shape, climate, name and environment. Reopening the chart cannot reroll a planet. Most are small, with rarer larger worlds up to 4,096 blocks per edge. Automatic Hearth starts at 256 or more. There is no fixed roster. Practical limits include disk space and 64-bit addresses.

One randomly placed rocky moon appears in each group of four newly rolled signals. In a fresh galaxy, each twelve-signal sector contains three moons and one of each of the nine other environments in seed-dependent order. Living worlds retain their native biome source. The other eight families include crimson thickets, cinder vents, warped groves, chorus mesas, soulstone dunes, prism outcrops, frost needles and luminous reefs. Regional noise in cube coordinates blends these into local terrain. They can share a planet with ordinary land, coasts and caves. They use actual vanilla biome keys from the Overworld, Nether and End, plus surface layers and growths. A biome patch does not switch the whole planet's dimension rules to the Nether or End.

**Genesis** rolls six customizable worlds. The generator shuffles twelve climate starting points, applies variations and selects latitude behavior and rounding. Choose **Customize** to open Planet Workshop. Drag the biome preview, switch slots with the arrows and edit the settings. Roll scale changes future rolls. Roll planet keeps the terrain seed. Roll entire system changes the seed and all six profiles. Apply system keeps your edits. Use the save for exact reproduction of hand edits. The editor preview is approximate, especially for exotic regions. Open on edited planets keeps the base biome source. Regional adds face filters and allows exotic provinces on satellites.

For a bare moon in the workshop, select a slot other than Hearth. Cycle **Biomes** to **Terrain / Barren**, or lower the width below 128. Choose rock type, relief, edge and crater count or use **Roll rocky moon**. Its fixed preview uses the same surface sampler as the generator. Switch back to ordinary terrain by raising the width to 128 or clicking the terrain button. Apply before creating the world.

At 1×, regular rolls span 128–1,024 blocks per face edge. The workshop allows 1× through 4× and manual widths up to 16,384. The minimum width is 128 for Hearth and 64 elsewhere. **Atlas** uses five themed designs and a generated Mosaic. **Giants** uses four times the Atlas design widths and a 4× Mosaic. In these modes use the regular chart and select Jump in Survival or Engage drive in Creative. Existing saves retain their preset. Back up before upgrading because world-generation changes may be visible where unexplored chunks join existing terrain.

## Storage and rendering

Each Infinite Galaxy address has its own region files. The integrated server closes idle planets when more than three remote planets are active, provided no players, chunks, pending jumps or map jobs need them. The client retains up to eight orbital maps. Preserve the full save including `data/farskies/voyages.properties` and `dimensions/farskies/star`. The properties file holds discovery, pilot, survey and site state. Only the orbital map .bin files are disposable caches.

One continuous grid of 32 × 32 cells per face replaces the old vertical map walls. The planet mesh has 36,864 vertices. A five-sample depth-tested orbital filter includes live terrain beneath the camera. Fast atmosphere lowers the resolution of Cubism's sky buffer. The normal sky shader scales optical height with radius in orbit. Shader packs can supply their own skies. Orbital focus can be turned off individually.

The sequence is a procedural render at 432 × 182 with up to 24 updates per second. A worker prepares one frame at a time and skips missed updates. The image uses the destination's palette and scene key, then its sampled map as available. The approach aims at the selected face and site. This is a cinematic approximation. The final view is the game world. Server chunk loading and mounted transfer continue even if the sequence is skipped.

## Build

Use Python 3.10 or newer, curl and JDK 25 on PATH. Run in the extracted folder.

```sh
python3 build.py /path/to/cubism-0.5.1-fabric-26.4.jar
python3 tests/audit.py
```

The builder verifies the original upload against its SHA-256, downloads pinned libraries to build/compile, checks their digests, compiles Java and overlays the changes on the base mod. Windows users can use py instead of python3. Use a short checkout path on Windows. Leave FAR_SKIES_CP unset for the pinned build. Developers may supply a complete local compile classpath including the original via that variable.

The hull and score are included. Optional regeneration uses Python, NumPy and FFmpeg with Vorbis support.

```sh
python3 tools/hull.py
python3 tools/score.py
```

To export an approach, use a compatible 32 × 32 map .bin from the world save, the visual seed, the environment RGB hex, the zero-based face and the local X and Z offsets. See Flight.java for scene key generation. Preview writes 173 raw RGB24 frames at 24 fps. The in-game ground view is separate.

```sh
javac -d build/preview src/dev/farskies/client/Entry.java tools/Preview.java
java -cp build/preview Preview MAP_FILE SCENE_SEED b492fe 0 8 8 | ffmpeg -f rawvideo -pix_fmt rgb24 -s 432x182 -r 24 -i - -pix_fmt yuv420p preview.mp4
```

See TESTS.md for the verification scope. Original Cubism by Coolpick, MIT license in LICENSE-Cubism.txt. Upstream project at https://github.com/CoolpickB/Cubism.
