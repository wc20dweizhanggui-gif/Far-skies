package dev.farskies.client;

import static dev.farskies.client.Console.*;

import dev.cubism.client.render.EntryTexture;
import dev.cubism.client.render.PlanetView;
import dev.farskies.*;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.*;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.*;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.*;
import net.minecraft.client.core.registries.BuiltInClientRegistries;
import net.minecraft.client.gui.*;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.*;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvent;

public final class FarClient implements ClientModInitializer {
  static String[] observations = null;
  static FlightPlan plan = FlightPlan.FREE;
  static KeyMapping nav;
  // Cache a maximum of one coarse orbital survey per body for the current connection.
  static final java.util.LinkedHashMap<String, byte[]> maps =
      new java.util.LinkedHashMap<>(12, .75f, true);
  static String localName = "", destination = "";

  static String key(net.minecraft.world.level.Level l) {
    return l == null ? "" : l.dimension().identifier().toString();
  }

  public static void route(int code, long address) {
    if (ClientPlayNetworking.canSend(Radio.Order.ID))
      ClientPlayNetworking.send(new Radio.Order(code, address));
  }

  private static int mapTicks;
  private static boolean awaitingMap;

  private static void onLevel(net.minecraft.client.multiplayer.ClientLevel level) {
    observations = null;
    OrbitalPass.reset();
    Limb.reset();
    PlanetView.clear();
    mapTicks = 0;
    var b = SystemChart.at(level);
    localName = b == null ? "" : b.name;
    awaitingMap = b != null && !maps.containsKey(key(level));
    if (b != null && !awaitingMap) PlanetView.load(maps.get(key(level)));
  }

  static CameraType before;
  static boolean aboard, skip;
  static String button = "V", label = "", climate = "";
  static long begin, arrival;
  static SimpleSoundInstance score;

  public void onInitializeClient() {
    Preferences.load();
    Registry.register(
        BuiltInClientRegistries.ENTITY_RENDERER,
        FarSkies.ID,
        (net.minecraft.client.renderer.entity.EntityRendererProvider<Kestrel>)
            KestrelRenderer::new);
    nav =
        KeyMappingHelper.registerKeyMapping(
            new KeyMapping(
                "key.farskies.chart",
                com.mojang.blaze3d.platform.InputConstants.KEY_V,
                KeyMapping.Category.register(SystemChart.ident("navigation"))));

    ClientPlayNetworking.registerGlobalReceiver(
        Radio.Signal.ID, (s, c) -> c.client().execute(() -> receive(c.client(), s)));
    ClientPlayNetworking.registerGlobalReceiver(
        Radio.Terrain.ID,
        (s, c) ->
            c.client()
                .execute(
                    () -> {
                      var b = SystemChart.at(c.client().level);
                      if (s.data().length != 36 * 32 * 32) return;
                      maps.put(s.index(), s.data());
                      if (maps.size() > 8) maps.pollFirstEntry();
                      if (b != null && s.index().equals(key(c.client().level))) {
                        awaitingMap = false;
                        PlanetView.load(s.data());
                      }
                    }));
    ClientLevelEvents.AFTER_CLIENT_LEVEL_CHANGE.register((mc, l) -> onLevel(l));
    ClientPlayConnectionEvents.DISCONNECT.register(
        (handler, mc) ->
            mc.execute(
                () -> {
                  plan = FlightPlan.FREE;
                  maps.clear();
                  onLevel(null);
                  OrbitalPass.reset();
                  Limb.reset();
                  clear(mc);
                  restore(mc);
                  aboard = false;
                }));
    HudElementRegistry.addLast(SystemChart.ident("instruments"), FarClient::draw);
    ClientTickEvents.END_CLIENT_TICK.register(FarClient::tick);
  }

  public static void order(int code) {
    if (ClientPlayNetworking.canSend(Radio.Order.ID))
      ClientPlayNetworking.send(new Radio.Order(code));
  }

  static void receive(Minecraft mc, Radio.Signal s) {
    if (mc.player == null) return;
    if (s.code() == Radio.RULES) plan = FlightPlan.decode(s.text());
    else if (s.code() == Radio.NOTES) {
      var data = s.text().split(";", -1);
      if (data.length == 7) observations = data;
    } else if (s.code() == Radio.TITLE) localName = s.text();
    else if (s.code() == Radio.GALAXY) {
      if (mc.level != null && mc.level.dimensionTypeRegistration().is(Galaxy.TYPE))
        mc.gui.setScreen(new GalaxyScreen(s.text()));
    } else if (s.code() == Radio.CHART) {
      if (SystemChart.at(mc.level) != null && s.text().split("\\|").length == 6)
        mc.gui.setScreen(new ChartScreen(s.text()));
    } else if (s.code() == Radio.ABORT) {
      clear(mc);
      mc.player.sendOverlayMessage(Component.literal(s.text()));
    } else if (s.code() == Radio.ARRIVE) {
      arrival = System.nanoTime();
      localName = s.text();
      mc.player.sendOverlayMessage(Component.literal("Arrived  •  " + s.text()));
    } else if (s.code() >= 0 && s.code() < 6) {
      clear(mc);
      begin = System.nanoTime();
      var metadata = s.text().split(";");
      if (metadata.length != 9) {
        clear(mc);
        return;
      }
      climate = metadata[0];
      label = metadata[1];
      destination = metadata[2];
      skip = !Preferences.on[0];
      if (!skip)
        try {
          EntryTexture.begin(metadata);
        } catch (NumberFormatException ex) {
          skip = true;
        }
      if (skip) order(Radio.SKIP);
      else if (Preferences.on[3]) {
        score =
            SimpleSoundInstance.forUI(
                Holder.direct(SoundEvent.createVariableRangeEvent(SystemChart.ident("transit"))),
                1f,
                .75f);
        mc.getSoundManager().play(score);
      }
    }
  }

  static void clear(Minecraft mc) {
    EntryTexture.stop();
    begin = arrival = 0;
    if (score != null) {
      mc.getSoundManager().stop(score);
      score = null;
    }
  }

  static void restore(Minecraft mc) {
    if (before != null && mc.options.getCameraType() == CameraType.THIRD_PERSON_BACK)
      mc.options.setCameraType(before);
    before = null;
  }

  static void tick(Minecraft mc) {
    if (mc.player == null) return;
    if (awaitingMap && mc.getConnection() != null) {
      if (mc.level == null
          || (!mc.level.dimensionTypeRegistration().is(Galaxy.TYPE)
              && !mc.getConnection().levels().contains(SystemChart.MOSAIC.key)))
        awaitingMap = false;
      else if (++mapTicks == 5 || mapTicks == 640) order(Radio.MAP);
      else if (mapTicks > 640) awaitingMap = false;
    }
    boolean in = mc.player.getVehicle() instanceof Kestrel;
    if (in != aboard) {
      aboard = in;
      if (in) {
        button = nav.getTranslatedKeyMessage().getString();
        if (Preferences.on[1] && before == null) {
          before = mc.options.getCameraType();
          mc.options.setCameraType(CameraType.THIRD_PERSON_BACK);
        }
      } else if (begin == 0) restore(mc);
    }
    while (nav.consumeClick()) {
      if (mc.gui.screen() != null) continue;
      if (begin != 0) {
        skip = true;
        order(Radio.SKIP);
        if (score != null) mc.getSoundManager().stop(score);
      } else if (in && mc.player.isHolding(FarSkies.CORE)) order(Radio.REQUEST);
      else mc.gui.setScreen(new Preferences(null));
    }
    if (begin != 0 && ((arrival != 0 && seconds(arrival) > .82) || seconds(begin) > 70)) {
      clear(mc);
      if (!in) restore(mc);
    }
  }

  static double seconds(long start) {
    return (System.nanoTime() - start) * 1e-9;
  }

  static void draw(GuiGraphicsExtractor g) {
    if (!aboard && begin == 0) return;
    var mc = Minecraft.getInstance();
    if (mc.player == null) return;
    int w = g.guiWidth(), h = g.guiHeight();
    var f = mc.font;
    if (begin != 0) {
      double t = seconds(begin);
      if (!skip) {
        int alpha =
            (int) (255 * Math.clamp(arrival == 0 ? t * 4 : 1 - seconds(arrival) * 1.28, 0, 1));
        if (alpha < 6) return;
        int a = alpha << 24;
        int dw = Math.min(w, h * Entry.W / Entry.H),
            dh = dw * Entry.H / Entry.W,
            l = (w - dw) / 2,
            top = (h - dh) / 2;
        g.fill(0, 0, w, h, a | 0x030711);
        if (EntryTexture.update(t, maps.get(destination)))
          g.blit(
              GuiPipeline.TEXTURED,
              EntryTexture.ID,
              l,
              top,
              0f,
              0f,
              dw,
              dh,
              Entry.W,
              Entry.H,
              Entry.W,
              Entry.H,
              a | 0xffffff);
        if (alpha > 110) {
          String phase = t < 2 ? "ORBIT" : t < 4.6 ? "DESCENT" : t < 7.1 ? "ATMOSPHERE" : "LANDING";
          g.text(
              f,
              phase + "   /   " + label.toUpperCase(java.util.Locale.ROOT),
              l + 10,
              Math.max(3, top - 12),
              TEXT,
              false);
          String help = button + "  Skip";
          g.text(f, help, w - 10 - f.width(help), Math.max(3, top - 12), MUTED, false);
          g.fill(l, top + dh - 1, l + (int) (dw * Math.min(t / 6.9, 1)), top + dh, TEAL);
          g.text(f, climate, l + 10, Math.min(h - 11, top + dh + 5), MUTED, false);
        }
      } else if (arrival == 0) g.centeredText(f, "Approaching " + label + "…", w / 2, 24, TEAL);
      return;
    }
    if (!Preferences.on[2]
        || mc.gui.screen() != null
        || !(mc.player.getVehicle() instanceof Kestrel ship)) return;
    var body = SystemChart.at(mc.level);
    if (body == null) return;
    String info =
        localName + "   /   " + Math.round(ship.getDeltaMovement().length() * 20) + " m/s";
    if (plan.expedition()) {
      String line =
          plan.delay() > 0
              ? "Damage lock  " + plan.delay() + "s"
              : plan.remaining() > 0 ? "Climb  +" + plan.remaining() + "m" : "Drive ready";
      if (plan.multiplier() > 0) {
        var stock = plan.stock();
        line +=
            "   /   Coal "
                + stock.coal()
                + "   Lapis "
                + stock.lapis()
                + "   Copper "
                + stock.copper();
      }
      g.fill(7, 24, 17 + f.width(line), 38, 0xcf081320);
      g.text(f, line, 13, 27, plan.delay() > 0 ? 0xffff9669 : TEAL, false);
    }
    String help = mc.player.isHolding(FarSkies.CORE) ? button + "  Chart" : "Hold flight core";
    g.fill(7, 7, 17 + f.width(info), 23, 0xcf081320);
    g.fill(7, 7, 9, 23, 0xff000000 | body.rgb);
    g.text(f, info, 13, 11, TEXT, false);
    int helpX = 19 + f.width(info);
    int helpY = 7;
    if (helpX + f.width(help) + 10 > w / 2 - 6) {
      helpX = 7;
      helpY = plan.expedition() ? 39 : 24;
    }
    g.fill(helpX, helpY, helpX + 10 + f.width(help), helpY + 16, 0xcf081320);
    g.text(f, help, helpX + 5, helpY + 4, TEAL, false);
  }
}
