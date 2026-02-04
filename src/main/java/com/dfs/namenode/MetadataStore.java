package com.dfs.metadata;

import java.io.*;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

public class MetadataStore implements Serializable {

    private static final long serialVersionUID = 1L;
    private static final String META_FILE = "data/namenode/metadata.ser";

    private final Map<String, List<String>> fileTable =
            new ConcurrentHashMap<>();

    private final Map<String, List<Integer>> blockTable =
            new ConcurrentHashMap<>();

    /* ================= FILE TABLE ================= */

    public synchronized void putFile(String filename, List<String> blocks) {
        fileTable.put(filename, blocks);
        persist();
    }

    public synchronized void removeFile(String filename) {
        fileTable.remove(filename);
        persist();
    }

    public Map<String, List<String>> getFileTable() {
        return Collections.unmodifiableMap(fileTable);
    }

    /* ================= BLOCK TABLE ================= */

    public synchronized void putBlock(String block, List<Integer> nodes) {
        blockTable.put(block, nodes);
        persist();
    }

    public synchronized void removeBlock(String block) {
        blockTable.remove(block);
        persist();
    }

    public Map<String, List<Integer>> getBlockTable() {
        return Collections.unmodifiableMap(blockTable);
    }

    /* ================= PERSIST ================= */

    private synchronized void persist() {
        try {
            File file = new File(META_FILE);
            file.getParentFile().mkdirs();

            try (ObjectOutputStream out =
                         new ObjectOutputStream(
                                 new FileOutputStream(file))) {
                out.writeObject(this);
            }
        } catch (IOException e) {
            System.err.println("Failed to persist metadata");
            e.printStackTrace();
        }
    }

    public static MetadataStore load() {
        File f = new File(META_FILE);
        if (!f.exists()) return new MetadataStore();

        try (ObjectInputStream in =
                     new ObjectInputStream(
                             new FileInputStream(f))) {
            return (MetadataStore) in.readObject();
        } catch (Exception e) {
            System.err.println("Failed to load metadata");
            return new MetadataStore();
        }
    }
public Map<String, List<Integer>> getBlockLocations() {
    return blockTable;
}

}
