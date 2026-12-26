package dev.farskies.client;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.pipeline.*;
import com.mojang.renderpearl.api.textures.*;
import dev.cubism.client.render.CubeSky;
import dev.farskies.SystemChart;
import java.util.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.BindGroupLayouts;
import org.joml.*;

/** One reusable copy of the faded frame. The depth test excludes nearby geometry. */
public final class Limb {
  private static final RenderPipeline SOFT =
      RenderPipeline.builder()
          .withLocation(SystemChart.ident("pipeline/limb"))
          .withVertexShader(SystemChart.ident("core/limb"))
          .withFragmentShader(SystemChart.ident("core/limb"))
          .withBindGroupLayout(BindGroupLayouts.GLOBALS)
          .withBindGroupLayout(BindGroupLayouts.DYNAMIC_TRANSFORMS)
          .withBindGroupLayout(BindGroupLayouts.PROJECTION)
          .withBindGroupLayout(BindGroupLayouts.IN_SAMPLER)
          .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
          .withCull(false)
          .withColorTargetState(ColorTargetState.DEFAULT)
          .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
          .build();
  private static final Matrix4f view = new Matrix4f(), frame = new Matrix4f();
  private static final Vector4f info = new Vector4f();
  private static final Vector3f zero = new Vector3f();
  private static GpuTexture source;
  private static GpuTextureView copy;
  private static boolean pending, failed;

  public static void capture(Matrix4f m, float radius, float orbit) {
    pending = orbit > .02f && Preferences.on[5] && !failed && CubeSky.active();
    if (pending) {
      frame.set(m);
      view.set(RenderSystem.getModelViewStack());
      info.set(radius, orbit, 0, 0);
    }
  }

  public static void reset() {
    pending = false;
    failed = false;
    if (copy != null) copy.close();
    if (source != null) source.close();
    copy = null;
    source = null;
  }

  public static void flush() {
    if (!pending) return;
    pending = false;
    var target = Minecraft.getInstance().gameRenderer.mainRenderTarget();
    var color = target.getColorTextureView();
    var depth = target.getDepthTextureView();
    if (color == null || depth == null || color.isClosed() || depth.isClosed()) return;
    int w = color.getWidth(0), h = color.getHeight(0);
    if (w < 1 || h < 1 || depth.getWidth(0) != w || depth.getHeight(0) != h) return;
    var device = RenderSystem.getDevice();
    try {
      var format = color.texture().getFormat();
      if (copy == null
          || copy.isClosed()
          || source.getWidth(0) != w
          || source.getHeight(0) != h
          || source.getFormat() != format) {
        reset();
        source =
            device.createTexture(
                "Far Skies optical blend",
                GpuTexture.USAGE_COPY_DST | GpuTexture.USAGE_TEXTURE_BINDING,
                format,
                w,
                h,
                1,
                1);
        copy = device.createTextureView(source);
        org.slf4j.LoggerFactory.getLogger("farskies").info("Orbital focus active at {}x{}", w, h);
      }
      var encoder = device.createCommandEncoder();
      encoder.copyTextureToTexture(color.texture(), source, 0, 0, 0, 0, 0, w, h);
      var layout =
          RenderPassLayout.simple(
              "Far Skies aerial perspective", format, depth.texture().getFormat());
      var transforms = RenderSystem.getDynamicUniforms().writeTransform(view, info, zero, frame);
      try (var pass =
          encoder.createRenderPass(
              () -> "Far Skies aerial perspective",
              layout,
              color,
              Optional.empty(),
              depth,
              OptionalDouble.empty())) {
        pass.setPipeline(RenderSystem.getCompiledPipeline(SOFT, pass.activeSubpass()));
        RenderSystem.bindDefaultUniforms(pass);
        pass.setUniform("DynamicTransforms", transforms);
        pass.setUniform(
            "InSampler", copy, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR));
        pass.draw(3, 1, 0, 0);
      }
    } catch (RuntimeException e) {
      failed = true;
      org.slf4j.LoggerFactory.getLogger("farskies")
          .warn("Orbital focus unavailable for this renderer", e);
    }
  }
}
