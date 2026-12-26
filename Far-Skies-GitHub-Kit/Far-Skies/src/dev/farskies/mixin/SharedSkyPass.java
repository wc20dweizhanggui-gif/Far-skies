package dev.farskies.mixin;

import com.mojang.renderpearl.api.textures.GpuTextureView;
import dev.cubism.client.render.CubeSky;
import dev.farskies.client.OrbitalPass;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.*;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Leave Iris' private sky framebuffer untouched. Some packs do not expose a basic sky pass. */
@Mixin(targets = "dev.cubism.client.compat.iris.IrisLink", remap = false)
abstract class SharedSkyPass {
  @Inject(method = "skyColor", at = @At("HEAD"), cancellable = true)
  private static void farskies$queue(CallbackInfoReturnable<GpuTextureView> ci) {
    if (!CubeSky.active()) return;
    OrbitalPass.schedule();
    ci.setReturnValue(null);
  }
}
