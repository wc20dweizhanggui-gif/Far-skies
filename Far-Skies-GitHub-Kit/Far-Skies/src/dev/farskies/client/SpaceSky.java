package dev.farskies.client;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.pipeline.*;
import dev.farskies.SystemChart;
import net.minecraft.client.renderer.BindGroupLayouts;
import org.joml.*;

/**
 * A late sky for Iris packs which still draw low-altitude clouds in space. It is rendered into the
 * open sky only, before the planet, without sampling the pack's buffers.
 */
public final class SpaceSky {
  private static final RenderPipeline SKY =
      RenderPipeline.builder()
          .withLocation(SystemChart.ident("pipeline/space"))
          .withVertexShader(SystemChart.ident("core/space"))
          .withFragmentShader(SystemChart.ident("core/space"))
          .withBindGroupLayout(BindGroupLayouts.GLOBALS)
          .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
          .withBindGroupLayout(BindGroupLayouts.PROJECTION)
          .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
          .withCull(false)
          .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
          .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
          .build();
  private static boolean failed, shown;

  public static void reset() {
    failed = shown = false;
  }

  public static void draw(RenderPass pass, Matrix4f frame, Vector3f sun, float orbit) {
    if (failed || orbit <= .18f || Preferences.space == 1) return;
    if (Preferences.space == 0
        && Preferences.patchShaders()
        && dev.cubism.client.compat.iris.CubeShaderPatch.active()) return;
    try {
      var uniform =
          RenderSystem.getDynamicUniforms()
              .writeTransform(
                  RenderSystem.getModelViewMatrixCopy(), new Vector4f(1, 1, 1, orbit), sun, frame);
      pass.setPipeline(RenderSystem.getCompiledPipeline(SKY, pass.activeSubpass()));
      RenderSystem.bindDefaultUniforms(pass);
      pass.setUniform("DynamicTransforms", uniform);
      pass.draw(3, 1, 0, 0);
      if (!shown) {
        shown = true;
        org.slf4j.LoggerFactory.getLogger("farskies").info("Deep space sky active");
      }
    } catch (RuntimeException e) {
      failed = true;
      org.slf4j.LoggerFactory.getLogger("farskies").warn("Keeping shader pack sky", e);
    }
  }
}
