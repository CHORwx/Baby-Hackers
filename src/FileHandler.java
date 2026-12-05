import java.io.BufferedReader;
import java.io.File;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.io.PrintWriter;

public class FileHandler {

    private static final String FILE_PATH = "data/items.txt";

    // 1. SAVE: Writes all items from the plain array into data/items.txt
    public static void saveItems(Item[] items, int itemCount) {
        // Ensure the data/ folder exists before writing
        File file = new File(FILE_PATH);
        if (file.getParentFile() != null) {
            file.getParentFile().mkdirs();
        }

        try (PrintWriter writer = new PrintWriter(new FileWriter(file))) {
            for (int i = 0; i < itemCount; i++) {
                Item item = items[i];
                if (item == null) continue;

                // Polymorphism in action: check which subclass it is to get the 9th field
                if (item instanceof LostItem) {
                    LostItem lost = (LostItem) item;
                    writer.println("LOST|" +
                            lost.getId() + "|" +
                            lost.getName() + "|" +
                            lost.getDescription() + "|" +
                            lost.getLocation() + "|" +
                            lost.getImgPath() + "|" +
                            lost.getContact() + "|" +
                            lost.isResolved() + "|" +
                            lost.getLostDate());
                } else if (item instanceof FoundItem) {
                    FoundItem found = (FoundItem) item;
                    writer.println("FOUND|" +
                            found.getId() + "|" +
                            found.getName() + "|" +
                            found.getDescription() + "|" +
                            found.getLocation() + "|" +
                            found.getImgPath() + "|" +
                            found.getContact() + "|" +
                            found.isResolved() + "|" +
                            found.getStorageLocation());
                }
            }
            System.out.println("Saved " + itemCount + " items to " + FILE_PATH);
        } catch (IOException e) {
            System.err.println("Error saving items to file: " + e.getMessage());
        }
    }

    // 2. LOAD: Reads data/items.txt into the plain array and returns the updated itemCount
    public static int loadItems(Item[] items) {
        File file = new File(FILE_PATH);
        if (!file.exists()) {
            System.out.println("No existing items.txt found. Starting with an empty list.");
            return 0;
        }

        int count = 0;
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String line;
            while ((line = reader.readLine()) != null) {
                if (line.trim().isEmpty()) continue; // Skip blank lines
                if (count >= items.length) {
                    System.err.println("Warning: File contains more items than array capacity (" + items.length + ").");
                    break;
                }

                // Split using "\\|" because '|' is a special regex character in Java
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

                if (type.equalsIgnoreCase("LOST")) {
                    items[count] = new LostItem(id, name, description, location, imgPath, contact, isResolved, extraField);
                    count++;
                } else if (type.equalsIgnoreCase("FOUND")) {
                    items[count] = new FoundItem(id, name, description, location, imgPath, contact, isResolved, extraField);
                    count++;
                }
            }
            System.out.println("Loaded " + count + " items from " + FILE_PATH);
        } catch (IOException e) {
            System.err.println("Error loading items from file: " + e.getMessage());
        }
        return count;
    }
}