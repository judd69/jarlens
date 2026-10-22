package dev.jarlens.model;

/** A single entry in the analyzed archive (class, resource, or nested archive). */
public final class ArchiveEntry {
    private final String path;
    private final long size;
    private final long compressedSize;
    private final String kind;
    private final String archiveUnit;

    public ArchiveEntry(String path, long size, long compressedSize, String kind, String archiveUnit) {
        this.path = path;
        this.size = size;
        this.compressedSize = compressedSize;
        this.kind = kind;
        this.archiveUnit = archiveUnit;
    }

    public String path() { return path; }
    public long size() { return size; }
    public long compressedSize() { return compressedSize; }
    public String kind() { return kind; }
    public String archiveUnit() { return archiveUnit; }
}
