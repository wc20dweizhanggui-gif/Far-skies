package dev.farskies;

import static net.minecraft.world.level.block.Blocks.*;

import dev.cubism.cube.SeamLayout;
import dev.cubism.worldgen.CubeSettings;
import java.util.EnumSet;
import net.minecraft.core.*;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.biome.*;
import net.minecraft.world.level.block.*;
import net.minecraft.world.level.chunk.*;
import net.minecraft.world.level.levelgen.Heightmap;

/** Dry satellites skip the normal Overworld terrain and feature pipeline entirely. */
public final class RockTerrain {
  public interface Access {
    RockTerrain farskies$rock();

    void farskies$rock(RockTerrain terrain);
  }

  public static RockTerrain of(ChunkGenerator gen) {
    return gen instanceof Access a ? a.farskies$rock() : null;
  }

  public static void attach(ChunkGenerator g, ServerLevel l, long seed) {
    if (g instanceof Access a) a.farskies$rock(new RockTerrain(l, CubeSettings.of(g), seed));
  }

  private static final Block[][] STONE_TYPES = {
    {STONE, ANDESITE, TUFF, COBBLESTONE},
    {BASALT, BLACKSTONE, SMOOTH_BASALT, TUFF},
    {CALCITE, DIORITE, TUFF, DRIPSTONE_BLOCK},
    {RED_SANDSTONE, GRANITE, TERRACOTTA, SMOOTH_RED_SANDSTONE}
  };
  private static final Block[] ORES = {
    COPPER_ORE, COAL_ORE, IRON_ORE, LAPIS_ORE, REDSTONE_ORE, GOLD_ORE
  };
  public final RockProfile profile;
  public final SeamLayout layout;
  public final Holder<Biome> empty;

  private RockTerrain(ServerLevel level, CubeSettings cfg, long seed) {
    layout = SeamLayout.of(cfg);
    empty = level.registryAccess().lookupOrThrow(Registries.BIOME).getOrThrow(Biomes.THE_VOID);
    profile = profile(cfg, seed);
  }

  public static RockProfile profile(CubeSettings cfg, long seed) {
    return new RockProfile(
        seed,
        cfg.diameterChunks() * 8,
        cfg.temperature(),
        cfg.humidity(),
        cfg.land(),
        cfg.edgeRounding());
  }

  public String title() {
    return RockProfile.STYLES[profile.style];
  }

  public String bearing(ServerLevel level, BlockPos at) {
    int f = layout.faceIndexAt(at.getX());
    if (f < 0 || f >= 6 || layout.inSpace(at.getX(), at.getZ())) return "Land to prospect";
    int u = at.getX() - layout.offsetX(f), z = at.getZ();
    // Never request a chunk for a survey. A distant seam is a geological prediction.
    // In loaded chunks, skip markers whose central ore has already been removed.
    var p =
        profile.nearest(
            f,
            u,
            z,
            site -> {
              int x = site.x() + layout.offsetX(f);
              var chunk = level.getChunkSource().getChunkNow(x >> 4, site.z() >> 4);
              if (chunk == null) return true;
              int y = profile.height(f, site.x(), site.z()) - site.depth();
              return chunk.getBlockState(new BlockPos(x, y, site.z())).is(ORES[site.metal()]);
            });
    if (p == null) return "No fresh traces on this face";
    return RockProfile.METALS[p.metal()]
        + "  /  X "
        + signed(p.x() - u)
        + "  Z "
        + signed(p.z() - z)
        + "  /  "
        + (p.depth() == 0 ? "surface" : p.depth() + " down");
  }

  private static String signed(int n) {
    return n > 0 ? "+" + n : "" + n;
  }

  public ChunkAccess fill(ChunkAccess chunk) {
    var cp = chunk.getPos();
    if (layout.emptyChunk(cp)) return chunk;
    int f = layout.faceIndexAt(cp.getMiddleBlockX());
    if (f < 0 || f >= 6) return chunk;
    int ox = layout.offsetX(f), r = layout.radius;
    var pos = new BlockPos.MutableBlockPos();
    var blocks = STONE_TYPES[profile.style];
    // Only the face with the dominant axis owns a given voxel. Include ties on that face.
    for (int x = cp.getMinBlockX(); x <= cp.getMaxBlockX(); x++)
      for (int z = cp.getMinBlockZ(); z <= cp.getMaxBlockZ(); z++) {
        int u = x - ox, across = Math.max(Math.abs(u), Math.abs(z));
        if (across >= r) continue;
        int top = profile.height(f, u, z), floor = layout.centerY + across;
        if (!layout.insideWedge(x, floor, z)) floor++;
        var site = profile.nearest(f, u, z);
        boolean seam = Math.abs(site.x() - u) <= 1 && Math.abs(site.z() - z) <= 1;
        for (int y = floor; y <= top; y++) {
          int d = top - y;
          int ore = seam && d <= 4 ? RockProfile.ore(site, u, z, d) : -1;
          Block material;
          if (y <= layout.centerY + 1) material = BEDROCK;
          else if (ore >= 0) material = ORES[ore];
          else if (d > r / 2) material = DEEPSLATE;
          else {
            int b = profile.band(f, u, z, y);
            material = blocks[b < 2 ? 1 : b == 8 ? 2 : b == 5 && d < 2 ? 3 : 0];
          }
          chunk.setBlockState(pos.set(x, y, z), material.defaultBlockState(), 0);
        }
      }
    Heightmap.primeHeightmaps(
        chunk, EnumSet.of(Heightmap.Types.OCEAN_FLOOR_WG, Heightmap.Types.WORLD_SURFACE_WG));
    return chunk;
  }

  // Use the same seeded heights and rock colors on the star chart, in the approach and in orbit.
  public byte[] map(int n) {
    byte[] out = new byte[6 * n * n * 6];
    int i = 0, r = profile.radius;
    for (int f = 0; f < 6; f++)
      for (int a = 0; a < n; a++)
        for (int b = 0; b < n; b++) {
          int x = (2 * a + 1) * r / n - r, z = (2 * b + 1) * r / n - r;
          int y = profile.height(f, x, z);
          int height = y + 1 - layout.surfaceY, rgb = profile.color(f, x, z, y);
          out[i++] = (byte) (height >> 8);
          out[i++] = (byte) height;
          out[i++] = (byte) (rgb >> 16);
          out[i++] = (byte) (rgb >> 8);
          out[i++] = (byte) rgb;
          out[i++] = 0;
        }
    return out;
  }
}
