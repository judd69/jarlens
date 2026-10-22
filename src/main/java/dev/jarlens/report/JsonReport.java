package dev.jarlens.report;

import dev.jarlens.JarLens;
import dev.jarlens.model.AnalysisReport;
import dev.jarlens.model.ArchiveEntry;
import dev.jarlens.model.ClassOccurrence;
import dev.jarlens.model.DuplicateClass;
import dev.jarlens.model.NestedArchive;
import dev.jarlens.model.PackageNode;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Machine-readable report. Also feeds the embedded data payload of the HTML report. */
public final class JsonReport {

    private JsonReport() {}

    public static String render(AnalysisReport r) {
        return Json.stringify(toMap(r));
    }

    static Map<String, Object> toMap(AnalysisReport r) {
        Map<String, Object> root = new LinkedHashMap<>();
        root.put("tool", "jarlens");
        root.put("version", JarLens.VERSION);
        root.put("input", r.inputFileName());
        root.put("fileSize", r.fileSize());
        root.put("generatedAt", r.generatedAt().toString());

        Map<String, Object> totals = new LinkedHashMap<>();
        totals.put("uncompressedBytes", r.totalUncompressed());
        totals.put("compressedBytes", r.totalCompressed());
        totals.put("entries", r.entryCount());
        totals.put("classes", r.classCount());
        totals.put("resources", r.resourceCount());
        totals.put("packages", r.packageCount());
        totals.put("nestedArchives", r.nestedArchives().size());
        totals.put("duplicateClasses", r.duplicates().size());
        totals.put("duplicateWastedBytes", r.duplicateWastedBytes());
        totals.put("multiReleaseSkipped", r.multiReleaseSkipped());
        root.put("totals", totals);

        root.put("packageTree", packageNodeToMap(r.root()));

        List<Map<String, Object>> flat = new ArrayList<>();
        for (PackageNode p : r.root().allPackages()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("package", p.qualifiedName());
            m.put("size", p.size());
            m.put("compressedSize", p.compressedSize());
            m.put("classes", p.classCount());
            m.put("resources", p.resourceCount());
            flat.add(m);
        }
        flat.sort(Comparator.comparingLong((Map<String, Object> m) -> (Long) m.get("size")).reversed());
        root.put("packages", flat);

        List<Map<String, Object>> nested = new ArrayList<>();
        for (NestedArchive n : r.nestedArchives()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("path", n.path());
            m.put("size", n.sizeBytes());
            m.put("entries", n.entryCount());
            m.put("classes", n.classCount());
            nested.add(m);
        }
        root.put("nestedArchives", nested);

        List<Map<String, Object>> dups = new ArrayList<>();
        for (DuplicateClass d : r.duplicates()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("class", d.className());
            m.put("copies", d.copies());
            m.put("identicalBytes", d.identicalBytes());
            m.put("wastedBytes", d.wastedBytes());
            List<Map<String, Object>> occ = new ArrayList<>();
            for (ClassOccurrence o : d.occurrences()) {
                Map<String, Object> om = new LinkedHashMap<>();
                om.put("archive", o.archiveUnit().isEmpty() ? r.inputFileName() : o.archiveUnit());
                om.put("size", o.size());
                om.put("sha256", o.sha256());
                occ.add(om);
            }
            m.put("occurrences", occ);
            dups.add(m);
        }
        root.put("duplicates", dups);

        List<Map<String, Object>> largest = new ArrayList<>();
        for (ArchiveEntry e : r.largestEntries()) {
            Map<String, Object> m = new LinkedHashMap<>();
            m.put("path", e.path());
            m.put("size", e.size());
            m.put("compressedSize", e.compressedSize());
            m.put("kind", e.kind());
            largest.add(m);
        }
        root.put("largestEntries", largest);

        return root;
    }

    private static Map<String, Object> packageNodeToMap(PackageNode node) {
        Map<String, Object> m = new LinkedHashMap<>();
        m.put("name", node.name());
        m.put("qname", node.qualifiedName());
        m.put("size", node.size());
        m.put("compressedSize", node.compressedSize());
        m.put("classes", node.classCount());
        m.put("resources", node.resourceCount());
        List<Map<String, Object>> kids = new ArrayList<>();
        for (PackageNode child : node.childrenBySize()) {
            kids.add(packageNodeToMap(child));
        }
        m.put("children", kids);
        return m;
    }
}
