package dev.farskies;

import java.util.SplittableRandom;

/** Independent of registries so the map, terrain and survey bearings can share one surface. */
public final class RockProfile {
  public static final String[] STYLES = {
    "Slate wastes", "Basalt caldera", "Chalk escarpment", "Rust ridges"
  };
  public static final int[] TINT = {0x939ba6, 0x736d81, 0xc8bda2, 0xc4704e};
  public static final String[] METALS = {"Copper", "Coal", "Iron", "Lapis", "Redstone", "Gold"};
  public static final String[] SIDES = {"Up", "East", "Down", "West", "South", "North"};

  public record Site(int x, int z, int metal, int depth, long key) {}

  private record Bowl(double x, double z, double radius, double depth) {}

  private final Site[][] seams = new Site[6][];
  private final Bowl[][] craters = new Bowl[6][];
  private final long[] salts = new long[6];
  private final double relief, edge;
  public final int radius, style;
  public final long seed;

  public static int style(int heat) {
    return Math.clamp((heat + 100) * 4 / 201, 0, 3);
  }

  public RockProfile(long seed, int radius, int heat, int dry, int land, int round) {
    this.seed = seed;
    this.radius = radius;
    style = style(heat);
    relief = 3.7 + land * .023;
    edge = Math.clamp(round, 2, radius / 2);
    for (int f = 0; f < 6; f++) {
      var r = new SplittableRandom(mix(seed + 0xf237b24ffadL * (1 + f)));
      salts[f] = r.nextLong();
      craters[f] = new Bowl[Math.clamp(3 + (dry / 32), 1, 6)];
      for (int j = 0; j < craters[f].length; j++) {
        double size = radius * (j == 0 ? r.nextDouble(.24, .43) : r.nextDouble(.10, .24));
        double span = radius - size - 5;
        craters[f][j] =
            new Bowl(
                r.nextDouble(-span, span),
                r.nextDouble(-span, span),
                size,
                size * r.nextDouble(.28, .49));
      }
      int cells = radius >= 48 ? 3 : 2;
      seams[f] = new Site[cells * cells];
      double step = (radius - 11) * 2.0 / cells;
      for (int j = 0; j < seams[f].length; j++) {
        int u = (int) Math.round(11 - radius + step * (j % cells + r.nextDouble(.13, .87)));
        int v = (int) Math.round(11 - radius + step * (j / cells + r.nextDouble(.13, .87)));
        int roll = r.nextInt(100);
        int id = roll < 30 ? 0 : roll < 54 ? 1 : roll < 76 ? 2 : roll < 88 ? 3 : roll < 96 ? 4 : 5;
        if (j == 0) id = Math.floorMod(f + (int) seed, 4);
        seams[f][j] = new Site(u, v, id, j == 0 ? 0 : r.nextInt(0, 4), r.nextLong());
      }
    }
  }

  public static long mix(long x) {
    x = (x ^ (x >>> 30)) * 0xbf58476d1ce4e5b9L;
    x = (x ^ (x >>> 27)) * 0x94d049bb133111ebL;
    return x ^ (x >>> 31);
  }

  private double point(int f, int x, int z) {
    return (mix(salts[f] + 0x93270d45L * x + 0x68e31da4L * z) >>> 11) * 0x1p-53;
  }

  private static double smooth(double t) {
    return t * t * (3 - 2 * t);
  }

  private double noise(int f, double x, double z) {
    int i = (int) Math.floor(x), j = (int) Math.floor(z);
    double u = smooth(x - i), v = smooth(z - j);
    return (1 - v) * ((1 - u) * point(f, i, j) + u * point(f, i + 1, j))
        + v * ((1 - u) * point(f, i, j + 1) + u * point(f, i + 1, j + 1));
  }

  // Ease the relief into the common rim shared by each pair of adjacent faces.
  public int height(int f, int x, int z) {
    double border = radius - Math.max(Math.abs(x), Math.abs(z));
    if (border <= 1) return 63;
    double ripple = noise(f, x * .048, z * .048) - .5;
    double h = (2.1 * ripple + noise(f, x * .117, z * .117) - .43) * relief;
    h += 1.6 * (noise(f, x * .32, z * .32) - .5);
    if (style == 1) h += Math.abs(ripple) * 5;
    if (style == 2) h = Math.floor(h * .5) * 2;
    if (style == 3) h += Math.sin(.27 * x + .13 * z + ripple) * 1.9;
    for (Bowl b : craters[f]) {
      double dx = x - b.x, dz = z - b.z;
      double t = Math.sqrt(dx * dx + dz * dz) / b.radius;
      if (t < 1) h -= b.depth * (1 - t * t);
      if (t > .7 && t < 1.3) h += b.depth * .34 * (1 - Math.abs(1 - t) / .30);
    }
    double fade = smooth(Math.min(1, (border - 1) / (edge + 5)));
    return 63 + (int) Math.round(fade * Math.clamp(h, Math.max(-9, 3 - border), 10));
  }

  public int band(int f, int x, int z, int y) {
    long m = mix(salts[f] + x * 0x34a513L + z * 0x17e9L);
    return Math.floorMod(
        y
            + (int)
                Math.round(2.4 * Math.sin(x * .135 + f) + 1.9 * Math.cos(z * .144) + .8 * (m & 1)),
        11);
  }

  public int color(int f, int x, int z, int y) {
    int rgb = TINT[style], b = band(f, x, z, y);
    double k =
        Math.clamp(
            .94
                + (y - 63) * .042
                + (b < 2 ? -.16 : b == 8 ? .12 : 0)
                + .19 * (noise(f, x * .21, z * .21) - .5),
            .46,
            1.26);
    return ((int) ((rgb >> 16) * k) << 16)
        | ((int) ((rgb >> 8 & 255) * k) << 8)
        | (int) ((rgb & 255) * k);
  }

  public Site nearest(int f, int u, int z) {
    return nearest(f, u, z, p -> true);
  }

  public Site nearest(int f, int u, int z, java.util.function.Predicate<Site> accept) {
    Site closest = null;
    double best = Double.POSITIVE_INFINITY;
    for (Site p : seams[f]) {
      double dx = u - p.x, dz = z - p.z, d = dx * dx + dz * dz;
      if (d < best && accept.test(p)) {
        best = d;
        closest = p;
      }
    }
    return closest;
  }

  /** An irregular lens of a few blocks, with a guaranteed center beneath the survey marker. */
  public static int ore(Site p, int u, int z, int depth) {
    int a = u - p.x, b = z - p.z, c = depth - p.depth;
    if ((a | b | c) == 0) return p.metal;
    int d = a * a + b * b + c * c;
    if (d > 3) return -1;
    long h = mix(p.key + a * 43L + b * 503L + c * 1313L);
    return (h & 15) < (d == 1 ? 11 : d == 2 ? 4 : 1) ? p.metal : -1;
  }
}
