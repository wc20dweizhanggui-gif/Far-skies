package dev.farskies.mixin;

import dev.cubism.worldgen.CubeSettings;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(value = CubeSettings.class, remap = false)
abstract class SmallCodec {
  // Allow edited satellite widths to round-trip through the world preset codec.
  @ModifyConstant(method = "lambda$static$0", constant = @Constant(intValue = 7))
  private static int farskies$fourChunks(int old) {
    return 4;
  }
}
