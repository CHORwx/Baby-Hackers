import java.nio.file.Files;
import java.nio.file.Path;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;

public class AIHelper {

    private static final String API_KEY = loadApiKey();
    private static final String ENDPOINT = "https://generativelanguage.googleapis.com/v1beta/models/gemini-2.5-flash:generateContent?key=" + API_KEY;

    private static String loadApiKey() {
        try {
            return Files.readString(Path.of(".env")).trim();
        } catch (Exception e) {
            return "MISSING_API_KEY";
        }
    }
    public static String findMatches(LostItem lostItem, Item[] allItems, int itemCount) throws AIServiceException {
        // 1. Collect all unresolved FoundItems from the plain array
        StringBuilder foundList = new StringBuilder();
        int foundCount = 0;

        for (int i = 0; i < itemCount; i++) {
            Item current = allItems[i];
            if (current instanceof FoundItem && !current.isResolved()) {
                FoundItem found = (FoundItem) current;
                foundList.append("- ID: ").append(found.getId())
                         .append(" | Name: ").append(found.getName())
                         .append(" | Description: ").append(found.getDescription())
                         .append(" | Found At: ").append(found.getLocation())
                         .append(" | Stored At: ").append(found.getStorageLocation())
                         .append(" | Contact: ").append(found.getContact())
                         .append("\n");
                foundCount++;
            }
        }

        if (foundCount == 0) {
            return "No unresolved found items are currently in the system to compare against.";
        }

        // 2. Build the prompt for Gemini
        String prompt = "You are a helpful campus Lost & Found assistant at Universiti Malaya. " +
                "Compare the following LOST item against the list of FOUND items below. " +
                "Identify the top matching found item(s) if any exist, explain briefly why they match, " +
                "and include the Found Item ID, where it is stored, and the finder's contact. " +
                "If none match, say 'No close matches found yet.' Keep your answer concise (3-4 sentences max).\n\n" +
                "LOST ITEM:\n" +
                "- ID: " + lostItem.getId() + " | Name: " + lostItem.getName() +
                " | Description: " + lostItem.getDescription() + " | Lost At: " + lostItem.getLocation() + "\n\n" +
                "AVAILABLE FOUND ITEMS:\n" + foundList.toString();

        // 3. Escape special characters so the JSON payload stays valid
        String escapedPrompt = escapeJson(prompt);
        String jsonBody = "{\"contents\": [{\"parts\": [{\"text\": \"" + escapedPrompt + "\"}]}]}";

        // 4. Send HTTP POST request to Gemini API
        try {
            HttpClient client = HttpClient.newHttpClient();
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(ENDPOINT))
                    .header("Content-Type", "application/json")
                    .POST(HttpRequest.BodyPublishers.ofString(jsonBody))
                    .build();

            HttpResponse<String> response = client.send(request, HttpResponse.BodyHandlers.ofString());

            if (response.statusCode() != 200) {
                throw new AIServiceException("Gemini API returned HTTP error code: " + response.statusCode());
            }

            return extractTextFromResponse(response.body());

        } catch (AIServiceException e) {
            throw e;
        } catch (Exception e) {
            throw new AIServiceException("Failed to connect to AI Matcher service: " + e.getMessage());
        }
    }

    // Helper: Escapes quotes and newlines so Java Strings don't break JSON syntax
    private static String escapeJson(String text) {
        return text.replace("\\", "\\\\")
                   .replace("\"", "\\\"")
                   .replace("\n", "\\n")
                   .replace("\r", "");
    }

    // Helper: Extracts the AI's reply from Gemini's JSON response without needing external JSON libraries
    private static String extractTextFromResponse(String json) throws AIServiceException {
        String marker = "\"text\": \"";
        int startIndex = json.indexOf(marker);
        if (startIndex == -1) {
            throw new AIServiceException("Unexpected response format from Gemini API.");
        }
        startIndex += marker.length();

        StringBuilder result = new StringBuilder();
        boolean escaping = false;
        for (int i = startIndex; i < json.length(); i++) {
            char c = json.charAt(i);
            if (escaping) {
                if (c == 'n') result.append('\n');
                else if (c == '"') result.append('"');
                else if (c == '\\') result.append('\\');
                else result.append(c);
                escaping = false;
            } else {
                if (c == '\\') {
                    escaping = true;
                } else if (c == '"') {
                    break;
                } else {
                    result.append(c);
                }
            }
        }
        return result.toString().trim();
    }
}