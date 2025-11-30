/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package net.thevpc.gaming.atom.examples.kombla.main.shared.dal;

import net.thevpc.gaming.atom.examples.kombla.main.shared.model.DynamicGameModel;
import net.thevpc.gaming.atom.examples.kombla.main.shared.model.StartGameInfo;

import java.rmi.Remote;
import java.rmi.RemoteException;

/**
 *
 * @author aya
 */
public interface RMIClientService extends Remote {
    void modelChanged(DynamicGameModel model) throws RemoteException;
    StartGameInfo connect(String playerName) throws RemoteException;
    void receiveMoveLeft(int playerId) throws RemoteException;
    void receiveMoveRight(int playerId) throws RemoteException;
    void receiveMoveUp(int playerId) throws RemoteException;
    void receiveMoveDown(int playerId) throws RemoteException;
    void receiveFire(int playerId) throws RemoteException;
}
