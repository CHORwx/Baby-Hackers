/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package exception;

/**
 * Custom exception thrown when the fixed plain array reaches its
 * maximum capacity of 100 items.
 */
public class StorageFullException extends Exception {

    public StorageFullException(String message) {
        super(message);
    }
}