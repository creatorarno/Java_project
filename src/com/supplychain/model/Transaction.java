package com.supplychain.model;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * =============================================================================
 * Transaction.java — A Single Supply Chain Event (Immutable Value Object)
 * =============================================================================
 *
 * PURPOSE:
 *   Represents one discrete event in a product's supply chain journey.
 *   Examples: "Product manufactured in Chennai", "Shipped from Mumbai port",
 *             "Delivered to retailer in Delhi".
 *
 *   One Transaction is stored inside exactly one Block.
 *
 * OOP PRINCIPLE — Encapsulation:
 *   ALL fields are declared `private`. External code can READ them via public
 *   getters, but can NEVER modify them after construction. This protects the
 *   object's internal state from unauthorized changes.
 *
 * OOP PRINCIPLE — Immutability (Value Object Pattern):
 *   ALL fields are declared `final`. Once the constructor runs, the object's
 *   state is frozen permanently.
 *
 *   WHY THIS MATTERS FOR BLOCKCHAIN:
 *   A transaction is a historical fact — "On [date], product X was at location Y
 *   with status Z." Historical facts should not be editable. Immutability
 *   enforces this at the language level. If a Transaction object cannot change,
 *   neither can the data that was hashed into a block.
 *
 *   The class itself is declared `final` to prevent subclasses from
 *   adding mutable state and breaking the immutability guarantee.
 * =============================================================================
 */
public final class Transaction {

    // --- Fields (all private + final = fully encapsulated + immutable) ---

    /** Unique identifier for the product (e.g., "SCM-0001"). */
    private final String productId;

    /** Human-readable name of the product (e.g., "Industrial Pump Model A3"). */
    private final String productName;

    /** The physical location of the product at this event (city, facility, etc.). */
    private final String location;

    /**
     * The person or organisation responsible for the product at this event.
     * (e.g., "Manufacturer", "Shipping Co. XYZ", "Retailer ABC").
     */
    private final String handler;

    /** The supply chain lifecycle stage at this event. */
    private final ProductStatus status;

    /** Any additional notes attached to this event. */
    private final String notes;

    /**
     * The wall-clock timestamp when this transaction object was created.
     * Auto-populated in the constructor — callers do not provide this.
     */
    private final String timestamp;

    /** Formatter used consistently throughout the application. */
    private static final DateTimeFormatter FORMATTER =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");


    // --- Constructor ---

    /**
     * Creates a fully-formed, immutable Transaction.
     *
     * The timestamp is recorded automatically when this constructor is called,
     * ensuring the time is always the actual creation time and cannot be
     * forged by a caller passing a custom timestamp.
     *
     * @param productId   Unique product identifier.
     * @param productName Human-readable product name.
     * @param location    Physical location at this event.
     * @param handler     Entity responsible at this event.
     * @param status      Lifecycle status at this event.
     * @param notes       Optional free-text notes.
     */
    public Transaction(String productId, String productName, String location,
                       String handler, ProductStatus status, String notes) {
        this.productId   = productId;
        this.productName = productName;
        this.location    = location;
        this.handler     = handler;
        this.status      = status;
        this.notes       = (notes == null || notes.isBlank()) ? "N/A" : notes;
        // The timestamp is set automatically — the caller cannot influence it.
        this.timestamp   = LocalDateTime.now().format(FORMATTER);
    }


    // --- Getters (Read-Only Access — No Setters Exist) ---

    /** @return The product's unique identifier. */
    public String getProductId()     { return productId;   }

    /** @return The product's human-readable name. */
    public String getProductName()   { return productName; }

    /** @return The physical location at this event. */
    public String getLocation()      { return location;    }

    /** @return The handler (entity) responsible at this event. */
    public String getHandler()       { return handler;     }

    /** @return The supply chain status at this event. */
    public ProductStatus getStatus() { return status;      }

    /** @return Any additional notes for this event. */
    public String getNotes()         { return notes;       }

    /** @return The auto-generated timestamp of this transaction. */
    public String getTimestamp()     { return timestamp;   }


    // --- toString (Used for Hash Calculation) ---

    /**
     * Returns a complete string representation of this transaction.
     *
     * CRITICAL ROLE: This string is the direct input to SHA-256 hashing.
     * Every single field is included so that a change to ANY field (even
     * just the notes) produces a completely different hash, making tampering
     * detectable.
     *
     * The format is explicit and ordered to be deterministic.
     */
    @Override
    public String toString() {
        return "Transaction{"
            + "productId='"   + productId   + '\''
            + ",productName='" + productName + '\''
            + ",location='"   + location    + '\''
            + ",handler='"    + handler     + '\''
            + ",status="      + status.name()
            + ",notes='"      + notes       + '\''
            + ",timestamp='"  + timestamp   + '\''
            + '}';
    }
}
