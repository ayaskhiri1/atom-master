package net.thevpc.gaming.atom.examples.kombla.main.client.dal;

import net.thevpc.gaming.atom.examples.kombla.main.shared.dal.RMIClientService;
import net.thevpc.gaming.atom.examples.kombla.main.shared.dal.RMIServerService;
import net.thevpc.gaming.atom.examples.kombla.main.shared.engine.AppConfig;
import net.thevpc.gaming.atom.examples.kombla.main.shared.model.DynamicGameModel;
import net.thevpc.gaming.atom.examples.kombla.main.shared.model.StartGameInfo;

import java.rmi.RemoteException;
import java.rmi.registry.LocateRegistry;
import java.rmi.registry.Registry;
import java.rmi.server.UnicastRemoteObject;

public class RMIMainClientDAO implements MainClientDAO, RMIClientService {

    private MainClientDAOListener listener;
    private RMIServerService serverService;
    private int playerId;
    private String serverAddress;
    private int serverPort;

    @Override
    public void start(MainClientDAOListener listener, AppConfig properties) {
        this.listener = listener;
        this.serverAddress = properties.getServerAddress();
        this.serverPort = properties.getServerPort();
    }

    @Override
    public StartGameInfo connect() {
        try {
            Registry registry = LocateRegistry.getRegistry(serverAddress, serverPort);
            serverService = (RMIServerService) registry.lookup("GameServer");

            // Exporter ce client comme objet RMI
            RMIClientService clientStub = (RMIClientService) UnicastRemoteObject.exportObject(this, 0);

            StartGameInfo startInfo = serverService.connect("Player", clientStub);
            this.playerId = startInfo.getPlayerId();

            return startInfo;

        } catch (Exception e) {
            throw new RuntimeException("Erreur connexion au serveur RMI", e);
        }
    }

    @Override
    public void modelChanged(DynamicGameModel model) throws RemoteException {
        listener.onModelChanged(model);
    }

    @Override
    public void sendMoveLeft() {
        try {
            serverService.moveLeft(playerId);
        } catch (RemoteException e) {
            System.err.println("Erreur envoi mouvement gauche: " + e.getMessage());
        }
    }

    @Override
    public void sendMoveRight() {
        try {
            serverService.moveRight(playerId);
        } catch (RemoteException e) {
            System.err.println("Erreur envoi mouvement droite: " + e.getMessage());
        }
    }

    @Override
    public void sendMoveUp() {
        try {
            serverService.moveUp(playerId);
        } catch (RemoteException e) {
            System.err.println("Erreur envoi mouvement haut: " + e.getMessage());
        }
    }

    @Override
    public void sendMoveDown() {
        try {
            serverService.moveDown(playerId);
        } catch (RemoteException e) {
            System.err.println("Erreur envoi mouvement bas: " + e.getMessage());
        }
    }

    @Override
    public void sendFire() {
        try {
            serverService.fire(playerId);
        } catch (RemoteException e) {
            System.err.println("Erreur envoi tir: " + e.getMessage());
        }
    }

    public void stop() {
        try {
            UnicastRemoteObject.unexportObject(this, true);
        } catch (Exception e) {
            System.err.println("Erreur arrêt client RMI: " + e.getMessage());
        }
    }

    // Méthodes RMI supplémentaires (non utilisées côté client)
    @Override
    public StartGameInfo connect(String playerName) throws RemoteException {
        return null; // Non utilisé côté client
    }

    @Override
    public void receiveMoveLeft(int playerId) throws RemoteException {
        // Non utilisé
    }

    @Override
    public void receiveMoveRight(int playerId) throws RemoteException {
        // Non utilisé
    }

    @Override
    public void receiveMoveUp(int playerId) throws RemoteException {
        // Non utilisé
    }

    @Override
    public void receiveMoveDown(int playerId) throws RemoteException {
        // Non utilisé
    }

    @Override
    public void receiveFire(int playerId) throws RemoteException {
        // Non utilisé
    }
}