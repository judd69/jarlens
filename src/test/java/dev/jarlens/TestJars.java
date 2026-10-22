package dev.jarlens;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;

/** Builds synthetic jars for tests. Class bytes are fake but sized deterministically. */
public final class TestJars {

    private TestJars() {}

    /** Fake class bytes of exactly {@code size} bytes, seeded by name for reproducibility. */
    public static byte[] classBytes(String name, int size) {
        byte[] seed = ("class:" + name + ":").getBytes(StandardCharsets.UTF_8);
        byte[] out = new byte[size];
        for (int i = 0; i < size; i++) {
            out[i] = seed[i % seed.length];
        }
        return out;
    }

    public static byte[] resourceBytes(int size) {
        byte[] out = new byte[size];
        for (int i = 0; i < size; i++) {
            out[i] = (byte) ('a' + (i % 26));
        }
        return out;
    }

    /** Writes a jar from path -> bytes entries, returns the jar path. */
    public static Path writeJar(Map<String, byte[]> entries) throws IOException {
        Path jar = Files.createTempFile("jarlens-test-", ".jar");
        try (ZipOutputStream zos = new ZipOutputStream(Files.newOutputStream(jar))) {
            for (Map.Entry<String, byte[]> e : entries.entrySet()) {
                zos.putNextEntry(new ZipEntry(e.getKey()));
                zos.write(e.getValue());
                zos.closeEntry();
            }
        }
        jar.toFile().deleteOnExit();
        return jar;
    }

    /** Serializes entries to jar bytes (for nesting jars inside jars). */
    public static byte[] jarBytes(Map<String, byte[]> entries) throws IOException {
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        try (ZipOutputStream zos = new ZipOutputStream(bos)) {
            for (Map.Entry<String, byte[]> e : entries.entrySet()) {
                zos.putNextEntry(new ZipEntry(e.getKey()));
                zos.write(e.getValue());
                zos.closeEntry();
            }
        }
        return bos.toByteArray();
    }

    /**
     * A small Spring-Boot-style fat jar:
     * - com/acme/App.class (top level)
     * - BOOT-INF/lib/lib-a.jar containing com/lib/Shared.class (bytes v1) + com/lib/OnlyA.class
     * - BOOT-INF/lib/lib-b.jar containing com/lib/Shared.class (bytes v1, identical) + com/lib/OnlyB.class
     * - BOOT-INF/lib/lib-c.jar containing com/lib/Shared.class (bytes v2, different)
     * - application.properties resource
     */
    public static Path fatJar() throws IOException {
        Map<String, byte[]> libA = new LinkedHashMap<>();
        libA.put("com/lib/Shared.class", classBytes("com.lib.Shared", 1000));
        libA.put("com/lib/OnlyA.class", classBytes("com.lib.OnlyA", 500));

        Map<String, byte[]> libB = new LinkedHashMap<>();
        libB.put("com/lib/Shared.class", classBytes("com.lib.Shared", 1000)); // identical to lib-a
        libB.put("com/lib/OnlyB.class", classBytes("com.lib.OnlyB", 700));

        Map<String, byte[]> libC = new LinkedHashMap<>();
        byte[] different = classBytes("com.lib.Shared", 1000);
        different[0] ^= 0xFF; // same size, different bytes
        libC.put("com/lib/Shared.class", different);
        libC.put("com/lib/OnlyC.class", classBytes("com.lib.OnlyC", 300));

        Map<String, byte[]> outer = new LinkedHashMap<>();
        outer.put("com/acme/App.class", classBytes("com.acme.App", 2000));
        outer.put("BOOT-INF/classes/com/acme/BootApp.class", classBytes("com.acme.BootApp", 1500));
        outer.put("BOOT-INF/lib/lib-a.jar", jarBytes(libA));
        outer.put("BOOT-INF/lib/lib-b.jar", jarBytes(libB));
        outer.put("BOOT-INF/lib/lib-c.jar", jarBytes(libC));
        outer.put("application.properties", resourceBytes(120));
        outer.put("META-INF/MANIFEST.MF", resourceBytes(80));
        return writeJar(outer);
    }

    /** Jar with multi-release entries: base + versioned variant of the same class. */
    public static Path multiReleaseJar() throws IOException {
        Map<String, byte[]> entries = new LinkedHashMap<>();
        entries.put("com/acme/App.class", classBytes("com.acme.App", 2000));
        entries.put("META-INF/versions/11/com/acme/App.class", classBytes("com.acme.App-mr", 2100));
        return writeJar(entries);
    }
}
