package dev.jarlens.model;

import java.util.Collections;
import java.util.List;

/** A class (by fully-qualified name) found in more than one archive unit. */
public final class DuplicateClass {
    private final String className;
    private final List<ClassOccurrence> occurrences;

    public DuplicateClass(String className, List<ClassOccurrence> occurrences) {
        this.className = className;
        this.occurrences = Collections.unmodifiableList(List.copyOf(occurrences));
    }

    public String className() { return className; }
    public List<ClassOccurrence> occurrences() { return occurrences; }
    public int copies() { return occurrences.size(); }

    /** True when every copy is byte-identical (safe to deduplicate). */
    public boolean identicalBytes() {
        String first = occurrences.get(0).sha256();
        return occurrences.stream().allMatch(o -> o.sha256().equals(first));
    }

    /** Bytes that could be reclaimed by keeping a single copy. */
    public long wastedBytes() {
        long total = occurrences.stream().mapToLong(ClassOccurrence::size).sum();
        long biggest = occurrences.stream().mapToLong(ClassOccurrence::size).max().orElse(0);
        return total - biggest;
    }
}
