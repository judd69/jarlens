package dev.jarlens;

import dev.jarlens.analyze.JarAnalyzer;
import dev.jarlens.model.AnalysisReport;
import dev.jarlens.report.HtmlReport;
import dev.jarlens.report.JsonReport;
import dev.jarlens.report.TextReport;

import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.TestInstance;

import java.io.IOException;

import static org.junit.jupiter.api.Assertions.*;

@TestInstance(TestInstance.Lifecycle.PER_CLASS)
class ReportTest {

    private AnalysisReport report;

    @BeforeAll
    void analyze() throws IOException {
        report = new JarAnalyzer().analyze(TestJars.fatJar());
    }

    @Test
    void jsonContainsExpectedSections() {
        String json = JsonReport.render(report);
        assertTrue(json.startsWith("{"));
        assertTrue(json.endsWith("}"));
        assertTrue(json.contains("\"tool\":\"jarlens\""));
        assertTrue(json.contains("\"totals\""));
        assertTrue(json.contains("\"packageTree\""));
        assertTrue(json.contains("\"duplicates\""));
        assertTrue(json.contains("\"nestedArchives\""));
        assertTrue(json.contains("\"largestEntries\""));
        assertTrue(json.contains("com.lib.Shared"));
        assertTrue(json.contains("\"identicalBytes\":false"));
    }

    @Test
    void jsonEscapesHtmlBreakouts() {
        String json = JsonReport.render(report);
        assertFalse(json.contains("</script>"),
                "embedded JSON must not contain a literal </script>");
    }

    @Test
    void textReportSummarizes() {
        String text = new TextReport(report, 15).render();
        assertTrue(text.contains("JarLens report:"));
        assertTrue(text.contains("Top packages by size:"));
        assertTrue(text.contains("Duplicate classes: 1"));
        assertTrue(text.contains("com.lib.Shared"));
        assertTrue(text.contains("DIFFERS"));
        assertTrue(text.contains("Nested archives (3):"));
    }

    @Test
    void htmlReportIsSelfContained() {
        String html = HtmlReport.render(report);
        assertTrue(html.contains("<!DOCTYPE html>"));
        assertTrue(html.contains("window.JARLENS_DATA = {"));
        assertTrue(html.contains("Package treemap"));
        assertTrue(html.contains("Duplicate classes"));
        assertTrue(html.contains("squarify"));
        // no external assets: no remote scripts or stylesheets
        // (the footer GitHub link is fine — it's a plain anchor, not an asset)
        assertFalse(html.contains("<script src="));
        assertFalse(html.contains("rel=\"stylesheet\""));
        int dataStart = html.indexOf("window.JARLENS_DATA = ") + "window.JARLENS_DATA = ".length();
        int dataEnd = html.indexOf("</script>", dataStart);
        assertTrue(dataEnd > dataStart, "data payload script close tag not found");
        assertFalse(html.substring(dataStart, dataEnd).contains("</script"),
                "data payload must not break out of its script tag");
    }
}
