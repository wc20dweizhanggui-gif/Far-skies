package dev.farskies.client;

import dev.farskies.*;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;

/** The ship never decides fares. This is a readout of the world's server-side game rules. */
public final class Handbook extends Console {
  private final Screen parent;
  private int page;
  private static final String[] IDS = {
    "iris", "sodium", "lithium", "ferritecore", "immediatelyfast", "entityculling"
  };
  private static final String[] LABELS = {
    "Iris", "Sodium", "Lithium", "FerriteCore", "ImmediatelyFast", "EntityCulling"
  };
  private static final String[] VERSIONS = new String[IDS.length];

  static {
    for (int i = 0; i < IDS.length; i++) {
      VERSIONS[i] =
          FabricLoader.getInstance()
              .getModContainer(IDS[i])
              .map(v -> v.getMetadata().getVersion().getFriendlyString())
              .orElse("Off");
    }
  }

  public Handbook(Screen parent) {
    super("Pilot handbook");
    this.parent = parent;
  }

  protected void init() {
    panel(222);
    FarClient.order(Radio.BRIEF);
    int cell = (w - 28) / 3;
    String[] titles = {"Expedition", "Field notes", "Renderer"};
    for (int i = 0; i < 3; i++) {
      int tab = i;
      key(
              10 + i * (cell + 4),
              23,
              cell,
              19,
              titles[i],
              () -> {
                page = tab;
                rebuildWidgets();
              })
          .tint(page == i ? TEAL : FAINT, page == i ? INK : TEXT);
    }
    key(10, 192, w - 20, 20, "Back", this::onClose).bright();
  }

  private void row(GuiGraphicsExtractor g, int n, String title, String value, int ink) {
    int v = y + 48 + n * 17;
    g.fill(x + 10, v, x + w - 10, v + 16, n % 2 == 0 ? 0xff102337 : 0xff0d1b2c);
    g.text(font, title, x + 15, v + 4, TEXT, false);
    String t = font.plainSubstrByWidth(value, w - font.width(title) - 38);
    g.text(font, t, x + w - 15 - font.width(t), v + 4, ink, false);
  }

  public void extractRenderState(GuiGraphicsExtractor g) {
    var plan = FarClient.plan;
    sky(
        g,
        222,
        "PILOT HANDBOOK",
        page == 2
            ? "LOADED MODS"
            : page == 1 ? "LOCAL JOURNAL" : plan.expedition() ? "SURVIVAL" : "FREE FLIGHT");
    String a, b;
    if (page == 1) {
      var notes = FarClient.observations;
      if (notes == null) {
        g.centeredText(font, "Field notes available in Far Skies worlds", x + w / 2, y + 96, TEXT);
        a = "Stand on the surface. Sneak and use the core.";
        b = "Visit a world to begin its journal.";
      } else {
        boolean bare = "Faces".equals(notes[1]);
        int count = 0;
        for (int i = 3; i < 6; i++) if (!notes[i].isBlank()) count++;
        row(g, 0, notes[0], notes[1] + "  " + count + " / 3", TEAL);
        for (int i = 0; i < 3; i++)
          row(
              g,
              i + 1,
              (bare ? "Face  " : "Biome  ") + (i + 1),
              notes[3 + i].isBlank() ? "Undiscovered" : notes[3 + i],
              notes[3 + i].isBlank() ? MUTED : TEXT);
        row(
            g,
            4,
            bare ? "Ore trace" : "First entry",
            bare ? notes[6] : (count == 0 ? "+5 XP" : "Logged"),
            0xffffc47f);
        row(
            g,
            5,
            "Three entries",
            count == 3 ? "Complete" : plan.expedition() ? "35 XP + 1 lapis block" : "Survey reward",
            TEAL);
        a =
            bare
                ? "Sneak + use the core on three different faces."
                : "Sneak + use the core in three different biomes.";
        b =
            bare && count > 0
                ? "Ore offsets are relative to you when opened."
                : notes[2].equals("On")
                    ? "Survey gate on. One scan unlocks the next signal."
                    : "Optional. Travel whenever you are ready.";
      }
    } else if (page == 2) {
      for (int i = 0; i < IDS.length; i++)
        row(g, i, LABELS[i], VERSIONS[i], VERSIONS[i].equals("Off") ? MUTED : TEAL);
      a = "If orbit disappears, try Isolated depth.";
      b = "For pack errors, disable Shader edits and restart.";
    } else {
      int rate = plan.multiplier();
      for (int i = 0; i < 3; i++) {
        int center = column(i);
        g.item(materials[i], center - 23, y + 46);
        g.text(
            font, i == 0 ? "Coal" : i == 1 ? "Lapis" : "Copper", center - 5, y + 50, TEXT, false);
      }
      g.text(font, "COST IN BLOCKS", x + 15, y + 50, MUTED, false);
      costRow(g, 0, "Hearth launch", Supplies.TAKEOFF.times(rate));
      costRow(g, 1, "Local face jump", Supplies.LOCAL.times(rate));
      costRow(g, 2, "Known destination", Supplies.KNOWN.times(rate));
      costRow(g, 3, "New galaxy signal", Supplies.DISCOVERY.times(rate));
      var height = plan.altitude() == 0 ? "Off" : "Y " + plan.altitude();
      row(
          g,
          5,
          "Jump height  " + height,
          plan.survey().isEmpty() ? "See field notes" : "Survey  " + plan.survey(),
          plan.survey().isEmpty() ? TEAL : 0xffffc47f);
      a = rate > 0 ? "3 matching ores = 1 lapis or copper block." : "No supplies needed.";
      b =
          rate > 0
              ? "Raw copper blocks work. Hearth / Last site is free."
              : "Off-world launch and return to Hearth are free.";
    }
    g.centeredText(font, a, x + w / 2, y + 158, TEAL);
    g.centeredText(font, b, x + w / 2, y + 173, MUTED);
    super.extractRenderState(g);
  }

  private int column(int i) {
    return x + w - 13 - (5 - 2 * i) * (w - 140) / 6;
  }

  private void costRow(GuiGraphicsExtractor g, int index, String title, Supplies cost) {
    row(g, index + 1, title, "", TEXT);
    for (int i = 0; i < 3; i++) {
      int n = i == 0 ? cost.coal() : i == 1 ? cost.lapis() : cost.copper();
      g.centeredText(
          font,
          n == 0 ? "-" : Integer.toString(n),
          column(i),
          y + 52 + 17 * (index + 1),
          n == 0 ? MUTED : TEAL);
    }
  }

  public void onClose() {
    minecraft.gui.setScreen(parent);
  }

  public boolean isPauseScreen() {
    return false;
  }
}
