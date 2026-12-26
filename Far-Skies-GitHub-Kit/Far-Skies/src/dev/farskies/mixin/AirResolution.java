package dev.farskies.mixin;

import dev.farskies.client.Preferences;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;

@Mixin(targets = "dev.cubism.client.render.CubeSky", remap = false)
abstract class AirResolution {
  @ModifyConstant(method = "renderAirOffscreen", constant = @Constant(intValue = 2))
  private static int farskies$orbit(int scale) {
    return Preferences.fastAir() ? 3 : scale;
  }

  @ModifyConstant(method = "renderAirOffscreen", constant = @Constant(intValue = 4))
  private static int farskies$ground(int scale) {
    return Preferences.fastAir() ? 6 : scale;
  }
}
