package com.dfs.datanode;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;

import com.dfs.config.ConfigLoader;

public class DataNode {

    private static final String NAMENODE_HOST =
            ConfigLoader.getString("namenode.host");

    private static final int NAMENODE_PORT =
            ConfigLoader.getInt("namenode.port");

    private static final int HEARTBEAT_INTERVAL_MS =
            ConfigLoader.getInt("heartbeat.interval.ms");

    private static int DATANODE_PORT;
    private static final String STORAGE_DIR = "data";

    public static void main(String[] args) {

        if (args.length != 1) {
            System.out.println("Usage: DataNode <port>");
            return;
        }

        DATANODE_PORT = Integer.parseInt(args[0]);
        new File(STORAGE_DIR).mkdirs();

        registerWithNameNode();
        startHeartbeat();
        startServer();
    }

    private static void registerWithNameNode() {
        try (
                Socket socket = new Socket(NAMENODE_HOST, NAMENODE_PORT);
                PrintWriter out = new PrintWriter(socket.getOutputStream(), true)
        ) {
            out.println("REGISTER_DATANODE:" + DATANODE_PORT);
        } catch (Exception ignored) {}
    }

    private static void startServer() {
        try (ServerSocket serverSocket = new ServerSocket(DATANODE_PORT)) {
            while (true) {
                Socket client = serverSocket.accept();
                handleClient(client);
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
            String request = in.readLine();
            if (request == null) return;

            if (request.startsWith("WRITE")) {
                String[] parts = request.split(":", 3);
                writeToFile(parts[1], parts[2]);
            }

            else if (request.startsWith("READ")) {
                String blockName = request.split(":")[1];
                out.println("FILE_DATA:" + readFromFile(blockName));
            }

            else if (request.startsWith("DELETE_BLOCK")) {
                String blockName = request.split(":")[1];
                File f = new File(STORAGE_DIR + "/" + blockName);
                if (f.exists()) f.delete();
            }

        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private static void writeToFile(String filename, String data)
            throws IOException {

        try (FileWriter fw = new FileWriter(STORAGE_DIR + "/" + filename)) {
            fw.write(data);
        }
    }

    private static String readFromFile(String filename)
            throws IOException {

        File file = new File(STORAGE_DIR + "/" + filename);
        if (!file.exists()) return "ERROR";

        try (BufferedReader br = new BufferedReader(new FileReader(file))) {
            return br.readLine();
        }
    }

    private static void startHeartbeat() {
        new Thread(() -> {
            while (true) {
                try (
                        Socket socket = new Socket(
                                NAMENODE_HOST, NAMENODE_PORT);
                        PrintWriter out = new PrintWriter(
                                socket.getOutputStream(), true)
                ) {
                    out.println("HEARTBEAT:" + DATANODE_PORT);
                    Thread.sleep(HEARTBEAT_INTERVAL_MS);
                } catch (Exception ignored) {}
            }
        }).start();
    }
}
