package com.dfs.metadata;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.List;

public class FileMetadata implements Serializable {

    private final String filename;
    private final List<BlockMetadata> blocks = new ArrayList<>();

    public FileMetadata(String filename) {
        this.filename = filename;
    }

    public String getFilename() {
        return filename;
    }

    public List<BlockMetadata> getBlocks() {
        return blocks;
    }

    public void addBlock(BlockMetadata block) {
        blocks.add(block);
    }
}
