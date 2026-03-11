package com.supplychain.crypto;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.nio.charset.StandardCharsets;

/**
 * =============================================================================
 * CryptoUtil.java — Cryptographic Hashing Utility
 * =============================================================================
 *
 * PURPOSE:
 *   Provides a single, reusable method for computing SHA-256 hashes.
 *   This is the core cryptographic primitive that makes the entire
 *   blockchain tamper-evident.
 *
 * OOP PRINCIPLE — Single Responsibility Principle (SRP):
 *   This class has ONE job: compute SHA-256 hashes. It has no knowledge
 *   of blocks, transactions, or any other domain concept. This isolation
 *   means if we ever needed to upgrade to SHA-3, we change exactly ONE file.
 *
 * OOP PRINCIPLE — Utility Class Pattern:
 *   - The class is declared `final` so it cannot be subclassed.
 *   - The constructor is private so no instance can ever be created.
 *   - All methods are `static`, called directly on the class name.
 *   This pattern is appropriate for *stateless* helper functionality.
 *
 * WHY SHA-256?
 *   SHA-256 (Secure Hash Algorithm, 256-bit) has three properties that are
 *   critical for blockchain integrity:
 *
 *   1. DETERMINISTIC      — sha256("hello") ALWAYS returns the same hash.
 *   2. AVALANCHE EFFECT   — Changing one character in the input completely
 *                           changes the output hash (no correlation visible).
 *   3. ONE-WAY / PRE-IMAGE RESISTANT — Given a hash, you cannot reverse-
 *                           engineer the original input. This prevents
 *                           attackers from silently crafting fake data that
 *                           produces the same hash as legitimate data.
 * =============================================================================
 */
public final class CryptoUtil {

    // --- Private Constructor (Utility Class Pattern) ---

    /**
     * Private constructor prevents anyone from writing `new CryptoUtil()`.
     * Utility classes should never be instantiated — they hold only static tools.
     */
    private CryptoUtil() {
        // If called via reflection, prevent instantiation with a clear error.
        throw new UnsupportedOperationException(
            "CryptoUtil is a static utility class and cannot be instantiated."
        );
    }


    // --- Public Static API ---

    /**
     * Computes and returns the SHA-256 hash of the given input string.
     *
     * HOW IT WORKS (step by step):
     *   Step 1: Obtain a MessageDigest instance configured for "SHA-256".
     *           MessageDigest is part of the standard java.security package —
     *           no external libraries needed.
     *   Step 2: Feed the input string as a UTF-8 byte array into the digest.
     *           We use StandardCharsets.UTF_8 to guarantee a consistent
     *           byte representation across all platforms.
     *   Step 3: Call digest() to finalise the hash. This returns 32 raw bytes
     *           (256 bits).
     *   Step 4: Convert the raw byte array to a 64-character hexadecimal string
     *           so the hash is human-readable and can be stored/compared as text.
     *
     * EXAMPLE:
     *   Input : "Hello, Blockchain!"
     *   Output: "7f83b1657ff1fc..."  (64 hex chars)
     *
     * @param input  Any string to hash (block data, concatenated fields, etc.)
     * @return       A 64-character lowercase hexadecimal SHA-256 hash string.
     * @throws RuntimeException if SHA-256 is somehow unavailable (never in practice).
     */
    public static String calculateHash(String input) {
        try {
            // Step 1: Get the SHA-256 MessageDigest engine.
            MessageDigest digest = MessageDigest.getInstance("SHA-256");

            // Step 2: Compute the hash. getBytes(UTF_8) ensures that the same
            // string produces the same bytes on every Java platform.
            byte[] rawHashBytes = digest.digest(input.getBytes(StandardCharsets.UTF_8));

            // Step 3: Convert each byte to a 2-digit hexadecimal representation.
            //   - `b & 0xFF` treats the signed byte as an unsigned value (0–255),
            //     preventing negative numbers from producing incorrect hex.
            //   - `%02x` formats it as lowercase hex, zero-padded to 2 digits
            //     (e.g., 7 becomes "07", not "7").
            StringBuilder hexHash = new StringBuilder();
            for (byte b : rawHashBytes) {
                hexHash.append(String.format("%02x", b & 0xFF));
            }

            return hexHash.toString(); // A 64-character hex string

        } catch (NoSuchAlgorithmException e) {
            // SHA-256 is mandated by the Java SE specification (JCA), so this
            // exception should never be thrown. We wrap it in a RuntimeException
            // so callers are not forced to handle an impossible checked exception.
            throw new RuntimeException(
                "FATAL: SHA-256 algorithm is not available in this JVM.", e
            );
        }
    }
}
