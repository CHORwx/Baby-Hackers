/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package model;

import exception.InvalidItemException;

/**
 * Abstract parent class representing a general campus Lost & Found item.
 * Defines shared attributes and polymorphic contracts for subclasses.
 */
public abstract class Item {

    protected String id;
    protected String name;
    protected String description;
    protected String location;
    protected String imgPath;
    protected String contact;
    protected boolean isResolved;

    /**
     * Constructs an Item and validates all required fields.
     */
    public Item(String id, String name, String description, String location,
                String imgPath, String contact, boolean isResolved) throws InvalidItemException {
        validateText(id, "Item ID");
        validateText(name, "Item name");
        validateText(description, "Description");
        validateText(location, "Location");
        validateText(contact, "Contact information");

        this.id = id.trim();
        this.name = name.trim();
        this.description = description.trim();
        this.location = location.trim();
        this.contact = contact.trim();
        this.isResolved = isResolved;

        // Default image path if user does not upload a photo
        if (imgPath == null || imgPath.trim().isEmpty()) {
            this.imgPath = "default.png";
        } else {
            validateNoPipe(imgPath, "Image path");
            this.imgPath = imgPath.trim();
        }
    }

    /**
     * Validates that a required text field is non-empty and free of '|' delimiters.
     */
    protected void validateText(String value, String fieldLabel) throws InvalidItemException {
        if (value == null || value.trim().isEmpty()) {
            throw new InvalidItemException(fieldLabel + " cannot be empty.");
        }
        validateNoPipe(value, fieldLabel);
    }

    /**
     * Prevents the pipe delimiter '|' from corrupting items.txt storage.
     */
    protected void validateNoPipe(String value, String fieldLabel) throws InvalidItemException {
        if (value.contains("|")) {
            throw new InvalidItemException(fieldLabel + " cannot contain the '|' character.");
        }
    }

    // --- Getters and Setters ---
    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) throws InvalidItemException {
        validateText(name, "Item name");
        this.name = name.trim();
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) throws InvalidItemException {
        validateText(description, "Description");
        this.description = description.trim();
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) throws InvalidItemException {
        validateText(location, "Location");
        this.location = location.trim();
    }

    public String getImgPath() {
        return imgPath;
    }

    public void setImgPath(String imgPath) throws InvalidItemException {
        if (imgPath == null || imgPath.trim().isEmpty()) {
            this.imgPath = "default.png";
        } else {
            validateNoPipe(imgPath, "Image path");
            this.imgPath = imgPath.trim();
        }
    }

    public String getContact() {
        return contact;
    }

    public void setContact(String contact) throws InvalidItemException {
        validateText(contact, "Contact information");
        this.contact = contact.trim();
    }

    public boolean isResolved() {
        return isResolved;
    }

    public void setResolved(boolean resolved) {
        this.isResolved = resolved;
    }

    /**
     * Escapes quotes and backslashes for clean JSON output without external libraries.
     */
    protected String escapeJson(String input) {
        if (input == null) {
            return "";
        }
        return input.replace("\\", "\\\\")
                    .replace("\"", "\\\"")
                    .replace("\n", " ")
                    .replace("\r", " ");
    }

    /**
     * Polymorphic method to format human-readable item details.
     */
    public abstract String getDetails();

    /**
     * Serializes the item into the 9-field pipe-delimited format for items.txt.
     */
    public abstract String toFileString();

    /**
     * Serializes the item into a JSON object string for the HTTP API.
     */
    public abstract String toJson();
}
