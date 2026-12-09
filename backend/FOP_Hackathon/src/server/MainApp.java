package server;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import exception.AIServiceException;
import exception.InvalidItemException;
import exception.StorageFullException;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Base64;
import manager.ItemManager;
import model.FoundItem;
import model.Item;
import model.LostItem;
import persistence.FileHandler;
import service.AIHelper;

public class MainApp {

    private static final int PORT = 8080;
    private static ItemManager itemManager;
    private static File repoRoot;

    public static void main(String[] args) {
        repoRoot = findRepoRoot();
        itemManager = new ItemManager();

        // Load saved items from data/items.txt on startup
        int loadedCount = FileHandler.loadItems(itemManager.getRawItems());
        itemManager.setItemCount(loadedCount);
        System.out.println("Boot complete: " + itemManager.getItemCount() + " item(s) loaded.");

        try {
            HttpServer server = HttpServer.create(new InetSocketAddress(PORT), 0);

            // 1. Health check endpoint
            server.createContext("/status", exchange -> {
                sendResponse(exchange, 200, "text/plain; charset=UTF-8",
                        "Server is running! Items currently in memory: " + itemManager.getItemCount());
            });

            // 2. GET /items -> Returns all items in ItemManager as JSON
            server.createContext("/items", exchange -> {
                if (handlePreflight(exchange)) return;
                if (!"GET".equalsIgnoreCase(exchange.getRequestMethod())) {
                    sendJsonError(exchange, 405, "Method not allowed. Use GET.");
                    return;
                }
                sendResponse(exchange, 200, "application/json; charset=UTF-8", itemManager.getAllItemsJson());
            });

            // 3. POST /add -> Validates input, saves uploaded photo, adds item, persists to items.txt
            server.createContext("/add", exchange -> {
                if (handlePreflight(exchange)) return;
                if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                    sendJsonError(exchange, 405, "Method not allowed. Use POST.");
                    return;
                }

                try {
                    String body = readRequestBody(exchange);
                    String type = extractJsonString(body, "type");
                    String name = extractJsonString(body, "name");
                    String description = extractJsonString(body, "description");
                    String location = extractJsonString(body, "location");
                    String contact = extractJsonString(body, "contact");
                    String extraField = extractJsonString(body, "extraField"); // lostDate or storageLocation
                    String imageName = extractJsonString(body, "imageName");
                    String imageBase64 = extractJsonString(body, "imageBase64");

                    // Validate required inputs & prevent '|' delimiter corruption
                    validateField(type, "Item Type (LOST or FOUND)");
                    validateField(name, "Item Name");
                    validateField(description, "Description");
                    validateField(location, "Location");
                    validateField(contact, "Contact Number");
                    validateField(extraField, type.equalsIgnoreCase("FOUND") ? "Storage Location" : "Lost Date");

                    String newId = itemManager.generateNextId(type);
                    String savedImgFilename = saveImageIfPresent(newId, imageName, imageBase64);

                    Item newItem;
                    if ("LOST".equalsIgnoreCase(type)) {
                        newItem = new LostItem(newId, name, description, location, savedImgFilename, contact, false, extraField);
                    } else if ("FOUND".equalsIgnoreCase(type)) {
                        newItem = new FoundItem(newId, name, description, location, savedImgFilename, contact, false, extraField);
                    } else {
                        throw new InvalidItemException("Invalid item type: must be LOST or FOUND.");
                    }

                    itemManager.addItem(newItem);
                    FileHandler.saveItems(itemManager.getRawItems(), itemManager.getItemCount());

                    sendResponse(exchange, 200, "application/json; charset=UTF-8",
                            "{\"message\":\"Item added successfully!\",\"id\":\"" + newId + "\"}");

                } catch (InvalidItemException | StorageFullException e) {
                    // Custom exceptions caught and sent to frontend banner!
                    sendJsonError(exchange, 400, e.getMessage());
                } catch (Exception e) {
                    sendJsonError(exchange, 500, "Unexpected server error: " + e.getMessage());
                }
            });

            // 4. POST /resolve -> Marks an item as claimed/resolved and saves to items.txt
            server.createContext("/resolve", exchange -> {
                if (handlePreflight(exchange)) return;
                if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                    sendJsonError(exchange, 405, "Method not allowed. Use POST.");
                    return;
                }

                try {
                    String body = readRequestBody(exchange);
                    String id = extractJsonString(body, "id");
                    itemManager.markAsResolved(id);
                    FileHandler.saveItems(itemManager.getRawItems(), itemManager.getItemCount());

                    sendResponse(exchange, 200, "application/json; charset=UTF-8",
                            "{\"message\":\"Item " + escapeJson(id) + " marked as resolved.\"}");
                } catch (InvalidItemException e) {
                    sendJsonError(exchange, 400, e.getMessage());
                }
            });

            // 4b. POST /unresolve -> Reverts a resolved item back to active and saves to items.txt
            server.createContext("/unresolve", exchange -> {
                if (handlePreflight(exchange)) return;
                if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                    sendJsonError(exchange, 405, "Method not allowed. Use POST.");
                    return;
                }

                try {
                    String body = readRequestBody(exchange);
                    String id = extractJsonString(body, "id");
                    itemManager.markAsUnresolved(id);
                    FileHandler.saveItems(itemManager.getRawItems(), itemManager.getItemCount());

                    sendResponse(exchange, 200, "application/json; charset=UTF-8",
                            "{\"message\":\"Item " + escapeJson(id) + " marked as unresolved.\"}");
                } catch (InvalidItemException e) {
                    sendJsonError(exchange, 400, e.getMessage());
                }
            });

            // 5. POST /ai-match -> Runs Gemini Smart Matcher on a LostItem
            server.createContext("/ai-match", exchange -> {
                if (handlePreflight(exchange)) return;
                if (!"POST".equalsIgnoreCase(exchange.getRequestMethod())) {
                    sendJsonError(exchange, 405, "Method not allowed. Use POST.");
                    return;
                }

                try {
                    String body = readRequestBody(exchange);
                    String id = extractJsonString(body, "id");

                    Item target = itemManager.getItemById(id);
                    if (target == null) {
                        throw new InvalidItemException("Item ID '" + id + "' not found.");
                    }
                    if (!(target instanceof LostItem)) {
                        throw new InvalidItemException("AI Matcher compares LOST items against FOUND items. Please select a LOST item.");
                    }

                    String aiReply = AIHelper.findMatches((LostItem) target, itemManager.getRawItems(), itemManager.getItemCount());
                    sendResponse(exchange, 200, "application/json; charset=UTF-8",
                            "{\"matchResult\":\"" + escapeJson(aiReply) + "\"}");

                } catch (InvalidItemException e) {
                    sendJsonError(exchange, 400, e.getMessage());
                } catch (AIServiceException e) {
                    sendJsonError(exchange, 503, e.getMessage());
                }
            });

            // 6. Serve uploaded images directly at http://localhost:8080/images/<filename>
            server.createContext("/images", exchange -> {
                String reqPath = exchange.getRequestURI().getPath(); // e.g., /images/bottle_01.jpg
                String filename = reqPath.substring("/images".length());
                if (filename.startsWith("/")) filename = filename.substring(1);

                File imgFile = new File(new File(repoRoot, "images"), filename);
                if (!imgFile.exists() || imgFile.isDirectory()) {
                    sendResponse(exchange, 404, "text/plain", "Image not found");
                    return;
                }
                serveFile(exchange, imgFile);
            });

            // 7. Serve Member 3's frontend files at http://localhost:8080/
            server.createContext("/", exchange -> {
                String reqPath = exchange.getRequestURI().getPath();
                if (reqPath.equals("/") || reqPath.isEmpty()) {
                    reqPath = "/index.html";
                }
                File webFile = new File(new File(repoRoot, "frontend"), reqPath.substring(1));
                if (!webFile.exists() || webFile.isDirectory()) {
                    sendResponse(exchange, 404, "text/plain", "Page not found: " + reqPath);
                    return;
                }
                serveFile(exchange, webFile);
            });

            server.setExecutor(null);
            server.start();
            System.out.println("====================================================");
            System.out.println("Website & API running at: http://localhost:" + PORT);
            System.out.println("====================================================");

        } catch (IOException e) {
            System.err.println("Failed to start server: " + e.getMessage());
        }
    }

    // --- Helper Methods ---

    private static void validateField(String value, String fieldName) throws InvalidItemException {
        if (value == null || value.trim().isEmpty()) {
            throw new InvalidItemException(fieldName + " cannot be empty.");
        }
        if (value.contains("|")) {
            throw new InvalidItemException(fieldName + " cannot contain the '|' character.");
        }
    }

    private static String saveImageIfPresent(String itemId, String imageName, String imageBase64) throws IOException {
        if (imageBase64 == null || imageBase64.trim().isEmpty()) {
            return "placeholder.jpg";
        }
        // Strip "data:image/jpeg;base64," prefix if browser includes it
        int commaIdx = imageBase64.indexOf(",");
        if (commaIdx != -1) {
            imageBase64 = imageBase64.substring(commaIdx + 1);
        }

        String ext = ".jpg";
        if (imageName != null && imageName.contains(".")) {
            ext = imageName.substring(imageName.lastIndexOf("."));
        }
        String finalFilename = itemId.toLowerCase() + ext;

        File imagesDir = new File(repoRoot, "images");
        if (!imagesDir.exists()) imagesDir.mkdirs();

        byte[] imageBytes = Base64.getDecoder().decode(imageBase64.trim());
        try (FileOutputStream fos = new FileOutputStream(new File(imagesDir, finalFilename))) {
            fos.write(imageBytes);
        }
        return finalFilename;
    }

    private static File findRepoRoot() {
        File current = new File(System.getProperty("user.dir")).getAbsoluteFile();
        while (current != null) {
            if (new File(current, "data").exists() || new File(current, "frontend").exists()) {
                return current;
            }
            current = current.getParentFile();
        }
        return new File(System.getProperty("user.dir"));
    }

    private static boolean handlePreflight(HttpExchange exchange) throws IOException {
        addCorsHeaders(exchange);
        if ("OPTIONS".equalsIgnoreCase(exchange.getRequestMethod())) {
            exchange.sendResponseHeaders(204, -1);
            return true;
        }
        return false;
    }

    private static void addCorsHeaders(HttpExchange exchange) {
        exchange.getResponseHeaders().set("Access-Control-Allow-Origin", "*");
        exchange.getResponseHeaders().set("Access-Control-Allow-Methods", "GET, POST, OPTIONS");
        exchange.getResponseHeaders().set("Access-Control-Allow-Headers", "Content-Type");
    }

    private static String readRequestBody(HttpExchange exchange) throws IOException {
        return new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8);
    }

    private static void sendResponse(HttpExchange exchange, int statusCode, String contentType, String body) throws IOException {
        addCorsHeaders(exchange);
        byte[] bytes = body.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", contentType);
        exchange.sendResponseHeaders(statusCode, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static void sendJsonError(HttpExchange exchange, int statusCode, String errorMessage) throws IOException {
        sendResponse(exchange, statusCode, "application/json; charset=UTF-8",
                "{\"error\":\"" + escapeJson(errorMessage) + "\"}");
    }

    private static void serveFile(HttpExchange exchange, File file) throws IOException {
        String name = file.getName().toLowerCase();
        String mime = "application/octet-stream";
        if (name.endsWith(".html")) mime = "text/html; charset=UTF-8";
        else if (name.endsWith(".css")) mime = "text/css; charset=UTF-8";
        else if (name.endsWith(".js")) mime = "application/javascript; charset=UTF-8";
        else if (name.endsWith(".jpg") || name.endsWith(".jpeg")) mime = "image/jpeg";
        else if (name.endsWith(".png")) mime = "image/png";

        byte[] bytes = Files.readAllBytes(Path.of(file.toURI()));
        exchange.getResponseHeaders().set("Content-Type", mime);
        exchange.sendResponseHeaders(200, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }

    private static String extractJsonString(String json, String key) {
        String marker = "\"" + key + "\"";
        int keyIdx = json.indexOf(marker);
        if (keyIdx == -1) return "";
        int colonIdx = json.indexOf(":", keyIdx + marker.length());
        if (colonIdx == -1) return "";

        int startQuote = json.indexOf("\"", colonIdx + 1);
        if (startQuote == -1) return "";

        StringBuilder sb = new StringBuilder();
        boolean escaping = false;
        for (int i = startQuote + 1; i < json.length(); i++) {
            char c = json.charAt(i);
            if (escaping) {
                if (c == 'n') sb.append('\n');
                else if (c == 'r') sb.append('\r');
                else if (c == '"') sb.append('"');
                else if (c == '\\') sb.append('\\');
                else sb.append(c);
                escaping = false;
            } else {
                if (c == '\\') escaping = true;
                else if (c == '"') break;
                else sb.append(c);
            }
        }
        return sb.toString();
    }

    private static String escapeJson(String text) {
        if (text == null) return "";
        return text.replace("\\", "\\\\")
                   .replace("\"", "\\\"")
                   .replace("\n", "\\n")
                   .replace("\r", "");
    }
}