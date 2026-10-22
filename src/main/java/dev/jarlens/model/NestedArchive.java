package dev.jarlens.model;

/** A jar/war/ear nested inside the analyzed archive (e.g. BOOT-INF/lib/*.jar). */
public final class NestedArchive {
    private final String path;
    private final long sizeBytes;
    private final int entryCount;
    private final int classCount;

    public NestedArchive(String path, long sizeBytes, int entryCount, int classCount) {
        this.path = path;
        this.sizeBytes = sizeBytes;
        this.entryCount = entryCount;
        this.classCount = classCount;
    }

    public String path() { return path; }
    public long sizeBytes() { return sizeBytes; }
    public int entryCount() { return entryCount; }
    public int classCount() { return classCount; }
}
