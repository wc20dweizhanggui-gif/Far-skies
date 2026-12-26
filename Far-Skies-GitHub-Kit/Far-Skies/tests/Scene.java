import dev.farskies.client.Entry;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

/** Run on JDK 25 alone. No game classes or graphics device required. */
public final class Scene {
  public static void main(String[] args) {
    byte[] map = new byte[6 * 32 * 32 * 6];
    for (int i = 0; i < map.length; i += 6) {
      int face = i / (32 * 32 * 6);
      map[i + 2] = (byte) (23 + face * 33);
      map[i + 3] = (byte) (249 - face * 33);
      map[i + 4] = (byte) 0x9c;
    }
    Set<Integer> views = new HashSet<>();
    for (int side = 0; side < 6; side++) {
      var flight = new Entry(78, side, 0x77ccdd, .17, -.24);
      int[] buffer = flight.render(0, null);
      if (buffer.length != 432 * 182) throw new AssertionError("Image dimensions");
      flight.render(.33, new byte[1]);
      flight.render(.75, map);
      int[] orbit = flight.render(2.50, map);
      if (buffer != orbit || orbit != flight.render(2.51, map))
        throw new AssertionError("Buffer reuse");
      int above = Arrays.hashCode(orbit);
      if (!views.add(above)) throw new AssertionError("Landing face ignored");
      int clouds = Arrays.hashCode(flight.render(6.52, map));
      if (above == clouds) throw new AssertionError("Cloud transition");
      int end = Arrays.hashCode(flight.render(7.25, map));
      if (end != Arrays.hashCode(flight.render(15, map)))
        throw new AssertionError("Cold load hold");
      var repeat = new Entry(78, side, 0x77ccdd, .17, -.24);
      repeat.render(.75, map);
      if (above != Arrays.hashCode(repeat.render(2.5, map)))
        throw new AssertionError("Repeatability");
    }
    System.out.println(
        "Six approach faces, late map, repeatability, reusable frame and loading hold passed");
  }
}
