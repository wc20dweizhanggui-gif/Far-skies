// Adapted from Cubism 0.5.1 by Coolpick (MIT).
package dev.cubism.worldgen;

import dev.cubism.cube.CubePlanetMath;
import dev.cubism.cube.SeamLayout;
import java.io.BufferedInputStream;
import java.io.BufferedOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.OpenOption;
import java.nio.file.Path;
import java.nio.file.attribute.FileAttribute;
import java.util.ArrayList;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import net.minecraft.core.Holder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.biome.NoiseBiomeResolver;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.RandomState;
import net.minecraft.world.level.levelgen.densityfunction.SamplerContext;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class PlanetMap {
  public static final int CELLS = 32;
  public static final int BYTES_PER_CELL = 6;
  private static final int VERSION = 8;
  private static final int SNOW_ABOVE = 110;
  private static final Map<String, Integer> GROUND =
      Map.of(
          "minecraft:stony_shore",
          0x8A8A8A,
          "minecraft:stony_peaks",
          0x8A8A8A,
          "minecraft:windswept_gravelly_hills",
          0x8A8A8A,
          "minecraft:desert",
          14206608,
          "minecraft:beach",
          14206608,
          "minecraft:badlands",
          11559482,
          "minecraft:eroded_badlands",
          11559482,
          "minecraft:wooded_badlands",
          10516560,
          "minecraft:mushroom_fields",
          9206412);
  private static final float COLD = 0.15f;
  private static final ExecutorService WORKER =
      Executors.newFixedThreadPool(
          Math.clamp(Runtime.getRuntime().availableProcessors() / 3, 1, 3),
          task -> {
            Thread thread = new Thread(task, "Cubism planet map");
            thread.setDaemon(true);
            thread.setPriority(1);
            return thread;
          });
  private static final Logger LOGGER = LoggerFactory.getLogger((String) "cubism");
  public static final ThreadLocal<Boolean> SAMPLING = ThreadLocal.withInitial(() -> false);
  private static final Map<ServerLevel, CompletableFuture<byte[]>> pending =
      new java.util.IdentityHashMap<>();
  private static volatile int epoch;

  private PlanetMap() {}

  public static synchronized boolean idle(ServerLevel l) {
    return !pending.containsKey(l) || pending.get(l).isDone();
  }

  public static synchronized void forget(ServerLevel l) {
    pending.remove(l);
  }

  public static int extraCells(SeamLayout layout) {
    return 0;
  }

  public static double[] bounds(SeamLayout layout) {
    double[] bounds = new double[CELLS + 1];
    for (int i = 0; i <= CELLS; ++i) {
      bounds[i] = -layout.radius + 2.0 * layout.radius * i / CELLS;
    }
    return bounds;
  }

  public static synchronized CompletableFuture<byte[]> of(ServerLevel level) {

    return pending.computeIfAbsent(
        level,
        l -> {
          var rock = dev.farskies.RockTerrain.of(l.getChunkSource().getGenerator());
          if (rock != null) return CompletableFuture.supplyAsync(() -> rock.map(CELLS), WORKER);
          var layout = SeamLayout.of(l);
          var cfg = CubeSettings.of(l.getChunkSource().getGenerator());
          String id = l.dimension().identifier().toString().replaceAll("[^a-z0-9_-]", "_");
          int hash =
              java.util.Objects.hash(
                  l.getChunkSource().randomState().seed(),
                  cfg.temperature(),
                  cfg.humidity(),
                  cfg.land(),
                  cfg.climate().getSerializedName(),
                  cfg.coreDepth(),
                  cfg.deepslateDepth(),
                  java.util.Arrays.stream(net.minecraft.core.Direction.values())
                      .map(d -> cfg.faceBiomes().getOrDefault(d, java.util.List.of()).toString())
                      .toList(),
                  cfg.flat().toString());
          Path file =
              l.getServer()
                  .getWorldPath(LevelResource.ROOT)
                  .resolve("data")
                  .resolve("farskies")
                  .resolve(id + "_" + Integer.toUnsignedString(hash, 16) + ".bin");
          int generation = epoch;
          return CompletableFuture.supplyAsync(() -> read(file, layout), WORKER)
              .thenCompose(
                  bytes -> {
                    if (bytes != null) return CompletableFuture.completedFuture(bytes);
                    if (epoch != generation)
                      return CompletableFuture.failedFuture(
                          new java.util.concurrent.CancellationException());
                    return build(l, layout)
                        .thenApply(
                            map -> {
                              if (generation == epoch) write(file, layout, map);
                              return map;
                            });
                  });
        });
  }

  private static byte[] read(Path file, SeamLayout layout) {
    if (!Files.isRegularFile(file, new LinkOption[0])) {
      return null;
    }
    try (DataInputStream in =
        new DataInputStream(
            new BufferedInputStream(Files.newInputStream(file, new OpenOption[0]))); ) {
      if (in.readInt() != VERSION
          || in.readInt() != layout.radius
          || in.readInt() != layout.edgeRounding()
          || in.readInt() != PlanetMap.bounds(layout).length) {
        byte[] byArray = null;
        return byArray;
      }
      int n = bounds(layout).length - 1;
      int expected = 6 * 6 * n * n;
      if (in.readInt() != expected) return null;
      byte[] map = new byte[expected];
      in.readFully(map);
      byte[] byArray = map;
      return byArray;
    } catch (IOException e) {
      LOGGER.warn("Could not read the planet map {}", (Object) file, (Object) e);
      return null;
    }
  }

  private static void write(Path file, SeamLayout layout, byte[] map) {
    try {
      Files.createDirectories(file.getParent(), new FileAttribute[0]);
      try (DataOutputStream out =
          new DataOutputStream(
              new BufferedOutputStream(Files.newOutputStream(file, new OpenOption[0]))); ) {
        out.writeInt(VERSION);
        out.writeInt(layout.radius);
        out.writeInt(layout.edgeRounding());
        out.writeInt(PlanetMap.bounds(layout).length);
        out.writeInt(map.length);
        out.write(map);
      }
    } catch (IOException e) {
      LOGGER.warn("Could not keep the planet map {}", (Object) file, (Object) e);
    }
  }

  public static synchronized void clear() {
    epoch++;
    pending.clear();
  }

  private static CompletableFuture<byte[]> build(ServerLevel level, SeamLayout layout) {
    long start = System.nanoTime();
    double[] bounds = PlanetMap.bounds(layout);
    int cells = bounds.length - 1;
    byte[] map = new byte[SeamLayout.FACES.length * cells * cells * 6];

    int generation = epoch;
    // Preserve dense edge heights and every biome sample. Only interpolate the interior relief of
    // the distant mesh.
    int[][][] height = new int[6][cells][cells];
    var rows = new ArrayList<CompletableFuture<Void>>();
    int margin = extraCells(layout) + 1;
    for (int f = 0; f < 6; f++)
      for (int i = 0; i < cells; i++) {
        final int face = f, r = i;
        rows.add(
            CompletableFuture.runAsync(
                () -> {
                  if (generation != epoch) return;
                  var generator = level.getChunkSource().getGenerator();
                  var random = level.getChunkSource().randomState();
                  int x = layout.offsetX(face) + (int) Math.floor((bounds[r] + bounds[r + 1]) / 2);
                  SAMPLING.set(true);
                  try {
                    for (int j = 0; j < cells; j++) {
                      if (!sample(r, j, cells, margin)) continue;
                      int z = (int) Math.floor((bounds[j] + bounds[j + 1]) / 2);
                      height[face][r][j] =
                          generator.getFirstFreeHeight(
                              x, z, Heightmap.Types.OCEAN_FLOOR_WG, level, random);
                    }
                  } finally {
                    SAMPLING.remove();
                  }
                },
                WORKER));
      }
    return CompletableFuture.allOf(rows.toArray(CompletableFuture[]::new))
        .thenCompose(
            done -> {
              if (generation != epoch) throw new java.util.concurrent.CancellationException();
              var colors = new ArrayList<CompletableFuture<Void>>();
              for (int f = 0; f < 6; f++)
                for (int i = 0; i < cells; i++) {
                  final int face = f, r = i;
                  colors.add(
                      CompletableFuture.runAsync(
                          () -> {
                            if (epoch == generation)
                              row(level, layout, bounds, face, r, map, height[face], margin);
                          },
                          WORKER));
                }
              return CompletableFuture.allOf(colors.toArray(CompletableFuture[]::new));
            })
        .thenApply(
            done -> {
              if (generation != epoch) throw new java.util.concurrent.CancellationException();
              int points = 0;
              for (int i = 0; i < cells; i++)
                for (int j = 0; j < cells; j++) if (sample(i, j, cells, margin)) points += 6;
              LOGGER.info(
                  "Orbital map {}: {} of {} height samples, {} ms",
                  level.dimension().identifier(),
                  points,
                  6 * cells * cells,
                  (System.nanoTime() - start) / 1000000);
              return map;
            });
  }

  private static boolean sample(int i, int j, int n, int m) {
    return i < m || j < m || i >= n - m || j >= n - m || ((i | j) & 1) == 0;
  }

  private static int interpolate(int[][] h, int i, int j, int m) {
    if (sample(i, j, h.length, m)) return h[i][j];
    int a = i & ~1, b = i + (i & 1), c = j & ~1, d = j + (j & 1);
    return (h[a][c] + h[a][d] + h[b][c] + h[b][d] + 2) >> 2;
  }

  private static void row(
      ServerLevel level,
      SeamLayout layout,
      double[] bounds,
      int face,
      int i,
      byte[] map,
      int[][] heightGrid,
      int margin) {
    ChunkGenerator generator = level.getChunkSource().getGenerator();
    RandomState random = level.getChunkSource().randomState();
    NoiseBiomeResolver biomes =
        generator
            .getBiomeSource()
            .createResolver(
                random.createClimateSampler(SamplerContext.builder().enableCaches().build()));
    int sea = generator.getSeaLevel();
    int cells = bounds.length - 1;
    int at = (face * cells + i) * cells * 6;
    int x = layout.offsetX(face) + (int) Math.floor((bounds[i] + bounds[i + 1]) / 2.0);
    SAMPLING.set(true);
    try {
      for (int j = 0; j < cells; ++j) {
        int localSea;
        int z = (int) Math.floor((bounds[j] + bounds[j + 1]) / 2.0);
        int floor = interpolate(heightGrid, i, j, margin);
        boolean water = floor <= (localSea = layout.seaLevelAt(x, z, sea));
        int top = water ? localSea : floor;
        Holder biome = biomes.getNoiseBiome(x >> 2, top >> 2, z >> 2);
        int aboveSea =
            (int)
                    CubePlanetMath.roundedCubeDistance(
                        x - layout.offsetX(face),
                        top - layout.centerY,
                        z,
                        layout.radius,
                        layout.edgeRounding())
                - (sea - layout.surfaceY);
        int rgb = PlanetMap.color((Holder<Biome>) biome, x, z, aboveSea, water, localSea - floor);
        var overlay = dev.farskies.Ecology.of(generator);
        if (overlay != null) rgb = overlay.mapColor(x, z, rgb, water);
        int height = top - layout.surfaceY;
        map[at++] = (byte) (height >> 8);
        map[at++] = (byte) height;
        map[at++] = (byte) (rgb >> 16);
        map[at++] = (byte) (rgb >> 8);
        map[at++] = (byte) rgb;
        map[at++] = (byte) (((Biome) biome.value()).getBaseTemperature() <= 0.15f ? 1 : 0);
      }
    } finally {
      SAMPLING.set(false);
    }
  }

  private static int color(
      Holder<Biome> holder, int x, int z, int aboveSea, boolean water, int depth) {
    Biome biome = (Biome) holder.value();
    float temperature = biome.getBaseTemperature();
    if (water) {
      float shade = Math.clamp(1.0f - (float) depth / 60.0f, 0.35f, 1.0f);
      return PlanetMap.scale(
          temperature <= 0.0f && depth < 4 ? 11061480 : biome.getWaterColor() & 0xFFFFFF, shade);
    }
    if (aboveSea > 110 || temperature <= 0.15f) {
      return 15922936;
    }
    Integer ground = GROUND.get(holder.getRegisteredName());
    if (ground != null) {
      return ground;
    }
    return biome.getGrassColor((double) x, (double) z) & 0xFFFFFF;
  }

  private static int scale(int rgb, float factor) {
    int r = (int) ((float) (rgb >> 16 & 0xFF) * factor);
    int g = (int) ((float) (rgb >> 8 & 0xFF) * factor);
    int b = (int) ((float) (rgb & 0xFF) * factor);
    return r << 16 | g << 8 | b;
  }
}
