package com.dfs.api;

import com.dfs.namenode.NameNode;
import org.springframework.web.bind.annotation.*;

import java.util.*;

@RestController
@RequestMapping("/api/dfs")
public class MetadataController {

    @GetMapping("/files")
    public Set<String> listFiles() {
        return NameNode.getFileTable().keySet();
    }

    @GetMapping("/files/{filename}")
    public Map<String, Object> fileInfo(
            @PathVariable String filename) {

        Map<String, Object> res = new HashMap<>();

        List<String> blocks =
                NameNode.getFileTable().get(filename);

        if (blocks == null) {
            res.put("error", "File not found");
            return res;
        }

        res.put("file", filename);
        res.put("blocks", blocks);

        Map<String, List<Integer>> locations =
                new HashMap<>();

        for (String block : blocks) {
            locations.put(
                    block,
                    NameNode.getBlockTable().get(block));
        }

        res.put("locations", locations);
        return res;
    }

    @GetMapping("/cluster")
    public Map<String, Object> cluster() {
        Map<String, Object> status = new HashMap<>();
        status.put("files", NameNode.getFileTable().size());
        status.put("blocks", NameNode.getBlockTable().size());
        status.put("datanodes", NameNode.getLiveDataNodes());
        return status;
    }
}
