package dev.farskies;

import static net.minecraft.world.level.block.Blocks.*;

import dev.cubism.cube.SeamLayout;
import dev.cubism.worldgen.CubeSettings;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.*;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.chunk.*;
import net.minecraft.world.level.levelgen.Heightmap;

/**
 * Seeded provinces in cube coordinates. The heightmap and terrain retain the original caves,
 * aquifers and coastline. Only alien land patches get a new surface and occasional growth.
 */
public final class Ecology {
  public enum Kind {
    NATIVE("Living world", 0x6bc99b, "", "", null, null, null, null, null),
    EMBER(
        "Cinder vents",
        0xf58049,
        "basalt_deltas",
        "nether_wastes",
        BASALT,
        BLACKSTONE,
        NETHERRACK,
        SMOOTH_BASALT,
        SHROOMLIGHT),
    BLOOM(
        "Crimson thickets",
        0xee547c,
        "crimson_forest",
        "nether_wastes",
        CRIMSON_NYLIUM,
        NETHERRACK,
        RED_NETHER_BRICKS,
        CRIMSON_STEM,
        NETHER_WART_BLOCK),
    VEIL(
        "Warped groves",
        0x39d9c9,
        "warped_forest",
        "soul_sand_valley",
        WARPED_NYLIUM,
        NETHERRACK,
        SOUL_SOIL,
        WARPED_STEM,
        WARPED_WART_BLOCK),
    CHORUS(
        "Chorus mesas",
        0xe4b1ff,
        "end_highlands",
        "end_midlands",
        END_STONE,
        END_STONE,
        PURPUR_BLOCK,
        OBSIDIAN,
        CRYING_OBSIDIAN),
    GEODE(
        "Prism outcrops",
        0xb492fe,
        "end_barrens",
        "small_end_islands",
        CALCITE,
        SMOOTH_BASALT,
        END_STONE,
        AMETHYST_BLOCK,
        AMETHYST_CLUSTER),
    DUSK(
        "Soulstone dunes",
        0x70cbf2,
        "soul_sand_valley",
        "basalt_deltas",
        SOUL_SOIL,
        BLACKSTONE,
        SOUL_SAND,
        BASALT,
        PEARLESCENT_FROGLIGHT),
    RIME(
        "Frost needles",
        0x9acfff,
        "frozen_peaks",
        "ice_spikes",
        SNOW_BLOCK,
        PACKED_ICE,
        BLUE_ICE,
        PACKED_ICE,
        BLUE_ICE),
    REEF(
        "Luminous reef",
        0x6de2bc,
        "warm_ocean",
        "lukewarm_ocean",
        PRISMARINE,
        PRISMARINE,
        DARK_PRISMARINE,
        PRISMARINE_BRICKS,
        SEA_LANTERN);
    public final String label;
    public final int rgb;
    final String a, b;
    final Block surface, substrate, vein, spire, cap;

    Kind(
        String title,
        int tint,
        String a,
        String b,
        Block top,
        Block ground,
        Block vein,
        Block spire,
        Block cap) {
      this.label = title;
      rgb = tint;
      this.a = a;
      this.b = b;
      surface = top;
      substrate = ground;
      this.vein = vein;
      this.spire = spire;
      this.cap = cap;
    }
  }

  private static final Kind[] TYPES = Kind.values();

  public static Kind remote(long world, long n) {
    // A shuffled set of nine signatures per sector prevents runs of identical systems.
    long sector = (n - 1) / TYPES.length;
    int i = (int) ((n - 1) % TYPES.length);
    var r = new java.util.SplittableRandom(Galaxy.seed(world ^ 0xb637d8dfe7483bf1L, sector));
    int step = new int[] {1, 2, 4, 5, 7, 8}[r.nextInt(6)];
    return TYPES[(step * i + r.nextInt(TYPES.length)) % TYPES.length];
  }

  public static Kind local(long seed, SystemChart b, boolean atlas) {
    if (atlas)
      return switch (b) {
        case SIROCCO -> Kind.EMBER;
        case BOREAL -> Kind.RIME;
        case PELAGOS -> Kind.REEF;
        case VIRIDIA -> Kind.VEIL;
        default -> Kind.NATIVE;
      };
    int offset = Math.floorMod(Galaxy.seed(seed, 43), 8);
    return TYPES[1 + (offset + 3 * (b.ordinal() - 1)) % 8];
  }

  public interface Access {
    Ecology farskies$get();

    void farskies$set(Ecology value);
  }

  public static Ecology of(ChunkGenerator gen) {
    return gen instanceof Access a ? a.farskies$get() : null;
  }

  public static Kind kind(ChunkGenerator g) {
    var e = of(g);
    return e == null ? Kind.NATIVE : e.kind;
  }

  public static void attach(ChunkGenerator gen, ServerLevel l, Kind kind, long key) {
    if (kind != Kind.NATIVE && gen instanceof Access a)
      a.farskies$set(new Ecology(l, gen, kind, key));
  }

  public final Kind kind;
  private final Holder<Biome> primary, secondary;
  private final long seed;
  private final SeamLayout layout;
  private final double scale, threshold;
  private final int[][] rotations = new int[6][];

  private Ecology(ServerLevel l, ChunkGenerator g, Kind k, long key) {
    seed = key;
    kind = k;
    var reg = l.registryAccess().lookupOrThrow(Registries.BIOME);
    primary =
        reg.getOrThrow(ResourceKey.create(Registries.BIOME, Identifier.withDefaultNamespace(k.a)));
    secondary =
        reg.getOrThrow(ResourceKey.create(Registries.BIOME, Identifier.withDefaultNamespace(k.b)));
    layout = SeamLayout.of(CubeSettings.of(g));
    scale = 1. / Math.clamp(layout.radius * .47, 31., 210.);
    threshold = .25 + ((key >>> 12) & 255) * .00092;
    for (int i = 0; i < 6; i++) rotations[i] = layout.rotation(i);
  }

  static long mix(long n) {
    n = (n ^ (n >>> 30)) * 0xbf58476d1ce4e5b9L;
    n = (n ^ (n >>> 27)) * 0x94d049bb133111ebL;
    return n ^ (n >>> 31);
  }

  private double point(int x, int y, int z) {
    return (mix(seed + x * 0x26274b766eL + y * 0x69987df11L + z * 0x5ab626dc1bL) >>> 11)
        * 0x1.0p-53;
  }

  private static double smooth(double x) {
    return x * x * (3 - 2 * x);
  }

  private static double blend(double a, double b, double t) {
    return a + (b - a) * t;
  }

  private double plane(int i, int j, int k, double x, double z) {
    return blend(
        blend(point(i, j, k), point(i + 1, j, k), x),
        blend(point(i, j, k + 1), point(i + 1, j, k + 1), x),
        z);
  }

  private double noise(double x, double y, double z) {
    int i = (int) Math.floor(x), j = (int) Math.floor(y), k = (int) Math.floor(z);
    double u = smooth(x - i), v = smooth(z - k);
    return blend(plane(i, j, k, u, v), plane(i, j + 1, k, u, v), smooth(y - j));
  }

  private double province(int x, int z) {
    int f = layout.faceIndexAt(x);
    if (f < 0 || f >= 6) return 0;
    int[] m = rotations[f];
    int u = x - layout.offsetX(f), r = layout.radius;
    double a = (m[0] * u + m[1] * r + m[2] * z) * scale,
        b = (m[3] * u + m[4] * r + m[5] * z) * scale,
        c = (m[6] * u + m[7] * r + m[8] * z) * scale;
    return .69 * noise(a, b, c)
        + .22 * noise(a * 2.37 + 31, b * 2.37, c * 2.37)
        + .09 * noise(a * 6.3, b * 6.3, c * 6.3);
  }

  public NoiseBiomeResolver zones(NoiseBiomeResolver nativeResolver) {
    // A resolver belongs to one protochunk. Reuse four-by-four horizontal weights for each Y.
    double[] columns = new double[16];
    java.util.Arrays.fill(columns, Double.NaN);
    return (x, y, z) -> {
      if (y < 0) return nativeResolver.getNoiseBiome(x, y, z);
      int i = (x & 3) * 4 + (z & 3);
      if (Double.isNaN(columns[i])) columns[i] = province((x << 2) + 2, (z << 2) + 2);
      double a = columns[i];
      if (a < threshold) return nativeResolver.getNoiseBiome(x, y, z);
      return a > .615 ? secondary : primary;
    };
  }

  public int mapColor(int x, int z, int ordinary, boolean water) {
    double a = province(x, z);
    if (a < threshold || water && kind != Kind.REEF) return ordinary;
    int c = kind.rgb;
    double light = (a > .615 ? .63 : .85) + .12 * noise(x * .1, 1, z * .1);
    return ((int) ((c >> 16 & 255) * light) << 16)
        | ((int) ((c >> 8 & 255) * light) << 8)
        | (int) ((c & 255) * light);
  }

  public ChunkAccess surface(ChunkAccess chunk) {
    var cp = chunk.getPos();
    if (layout.emptyChunk(cp) || layout.inSpace(cp.getMinBlockX(), cp.getMinBlockZ())) return chunk;
    int face = layout.faceIndexAt(cp.getMinBlockX());
    if (face < 0 || face >= 6) return chunk;
    int cx = layout.offsetX(face);
    var p = new BlockPos.MutableBlockPos();
    for (int x = cp.getMinBlockX(); x < cp.getMinBlockX() + 16; x++)
      for (int z = cp.getMinBlockZ(); z < cp.getMinBlockZ() + 16; z++) {
        double a = province(x, z);
        if (a < threshold) continue;
        int y = chunk.getHeight(Heightmap.Types.OCEAN_FLOOR_WG, x & 15, z & 15);
        if (y < chunk.getMinY() + 10 || y >= chunk.getMaxY() - 16) continue;
        var ground = chunk.getBlockState(p.set(x, y, z));
        if (ground.isAir()
            || !ground.getFluidState().isEmpty()
            || ground.is(BEDROCK)
            || ground.hasBlockEntity()) continue;
        boolean water = !chunk.getBlockState(p.set(x, y + 1, z)).getFluidState().isEmpty();
        if (water && kind != Kind.REEF) continue;
        if (kind == Kind.REEF && !water && y > 72) continue;
        long h = mix(seed ^ ((long) x * 1664525) ^ ((long) z * 0x978561abL));
        double streak = noise(x * .13, 23, z * .13);
        var crust = a > .615 && streak > .35 || streak > .78 ? kind.vein : kind.surface;
        for (int dy = 0; dy < 4 + (h & 3); dy++) {
          var state = chunk.getBlockState(p.set(x, y - dy, z));
          if (state.isAir()
              || state.is(BEDROCK)
              || state.hasBlockEntity()
              || !state.getFluidState().isEmpty()) break;
          chunk.setBlockState(
              p,
              (dy == 0 ? crust : dy == 2 && streak > .82 ? kind.vein : kind.substrate)
                  .defaultBlockState(),
              0);
        }
        if (Math.max(Math.abs(x - cx), Math.abs(z)) > layout.radius - 12) continue;
        boolean fungi = kind == Kind.BLOOM || kind == Kind.VEIL;
        if (fungi
            && (h & 15) == 0
            && crust == kind.surface
            && chunk.getBlockState(p.set(x, y + 1, z)).isAir())
          chunk.setBlockState(
              p, (kind == Kind.BLOOM ? CRIMSON_ROOTS : WARPED_ROOTS).defaultBlockState(), 0);
        if (kind == Kind.CHORUS
            && (h & 63) == 0
            && crust == END_STONE
            && chunk.getBlockState(p.set(x, y + 1, z)).isAir())
          chunk.setBlockState(p, CHORUS_FLOWER.defaultBlockState(), 0);
        boolean field =
            (kind == Kind.RIME || kind == Kind.EMBER || kind == Kind.GEODE || kind == Kind.REEF);
        boolean peak = field && streak > .75;
        if (!peak && (h & (fungi ? 63 : 255)) != 3) continue;
        int height = peak ? 2 + (int) ((streak - .75) * 34) : 2 + (int) (h >>> 60) % 5;
        if (water) height = Math.min(4, height);
        int top = y;
        for (int j = 1; j <= height; j++) {
          var air = chunk.getBlockState(p.set(x, y + j, z));
          if (!air.isAir() && !(water && air.is(WATER))) break;
          chunk.setBlockState(p, kind.spire.defaultBlockState(), 0);
          top++;
        }
        if (top == y || !chunk.getBlockState(p.set(x, top + 1, z)).isAir() && !water) continue;
        if (!peak || (h & 15) == 1)
          chunk.setBlockState(p, (water ? SEA_LANTERN : kind.cap).defaultBlockState(), 0);
        if (fungi)
          for (int dx = -2; dx <= 2; dx++)
            for (int dz = -2; dz <= 2; dz++) {
              if (Math.abs(dx) + Math.abs(dz) > 3
                  || ((x + dx) >> 4) != (x >> 4)
                  || ((z + dz) >> 4) != (z >> 4)) continue;
              int yy = top + 1 - (dx * dx + dz * dz >= 4 ? 1 : 0);
              if (chunk.getBlockState(p.set(x + dx, yy, z + dz)).isAir())
                chunk.setBlockState(
                    p,
                    ((h + dx * 7 + dz) & 15) == 2
                        ? SHROOMLIGHT.defaultBlockState()
                        : kind.cap.defaultBlockState(),
                    0);
            }
      }
    return chunk;
  }
}
