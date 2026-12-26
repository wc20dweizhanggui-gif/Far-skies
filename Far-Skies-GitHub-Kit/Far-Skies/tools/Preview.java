import dev.farskies.client.Entry;
import java.io.*;
import java.nio.file.*;
import java.util.Arrays;

/**
 * Export the in-game sequence as RGB24 frames from an existing cache. Args: map, scene seed, RGB
 * hex, face, local X, local Z.
 */
public final class Preview {
  public static void main(String[] args) throws Exception {
    byte[] file = Files.readAllBytes(Path.of(args[0]));
    if (file.length != 20 + 36 * 32 * 32) throw new IOException("Expected a 1.1 survey");
    int radius = java.nio.ByteBuffer.wrap(file).getInt(4);
    var shot =
        new Entry(
            Long.parseLong(args[1]),
            Integer.parseInt(args[3]),
            Integer.parseInt(args[2], 16),
            Double.parseDouble(args[4]) / radius,
            Double.parseDouble(args[5]) / radius);
    var map = Arrays.copyOfRange(file, 20, file.length);
    byte[] out = new byte[Entry.W * Entry.H * 3];
    for (int i = 0; i < 173; i++) {
      var pix = shot.render(i / 24., map);
      int n = 0;
      for (int c : pix) {
        out[n++] = (byte) (c >> 16);
        out[n++] = (byte) (c >> 8);
        out[n++] = (byte) c;
      }
      System.out.write(out);
    }
    System.out.flush();
  }
}
