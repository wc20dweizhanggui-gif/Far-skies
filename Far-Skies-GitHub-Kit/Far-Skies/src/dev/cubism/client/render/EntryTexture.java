package dev.cubism.client.render;

import dev.farskies.SystemChart;
import dev.farskies.client.Entry;
import java.util.concurrent.*;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.ExternalTextureProvider;
import net.minecraft.resources.Identifier;

/**
 * Only one CPU frame can be in flight. The render thread uploads a completed frame and immediately
 * releases it to the worker for reuse. A slow frame skips time, never queues.
 */
public final class EntryTexture {
  public static final Identifier ID = SystemChart.ident("dynamic/atmosphere");
  private static final ExecutorService POOL =
      Executors.newSingleThreadExecutor(
          Thread.ofPlatform().daemon(true).name("Far Skies descent").priority(3).factory());
  private static CpuTexture image;
  private static CompletableFuture<Entry> movie;
  private static CompletableFuture<int[]> frame;
  private static int submitted;
  private static boolean visible;

  public static void begin(String[] fields) {
    int face = Math.clamp(Integer.parseInt(fields[3]), 0, 5);
    int size = Math.clamp(Integer.parseInt(fields[4]), 64, 16384);
    long seed = Long.parseLong(fields[8]);
    int rgb = Integer.parseInt(fields[5]);
    double x = Math.clamp(2. * Integer.parseInt(fields[6]) / size, -.96, .96);
    double z = Math.clamp(2. * Integer.parseInt(fields[7]) / size, -.96, .96);
    movie = CompletableFuture.supplyAsync(() -> new Entry(seed, face, rgb, x, z, size < 128), POOL);
    frame = null;
    submitted = -1;
    visible = false;
  }

  public static void stop() {
    if (frame != null) frame.cancel(false);
    if (movie != null) movie.cancel(false);
    frame = null;
    movie = null;
    visible = false;
  }

  public static boolean update(double t, byte[] map) {
    if (movie == null) return false;
    if (frame != null && frame.isDone()) {
      if (frame.isCompletedExceptionally()) {
        stop();
        return false;
      }
      if (image == null) {
        image = new CpuTexture(() -> "Atmospheric entry", Entry.W, Entry.H);
        Minecraft.getInstance()
            .getTextureManager()
            .registerProvider(ID, new ExternalTextureProvider(image.resources()));
      }
      var pixels = frame.getNow(null);
      frame = null;
      var surface = image.getPixels();
      for (int y = 0, i = 0; y < Entry.H; y++)
        for (int x = 0; x < Entry.W; x++) surface.setPixel(x, y, pixels[i++]);
      image.upload();
      visible = true;
    }
    int current = (int) (Math.min(t, 7.25) * 24);
    if (frame == null && current != submitted) {
      submitted = current;
      frame = movie.thenApplyAsync(shot -> shot.render(t, map), POOL);
    }
    return visible;
  }
}
