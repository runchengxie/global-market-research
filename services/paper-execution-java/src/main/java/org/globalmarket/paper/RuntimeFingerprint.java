package org.globalmarket.paper;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.security.MessageDigest;
import java.util.*;

/** Hash the ordered runtime classpath, including dependency bytes and directory contents. */
final class RuntimeFingerprint {
  private RuntimeFingerprint() {}

  static String of(List<Path> roots) throws Exception {
    Order.require(!roots.isEmpty(), "explicit_runtime_classpath_required");
    var digest = MessageDigest.getInstance("SHA-256");
    for (Path root : roots) {
      Order.require(
          root.isAbsolute() && Files.exists(root) && !Files.isSymbolicLink(root),
          "explicit_runtime_artifacts_required");
      digest.update((byte) (Files.isDirectory(root) ? 1 : 0));
      List<Path> files;
      if (Files.isDirectory(root)) {
        try (var paths = Files.walk(root)) {
          var entries = paths.sorted().toList();
          for (Path p : entries)
            Order.require(!Files.isSymbolicLink(p), "runtime_symlink_forbidden");
          files = entries.stream().filter(Files::isRegularFile).toList();
        }
      } else files = List.of(root);
      for (Path file : files) {
        String label = Files.isDirectory(root) ? root.relativize(file).toString() : "artifact";
        digest.update(label.getBytes(StandardCharsets.UTF_8));
        digest.update((byte) 0);
        var content = MessageDigest.getInstance("SHA-256");
        try (var input = Files.newInputStream(file)) {
          byte[] bytes = new byte[65536];
          int n;
          while ((n = input.read(bytes)) != -1) content.update(bytes, 0, n);
        }
        digest.update(content.digest());
      }
      digest.update((byte) 0xff);
    }
    return HexFormat.of().formatHex(digest.digest());
  }
}
