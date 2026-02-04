package com.dfs.api;

import com.dfs.client.DFSClient;
import com.dfs.namenode.NameNode;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/dfs")
public class DfsController {

    @PostMapping("/upload")
    public String upload(
            @RequestParam String filename,
            @RequestBody String data) {

        DFSClient.upload(filename, data);
        return "Upload successful";
    }

    @GetMapping("/download")
    public String download(@RequestParam String filename) {
        return DFSClient.download(filename);
    }

    @GetMapping("/metrics")
    public Map<String, Object> metrics() {
        return NameNode.getMetrics();
    }
}
