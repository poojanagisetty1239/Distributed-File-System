package com.dfs.namenode;

import com.dfs.config.ConfigLoader;
import com.dfs.metadata.MetadataStore;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;
import org.springframework.stereotype.Component;

@Component
public class NameNode {

    private static final int PORT =
            ConfigLoader.getInt("namenode.port");

    private static final int HEARTBEAT_TIMEOUT_MS =
            ConfigLoader.getInt("heartbeat.timeout.ms");

    private static final int REPLICATION_FACTOR =
            ConfigLoader.getInt("replication.factor");

    private static final Map<Integer, Long> dataNodes =
            Collections.synchronizedMap(new HashMap<>());

    private static final AtomicInteger totalRequests =
            new AtomicInteger();

    /* ================= METADATA ================= */

    private static final MetadataStore metadata =
            MetadataStore.load();

    public static void main(String[] args) {
        System.out.println("NameNode running on port " + PORT);

        try (ServerSocket serverSocket = new ServerSocket(PORT)) {
            while (true) {
                Socket client = serverSocket.accept();
                new Thread(() -> handleClient(client)).start();
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void handleClient(Socket client) {
        try (
                BufferedReader in = new BufferedReader(
                        new InputStreamReader(client.getInputStream()));
                PrintWriter out = new PrintWriter(
                        client.getOutputStream(), true)
        ) {
            totalRequests.incrementAndGet();

            String req = in.readLine();
            if (req == null) return;

            if (req.startsWith("REGISTER_DATANODE")) {
                int port = Integer.parseInt(req.split(":")[1]);
                dataNodes.put(port, System.currentTimeMillis());
            }

            else if (req.startsWith("HEARTBEAT")) {
                int port = Integer.parseInt(req.split(":")[1]);
                dataNodes.put(port, System.currentTimeMillis());
            }

            else if (req.startsWith("ALLOCATE_FILE")) {
                String[] p = req.split(":");
                out.println(allocateFile(p[1], Integer.parseInt(p[2])));
            }

            else if (req.startsWith("GET_FILE_BLOCKS")) {
                out.println(getFileBlocks(req.split(":")[1]));
            }

            else if (req.startsWith("DELETE_FILE")) {
                out.println(deleteFile(req.split(":")[1]));
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    /* ================= FILE OPS ================= */

    private static String allocateFile(String filename, int blocks) {

        removeDeadAndRepair();

        List<Integer> live =
                new ArrayList<>(dataNodes.keySet());

        if (live.isEmpty())
            return "ERROR:NO_DATANODES";

        List<String> blockList = new ArrayList<>();

        for (int i = 0; i < blocks; i++) {
            String block = filename + ".block" + i;
            Collections.shuffle(live);

            List<Integer> targets = live.stream()
                    .limit(REPLICATION_FACTOR)
                    .collect(Collectors.toList());

            metadata.putBlock(block,
                    new ArrayList<>(targets));

            blockList.add(block);
        }

        metadata.putFile(filename, blockList);
        return encodeBlocks(blockList);
    }

    private static String getFileBlocks(String filename) {

        removeDeadAndRepair();

        Map<String, List<String>> files =
                metadata.getFileTable();

        if (!files.containsKey(filename))
            return "ERROR:FILE_NOT_FOUND";

        return encodeBlocks(files.get(filename));
    }

    private static String deleteFile(String filename) {

        Map<String, List<String>> files =
                metadata.getFileTable();

        if (!files.containsKey(filename))
            return "ERROR:FILE_NOT_FOUND";

        List<String> blocks = files.get(filename);
        metadata.removeFile(filename);

        for (String block : blocks) {
            List<Integer> nodes =
                    metadata.getBlockTable().get(block);

            if (nodes != null) {
                for (int port : nodes) {
                    sendDeleteCommand(port, block);
                }
                metadata.removeBlock(block);
            }
        }
        return "OK:FILE_DELETED";
    }

    /* ================= REPAIR ================= */

    private static void removeDeadAndRepair() {

        long now = System.currentTimeMillis();

        dataNodes.entrySet().removeIf(
                e -> now - e.getValue() > HEARTBEAT_TIMEOUT_MS
        );

        Set<Integer> live = dataNodes.keySet();

        for (Map.Entry<String, List<Integer>> e :
                metadata.getBlockTable().entrySet()) {

            List<Integer> reps =
                    new ArrayList<>(e.getValue());

            reps.removeIf(r -> !live.contains(r));

            while (reps.size() < REPLICATION_FACTOR
                    && !live.isEmpty()) {

                for (int dn : live) {
                    if (!reps.contains(dn)) {
                        reps.add(dn);
                        break;
                    }
                }
            }

            metadata.putBlock(e.getKey(), reps);
        }
    }

    /* ================= HELPERS ================= */

    private static void sendDeleteCommand(int port, String block) {
        try (
                Socket s = new Socket("localhost", port);
                PrintWriter out = new PrintWriter(
                        s.getOutputStream(), true)
        ) {
            out.println("DELETE_BLOCK:" + block);
        } catch (Exception ignored) {}
    }

    private static String encodeBlocks(List<String> blocks) {
        return blocks.stream()
                .map(b -> b + "@" +
                        metadata.getBlockTable()
                                .get(b)
                                .stream()
                                .map(String::valueOf)
                                .collect(Collectors.joining(",")))
                .collect(Collectors.joining(";"));
    }

    /* ================= API ACCESS ================= */

    public static Map<String, List<String>> getFileTable() {
        return metadata.getFileTable();
    }

    public static Map<String, List<Integer>> getBlockTable() {
        return metadata.getBlockTable();
    }

    public static Set<Integer> getLiveDataNodes() {
        return dataNodes.keySet();
    }

    public static Map<String, Object> getMetrics() {
        Map<String, Object> m = new HashMap<>();
        m.put("liveDataNodes", dataNodes.size());
        m.put("totalRequests", totalRequests.get());
        return m;
    }
    
}
