/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package exception;

/**
 * Custom exception thrown when item input fields are empty, null,
 * or contain invalid delimiter characters.
 */
public class InvalidItemException extends Exception {

    public InvalidItemException(String message) {
        super(message);
    }
}