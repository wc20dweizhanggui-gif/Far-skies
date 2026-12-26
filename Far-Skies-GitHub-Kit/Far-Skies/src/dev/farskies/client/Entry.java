package dev.farskies.client;

import java.util.SplittableRandom;

/**
 * A perspective ray camera aims at the landing coordinates on the chosen cube face. The same
 * pure-Java renderer drives the in-game texture and the offline preview.
 */
public final class Entry {
  public static final int W = 432, H = 182;
  private static final int N = 256;
  private final float[] field = new float[N * N];
  private final int[] stars = new int[W * H], image = new int[W * H];
  private final int face, tone;
  private final double goalU, goalV;
  private final boolean flipped, airless;
  private byte[] samples;
  private double mappedAt;
  private int frame = -1;
  private static final int[][] BASIS = {
    {1, 0, 0, 0, 1, 0, 0, 0, 1},
    {0, 1, 0, -1, 0, 0, 0, 0, 1},
    {-1, 0, 0, 0, -1, 0, 0, 0, 1},
    {0, -1, 0, 1, 0, 0, 0, 0, 1},
    {1, 0, 0, 0, 0, -1, 0, 1, 0},
    {1, 0, 0, 0, 0, 1, 0, -1, 0}
  };

  public Entry(long seed, int face, int tint, double u, double v) {
    this(seed, face, tint, u, v, false);
  }

  public Entry(long seed, int face, int tint, double u, double v, boolean airless) {
    this.airless = airless;
    var r = new SplittableRandom(seed);
    this.face = face;
    tone = tint;
    goalU = u;
    goalV = v;
    flipped = r.nextBoolean();
    for (int i = 0; i < field.length; i++) field[i] = r.nextFloat();
    for (int y = 0; y < H; y++)
      for (int x = 0; x < W; x++) {
        double q = fbm(x * .014, y * .019),
            w = (y + Math.sin(x * .018) * 29 + x * .22 - H * .8) / H;
        double fog = q * q * q / (1 + 26 * w * w);
        double c = (x - 350) * (x - 350) + (y - 43) * (y - 43);
        double light = 65 / (c + 63.) + 270 / (c + 1900.);
        double s = r.nextDouble() < .009 ? r.nextDouble() * 185 : 0;
        stars[y * W + x] =
            rgb(
                3 + fog * 78 + s + light * 380,
                6 + fog * 118 + s + light * 227,
                17 + fog * 195 + s + light * 140);
      }
  }

  private static double ease(double t) {
    t = Math.clamp(t, 0, 1);
    return t * t * (3 - 2 * t);
  }

  private static double lerp(double a, double b, double t) {
    return a + (b - a) * t;
  }

  private double noise(double x, double y) {
    int i = (int) Math.floor(x), j = (int) Math.floor(y);
    double a = ease(x - i), b = ease(y - j);
    int u = i & 255, v = (i + 1) & 255, k = (j & 255) << 8, l = ((j + 1) & 255) << 8;
    return lerp(lerp(field[k + u], field[k + v], a), lerp(field[l + u], field[l + v], a), b);
  }

  private double fbm(double x, double y) {
    return .59 * noise(x, y)
        + .26 * noise(-y * 2.11, x * 2.11)
        + .11 * noise(x * 5, y * 5)
        + .04 * noise(y * 12, x * 12);
  }

  private static int clip(double c) {
    return c < 0 ? 0 : c >= 255 ? 255 : (int) c;
  }

  private static int rgb(double r, double g, double b) {
    return 0xff000000 | clip(r) << 16 | clip(g) << 8 | clip(b);
  }

  private static int mix(int a, int b, double k) {
    return rgb(
        lerp(a >> 16 & 255, b >> 16 & 255, k),
        lerp(a >> 8 & 255, b >> 8 & 255, k),
        lerp(a & 255, b & 255, k));
  }

  private int sample(int f, int x, int z) {
    int i = ((f * 32 + x) * 32 + z) * 6 + 2;
    return (samples[i] & 255) << 16 | (samples[i + 1] & 255) << 8 | samples[i + 2] & 255;
  }

  private int surface(int f, double u, double v, double k) {
    double x = Math.clamp(15.5 + u * 16, 0, 30.999), z = Math.clamp(15.5 + v * 16, 0, 30.999);
    int i = (int) x, j = (int) z;
    int c = 0;
    if (k > 0) {
      c =
          mix(
              mix(sample(f, i, j), sample(f, i + 1, j), ease(x - i)),
              mix(sample(f, i, j + 1), sample(f, i + 1, j + 1), ease(x - i)),
              ease(z - j));
    }
    if (k < 1) {
      double rock = fbm(x * .24, f * 9 + z * .24);
      int base = mix(0x184870, tone, ease((rock - .36) * 5.5));
      c = mix(base, c, k);
    }
    return c;
  }

  public int[] render(double time, byte[] map) {
    int id = (int) (Math.min(7.25, time) * 24);
    if (id == frame) return image;
    frame = id;
    double t = id / 24.;
    if (map != null && map.length == 36 * 32 * 32 && samples == null) {
      samples = map;
      mappedAt = t;
    }
    double blend = samples == null ? 0 : ease((t - mappedAt) * 1.55);
    double move = ease((t - .15) / 6.9);
    double yaw = (flipped ? -1 : 1) * (.81 - .74 * ease(t / 5.65));
    double tilt = .51 - .475 * ease(t / 5.7);
    double sy = Math.sin(yaw), cy = Math.cos(yaw), sp = Math.sin(tilt), cp = Math.cos(tilt);
    double height = 13.0 * Math.exp(-5.52 * move);
    double tx = goalU * ease((t - 1) / 4.2), tz = goalV * ease((t - 1) / 4.2);
    double ox = tx + sy * cp * height, oy = 1 + cy * cp * height, oz = tz + sp * height;
    double roll = (flipped ? -1 : 1) * (.125 * Math.sin(t * 1.04) - .125) * (1 - move);
    double sr = Math.sin(roll), cr = Math.cos(roll);
    double reveal = ease((t - .06) * 1.2),
        entry = ease((t - 5.28) * .91),
        white = ease((t - 6.54) * 1.75);
    var m = BASIS[face];
    double sunlight = Math.max(0, Math.sin(t * 1.3));
    for (int y = 0; y < H; y++)
      for (int x = 0; x < W; x++) {
        double px = (x - W * .5 + (1 - move) * 45) / 196., py = (y - H * .5) / 196.;
        double u = px * cr + py * sr, v = py * cr - px * sr;
        double dx = -sy * cp + cy * u - sy * sp * v,
            dy = -cy * cp - sy * u - cy * sp * v,
            dz = -sp + cp * v;
        double xn = ((dx > 0 ? -1 : 1) - ox) / dx, xf = ((dx > 0 ? 1 : -1) - ox) / dx;
        double yn = ((dy > 0 ? -1 : 1) - oy) / dy, yf = ((dy > 0 ? 1 : -1) - oy) / dy;
        double zn = ((dz > 0 ? -1 : 1) - oz) / dz, zf = ((dz > 0 ? 1 : -1) - oz) / dz;
        double near = Math.max(xn, Math.max(yn, zn)), far = Math.min(xf, Math.min(yf, zf));
        int c = stars[y * W + (x + ((int) (t * 3))) % W];
        if (near < far && near > 0) {
          double a = ox + dx * near, b = oy + dy * near, d = oz + dz * near;
          double X = m[0] * a + m[1] * b + m[2] * d,
              Y = m[3] * a + m[4] * b + m[5] * d,
              Z = m[6] * a + m[7] * b + m[8] * d;
          int f =
              Math.abs(Y) >= Math.max(Math.abs(X), Math.abs(Z))
                  ? (Y >= 0 ? 0 : 2)
                  : Math.abs(X) >= Math.abs(Z) ? (X >= 0 ? 1 : 3) : (Z >= 0 ? 4 : 5);
          var r = BASIS[f];
          double U = r[0] * X + r[3] * Y + r[6] * Z, V = r[2] * X + r[5] * Y + r[8] * Z;
          double fine = fbm(U * 44 + f * 23, V * 44);
          int land = surface(f, U + .024 * (fine - .5), V + .028 * (fine - .5), blend);
          double cloud = airless ? 0 : fbm(U * 3.7 + f * 11 + t * .032, V * 8.3 + fine * .38);
          double shadow =
              near == yn ? .89 + .19 * a - .16 * d : near == xn ? (flipped ? .26 : .65) : .37;
          shadow *= .80 + .41 * fine;
          double rim = Math.max(Math.abs(U), Math.abs(V));
          double air =
              airless
                  ? .08 * ease((rim - .94) * 17)
                  : .045 + .56 * ease((rim - .89) * 9.1) + .17 * entry;
          double mist = ease((cloud - .537) * 5.3) * .82;
          int lit = mix(land, 0xeefaff, mist);
          int ground =
              rgb(
                  ((lit >> 16) & 255) * shadow + 7,
                  ((lit >> 8) & 255) * shadow + 8,
                  (lit & 255) * shadow + 17);
          int disc = mix(ground, 0x91dafa, air);
          c = mix(c, disc, reveal);
        } else if (near >= far && far > 0) {
          double glow = Math.max(0, 1 - (near - far) * 1.22);
          c = mix(c, airless ? tone : 0x77caff, reveal * glow * glow * (airless ? .14 : .78));
        }
        if (!airless && entry > 0) {
          double q =
              fbm(
                  (x - W * .5) * .017 * (1.91 - entry) + t * .36,
                  (y - H * .5) * .024 * (1.93 - entry) + t * .71);
          double veil = ease((q + entry * .45 - .71) * 2.5);
          c = mix(c, mix(0xabcce9, 0xfff3d9, q), (.20 + .74 * veil) * entry);
        }
        if (white > 0) c = mix(c, 0xe6f1fa, white);
        double edge = Math.max(0, 1 - .154 * (px * px + py * py) * (1 - white));
        double flare =
            1
                / (1 + Math.abs(y - 43) * 2.4)
                * Math.max(0, 1 - .005 * Math.abs(x - 350))
                * sunlight
                * (1 - ease((t - 2.22) * 1.6));
        image[y * W + x] =
            rgb(
                (c >> 16 & 255) * edge + 130 * flare,
                (c >> 8 & 255) * edge + 95 * flare,
                (c & 255) * edge + 52 * flare);
      }
    return image;
  }
}
