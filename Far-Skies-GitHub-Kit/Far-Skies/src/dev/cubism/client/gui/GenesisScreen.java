package dev.cubism.client.gui;

import dev.cubism.worldgen.*;
import dev.farskies.*;
import dev.farskies.client.Console;
import java.util.*;
import java.util.concurrent.*;
import java.util.function.*;
import net.minecraft.client.gui.*;
import net.minecraft.client.gui.screens.worldselection.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.dimension.LevelStem;
import net.minecraft.world.level.levelgen.*;

public final class GenesisScreen extends Console {
  private static final ExecutorService WORKER =
      Executors.newSingleThreadExecutor(
          Thread.ofPlatform().daemon(true).name("Far Skies preview").priority(3).factory());
  final CreateWorldScreen parent;
  final WorldCreationContext context;
  final CubeSettings[] worlds = new CubeSettings[6];
  final SplittableRandom dice = new SplittableRandom();
  int sel, delay, mid, scale = 1;
  long seed;
  volatile int task;
  String status = "";
  CubePreviewWidget preview;
  private int[] stoneColors;
  private static final int RES = 15;
  private static final String[] MINERAL = {"Slate", "Basalt", "Chalk", "Rust"};

  private void rocky(CubeSettings s) {
    int width = 4 + dice.nextInt(4);
    set(
        s.withDiameterChunks(width)
            .withFaceBiomes(Map.of())
            .withTemperature(-75 + 50 * dice.nextInt(4))
            .withLand(dice.nextInt(-70, 86))
            .withHumidity(32 * dice.nextInt(-2, 4))
            .withEdgeRounding(dice.nextInt(3, 11)));
  }

  private void rockPreview(RockProfile form) {
    stoneColors = new int[3 * RES * RES];
    for (int face = 0; face < 3; face++)
      for (int i = 0; i < RES; i++)
        for (int j = 0; j < RES; j++) {
          int f = face == 2 ? 4 : face;
          int u = (2 * i + 1) * form.radius / RES - form.radius,
              z = (2 * j + 1) * form.radius / RES - form.radius;
          if (face == 1) {
            int h = u;
            u = -z;
            z = h;
          } else if (face == 2) z = -z;
          int h = form.height(f, u, z), c = form.color(f, u, z, h);
          double k =
              (face == 0 ? 1.05 : face == 1 ? .62 : .84)
                  * Math.clamp(1 + .075 * (form.height(f, u - 1, z) - h), .70, 1.27);
          stoneColors[face * RES * RES + i * RES + j] =
              0xff000000
                  | (Math.min(255, (int) ((c >> 16) * k)) << 16)
                  | (Math.min(255, (int) (((c >> 8) & 255) * k)) << 8)
                  | Math.min(255, (int) ((c & 255) * k));
        }
  }

  private void drawRock(GuiGraphicsExtractor g) {
    var pose = g.pose();
    float cx = x + mid * .5f, top = y + 54;
    float a = Math.min(46, (mid - 26) * .48f), b = 22, h = 48;
    for (int k = 0; k < 3; k++) {
      pose.pushMatrix();
      org.joml.Matrix3x2f m =
          switch (k) {
            case 0 -> new org.joml.Matrix3x2f(a / RES, b / RES, -a / RES, b / RES, cx, top);
            case 1 -> new org.joml.Matrix3x2f(a / RES, -b / RES, 0, h / RES, cx, top + 2 * b);
            default -> new org.joml.Matrix3x2f(a / RES, b / RES, 0, h / RES, cx - a, top + b);
          };
      pose.mul(m);
      for (int i = 0; i < RES; i++)
        for (int j = 0; j < RES; j++)
          g.fill(i, j, i + 1, j + 1, stoneColors[k * RES * RES + i * RES + j]);
      pose.popMatrix();
    }
  }

  static ResourceKey<LevelStem> key(SystemChart b) {
    return ResourceKey.create(Registries.LEVEL_STEM, b.key.identifier());
  }

  public static boolean applies(WorldCreationContext c) {
    for (var b : SystemChart.ALL) if (c.selectedDimensions().get(key(b)).isEmpty()) return false;
    return true;
  }

  public GenesisScreen(CreateWorldScreen p, WorldCreationContext c) {
    super("Far Skies • Planet generator");
    parent = p;
    context = c;
    seed = c.options().seed();
    for (var b : SystemChart.ALL) {
      var stem = c.selectedDimensions().get(key(b)).orElseThrow();
      int mode = Genesis.auto(stem.type());
      scale = Math.max(mode, scale);
      worlds[b.ordinal()] =
          mode == 0 ? CubeSettings.of(stem.generator()) : Genesis.roll(seed, b, mode);
    }
  }

  void select(int i) {
    sel = (i + 6) % 6;
    rebuildWidgets();
  }

  void set(CubeSettings s) {
    if (sel != 0 && s.diameterChunks() < 8)
      s =
          s.withEdgeRounding(Math.min(s.edgeRounding(), s.diameterChunks() * 4))
              .withFaceBiomes(Map.of());
    worlds[sel] = s;
    rebuildWidgets();
  }

  void adjust(CubeSettings s) {
    set(s.faceBiomes().isEmpty() ? s : Genesis.regional(s, seed ^ SystemChart.ALL[sel].salt));
  }

  void rollAll() {
    seed = dice.nextLong();
    for (var b : SystemChart.ALL) worlds[b.ordinal()] = Genesis.roll(seed, b, scale);
    select(0);
  }

  protected void init() {
    panel(224);
    mid = Math.clamp(w * 43 / 100, 119, 175);
    key(
            w / 2 - 42,
            5,
            102,
            15,
            "Roll scale   /   " + scale + "x",
            () -> {
              scale = scale % 4 + 1;
              rebuildWidgets();
            })
        .tip(
            "For future rolls only. Each face will be "
                + (128 * scale)
                + " to "
                + (1024 * scale)
                + " blocks wide.");
    key(8, 25, 18, 16, "<", () -> select(sel - 1));
    key(mid - 25, 25, 18, 16, ">", () -> select(sel + 1));
    int side = Math.min(114, mid - 12);
    preview = new CubePreviewWidget();
    preview.setShowDirections(false);
    preview.setRectangle(side, side, x + (mid - side) / 2, y + 44);
    var s = worlds[sel];
    boolean bare = sel != 0 && s.diameterChunks() < 8;
    if (!bare) addRenderableWidget(preview);
    if (!bare) preview.setLayers(s.diameterChunks() * 8, 64, 128, 64, 128);
    key(
            8,
            175,
            mid - 15,
            17,
            "Roll planet",
            () -> set(Genesis.roll(dice.nextLong(), SystemChart.ALL[sel], scale)))
        .tip("Change this planet and keep the shared terrain seed.");
    int rw = w - mid - 9;
    row(
        26,
        "face width",
        i ->
            set(
                s.withDiameterChunks(
                    Math.clamp(
                        s.diameterChunks()
                            + i
                                * (s.diameterChunks() > 256
                                    ? 32
                                    : s.diameterChunks() > 64
                                        ? 8
                                        : s.diameterChunks() > 20 ? 4 : 1),
                        sel == 0 ? 8 : 4,
                        1024))));
    row(47, "rounding", i -> set(s.withEdgeRounding(Math.clamp(s.edgeRounding() + i * 4, 2, 96))));
    if (bare) {
      row(
          68,
          "stone type",
          i ->
              set(
                  s.withTemperature(
                      -75 + 50 * Math.floorMod(RockProfile.style(s.temperature()) + i, 4))));
      row(
          89,
          "impact count",
          i -> set(s.withHumidity(32 * Math.clamp(s.humidity() / 32 + i, -2, 3))));
      row(110, "relief", i -> set(s.withLand(bound(s.land() + i * 10))));
      key(mid, 133, rw, 17, "Roll rocky moon", () -> rocky(s))
          .tip("Shuffle the width, rocks and impact basins.");
      key(mid, 154, rw, 17, "Terrain  /  Barren", () -> set(s.withDiameterChunks(8)))
          .tip("Restore a 128-block open world. Smaller satellites have no climate zones.");
    } else {
      row(68, "heat", i -> adjust(s.withTemperature(bound(s.temperature() + i * 5))));
      row(89, "moisture", i -> adjust(s.withHumidity(bound(s.humidity() + i * 5))));
      row(110, "land", i -> adjust(s.withLand(bound(s.land() + i * 5))));
      boolean poles = s.climate() == CubeSettings.ClimateMode.POLES;
      key(
              mid,
              133,
              rw,
              17,
              poles ? "Climate   /   Polar" : "Climate   /   Even",
              () ->
                  adjust(
                      s.withClimate(
                          poles ? CubeSettings.ClimateMode.EVEN : CubeSettings.ClimateMode.POLES)))
          .tip("Polar adds a warm equator and colder poles.");
      boolean wild = s.faceBiomes().isEmpty();
      key(
              mid,
              154,
              rw,
              17,
              wild ? "Biomes   /   Open" : "Biomes   /   Regional",
              () -> {
                if (wild) set(Genesis.regional(s, seed ^ SystemChart.ALL[sel].salt));
                else if (sel != 0) rocky(s);
                else set(s.withFaceBiomes(Map.of()));
              })
          .tip(
              sel != 0
                  ? "Cycle through Open, Regional and Barren. Barren rolls a 64 to 112 block rocky"
                        + " moon."
                  : "Open uses the normal biome source. Regional varies the climate by face.");
    }
    key(mid, 175, rw, 17, "Roll entire system", this::rollAll)
        .tip("Replace the world seed and all six planet designs.");
    key(8, 199, mid - 15, 17, "Cancel", this::onClose);
    key(mid, 199, rw, 17, "Apply system", this::apply).bright();
    task++;
    if (bare) {
      delay = 0;
      var profile = RockTerrain.profile(s, seed ^ SystemChart.ALL[sel].salt);
      rockPreview(profile);
      status = "Sparse ore seams";
      return;
    }
    stoneColors = null;
    delay = 4;
    status = "Sampling biomes";
    preview.setPlaceholder(Component.literal("Mapping…"));
    preview.setLoading(true);
  }

  int bound(int i) {
    return Math.clamp(i, -100, 100);
  }

  String sign(int i) {
    return i > 0 ? "+" + i : "" + i;
  }

  void row(int top, String label, IntConsumer change) {
    key(mid, top, 17, 17, "-", () -> change.accept(-1)).tip("Decrease " + label);
    key(w - 26, top, 17, 17, "+", () -> change.accept(1)).tip("Increase " + label);
  }

  public void tick() {
    super.tick();
    if (delay <= 0 || --delay != 0) return;
    int ticket = task;
    var b = SystemChart.ALL[sel];
    var cfg = worlds[sel];
    var gen =
        (NoiseBasedChunkGenerator)
            context.selectedDimensions().get(key(b)).orElseThrow().generator();
    var noises = context.worldgenLoadContext().lookupOrThrow(Registries.NOISE);
    long terrain = seed ^ b.salt;
    WORKER.execute(
        () -> {
          if (task != ticket) return;
          try {
            var sampler =
                new CubeBiomeMap.Sampler(
                    noises,
                    gen.generatorSettings().value(),
                    (MultiNoiseBiomeSource) gen.getBiomeSource(),
                    cfg,
                    terrain);
            var map = sampler.sample(28, null, () -> task != ticket);
            if (map != null)
              minecraft.execute(
                  () -> {
                    if (task != ticket) return;
                    preview.setMap(map);
                    preview.setLoading(false);
                    status = map.present.size() + " biomes sampled";
                  });
          } catch (RuntimeException e) {
            minecraft.execute(
                () -> {
                  if (ticket == task) {
                    preview.setLoading(false);
                    status = "Preview unavailable";
                  }
                });
          }
        });
  }

  public void extractRenderState(GuiGraphicsExtractor g) {
    sky(g, 224, "PLANET WORKSHOP", "0" + (sel + 1) + " / 06");
    var b = SystemChart.ALL[sel];
    var s = worlds[sel];
    g.centeredText(font, b.name, x + mid / 2, y + 29, 0xff000000 | b.rgb);
    g.fill(x + 8, y + 43, x + mid - 7, y + 158, 0xff0f1e32);
    if (stoneColors != null) drawRock(g);
    g.centeredText(font, status, x + mid / 2, y + 161, MUTED);
    String[] labels = {"Face width", "Rounding", "Heat", "Moisture", "Land"};
    String[] values = {
      "" + (16 * s.diameterChunks()),
      "" + s.edgeRounding(),
      sign(s.temperature()),
      sign(s.humidity()),
      sign(s.land())
    };
    if (stoneColors != null) {
      labels[1] = "Edge";
      labels[2] = "Stone";
      labels[3] = "Craters";
      labels[4] = "Relief";
      values[2] = MINERAL[RockProfile.style(s.temperature())];
      values[3] = "" + Math.clamp(3 + s.humidity() / 32, 1, 6);
    }
    for (int i = 0; i < 5; i++) {
      int top = y + 26 + i * 21;
      g.fill(x + mid + 19, top, x + w - 28, top + 17, 0xff102034);
      g.text(font, labels[i], x + mid + 23, top + 5, MUTED, false);
      g.text(font, values[i], x + w - 32 - font.width(values[i]), top + 5, TEXT, false);
    }
    g.fill(x + 8, y + 195, x + w - 9, y + 196, FAINT);
    super.extractRenderState(g);
  }

  void apply() {
    var ui = parent.getUiState();
    if (context.options().seed() != seed || ui.getSeed().isBlank()) ui.setSeed(Long.toString(seed));
    ui.updateDimensions(
        (access, original) -> {
          var out = new LinkedHashMap<>(original.dimensions());
          var type = access.lookupOrThrow(Registries.DIMENSION_TYPE).getOrThrow(Galaxy.EDITED);
          for (var b : SystemChart.ALL) {
            var old = (NoiseBasedChunkGenerator) out.get(key(b)).generator();
            var gen = new NoiseBasedChunkGenerator(old.getBiomeSource(), old.generatorSettings());
            ((CubeSettings.Holder) (Object) gen).cubism$setSettings(worlds[b.ordinal()]);
            out.put(key(b), new LevelStem(type, gen));
          }
          return new WorldDimensions(out);
        });
    onClose();
  }

  public void onClose() {
    minecraft.gui.setScreen(parent);
  }

  public void removed() {
    task++;
    super.removed();
  }
}
