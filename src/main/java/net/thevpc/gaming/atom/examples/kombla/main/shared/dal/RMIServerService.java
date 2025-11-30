/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package net.thevpc.gaming.atom.examples.kombla.main.shared.dal;

import net.thevpc.gaming.atom.examples.kombla.main.shared.model.StartGameInfo;

import java.rmi.Remote;
import java.rmi.RemoteException;

/**
 *
 * @author aya
 */
public interface RMIServerService extends Remote {

    StartGameInfo connect(String playerName, RMIClientService client) throws RemoteException;
    void moveLeft(int playerId) throws RemoteException;
    void moveRight(int playerId) throws RemoteException;
    void moveUp(int playerId) throws RemoteException;
    void moveDown(int playerId) throws RemoteException;
    void fire(int playerId) throws RemoteException;
}
    
    
    
