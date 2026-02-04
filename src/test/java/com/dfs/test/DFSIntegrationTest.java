package com.dfs.test;

import com.dfs.client.DFSClient;
import org.junit.jupiter.api.*;

import static org.junit.jupiter.api.Assertions.*;

public class DFSIntegrationTest {

    @Test
    void testUploadAndDownload() {

        String filename = "test.txt";
        String content = "DistributedFileSystemTest";

        DFSClient.upload(filename, content);
        String downloaded = DFSClient.download(filename);

        assertNotNull(downloaded);
        assertEquals(content, downloaded);
    }
}
