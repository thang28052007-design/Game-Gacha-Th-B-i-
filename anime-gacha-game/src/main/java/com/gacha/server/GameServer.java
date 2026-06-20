package com.gacha.server;

import com.gacha.common.protocol.Message;
import com.gacha.common.protocol.MessageAction;
import com.gacha.server.config.AppConfig;
import com.gacha.server.service.AuthService;
import java.io.IOException;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Collections;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * GameServer listens on TCP socket port (configurable), accepting client connections
 * and managing them in a fixed-size thread pool.
 * 
 * Architecture:
 * - Uses ExecutorService with FixedThreadPool to limit concurrent clients
 * - Each client is handled by a separate ClientHandler thread
 * - ConcurrentHashMap for thread-safe client registry
 * - AuthService initializes default accounts on startup
 */
public class GameServer {
    private final ServerSocket serverSocket;
    private final ExecutorService threadPool;
    private final ConcurrentHashMap<String, ClientHandler> clientsMap = new ConcurrentHashMap<>();
    private final Set<ClientHandler> unauthenticatedClients = Collections.newSetFromMap(new ConcurrentHashMap<>());
    private volatile boolean running = true;

    public GameServer(int port, int maxClients) throws IOException {
        this.serverSocket = new ServerSocket(port);
        this.threadPool = Executors.newFixedThreadPool(maxClients);
        System.out.println("[SERVER] Gacha Game Server started on port " + port);
        System.out.println("[SERVER] Max concurrent clients: " + maxClients);
    }

    public void start() {
        // Auto-initialize database tables if missing
        DatabaseConnection.initializeDatabase();

        // Initialize default user accounts (admin/user1) if they don't exist
        AuthService authService = new AuthService();
        authService.initializeDefaultUsers();
        System.out.println("[SERVER] Default accounts initialized.");

        while (running) {
            try {
                Socket clientSocket = serverSocket.accept();
                System.out.println("[SERVER] New connection from: " + clientSocket.getRemoteSocketAddress());
                ClientHandler handler = new ClientHandler(clientSocket, this);
                unauthenticatedClients.add(handler);
                threadPool.execute(handler);
            } catch (IOException e) {
                if (running) {
                    System.err.println("[SERVER] Error accepting client connection: " + e.getMessage());
                }
            }
        }
    }

    public synchronized boolean registerClient(String username, ClientHandler handler) {
        if (username == null || username.trim().isEmpty()) {
            return false;
        }
        String cleanUsername = username.trim();
        if (clientsMap.containsKey(cleanUsername)) {
            return false;
        }
        clientsMap.put(cleanUsername, handler);
        unauthenticatedClients.remove(handler);
        System.out.println("[SERVER] User registered: " + cleanUsername);
        broadcastSystemMessage(cleanUsername + " has joined the server!");
        return true;
    }

    public void removeClient(ClientHandler handler) {
        unauthenticatedClients.remove(handler);
        String username = handler.getUsername();
        if (username != null) {
            clientsMap.remove(username);
            System.out.println("[SERVER] User disconnected: " + username);
            broadcastSystemMessage(username + " has left the server.");
        } else {
            System.out.println("[SERVER] Unauthenticated client disconnected.");
        }
    }

    public void broadcastMessage(Message msg) {
        String json = msg.toJson();
        for (ClientHandler handler : clientsMap.values()) {
            handler.sendMessage(json);
        }
    }

    public void broadcastSystemMessage(String content) {
        Message sysMsg = new Message(MessageAction.CHAT)
                .setSender("SYSTEM")
                .setMessage(content);
        broadcastMessage(sysMsg);
    }

    public boolean sendPrivateMessage(String targetUsername, Message msg) {
        ClientHandler targetHandler = clientsMap.get(targetUsername);
        if (targetHandler != null) {
            targetHandler.sendMessage(msg.toJson());
            return true;
        }
        return false;
    }

    public int getOnlineCount() {
        return clientsMap.size();
    }

    public void stop() {
        running = false;
        try {
            if (serverSocket != null && !serverSocket.isClosed()) {
                serverSocket.close();
            }
        } catch (IOException e) {
            System.err.println("[SERVER] Error closing server socket: " + e.getMessage());
        }
        threadPool.shutdownNow();
        com.gacha.server.config.HibernateUtil.shutdown();
        System.out.println("[SERVER] Server stopped.");
    }

    public static void main(String[] args) {
        try {
            AppConfig config = AppConfig.getInstance();
            int port = config.getServerPort();
            int maxClients = config.getMaxClients();
            
            GameServer server = new GameServer(port, maxClients);
            Runtime.getRuntime().addShutdownHook(new Thread(server::stop));
            server.start();
        } catch (IOException e) {
            System.err.println("[SERVER] Fatal error starting server: " + e.getMessage());
        }
    }
}
