# Far Skies 1.4.0 verification

## Test environment

These were Minecraft Java singleplayer tests using the integrated server, JDK 25, Fabric Loader 0.20.1 and Fabric API 0.169.4 for the matching game release. The client used software OpenGL at 864 × 486. A separate local driver created test saves, controlled inventory and flight, sent requests and checked state. It is excluded from the game JAR and source release. Tests used offline profiles without optional graphics mods. They do not establish hardware FPS, dedicated server behavior, multiplayer synchronization, Vulkan support or compatibility with any particular shader pack in 1.4.

## In-game results

- **26.4, fresh Infinite Galaxy.** Seed 731096432, Survival, no Hearth scan. Launched at Y 174 and discovered Vesainis, a 64-block slate moon. The first discovery including launch cost four coal blocks, two lapis blocks and two copper blocks. For subsequent test flights the altitude requirement was disabled. On rough terrain a clear platform was used to relaunch.
- **All six faces.** For each face the driver compared the top layers in 3,969 interior columns with the seeded ore sampler. The six counts of ore blocks were 33, 32, 30, 39, 34 and 32. All sampled biomes were the technical void biome. No wet columns, unexpected blocks above the predicted surface or discrepancies in the ore check were reported. This is a sample of one moon and does not cover every possible transition across the edges.
- **Rewards.** Repeated the first scan and received 5 XP total. Scanning Up, East and Down completed the journal. The third distinct scan added 35 XP and one lapis block. Closed the save and reloaded it on the final binary. The same three entries were present, scanning twice on North gave no extra supplies or XP, and returning to Hearth using Last site consumed nothing. Temporarily removing a marked redstone center changed the nearest trace to iron.
- **26.4.1, Genesis.** Selected Sirocco in Planet Workshop, cycled Regional to Barren, applied a 64-block basalt world with four craters per face and created the save. A Creative flight arrived on the edited satellite. The test measured 31 ore blocks, 3,969 void biome columns and zero discrepancies on its Up face.
- **26.4.1, upgrade.** Opened a copy of a 1.3 galaxy with one discovery. Signal 1 remained 512 blocks across, at the same location in Soul Sand Valley. The old default survey requirement was cleared. With altitude disabled, the pilot reached a new 96-block moon at signal 2 without scanning signal 1. First face measured 9,025 void biome columns and 69 ore blocks with no mismatches. Removing the center of a coal deposit redirected the trace to iron. Setting the survey rule to true blocked the next unscanned discovery without consuming supplies. The rule was then disabled.
- **Save/load and transfer.** Minecraft sometimes logged “Received passengers for unknown entity” during a mounted join or transfer. The tested saves loaded and the pilot arrived aboard in both versions. Keep a separate backup before upgrading and avoid downgrading a save once it contains new terrain.

These tests span the 1.4 development and release builds. The fresh galaxy, initial rewards and Workshop runs preceded a change to skip mined markers. The final binary was used for the 26.4 reload and return flight as well as the 26.4.1 upgrade, marker retargeting and profile validation.

## Reproduction

Run the pinned build from MANUAL.md, then use JDK 25 in a POSIX shell.

```sh
python3 tests/audit.py
javac -cp 'build/compile/*:build/classes' -proc:none -d build/preview tests/Fares.java tests/Scene.java tests/Shaders.java tests/Rocks.java tools/Preview.java
for test in Fares Scene Shaders Rocks
do
    java -cp 'build/compile/*:build/preview:build/classes' "$test" || exit 1
done
```

- Fares checks 7,000 cargo configurations and 961 ore-count pairs, multipliers, quote caps and shortages.
- Scene checks all six approaches, the loading hold, a late map, frame reuse and repeatability. Shaders exercises source policies and reload behavior on local fixtures. It does not render a shader pack.
- Rocks exercises 384 generated faces at 64, 80, 96 and 112 blocks, their heights, shared rim, all six minerals, marker depth, repeatability, distribution and depletion filtering.
- For registry and codec checks, include tests/Profiles.java in a test-only Fabric mod that depends on this fork and call qa.Profiles.check(server) on the server thread after loading a world. The 26.4.1 test returned 1,536 distinct standard rolls including 1,023 regional profiles. The sample of 900 new addresses included 225 moons, 900 distinct seeds, all four small widths and a maximum of 4,096. Each group of twelve had one of each large environment. Every sampled rocky setting round-tripped through the game codec. The same 900 addresses remained equal to the classic settings when marked as previously generated.

## Historical 1.3 results

The following checks are retained to document prior mod combinations. They were run on the earlier version and are not compatibility guarantees for 1.4.

### Survival scenarios

1. Start Infinite Galaxy on 26.4.1 with no optional rendering mods. Try to launch with 36 loose coal and 36 charcoal. Both stayed in inventory and the pilot stayed on the ground. Survey Hearth with the core. Test on a clear platform above Y 160.
2. Give the pilot four coal blocks, two regular and two deepslate lapis ores, one lapis block, one raw copper block, one regular copper ore and one deepslate copper ore. The pilot boarded with three coal blocks remaining. The chart showed 3/3, 2/2 and 1/2. A request for signal 1 did not create a fourth level or use supplies.
3. Add one deepslate copper ore. Verify the chart shows 3/3, 2/2 and 2/2. Start the jump, then remove that ore during the movie. The pilot remained on Hearth. The other items remained. Add the ore back and retry with Skip. The pilot arrived aboard at signal 1 with exactly one deepslate lapis ore left over.
4. Start Genesis on 26.4 with Sodium 0.9.4, Lithium 0.27.1, FerriteCore 9.0.0, ImmediatelyFast 1.18.1 and EntityCulling 1.12.3. Launch with three coal blocks, one lapis block, one normal copper block and three of each mineral ore in earlier slots. The trip to Sirocco used all storage blocks, leaving both sets of ore. With empty cargo and a 3× multiplier, Hearth → Last site still returned the pilot to Hearth.
5. Open a copy of a 1.2 save with the five performance mods above plus Iris 1.12.5 and BSL v10.1.10 on 26.4.1. Inspect the orbital view, HUD and star chart in Survival. The read-only orbital pass and soft focus remained active and the HUD reported coal, lapis and copper. Complementary packs were exercised in 1.2. The 1.3 change leaves the shader pipeline in place.

