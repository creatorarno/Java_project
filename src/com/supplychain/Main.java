package com.supplychain;

import com.supplychain.chain.Blockchain;
import com.supplychain.gui.SupplyChainGUI;

import javax.swing.*;

/**
 * =============================================================================
 * Main.java — Application Entry Point
 * =============================================================================
 *
 * PURPOSE:
 *   Boots the application. In three lines of logic it:
 *     1. Creates the Blockchain (mines the Genesis Block).
 *     2. Creates the GUI with the Blockchain injected as a dependency.
 *     3. Launches the GUI on the Swing Event Dispatch Thread (EDT).
 *
 * WHY SwingUtilities.invokeLater()?
 *   Swing is NOT thread-safe. All GUI creation and updates MUST happen on the
 *   Event Dispatch Thread (EDT). SwingUtilities.invokeLater() schedules the
 *   Runnable on the EDT, even though main() runs on the "main" thread.
 *   Failing to do this can cause subtle painting bugs and race conditions.
 *
 * OOP PRINCIPLE — Composition Root:
 *   The Blockchain is constructed once here and injected into the GUI.
 *   No other class creates a Blockchain — they all receive it. This is
 *   Dependency Injection at its simplest: centralised wiring, no hidden
 *   global state.
 *
 * HOW TO COMPILE & RUN:
 *   javac -d out -sourcepath src src/com/supplychain/Main.java
 *   java  -cp out com.supplychain.Main
 * =============================================================================
 */
public class Main {

    /** Number of leading '0' characters required in a valid block hash (Proof of Work). */
    private static final int MINING_DIFFICULTY = 2;

    public static void main(String[] args) {

        // ── Step 1: Create and initialise the blockchain.
        //    This happens on the main thread (before the GUI) so that Genesis
        //    Block console output appears in the terminal (or is captured by the
        //    GUI log panel once it's running).
        Blockchain blockchain = new Blockchain(MINING_DIFFICULTY);

        // ── Step 2: Launch the GUI on the Swing EDT.
        //    The SupplyChainGUI constructor calls redirectSystemOut(), so all
        //    subsequent blockchain output appears in the on-screen log panel.
        SwingUtilities.invokeLater(() -> new SupplyChainGUI(blockchain));
    }
}

