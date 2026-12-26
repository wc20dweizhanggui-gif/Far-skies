package dev.farskies;

import dev.cubism.cube.SeamLayout;
import dev.cubism.network.CubeNetworking;
import dev.cubism.worldgen.*;
import java.util.*;
import java.util.concurrent.*;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.*;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.*;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.*;

public final class Flight {
  private static final Map<UUID, Integer> nextMap = new HashMap<>();
  private static final Map<UUID, Jump> jumps = new HashMap<>();
  private static final Map<UUID, Integer> cooldown = new HashMap<>();
  private static final Map<Site, Integer> tickets = new HashMap<>();

  record Site(ServerLevel level, ChunkPos pos) {}

  static class Jump {
    final ServerPlayer p;
    final Kestrel ship;
    final Site site;
    final BlockPos target;
    final CompletableFuture<?> ready;
    int age;
    boolean skip;
    boolean discovery, reserve, local;
    Supplies quoted;
    long signal;

    Jump(ServerPlayer p, Kestrel ship, Site site, BlockPos target, CompletableFuture<?> ready) {
      this.p = p;
      this.ship = ship;
      this.site = site;
      this.target = target;
      this.ready = ready;
    }
  }

  static boolean inUse(ServerLevel l) {
    return tickets.keySet().stream().anyMatch(s -> s.level == l);
  }

  static boolean system(ServerPlayer p) {
    return SystemChart.at(p.level()) != null
        && (Galaxy.is(p.level().getServer())
            || p.level().getServer().getLevel(SystemChart.MOSAIC.key) != null);
  }

  public static void join(ServerPlayer p) {
    var l = p.level();
    var server = l.getServer();
    var b = SystemChart.at(l);
    if (!system(p)) {
      if (b == SystemChart.HOME) CubeNetworking.onJoin(p, server);
      return;
    }
    if (Galaxy.is(server)) Galaxy.of(server).arrived(p);
    Expedition.report(p, true);
    p.awardRecipesByKey(List.of(ResourceKey.create(Registries.RECIPE, FarSkies.ID)));
  }

  // A cached map can finish before the level is installed on login. Only send on client readiness.
  private static void map(ServerPlayer p) {
    var l = p.level();
    var b = SystemChart.at(l);
    var server = l.getServer();
    int now = server.getTickCount();
    if (nextMap.getOrDefault(p.getUUID(), -1) > now) return;
    nextMap.put(p.getUUID(), now + 20);
    if (b == null || SeamLayout.of(l) == null || !ServerPlayNetworking.canSend(p, Radio.Terrain.ID))
      return;
    Radio.send(p, Radio.TITLE, Galaxy.title(l));
    var conn = p.connection;
    PlanetMap.of(l)
        .thenAccept(
            data ->
                server.execute(
                    () -> {
                      if (p.level() == l
                          && p.connection == conn
                          && server.getPlayerList().getPlayer(p.getUUID()) == p)
                        ServerPlayNetworking.send(
                            p, new Radio.Terrain(l.dimension().identifier().toString(), data));
                    }))
        .exceptionally(
            e -> {
              if (!(e.getCause() instanceof CancellationException))
                org.slf4j.LoggerFactory.getLogger("farskies").warn("Orbital map unavailable", e);
              return null;
            });
  }

  static void say(ServerPlayer p, String msg) {
    p.sendOverlayMessage(Component.literal(msg));
  }

  static String journal(SystemChart b) {
    return "farskies.survey." + b.id + ".";
  }

  static int count(ServerPlayer p, SystemChart b) {
    int i = 0;
    String key = journal(b);
    for (String t : p.entityTags()) if (t.startsWith(key)) i++;
    return Math.min(3, i);
  }

  static String displaySample(String id) {
    int sep = id.indexOf(':');
    String n = id.substring(sep + 1).replace('_', ' ');
    if (n.isBlank()) return "Unknown";
    return Character.toUpperCase(n.charAt(0)) + n.substring(1);
  }

  // This reply is only requested when opening the handbook. It never opens another dimension.
  static void notes(ServerPlayer p) {
    var l = p.level();
    var b = SystemChart.at(l);
    if (b == null) return;
    var rock = RockTerrain.of(l.getChunkSource().getGenerator());
    var key = journal(b);
    var log =
        Galaxy.is(l.getServer())
            ? Galaxy.of(l.getServer()).samples(p, Galaxy.number(l))
            : p.entityTags().stream()
                .filter(t -> t.startsWith(key))
                .map(t -> t.substring(key.length()))
                .sorted()
                .toList();
    boolean strict =
        Galaxy.is(l.getServer()) && Expedition.active(p) && l.getGameRules().get(Expedition.SURVEY);
    var data = new StringJoiner(";");
    data.add(Galaxy.title(l)).add(rock == null ? "Biomes" : "Faces").add(strict ? "On" : "Off");
    for (int i = 0; i < 3; i++) data.add(i < log.size() ? displaySample(log.get(i)) : "");
    data.add(
        rock == null
            ? ""
            : log.isEmpty() ? "Scan to locate ore" : rock.bearing(l, p.blockPosition()));
    Radio.send(p, Radio.NOTES, data.toString());
  }

  static void scan(ServerPlayer p) {
    var l = p.level();
    var b = SystemChart.at(l);
    if (!p.onGround() && !p.isInWater()) {
      say(p, "Touch down or enter water to make a field note.");
      return;
    }
    var pos = p.blockPosition();
    var layout = SeamLayout.of(l);
    if (layout == null || layout.inSpace(pos.getX(), pos.getZ())) return;
    var rock = RockTerrain.of(l.getChunkSource().getGenerator());
    String id;
    String label;
    if (rock != null) {
      int face = layout.faceIndexAt(pos.getX());
      if (face < 0 || face >= 6) return;
      label = RockProfile.SIDES[face];
      id = "face:" + label;
    } else {
      var biome = l.getBiome(pos.getX(), pos.getY(), pos.getZ()).unwrapKey();
      if (biome.isEmpty()) return;
      id = biome.get().identifier().toString();
      label = displaySample(id);
    }
    boolean galaxy = Galaxy.is(l.getServer());
    var gallery = galaxy ? Galaxy.of(l.getServer()) : null;
    long star = Galaxy.number(l);
    int n = galaxy ? gallery.count(p, star) : count(p, b);
    String status = n == 3 ? "Complete" : "Already logged";
    if (n < 3 && (galaxy ? gallery.scan(p, star, id) : p.addTag(journal(b) + id))) {
      n++;
      status = "Recorded";
      p.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, 1, .9f + n * .18f);
      if (n == 1) {
        p.giveExperiencePoints(5);
        status = "+5 XP";
      }
      if (n == 3) {
        p.giveExperiencePoints(35);
        status = "+35 XP";
        if (!p.isCreative()) {
          var sample =
              new net.minecraft.world.item.ItemStack(net.minecraft.world.item.Items.LAPIS_BLOCK);
          p.getInventory()
              .placeItemBackInInventory(sample, net.minecraft.util.Prediction.SERVER_ONLY);
          status += " & 1 lapis block";
        }
        if (!galaxy && Arrays.stream(SystemChart.ALL).allMatch(planet -> count(p, planet) == 3)) {
          p.giveExperiencePoints(100);
          p.sendSystemMessage(
              Component.literal("Star Cartographer  •  All six worlds surveyed  +100 XP"));
        }
      }
      Expedition.report(p, true);
    }
    say(p, label + "  •  " + n + "/3  •  " + status);
    if (rock != null)
      p.sendSystemMessage(
          Component.literal("Ore trace  /  " + rock.bearing(l, pos)).withColor(0xffc891));
  }

  static void deploy(ServerPlayer p) {
    if (!system(p)) {
      say(p, "Select a Far Skies preset when creating a world.");
      return;
    }
    if (p.isShiftKeyDown()) {
      scan(p);
      return;
    }
    var pos = p.position().add(0, p.isInWater() ? 1.15 : .15, 0);
    if (p.isSleeping()
        || p.isFallFlying()
        || p.isUnderWater()
        || !p.level().getFluidState(BlockPos.containing(pos)).isEmpty()
        || !clear(p.level(), pos)) {
      say(p, "Kestrel needs a clear 3 × 3 launch space.");
      return;
    }
    Supplies launch = Expedition.launch(p);
    if (launch == null) return;
    if (board(p, pos)) {
      Expedition.spend(p, launch);
      Expedition.report(p, true);
      p.playSound(SoundEvents.AMETHYST_BLOCK_CHIME, .7f, .84f);
      say(p, "Kestrel  •  WASD + look  /  Space lifts  /  Use core for chart");
    }
  }

  static boolean clear(ServerLevel l, Vec3 v) {
    return l.getWorldBorder().isWithinBounds(BlockPos.containing(v))
        && l.noCollision(new AABB(v.x - .84, v.y, v.z - .84, v.x + .84, v.y + 2.85, v.z + .84));
  }

  static boolean board(ServerPlayer p, Vec3 v) {
    var k = new Kestrel(FarSkies.CRAFT, p.level());
    k.setPos(v);
    k.setYRot(p.getYRot());
    if (!p.level().addFreshEntity(k)) return false;
    if (!p.startRiding(k, true, true)) {
      k.discard();
      return false;
    }
    p.resetFallDistance();
    return true;
  }

  static String site(SystemChart b) {
    return "farskies.site." + b.id + ".";
  }

  static boolean surface(SeamLayout layout, BlockPos pos) {
    if (layout == null) return false;
    int f = layout.faceIndexAt(pos.getX());
    return f >= 0
        && f < 6
        && Math.abs((long) pos.getX() - layout.offsetX(f)) < layout.radius - 20
        && Math.abs((long) pos.getZ()) < layout.radius - 20;
  }

  static void remember(ServerPlayer p) {
    var b = SystemChart.at(p.level());
    var pos = p.blockPosition();
    if (b == null || !surface(SeamLayout.of(p.level()), pos)) return;
    if (Galaxy.is(p.level().getServer())) {
      var g = Galaxy.of(p.level().getServer());
      g.put(g.site(p, Galaxy.number(p.level())), "" + pos.asLong());
      return;
    }
    String key = site(b);
    for (String t : List.copyOf(p.entityTags())) if (t.startsWith(key)) p.removeTag(t);
    p.addTag(key + pos.asLong());
  }

  static BlockPos landing(ServerPlayer p, ServerLevel l, SystemChart b, int face) {
    var layout = SeamLayout.of(l);
    if (face != 0) return new BlockPos(layout.offsetX(face - 1) + 8, 64, 8);
    if (Galaxy.is(l.getServer())) {
      try {
        var pos = BlockPos.of(Long.parseLong(Galaxy.of(l.getServer()).last(p, Galaxy.number(l))));
        if (surface(layout, pos) && l.getWorldBorder().isWithinBounds(pos)) return pos;
      } catch (NumberFormatException ignored) {
      }
    }
    String key = site(b);
    for (String t : p.entityTags())
      if (t.startsWith(key))
        try {
          var pos = BlockPos.of(Long.parseLong(t.substring(key.length())));
          if (surface(layout, pos) && l.getWorldBorder().isWithinBounds(pos)) return pos;
        } catch (NumberFormatException ignored) {
        }
    return b == SystemChart.HOME ? l.getRespawnData().pos() : new BlockPos(8, 64, 8);
  }

  static void order(ServerPlayer p, int code) {
    order(p, code, 0);
  }

  static void order(ServerPlayer p, int code, long address) {
    var id = p.getUUID();
    var server = p.level().getServer();
    if (!system(p) || server.getPlayerList().getPlayer(id) != p) return;
    if (code == Radio.BRIEF) {
      Expedition.brief(p);
      return;
    }
    if (code == Radio.MAP) {
      map(p);
      return;
    }
    if (!p.isAlive() || p.isSpectator()) return;
    Jump active = jumps.get(id);
    if (active != null) {
      if (code == Radio.SKIP) active.skip = true;
      return;
    }
    if (!(p.getVehicle() instanceof Kestrel ship) || !p.isHolding(FarSkies.CORE)) return;
    int now = server.getTickCount();
    if (cooldown.getOrDefault(id, -1) > now) return;
    boolean galaxy = Galaxy.is(server);
    if (galaxy && (code == Radio.REQUEST || code == Radio.GALAXY)) {
      cooldown.put(id, now + 2);
      Expedition.report(p, true);
      Galaxy.of(server).chart(p, address);
      return;
    }
    if (code == Radio.REQUEST) {
      cooldown.put(id, now + 3);
      Expedition.report(p, true);
      var chart = new StringJoiner("|");
      for (var b : SystemChart.ALL) {
        var l = server.getLevel(b.key);
        if (l == null) {
          chart.add("-");
          continue;
        }
        var cfg = CubeSettings.of(l.getChunkSource().getGenerator());
        chart.add(describe(l) + ";" + cfg.diameterChunks() * 16 + ";" + count(p, b));
      }
      Radio.send(p, Radio.CHART, chart.toString());
      return;
    }
    if (code < 0 || code >= 42) return;
    if (galaxy && code % 6 != 0) return;
    var b =
        galaxy ? (address == 0 ? SystemChart.HOME : SystemChart.MOSAIC) : SystemChart.ALL[code % 6];
    int face = code / 6;
    if (galaxy && (address < 0 || address > Galaxy.of(server).frontier())) return;
    boolean local =
        galaxy ? Galaxy.number(p.level()) == address : p.level().dimension().equals(b.key);
    boolean discovery = galaxy && address == Galaxy.of(server).frontier();
    boolean reserve = !local && b == SystemChart.HOME && face == 0;
    if ((discovery && face != 0) || (local && face == 0)) return;
    var plan = Expedition.plan(p);
    Supplies due = plan.cost(local, reserve, discovery);
    String reason = plan.blocked(due, discovery);
    if (!reason.isEmpty()) {
      say(p, reason);
      return;
    }
    ServerLevel l;
    if (galaxy) {
      cooldown.put(id, now + 20);
      try {
        l = Galaxy.of(server).destination(address);
      } catch (RuntimeException ex) {
        org.slf4j.LoggerFactory.getLogger("farskies").error("Could not open star", ex);
        say(p, "Signal lost");
        return;
      }
      if (l != null) CubeNetworking.sendSeam(p, server);
    } else l = server.getLevel(b.key);

    if (l == null || l == p.level() && face == 0 || SeamLayout.of(l) == null) return;
    var target = landing(p, l, b, face);
    if (!l.getWorldBorder().isWithinBounds(target)) {
      say(p, "Outside world border");
      return;
    }
    cooldown.put(id, now + 20);
    var site = new Site(l, ChunkPos.containing(target));
    try {
      var future = l.getChunkSource().addTicketAndLoadWithRadius(FarSkies.ARRIVAL, site.pos, 1);
      tickets.merge(site, 1, Integer::sum);
      var j = new Jump(p, ship, site, target, future);
      j.discovery = discovery;
      j.signal = address;
      j.reserve = reserve;
      j.local = local;
      j.quoted = due;
      jumps.put(id, j);
      ship.locked = true;
      ship.setDeltaMovement(Vec3.ZERO);
      var dim = l.dimension().identifier().toString();
      var env = Ecology.kind(l.getChunkSource().getGenerator());
      var rock = RockTerrain.of(l.getChunkSource().getGenerator());
      var geo = SeamLayout.of(l);
      int side = Math.clamp(geo.faceIndexAt(target.getX()), 0, 5);
      String title = Galaxy.title(l);
      // Camera effects need a stable visual identity, independent of the private level seed.
      long scene = ((long) title.hashCode() << 32) ^ dim.hashCode() ^ geo.radius;
      Radio.send(
          p,
          b.ordinal(),
          describe(l)
              + ";"
              + title
              + ";"
              + dim
              + ";"
              + side
              + ";"
              + (geo.radius * 2)
              + ";"
              + (rock != null
                  ? RockProfile.TINT[rock.profile.style]
                  : env == Ecology.Kind.NATIVE ? b.rgb : env.rgb)
              + ";"
              + (target.getX() - geo.offsetX(side))
              + ";"
              + target.getZ()
              + ";"
              + scene);
      PlanetMap.of(l)
          .thenAccept(
              data ->
                  server.execute(
                      () -> {
                        Jump current = jumps.get(id);
                        if (current != null
                            && current.site.equals(site)
                            && p.level() != l
                            && ServerPlayNetworking.canSend(p, Radio.Terrain.ID))
                          ServerPlayNetworking.send(p, new Radio.Terrain(dim, data));
                      }));
    } catch (RuntimeException e) {
      if (jumps.remove(id) != null) {
        ship.locked = false;
        release(site);
      } else if (!tickets.containsKey(site))
        l.getChunkSource().removeTicketWithRadius(FarSkies.ARRIVAL, site.pos, 1);
      say(p, "Approach unavailable");
    }
  }

  static String describe(ServerLevel l) {
    var g = l.getChunkSource().getGenerator();
    var rock = RockTerrain.of(g);
    if (rock != null) return rock.title();
    var kind = Ecology.kind(g);
    return kind == Ecology.Kind.NATIVE ? Genesis.climate(CubeSettings.of(g)) : kind.label;
  }

  static Vec3 approach(Jump j) {
    var world = j.site.level;
    var c = j.site.pos;
    int x = j.target.getX(), z = j.target.getZ();
    for (int k = 0; k < 10; k++) {
      if (k != 0) {
        x = c.getMiddleBlockX() + ((k - 1) % 3 - 1) * 4;
        z = c.getMiddleBlockZ() + ((k - 1) / 3 - 1) * 4;
      }
      int top = world.getMinY();
      for (int a = -1; a <= 1; a++)
        for (int b = -1; b <= 1; b++)
          top = Math.max(top, world.getHeight(Heightmap.Types.MOTION_BLOCKING, x + a, z + b));
      if (top < world.getMinY() + 3 || top > world.getMaxY() - 12) continue;
      var v = new Vec3(x + .5, top + 3.5, z + .5);
      if (clear(world, v)) return v;
    }
    return null;
  }

  static void finish(Jump j, boolean valid) {
    var p = j.p;
    var l = j.site.level;
    try {
      if (!valid
          || j.ready.isCompletedExceptionally()
          || l.getChunkSource().getChunkNow(j.site.pos.x(), j.site.pos.z()) == null) {
        if (!p.isPassenger() && p.isAlive() && !p.isCreative())
          p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 1200));
        Radio.send(p, Radio.ABORT, "Flight cancelled");
        return;
      }
      Vec3 v = approach(j);
      if (v == null) {
        Radio.send(p, Radio.ABORT, "No clear approach");
        return;
      }
      // With the altitude check disabled a pilot can select the site they just arrived at.
      // Use the resolved approach since terrain can force a different landing point.
      if (j.local && j.ship.position().distanceToSqr(v) < 4.0) {
        Radio.send(p, Radio.ABORT, "Already at this site. No supplies used.");
        return;
      }
      // Recheck on arrival. Items can move during the movie. Never increase a quoted fare.
      var plan = Expedition.plan(p);
      boolean fresh = j.discovery && Galaxy.of(l.getServer()).frontier() == j.signal;
      Supplies due = plan.cost(j.local, j.reserve, fresh).cap(j.quoted);
      String reason = plan.blocked(due, fresh);
      if (!reason.isEmpty()) {
        Radio.send(p, Radio.ABORT, reason);
        return;
      }
      remember(p);
      p.stopRiding();
      j.ship.discard();
      p.resetFallDistance();
      boolean ok = p.teleportTo(l, v.x, v.y, v.z, Set.of(), p.getYRot(), 10, false);
      p.setDeltaMovement(Vec3.ZERO);
      p.resetFallDistance();
      if (p.isAlive() && !p.isPassenger() && !board(p, ok ? v : p.position()))
        p.addEffect(new MobEffectInstance(MobEffects.SLOW_FALLING, 1200));
      if (ok) Expedition.spend(p, due);
      Expedition.report(p, true);
      Radio.send(p, ok ? Radio.ARRIVE : Radio.ABORT, ok ? Galaxy.title(l) : "Transfer refused");
      cooldown.put(p.getUUID(), l.getServer().getTickCount() + 20);
    } finally {
      j.ship.locked = false;
      release(j.site);
    }
  }

  static void release(Site s) {
    if (tickets.merge(s, -1, Integer::sum) <= 0) {
      tickets.remove(s);
      s.level.getChunkSource().removeTicketWithRadius(FarSkies.ARRIVAL, s.pos, 1);
    }
  }

  static void tick(MinecraftServer server) {
    Galaxy.maintain(server);
    if (jumps.isEmpty()) return;
    var it = jumps.values().iterator();
    while (it.hasNext()) {
      Jump j = it.next();
      j.age++;
      var p = j.p;
      boolean valid =
          p.isAlive()
              && p.getVehicle() == j.ship
              && p.isHolding(FarSkies.CORE)
              && j.age < 1200
              && server.getPlayerList().getPlayer(p.getUUID()) == p;
      if (valid && Expedition.active(p) && Expedition.damageSeconds(p) > 0) valid = false;
      if (valid && ((!j.skip && j.age < 144) || !j.ready.isDone())) continue;
      it.remove();
      finish(j, valid);
    }
  }

  static void disconnect(ServerPlayer p) {
    Expedition.disconnect(p);
    Jump j = jumps.remove(p.getUUID());
    cooldown.remove(p.getUUID());
    nextMap.remove(p.getUUID());
    if (j != null) {
      j.ship.locked = false;
      release(j.site);
    }
  }

  static void stop() {
    for (var j : jumps.values()) {
      j.ship.locked = false;
      release(j.site);
    }
    Expedition.clear();
    jumps.clear();
    cooldown.clear();
    nextMap.clear();
    tickets.clear();
  }
}
