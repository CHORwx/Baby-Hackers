/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package model;

import exception.InvalidItemException;

/**
 * Subclass representing an item reported as lost by a student.
 */
public class LostItem extends Item {

    private String lostDate;

    public LostItem(String id, String name, String description, String location,
                    String imgPath, String contact, boolean isResolved, String lostDate)
            throws InvalidItemException {
        super(id, name, description, location, imgPath, contact, isResolved);
        validateText(lostDate, "Lost date");
        this.lostDate = lostDate.trim();
    }

    public String getLostDate() {
        return lostDate;
    }

    public void setLostDate(String lostDate) throws InvalidItemException {
        validateText(lostDate, "Lost date");
        this.lostDate = lostDate.trim();
    }

    @Override
    public String getDetails() {
        String status = isResolved ? "RESOLVED" : "STILL MISSING";
        return "[LOST - " + status + "] " + id + ": " + name
                + " (" + description + ") | Last seen at: " + location
                + " on " + lostDate + " | Contact: " + contact;
    }

    @Override
    public String toFileString() {
        // 9 pipe-delimited fields matching Member 2's FileHandler contract
        return "LOST|" + id + "|" + name + "|" + description + "|"
                + location + "|" + imgPath + "|" + contact + "|"
                + isResolved + "|" + lostDate;
    }

    @Override
    public String toJson() {
        return "{"
                + "\"type\":\"LOST\","
                + "\"id\":\"" + escapeJson(id) + "\","
                + "\"name\":\"" + escapeJson(name) + "\","
                + "\"description\":\"" + escapeJson(description) + "\","
                + "\"location\":\"" + escapeJson(location) + "\","
                + "\"imgPath\":\"" + escapeJson(imgPath) + "\","
                + "\"contact\":\"" + escapeJson(contact) + "\","
                + "\"isResolved\":" + isResolved + ","
                + "\"lostDate\":\"" + escapeJson(lostDate) + "\""
                + "}";
    }
}