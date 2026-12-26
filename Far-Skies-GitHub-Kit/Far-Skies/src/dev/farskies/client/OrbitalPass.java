package dev.farskies.client;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.pipeline.RenderPassLayout;
import com.mojang.renderpearl.api.textures.*;
import dev.cubism.client.render.CubeSky;
import java.util.*;
import net.minecraft.client.Minecraft;
import org.slf4j.LoggerFactory;

/**
 * Queue one draw at the boundary between resolved world color and the HUD. The direct path tests
 * the game's depth attachment without writing to it. Isolated mode uses a private copy.
 */
public final class OrbitalPass {
  private static final org.joml.Matrix4f view = new org.joml.Matrix4f();
  private static final org.slf4j.Logger LOG = LoggerFactory.getLogger("farskies");
  private static GpuTexture copy;
  private static GpuTextureView depth;
  private static boolean pending, fallback, failed, logged;
  public static boolean readOnly, compositing;

  public static void schedule() {
    pending = CubeSky.orbit() > 0 && !failed;
    if (pending) view.set(RenderSystem.getModelViewStack());
  }

  private static void release() {
    if (depth != null && !depth.isClosed()) depth.close();
    if (copy != null && !copy.isClosed()) copy.close();
    depth = null;
    copy = null;
  }

  public static void reset() {
    pending = fallback = failed = logged = false;
    release();
    SpaceSky.reset();
  }

  public static boolean available() {
    return !failed;
  }

  public static String status() {
    return failed
        ? "Inactive"
        : (fallback ? "Auto fallback" : Preferences.isolated() ? "Isolated" : "Read-only");
  }

  public static void flush() {
    if (!pending) return;
    pending = false;
    if (!CubeSky.active()) return;
    try {
      var main = Minecraft.getInstance().gameRenderer.mainRenderTarget();
      var color = main.getColorTextureView();
      var src = main.getDepthTextureView();
      if (color == null || src == null || color.isClosed() || src.isClosed()) return;
      int w = color.getWidth(0), h = color.getHeight(0);
      if (w < 1 || h < 1 || src.getWidth(0) != w || src.getHeight(0) != h) return;
      var device = RenderSystem.getDevice();
      var encoder = device.createCommandEncoder();
      boolean isolate = Preferences.isolated() || fallback;
      var z = src.texture();
      if (isolate) {
        if (copy == null
            || copy.isClosed()
            || depth == null
            || depth.isClosed()
            || copy.getWidth(0) != w
            || copy.getHeight(0) != h
            || copy.getFormat() != z.getFormat()) {
          release();
          copy =
              device.createTexture(
                  "Far Skies private depth",
                  GpuTexture.USAGE_COPY_DST
                      | GpuTexture.USAGE_RENDER_ATTACHMENT
                      | GpuTexture.USAGE_TEXTURE_BINDING,
                  z.getFormat(),
                  w,
                  h,
                  1,
                  1);
          depth = device.createTextureView(copy);
        }
        encoder.copyTextureToTexture(z, copy, 0, 0, 0, 0, 0, w, h);
      }
      var layout =
          RenderPassLayout.simple("Far Skies orbit", color.texture().getFormat(), z.getFormat());
      try (var pass =
          encoder.createRenderPass(
              () -> "Far Skies orbit",
              layout,
              color,
              Optional.empty(),
              isolate ? depth : src,
              OptionalDouble.empty())) {
        RenderSystem.bindDefaultUniforms(pass);
        var stack = RenderSystem.getModelViewStack();
        stack.pushMatrix();
        try {
          stack.set(view);
          compositing = true;
          readOnly = !isolate;
          CubeSky.renderPlanet(pass);
        } finally {
          compositing = false;
          readOnly = false;
          stack.popMatrix();
        }
      }
      if (!logged) {
        logged = true;
        LOG.info("Orbital composite {} at {}x{}", status(), w, h);
      }
    } catch (RuntimeException e) {
      if (!Preferences.isolated() && !fallback) {
        fallback = true;
        logged = false;
        LOG.warn("Retrying with isolated orbital depth", e);
      } else {
        failed = true;
        LOG.warn("Orbital composite unavailable, keeping terrain visible", e);
      }
    }
  }
}
