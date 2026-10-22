package dev.jarlens.model;

import java.time.Instant;
import java.util.Collections;
import java.util.List;

/** The complete result of analyzing one archive. */
public final class AnalysisReport {
    private final String inputFileName;
    private final long fileSize;
    private final Instant generatedAt;
    private final PackageNode root;
    private final List<NestedArchive> nestedArchives;
    private final List<DuplicateClass> duplicates;
    private final List<ArchiveEntry> largestEntries;
    private final int multiReleaseSkipped;

    public AnalysisReport(String inputFileName,
                          long fileSize,
                          Instant generatedAt,
                          PackageNode root,
                          List<NestedArchive> nestedArchives,
                          List<DuplicateClass> duplicates,
                          List<ArchiveEntry> largestEntries,
                          int multiReleaseSkipped) {
        this.inputFileName = inputFileName;
        this.fileSize = fileSize;
        this.generatedAt = generatedAt;
        this.root = root;
        this.nestedArchives = Collections.unmodifiableList(List.copyOf(nestedArchives));
        this.duplicates = Collections.unmodifiableList(List.copyOf(duplicates));
        this.largestEntries = Collections.unmodifiableList(List.copyOf(largestEntries));
        this.multiReleaseSkipped = multiReleaseSkipped;
    }

    public String inputFileName() { return inputFileName; }
    public long fileSize() { return fileSize; }
    public Instant generatedAt() { return generatedAt; }
    public PackageNode root() { return root; }
    public List<NestedArchive> nestedArchives() { return nestedArchives; }
    public List<DuplicateClass> duplicates() { return duplicates; }
    public List<ArchiveEntry> largestEntries() { return largestEntries; }
    public int multiReleaseSkipped() { return multiReleaseSkipped; }

    public long totalUncompressed() { return root.size(); }
    public long totalCompressed() { return root.compressedSize(); }
    public int classCount() { return root.classCount(); }
    public int resourceCount() { return root.resourceCount(); }
    public int entryCount() { return root.entryCount(); }
    public int packageCount() { return root.allPackages().size(); }

    public long duplicateWastedBytes() {
        return duplicates.stream().mapToLong(DuplicateClass::wastedBytes).sum();
    }
}
