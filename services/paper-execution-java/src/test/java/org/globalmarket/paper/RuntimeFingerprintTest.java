package org.globalmarket.paper;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.*;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class RuntimeFingerprintTest {
  @TempDir Path dir;

  @Test
  void bindsDependencyBytesAndClasspathOrderWithoutBindingMachineLocation() throws Exception {
    Path a = dir.resolve("a.jar"), b = dir.resolve("b.jar");
    Files.writeString(a, "first");
    Files.writeString(b, "second");
    String original = RuntimeFingerprint.of(List.of(a, b));
    assertNotEquals(original, RuntimeFingerprint.of(List.of(b, a)));
    Path copied = dir.resolve("copy.jar");
    Files.copy(a, copied);
    assertEquals(original, RuntimeFingerprint.of(List.of(copied, b)));
    Files.writeString(b, "changed dependency");
    assertNotEquals(original, RuntimeFingerprint.of(List.of(a, b)));
  }

  @Test
  void rejectsSymlinkedRuntimeTrees() throws Exception {
    Path classes = dir.resolve("classes");
    Files.createDirectory(classes);
    Path external = dir.resolve("other");
    Files.createDirectory(external);
    Files.writeString(external.resolve("code.class"), "bytes");
    Files.createSymbolicLink(classes.resolve("hidden"), external);
    assertThrows(IllegalArgumentException.class, () -> RuntimeFingerprint.of(List.of(classes)));
  }
}
