package dev.farskies.client;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import org.slf4j.LoggerFactory;

/**
 * Never rewrite a partial shader library. Verify the same source anchors used by the inherited
 * patcher, regardless of the name of the pack or the order in which Iris opens files.
 */
public final class PackCheck {
  private static final Map<Path, Boolean> pack = new HashMap<>();

  public static synchronized void finish() {
    pack.clear();
  }

  private static String library(Path root, String name) throws IOException {
    var p = root.resolve(name);
    if (!Files.isRegularFile(p) || Files.size(p) > 4_000_000) return "";
    return Files.readString(p).replace("\r\n", "\n");
  }

  public static synchronized boolean accepts(Path file, String time, String angle, String sun) {
    Path root = file.getParent();
    while (root != null
        && root.getFileName() != null
        && !root.getFileName().toString().equals("shaders")) root = root.getParent();
    if (root == null || root.getFileName() == null) return false;
    var known = pack.get(root);
    if (known != null) return known;
    boolean match = false;
    try {
      var common = library(root, "lib/common.glsl");
      match =
          common.contains(time)
              && common.contains(angle)
              && library(root, "lib/util/commonFunctions.glsl").contains(sun);
    } catch (IOException | RuntimeException ignored) {
      /* Unknown layouts fall back to unmodified sources. */
    }
    pack.put(root, match);
    LoggerFactory.getLogger("farskies")
        .info(
            "Iris source policy: {}", match ? "cube sky integration" : "unmodified shader sources");
    return match;
  }
}
