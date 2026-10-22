package dev.jarlens.report;

import dev.jarlens.model.AnalysisReport;
import dev.jarlens.model.ArchiveEntry;
import dev.jarlens.model.DuplicateClass;
import dev.jarlens.model.NestedArchive;
import dev.jarlens.model.PackageNode;
import dev.jarlens.util.Format;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

/** Plain-text console report with ASCII bars. */
public final class TextReport {

    private final AnalysisReport report;
    private final int top;

    public TextReport(AnalysisReport report, int top) {
        this.report = report;
        this.top = top;
    }

    public String render() {
        StringBuilder sb = new StringBuilder();
        AnalysisReport r = report;

        sb.append("JarLens report: ").append(r.inputFileName())
                .append(" (").append(Format.bytes(r.fileSize())).append(" on disk)\n");
        sb.append("=".repeat(64)).append('\n');
        sb.append(String.format("Entries: %,d (%,d classes, %,d resources)   Packages: %,d   Nested jars: %d%n",
                r.entryCount(), r.classCount(), r.resourceCount(), r.packageCount(), r.nestedArchives().size()));
        long ratio = r.totalUncompressed() == 0 ? 0
                : Math.round(100.0 * r.totalCompressed() / r.totalUncompressed());
        sb.append(String.format("Uncompressed: %s   Compressed: %s   Ratio: %d%%%n",
                Format.bytes(r.totalUncompressed()), Format.bytes(r.totalCompressed()), ratio));

        sb.append("\nTop packages by size:\n");
        List<PackageNode> pkgs = new ArrayList<>(r.root().allPackages());
        pkgs.sort(Comparator.comparingLong(PackageNode::size).reversed());
        long max = pkgs.isEmpty() ? 1 : pkgs.get(0).size();
        int shown = 0;
        for (PackageNode p : pkgs) {
            if (shown >= top) {
                break;
            }
            shown++;
            int bars = (int) Math.round(28.0 * p.size() / max);
            sb.append(String.format("  %-44.44s %10s  %s%n",
                    p.qualifiedName(), Format.bytes(p.size()), "#".repeat(Math.max(1, bars))));
        }

        if (!r.nestedArchives().isEmpty()) {
            sb.append("\nNested archives (").append(r.nestedArchives().size()).append("):\n");
            List<NestedArchive> nested = new ArrayList<>(r.nestedArchives());
            nested.sort(Comparator.comparingLong(NestedArchive::sizeBytes).reversed());
            for (NestedArchive n : nested.subList(0, Math.min(top, nested.size()))) {
                sb.append(String.format("  %-44.44s %,6d entries %,6d classes%n",
                        n.path(), n.entryCount(), n.classCount()));
            }
        }

        sb.append("\nDuplicate classes: ").append(r.duplicates().size());
        if (!r.duplicates().isEmpty()) {
            sb.append(" (wasting ").append(Format.bytes(r.duplicateWastedBytes())).append(")");
        }
        sb.append('\n');
        for (DuplicateClass d : r.duplicates().subList(0, Math.min(top, r.duplicates().size()))) {
            String badge = d.identicalBytes() ? "IDENTICAL" : "DIFFERS";
            sb.append(String.format("  %-52.52s %d copies  [%s]%n", d.className(), d.copies(), badge));
        }

        sb.append("\nLargest entries:\n");
        for (ArchiveEntry e : r.largestEntries().subList(0, Math.min(top, r.largestEntries().size()))) {
            sb.append(String.format("  %10s  %s%n", Format.bytes(e.size()), e.path()));
        }
        return sb.toString();
    }
}
