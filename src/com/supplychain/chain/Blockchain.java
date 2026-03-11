package com.supplychain.chain;

import com.supplychain.model.Block;
import com.supplychain.model.ProductStatus;
import com.supplychain.model.Transaction;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;

/**
 * =============================================================================
 * Blockchain.java — The Chain Manager
 * =============================================================================
 *
 * PURPOSE:
 *   This class owns and manages the ordered sequence of Blocks. It is the
 *   central authority for:
 *     - Creating the Genesis Block (chain initialisation).
 *     - Accepting new transactions and appending mined blocks.
 *     - Validating the entire chain's cryptographic integrity.
 *     - Querying the chain for product history.
 *
 * DATA STRUCTURE CHOICE — ArrayList<Block>:
 *   We store blocks in an ArrayList because:
 *     - New blocks are ALWAYS appended at the END → O(1) amortised add.
 *     - Hash validation requires comparing block[i] with block[i-1] → O(1)
 *       random access by index.
 *     - We NEVER insert or remove blocks from the middle (blockchain is
 *       append-only by design).
 *   A LinkedList would give O(n) indexed access and offer no benefit here.
 *
 * OOP PRINCIPLE — Single Responsibility Principle (SRP):
 *   This class manages the CHAIN STRUCTURE only. It does not handle user
 *   input, display formatting, or product domain logic — those belong in
 *   SupplyChainCLI. A class with only one reason to change is easier to
 *   test and maintain.
 *
 * OOP PRINCIPLE — Encapsulation:
 *   The `chain` ArrayList is private. External code cannot add, remove, or
 *   replace blocks directly. All mutations go through `addBlock()`, which
 *   enforces mining before appending. The `getChain()` method returns an
 *   UNMODIFIABLE view, so callers can read the list but not alter it.
 *
 * PROOF OF WORK DIFFICULTY:
 *   `difficulty = 2` means each block's hash must start with "00".
 *   This is fast enough for a demo but illustrates the concept. In Bitcoin,
 *   difficulty is set so that mining takes ~10 minutes globally.
 * =============================================================================
 */
public class Blockchain {

    // --- Constants ---

    /**
     * The "previous hash" used for the Genesis Block.
     * Since there is no block before it, we use a conventional all-zeros string.
     * This is the same convention used in real blockchain implementations.
     */
    private static final String GENESIS_PREV_HASH = "0".repeat(64);


    // --- Fields ---

    /**
     * The ordered list of blocks. Index 0 is always the Genesis Block.
     * This is the core data structure of the entire application.
     */
    private final ArrayList<Block> chain;

    /**
     * The number of leading '0' characters required in a valid block hash.
     * Higher difficulty = exponentially more nonce attempts needed.
     *
     * In this simulator, difficulty 2 is used to balance demonstration speed
     * with educational value.
     */
    private final int difficulty;


    // --- Constructor ---

    /**
     * Creates a new, empty blockchain with the specified mining difficulty.
     * The Genesis Block is created and mined immediately during construction,
     * so the chain is never in an "empty" state.
     *
     * @param difficulty The number of leading zeros required in a valid hash.
     *                   Recommended: 2–3 for demo purposes.
     */
    public Blockchain(int difficulty) {
        this.difficulty = difficulty;
        this.chain = new ArrayList<>();
        System.out.println("[Blockchain] Initialising with difficulty = " + difficulty + " (target: '"
                + "0".repeat(difficulty) + "...')");
        createGenesisBlock();
    }


    // --- Private Initialisation ---

    /**
     * Creates and mines the Genesis Block.
     *
     * The Genesis Block is a special, hardcoded first block. It has no real
     * transaction data — its purpose is purely structural: to give Block #1
     * a valid `previousHash` to link back to. Without it, the first real
     * block would have nothing to reference.
     */
    private void createGenesisBlock() {
        System.out.println("[Blockchain] Creating Genesis Block...");
        Transaction genesisTransaction = new Transaction(
            "GENESIS",
            "Genesis Block",
            "Network Origin",
            "System",
            ProductStatus.MANUFACTURED,
            "The immutable first block. It anchors the entire chain."
        );
        Block genesisBlock = new Block(0, genesisTransaction, GENESIS_PREV_HASH);
        mineBlock(genesisBlock);
        chain.add(genesisBlock);
        System.out.println("[Blockchain] Genesis Block created. Hash: " + genesisBlock.getHash());
        System.out.println();
    }


    // --- Core Public Operations ---

    /**
     * Records a new supply chain event by creating a new block, mining it,
     * and appending it to the chain.
     *
     * The sequence is:
     *   1. Get the latest block's hash (to serve as `previousHash`).
     *   2. Construct a new Block with index = chain.size().
     *   3. Mine the block (Proof of Work).
     *   4. Append the mined block to the chain.
     *
     * @param transaction The supply chain event to permanently record.
     * @return The newly created and mined block (for confirmation display).
     */
    public Block addBlock(Transaction transaction) {
        String previousHash = getLatestBlock().getHash();
        int    newIndex     = chain.size();

        System.out.println("[Blockchain] Creating Block #" + newIndex + " for product '"
                + transaction.getProductId() + "'...");

        Block newBlock = new Block(newIndex, transaction, previousHash);
        mineBlock(newBlock);
        chain.add(newBlock);

        System.out.println("[Blockchain] Block #" + newIndex + " added. Hash: " + newBlock.getHash());
        System.out.println();

        return newBlock;
    }

    /**
     * Returns the most recently added block.
     * This is used to retrieve the `hash` that the NEXT block will store
     * as its `previousHash`.
     *
     * @return The last Block in the chain. Always valid because the Genesis
     *         Block is created in the constructor.
     */
    public Block getLatestBlock() {
        return chain.get(chain.size() - 1);
    }


    // --- Proof of Work (Mining) ---

    /**
     * Proof-of-Work mining algorithm.
     *
     * Repeatedly increments the block's nonce and recomputes its hash until
     * the hash starts with the required number of '0' characters (the "target").
     *
     * WHY IS THIS USEFUL?
     *   This makes creating a valid block intentionally expensive (CPU time).
     *   An attacker who wants to tamper with Block #N must re-mine it AND
     *   every subsequent block — an enormous computational cost in a real network.
     *
     * COMPLEXITY:
     *   Expected attempts ≈ 16^difficulty  (each leading zero adds factor-16)
     *     difficulty=1 → ~16 attempts
     *     difficulty=2 → ~256 attempts
     *     difficulty=3 → ~4,096 attempts
     *
     * @param block The block to mine (its nonce and hash will be mutated).
     */
    private void mineBlock(Block block) {
        String target = "0".repeat(difficulty);
        int    attempts = 0;
        System.out.print("[Mining]  Searching for hash starting with \"" + target + "\" ");

        // Keep trying new nonces until the hash condition is satisfied.
        while (!block.getHash().startsWith(target)) {
            block.incrementNonce();
            block.rehash();
            attempts++;
            if (attempts % 500 == 0) System.out.print(".");  // progress indicator
        }

        System.out.println(" Found! (nonce=" + block.getNonce()
                + ", attempts=" + attempts + ")");
    }


    // --- Chain Validation ---

    /**
     * Validates the integrity of the ENTIRE blockchain.
     *
     * For every block from index 1 onward, TWO checks are performed:
     *
     *   CHECK 1 — HASH INTEGRITY:
     *     Recalculate the block's hash from scratch and compare it to
     *     the stored hash. If they differ, the block's data was modified
     *     after it was added to the chain.
     *
     *   CHECK 2 — CHAIN LINKAGE:
     *     Confirm that this block's `previousHash` field exactly matches
     *     the actual hash of the preceding block. If they differ, either
     *     a block was deleted, reordered, or the `previousHash` was forged.
     *
     * The Genesis Block (index 0) is NOT validated against a predecessor
     * because it has no predecessor.
     *
     * @return true  — The chain is intact and untampered.
     *         false — At least one block has been altered or the chain is broken.
     */
    public boolean isChainValid() {
        System.out.println("[Validation] Starting integrity check on " + chain.size() + " blocks...");

        for (int i = 1; i < chain.size(); i++) {
            Block current  = chain.get(i);
            Block previous = chain.get(i - 1);

            // --- Check 1: Hash Integrity ---
            String recalculated = current.calculateHash();
            if (!current.getHash().equals(recalculated)) {
                System.out.println("[Validation] FAIL at Block #" + i
                    + ": Stored hash does not match recalculated hash.");
                System.out.println("   Stored     : " + current.getHash());
                System.out.println("   Calculated : " + recalculated);
                return false;
            }

            // --- Check 2: Chain Linkage ---
            if (!current.getPreviousHash().equals(previous.getHash())) {
                System.out.println("[Validation] FAIL at Block #" + i
                    + ": Chain link is broken (previousHash mismatch).");
                System.out.println("   Block #" + i + " previousHash : " + current.getPreviousHash());
                System.out.println("   Block #" + (i-1) + " actual hash  : " + previous.getHash());
                return false;
            }
        }

        System.out.println("[Validation] All " + chain.size() + " blocks checked successfully.");
        return true;
    }


    // --- Query Methods ---

    /**
     * Retrieves all blocks in the chain that contain a transaction for the
     * specified product ID. This traces the product's complete journey.
     *
     * Uses the Java Streams API to filter the list declaratively.
     * streams.filter().collect() is more readable than a manual for-loop
     * with an if-statement for this type of query.
     *
     * @param productId The product ID to trace (case-insensitive).
     * @return A list of Block objects in chain order for that product.
     *         Returns an empty list if the product ID is not found.
     */
    public List<Block> getBlocksByProductId(String productId) {
        return chain.stream()
            .filter(b -> b.getTransaction().getProductId().equalsIgnoreCase(productId))
            .collect(Collectors.toList());
    }

    /**
     * Returns a read-only view of the entire blockchain.
     * Using Collections.unmodifiableList() prevents callers from
     * accidentally (or maliciously) modifying the chain outside this class.
     *
     * @return An unmodifiable List of all blocks in order.
     */
    public List<Block> getChain() {
        return Collections.unmodifiableList(chain);
    }

    /**
     * Returns the total number of blocks currently in the chain,
     * including the Genesis Block.
     *
     * @return The chain length.
     */
    public int getSize() {
        return chain.size();
    }

    /**
     * Checks whether a product ID has at least one transaction recorded
     * in the blockchain. Used by the CLI before allowing updates.
     *
     * @param productId The product ID to check.
     * @return true if the product exists in the chain, false otherwise.
     */
    public boolean productExists(String productId) {
        return chain.stream()
            .anyMatch(b -> b.getTransaction().getProductId().equalsIgnoreCase(productId));
    }
}
