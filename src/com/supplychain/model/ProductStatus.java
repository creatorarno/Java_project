package com.supplychain.model;

/**
 * =============================================================================
 * ProductStatus.java — Supply Chain Lifecycle States
 * =============================================================================
 *
 * PURPOSE:
 *   Defines all valid states a product can be in throughout its supply chain
 *   journey, from manufacture to final delivery (or recall).
 *
 * OOP PRINCIPLE — Type Safety with Enums:
 *   We could have stored status as a plain String (e.g., "In Transit"), but
 *   that approach has serious drawbacks:
 *     - TYPOS: "In Transitt" or "in transit" would silently pass as valid.
 *     - No compile-time checking — bugs only surface at runtime.
 *     - A `switch` statement cannot check for unhandled cases.
 *
 *   By using an `enum`, the compiler enforces that ONLY these predefined
 *   values can ever be used anywhere a ProductStatus is expected. This is
 *   called STRONG TYPING and it eliminates an entire category of bugs.
 *
 * DESIGN NOTE:
 *   Each constant carries a human-readable `description` field (accessed via
 *   getDescription()). This follows the "Rich Enum" pattern — the enum isn't
 *   just a label, it also carries its own metadata.
 * =============================================================================
 */
public enum ProductStatus {

    // --- Lifecycle Stages (in typical order of occurrence) ---

    MANUFACTURED(
        "Manufactured at the origin facility"
    ),
    QUALITY_CHECK(
        "Undergoing quality inspection and testing"
    ),
    IN_TRANSIT(
        "Loaded onto transport and in transit to next location"
    ),
    AT_WAREHOUSE(
        "Received and stored at intermediate warehouse"
    ),
    OUT_FOR_DELIVERY(
        "Dispatched from warehouse for final delivery"
    ),
    DELIVERED(
        "Successfully delivered to the end customer"
    ),
    RECALLED(
        "Product recalled due to a detected defect or safety concern"
    );


    // --- Enum Fields ---

    /**
     * A human-readable description of what this status means.
     * Declared `final` because enum constants are immutable by nature.
     */
    private final String description;


    // --- Enum Constructor ---

    /**
     * Enum constructors are implicitly private in Java. This constructor
     * is called once per constant when the enum class is loaded.
     *
     * @param description A plain-English explanation of this status.
     */
    ProductStatus(String description) {
        this.description = description;
    }


    // --- Getter ---

    /**
     * Returns the human-readable description for this status.
     * Used in the CLI to display meaningful information to the user.
     *
     * @return The description string associated with this status constant.
     */
    public String getDescription() {
        return description;
    }


    /**
     * Returns the enum constant's name and its description together.
     * Useful for display in menus and log output.
     */
    @Override
    public String toString() {
        return name() + " — " + description;
    }
}
