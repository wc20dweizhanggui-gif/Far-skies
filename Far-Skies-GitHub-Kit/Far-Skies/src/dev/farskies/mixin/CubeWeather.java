package dev.farskies.mixin;

import dev.cubism.client.SeamClient;
import dev.cubism.client.render.*;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = CubeClouds.class, remap = false)
abstract class CubeWeather {
  @Inject(method = "forEachShown", at = @At("HEAD"), cancellable = true)
  private static void farskies$skip(CallbackInfo ci) {
    var shape = SeamClient.layout;
    if (shape != null && CubeSky.active() && (shape.radius <= 96 || CubeSky.orbit() > .76f))
      ci.cancel();
  }
}
