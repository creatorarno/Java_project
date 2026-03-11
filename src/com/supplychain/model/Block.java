package com.supplychain.model;

import com.supplychain.crypto.CryptoUtil;

/**
 * =============================================================================
 * Block.java — The Fundamental Unit of the Blockchain
 * =============================================================================
 *
 * PURPOSE:
 *   A Block is a single "page" in the permanent ledger. It stores one supply
 *   chain Transaction and is cryptographically linked to the block before it
 *   via the `previousHash` field. This chain of hashes is what makes the
 *   entire structure tamper-evident.
 *
 * STRUCTURE OF A BLOCK:
 *
 *   ┌─────────────────────────────────────────────────┐
 *   │  index        → Position in the chain (0, 1, 2…)│
 *   │  timestamp    → Unix time of creation            │
 *   │  transaction  → The supply chain event data      │
 *   │  previousHash → Hash of the PREVIOUS block  ─────┼──→ links back
 *   │  nonce        → Number found during mining       │
 *   │  hash         → SHA-256(all fields above)   ─────┼──→ used by NEXT block
 *   └─────────────────────────────────────────────────┘
 *
 * WHY PREVIOUSHASH IS THE KEY IDEA:
 *   If an attacker changes the transaction data in Block #3, its hash changes.
 *   But Block #4's `previousHash` field stores the OLD hash of Block #3.
 *   Now Block #4's stored hash no longer matches Block #5's `previousHash`...
 *   The inconsistency cascades to every block after the tampered one. The
 *   Blockchain.isChainValid() method detects this immediately.
 *
 * PROOF OF WORK (PoW) — WHAT IS THE NONCE?
 *   "Mining" adds a computational cost to creating a valid block. The rule
 *   is: a block's hash MUST start with a certain number of '0' characters
 *   (the "difficulty"). Since you can't control what SHA-256 outputs, the
 *   only way to influence the hash is to change an input — the `nonce`.
 *   We increment the nonce (0, 1, 2, 3…) and re-hash until the condition
 *   is satisfied. This can take thousands of attempts.
 *
 *   WHY DOES THIS PREVENT TAMPERING?
 *   An attacker who modifies Block #3 must re-mine Block #3 (find a new valid
 *   nonce), then re-mine every block after it, all before the rest of the
 *   network moves on. In a real distributed network, this is computationally
 *   infeasible. Even in our simulator, it demonstrates the concept.
 *
 * OOP PRINCIPLE — Encapsulation:
 *   All fields are `private`. The `hash` and `nonce` fields are not `final`
 *   because the Proof-of-Work mining process must update them. However, they
 *   are only exposed through a controlled public API (getHash(), incrementNonce(),
 *   rehash()) — nothing can set them to an arbitrary value from outside the class.
 * =============================================================================
 */
public final class Block {

    // --- Fields ---

    /** Position of this block in the chain. Block #0 is the Genesis Block. */
    private final int index;

    /**
     * UNIX epoch time (milliseconds) when this block was constructed.
     * Using `long` since System.currentTimeMillis() returns a long.
     */
    private final long timestamp;

    /**
     * The supply chain event recorded in this block.
     * Declared final — a block's transaction is set at creation and never replaced.
     */
    private final Transaction transaction;

    /**
     * The hash of the immediately preceding block.
     * This is the cryptographic "link" that forms the chain.
     * For the Genesis Block (index 0), this is a string of 64 zeros.
     */
    private final String previousHash;

    /**
     * The number used once during Proof-of-Work mining.
     * NOT final — the mining loop increments this until a valid hash is found.
     */
    private int nonce;

    /**
     * This block's own SHA-256 fingerprint.
     * NOT final — updated each time `rehash()` is called during mining.
     * After mining is complete, this value should never change.
     */
    private String hash;


    // --- Constructor ---

    /**
     * Creates a new Block and computes its initial (pre-mining) hash.
     *
     * The Blockchain class is responsible for calling `mineBlock()` after
     * construction, which will find a valid nonce and update the hash.
     *
     * @param index        The position of this block in the chain.
     * @param transaction  The supply chain event to record in this block.
     * @param previousHash The SHA-256 hash of the preceding block.
     */
    public Block(int index, Transaction transaction, String previousHash) {
        this.index        = index;
        this.timestamp    = System.currentTimeMillis();
        this.transaction  = transaction;
        this.previousHash = previousHash;
        this.nonce        = 0;
        // Compute the initial hash. This will be overwritten during mining.
        this.hash         = calculateHash();
    }


    // --- Hash Computation ---

    /**
     * Calculates this block's SHA-256 hash by combining ALL of its fields
     * into a single input string.
     *
     * The input string is: index + timestamp + previousHash + transaction + nonce
     *
     * WHY ALL FIELDS?
     *   Any field that is NOT included could be tampered with invisibly.
     *   Including `previousHash` means tampering with a prior block propagates
     *   forward and invalidates this block's hash too.
     *
     * WHY INCLUDE NONCE?
     *   The nonce is the only variable we can change during mining to find a
     *   hash that satisfies the difficulty target. Without it, we'd have no
     *   way to influence the hash output.
     *
     * @return A 64-character hexadecimal SHA-256 hash string.
     */
    public String calculateHash() {
        // Concatenate all block fields into a single canonical string.
        String blockData = index
                + Long.toString(timestamp)
                + previousHash
                + transaction.toString()   // includes all transaction fields
                + nonce;

        return CryptoUtil.calculateHash(blockData);
    }


    // --- Mining Support Methods ---

    /**
     * Increments the nonce by 1.
     * Called repeatedly by the Blockchain's mining loop until a valid hash
     * (one that meets the difficulty target) is found.
     */
    public void incrementNonce() {
        this.nonce++;
    }

    /**
     * Recalculates and stores the hash.
     * Called by the Blockchain's mining loop after each nonce increment,
     * so the new nonce value is reflected in the hash check.
     */
    public void rehash() {
        this.hash = calculateHash();
    }


    // --- Getters ---

    /** @return This block's index (position) in the chain. */
    public int getIndex()               { return index;        }

    /** @return The UNIX timestamp (ms) when this block was created. */
    public long getTimestamp()          { return timestamp;    }

    /** @return The supply chain transaction stored in this block. */
    public Transaction getTransaction() { return transaction;  }

    /** @return The hash of the preceding block (the chain link). */
    public String getPreviousHash()     { return previousHash; }

    /** @return This block's own SHA-256 hash fingerprint. */
    public String getHash()             { return hash;         }

    /** @return The nonce that produced this block's valid hash. */
    public int getNonce()               { return nonce;        }


    // --- Display ---

    /**
     * Produces a formatted, human-readable representation of this block
     * for display in the CLI ledger view.
     *
     * The hash and previousHash are shown in FULL (64 characters) so users
     * can visually see how Block N's hash appears in Block N+1's previousHash.
     */
    @Override
    public String toString() {
        String divider = "+--------------------------------------------------------------------+";
        String thin    = "+- - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - - -+";
        return divider                                                    + "\n"
             + fmtLine("BLOCK #" + index)                                + "\n"
             + thin                                                       + "\n"
             + fmtLine("  Product ID    : " + transaction.getProductId())   + "\n"
             + fmtLine("  Product Name  : " + transaction.getProductName()) + "\n"
             + fmtLine("  Status        : " + transaction.getStatus().name()) + "\n"
             + fmtLine("  Location      : " + transaction.getLocation())    + "\n"
             + fmtLine("  Handler       : " + transaction.getHandler())     + "\n"
             + fmtLine("  Notes         : " + transaction.getNotes())       + "\n"
             + fmtLine("  Event Time    : " + transaction.getTimestamp())   + "\n"
             + fmtLine("  Nonce (PoW)   : " + nonce)                        + "\n"
             + thin                                                       + "\n"
             + fmtLine("  Prev Hash  : " + previousHash)                    + "\n"
             + fmtLine("  This Hash  : " + hash)                            + "\n"
             + divider;
    }

    /**
     * Formats a single content line inside the display box.
     * Lines are padded to a fixed width and wrapped with '|' borders.
     *
     * @param content  The text content for this row.
     * @return         A bordered, padded line string.
     */
    private static String fmtLine(String content) {
        // Total inner width must match the divider width (70 chars between +...+)
        final int INNER_WIDTH = 68;
        // Prefix with "| " and suffix with " |"
        String line = "| " + content;
        if (line.length() > INNER_WIDTH + 1) {
            // Truncate with ellipsis if content is too long
            line = line.substring(0, INNER_WIDTH - 3) + "...";
        }
        // Pad with spaces to reach the fixed width
        StringBuilder sb = new StringBuilder(line);
        while (sb.length() < INNER_WIDTH + 1) {
            sb.append(' ');
        }
        return sb + "|";
    }
}
