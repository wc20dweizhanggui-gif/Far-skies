# Far Skies

**Minecraft Java 26.4 and 26.4.1 · Fabric · Singleplayer beta**

**[Download the beta JAR](https://github.com/wc20dweizhanggui-gif/Far-skies/releases/download/v1.4.0-beta/cubism-far-skies-1.4.0-fabric-26.4.1.jar)** · [Release notes and offline guide](https://github.com/wc20dweizhanggui-gif/Far-skies/releases/tag/v1.4.0-beta) · [Report a bug](https://github.com/wc20dweizhanggui-gif/Far-skies/issues/new)

Take off from Hearth in a Kestrel, pick an unknown signal and watch a cube of rock grow from a speck among the stars. Land to prospect for ore, build a base on another face or take off again. Every discovery stays on your chart.

![Approaching Vesainis, a 64-block slate moon, against a star field](Far-Skies-GitHub-Kit/Far-Skies/docs/images/approach.png)

Far Skies is an independent fork of [Cubism by Coolpick](https://github.com/CoolpickB/Cubism). It adds procedural planetary systems, a spacecraft, cinematic arrivals and optional field surveys to Cubism’s cube worlds.

> [!IMPORTANT]
> **Install only one Cubism JAR.** Far Skies uses the same `cubism` mod ID. Back up your complete save before upgrading. Try the beta in a fresh world first.

## Choose your adventure

- **Infinite Galaxy** generates destinations as you discover them, from cratered moons to worlds 4,096 blocks across. Each seed gives you a repeatable route.
- **Genesis** lets you design a six-planet system. Preview a planet, adjust its climate and terrain or roll the entire system again. Custom widths reach 16,384 blocks.
- **Atlas** pairs five themed planets with a generated sixth world called Mosaic.
- **Giants** scales up the Atlas worlds for longer expeditions.

## Play the beta

1. Set up [Fabric](https://fabricmc.net/use/installer/) with Java 25 for Minecraft Java 26.4 or 26.4.1. Install [Fabric API](https://modrinth.com/mod/fabric-api) for that exact game version. Testing used Loader 0.20.1 and API 0.169.4.
2. Open **Releases** on this repository and choose **Far Skies 1.4.0 Beta**. Download the file ending in `.jar`. The source archives are for developers.
3. Put `cubism-far-skies-1.4.0-fabric-26.4.1.jar` in the profile’s `mods` folder alongside Fabric API. Remove older Far Skies or original Cubism JARs first.
4. Choose **Create New World → World → World Type → Far Skies • Infinite Galaxy**. Minecraft may show an experimental world warning.

**Try a short first flight.** Start in Creative with seed `731096432`. Find the **Kestrel Flight Core** in Tools. Use it in a clear 3 × 3 space, hold it and press **V**. Choose **+ Scan next → Explore**. Your first stop is Vesainis. Press **V** during transit to skip the cinematic.

## What will you find?

| Infinite Galaxy | Genesis |
| --- | --- |
| Follow a new signal to a destination determined by the world seed. One slot in each group of four new signals is a rocky moon. | Open **Customize** to design a six-world system. Pick a satellite and cycle **Biomes** to **Barren** to edit its stone, craters and relief. |
| ![Crater and ore on the north face of Vesainis](Far-Skies-GitHub-Kit/Far-Skies/docs/images/crater.png) | ![Designing a basalt moon in Planet Workshop](Far-Skies-GitHub-Kit/Far-Skies/docs/images/workshop.png) |

The smallest moons are just 64 blocks across. Larger worlds can have warped groves, luminous reefs, frost needles and other regions drawn from Overworld, Nether and End environments. On a moon, look for exposed seams along crater walls.

## Keep a field journal

Dismount near the surface, then sneak and use the core. Open **V → Pilot handbook → Field notes** on foot. A moon survey gives you the direction and depth of a nearby ore deposit. In this example, move four blocks west and dig one block below the surface.

![A field note locating copper at X minus four, Z zero, one down](Far-Skies-GitHub-Kit/Far-Skies/docs/images/notes.png)

The first discovery in each planet’s journal earns 5 XP. Record three different faces on a rocky moon or three distinct biomes on a larger world for another 35 XP and a lapis block in Survival. You can skip the surveys and keep travelling.

## Fly in Survival

Craft a Kestrel Flight Core at a crafting table.

| Left | Center | Right |
| --- | --- | --- |
| — | Amethyst shard | — |
| Iron ingot | Compass | Iron ingot |
| Redstone dust | Fire charge | Redstone dust |

Pack **4 coal blocks, 2 lapis blocks and 2 copper blocks** for your first launch and discovery. Use the mouse and WASD to steer, Space to climb and Sprint to boost. Climb to **Y 160** to jump. For a free return from another planet, select **Hearth → Last site**.

See the [pilot manual](Far-Skies-GitHub-Kit/Far-Skies/MANUAL.md) for ore substitutions, controls, shader settings and world generation. An illustrated offline guide is included in the release.

## From orbit to the surface

Choose a face or a previous landing site on your chart. The skippable cinematic follows the approach from space to the surface. Press **V** on foot to adjust the soundtrack, instruments, chase camera, flight view distance, atmospheric detail and orbital soft focus. Shader options include sky selection, isolated depth and pack integration.

Far Skies caches orbital maps, prepares cinematic frames on a worker thread and unloads eligible idle planets.

## Help test the beta

Try a flight to Vesainis and back. Did you arrive aboard with the supplies you expected? [Share a test report](https://github.com/wc20dweizhanggui-gif/Far-skies/issues/new) with your game version, seed, signal, installed mods and what happened. If you tested shaders, include the pack version and a screenshot of the view from orbit.

## Upgrades and support

- Existing 1.3 galaxy logs keep their charted planets. The first upgrade switches the old survey requirement off. To restore it, run `/gamerule farskies:survey_gate true` with command permission.
- The 1.4 tests covered singleplayer on both listed versions. Dedicated servers, multiplayer, Vulkan and shader packs remain unverified for this beta. See [test results](Far-Skies-GitHub-Kit/Far-Skies/TESTS.md).
- Please report Far Skies bugs in **Issues** here. The inherited mod metadata still points to the original Cubism project.

## Development and credits

The [build instructions](Far-Skies-GitHub-Kit/Far-Skies/MANUAL.md#build) explain how to compile the changes against the exact Cubism 0.5.1 Fabric JAR. Read [Contributing](Far-Skies-GitHub-Kit/Far-Skies/CONTRIBUTING.md) before submitting a change.

Original Cubism © 2026 Coolpick. The original [MIT license](Far-Skies-GitHub-Kit/Far-Skies/LICENSE-Cubism.txt) is retained. Far Skies is independently maintained. Generative AI was used extensively for the fork’s code, tests and documentation. The images above are in-game captures.
