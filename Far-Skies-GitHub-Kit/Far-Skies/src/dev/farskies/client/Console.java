package dev.farskies.client;

import dev.farskies.Supplies;
import java.util.SplittableRandom;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.*;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.InputWithModifiers;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public abstract class Console extends Screen {
  public static final int INK = 0xff091323,
      FAINT = 0xff23364a,
      TEXT = 0xffeef9ff,
      MUTED = 0xffa1b9cb,
      TEAL = 0xff68edcf;
  protected int x, y, w;

  protected Console(String label) {
    super(Component.literal(label));
  }

  protected void panel(int h) {
    w = Math.min(width - 12, 424);
    x = (width - w) / 2;
    y = (height - h) / 2;
  }

  public void extractBackground(GuiGraphicsExtractor g) {}

  protected void sky(GuiGraphicsExtractor g, int h, String heading, String caption) {
    g.fillGradient(0, 0, width, height, 0xff060a18, 0xff152743);
    var rng = new SplittableRandom(1950);
    for (int i = 0; i < 105; i++) {
      int u = rng.nextInt(width), v = rng.nextInt(height);
      g.fill(u, v, u + 1, v + 1, i % 9 == 0 ? 0xff88ddff : 0x6984a3c0);
    }
    g.fill(x - 1, y - 1, x + w + 1, y + h + 1, 0xff334e65);
    g.fill(x, y, x + w, y + h, INK);
    g.fill(x, y, x + 26, y + 2, TEAL);
    g.text(font, heading, x + 9, y + 9, TEXT, false);
    g.text(font, caption, x + w - 9 - font.width(caption), y + 9, TEAL, false);
  }

  // Build icons only when a screen opens and the active world has bound item components.
  protected final ItemStack[] materials = {
    new ItemStack(Items.COAL_BLOCK),
    new ItemStack(Items.LAPIS_BLOCK),
    new ItemStack(Items.COPPER_BLOCK.weathering().unaffected())
  };
  protected static final String CARGO_HELP =
      "Carried / required in blocks. Three matching ores count as one lapis or copper block. Raw"
          + " copper blocks also work. For a free trip home select Hearth and Last site.";

  protected Key engage;
  private String lastAction = "";

  protected void updateAction(
      GuiGraphicsExtractor g,
      boolean local,
      boolean reserve,
      boolean next,
      boolean same,
      String normal) {
    if (engage == null) return;
    var rules = FarClient.plan;
    var due = same ? Supplies.NONE : rules.cost(local, reserve, next);
    if (rules.expedition() && rules.multiplier() > 0) {
      var stock = rules.stock();
      int step = Math.min(56, (w - 118) / 3);
      int start = x + w - 5 - step * 3;
      int label = start - 9 - font.width("Have / Cost");
      if (label >= x + 114) g.text(font, "Have / Cost", label, y + 9, MUTED, false);
      meter(g, start, 0, stock.coal(), due.coal());
      meter(g, start + step, 1, stock.lapis(), due.lapis());
      meter(g, start + 2 * step, 2, stock.copper(), due.copper());
    }
    String msg = same ? normal : rules.label(normal, due, reserve, next);
    boolean ok = !same && rules.blocked(due, next).isEmpty();
    if (!msg.equals(lastAction) || !msg.equals(engage.getMessage().getString())) {
      lastAction = msg;
      engage.setMessage(Component.literal(msg));
    }
    engage.active = ok;
    engage.tint(ok ? TEAL : FAINT, ok ? INK : same ? MUTED : 0xffffb469);
  }

  private void meter(GuiGraphicsExtractor g, int left, int index, int have, int need) {
    g.item(materials[index], left, y + 5);
    String text = (have > 999 ? "999+" : Integer.toString(have)) + "/" + need;
    g.text(
        font, text, left + 17, y + 9, need == 0 ? MUTED : have >= need ? TEAL : 0xffffae6d, false);
  }

  protected static String caption(String right) {
    return FarClient.plan.multiplier() > 0 ? "" : right;
  }

  protected Key key(int l, int t, int size, int height, String name, Runnable action) {
    return addRenderableWidget(new Key(x + l, y + t, size, height, name, action));
  }

  public static final class Key extends AbstractButton {
    final Runnable run;
    int color = 0xff1a2c40, ink = TEXT;

    Key(int x, int y, int w, int h, String label, Runnable action) {
      super(x, y, w, h, Component.literal(label));
      run = action;
    }

    public Key tip(String help) {
      setTooltip(Tooltip.create(Component.literal(help)));
      return this;
    }

    public Key bright() {
      return tint(TEAL, INK);
    }

    public Key tint(int bg, int fg) {
      color = bg;
      ink = fg;
      return this;
    }

    public void onPress(InputWithModifiers input) {
      run.run();
    }

    protected void extractContents(GuiGraphicsExtractor g) {
      int l = getX(), t = getY(), r = l + getWidth(), b = t + getHeight();
      var font = Minecraft.getInstance().font;
      boolean hover = isHighlighted();
      g.fill(l, t, r, b, hover ? 0xffb5f9ed : color);
      String label = font.plainSubstrByWidth(getMessage().getString(), getWidth() - 2);
      g.text(
          font,
          label,
          l + (getWidth() - font.width(label)) / 2,
          t + (getHeight() - 8) / 2,
          hover ? INK : ink,
          false);
    }

    protected void updateWidgetNarration(NarrationElementOutput o) {
      defaultButtonNarrationText(o);
    }
  }
}
