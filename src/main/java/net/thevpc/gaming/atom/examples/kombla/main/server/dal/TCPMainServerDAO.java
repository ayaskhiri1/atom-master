package net.thevpc.gaming.atom.examples.kombla.main.server.dal;

import net.thevpc.gaming.atom.examples.kombla.main.shared.engine.AppConfig;
import net.thevpc.gaming.atom.examples.kombla.main.shared.model.DynamicGameModel;
import net.thevpc.gaming.atom.examples.kombla.main.shared.model.StartGameInfo;
import net.thevpc.gaming.atom.model.Player;
import net.thevpc.gaming.atom.model.Sprite;

import java.io.*;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class TCPMainServerDAO implements MainServerDAO {
    private volatile boolean running = false;
    private MainServerDAOListener listener;
    private AppConfig appConfig;
    private ServerSocket serverSocket;
    private ExecutorService threadPool;
    private Map<Integer, ClientSession> playerToSocketMap = new HashMap<>();

    // Définition des constantes de protocole
    private static final int CONNECT = 1;
    private static final int LEFT = 2;
    private static final int RIGHT = 3;
    private static final int UP = 4;
    private static final int DOWN = 5;
    private static final int FIRE = 6;
    private static final int OK = 7;

    public static class ClientSession {
        public int playerId;
        public Socket socket;
        public DataInputStream in;
        public DataOutputStream out;
    }

    @Override
    public void start(MainServerDAOListener listener, AppConfig properties) {
        this.listener = listener;
        this.appConfig = properties;

        // Utilisation d'un thread pool fixe pour éviter les problèmes de mémoire
        this.threadPool = Executors.newFixedThreadPool(10);

        int port = appConfig.getServerPort();

        new Thread(() -> startServer(port), "Server-Main-Thread").start();
    }

    private void startServer(int port) {
        try {
            serverSocket = new ServerSocket(port);
            running = true;
            System.out.println("Server started on port " + port);

            while (running && !serverSocket.isClosed()) {
                Socket clientSocket = serverSocket.accept();
                // Utilisation du thread pool au lieu de créer un nouveau thread à chaque fois
                threadPool.submit(() -> processClient(clientSocket));
            }
        } catch (IOException e) {
            if (running) {
                System.err.println("Server error: " + e.getMessage());
            }
        }
    }

    private void processClient(Socket clientSocket) {
        ClientSession cs = new ClientSession();
        cs.socket = clientSocket;

        try {
            cs.in = new DataInputStream(clientSocket.getInputStream());
            cs.out = new DataOutputStream(clientSocket.getOutputStream());

            // Lecture de la commande CONNECT
            int command = cs.in.readInt();
            if (command != CONNECT) {
                System.err.println("Expected CONNECT command, received: " + command);
                clientSocket.close();
                return;
            }

            String playerName = cs.in.readUTF();
            StartGameInfo startInfo = listener.onReceivePlayerJoined(playerName);
            cs.playerId = startInfo.getPlayerId();

            // Envoi des informations de début de jeu
            writeStartGameInfo(startInfo, cs);

            playerToSocketMap.put(cs.playerId, cs);

            System.out.println("Player " + playerName + " (ID: " + cs.playerId + ") connected");

            // Traitement des commandes du client
            processClientCommands(cs);

        } catch (IOException e) {
            System.err.println("Client processing error: " + e.getMessage());
        } finally {
            // Nettoyage en cas de déconnexion
            if (cs.playerId != 0) {
                playerToSocketMap.remove(cs.playerId);
                System.out.println("Player " + cs.playerId + " disconnected");
            }
            try {
                clientSocket.close();
            } catch (IOException ex) {
                // Ignorer les erreurs de fermeture
            }
        }
    }

    private void processClientCommands(ClientSession cs) {
        try {
            while (running && cs.socket != null && !cs.socket.isClosed()) {
                int command = cs.in.readInt();

                switch (command) {
                    case LEFT:
                        listener.onReceiveMoveLeft(cs.playerId);
                        break;
                    case RIGHT:
                        listener.onReceiveMoveRight(cs.playerId);
                        break;
                    case UP:
                        listener.onReceiveMoveUp(cs.playerId);
                        break;
                    case DOWN:
                        listener.onReceiveMoveDown(cs.playerId);
                        break;
                    case FIRE:
                        listener.onReceiveFire(cs.playerId);
                        break;
                    default:
                        System.err.println("Unknown command: " + command);
                }
            }
        } catch (IOException e) {
            if (running) {
                System.err.println("Client " + cs.playerId + " disconnected: " + e.getMessage());
            }
        }
    }

    private void writeStartGameInfo(StartGameInfo info, ClientSession cs) throws IOException {
        cs.out.writeInt(OK); // Ajout du code de réponse OK
        cs.out.writeInt(info.getPlayerId());

        int[][] maze = info.getMaze();
        cs.out.writeInt(maze.length);
        cs.out.writeInt(maze[0].length);

        for (int i = 0; i < maze.length; i++) {
            for (int j = 0; j < maze[i].length; j++) {
                cs.out.writeInt(maze[i][j]);
            }
        }
        cs.out.flush();
    }

    private void writePlayer(Player player, DataOutputStream out) throws IOException {
        out.writeInt(player.getId());
        out.writeUTF(player.getName() != null ? player.getName() : "");

        // Écriture des propriétés
        Map<String, Object> properties = player.getProperties();
        out.writeInt(properties.size());
        for (Map.Entry<String, Object> entry : properties.entrySet()) {
            out.writeUTF(entry.getKey());
            Object value = entry.getValue();
            out.writeUTF(value != null ? value.toString() : "");
        }
    }

    private void writeSprite(Sprite sprite, DataOutputStream out) throws IOException {
        out.writeInt(sprite.getId());
        out.writeUTF(sprite.getKind() != null ? sprite.getKind() : "");
        out.writeUTF(sprite.getName() != null ? sprite.getName() : "");
        out.writeDouble(sprite.getLocation().getX());
        out.writeDouble(sprite.getLocation().getY());
        out.writeDouble(sprite.getDirection());
        out.writeInt(sprite.getPlayerId());

        // Écriture des propriétés
        Map<String, Object> properties = sprite.getProperties();
        out.writeInt(properties.size());
        for (Map.Entry<String, Object> entry : properties.entrySet()) {
            out.writeUTF(entry.getKey());
            Object value = entry.getValue();
            out.writeUTF(value != null ? value.toString() : "");
        }
    }

    @Override
    public void sendModelChanged(DynamicGameModel dynamicGameModel) {
        for (ClientSession cs : playerToSocketMap.values()) {
            try {
                if (cs.socket != null && !cs.socket.isClosed()) {
                    cs.out.writeLong(dynamicGameModel.getFrame());

                    // Envoi des joueurs
                    List<Player> players = dynamicGameModel.getPlayers();
                    cs.out.writeInt(players.size());
                    for (Player player : players) {
                        writePlayer(player, cs.out);
                    }

                    // Envoi des sprites
                    List<Sprite> sprites = dynamicGameModel.getSprites();
                    cs.out.writeInt(sprites.size());
                    for (Sprite sprite : sprites) {
                        writeSprite(sprite, cs.out);
                    }
                    cs.out.flush();
                }
            } catch (IOException e) {
                System.err.println("Error sending model to client " + cs.playerId + ": " + e.getMessage());
                // Retirer le client en cas d'erreur d'envoi
                playerToSocketMap.remove(cs.playerId);
                try {
                    cs.socket.close();
                } catch (IOException ex) {
                    // Ignorer
                }
            }
        }
    }

    public void stop() {
        running = false;

        // Arrêt du thread pool
        if (threadPool != null) {
            threadPool.shutdown();
        }

        // Fermeture du server socket
        if (serverSocket != null && !serverSocket.isClosed()) {
            try {
                serverSocket.close();
            } catch (IOException e) {
                System.err.println("Error closing server socket: " + e.getMessage());
            }
        }

        // Fermeture de toutes les connexions clients
        for (ClientSession cs : playerToSocketMap.values()) {
            try {
                if (cs.socket != null && !cs.socket.isClosed()) {
                    cs.socket.close();
                }
            } catch (IOException e) {
                // Ignorer les erreurs de fermeture
            }
        }
        playerToSocketMap.clear();

        System.out.println("Server stopped");
    }
}