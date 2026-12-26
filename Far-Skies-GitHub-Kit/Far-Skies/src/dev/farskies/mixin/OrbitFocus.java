package dev.farskies.mixin;

import com.mojang.renderpearl.api.commands.RenderPass;
import dev.cubism.client.render.*;
import dev.farskies.client.*;
import org.joml.*;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(value = CubeSky.class, remap = false)
abstract class OrbitFocus {
  @Shadow @Final private static Matrix4f FRAME;
  @Shadow @Final private static Vector3f SUN;
  @Shadow private static float radius;
  @Shadow private static float starMax;
  @Shadow private static float planetSkyEnd;

  @Inject(method = "renderPlanet", at = @At("HEAD"), cancellable = true)
  private static void farskies$focus(RenderPass pass, CallbackInfo ci) {
    float orbit = CubeSky.orbit();
    if (OrbitalPass.compositing) SpaceSky.draw(pass, FRAME, SUN, orbit);
    if (OrbitalPass.readOnly) {
      PlanetView.drawOverlay(pass, FRAME, SUN, new Vector4f(radius, starMax, orbit, planetSkyEnd));
      ci.cancel();
    }
    Limb.capture(FRAME, radius, orbit);
  }
}
