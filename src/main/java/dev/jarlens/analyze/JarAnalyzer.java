package dev.jarlens.analyze;

import dev.jarlens.model.AnalysisReport;
import dev.jarlens.model.ArchiveEntry;
import dev.jarlens.model.ClassOccurrence;
import dev.jarlens.model.DuplicateClass;
import dev.jarlens.model.NestedArchive;
import dev.jarlens.model.PackageNode;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Pattern;
import java.util.zip.ZipEntry;
import java.util.zip.ZipException;
import java.util.zip.ZipFile;
import java.util.zip.ZipInputStream;

/**
 * Analyzes a jar/war/ear: package size breakdown, nested archives,
 * and duplicate-class detection across archive units. Pure JDK, no dependencies.
 */
public final class JarAnalyzer {

    /** Multi-release versioned entries, e.g. META-INF/versions/11/com/foo/Bar.class */
    private static final Pattern MULTI_RELEASE = Pattern.compile("^META-INF/versions/[^/]+/");
    /** Class roots that should be stripped for clean package names. */
    private static final List<String> CLASS_ROOT_PREFIXES = List.of("BOOT-INF/classes/", "WEB-INF/classes/");
    private static final List<String> ARCHIVE_SUFFIXES = List.of(".jar", ".war", ".ear", ".zip");
    private static final int TOP_ENTRIES = 50;

    public AnalysisReport analyze(Path input) throws IOException {
        if (!Files.isRegularFile(input)) {
            throw new IOException("not a file: " + input);
        }
        String fileName = input.getFileName().toString();
        long fileSize = Files.size(input);

        PackageNode root = new PackageNode("(all)", "");
        Map<String, List<ClassOccurrence>> classIndex = new HashMap<>();
        List<NestedArchive> nestedArchives = new ArrayList<>();
        List<ArchiveEntry> entries = new ArrayList<>();
        int multiReleaseSkipped = 0;

        try (ZipFile zip = new ZipFile(input.toFile())) {
            Enumeration<? extends ZipEntry> en = zip.entries();
            while (en.hasMoreElements()) {
                ZipEntry e = en.nextElement();
                if (e.isDirectory()) {
                    continue;
                }
                String name = e.getName();
                if (isNestedArchive(name)) {
                    long size = Math.max(0, e.getSize());
                    long csize = Math.max(0, e.getCompressedSize());
                    try (InputStream in = zip.getInputStream(e)) {
                        NestedScan scan = scanNested(in, name, classIndex, nestedArchives);
                        nestedArchives.add(new NestedArchive(name, size, scan.entries(), scan.classes()));
                    }
                    addToTree(root, packageOfPath(name), size, csize, false);
                    entries.add(new ArchiveEntry(name, size, csize, "nested-archive", ""));
                } else if (name.endsWith(".class")) {
                    byte[] bytes;
                    try (InputStream in = zip.getInputStream(e)) {
                        bytes = readAll(in);
                    }
                    long csize = Math.max(0, e.getCompressedSize());
                    if (MULTI_RELEASE.matcher(name).find()) {
                        // Versioned variants of the same class are expected; don't flag them.
                        multiReleaseSkipped++;
                    } else {
                        String fqn = toFqn(normalizeClassPath(name));
                        classIndex.computeIfAbsent(fqn, k -> new ArrayList<>())
                                .add(new ClassOccurrence("", bytes.length, sha256Hex(bytes)));
                    }
                    addToTree(root, packageOf(toFqn(normalizeClassPath(name))), bytes.length, csize, true);
                    entries.add(new ArchiveEntry(name, bytes.length, csize, "class", ""));
                } else {
                    long size = Math.max(0, e.getSize());
                    long csize = Math.max(0, e.getCompressedSize());
                    addToTree(root, packageOfPath(name), size, csize, false);
                    entries.add(new ArchiveEntry(name, size, csize, "resource", ""));
                }
            }
        } catch (ZipException ze) {
            throw new IOException("not a valid zip/jar/war file: " + input + " (" + ze.getMessage() + ")", ze);
        }

        List<DuplicateClass> duplicates = new ArrayList<>();
        for (Map.Entry<String, List<ClassOccurrence>> e : classIndex.entrySet()) {
            if (e.getValue().size() > 1) {
                duplicates.add(new DuplicateClass(e.getKey(), e.getValue()));
            }
        }
        duplicates.sort(Comparator.comparingLong(DuplicateClass::wastedBytes).reversed());

        entries.sort(Comparator.comparingLong(ArchiveEntry::size).reversed());
        List<ArchiveEntry> largest = entries.subList(0, Math.min(TOP_ENTRIES, entries.size()));

        return new AnalysisReport(fileName, fileSize, Instant.now(), root,
                nestedArchives, duplicates, largest, multiReleaseSkipped);
    }

    /** Result of scanning one nested archive. */
    private record NestedScan(int entries, int classes) {}

    private NestedScan scanNested(InputStream in,
                                  String unitPath,
                                  Map<String, List<ClassOccurrence>> classIndex,
                                  List<NestedArchive> nestedArchives) throws IOException {
        int entryCount = 0;
        int classCount = 0;
        try (ZipInputStream zin = new ZipInputStream(in)) {
            ZipEntry e;
            while ((e = zin.getNextEntry()) != null) {
                if (!e.isDirectory()) {
                    entryCount++;
                    String name = e.getName();
                    if (name.endsWith(".class")) {
                        classCount++;
                        byte[] data = readAll(zin);
                        if (!MULTI_RELEASE.matcher(name).find()) {
                            String fqn = toFqn(normalizeClassPath(name));
                            classIndex.computeIfAbsent(fqn, k -> new ArrayList<>())
                                    .add(new ClassOccurrence(unitPath, data.length, sha256Hex(data)));
                        }
                    } else if (isNestedArchive(name)) {
                        // jar-in-jar (rare but real): recurse, joining unit paths with "!/"
                        byte[] data = readAll(zin);
                        String innerUnit = unitPath + "!/" + name;
                        NestedScan inner = scanNested(new ByteArrayInputStream(data), innerUnit,
                                classIndex, nestedArchives);
                        nestedArchives.add(new NestedArchive(innerUnit, data.length,
                                inner.entries(), inner.classes()));
                    } else {
                        drain(zin);
                    }
                }
                zin.closeEntry();
            }
        } catch (ZipException ze) {
            // Named like an archive but isn't a readable zip: keep it as an opaque entry.
            return new NestedScan(entryCount, classCount);
        }
        return new NestedScan(entryCount, classCount);
    }

    private static boolean isNestedArchive(String name) {
        String lower = name.toLowerCase();
        for (String suffix : ARCHIVE_SUFFIXES) {
            if (lower.endsWith(suffix)) {
                return true;
            }
        }
        return false;
    }

    /** Strip framework class roots and multi-release version prefixes for clean names. */
    static String normalizeClassPath(String path) {
        for (String prefix : CLASS_ROOT_PREFIXES) {
            if (path.startsWith(prefix)) {
                path = path.substring(prefix.length());
                break;
            }
        }
        return MULTI_RELEASE.matcher(path).replaceFirst("");
    }

    static String toFqn(String classPath) {
        String noExt = classPath.endsWith(".class")
                ? classPath.substring(0, classPath.length() - ".class".length())
                : classPath;
        return noExt.replace('/', '.').replace('$', '.');
    }

    static String packageOf(String fqn) {
        int dot = fqn.lastIndexOf('.');
        return dot < 0 ? "(default package)" : fqn.substring(0, dot);
    }

    /** Directory bucket for non-class entries, e.g. "META-INF" or "static.css". */
    static String packageOfPath(String entryPath) {
        int slash = entryPath.lastIndexOf('/');
        if (slash < 0) {
            return "(root files)";
        }
        return entryPath.substring(0, slash).replace('/', '.');
    }

    private static void addToTree(PackageNode root, String dottedPackage,
                                  long size, long compressedSize, boolean isClass) {
        root.addEntry(size, compressedSize, isClass);
        PackageNode node = root;
        for (String segment : dottedPackage.split("\\.")) {
            node = node.child(segment);
            node.addEntry(size, compressedSize, isClass);
        }
    }

    private static byte[] readAll(InputStream in) throws IOException {
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        byte[] buf = new byte[32 * 1024];
        int n;
        while ((n = in.read(buf)) != -1) {
            out.write(buf, 0, n);
        }
        return out.toByteArray();
    }

    private static void drain(InputStream in) throws IOException {
        byte[] buf = new byte[32 * 1024];
        while (in.read(buf) != -1) {
            // discard
        }
    }

    static String sha256Hex(byte[] data) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest(data);
            StringBuilder sb = new StringBuilder(digest.length * 2);
            for (byte b : digest) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 not available", e);
        }
    }
}
