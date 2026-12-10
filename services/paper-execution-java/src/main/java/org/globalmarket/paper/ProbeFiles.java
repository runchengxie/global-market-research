package org.globalmarket.paper;

import java.nio.ByteBuffer;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.nio.file.attribute.*;
import java.util.Set;

final class ProbeFiles {
  private ProbeFiles() {}

  static Path external(Path path) throws Exception {
    Order.require(
        path.isAbsolute() && path.normalize().equals(path),
        "absolute_normalized_external_path_required");
    for (Path p = path; p != null; p = p.getParent()) {
      Order.require(!Files.isSymbolicLink(p), "symlink_path_forbidden");
      Path marker = p.resolve(".git");
      Order.require(!Files.isSymbolicLink(marker), "source_path_forbidden");
      if (Files.exists(marker)) {
        Order.require(Files.isDirectory(marker), "source_path_forbidden");
        try (var entries = Files.list(marker)) {
          Order.require(entries.findAny().isEmpty(), "source_path_forbidden");
        }
      }
    }
    return path;
  }

  static String readPrivate(Path path) throws Exception {
    external(path);
    Order.require(Files.isRegularFile(path) && Files.size(path) <= 65536, "invalid_private_file");
    var attrs = Files.readAttributes(path, PosixFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
    Order.require(
        attrs.owner().getName().equals(System.getProperty("user.name"))
            && attrs.permissions().equals(PosixFilePermissions.fromString("rw-------")),
        "owner_private_0600_file_required");
    return Files.readString(path);
  }

  static void writeNew(Path path, Object value) throws Exception {
    external(path);
    var attrs =
        Files.readAttributes(
            path.getParent(), PosixFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
    Order.require(
        attrs.owner().getName().equals(System.getProperty("user.name"))
            && attrs.permissions().equals(PosixFilePermissions.fromString("rwx------")),
        "owner_private_0700_directory_required");
    try (var channel =
        FileChannel.open(
            path,
            Set.of(StandardOpenOption.CREATE_NEW, StandardOpenOption.WRITE),
            PosixFilePermissions.asFileAttribute(PosixFilePermissions.fromString("rw-------")))) {
      var bytes = ByteBuffer.wrap((Json.write(value) + "\n").getBytes(StandardCharsets.UTF_8));
      while (bytes.hasRemaining()) channel.write(bytes);
      channel.force(true);
    }
    try (var parent = FileChannel.open(path.getParent(), StandardOpenOption.READ)) {
      parent.force(true);
    }
  }
}
