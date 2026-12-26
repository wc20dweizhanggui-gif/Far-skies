import dev.farskies.RockProfile;
import java.util.*;

/** Geology checks run without a game or registries. */
public final class Rocks {
  public static void main(String[] args) {
    int faces = 0, seams = 0, exposed = 0;
    long samples = 0, ores = 0;
    Set<Integer> metals = new HashSet<>();
    for (int r : new int[] {32, 40, 48, 56})
      for (int i = 0; i < 16; i++) {
        int heat = (i % 4) * 50 - 75;
        long key = RockProfile.mix(123456L + i);
        var p = new RockProfile(key, r, heat, i * 13 - 98, i * 10 - 65, 3 + i % 8);
        var copy = new RockProfile(key, r, heat, i * 13 - 98, i * 10 - 65, 3 + i % 8);
        if (p.style != i % 4) throw new AssertionError("Rock type");
        for (int f = 0; f < 6; f++) {
          int low = 1000, high = -1, faceOre = 0;
          var sites = new HashSet<RockProfile.Site>();
          for (int x = 1 - r; x < r; x++)
            for (int z = 1 - r; z < r; z++) {
              int h = p.height(f, x, z), border = r - Math.max(Math.abs(x), Math.abs(z));
              if (h != copy.height(f, x, z) || h < 54 || h > 73 || (border == 1 && h != 63))
                throw new AssertionError("Rim or relief");
              low = Math.min(low, h);
              high = Math.max(high, h);
              var site = p.nearest(f, x, z);
              if (!site.equals(copy.nearest(f, x, z))) throw new AssertionError("Unstable site");
              sites.add(site);
              samples++;
              if (Math.abs(site.x() - x) > 1 || Math.abs(site.z() - z) > 1) continue;
              for (int depth = 0; depth <= 4; depth++) {
                int id = RockProfile.ore(site, x, z, depth);
                if (id >= 0) {
                  faceOre++;
                  metals.add(id);
                  if (depth == 0) exposed++;
                }
              }
            }
          if (high - low < 3
              || sites.size() != (r < 48 ? 4 : 9)
              || faceOre <= 0
              || faceOre > sites.size() * 20) throw new AssertionError("Distribution");
          if (p.nearest(f, 0, 0, s -> false) != null) throw new AssertionError("Empty prospect");
          for (var s : sites) {
            var center = p.nearest(f, s.x(), s.z());
            if (!s.equals(center)
                || RockProfile.ore(center, s.x(), s.z(), s.depth()) != s.metal()
                || s.depth() < 0
                || s.depth() > 3) throw new AssertionError("Missing marker");
            if (s.equals(p.nearest(f, s.x(), s.z(), q -> !q.equals(s))))
              throw new AssertionError("Depleted marker");
            int floor = 65 - r + Math.max(Math.abs(s.x()), Math.abs(s.z()));
            if (p.height(f, s.x(), s.z()) - s.depth() < floor)
              throw new AssertionError("Outside wedge");
          }
          faces++;
          seams += sites.size();
          ores += faceOre;
        }
      }
    if (metals.size() != 6 || ores * 50 > samples || exposed < faces)
      throw new AssertionError("Ore frequency");
    System.out.println(
        "TEST_ROCKS_OK faces="
            + faces
            + " seams="
            + seams
            + " columns="
            + samples
            + " ores="
            + ores
            + " surface="
            + exposed);
  }
}
