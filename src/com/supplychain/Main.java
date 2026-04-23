package com.supplychain;

import com.supplychain.chain.Blockchain;
import com.supplychain.gui.SupplyChainGUI;


import javax.swing.*;

public class Main {

    private static final int MINING_DIFFICULTY = 2;

    public static void main(String[] args) {


        Blockchain blockchain = new Blockchain(MINING_DIFFICULTY);

        SwingUtilities.invokeLater(() -> new SupplyChainGUI(blockchain));
    }
}

