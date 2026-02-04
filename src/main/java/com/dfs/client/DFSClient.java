package com.dfs.client;

import java.io.*;
import java.net.Socket;
import java.util.*;

import com.dfs.config.ConfigLoader;

public class DFSClient {

    private static final String NAMENODE_HOST =
            ConfigLoader.getString("namenode.host");

    private static final int NAMENODE_PORT =
            ConfigLoader.getInt("namenode.port");

    private static final int BLOCK_SIZE =
            ConfigLoader.getInt("block.size");

    public static void main(String[] args) {

        upload("hello.txt", "HelloDistributedSystem");
        System.out.println(download("hello.txt"));
    }

    /* ================= PUBLIC API ================= */

    public static void upload(String filename, String data) {

        List<String> blocks = splitIntoBlocks(data, BLOCK_SIZE);

        try (
                Socket socket = new Socket(NAMENODE_HOST, NAMENODE_PORT);
                PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                BufferedReader in = new BufferedReader(
                        new InputStreamReader(socket.getInputStream()))
        ) {
            out.println("ALLOCATE_FILE:" + filename + ":" + blocks.size());

            String response = in.readLine();
            if (response.startsWith("ERROR")) {
                System.out.println(response);
                return;
            }

            String[] mappings = response.split(";");

            for (int i = 0; i < mappings.length; i++) {
                String[] parts = mappings[i].split("@");
                String blockName = parts[0];
                String[] nodes = parts[1].split(",");

                for (String node : nodes) {
                    writeBlock(
                            Integer.parseInt(node),
                            blockName,
                            blocks.get(i)
                    );
                }
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    public static String download(String filename) {

        StringBuilder result = new StringBuilder();

        try (
                Socket socket = new Socket(NAMENODE_HOST, NAMENODE_PORT);
                PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                BufferedReader in = new BufferedReader(
                        new InputStreamReader(socket.getInputStream()))
        ) {
            out.println("GET_FILE_BLOCKS:" + filename);

            String response = in.readLine();
            if (response.startsWith("ERROR")) return null;

            String[] mappings = response.split(";");

            for (String mapping : mappings) {
                String[] parts = mapping.split("@");
                String blockName = parts[0];
                String[] nodes = parts[1].split(",");

                List<String> replicaNodes = new ArrayList<>(Arrays.asList(nodes));
                Collections.shuffle(replicaNodes); 

                for (String node : replicaNodes) {
                    String data = readBlock(
                    Integer.parseInt(node),blockName);
                    if (data != null) {
                        result.append(data);
                        break;
                    }
                }

            }

        } catch (Exception e) {
            e.printStackTrace();
        }

        return result.toString();
    }

    /* ================= IO ================= */

    private static void writeBlock(int port, String block, String data) {
        try (
                Socket socket = new Socket("localhost", port);
                PrintWriter out = new PrintWriter(socket.getOutputStream(), true)
        ) {
            out.println("WRITE:" + block + ":" + data);
        } catch (Exception ignored) {}
    }

    private static String readBlock(int port, String block) {
        try (
                Socket socket = new Socket("localhost", port);
                PrintWriter out = new PrintWriter(socket.getOutputStream(), true);
                BufferedReader in = new BufferedReader(
                        new InputStreamReader(socket.getInputStream()))
        ) {
            out.println("READ:" + block);
            String resp = in.readLine();
            return resp != null && resp.startsWith("FILE_DATA:")
                    ? resp.split(":", 2)[1]
                    : null;
        } catch (Exception e) {
            return null;
        }
    }

    private static List<String> splitIntoBlocks(String data, int size) {
        List<String> blocks = new ArrayList<>();
        for (int i = 0; i < data.length(); i += size) {
            blocks.add(data.substring(i, Math.min(i + size, data.length())));
        }
        return blocks;
    }
}
