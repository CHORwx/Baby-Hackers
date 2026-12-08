/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package model;

import exception.InvalidItemException;

/**
 * Subclass representing an item found on campus and awaiting claim.
 */
public class FoundItem extends Item {

    private String storageLocation;

    public FoundItem(String id, String name, String description, String location,
                     String imgPath, String contact, boolean isResolved, String storageLocation)
            throws InvalidItemException {
        super(id, name, description, location, imgPath, contact, isResolved);
        validateText(storageLocation, "Storage location");
        this.storageLocation = storageLocation.trim();
    }

    public String getStorageLocation() {
        return storageLocation;
    }

    public void setStorageLocation(String storageLocation) throws InvalidItemException {
        validateText(storageLocation, "Storage location");
        this.storageLocation = storageLocation.trim();
    }

    @Override
    public String getDetails() {
        String status = isResolved ? "CLAIMED" : "AVAILABLE FOR CLAIM";
        return "[FOUND - " + status + "] " + id + ": " + name
                + " (" + description + ") | Found at: " + location
                + " | Stored at: " + storageLocation + " | Contact: " + contact;
    }

    @Override
    public String toFileString() {
        // 9 pipe-delimited fields matching Member 2's FileHandler contract
        return "FOUND|" + id + "|" + name + "|" + description + "|"
                + location + "|" + imgPath + "|" + contact + "|"
                + isResolved + "|" + storageLocation;
    }

    @Override
    public String toJson() {
        return "{"
                + "\"type\":\"FOUND\","
                + "\"id\":\"" + escapeJson(id) + "\","
                + "\"name\":\"" + escapeJson(name) + "\","
                + "\"description\":\"" + escapeJson(description) + "\","
                + "\"location\":\"" + escapeJson(location) + "\","
                + "\"imgPath\":\"" + escapeJson(imgPath) + "\","
                + "\"contact\":\"" + escapeJson(contact) + "\","
                + "\"isResolved\":" + isResolved + ","
                + "\"storageLocation\":\"" + escapeJson(storageLocation) + "\""
                + "}";
    }
}
