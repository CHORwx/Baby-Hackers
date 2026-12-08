package persistence;

import exception.InvalidItemException;
import model.FoundItem;
import model.Item;
import model.LostItem;
import util.ProjectPaths;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;

public class FileHandler {

    private static final String FILE_PATH = "data/items.txt";
    private static final File DATA_FILE = ProjectPaths.getProjectRoot().resolve(FILE_PATH).toFile();

    public static void saveItems(Item[] items, int itemCount) {
        if (DATA_FILE.getParentFile() != null) {
            DATA_FILE.getParentFile().mkdirs();
        }

        try (PrintWriter writer = new PrintWriter(new FileWriter(DATA_FILE))) {
            for (int i = 0; i < itemCount; i++) {
                Item item = items[i];
                if (item != null) {
                    writer.println(item.toFileString());
                }
            }
            System.out.println("Saved " + itemCount + " items to " + FILE_PATH);
        } catch (IOException e) {
            System.err.println("Error saving items to file: " + e.getMessage());
        }
    }

    public static int loadItems(Item[] items) {
        if (!DATA_FILE.exists()) {
            System.out.println("No existing items.txt found. Starting with an empty list.");
            return 0;
        }

        int count = 0;
        try (BufferedReader reader = new BufferedReader(new FileReader(DATA_FILE))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) {
                    continue;
                }
                if (count >= items.length) {
                    System.err.println("Warning: File contains more items than array capacity (" + items.length + ").");
                    break;
                }

                String[] parts = line.split("\\|");
                if (parts.length < 9) {
                    System.err.println("Skipping corrupted line: " + line);
                    continue;
                }

                String type = parts[0].trim();
                String id = parts[1].trim();
                String name = parts[2].trim();
                String description = parts[3].trim();
                String location = parts[4].trim();
                String imgPath = parts[5].trim();
                String contact = parts[6].trim();
                boolean isResolved = Boolean.parseBoolean(parts[7].trim());
                String extraField = parts[8].trim();

                try {
                    if (type.equalsIgnoreCase("LOST")) {
                        items[count] = new LostItem(id, name, description, location, imgPath, contact, isResolved, extraField);
                        count++;
                    } else if (type.equalsIgnoreCase("FOUND")) {
                        items[count] = new FoundItem(id, name, description, location, imgPath, contact, isResolved, extraField);
                        count++;
                    }
                } catch (InvalidItemException e) {
                    System.err.println("Skipping invalid item record: " + e.getMessage());
                }
            }
            System.out.println("Loaded " + count + " items from " + FILE_PATH);
        } catch (IOException e) {
            System.err.println("Error loading items from file: " + e.getMessage());
        }
        return count;
    }
}
