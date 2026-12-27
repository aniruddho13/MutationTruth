package lab;

import java.lang.instrument.*;
import java.security.*;
import java.util.HexFormat;

/** Observe the definition handed to the JVM, not just a file on the class path. */
public final class Witness {
  static volatile String loaded;

  static String digest(byte[] b) {
    try {
      return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(b));
    } catch (NoSuchAlgorithmException e) {
      throw new AssertionError(e);
    }
  }

  public static void premain(String target, Instrumentation instrumentation) {
    instrumentation.addTransformer(
        new ClassFileTransformer() {
          @Override
          public byte[] transform(
              ClassLoader loader,
              String name,
              Class<?> redefined,
              ProtectionDomain domain,
              byte[] bytes) {
            if (target.equals(name)) loaded = digest(bytes);
            return null;
          }
        });
  }
}
