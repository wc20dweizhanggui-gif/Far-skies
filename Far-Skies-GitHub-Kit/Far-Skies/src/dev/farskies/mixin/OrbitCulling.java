package dev.farskies.mixin;

import dev.cubism.client.SeamClient;
import dev.cubism.client.render.*;
import dev.cubism.cube.SeamLayout;
import net.minecraft.world.phys.Vec3;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Keep distant live chunks out of the orbital image only once the map is available. Never cull the
 * space layer, and never change server tracking, storage or world generation.
 */
@Mixin(value = SeamClient.class, remap = false)
abstract class OrbitCulling {
  @Inject(method = "faceHidden", at = @At("HEAD"), cancellable = true)
  private static void farskies$deep(
      SeamLayout shape, Vec3 camera, int index, CallbackInfoReturnable<Boolean> result) {
    if (index >= 0
        && index < 6
        && CubeSky.active()
        && CubeSky.orbit() > .91f
        && shape == SeamClient.layout
        && shape.inSpace((int) camera.x, (int) camera.z)
        && dev.farskies.client.OrbitalPass.available()
        && PlanetView.readyFor(shape)) result.setReturnValue(true);
  }
}
