package dev.farskies;

import dev.cubism.worldgen.CubeSettings;
import java.util.*;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.*;
import net.minecraft.world.level.biome.Biome;
import net.minecraft.world.level.dimension.DimensionType;

public final class Genesis {
  public static int auto(Holder<DimensionType> type) {
    return switch (type.unwrapKey().map(k -> k.identifier().toString()).orElse("")) {
      case "cubism:cube_overworld_nova" -> 1;
      case "cubism:cube_overworld_titan" -> 4;
      default -> 0;
    };
  }

  // Shuffle climate centres without replacement. Perturb each profile independently.
  private static final int[][] CENTRES = {
    {5, 18, 16},
    {-58, 5, 24},
    {54, -49, 44},
    {30, 44, -20},
    {-8, 24, 56},
    {9, 0, -9},
    {-26, -8, 44},
    {44, 21, 28},
    {4, 55, 19},
    {-44, 24, -15},
    {43, -8, 51},
    {-3, -19, 22}
  };

  public static CubeSettings roll(long seed, SystemChart body, int scale) {
    var random = new SplittableRandom(seed ^ body.salt ^ 0x69b8cc5ed72b1c3aL);
    // Bias towards compact worlds, with a rarer tail of larger ones.
    int chunks = 8 + 4 * (int) (15 * Math.pow(random.nextDouble(), 1.5));
    if (body == SystemChart.HOME) chunks = Math.max(16, chunks);
    chunks *= scale;
    return legacy(seed, body, 1)
        .withDiameterChunks(chunks)
        .withEdgeRounding(random.nextInt(3, Math.min(85, (chunks / scale) * 3) + 1));
  }

  public static CubeSettings legacy(long seed, SystemChart body, int scale) {
    if (scale < 1 || scale > 4) throw new IllegalArgumentException("Scale outside 1..4");
    var order = new ArrayList<>(Arrays.asList(CENTRES));
    Collections.shuffle(order, new Random(seed ^ 0x43aac0ecab29f652L));
    var r = new SplittableRandom(seed ^ body.salt ^ 0xbfd72ee78179d431L);
    int[] c = order.get(body.ordinal());
    int t = c[0] + r.nextInt(-13, 14),
        h = c[1] + r.nextInt(-17, 18),
        l = c[2] + r.nextInt(-9, 13),
        size = scale * 8 * r.nextInt(10, 29);
    if (body == SystemChart.HOME) {
      l = Math.max(10, l);
      t = t * 2 / 3;
      h = h * 2 / 3;
    }
    var s =
        CubeSettings.DEFAULT
            .withDiameterChunks(size)
            .withExtraItemSources(true)
            .withEdgeRounding(r.nextInt(9, 89))
            .withTemperature(t)
            .withHumidity(h)
            .withLand(l)
            .withClimate(
                r.nextInt(4) == 0 ? CubeSettings.ClimateMode.EVEN : CubeSettings.ClimateMode.POLES);
    return body == SystemChart.HOME || r.nextInt(5) == 0 ? s : regional(s, r.nextLong());
  }

  public static CubeSettings regional(CubeSettings s, long seed) {
    var r = new SplittableRandom(seed);
    var faces = new EnumMap<Direction, List<ResourceKey<Biome>>>(Direction.class);
    int wetSide = r.nextInt(4);
    for (Direction face : Direction.values()) {
      int lat =
          s.climate() == CubeSettings.ClimateMode.POLES
              ? (face.getAxis() == Direction.Axis.Y ? -22 : 9)
              : 0;
      int t = s.temperature() + lat + r.nextInt(-14, 15),
          h =
              s.humidity()
                  + (int) (21 * Math.sin((face.ordinal() + wetSide) * Math.PI / 2))
                  + r.nextInt(-9, 10);
      var set = new LinkedHashSet<String>();
      add(set, zone(s.temperature(), s.humidity()));
      add(set, zone(t, h));
      add(set, zone(t - 19, h + 14));
      add(
          set,
          t < -22
              ? "frozen_peaks jagged_peaks snowy_slopes"
              : t > 32
                  ? "stony_peaks windswept_savanna"
                  : "meadow windswept_hills windswept_forest");
      if (h > 12 && t > 18) add(set, "mangrove_swamp bamboo_jungle");
      if (h > 8 && t >= -18 && t < 24)
        add(
            set,
            r.nextBoolean() ? "cherry_grove flower_forest" : "pale_garden old_growth_birch_forest");
      if (s.land() < 0 && r.nextInt(4) == 0) add(set, "mushroom_fields");
      faces.put(
          face,
          set.stream()
              .map(k -> ResourceKey.create(Registries.BIOME, Identifier.withDefaultNamespace(k)))
              .toList());
    }
    return s.withFaceBiomes(faces);
  }

  private static void add(Set<String> set, String names) {
    Collections.addAll(set, names.split(" "));
  }

  private static String zone(int t, int h) {
    if (t < -35) return h < 5 ? "ice_spikes snowy_plains grove" : "snowy_taiga snowy_plains grove";
    if (t < -14)
      return h < 0
          ? "taiga windswept_gravelly_hills snowy_plains"
          : "old_growth_spruce_taiga old_growth_pine_taiga taiga";
    if (t > 27)
      return h < -18
          ? "badlands eroded_badlands desert wooded_badlands"
          : h < 13 ? "savanna_plateau savanna desert" : "jungle bamboo_jungle sparse_jungle";
    if (h > 32) return "swamp dark_forest birch_forest forest";
    if (h < -14) return "plains sunflower_plains savanna meadow";
    return "plains forest birch_forest flower_forest";
  }

  public static String climate(CubeSettings s) {
    String zone =
        s.temperature() < -32
            ? "Glacial"
            : s.temperature() < -11
                ? "Boreal"
                : s.temperature() > 27 ? s.humidity() > 8 ? "Tropical" : "Arid" : "Temperate";
    return zone
        + " "
        + (s.land() < -10
            ? "islands"
            : s.land() < 9 ? "coasts" : s.land() > 37 ? "highlands" : "wilds");
  }
}
