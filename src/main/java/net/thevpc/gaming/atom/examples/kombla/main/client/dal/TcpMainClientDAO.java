package net.thevpc.gaming.atom.examples.kombla.main.client.dal;

import net.thevpc.gaming.atom.examples.kombla.main.shared.engine.AppConfig;
import net.thevpc.gaming.atom.examples.kombla.main.shared.model.StartGameInfo;
import net.thevpc.gaming.atom.examples.kombla.main.shared.model.DynamicGameModel;
import net.thevpc.gaming.atom.model.Player;
import net.thevpc.gaming.atom.model.Sprite;
import net.thevpc.gaming.atom.model.DefaultPlayer;
import net.thevpc.gaming.atom.model.DefaultSprite;

import java.io.*;
import java.net.Socket;
import java.util.HashMap;
import java.util.Map;

public class TcpMainClientDAO implements MainClientDAO {
    private MainClientDAOListener listener;
    private Socket socket;
    private DataInputStream in;
    private DataOutputStream out;
    private boolean running = false;

    // Définition des constantes de protocole (équivalent à ProtocolConstants)
    private static final int CONNECT = 1;
    private static final int LEFT = 2;
    private static final int RIGHT = 3;
    private static final int UP = 4;
    private static final int DOWN = 5;
    private static final int FIRE = 6;
    private static final int OK = 7;

    @Override
    public void start(MainClientDAOListener listener, AppConfig properties) {
        this.listener = listener;
        // Le thread de réception sera démarré après la connexion
    }

    private void onLoopReceiveModelChanged() {
        running = true;
        while (running && socket != null && !socket.isClosed()) {
            try {
                DynamicGameModel model = new DynamicGameModel();
                model.setFrame(in.readLong());
                int playerCount = in.readInt();
                Player[] players = new Player[playerCount];
                for (int i = 0; i < playerCount; i++) {
                    players[i] = readPlayer();
                }
                model.setPlayers(java.util.Arrays.asList(players));
                int spriteCount = in.readInt();
                Sprite[] sprites = new Sprite[spriteCount];
                for (int i = 0; i < spriteCount; i++) {
                    sprites[i] = readSprite();
                }
                model.setSprites(java.util.Arrays.asList(sprites));
                if (model != null) {
                    listener.onModelChanged(model);
                }
            } catch (IOException e) {
                if (running) {
                    System.err.println("Erreur de réception du modèle: " + e.getMessage());
                }
                break;
            }
        }
    }

    @Override
    public StartGameInfo connect() {
        try {
            socket = new Socket("localhost", 12345);
            in = new DataInputStream(socket.getInputStream());
            out = new DataOutputStream(socket.getOutputStream());
            out.writeInt(CONNECT);
            out.writeUTF("Player"); // Vous pouvez rendre le nom configurable si besoin

            // Lire la réponse OK du serveur
            int response = in.readInt();
            if (response != OK) {
                throw new IOException("Réserve serveur invalide: " + response);
            }

            StartGameInfo startInfo = readStartGameInfo();

            // Démarrer le thread de réception après la connexion réussie
            new Thread(this::onLoopReceiveModelChanged).start();

            return startInfo;
        } catch (IOException e) {
            throw new RuntimeException("Erreur de connexion au serveur", e);
        }
    }

    private StartGameInfo readStartGameInfo() throws IOException {
        int playerId = in.readInt();
        int rows = in.readInt();
        int cols = in.readInt();
        int[][] maze = new int[rows][cols];
        for (int i = 0; i < rows; i++) {
            for (int j = 0; j < cols; j++) {
                maze[i][j] = in.readInt();
            }
        }

        return new StartGameInfo(playerId, maze);
    }

    private Player readPlayer() throws IOException {
        int id = in.readInt();
        String name = in.readUTF();
        DefaultPlayer player = new DefaultPlayer();
        player.setId(id);
        player.setName(name);
        int propertyCount = in.readInt();
        for (int i = 0; i < propertyCount; i++) {
            String key = in.readUTF();
            String value = in.readUTF();
            player.setProperty(key, value);
        }
        return player;
    }

    private Sprite readSprite() throws IOException {
        int id = in.readInt();
        String kind = in.readUTF();
        String name = in.readUTF();
        double x = in.readDouble();
        double y = in.readDouble();
        double direction = in.readDouble();
        int playerId = in.readInt();
        DefaultSprite sprite = new DefaultSprite(kind);
        sprite.setId(id);
        sprite.setName(name);
        sprite.setLocation(x, y);
        sprite.setDirection(direction);
        sprite.setPlayerId(playerId);
        int propertyCount = in.readInt();
        for (int i = 0; i < propertyCount; i++) {
            String key = in.readUTF();
            String value = in.readUTF();
            sprite.setProperty(key, value);
        }
        return sprite;
    }

    @Override
    public void sendMoveLeft() {
        if (out != null) {
            try {
                out.writeInt(LEFT);
                out.flush();
            } catch (IOException e) {
                System.err.println("Erreur envoi commande LEFT: " + e.getMessage());
            }
        }
    }

    @Override
    public void sendMoveRight() {
        if (out != null) {
            try {
                out.writeInt(RIGHT);
                out.flush();
            } catch (IOException e) {
                System.err.println("Erreur envoi commande RIGHT: " + e.getMessage());
            }
        }
    }

    @Override
    public void sendMoveUp() {
        if (out != null) {
            try {
                out.writeInt(UP);
                out.flush();
            } catch (IOException e) {
                System.err.println("Erreur envoi commande UP: " + e.getMessage());
            }
        }
    }

    @Override
    public void sendMoveDown() {
        if (out != null) {
            try {
                out.writeInt(DOWN);
                out.flush();
            } catch (IOException e) {
                System.err.println("Erreur envoi commande DOWN: " + e.getMessage());
            }
        }
    }

    @Override
    public void sendFire() {
        if (out != null) {
            try {
                out.writeInt(FIRE);
                out.flush();
            } catch (IOException e) {
                System.err.println("Erreur envoi commande FIRE: " + e.getMessage());
            }
        }
    }

    public void stop() {
        running = false;
        if (socket != null) {
            try {
                socket.close();
            } catch (IOException e) {
                System.err.println("Erreur fermeture socket client: " + e.getMessage());
            }
        }
    }
}