import dev.farskies.client.PackCheck;
import java.net.URI;
import java.nio.file.*;
import java.util.*;

/** Synthetic inputs only. Verify that sharing a program filename never opts a pack in. */
public class Shaders {
  static void exercise(Path root) throws Exception {
    var program = root.resolve("shaders/program/composite.glsl");
    var dir = root.resolve("shaders/lib");
    Files.createDirectories(dir.resolve("util"));
    Files.writeString(dir.resolve("common.glsl"), "angle\r\ntime");
    Files.writeString(dir.resolve("util/commonFunctions.glsl"), "unrelated");
    if (PackCheck.accepts(program, "\ntime", "angle", "sun"))
      throw new AssertionError("unrelated pack");
    Files.writeString(dir.resolve("util/commonFunctions.glsl"), "sun");
    if (PackCheck.accepts(program, "\ntime", "angle", "sun"))
      throw new AssertionError("mixed policy");
    PackCheck.finish();
    if (!PackCheck.accepts(program, "\ntime", "angle", "sun"))
      throw new AssertionError("known signatures");
    PackCheck.finish();
  }

  public static void main(String[] args) throws Exception {
    var root = Files.createTempDirectory("farskies-check");
    try {
      exercise(root);
      try (var zip =
          FileSystems.newFileSystem(
              URI.create("jar:" + root.resolve("sample.zip").toUri()), Map.of("create", "true"))) {
        exercise(zip.getPath("/"));
      }
      System.out.println(
          "Passed shader directory, ZIP, reload, line ending and unknown program checks");
    } finally {
      try (var files = Files.walk(root)) {
        for (var f : files.sorted(Comparator.reverseOrder()).toList()) Files.deleteIfExists(f);
      }
    }
  }
}
