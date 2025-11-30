package net.thevpc.gaming.atom.examples.kombla.main.client.dal;

import net.thevpc.gaming.atom.examples.kombla.main.shared.dal.RMIClientService;
import net.thevpc.gaming.atom.examples.kombla.main.shared.model.DynamicGameModel;
import net.thevpc.gaming.atom.examples.kombla.main.shared.model.StartGameInfo;

import java.rmi.RemoteException;
import java.rmi.server.UnicastRemoteObject;

public class RMIClientImpl extends UnicastRemoteObject implements RMIClientService {
    private final MainClientDAOListener listener;

    public RMIClientImpl(MainClientDAOListener listener) throws RemoteException {
        this.listener = listener;
    }

    @Override
    public void modelChanged(DynamicGameModel model) throws RemoteException {
        if (listener != null) {
            listener.onModelChanged(model);
        }
    }

    @Override
    public StartGameInfo connect(String playerName) throws RemoteException {
        // Cette méthode est généralement appelée par le serveur, mais dans notre architecture
        // c'est le client qui initie la connexion. On peut laisser une implémentation vide
        // ou retourner null car le véritable processus de connexion est géré différemment.
        return null;
    }

    @Override
    public void receiveMoveLeft(int playerId) throws RemoteException {
        // Non utilisé côté client - le serveur envoie les commandes aux autres clients
    }

    @Override
    public void receiveMoveRight(int playerId) throws RemoteException {
        // Non utilisé côté client
    }

    @Override
    public void receiveMoveUp(int playerId) throws RemoteException {
        // Non utilisé côté client
    }

    @Override
    public void receiveMoveDown(int playerId) throws RemoteException {
        // Non utilisé côté client
    }

    @Override
    public void receiveFire(int playerId) throws RemoteException {
        // Non utilisé côté client
    }
}