/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package manager;

import exception.InvalidItemException;
import exception.StorageFullException;
import model.Item;
import persistence.FileHandler;

/**
 * Core backend manager using a fixed-capacity plain array (Item[100])
 * and a manual counter variable. Strictly avoids java.util collections.
 */
public class ItemManager {

    public static final int MAX_CAPACITY = 100;
    private Item[] items;
    private int itemCount;

    public ItemManager() {
        this.items = new Item[MAX_CAPACITY];
        this.itemCount = 0;
    }

    /**
     * Generates a unique sequential ID such as "L001" or "F002".
     */
    public String generateNextId(String type) {
        String prefix = (type != null && type.equalsIgnoreCase("FOUND")) ? "F" : "L";
        int maxNum = 0;

        for (int i = 0; i < itemCount; i++) {
            String currentId = items[i].getId();
            if (currentId.startsWith(prefix) && currentId.length() > 1) {
                try {
                    int num = Integer.parseInt(currentId.substring(1));
                    if (num > maxNum) {
                        maxNum = num;
                    }
                } catch (NumberFormatException ignored) {
                    // Skip non-numeric IDs safely
                }
            }
        }

        int nextNum = maxNum + 1;
        if (nextNum < 10) {
            return prefix + "00" + nextNum;
        } else if (nextNum < 100) {
            return prefix + "0" + nextNum;
        }
        return prefix + nextNum;
    }

    /**
     * Adds a new LostItem or FoundItem into the plain array.
     */
    public void addItem(Item item) throws InvalidItemException, StorageFullException {
        if (item == null) {
            throw new InvalidItemException("Item object cannot be null.");
        }
        if (itemCount >= MAX_CAPACITY) {
            throw new StorageFullException("Storage capacity full (" + MAX_CAPACITY + " items max).");
        }
        if (getItemById(item.getId()) != null) {
            throw new InvalidItemException("Duplicate item ID: " + item.getId());
        }

        items[itemCount] = item;
        itemCount++;

        // Phase 3 Hook: Uncomment after Member 2 pushes FileHandler
        FileHandler.saveItems(items, itemCount);
    }

    /**
     * Returns a compact copy of all active items currently stored.
     */
    public Item[] getAllItems() {
        Item[] result = new Item[itemCount];
        for (int i = 0; i < itemCount; i++) {
            result[i] = items[i];
        }
        return result;
    }

    /**
     * Exposes the underlying array for Member 2's FileHandler persistence.
     */
    public Item[] getRawItems() {
        return items;
    }

    /**
     * Returns the exact number of stored items.
     */
    public int getItemCount() {
        return itemCount;
    }

    /**
     * For MainApp to set on boot
     */
    public void setItemCount(int count) {
        if (count >= 0 && count <= MAX_CAPACITY) {
            this.itemCount = count;
        }
    }

    /**
     * Searches for a single item by its exact ID.
     */
    public Item getItemById(String id) {
        if (id == null || id.trim().isEmpty()) {
            return null;
        }
        for (int i = 0; i < itemCount; i++) {
            if (items[i].getId().equalsIgnoreCase(id.trim())) {
                return items[i];
            }
        }
        return null;
    }

    /**
     * Searches items by keyword across name, description, and location.
     */
    public Item[] searchItems(String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return getAllItems();
        }
        String query = keyword.trim().toLowerCase();

        // Pass 1: Count matches to allocate exact plain array size
        int matchCount = 0;
        for (int i = 0; i < itemCount; i++) {
            if (matchesKeyword(items[i], query)) {
                matchCount++;
            }
        }

        // Pass 2: Populate matched items
        Item[] matches = new Item[matchCount];
        int index = 0;
        for (int i = 0; i < itemCount; i++) {
            if (matchesKeyword(items[i], query)) {
                matches[index] = items[i];
                index++;
            }
        }
        return matches;
    }

    private boolean matchesKeyword(Item item, String lowerQuery) {
        return item.getName().toLowerCase().contains(lowerQuery)
                || item.getDescription().toLowerCase().contains(lowerQuery)
                || item.getLocation().toLowerCase().contains(lowerQuery);
    }

    /**
     * Marks an existing item as resolved/claimed by ID.
     */
    public void markAsResolved(String id) throws InvalidItemException {
        setResolvedState(id, true);
    }

    /**
     * Reverts a resolved item back to its active unresolved state by ID.
     */
    public void markAsUnresolved(String id) throws InvalidItemException {
        setResolvedState(id, false);
    }

    /**
     * Flips an item's resolved flag and persists the change to items.txt.
     */
    private void setResolvedState(String id, boolean resolved) throws InvalidItemException {
        Item target = getItemById(id);
        if (target == null) {
            throw new InvalidItemException("Item with ID '" + id + "' was not found.");
        }
        target.setResolved(resolved);

        // Phase 3 Hook: Uncomment after Member 2 pushes FileHandler
        FileHandler.saveItems(items, itemCount);
    }

    /**
     * Deletes an item by ID and shifts subsequent array elements left.
     */
    public void deleteItem(String id) throws InvalidItemException {
        if (id == null || id.trim().isEmpty()) {
            throw new InvalidItemException("Item ID cannot be empty.");
        }

        int foundIndex = -1;
        for (int i = 0; i < itemCount; i++) {
            if (items[i].getId().equalsIgnoreCase(id.trim())) {
                foundIndex = i;
                break;
            }
        }

        if (foundIndex == -1) {
            throw new InvalidItemException("Item with ID '" + id + "' was not found.");
        }

        // Shift remaining elements left to keep array contiguous
        for (int j = foundIndex; j < itemCount - 1; j++) {
            items[j] = items[j + 1];
        }
        items[itemCount - 1] = null;
        itemCount--;

        // Phase 3 Hook: Uncomment after Member 2 pushes FileHandler
        FileHandler.saveItems(items, itemCount);
    }

    /**
     * Clears all items in memory (used before reloading from items.txt).
     */
    public void clearAll() {
        for (int i = 0; i < itemCount; i++) {
            items[i] = null;
        }
        itemCount = 0;
    }

    /**
     * Converts all stored items into a JSON array string for HTTP responses.
     */
    public String getAllItemsJson() {
        StringBuilder sb = new StringBuilder();
        sb.append("[");
        for (int i = 0; i < itemCount; i++) {
            sb.append(items[i].toJson());
            if (i < itemCount - 1) {
                sb.append(",");
            }
        }
        sb.append("]");
        return sb.toString();
    }
}