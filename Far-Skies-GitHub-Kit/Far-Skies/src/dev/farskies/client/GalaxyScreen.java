package dev.farskies.client;

import dev.farskies.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class GalaxyScreen extends Console {
  private final String[][] rows = new String[6][];
  private final long page, last, next, here;
  private int selected, face;
  private static final String[] SIDES = {
    "Last site", "Up", "East", "Down", "West", "South", "North"
  };

  public GalaxyScreen(String data) {
    super("Infinite Galaxy");
    String[] records = data.split("\\|");
    String[] log = records[0].split(";");
    page = Long.parseLong(log[0]);
    last = Long.parseLong(log[1]);
    next = Long.parseLong(log[2]);
    here = Long.parseLong(log[3]);
    rows[0] = new String[] {Long.toString(next), "Unknown signal"};
    for (int i = 1; i < 6; i++) if (!records[i].equals("-")) rows[i] = records[i].split(";");
  }

  private long number(int i) {
    return Long.parseLong(rows[i][0]);
  }

  protected void init() {
    panel(222);
    int rw = (w - 20) * 44 / 100;
    for (int i = 0; i < 6; i++)
      if (rows[i] != null) {
        int slot = i;
        long num = number(i);
        key(
                8,
                27 + 22 * i,
                rw,
                20,
                (num == here ? "• " : "")
                    + (i == 0 ? "+ Scan next" : num == 0 ? "Hearth" : num + "  " + rows[i][1]),
                () -> {
                  selected = slot;
                  face = 0;
                  rebuildWidgets();
                })
            .tint(selected == i ? 0xff26516a : 0xff13293d, i == 0 ? 0xfff9ba76 : TEAL);
      }
    key(8, 162, rw / 2 - 1, 21, "< Newer", () -> FarClient.route(Radio.GALAXY, page - 1)).active =
        page > 0;
    key(
                8 + rw / 2 + 1,
                162,
                rw / 2 - 1,
                21,
                "Older >",
                () -> FarClient.route(Radio.GALAXY, page + 1))
            .active =
        page < last;
    key(8, 191, rw, 22, "Flight settings", () -> minecraft.gui.setScreen(new Preferences(this)));
    int u = rw + 14, ww = w - u - 8;
    if (selected != 0)
      key(
          u,
          162,
          ww,
          21,
          "Approach / " + SIDES[face],
          () -> {
            face = (face + 1) % 7;
            rebuildWidgets();
          });
    boolean same = here == number(selected) && face == 0;
    engage =
        key(
                u,
                191,
                ww,
                22,
                same ? "Current planet" : selected == 0 ? "Explore  >" : "Engage drive  >",
                () -> {
                  onClose();
                  FarClient.route(face * 6, number(selected));
                })
            .tip(CARGO_HELP);
  }

  public void extractRenderState(GuiGraphicsExtractor g) {
    String title = "INFINITE GALAXY";
    if (FarClient.plan.multiplier() > 0 && last > 0) {
      String shortTitle = "LOG  " + (page + 1) + " / " + (last + 1);
      title = font.width(shortTitle) < 104 ? shortTitle : "LOG " + (page + 1);
    }
    sky(g, 222, title, caption("LOG  " + (page + 1) + " / " + (last + 1)));
    boolean local = here == number(selected), same = local && face == 0;
    updateAction(
        g,
        local,
        number(selected) == 0 && !local && face == 0,
        selected == 0,
        same,
        same ? "Current planet" : selected == 0 ? "Explore  >" : "Engage drive  >");
    int left = x + 14 + (w - 20) * 44 / 100, end = x + w - 8, c = (left + end) / 2;
    var row = rows[selected];
    g.fillGradient(left, y + 27, end, y + 157, 0xff13314a, 0xff071220);
    boolean unknown = selected == 0;
    int col = unknown ? 0xffffb16b : 0xff000000 | Integer.parseInt(row[6]);
    g.centeredText(font, unknown ? "Signal  " + next : row[1], c, y + 35, col);
    double t = System.nanoTime() * 1.0e-9;
    for (int i = 0; i < 100; i++) {
      double a = i * Math.PI / 50 + t * .48;
      int u = c + (int) (Math.cos(a) * 43), v = y + 76 + (int) (Math.sin(a) * 9) - (u - c) / 4;
      g.fill(u, v, u + 1, v + 1, i < 23 ? col : 0xff557897);
    }
    for (int i = -19; i < 19; i++) {
      int k = Math.abs(i) / 2;
      g.fill(c + i, y + 57 + k, c + i + 1, y + 77 + k, col);
      g.fill(
          c + i,
          y + 77 + k,
          c + i + 1,
          y + 94 - k,
          0xff000000 | ((col & 0xfefefe) >> (i < 0 ? 1 : 2)));
    }
    if (unknown) g.centeredText(font, "?", c, y + 71, INK);
    String[] lines =
        unknown
            ? new String[] {"Uncharted", "Size and climate", "revealed on entry"}
            : new String[] {
              row[4],
              row[3],
              row[2]
                  + " blocks   "
                  + (Integer.parseInt(row[2]) < 128 ? "Faces " : "Biomes ")
                  + row[5]
                  + "/3"
            };
    for (int i = 0; i < 3; i++)
      g.centeredText(font, lines[i], c, y + 110 + 14 * i, i == 0 ? TEXT : MUTED);
    if (unknown) g.centeredText(font, "Auto approach", c, y + 168, MUTED);
    super.extractRenderState(g);
  }

  public boolean isPauseScreen() {
    return false;
  }
}
