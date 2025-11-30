package net.thevpc.gaming.atom.examples.kombla.main.server.dal;

import net.thevpc.gaming.atom.examples.kombla.main.shared.dal.RMIClientService;
import net.thevpc.gaming.atom.examples.kombla.main.shared.dal.RMIServerService;
import net.thevpc.gaming.atom.examples.kombla.main.shared.engine.AppConfig;
import net.thevpc.gaming.atom.examples.kombla.main.shared.model.DynamicGameModel;
import net.thevpc.gaming.atom.examples.kombla.main.shared.model.StartGameInfo;

import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;
import java.util.HashMap;
import java.util.Map;

public class RMIMainServerDAO implements MainServerDAO {

    private RMIServerServiceImpl serverService;
    private MainServerDAOListener listener;
    private AppConfig appConfig;

    // Classe interne pour l'implémentation du service RMI
    public class RMIServerServiceImpl extends UnicastRemoteObject implements RMIServerService {
        private Map<Integer, RMIClientService> playerMap = new HashMap<>();
        private int nextPlayerId = 1;

        protected RMIServerServiceImpl() throws RemoteException {
            super();
        }

        @Override
        public StartGameInfo connect(String playerName, RMIClientService client) throws RemoteException {
            StartGameInfo startInfo = listener.onReceivePlayerJoined(playerName);
            int playerId = startInfo.getPlayerId();

            playerMap.put(playerId, client);
            System.out.println("Player " + playerName + " (ID: " + playerId + ") connected via RMI");

            return startInfo;
        }

        @Override
        public void moveLeft(int playerId) throws RemoteException {
            listener.onReceiveMoveLeft(playerId);
        }

        @Override
        public void moveRight(int playerId) throws RemoteException {
            listener.onReceiveMoveRight(playerId);
        }

        @Override
        public void moveUp(int playerId) throws RemoteException {
            listener.onReceiveMoveUp(playerId);
        }

        @Override
        public void moveDown(int playerId) throws RemoteException {
            listener.onReceiveMoveDown(playerId);
        }

        @Override
        public void fire(int playerId) throws RemoteException {
            listener.onReceiveFire(playerId);
        }

        public Map<Integer, RMIClientService> getPlayerMap() {
            return playerMap;
        }
    }

    @Override
    public void start(MainServerDAOListener listener, AppConfig properties) {
        this.listener = listener;
        this.appConfig = properties;

        try {
            serverService = new RMIServerServiceImpl();
            int port = appConfig.getServerPort();

            Registry registry;
            try {
                registry = LocateRegistry.createRegistry(port);
                System.out.println("RMI Registry créé sur le port " + port);
            } catch (RemoteException e) {
                registry = LocateRegistry.getRegistry(port);
                System.out.println("RMI Registry trouvé sur le port " + port);
            }

            registry.rebind("GameServer", serverService);
            System.out.println("Serveur RMI prêt sur le port " + port);

        } catch (RemoteException e) {
            throw new RuntimeException("Erreur démarrage serveur RMI", e);
        }
    }

    @Override
    public void sendModelChanged(DynamicGameModel dynamicGameModel) {
        if (serverService != null) {
            Map<Integer, RMIClientService> currentPlayers = serverService.getPlayerMap();
            for (Map.Entry<Integer, RMIClientService> entry : currentPlayers.entrySet()) {
                try {
                    RMIClientService client = entry.getValue();
                    client.modelChanged(dynamicGameModel);
                } catch (RemoteException e) {
                    System.err.println("Erreur envoi modèle au client " + entry.getKey() + ": " + e.getMessage());
                    // Retirer le client déconnecté
                    serverService.getPlayerMap().remove(entry.getKey());
                }
            }
        }
    }

    public void stop() {
        if (serverService != null) {
            try {
                Registry registry = LocateRegistry.getRegistry(appConfig.getServerPort());
                registry.unbind("GameServer");
                UnicastRemoteObject.unexportObject(serverService, true);
                System.out.println("Serveur RMI arrêté");
            } catch (Exception e) {
                System.err.println("Erreur arrêt serveur RMI: " + e.getMessage());
            }
        }
    }
}