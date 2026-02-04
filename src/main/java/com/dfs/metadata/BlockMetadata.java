package com.dfs.metadata;

import java.io.Serializable;
import java.util.HashSet;
import java.util.Set;

public class BlockMetadata implements Serializable {

    private final String blockId;
    private final Set<Integer> replicaPorts = new HashSet<>();

    public BlockMetadata(String blockId) {
        this.blockId = blockId;
    }

    public String getBlockId() {
        return blockId;
    }

    public void addReplica(int dataNodePort) {
        replicaPorts.add(dataNodePort);
    }

    public Set<Integer> getReplicas() {
        return replicaPorts;
    }
}
