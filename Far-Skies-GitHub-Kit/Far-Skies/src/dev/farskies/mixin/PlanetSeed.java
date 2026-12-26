package dev.farskies.mixin;

import com.llamalad7.mixinextras.injector.ModifyExpressionValue;
import com.llamalad7.mixinextras.sugar.Local;
import dev.cubism.worldgen.CubeSettings;
import dev.farskies.*;
import net.minecraft.server.level.*;
import net.minecraft.world.level.chunk.ChunkGenerator;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(ChunkMap.class)
abstract class PlanetSeed {
  @ModifyExpressionValue(
      method = "<init>",
      at = @At(value = "INVOKE", target = "Lnet/minecraft/server/level/ServerLevel;getSeed()J"))
  private long farskies$seed(
      long seed,
      @Local(argsOnly = true) ServerLevel level,
      @Local(argsOnly = true) ChunkGenerator generator) {
    var b = SystemChart.at(level);
    if (b == null) return seed;
    var type = level.dimensionTypeRegistration();
    long n = Galaxy.number(level);
    if (type.is(Galaxy.TYPE)) {
      long key = Galaxy.seed(seed, n);
      if (n == 0 && generator instanceof CubeSettings.Holder h)
        h.cubism$setSettings(Galaxy.settings(seed, 0));
      // Remote settings are already selected in Galaxy.open, including the save migration.
      if (n > 0) {
        if (CubeSettings.of(generator).diameterChunks() < 8)
          RockTerrain.attach(generator, level, key);
        else Ecology.attach(generator, level, Galaxy.family(level.getServer(), seed, n), key);
      }
      return key;
    }
    if (type.unwrapKey().isEmpty()) return seed ^ b.salt;
    int scale = Genesis.auto(type);
    String variant = type.unwrapKey().orElseThrow().identifier().toString();
    if ((variant.equals("cubism:cube_overworld_genesis")
            || variant.equals("cubism:cube_overworld_giant"))
        && generator instanceof CubeSettings.Holder h)
      h.cubism$setSettings(Genesis.legacy(seed, b, variant.endsWith("giant") ? 3 : 1));
    if (scale > 0 && generator instanceof CubeSettings.Holder holder)
      holder.cubism$setSettings(Genesis.roll(seed, b, scale));
    if (b != SystemChart.HOME
        && (scale > 0 || type.is(Galaxy.EDITED) || variant.equals("cubism:cube_overworld_atlas"))) {
      var cfg = CubeSettings.of(generator);
      if (type.is(Galaxy.EDITED) && cfg.diameterChunks() < 8)
        RockTerrain.attach(generator, level, seed ^ b.salt);
      else if (!type.is(Galaxy.EDITED) || !cfg.faceBiomes().isEmpty())
        Ecology.attach(
            generator, level, Ecology.local(seed, b, variant.endsWith("atlas")), seed ^ b.salt);
    }
    return seed ^ b.salt;
  }
}
