package dev.jarlens.analyze;

import dev.jarlens.TestJars;
import dev.jarlens.model.AnalysisReport;
import dev.jarlens.model.DuplicateClass;
import dev.jarlens.model.NestedArchive;
import dev.jarlens.model.PackageNode;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

class JarAnalyzerTest {

    private final JarAnalyzer analyzer = new JarAnalyzer();

    private PackageNode findPackage(AnalysisReport r, String qname) {
        Optional<PackageNode> found = r.root().allPackages().stream()
                .filter(p -> p.qualifiedName().equals(qname))
                .findFirst();
        return found.orElseThrow(() -> new AssertionError("package not found: " + qname));
    }

    @Test
    void countsEntriesClassesAndResources() throws IOException {
        AnalysisReport r = analyzer.analyze(TestJars.fatJar());
        // 2 top-level classes + 2 resources + 3 nested jars(as resource-kind entries)
        assertEquals(2, r.classCount());
        assertEquals(2 + 3, r.resourceCount());
        assertEquals(3, r.nestedArchives().size());
    }

    @Test
    void aggregatesPackageSizes() throws IOException {
        AnalysisReport r = analyzer.analyze(TestJars.fatJar());
        PackageNode acme = findPackage(r, "com.acme");
        // App (2000) + BootApp (1500, normalized out of BOOT-INF/classes)
        assertEquals(3500, acme.size());
        assertEquals(2, acme.classCount());

        // nested jar entries land in their directory bucket
        PackageNode bootInfLib = findPackage(r, "BOOT-INF.lib");
        assertEquals(3, bootInfLib.resourceCount());
    }

    @Test
    void bootInfClassesAreNormalized() throws IOException {
        AnalysisReport r = analyzer.analyze(TestJars.fatJar());
        // classes under BOOT-INF/classes/ must not create BOOT-INF.classes.* packages
        // (nested jar *entries* legitimately bucket under BOOT-INF.lib)
        assertTrue(r.root().allPackages().stream()
                .noneMatch(p -> p.qualifiedName().startsWith("BOOT-INF.classes")));
    }

    @Test
    void detectsNestedArchivesWithStats() throws IOException {
        AnalysisReport r = analyzer.analyze(TestJars.fatJar());
        List<NestedArchive> nested = r.nestedArchives();
        assertEquals(3, nested.size());
        NestedArchive libA = nested.stream()
                .filter(n -> n.path().endsWith("lib-a.jar")).findFirst().orElseThrow();
        assertEquals(2, libA.classCount());
        assertEquals(2, libA.entryCount());
        assertTrue(libA.sizeBytes() > 0);
    }

    @Test
    void detectsDuplicateAcrossNestedJars() throws IOException {
        AnalysisReport r = analyzer.analyze(TestJars.fatJar());
        List<DuplicateClass> dups = r.duplicates();
        assertEquals(1, dups.size());
        DuplicateClass d = dups.get(0);
        assertEquals("com.lib.Shared", d.className());
        assertEquals(3, d.copies());
        assertFalse(d.identicalBytes(), "one copy has different bytes");
        // wasted = (1000+1000+1000) - 1000 = 2000
        assertEquals(2000, d.wastedBytes());
        assertEquals(2000, r.duplicateWastedBytes());
    }

    @Test
    void identicalCopiesAreFlaggedIdentical() throws IOException {
        Map<String, byte[]> libX = Map.of("com/lib/Same.class", TestJars.classBytes("x", 400));
        Map<String, byte[]> libY = Map.of("com/lib/Same.class", TestJars.classBytes("x", 400));
        Path jar = TestJars.writeJar(Map.of(
                "lib/lib-x.jar", TestJars.jarBytes(libX),
                "lib/lib-y.jar", TestJars.jarBytes(libY)));
        AnalysisReport r = analyzer.analyze(jar);
        assertEquals(1, r.duplicates().size());
        assertTrue(r.duplicates().get(0).identicalBytes());
        assertEquals(400, r.duplicates().get(0).wastedBytes());
    }

    @Test
    void multiReleaseVariantsAreNotDuplicates() throws IOException {
        AnalysisReport r = analyzer.analyze(TestJars.multiReleaseJar());
        assertTrue(r.duplicates().isEmpty());
        assertEquals(1, r.multiReleaseSkipped());
        // both variants still count toward the package size
        assertEquals(4100, findPackage(r, "com.acme").size());
    }

    @Test
    void rejectsNonZipInput(@TempDir Path dir) {
        Path notJar = dir.resolve("nope.jar");
        assertDoesNotThrow(() -> Files.writeString(notJar, "this is not a jar"));
        IOException ex = assertThrows(IOException.class, () -> analyzer.analyze(notJar));
        assertTrue(ex.getMessage().contains("not a valid zip"));
    }

    @Test
    void rejectsMissingFile(@TempDir Path dir) {
        IOException ex = assertThrows(IOException.class,
                () -> analyzer.analyze(dir.resolve("missing.jar")));
        assertTrue(ex.getMessage().contains("not a file"));
    }

    @Test
    void largestEntriesAreSorted(@TempDir Path dir) throws IOException {
        AnalysisReport r = analyzer.analyze(TestJars.fatJar());
        assertFalse(r.largestEntries().isEmpty());
        for (int i = 1; i < r.largestEntries().size(); i++) {
            assertTrue(r.largestEntries().get(i - 1).size() >= r.largestEntries().get(i).size());
        }
    }

    @Test
    void pathNormalizationHelpers() {
        assertEquals("com/acme/A.class",
                JarAnalyzer.normalizeClassPath("BOOT-INF/classes/com/acme/A.class"));
        assertEquals("com/acme/A.class",
                JarAnalyzer.normalizeClassPath("META-INF/versions/11/com/acme/A.class"));
        assertEquals("com.acme.A", JarAnalyzer.toFqn("com/acme/A.class"));
        assertEquals("com.acme", JarAnalyzer.packageOf("com.acme.A"));
        assertEquals("(default package)", JarAnalyzer.packageOf("A"));
        assertEquals("META-INF", JarAnalyzer.packageOfPath("META-INF/MANIFEST.MF"));
        assertEquals("(root files)", JarAnalyzer.packageOfPath("app.properties"));
    }
}
