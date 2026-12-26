package qa;

import dev.cubism.worldgen.CubeSettings;
import dev.farskies.*;
import java.util.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.MinecraftServer;

public final class Profiles {
  public static void check(MinecraftServer server) {
    var biomes = server.registryAccess().lookupOrThrow(Registries.BIOME);
    Set<String> unique = new HashSet<>();
    int rolled = 0, regional = 0;
    for (long seed = -128; seed < 128; seed++) {
      Set<Long> salts = new HashSet<>();
      for (var b : SystemChart.ALL) {
        var s = Genesis.roll(seed, b, 1);
        if (!salts.add(seed ^ b.salt)) throw new AssertionError("Shared noise");
        if (s.diameterChunks() < 8
            || s.diameterChunks() > 64
            || s.pregen() != CubeSettings.Pregen.OFF
            || s.edgeRounding() < 2
            || s.edgeRounding() > 96) throw new AssertionError("Geometry");
        for (int i = 1; i <= 4; i++)
          if (!s.withDiameterChunks(s.diameterChunks() * i).equals(Genesis.roll(seed, b, i)))
            throw new AssertionError("Scale or repeatability");
        if (Math.abs(s.temperature()) > 100
            || Math.abs(s.humidity()) > 100
            || Math.abs(s.land()) > 100) throw new AssertionError("Climate");
        if (!s.faceBiomes().isEmpty()) {
          if (s.faceBiomes().size() != 6) throw new AssertionError("Face count");
          for (var f : s.faceBiomes().values()) {
            if (f.isEmpty()) throw new AssertionError("Empty region");
            for (var k : f) biomes.getOrThrow(k);
          }
          regional++;
        }
        rolled++;
        unique.add(s.toString());
      }
    }
    var widths = new HashSet<Integer>();
    var families = new HashSet<Ecology.Kind>();
    int rocky = 0;
    var uniqueSeeds = new HashSet<Long>();
    for (long index = 1; index <= 900; index++) {
      var cfg = Galaxy.settings(731096432L, index);
      if (!cfg.equals(Galaxy.settings(731096432L, index)))
        throw new AssertionError("Unstable address");
      if (!uniqueSeeds.add(Galaxy.seed(731096432L, index)))
        throw new AssertionError("Repeated seed");
      widths.add(cfg.diameterChunks() * 16);
      long habitat = Galaxy.climaticIndex(731096432L, index, 0);
      if (!Galaxy.settings(731096432L, index, 900).equals(Galaxy.classic(731096432L, index)))
        throw new AssertionError("Changed legacy address");
      if (cfg.diameterChunks() < 8) {
        if (habitat != -1 || !cfg.faceBiomes().isEmpty())
          throw new AssertionError("Unwanted region");
        rocky++;
        var ops = com.mojang.serialization.JsonOps.INSTANCE;
        var encoded = CubeSettings.CODEC.encodeStart(ops, cfg).getOrThrow();
        var saved = CubeSettings.CODEC.parse(ops, encoded).getOrThrow();
        if (!saved.equals(cfg)
            || dev.cubism.cube.SeamLayout.of(saved).radius != cfg.diameterChunks() * 8)
          throw new AssertionError("Settings round trip");
      } else {
        if (habitat != index - rocky) throw new AssertionError("Habitat count");
        families.add(Ecology.remote(731096432L, habitat));
      }
      if (index % 4 == 0 && rocky != index / 4) throw new AssertionError("Moon distribution");
      if (index % 12 == 0) {
        if (families.size() != 9) throw new AssertionError("Repeated ecology within sector");
        families.clear();
      }
    }
    if (Collections.min(widths) != 64
        || !widths.containsAll(List.of(64, 80, 96, 112))
        || rocky != 225
        || Collections.max(widths) > 4096) throw new AssertionError("Galaxy width");
    System.out.println(
        "TEST_GALAXY_OK rocky="
            + rocky
            + " distinct="
            + uniqueSeeds.size()
            + " smallest="
            + Collections.min(widths)
            + " largest="
            + Collections.max(widths));
    System.out.println(
        "TEST_GENERATOR_OK rolls="
            + rolled
            + " regional="
            + regional
            + " distinct="
            + unique.size());
  }
}
