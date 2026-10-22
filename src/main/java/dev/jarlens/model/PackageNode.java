package dev.jarlens.model;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** Aggregated size/counts for one package (or directory bucket) and its children. */
public final class PackageNode {
    private final String name;
    private final String qualifiedName;
    private long size;
    private long compressedSize;
    private int classCount;
    private int resourceCount;
    private final Map<String, PackageNode> children = new TreeMap<>();

    public PackageNode(String name, String qualifiedName) {
        this.name = name;
        this.qualifiedName = qualifiedName;
    }

    public PackageNode child(String segment) {
        return children.computeIfAbsent(segment,
                s -> new PackageNode(s, qualifiedName.isEmpty() ? s : qualifiedName + "." + s));
    }

    public void addEntry(long size, long compressedSize, boolean isClass) {
        this.size += size;
        this.compressedSize += compressedSize;
        if (isClass) {
            classCount++;
        } else {
            resourceCount++;
        }
    }

    public String name() { return name; }
    public String qualifiedName() { return qualifiedName; }
    public long size() { return size; }
    public long compressedSize() { return compressedSize; }
    public int classCount() { return classCount; }
    public int resourceCount() { return resourceCount; }
    public int entryCount() { return classCount + resourceCount; }

    public List<PackageNode> childrenBySize() {
        List<PackageNode> list = new ArrayList<>(children.values());
        list.sort(Comparator.comparingLong(PackageNode::size).reversed());
        return Collections.unmodifiableList(list);
    }

    /** Every package below this node (excluding this node), depth-first. */
    public List<PackageNode> allPackages() {
        List<PackageNode> out = new ArrayList<>();
        collect(this, out);
        return out;
    }

    private static void collect(PackageNode node, List<PackageNode> out) {
        for (PackageNode child : node.children.values()) {
            out.add(child);
            collect(child, out);
        }
    }
}
