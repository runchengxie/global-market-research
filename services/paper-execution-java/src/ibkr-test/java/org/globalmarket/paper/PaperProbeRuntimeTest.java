package org.globalmarket.paper;

import static org.junit.jupiter.api.Assertions.*;

import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PaperProbeRuntimeTest {
  @TempDir Path dir;

  @Test
  void customLoaderCannotOmitApplicationOrSdkFromTheBoundClasspath() {
    String original = System.getProperty("java.class.path");
    try {
      System.setProperty("java.class.path", dir.toString());
      assertThrows(IllegalArgumentException.class, PaperProbeMain::runtimeIdentity);
    } finally {
      System.setProperty("java.class.path", original);
    }
  }
}
