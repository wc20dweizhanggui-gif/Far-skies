package dev.farskies.client;

import java.nio.file.*;
import java.util.Properties;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

public final class Preferences extends Console {
  static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("farskies.properties");
  static final String[] keys = {
    "cinema",
    "chaseCamera",
    "instruments",
    "score",
    "fastAir",
    "orbitalFocus",
    "isolatedDepth",
    "packEdits"
  };
  static final String[] names = {
    "Travel sequence",
    "Chase camera",
    "Cockpit instruments",
    "Travel soundtrack",
    "Fast atmosphere",
    "Orbital soft focus",
    "Isolated depth",
    "Shader edits"
  };
  static final String[] tips = {
    "Turn off for quicker jumps and less motion.",
    "Switch to third person when boarding.",
    "Display speed and navigation controls.",
    "Play the Kestrel score during travel.",
    "Lower sky resolution outside shader packs.",
    "Blend nearby terrain with the orbital map during ascent.",
    "Use a private depth copy if a shader pack hides the planet. Auto fallback is enabled by"
        + " default.",
    "Allow Cubism edits to supported shader packs. Turn off for pack errors, then restart the game."
  };
  static final boolean[] on = {true, true, true, true, true, true, false, true};
  static int cap = 6, space = 0;

  public static boolean isolated() {
    return on[6];
  }

  public static boolean patchShaders() {
    return on[7];
  }

  private static String modList(String... ids) {
    var list = new java.util.StringJoiner("  /  ");
    for (String id : ids)
      if (FabricLoader.getInstance().isModLoaded(id))
        list.add(
            switch (id) {
              case "immediatelyfast" -> "ImmediatelyFast";
              case "entityculling" -> "EntityCulling";
              case "ferritecore" -> "FerriteCore";
              default -> Character.toUpperCase(id.charAt(0)) + id.substring(1);
            });
    return list.toString();
  }

  private final String graphics = modList("iris", "sodium", "lithium");
  private final String optimizers = modList("ferritecore", "immediatelyfast", "entityculling");
  private final boolean oldPatches = on[7];

  public static boolean fastAir() {
    return on[4];
  }

  public static int limit(int base) {
    return cap == 0 || !FarClient.aboard ? base : Math.min(base, cap);
  }

  static void load() {
    Properties p = new Properties();
    if (!Files.isRegularFile(FILE)) return;
    try (var in = Files.newInputStream(FILE)) {
      p.load(in);
      for (int i = 0; i < on.length; i++)
        on[i] = Boolean.parseBoolean(p.getProperty(keys[i], "" + on[i]));
      space =
          switch (p.getProperty("spaceSky", "auto")) {
            case "pack" -> 1;
            case "stars" -> 2;
            default -> 0;
          };
      cap =
          switch (p.getProperty("flightView", "6")) {
            case "4" -> 4;
            case "6" -> 6;
            case "8" -> 8;
            case "12" -> 12;
            default -> 0;
          };
    } catch (Exception e) {
      org.slf4j.LoggerFactory.getLogger("farskies").warn("Reading preferences", e);
    }
  }

  final Screen back;

  public Preferences(Screen back) {
    super("Flight settings");
    this.back = back;
  }

  protected void init() {
    panel(220);
    int cell = (w - 24) / 2;
    for (int i = 0; i < on.length; i++) {
      int k = i;
      key(
              10 + (i % 2) * (cell + 4),
              23 + (i / 2) * 22,
              cell,
              20,
              names[i] + "  /  " + (on[i] ? "ON" : "OFF"),
              () -> {
                on[k] = !on[k];
                if (k == 6) OrbitalPass.reset();
                if (k == 5) Limb.reset();
                rebuildWidgets();
              })
          .tip(tips[i])
          .tint(FAINT, on[i] ? TEAL : MUTED);
    }
    key(
            10,
            112,
            cell,
            21,
            "Flight view   /   " + (cap == 0 ? "Game" : cap + " chunks"),
            () -> {
              cap =
                  switch (cap) {
                    case 0 -> 12;
                    case 12 -> 8;
                    case 8 -> 6;
                    case 6 -> 4;
                    default -> 0;
                  };
              rebuildWidgets();
            })
        .tip("Limit drawing distance aboard the ship. Dismount to restore your normal view.");
    key(
            14 + cell,
            112,
            cell,
            21,
            "Space sky  /  " + new String[] {"Auto", "Pack", "Stars"}[space],
            () -> {
              space = (space + 1) % 3;
              SpaceSky.reset();
              rebuildWidgets();
            })
        .tip(
            "Iris only. Auto keeps supported skies and fades out clouds in other packs. Choose Pack"
                + " to keep your own sky or Stars for deep space.");
    key(10, 190, cell, 20, "Pilot handbook", () -> minecraft.gui.setScreen(new Handbook(this)));
    key(14 + cell, 190, cell, 20, "Done", this::onClose).bright();
  }

  public void extractRenderState(GuiGraphicsExtractor g) {
    sky(g, 220, "FLIGHT SETTINGS", "LOCAL");
    int c = x + w / 2;
    String mods = graphics.isEmpty() && optimizers.isEmpty() ? "Built-in renderer" : graphics;
    if (oldPatches != on[7]) mods = "Restart to apply shader edits";
    g.centeredText(font, mods, c, y + 140, oldPatches != on[7] ? 0xffffb978 : TEAL);
    g.centeredText(font, optimizers, c, y + 153, MUTED);
    String status =
        FabricLoader.getInstance().isModLoaded("iris")
            ? "Iris depth  /  " + OrbitalPass.status()
            : "Sky  /  Cubism";
    g.centeredText(font, status, c, y + 171, TEXT);
    super.extractRenderState(g);
  }

  public void onClose() {
    Properties p = new Properties();
    p.setProperty("spaceSky", new String[] {"auto", "pack", "stars"}[space]);
    p.setProperty("flightView", "" + cap);
    for (int i = 0; i < keys.length; i++) p.setProperty(keys[i], "" + on[i]);
    try (var out = Files.newOutputStream(FILE)) {
      p.store(out, "Cubism - Far Skies");
    } catch (Exception e) {
      org.slf4j.LoggerFactory.getLogger("farskies").warn("Saving preferences", e);
    }
    minecraft.gui.setScreen(back);
  }

  public boolean isPauseScreen() {
    return false;
  }
}
