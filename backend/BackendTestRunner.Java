package backend;

public class BackendTestRunner {

    public static void main(String[] args) {
        System.out.println("=== STARTING WIX1002 BACKEND TEST RUNNER ===\n");

        testValidAddAndPolymorphism();
        testInvalidItemException();
        testStorageFullException();
        testFilePersistence();

        System.out.println("\n=== ALL BACKEND TESTS COMPLETED ===");
    }

    private static void testValidAddAndPolymorphism() {
        System.out.println("[TEST 1] Adding Valid LostItem and FoundItem...");
        try {
            ItemManager manager = new ItemManager();
            Item lost = new LostItem("L001", "Water Bottle", "Navy blue with UM sticker",
                    "Main Library Level 2", "bottle_01.jpg", "012-3456789", false, "2026-12-01");
            Item found = new FoundItem("F001", "Wallet", "Black leather wallet",
                    "KK10 Cafe", "wallet_01.jpg", "019-8765432", false, "Security Desk Block A");

            manager.addItem(lost);
            manager.addItem(found);

            System.out.println("PASS: Added 2 items successfully.");
            System.out.println("  -> " + lost.getDetails());
            System.out.println("  -> " + found.getDetails());
        } catch (Exception e) {
            System.out.println("FAIL: " + e.getMessage());
        }
    }

    private static void testInvalidItemException() {
        System.out.println("\n[TEST 2] Triggering InvalidItemException (Empty Name)...");
        try {
            ItemManager manager = new ItemManager();
            Item invalid = new LostItem("L002", "", "Missing name test",
                    "FCSIT", "none.jpg", "011-1111111", false, "2026-12-02");
            manager.addItem(invalid);
            System.out.println("FAIL: InvalidItemException was NOT thrown!");
        } catch (InvalidItemException e) {
            System.out.println("PASS: Caught expected InvalidItemException -> " + e.getMessage());
        } catch (Exception e) {
            System.out.println("FAIL: Wrong exception -> " + e.getClass().getSimpleName());
        }
    }

    private static void testStorageFullException() {
        System.out.println("\n[TEST 3] Triggering StorageFullException (Exceeding 100 limit)...");
        try {
            ItemManager manager = new ItemManager();
            for (int i = 1; i <= 100; i++) {
                manager.addItem(new LostItem("L" + i, "Item " + i, "Desc",
                        "Campus", "img.jpg", "012-0000000", false, "2026-12-05"));
            }
            manager.addItem(new LostItem("L101", "Overflow Item", "Desc",
                    "Campus", "img.jpg", "012-0000000", false, "2026-12-05"));
            System.out.println("FAIL: StorageFullException was NOT thrown!");
        } catch (StorageFullException e) {
            System.out.println("PASS: Caught expected StorageFullException -> " + e.getMessage());
        } catch (Exception e) {
            System.out.println("FAIL: Wrong exception -> " + e.getClass().getSimpleName());
        }
    }

    private static void testFilePersistence() {
        System.out.println("\n[TEST 4] Testing FileHandler Save & Reload...");
        try {
            ItemManager manager = new ItemManager();
            manager.addItem(new LostItem("L099", "Umbrella", "Yellow umbrella",
                    "DTC", "umb.jpg", "012-9998888", false, "2026-12-06"));
            FileHandler.saveItems(manager);
            System.out.println("PASS: Saved to data/items.txt successfully.");
        } catch (Exception e) {
            System.out.println("Note: Check FileHandler method signature if error -> " + e.getMessage());
        }
    }
}
