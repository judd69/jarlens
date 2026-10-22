package dev.jarlens;

import org.junit.jupiter.api.Test;

import java.nio.file.Paths;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class JarLensCliTest {

    @Test
    void parsesMinimalArgs() throws Exception {
        JarLens.Config cfg = JarLens.parseArgs(new String[]{"app.jar"});
        assertEquals(Paths.get("app.jar"), cfg.input);
        assertEquals(List.of("html"), cfg.formats);
        assertEquals(15, cfg.top);
    }

    @Test
    void parsesAllOptions() throws Exception {
        JarLens.Config cfg = JarLens.parseArgs(new String[]{
                "app.war", "-f", "all", "-o", "out", "--top", "5", "-q"});
        assertEquals(List.of("html", "json", "text"), cfg.formats);
        assertEquals(Paths.get("out"), cfg.outputDir);
        assertEquals(5, cfg.top);
        assertTrue(cfg.quiet);
    }

    @Test
    void rejectsMissingInput() {
        assertThrows(JarLens.UsageException.class, () -> JarLens.parseArgs(new String[]{}));
    }

    @Test
    void rejectsUnknownOption() {
        assertThrows(JarLens.UsageException.class,
                () -> JarLens.parseArgs(new String[]{"app.jar", "--frobnicate"}));
    }

    @Test
    void rejectsUnknownFormat() {
        assertThrows(JarLens.UsageException.class,
                () -> JarLens.parseArgs(new String[]{"app.jar", "-f", "yaml"}));
    }

    @Test
    void rejectsBadTop() {
        assertThrows(JarLens.UsageException.class,
                () -> JarLens.parseArgs(new String[]{"app.jar", "--top", "0"}));
        assertThrows(JarLens.UsageException.class,
                () -> JarLens.parseArgs(new String[]{"app.jar", "--top", "many"}));
    }

    @Test
    void helpAndVersionShortCircuit() throws Exception {
        assertTrue(JarLens.parseArgs(new String[]{"--help"}).showHelp);
        assertTrue(JarLens.parseArgs(new String[]{"--version"}).showVersion);
    }
}
