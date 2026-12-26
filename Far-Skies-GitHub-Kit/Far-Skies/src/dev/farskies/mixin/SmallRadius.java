package dev.farskies.mixin;

import dev.cubism.cube.CubePlanetMath;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(value = CubePlanetMath.class, remap = false)
abstract class SmallRadius {
  @ModifyConstant(method = "getRadiusBlocks", constant = @Constant(intValue = 7))
  private static int farskies$fourChunks(int old) {
    return 4;
  }
}
