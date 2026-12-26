package dev.farskies.mixin;

import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import dev.farskies.client.PackCheck;
import org.spongepowered.asm.mixin.*;
import org.spongepowered.asm.mixin.injection.At;

/**
 * Complementary marches its distant shell past the outline of a small cube. Fade that shell as the
 * orbital pass takes over. Unknown pack signatures pass through.
 */
@Mixin(targets = "dev.cubism.client.compat.iris.CubeShaderPatch", remap = false)
abstract class CloudShell {
  @Shadow @Final private static String TIME_ANCHOR;
  @Shadow @Final private static String SUN_ANGLE;
  @Shadow @Final private static String SUN_DEFINE;

  @org.spongepowered.asm.mixin.injection.Inject(method = "finishPack", at = @At("RETURN"))
  private static void farskies$finish(
      org.spongepowered.asm.mixin.injection.callback.CallbackInfo ci) {
    PackCheck.finish();
  }

  @org.spongepowered.asm.mixin.injection.Inject(
      method = "patch",
      at = @At("HEAD"),
      cancellable = true)
  private static void farskies$original(
      java.nio.file.Path path,
      String source,
      org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable<String> cir) {
    if (!dev.farskies.client.Preferences.patchShaders()
        || source == null
        || !PackCheck.accepts(path, TIME_ANCHOR, SUN_ANGLE, SUN_DEFINE)) cir.setReturnValue(source);
  }

  @ModifyReturnValue(
      method = {"patchReimaginedClouds", "patchUnboundClouds"},
      at = @At("RETURN"))
  private static String farskies$clouds(String src) {
    String start = "vec4 volumetricClouds = vec4(0.0);", end = "return volumetricClouds;";
    if (!src.contains("vec4 GetVolumetricClouds(")
        || !src.contains(start)
        || !src.contains(end)
        || !src.contains("cubismAlt(")) return src;
    return src.replace(
            start, start + "\nif (cubism_active != 0 && cubism_orbit > 0.67) return vec4(0.0);\n")
        .replace(
            end,
            "return volumetricClouds * (cubism_active == 0 ? 1.0 :"
                + " 1.0-smoothstep(0.24,0.67,cubism_orbit));");
  }
}
