package com.gacha.client.network;

import com.gacha.common.protocol.Message;
import javafx.application.Platform;
import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * NetworkManager coordinates the Client TCP Socket connection and
 * background parsing threads. It safely ensures that all callbacks
 * that modify UI elements are run on the JavaFX Application Thread.
 */
public class NetworkManager {
    private static NetworkManager instance;
    private Socket socket;
    private BufferedReader in;
    private PrintWriter out;
    private Thread networkThread;
    private volatile boolean connected = false;
    private final List<NetworkListener> listeners = new ArrayList<>();

    private NetworkManager() {}

    public static synchronized NetworkManager getInstance() {
        if (instance == null) {
            instance = new NetworkManager();
        }
        return instance;
    }

    public synchronized void addListener(NetworkListener listener) {
        if (!listeners.contains(listener)) {
            listeners.add(listener);
        }
    }

    public synchronized void removeListener(NetworkListener listener) {
        listeners.remove(listener);
    }

    public synchronized void connect(String host, int port) throws IOException {
        if (connected) return;

        socket = new Socket(host, port);
        in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        out = new PrintWriter(new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8), true);
        connected = true;

        networkThread = new Thread(this::listen, "ClientNetworkThread");
        networkThread.setDaemon(true);
        networkThread.start();

        triggerConnected();
    }

    private void listen() {
        try {
            String line;
            while (connected && (line = in.readLine()) != null) {
                if (line.trim().isEmpty()) continue;
                try {
                    Message msg = Message.fromJson(line);
                    if (msg != null) {
                        triggerMessageReceived(msg);
                    }
                } catch (Exception e) {
                    System.err.println("[NetworkManager] Error parsing message: " + line);
                }
            }
        } catch (IOException e) {
            if (connected) {
                triggerDisconnected("Connection lost: " + e.getMessage());
            }
        } finally {
            disconnect();
        }
    }

    public synchronized void sendMessage(Message message) {
        if (!connected || out == null) {
            System.err.println("[NetworkManager] Cannot send message: Not connected.");
            return;
        }
        String json = message.toJson();
        out.println(json);
    }

    public synchronized void disconnect() {
        if (!connected) return;
        connected = false;

        final Socket s = this.socket;
        final BufferedReader reader = this.in;
        final PrintWriter writer = this.out;

        new Thread(() -> {
            try {
                if (reader != null) reader.close();
                if (writer != null) writer.close();
                if (s != null && !s.isClosed()) s.close();
            } catch (IOException e) {
                System.err.println("[NetworkManager] Error closing socket streams: " + e.getMessage());
            }
        }, "SocketCleanupThread").start();

        triggerDisconnected("Disconnected from server.");
    }

    public boolean isConnected() {
        return connected;
    }

    private synchronized void triggerConnected() {
        for (NetworkListener listener : new ArrayList<>(listeners)) {
            runOnFxThread(listener::onConnected);
        }
    }

    private synchronized void triggerDisconnected(String reason) {
        for (NetworkListener listener : new ArrayList<>(listeners)) {
            runOnFxThread(() -> listener.onDisconnected(reason));
        }
    }

    private synchronized void triggerMessageReceived(Message msg) {
        for (NetworkListener listener : new ArrayList<>(listeners)) {
            runOnFxThread(() -> listener.onMessageReceived(msg));
        }
    }

    private void runOnFxThread(Runnable action) {
        if (Platform.isFxApplicationThread()) {
            action.run();
        } else {
            Platform.runLater(action);
        }
    }
}
