package dev.farskies;

import dev.cubism.cube.SeamLayout;
import java.util.*;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.gamerule.v1.GameRuleBuilder;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gamerules.*;

public final class Expedition {
  public static final GameRule<Boolean> ENABLED = flag("expedition", true);
  public static final GameRule<Boolean> SURVEY = flag("survey_gate", false);
  public static final GameRule<Integer> RATE = number("fuel_multiplier", 1, 0, 4);
  public static final GameRule<Integer> HEIGHT = number("jump_height", 96, 0, 240);
  public static final GameRule<Integer> LOCK = number("damage_lock", 10, 0, 60);

  private static final Map<UUID, Integer> damage = new HashMap<>();
  private static final Map<UUID, FlightPlan> sent = new HashMap<>();

  private static GameRule<Boolean> flag(String name, boolean initial) {
    return GameRuleBuilder.forBoolean(initial)
        .category(GameRuleCategory.PLAYER)
        .buildAndRegister(SystemChart.ident(name));
  }

  private static GameRule<Integer> number(String name, int base, int min, int max) {
    return GameRuleBuilder.forInteger(base)
        .range(min, max)
        .category(GameRuleCategory.PLAYER)
        .buildAndRegister(SystemChart.ident(name));
  }

  static void init() {
    ServerLivingEntityEvents.AFTER_DAMAGE.register(
        (entity, src, base, amount, blocked) -> {
          if (entity instanceof ServerPlayer p
              && !blocked
              && amount > 0
              && Flight.system(p)
              && active(p)) damage.put(p.getUUID(), p.level().getServer().getTickCount());
        });
  }

  static void clear() {
    damage.clear();
    sent.clear();
    briefs.clear();
  }

  private static final Map<UUID, Integer> briefs = new HashMap<>();

  static void brief(ServerPlayer p) {
    int now = p.level().getServer().getTickCount();
    if (briefs.getOrDefault(p.getUUID(), -1) > now) return;
    briefs.put(p.getUUID(), now + 5);
    report(p, true);
    Flight.notes(p);
  }

  static void disconnect(ServerPlayer p) {
    briefs.remove(p.getUUID());
    damage.remove(p.getUUID());
    sent.remove(p.getUUID());
  }

  static boolean active(ServerPlayer p) {
    return !p.isCreative() && !p.isSpectator() && p.level().getGameRules().get(ENABLED);
  }

  static void spend(ServerPlayer p, Supplies due) {
    if (due.free()) return;
    if (!Cargo.pay(p, due)) {
      org.slf4j.LoggerFactory.getLogger("farskies")
          .warn("Inventory changed during transfer. No partial fare charged.");
    }
    sent.remove(p.getUUID());
  }

  static int damageSeconds(ServerPlayer p) {
    var last = damage.get(p.getUUID());
    if (last == null) return 0;
    int ticks =
        p.level().getGameRules().get(LOCK) * 20 - (p.level().getServer().getTickCount() - last);
    return Math.max(0, (ticks + 19) / 20);
  }

  static Supplies launch(ServerPlayer p) {
    if (!active(p)) return Supplies.NONE;
    if (!p.onGround() && !p.isInWater()) {
      Flight.say(p, "Launch from solid ground or the water surface.");
      return null;
    }
    int delay = damageSeconds(p);
    if (delay > 0) {
      Flight.say(p, "Damage lock  /  " + delay + "s");
      return null;
    }
    var due =
        p.level().dimension().equals(Level.OVERWORLD)
            ? Supplies.TAKEOFF.times(p.level().getGameRules().get(RATE))
            : Supplies.NONE;
    if (!due.free()) {
      String missing = Cargo.count(p).shortfall(due);
      if (!missing.isEmpty()) {
        Flight.say(p, missing + " to launch.");
        return null;
      }
    }
    return due;
  }

  static FlightPlan plan(ServerPlayer p) {
    if (!active(p)) return FlightPlan.FREE;
    var l = p.level();
    var rules = l.getGameRules();
    var geo = SeamLayout.of(l);
    int min = rules.get(HEIGHT);
    int y = min == 0 ? 0 : (geo == null ? 64 : geo.surfaceY) + min;
    boolean orbit = geo != null && geo.inSpace(p.getBlockX(), p.getBlockZ());
    // A survey at the latest signal opens exactly the next one, even after a return home.
    String need = "";
    if (rules.get(SURVEY) && Galaxy.is(l.getServer())) {
      var g = Galaxy.of(l.getServer());
      long last = g.frontier() - 1;
      if (g.count(p, last) == 0) need = last == 0 ? "Hearth" : "signal " + last;
    }
    return new FlightPlan(
        true,
        rules.get(RATE),
        Cargo.count(p),
        y,
        min == 0 || orbit ? 0 : Math.max(0, y - p.getBlockY()),
        damageSeconds(p),
        need);
  }

  static void report(ServerPlayer p, boolean force) {
    var r = plan(p);
    if (!r.equals(sent.put(p.getUUID(), r)) || force) Radio.send(p, Radio.RULES, r.encode());
  }
}
