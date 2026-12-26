package dev.farskies.client;

import dev.farskies.*;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public final class ChartScreen extends Console {
  final String[] data;
  final int origin;
  int selected, face;
  static final String[] FACES = {"Last site", "Up", "East", "Down", "West", "South", "North"};

  ChartScreen(String body) {
    super("Kestrel star chart");
    data = body.split("\\|");
    origin = SystemChart.at(minecraft.level).ordinal();
    selected = (origin + 1) % 6;
  }

  protected void init() {
    panel(210);
    int lw = (w - 23) * 39 / 100;
    for (var b : SystemChart.ALL) {
      int i = b.ordinal();
      key(
              8,
              27 + i * 24,
              lw,
              21,
              (i == origin ? "• " : "") + b.name,
              () -> {
                selected = i;
                face = 0;
                rebuildWidgets();
              })
          .tint(i == selected ? 0xff284862 : 0xff122439, i == selected ? TEXT : b.rgb | 0xff000000);
    }
    key(8, 180, lw, 21, "Flight settings", () -> minecraft.gui.setScreen(new Preferences(this)));
    key(
            lw + 15,
            153,
            w - lw - 23,
            18,
            "Approach  /  " + FACES[face],
            () -> {
              face = (face + 1) % 7;
              rebuildWidgets();
            })
        .tip("Return to your last surface departure or pick a face, even on this planet.");
    boolean here = (selected == origin && face == 0) || data[selected].equals("-");
    engage =
        key(
                lw + 15,
                180,
                w - lw - 23,
                21,
                here ? "Local orbit" : "Engage drive  >",
                () -> {
                  if (!here) {
                    onClose();
                    FarClient.order(selected + 6 * face);
                  }
                })
            .tip(CARGO_HELP);
  }

  public void extractRenderState(GuiGraphicsExtractor g) {
    sky(g, 210, "KESTREL   /   NAVIGATION", caption("06 WORLDS"));
    boolean here = selected == origin && face == 0 || data[selected].equals("-");
    updateAction(
        g,
        selected == origin,
        selected == 0 && origin != 0 && face == 0,
        false,
        here,
        here ? "Local orbit" : "Engage drive  >");
    var b = SystemChart.ALL[selected];
    int l = x + (w - 23) * 39 / 100 + 15, r = x + w - 8, c = (l + r) / 2;
    g.fillGradient(l, y + 27, r, y + 150, 0xff102840, 0xff08131f);
    int color = b.rgb | 0xff000000;
    String[] facts = data[selected].split(";");
    double t = System.nanoTime() * 1e-9;
    for (int i = 0; i < 3; i++)
      for (int a = 0; a < 84; a++) {
        double ang = a * Math.PI / 42 + i * .75;
        int xx = c + (int) ((25 + 16 * i) * Math.cos(ang)),
            yy = y + 72 + (int) ((9 + 7 * i) * Math.sin(ang)) - (xx - c) / 4;
        g.fill(xx, yy, xx + 1, yy + 1, 0xff49708c);
      }
    for (int i = 0; i < 6; i++) {
      double a = i * 1.61 + t * (.11 + .02 * i);
      int dx = (int) ((25 + 16 * (i % 3)) * Math.cos(a));
      int u = c + dx, v = y + 72 + (int) ((9 + 7 * (i % 3)) * Math.sin(a)) - dx / 4;
      g.fill(u - 1, v - 1, u + 2, v + 2, SystemChart.ALL[i].rgb | 0xff000000);
    }
    for (int i = -17; i < 18; i++) {
      int dy = Math.abs(i) / 2;
      g.fill(c + i, y + 55 + dy, c + i + 1, y + 72 - dy, color);
      g.fill(
          c + i,
          y + 72 - dy,
          c + i + 1,
          y + 89 - dy,
          i < 0 ? 0xff000000 | ((b.rgb & 0xfefefe) >> 1) : 0xff000000 | ((b.rgb & 0xfcfcfc) >> 2));
    }
    g.centeredText(font, b.name, c, y + 34, color);
    if (facts.length == 3) {
      g.centeredText(font, facts[0], c, y + 100, TEXT);
      g.centeredText(font, facts[1] + " blocks per face", c, y + 113, MUTED);
      g.centeredText(
          font,
          (Integer.parseInt(facts[1]) < 128 ? "Faces logged   " : "Biomes logged   ")
              + facts[2]
              + " / 3",
          c,
          y + 133,
          TEAL);
    }
    super.extractRenderState(g);
  }

  public boolean isPauseScreen() {
    return false;
  }
}
