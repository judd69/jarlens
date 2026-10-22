package dev.jarlens.model;

/** One copy of a duplicated class: where it lives, how big it is, and its content hash. */
public final class ClassOccurrence {
    private final String archiveUnit;
    private final long size;
    private final String sha256;

    public ClassOccurrence(String archiveUnit, long size, String sha256) {
        this.archiveUnit = archiveUnit;
        this.size = size;
        this.sha256 = sha256;
    }

    public String archiveUnit() { return archiveUnit; }
    public long size() { return size; }
    public String sha256() { return sha256; }

    /** Short hash for display, e.g. "a3f9c1d2e4b5". */
    public String shortHash() {
        return sha256.length() > 12 ? sha256.substring(0, 12) : sha256;
    }
}
