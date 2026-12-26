package dev.farskies;

import dev.cubism.worldgen.*;
import dev.farskies.mixin.*;
import java.io.*;
import java.nio.file.*;
import java.util.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.*;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.dimension.*;
import net.minecraft.world.level.levelgen.NoiseBasedChunkGenerator;
import net.minecraft.world.level.storage.*;
import org.slf4j.LoggerFactory;

/**
 * Uncharted planets are pure functions of the seed and their persistent positive address. Each
 * lives in its own region directory. The server keeps only a few dimensions open at a time.
 */
public final class Galaxy {
  public static final ResourceKey<DimensionType> TYPE = type("galaxy"), EDITED = type("edited");

  static ResourceKey<DimensionType> type(String key) {
    return ResourceKey.create(
        Registries.DIMENSION_TYPE,
        Identifier.fromNamespaceAndPath("cubism", "cube_overworld_" + key));
  }

  private static final String[] PREFIX = {
    "Ael", "Kel", "Ori", "Tal", "Myr", "Iri", "Ves", "Thal", "Sol", "Pha", "Ar", "Lys", "Eos",
    "Kyr", "Una", "Cer", "Vio", "Nim", "Dal", "Noct"
  };
  private static final String[] CORE = {"a", "e", "i", "o", "u", "ia", "ai", "eo", "au", "ei"};
  private static final String[] END = {
    "ria", "dor", "ven", "lia", "this", "ra", "mere", "nis", "lux", "os", "car", "th", "ne", "den",
    "re", "dra", "nar", "ris", "mar", "on"
  };
  private static final Map<MinecraftServer, Galaxy> LIVE = new IdentityHashMap<>();
  private final LinkedHashMap<Long, ServerLevel> active = new LinkedHashMap<>(8, .75f, true);
  private final MinecraftServer server;
  private final Properties log = new Properties();
  private final Path file;
  private long found;
  private final long legacyThrough;
  private boolean dirty;

  private Galaxy(MinecraftServer s) {
    server = s;
    file = s.getWorldPath(LevelResource.ROOT).resolve("data/farskies/voyages.properties");
    if (Files.exists(file))
      try (var in = Files.newInputStream(file)) {
        log.load(in);
      } catch (IOException x) {
        throw new UncheckedIOException(x);
      }
    found = Math.max(0, Long.parseLong(log.getProperty("count", "0")));
    // Pin old addresses once. A cancelled 1.3 jump may already have generated the next region.
    String stored = log.getProperty("classicThrough");
    if (stored != null) legacyThrough = Math.max(0, Long.parseLong(stored));
    else {
      // Old builds serialized the then-default true even if the rule was never touched.
      // Update just this one rule once. A later operator choice is preserved on every reload.
      if (Files.isRegularFile(file)) s.overworld().getGameRules().set(Expedition.SURVEY, false, s);
      var disk =
          s.getWorldPath(LevelResource.ROOT).resolve("dimensions/farskies/star/" + (found + 1));
      legacyThrough = found + (Files.isDirectory(disk) ? 1 : 0);
      put("classicThrough", Long.toString(legacyThrough));
      flush();
    }
  }

  public static boolean is(MinecraftServer s) {
    return s.overworld() != null && s.overworld().dimensionTypeRegistration().is(TYPE);
  }

  public static long number(Level l) {
    var id = l.dimension().identifier();
    if (!id.getNamespace().equals("farskies") || !id.getPath().startsWith("star/")) return 0;
    try {
      return Math.max(0, Long.parseLong(id.getPath().substring(5)));
    } catch (NumberFormatException ignored) {
      return 0;
    }
  }

  public static long seed(long world, long n) {
    if (n == 0) return world;
    long x = world + n * 0x9e3779b97f4a7c15L;
    x = (x ^ (x >>> 30)) * 0xbf58476d1ce4e5b9L;
    x = (x ^ (x >>> 27)) * 0x94d049bb133111ebL;
    return x ^ (x >>> 31);
  }

  // One randomly positioned bare world per group of four new signals. Count habitat
  // worlds independently to preserve the shuffled nine-environment progression.
  public static int rockSlot(long world, long sector) {
    return (int) (RockProfile.mix(world + sector * 0x5798e67321aacde1L) + 2) & 3;
  }

  public static long climaticIndex(long world, long n, long through) {
    if (n <= through) return n;
    long i = n - through - 1, sector = i / 4;
    int slot = (int) (i % 4), rock = rockSlot(world, sector);
    return slot == rock ? -1 : n - sector - (slot > rock ? 1 : 0);
  }

  public static CubeSettings settings(long world, long n) {
    return settings(world, n, 0);
  }

  public static CubeSettings settings(long world, long n, long through) {
    var cfg = classic(world, n);
    if (climaticIndex(world, n, through) >= 0) return cfg;
    long k = seed(world, n);
    return cfg.withDiameterChunks(4 + ((int) (k + 2) & 3))
        .withEdgeRounding(3 + (int) ((k >>> 8) & 7))
        .withTemperature((int) ((k >>> 16) & 3) * 50 - 75)
        .withFaceBiomes(Map.of())
        .withExtraItemSources(false);
  }

  public static CubeSettings classic(long world, long n) {
    if (n == 0) return Genesis.roll(world, SystemChart.HOME, 1);
    long k = seed(world, n);
    var r = new SplittableRandom(k);
    int scale = r.nextInt(20);
    var cfg = Genesis.roll(k, SystemChart.MOSAIC, scale == 0 ? 4 : scale <= 4 ? 2 : 1);
    return cfg.withLand(Math.clamp(cfg.land() + r.nextInt(-10, 22), -65, 85));
  }

  public static Ecology.Kind family(MinecraftServer s, long world, long n) {
    long index = climaticIndex(world, n, of(s).legacyThrough);
    return index <= 0 ? Ecology.Kind.NATIVE : Ecology.remote(world, index);
  }

  static String name(long world, long n) {
    if (n == 0) return "Hearth";
    var r = new SplittableRandom(seed(world, n) ^ 0x42ac63b7f0ac6571L);
    return PREFIX[r.nextInt(PREFIX.length)]
        + CORE[r.nextInt(CORE.length)]
        + END[r.nextInt(END.length)];
  }

  static String title(ServerLevel l) {
    return number(l) > 0
        ? name(l.getServer().overworld().getSeed(), number(l))
        : SystemChart.at(l).name;
  }

  static Galaxy of(MinecraftServer s) {
    return LIVE.computeIfAbsent(s, Galaxy::new);
  }

  static void boot(MinecraftServer s) {
    if (!is(s)) return;
    var g = of(s);
    // Install saved player dimensions before the login code resolves respawn keys.
    for (String key : g.log.stringPropertyNames())
      if (key.startsWith("pilot.")) {
        long n = Long.parseLong(g.log.getProperty(key));
        if (n > 0 && n <= g.found) g.open(n);
      }
  }

  private void flush() {
    if (!dirty) return;
    try {
      Files.createDirectories(file.getParent());
      var tmp = file.resolveSibling("voyages.tmp");
      try (var out = Files.newOutputStream(tmp)) {
        log.store(out, "Far Skies | Discovery log");
      }
      try {
        Files.move(tmp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
      } catch (AtomicMoveNotSupportedException x) {
        Files.move(tmp, file, StandardCopyOption.REPLACE_EXISTING);
      }
      dirty = false;
    } catch (IOException e) {
      LoggerFactory.getLogger("farskies").error("Cannot save the galaxy log", e);
    }
  }

  static void close(MinecraftServer s) {
    var g = LIVE.remove(s);
    if (g != null) g.flush();
  }

  void put(String key, String value) {
    if (!value.equals(log.setProperty(key, value))) dirty = true;
  }

  String site(ServerPlayer p, long n) {
    return "site." + p.getUUID() + "." + n;
  }

  String last(ServerPlayer p, long n) {
    return log.getProperty(site(p, n), "");
  }

  void arrived(ServerPlayer p) {
    long n = number(p.level());
    if (n > found) {
      found = n;
      put("count", "" + n);
    }
    put("pilot." + p.getUUID(), "" + n);
    flush();
  }

  String survey(ServerPlayer p, long n) {
    return "survey." + p.getUUID() + "." + n;
  }

  List<String> samples(ServerPlayer p, long n) {
    return Arrays.stream(log.getProperty(survey(p, n), "").split(","))
        .filter(a -> !a.isEmpty())
        .toList();
  }

  int count(ServerPlayer p, long n) {
    return (int)
        Arrays.stream(log.getProperty(survey(p, n), "").split(","))
            .filter(a -> !a.isEmpty())
            .count();
  }

  boolean scan(ServerPlayer p, long n, String biome) {
    var k = survey(p, n);
    String prev = log.getProperty(k, "");
    if (Arrays.asList(prev.split(",")).contains(biome)) return false;
    put(k, prev.isEmpty() ? biome : prev + "," + biome);
    flush();
    return true;
  }

  long frontier() {
    return found + 1;
  }

  private ServerLevel open(long n) {
    if (n == 0) return server.overworld();
    if (n < 0 || n > frontier()) throw new IllegalArgumentException("Outside known space");
    if (active.containsKey(n)) return active.get(n);
    var key = ResourceKey.create(Registries.DIMENSION, SystemChart.ident("star/" + n));
    var a = (ServerAccess) server;
    if (a.farskies$levels().containsKey(key)) throw new IllegalStateException("Duplicate star key");
    var home = server.overworld();
    var old = (NoiseBasedChunkGenerator) home.getChunkSource().getGenerator();
    // The biome source owns its climate adapter, so it must be private to the planet.
    var source =
        MultiNoiseBiomeSource.createFromList(
            ((CubeClimate.Source) old.getBiomeSource()).cubism$parameters());
    var gen = new NoiseBasedChunkGenerator(source, old.generatorSettings());
    ((CubeSettings.Holder) (Object) gen)
        .cubism$setSettings(settings(home.getSeed(), n, legacyThrough));
    var data = server.getWorldData();
    var l =
        new ServerLevel(
            server,
            a.farskies$executor(),
            a.farskies$storage(),
            new DerivedLevelData(data, data.overworldData()),
            key,
            new LevelStem(home.dimensionTypeRegistration(), gen),
            List.of(),
            false);
    l.getWorldBorder().setAbsoluteMaxSize(server.getAbsoluteMaxWorldSize());
    server.getPlayerList().addWorldborderListener(l);
    a.farskies$levels().put(key, l);
    active.put(n, l);
    return l;
  }

  ServerLevel destination(long n) {
    return n >= 0 && n <= frontier() ? open(n) : null;
  }

  void maintain() {
    if (server.getTickCount() % 100 != 0) return;
    flush();
    if (active.size() <= 3) return;
    var it = active.entrySet().iterator();
    while (it.hasNext()) {
      var e = it.next();
      var l = e.getValue();
      if (!l.players().isEmpty() || Flight.inUse(l) || !PlanetMap.idle(l)) continue;
      if (l.getChunkSource().getLoadedChunksCount() > 0) continue;
      try {
        l.save(null, true, false);
        l.close();
        ((ServerAccess) server).farskies$levels().remove(l.dimension(), l);
        SeamAccess.farskies$shapes().remove(l.dimension());
        PlanetMap.forget(l);
        it.remove();
      } catch (IOException ex) {
        LoggerFactory.getLogger("farskies").warn("Could not close an inactive planet", ex);
      }
      break;
    }
  }

  void chart(ServerPlayer p, long page) {
    long maxPage = Math.max(0, (found - 1) / 4);
    page = Math.clamp(page, 0, maxPage);
    long seed = server.overworld().getSeed();
    var data = new StringJoiner("|");
    data.add(page + ";" + maxPage + ";" + frontier() + ";" + number(p.level()));
    for (int i = 0; i < 5; i++) {
      long n = i == 0 ? 0 : found - 4 * page - (i - 1);
      if (n <= 0 && i != 0) {
        data.add("-");
        continue;
      }
      var cfg = settings(seed, n, legacyThrough);
      boolean rock = cfg.diameterChunks() < 8;
      int style = RockProfile.style(cfg.temperature());
      var family = family(server, seed, n);
      data.add(
          n
              + ";"
              + name(seed, n)
              + ";"
              + (cfg.diameterChunks() * 16)
              + ";"
              + (rock ? "Sparse ores" : Genesis.climate(cfg))
              + ";"
              + (rock ? RockProfile.STYLES[style] : family.label)
              + ";"
              + count(p, n)
              + ";"
              + (rock ? RockProfile.TINT[style] : family.rgb));
    }
    Radio.send(p, Radio.GALAXY, data.toString());
  }

  static void maintain(MinecraftServer s) {
    var g = LIVE.get(s);
    if (g != null) g.maintain();
  }
}
