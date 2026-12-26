# Far Skies 1.4.0 Beta — Rocky Moons and Field Notes

**Minecraft Java 26.4 and 26.4.1 · Fabric · Singleplayer beta**

Launch from Hearth, pick an unknown signal and watch your destination grow from a distant cube against the stars into a landscape you can explore. Fly over a luminous reef, cross the edge of a planet on foot or follow a copper trace into a crater. Your chart remembers where you’ve been.

**Download** `cubism-far-skies-1.4.0-fabric-26.4.1.jar` from the release assets. The illustrated HTML guide opens offline.

## What’s new in 1.4

- **Smaller worlds.** One random slot in every four new Infinite Galaxy signals is a rocky moon, with faces 64, 80, 96 or 112 blocks wide.
- **Geology without ordinary biome regions.** Explore slate wastes, basalt calderas, chalk escarpments and rust ridges. Craters expose bands of stone and scattered seams of copper, coal, iron, lapis, redstone and gold.
- **Field Notes.** Sneak and use the Flight Core on the surface. Record three different faces on a moon or three biomes on a larger planet. In Survival, the first entry earns 5 XP and the third earns another 35 XP and a lapis block.
- **Ore prospecting.** Read the direction and depth of a nearby deposit. Reopen the journal to update the bearing. The finder skips mined centers in loaded chunks. Repeated scans give no extra reward.
- **Optional surveys.** Fly straight to the next signal if you have the supplies. World owners can enable a one-scan requirement for each new discovery.
- **Barren worlds in Planet Workshop.** Choose a satellite, cycle its terrain to Barren and adjust the rock type, width, crater count and relief.

## What you can do in Far Skies

### Pick a world type

| Mode | What to expect |
| --- | --- |
| Infinite Galaxy | Discover worlds on demand, from 64-block moons to planets 4,096 blocks across. The seed determines each destination. Opening the chart again keeps the same roll. |
| Genesis | Design six planets in the Workshop. Preview a world, tune temperature, moisture, land and rounding, or reroll the system. Manual widths reach 16,384 blocks. |
| Atlas | Explore five themed worlds and a procedurally generated Mosaic. |
| Giants | Fly between larger versions of the Atlas worlds and a 4× Mosaic. |

Beyond the moons, look for living worlds, crimson thickets, warped groves, cinder vents, chorus mesas, soulstone dunes, prism outcrops, frost needles and luminous reefs. Regions draw on Overworld, Nether and End terrain and biomes.

### Pilot the Kestrel

Craft a reusable Flight Core, take off in a clear 3 × 3 space and steer with the mouse and WASD. Use Space to climb and Sprint to boost. Hold the core and press **V** aboard to open your chart. Return to a saved site or approach a different face of a known planet.

The arrival sequence shows the destination in space, descends toward the chosen face and cuts to live terrain once the landing area loads. Bare moons have a cloudless approach. Press **V** in transit to skip the cinematic.

### Plan a Survival expedition

Pack **4 coal blocks, 2 lapis blocks and 2 copper blocks** for your first launch and discovery at default settings. Raw copper blocks also work. Three matching copper or lapis ore blocks can substitute for one corresponding block.

Climb to **Y 160** before jumping. Damage temporarily locks the drive. From another planet, **Hearth → Last site** gives you a free return. World owners can adjust fuel costs, jump altitude, damage lock and survey requirements.

### Tune the view

Press **V** on foot for flight settings and the Pilot Handbook. Adjust the chase camera, instruments, cinematic, soundtrack, flight view distance, atmosphere and orbital soft focus. Shader options include sky selection, isolated depth and pack integration.

The mod generates destinations on demand, caches orbital maps, renders cinematic frames on a worker thread and unloads eligible idle planets. Actual frame rates depend on hardware and settings.

## Install or upgrade

1. Back up your entire save. Use Java 25, Fabric Loader and Fabric API for your exact Minecraft version. Tests used Loader 0.20.1 and Fabric API 0.169.4.
2. Remove the original Cubism or older Far Skies JAR. Put the new JAR in your profile’s `mods` folder. Both projects use the `cubism` mod ID. Fabric displays this build as `0.5.1+farskies.5`.
3. For a quick first trip, create a fresh **Infinite Galaxy** in Creative with seed `731096432`. Find the Kestrel Flight Core in Tools, board and choose **V → + Scan next → Explore**. Your first stop is Vesainis, a 64-block slate moon.

**Upgrading a 1.3 galaxy** preserves charted destinations. The first migration switches the old survey requirement off once. To restore it, run `/gamerule farskies:survey_gate true` after loading.

## Testing and known limitations

Singleplayer tests covered both listed Minecraft versions, including save migration, travel, ore detection and reward persistence. Generator checks covered 900 galaxy addresses.

Dedicated servers, multiplayer, Vulkan and shader packs remain unverified for 1.4. Earlier builds were tested with selected Iris, Sodium and performance mod combinations. Minecraft sometimes logged a passenger warning during mounted transfers. The pilot remained aboard in the tested flights.

## Credits

Far Skies is an independent fork of [Cubism by Coolpick](https://github.com/CoolpickB/Cubism). The original MIT notice is included. Generative AI contributed substantially to the fork’s code, tests and documentation. Please report Far Skies issues in this repository.
