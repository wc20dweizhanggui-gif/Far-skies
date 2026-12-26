// Adapted from Cubism 0.5.1 by Coolpick (MIT).
package dev.cubism.client.render;

import com.mojang.blaze3d.pipeline.RenderPipeline;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.ByteBufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import dev.cubism.client.SeamClient;
import dev.cubism.cube.SeamLayout;
import dev.cubism.worldgen.PlanetMap;
import java.nio.ByteBuffer;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.client.renderer.texture.TextureProvider;
import net.minecraft.resources.Identifier;
import org.slf4j.LoggerFactory;

public final class PlanetView {
  static final RenderPipeline PIPELINE = PlanetView.planet("planet", true);
  static final RenderPipeline CLEAR_DEPTH = PlanetView.clearDepth();
  static final RenderPipeline PIPELINE_NO_DEPTH = PlanetView.planet("planet_no_depth", false);
  private static final RenderPipeline OVERLAY = planet("planet_overlay", true);

  public static void drawOverlay(
      com.mojang.renderpearl.api.commands.RenderPass pass,
      org.joml.Matrix4f frame,
      org.joml.Vector3f sun,
      org.joml.Vector4f color) {
    var buffer = mesh();
    if (buffer == null) return;
    var uniforms =
        RenderSystem.getDynamicUniforms()
            .writeTransform(RenderSystem.getModelViewMatrixCopy(), color, sun, frame);
    pass.setPipeline(RenderSystem.getCompiledPipeline(OVERLAY, pass.activeSubpass()));
    RenderSystem.bindDefaultUniforms(pass);
    pass.setUniform("DynamicTransforms", uniforms);
    pass.setVertexBuffer(0, buffer.slice());
    pass.draw(vertices, 1, 0, 0);
  }

  public static final Identifier TEXTURE =
      Identifier.fromNamespaceAndPath((String) "cubism", (String) "dynamic/planet");
  private static final int TEXTURE_OFFSET = 1024;
  private static CpuTexture texture;
  private static byte[] data;
  private static GpuBuffer mesh;
  private static int vertices;
  private static SeamLayout builtFor;

  private static RenderPipeline planet(String name, boolean depth) {
    RenderPipeline.Builder builder =
        RenderPipeline.builder(
                (RenderPipeline.Snippet[])
                    new RenderPipeline.Snippet[] {dev.farskies.mixin.SkyAccess.farskies$matrices()})
            .withLocation(
                Identifier.fromNamespaceAndPath((String) "cubism", (String) ("pipeline/" + name)))
            .withVertexShader(
                Identifier.fromNamespaceAndPath((String) "cubism", (String) "core/planet"))
            .withFragmentShader(
                Identifier.fromNamespaceAndPath((String) "cubism", (String) "core/planet"))
            .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
            .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
            .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT));
    if (depth) {
      builder.withDepthStencilState(
          new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, !name.equals("planet_overlay")));
    }
    return builder.build();
  }

  private static RenderPipeline clearDepth() {
    return RenderPipeline.builder(
            (RenderPipeline.Snippet[])
                new RenderPipeline.Snippet[] {dev.farskies.mixin.SkyAccess.farskies$matrices()})
        .withLocation(
            Identifier.fromNamespaceAndPath(
                (String) "cubism", (String) "pipeline/planet_clear_depth"))
        .withVertexShader(
            Identifier.fromNamespaceAndPath((String) "cubism", (String) "core/planet"))
        .withFragmentShader(
            Identifier.fromNamespaceAndPath((String) "cubism", (String) "core/planet"))
        .withShaderDefine("CLEAR_DEPTH")
        .withVertexBinding(0, DefaultVertexFormat.POSITION_COLOR)
        .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
        .withColorTargetState(new ColorTargetState(Optional.empty(), 0))
        .withDepthStencilState(new DepthStencilState(CompareOp.ALWAYS_PASS, true))
        .build();
  }

  private PlanetView() {}

  public static void load(byte[] bytes) {
    if (data == bytes || data != null && java.util.Arrays.equals(data, bytes)) return;
    PlanetView.close();
    data = bytes;
  }

  public static void close() {
    if (mesh != null) {
      if (!mesh.isClosed()) {
        mesh.close();
      }
      mesh = null;
    }
    builtFor = null;
    vertices = 0;
  }

  public static void clear() {
    PlanetView.close();
    data = null;
  }

  static GpuBuffer mesh() {
    PlanetView.prepare();
    return mesh != null && !mesh.isClosed() ? mesh : null;
  }

  static void prepare() {
    SeamLayout layout = SeamClient.layout;
    if (data == null || layout == null || mesh != null && !mesh.isClosed() && builtFor == layout) {
      return;
    }
    PlanetView.close();
    PlanetView.build(layout, data);
    builtFor = layout;
  }

  public static boolean readyFor(SeamLayout it) {
    return builtFor == it && mesh != null && !mesh.isClosed();
  }

  static int vertices() {
    return vertices;
  }

  private static void build(SeamLayout layout, byte[] bytes) {
    int faces = SeamLayout.FACES.length;
    double[] bounds = PlanetMap.bounds(layout);
    int cells = bounds.length - 1;
    if (bytes.length != faces * cells * cells * 6) {
      LoggerFactory.getLogger((String) "cubism")
          .warn(
              "Planet map has {} bytes, expected {}",
              (Object) bytes.length,
              (Object) (faces * cells * cells * 6));
      data = null;
      return;
    }
    ByteBuffer in = ByteBuffer.wrap(bytes);
    int[][] height = new int[faces][cells * cells];
    int[][] color = new int[faces][cells * cells];
    boolean[][] cold = new boolean[faces][cells * cells];
    for (int face = 0; face < faces; ++face) {
      for (int n = 0; n < cells * cells; ++n) {
        height[face][n] = in.getShort();
        color[face][n] =
            0xFF000000 | (in.get() & 0xFF) << 16 | (in.get() & 0xFF) << 8 | in.get() & 0xFF;
        cold[face][n] = in.get() != 0;
      }
    }
    int radius = layout.radius;
    // Sample a continuous surface instead of separate columns with vertical walls.
    // Every border vertex converges on the same rounded cube, independently of face order.
    int n = cells + 1;
    int total = 6 * faces * cells * cells;
    fillTexture(layout, height, cold, cells, 0);
    try (var buffer = new ByteBufferBuilder(total * 16)) {
      var out =
          new BufferBuilder(
              buffer, PrimitiveTopology.TRIANGLES, DefaultVertexFormat.POSITION_COLOR);
      float[] vx = new float[n * n], vy = new float[n * n], vz = new float[n * n];
      int[] tint = new int[n * n];
      for (int face = 0; face < faces; face++) {
        var m = layout.rotation(face);
        for (int i = 0; i < n; i++)
          for (int j = 0; j < n; j++) {
            int a = Math.max(i - 1, 0) * cells, bx = Math.min(i, cells - 1) * cells;
            int c = Math.max(j - 1, 0), d = Math.min(j, cells - 1);
            var h = height[face];
            var rgb = color[face];
            int k = i * n + j;
            double u = bounds[i], v = bounds[j];
            double shore = Math.min(radius - Math.abs(u), radius - Math.abs(v));
            // A full height mountain would tower over a small cube and fold
            // the projection back over the seam. Ease out relief before the edge.
            double weight = Math.clamp(shore / (radius * .32), 0, 1);
            weight = weight * weight * (3 - 2 * weight);
            double lift = (h[a + c] + h[a + d] + h[bx + c] + h[bx + d]) * .25;
            double edge = Math.min(radius * .19, layout.edgeRounding());
            double valley = Math.clamp((edge - shore) / edge, 0, 1);
            double y =
                radius
                    + Math.clamp(
                            (lift - 3) * Math.min(1, radius / 860.0), -radius * .045, radius * .070)
                        * weight
                    - edge * .255 * valley * valley;
            u *= y / radius;
            v *= y / radius;
            vx[k] = (float) (m[0] * u + m[1] * y + m[2] * v);
            vy[k] = (float) (m[3] * u + m[4] * y + m[5] * v);
            vz[k] = (float) (m[6] * u + m[7] * y + m[8] * v);
            tint[k] =
                0xff000000 | mean(mean(rgb[a + c], rgb[a + d]), mean(rgb[bx + c], rgb[bx + d]));
          }
        for (int i = 0; i < cells; i++)
          for (int j = 0; j < cells; j++) {
            int k = i * n + j;
            emit(out, vx, vy, vz, tint, k);
            emit(out, vx, vy, vz, tint, k + 1);
            emit(out, vx, vy, vz, tint, k + n + 1);
            emit(out, vx, vy, vz, tint, k);
            emit(out, vx, vy, vz, tint, k + n + 1);
            emit(out, vx, vy, vz, tint, k + n);
          }
      }
      try (var view = out.buildOrThrow()) {
        mesh =
            RenderSystem.getDevice().createBuffer(() -> "Orbital terrain", 32, view.vertexBuffer());
        vertices = total;
      }
    }
  }

  private static int mean(int a, int b) {
    return (a & b) + (((a ^ b) & 0xfefefe) >>> 1);
  }

  private static void emit(BufferBuilder out, float[] x, float[] y, float[] z, int[] c, int i) {
    out.addVertex(x[i], y[i], z[i]).setColor(c[i]);
  }

  private static void fillTexture(
      SeamLayout layout, int[][] top, boolean[][] cellCold, int grid, int extra) {
    int cells = 64;
    CpuTexture target = texture;
    if (target == null) {
      target =
          new CpuTexture(() -> "Cube planet columns", cells * SeamLayout.FACES.length, cells + 1);
      Minecraft.getInstance()
          .getTextureManager()
          .registerProvider(
              TEXTURE, (TextureProvider) new ExternalTextureProvider(target.resources()));
      texture = target;
    }
    int radius = layout.radius;
    int highest = Integer.MIN_VALUE;
    for (int face = 0; face < SeamLayout.FACES.length; ++face) {
      int[] m = layout.rotation(face);
      for (int i = 0; i < cells; ++i) {
        double u = (double) (-radius) + 2.0 * (double) radius * ((double) i + 0.5) / (double) cells;
        for (int j = 0; j < cells; ++j) {
          double v =
              (double) (-radius) + 2.0 * (double) radius * ((double) j + 0.5) / (double) cells;
          double[] c =
              new double[] {
                (double) m[0] * u + (double) (m[1] * radius) + (double) m[2] * v,
                (double) m[3] * u + (double) (m[4] * radius) + (double) m[5] * v,
                (double) m[6] * u + (double) (m[7] * radius) + (double) m[8] * v
              };
          int axis =
              Math.abs(c[0]) >= Math.abs(c[1]) && Math.abs(c[0]) >= Math.abs(c[2])
                  ? 0
                  : (Math.abs(c[1]) >= Math.abs(c[2]) ? 1 : 2);
          int x =
              (axis * 2 + (c[axis] < 0.0 ? 1 : 0)) * cells
                  + PlanetView.texel(c[axis == 0 ? 1 : 0], radius);
          int y = PlanetView.texel(c[axis == 2 ? 1 : 2], radius);
          int cell = (i * grid / cells) * grid + (j * grid / cells);
          int height = top[face][cell];
          highest = Math.max(highest, height);
          target.getPixels().setPixel(x, y, PlanetView.packed(height, cellCold[face][cell]));
        }
      }
    }
    target.getPixels().setPixel(0, cells, PlanetView.packed(layout.edgeRounding(), false));
    target.getPixels().setPixel(1, cells, PlanetView.packed(highest, false));
    target.upload();
  }

  private static int texel(double along, int radius) {
    return Math.clamp(
        (long) ((int) Math.floor((along + (double) radius) / (2.0 * (double) radius) * 64.0)),
        0,
        63);
  }

  private static int packed(int value, boolean cold) {
    int stored = Math.clamp((long) (value + 1024), 0, 65535);
    return 0xFF000000 | (stored & 0xFF) << 16 | stored >> 8 << 8 | (cold ? 255 : 0);
  }
}
