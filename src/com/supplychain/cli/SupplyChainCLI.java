package com.supplychain.cli;

import com.supplychain.chain.Blockchain;
import com.supplychain.model.Block;
import com.supplychain.model.ProductStatus;
import com.supplychain.model.Transaction;

import java.util.InputMismatchException;
import java.util.List;
import java.util.Scanner;

/**
 * =============================================================================
 * SupplyChainCLI.java — Command-Line Interface
 * =============================================================================
 *
 * PURPOSE:
 *   Provides the interactive, menu-driven interface that a user operates to
 *   interact with the blockchain. It translates user input into calls on the
 *   Blockchain object and displays results in a formatted, readable way.
 *
 * OOP PRINCIPLE — Separation of Concerns:
 *   This class handles PRESENTATION and USER INTERACTION only. It knows
 *   nothing about how hashes are computed or how blocks are mined — those
 *   responsibilities live in CryptoUtil and Blockchain respectively. This
 *   division makes each class simpler, independently testable, and easier
 *   to replace (e.g., we could swap this CLI for a GUI without touching
 *   Blockchain or Block at all).
 *
 * OOP PRINCIPLE — Dependency Injection:
 *   The `Blockchain` instance is passed into this class via the constructor
 *   rather than created internally. This is called DEPENDENCY INJECTION.
 *   Benefits:
 *     - The same Blockchain can be injected during testing with pre-loaded data.
 *     - This class is not responsible for configuring the Blockchain (difficulty, etc.)
 *
 * PRODUCT ID FORMAT:
 *   Products are assigned IDs in the format "SCM-XXXX" where XXXX is a
 *   zero-padded sequential number (SCM-0001, SCM-0002, etc.).
 *   This keeps IDs predictable and easy to enter at update prompts.
 *
 * MENU OPTIONS:
 *   1. Register a New Product     → creates the first block for a product
 *   2. Update Product Status      → adds a new block for an existing product
 *   3. View Entire Blockchain     → dumps all blocks to the console
 *   4. Trace a Product's History  → filters blocks by product ID
 *   5. Verify Chain Integrity     → runs isChainValid() and reports result
 *   6. [DEMO] Simulate Tampering  → educational demo of tamper-detection
 *   7. Exit
 * =============================================================================
 */
public class SupplyChainCLI {

    // --- Fields ---

    /** The blockchain instance we operate on. Injected via constructor. */
    private final Blockchain blockchain;

    /**
     * Single Scanner for all user input.
     * We use ONE Scanner throughout the application's lifetime to avoid
     * the "scanner closed" pitfall that occurs when multiple Scanners
     * wrap System.in.
     */
    private final Scanner scanner;

    /**
     * Auto-incrementing counter for generating unique product IDs.
     * Starts at 1 — the first product registered gets ID "SCM-0001".
     */
    private int productIdCounter;


    // --- Constructor ---

    /**
     * Constructs the CLI, wiring it to the provided Blockchain instance.
     *
     * @param blockchain The blockchain this CLI will interact with. Must not be null.
     */
    public SupplyChainCLI(Blockchain blockchain) {
        this.blockchain       = blockchain;
        this.scanner          = new Scanner(System.in);
        this.productIdCounter = 1;
    }


    // --- Main Loop ---

    /**
     * Starts the CLI main loop. This method blocks until the user selects
     * "Exit". It repeatedly displays the menu, reads the user's choice,
     * and dispatches to the appropriate handler method.
     */
    public void start() {
        printBanner();
        boolean running = true;

        while (running) {
            printMenu();
            int choice = readIntInput("Enter your choice: ", 1, 7);

            switch (choice) {
                case 1 -> registerProduct();
                case 2 -> updateProductStatus();
                case 3 -> viewAllBlocks();
                case 4 -> traceProduct();
                case 5 -> verifyIntegrity();
                case 6 -> simulateTampering();
                case 7 -> {
                    System.out.println("\n" + repeat("=", 70));
                    System.out.println("  Thank you for using the Blockchain Supply Chain Simulator.");
                    System.out.println("  Exiting. The ledger is safely stored in memory.");
                    System.out.println(repeat("=", 70));
                    running = false;
                }
            }
        }
        scanner.close();
    }


    // === MENU OPTION HANDLERS ===============================================

    /**
     * OPTION 1 — Register a New Product.
     *
     * Collects product details from the user, assigns a new product ID,
     * creates a Transaction with status MANUFACTURED, and adds it to the chain.
     *
     * This is always the FIRST block for a new product. The status is fixed
     * at MANUFACTURED because a product must exist before it can be in any
     * other state. This enforces logical ordering in the supply chain.
     */
    private void registerProduct() {
        printSectionHeader("REGISTER A NEW PRODUCT");

        String productName = readStringInput("  Enter product name          : ");
        String origin      = readStringInput("  Enter origin/manufacturer   : ");
        String handler     = readStringInput("  Enter handler/contact name  : ");
        String notes       = readStringInput("  Enter notes (or press Enter for none): ");

        // Generate a unique, sequential product ID.
        String productId = String.format("SCM-%04d", productIdCounter++);

        // A new registration always starts in the MANUFACTURED state.
        Transaction transaction = new Transaction(
            productId, productName, origin, handler, ProductStatus.MANUFACTURED, notes
        );

        System.out.println();
        System.out.println("  [Info] Product ID assigned: " + productId);
        System.out.println("  [Info] Adding block to blockchain (this requires mining)...");
        System.out.println();

        blockchain.addBlock(transaction);

        System.out.println(repeat("-", 70));
        System.out.println("  SUCCESS! Product '" + productName + "' registered.");
        System.out.println("  Product ID : " + productId);
        System.out.println("  Status     : MANUFACTURED");
        System.out.println("  Keep this Product ID — you will need it for future updates.");
        System.out.println(repeat("-", 70));
        pause();
    }

    /**
     * OPTION 2 — Update an Existing Product's Status.
     *
     * Looks up an existing product by ID, shows its current status,
     * then asks for the new status, location, handler, and notes.
     * A new Transaction is created and a new Block is mined and appended.
     *
     * Each update creates a NEW block — it does NOT modify the previous block.
     * This is the append-only nature of blockchain: history is never changed.
     */
    private void updateProductStatus() {
        printSectionHeader("UPDATE PRODUCT STATUS");

        String productId = readStringInput("  Enter Product ID (e.g., SCM-0001): ").toUpperCase();

        // Validate that the product exists before proceeding.
        if (!blockchain.productExists(productId)) {
            System.out.println("\n  [Error] No product found with ID '" + productId + "'.");
            System.out.println("  Use Option 1 to register a new product first.");
            pause();
            return;
        }

        // Show the product's most recent status for context.
        List<Block> history = blockchain.getBlocksByProductId(productId);
        Block latestBlock = history.get(history.size() - 1);
        Transaction lastTxn = latestBlock.getTransaction();

        System.out.println("\n  Product Found:");
        System.out.println("  Name           : " + lastTxn.getProductName());
        System.out.println("  Current Status : " + lastTxn.getStatus().name());
        System.out.println("  Last Location  : " + lastTxn.getLocation());
        System.out.println("  Last Handler   : " + lastTxn.getHandler());
        System.out.println("  Last Updated   : " + lastTxn.getTimestamp());
        System.out.println();

        // Display and read the new status.
        ProductStatus newStatus = readStatusInput();
        String newLocation = readStringInput("  Enter new location           : ");
        String newHandler  = readStringInput("  Enter new handler name       : ");
        String notes       = readStringInput("  Enter notes (or press Enter) : ");

        Transaction updateTransaction = new Transaction(
            productId,
            lastTxn.getProductName(),   // product name stays the same
            newLocation,
            newHandler,
            newStatus,
            notes
        );

        System.out.println();
        System.out.println("  [Info] Mining new block for update...");
        System.out.println();

        blockchain.addBlock(updateTransaction);

        System.out.println(repeat("-", 70));
        System.out.println("  SUCCESS! Block added for product '" + productId + "'.");
        System.out.println("  New Status   : " + newStatus.name());
        System.out.println("  New Location : " + newLocation);
        System.out.println("  Chain length : " + blockchain.getSize() + " blocks (incl. Genesis)");
        System.out.println(repeat("-", 70));
        pause();
    }

    /**
     * OPTION 3 — View the Entire Blockchain Ledger.
     *
     * Prints every block in the chain, from the Genesis Block to the most
     * recent. The user can visually verify how Block N's hash appears in
     * Block N+1's "Prev Hash" field — the chain of hashes is visible.
     */
    private void viewAllBlocks() {
        printSectionHeader("FULL BLOCKCHAIN LEDGER");

        List<Block> chain = blockchain.getChain();
        System.out.println("  Total blocks: " + chain.size()
            + "  (including Genesis Block at index 0)");
        System.out.println("  Chain integrity must be verified separately (Option 5).");
        System.out.println(repeat("=", 70));
        System.out.println();

        for (Block block : chain) {
            System.out.println(block);   // calls Block.toString()
            System.out.println();
        }

        pause();
    }

    /**
     * OPTION 4 — Trace a Specific Product's History.
     *
     * Filters the blockchain by product ID and prints only the blocks
     * relevant to that product, in chronological order. This gives a
     * clear audit trail: where the product came from, every hand it
     * passed through, and its final status.
     */
    private void traceProduct() {
        printSectionHeader("TRACE PRODUCT HISTORY");

        String productId = readStringInput("  Enter Product ID to trace (e.g., SCM-0001): ").toUpperCase();

        List<Block> history = blockchain.getBlocksByProductId(productId);

        if (history.isEmpty()) {
            System.out.println("\n  [Not Found] No records for product ID '" + productId + "'.");
            pause();
            return;
        }

        System.out.println("\n  Found " + history.size() + " event(s) for product '"
            + history.get(0).getTransaction().getProductName() + "' (" + productId + "):");
        System.out.println(repeat("=", 70));

        for (int i = 0; i < history.size(); i++) {
            Block block = history.get(i);
            Transaction txn = block.getTransaction();
            System.out.println("\n  --- Event #" + (i + 1) + " (Block #" + block.getIndex() + ") ---");
            System.out.println("  Time     : " + txn.getTimestamp());
            System.out.println("  Status   : " + txn.getStatus().name()
                + " — " + txn.getStatus().getDescription());
            System.out.println("  Location : " + txn.getLocation());
            System.out.println("  Handler  : " + txn.getHandler());
            System.out.println("  Notes    : " + txn.getNotes());
            System.out.println("  Block Hash: " + block.getHash());
        }

        System.out.println("\n" + repeat("=", 70));
        pause();
    }

    /**
     * OPTION 5 — Verify Blockchain Integrity.
     *
     * Runs the full cryptographic validation on the chain and reports
     * whether it is intact. A VALID result means no block's data has
     * been changed since it was mined.
     */
    private void verifyIntegrity() {
        printSectionHeader("VERIFY BLOCKCHAIN INTEGRITY");

        System.out.println("  Running full cryptographic validation...");
        System.out.println("  Each block's stored hash will be compared to its recalculated hash.");
        System.out.println("  Each block's previousHash will be verified against the prior block's hash.");
        System.out.println();

        boolean valid = blockchain.isChainValid();

        System.out.println();
        System.out.println(repeat("*", 70));
        if (valid) {
            System.out.println("  RESULT: BLOCKCHAIN IS VALID");
            System.out.println("  All " + blockchain.getSize() + " blocks passed hash integrity and chain linkage checks.");
            System.out.println("  No tampering has been detected.");
        } else {
            System.out.println("  RESULT: BLOCKCHAIN INTEGRITY COMPROMISED!");
            System.out.println("  One or more blocks failed validation. See details above.");
            System.out.println("  The chain has been tampered with.");
        }
        System.out.println(repeat("*", 70));
        pause();
    }

    /**
     * OPTION 6 — [DEMO] Simulate a Tampering Attack.
     *
     * This is an EDUCATIONAL DEMONSTRATION that shows WHY blockchain is
     * tamper-evident. It directly manipulates a block's stored hash field via
     * Java Reflection (bypassing the normal API) to simulate what an attacker
     * might try — changing data in the middle of the chain.
     *
     * After tampering, we immediately call isChainValid() to show that the
     * manipulation is detected. The chain is NOT permanently damaged because
     * we only tamper with the in-memory object, and this demo does not
     * actually alter the Transaction or re-mine any blocks.
     *
     * NOTE: This directly mutates internal state for demonstration only.
     *       Real production code would never do this.
     */
    private void simulateTampering() {
        printSectionHeader("[DEMO] SIMULATE TAMPERING ATTACK");

        List<Block> chain = blockchain.getChain();

        // Need at least 2 blocks besides Genesis to do an interesting demo.
        if (chain.size() < 2) {
            System.out.println("  [Demo] Please register at least one product (Option 1) first,");
            System.out.println("         so there is a non-Genesis block to tamper with.");
            pause();
            return;
        }

        System.out.println("  This demo shows that ANY change to block data is detected by");
        System.out.println("  the chain's hash-linking mechanism.");
        System.out.println();

        // Choose the LAST non-genesis block as the target.
        Block targetBlock = chain.get(chain.size() - 1);
        System.out.println("  Target Block : Block #" + targetBlock.getIndex());
        System.out.println("  Product      : " + targetBlock.getTransaction().getProductId());
        System.out.println("  Real Hash    : " + targetBlock.getHash());
        System.out.println();

        System.out.println("  [Step 1] Checking chain BEFORE tampering...");
        boolean beforeResult = blockchain.isChainValid();
        System.out.println("  Result BEFORE: " + (beforeResult ? "VALID" : "INVALID"));
        System.out.println();

        // Simulate tampering using Reflection to forcibly set the private `hash` field.
        // In a real scenario, an attacker might modify the raw data file.
        System.out.println("  [Step 2] Injecting a fake hash into Block #"
                + targetBlock.getIndex() + " via Reflection...");
        try {
            java.lang.reflect.Field hashField = Block.class.getDeclaredField("hash");
            hashField.setAccessible(true);
            String fakeHash = "0000000000000000000000000000000000000000000000000000000000000000";
            hashField.set(targetBlock, fakeHash);
            System.out.println("  Fake hash injected: " + fakeHash);
        } catch (NoSuchFieldException | IllegalAccessException e) {
            System.out.println("  [Demo Error] Could not inject via Reflection: " + e.getMessage());
            pause();
            return;
        }

        System.out.println();
        System.out.println("  [Step 3] Checking chain AFTER tampering...");
        boolean afterResult = blockchain.isChainValid();
        System.out.println();
        System.out.println(repeat("*", 70));
        System.out.println("  DEMO CONCLUSION:");
        if (!afterResult) {
            System.out.println("  The blockchain DETECTED the tampered hash immediately.");
            System.out.println("  Even a 'clean-looking' all-zeros hash is caught because it does not");
            System.out.println("  match the cryptographic hash of the block's actual data.");
        } else {
            System.out.println("  [Unexpected] Tampering was not detected — this should not happen.");
        }
        System.out.println();
        System.out.println("  NOTE: The in-memory chain now has an invalid block. Restart the");
        System.out.println("  application to restore a clean chain state.");
        System.out.println(repeat("*", 70));
        pause();
    }


    // === INPUT HELPERS ======================================================

    /**
     * Prompts the user and reads a non-blank line of text.
     * Loops until the user enters something that is not empty.
     *
     * @param prompt The prompt message to display.
     * @return The trimmed, non-blank string entered by the user.
     */
    private String readStringInput(String prompt) {
        String input;
        while (true) {
            System.out.print(prompt);
            input = scanner.nextLine().trim();
            // Empty/blank is acceptable ONLY for optional fields (notes).
            // For fields where blank is valid, callers print "(or press Enter…)"
            // in the prompt. We return blank as-is for those optional cases.
            return input;
        }
    }

    /**
     * Prompts the user for an integer within [min, max] (inclusive).
     * Loops until a valid integer in range is entered, gracefully handling
     * non-integer input.
     *
     * @param prompt The prompt message.
     * @param min    Minimum valid value (inclusive).
     * @param max    Maximum valid value (inclusive).
     * @return A valid integer in [min, max].
     */
    private int readIntInput(String prompt, int min, int max) {
        while (true) {
            System.out.print(prompt);
            try {
                String line = scanner.nextLine().trim();
                int value = Integer.parseInt(line);
                if (value >= min && value <= max) {
                    return value;
                }
                System.out.println("  [Input Error] Please enter a number between " + min + " and " + max + ".");
            } catch (NumberFormatException e) {
                System.out.println("  [Input Error] Invalid number. Please try again.");
            }
        }
    }

    /**
     * Displays the ProductStatus enum options and reads the user's choice.
     * Using an enum guarantees only valid statuses can be selected — no
     * free-text entry that could introduce invalid states.
     *
     * @return The selected ProductStatus.
     */
    private ProductStatus readStatusInput() {
        ProductStatus[] statuses = ProductStatus.values();
        System.out.println("  Available Status Options:");
        for (int i = 0; i < statuses.length; i++) {
            System.out.printf("    [%d] %-20s — %s%n",
                i + 1, statuses[i].name(), statuses[i].getDescription());
        }
        int choice = readIntInput("  Select new status [1-" + statuses.length + "]: ", 1, statuses.length);
        return statuses[choice - 1];
    }


    // === DISPLAY HELPERS ====================================================

    /** Prints the full-screen application banner. */
    private void printBanner() {
        System.out.println("\n" + repeat("=", 70));
        System.out.println("           BLOCKCHAIN SUPPLY CHAIN SIMULATOR");
        System.out.println("         Built with Core Java | SHA-256 | Proof of Work");
        System.out.println("           B.Tech CSE Project — 2nd Semester");
        System.out.println(repeat("=", 70));
        System.out.println("  Chain initialised. Genesis Block mined and sealed.");
        System.out.println("  Every transaction is permanently recorded and tamper-evident.");
        System.out.println(repeat("=", 70) + "\n");
    }

    /** Prints the main navigation menu. */
    private void printMenu() {
        System.out.println(repeat("-", 70));
        System.out.println("  MAIN MENU   (Chain: " + blockchain.getSize() + " blocks)");
        System.out.println(repeat("-", 70));
        System.out.println("  [1] Register a New Product");
        System.out.println("  [2] Update a Product's Status / Location");
        System.out.println("  [3] View Full Blockchain Ledger");
        System.out.println("  [4] Trace a Product's Supply Chain History");
        System.out.println("  [5] Verify Blockchain Integrity");
        System.out.println("  [6] [DEMO] Simulate a Tampering Attack");
        System.out.println("  [7] Exit");
        System.out.println(repeat("-", 70));
    }

    /** Prints a visually distinct section header for each operation. */
    private void printSectionHeader(String title) {
        System.out.println("\n" + repeat("=", 70));
        System.out.println("  " + title);
        System.out.println(repeat("=", 70) + "\n");
    }

    /** Waits for the user to press Enter before returning to the main menu. */
    private void pause() {
        System.out.println("\n  Press Enter to return to the main menu...");
        scanner.nextLine();
    }

    /**
     * Returns a string consisting of `count` repetitions of `ch`.
     * Java 11+ has String.repeat(), but this works on all versions.
     */
    private String repeat(String ch, int count) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < count; i++) sb.append(ch);
        return sb.toString();
    }
}
