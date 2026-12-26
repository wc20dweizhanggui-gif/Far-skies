package dev.farskies.mixin;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import net.minecraft.client.renderer.pipeline.RenderPipelines;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(RenderPipelines.class)
public interface SkyAccess {
  @Accessor("MATRICES_FOG_SNIPPET")
  static RenderPipeline.Snippet farskies$matrices() {
    throw new AssertionError();
  }
}
