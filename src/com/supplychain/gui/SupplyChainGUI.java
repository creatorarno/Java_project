package com.supplychain.gui;

import com.supplychain.chain.Blockchain;
import com.supplychain.model.Block;
import com.supplychain.model.ProductStatus;
import com.supplychain.model.Transaction;

import javax.swing.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.awt.image.BufferedImage;
import java.io.OutputStream;
import java.io.PrintStream;
import java.util.List;

/**
 * =============================================================================
 * SupplyChainGUI.java — Swing GUI (Red & White Clean Design)
 * =============================================================================
 *
 * DESIGN LANGUAGE:
 *   Primary Red  #C0392B  — headers, buttons, table headers, accent bars
 *   Sidebar Red  #7B241C  — darker red sidebar navigation
 *   Hover Red    #E74C3C  — button hover state
 *   Tint Red     #FDEDEC  — alternating table row background
 *   White        #FFFFFF  — card and content backgrounds
 *   Off-White    #F4F6F7  — outer panel backgrounds
 *   Dark Text    #1C2833  — all body text
 *   Muted Text   #808B96  — subtitles, hints
 *   Dark Console #1E1E1E  — system log background
 *
 * OOP PRINCIPLE — Separation of Concerns:
 *   This class owns ONLY presentation and user interaction. Blockchain logic
 *   (hashing, mining, validation) stays in Blockchain/Block. The GUI calls
 *   Blockchain's public API and displays results — it never mines blocks itself.
 *
 * OOP PRINCIPLE — Dependency Injection:
 *   The Blockchain is passed via the constructor rather than created here.
 *   This decouples the GUI from Blockchain configuration.
 *
 * THREADING:
 *   All blockchain operations (addBlock, isChainValid) run on a SwingWorker
 *   background thread to prevent the UI from freezing during mining. UI updates
 *   always happen on the Event Dispatch Thread (EDT) inside done().
 *
 * LAYOUT OVERVIEW:
 *   JFrame (1200 × 780)
 *   ├── Header (RED_PRIMARY, 65 px) — title + chain status badge
 *   ├── Sidebar (RED_SIDEBAR, 210 px) — nav buttons
 *   ├── Content (CardLayout) — swapped by sidebar nav
 *   │   ├── Dashboard, Register, Update, Ledger, Trace, Verify, Demo
 *   └── Log Panel (dark, 130 px) — live mining / validation output
 * =============================================================================
 */
public class SupplyChainGUI extends JFrame {

    // -------------------------------------------------------------------------
    // COLOR PALETTE
    // -------------------------------------------------------------------------
    private static final Color RED_PRIMARY  = new Color(0xC0392B);
    private static final Color RED_HOVER    = new Color(0xE74C3C);
    private static final Color RED_SIDEBAR  = new Color(0x7B241C);
    private static final Color RED_LIGHT    = new Color(0xFDEDEC);
    private static final Color WHITE        = Color.WHITE;
    private static final Color OFF_WHITE    = new Color(0xF4F6F7);
    private static final Color TEXT_DARK    = new Color(0x1C2833);
    private static final Color TEXT_MUTED   = new Color(0x808B96);
    private static final Color GREEN_OK     = new Color(0x27AE60);
    private static final Color LOG_BG       = new Color(0x1E1E1E);
    private static final Color LOG_FG       = new Color(0xE0E0E0);
    private static final Color BORDER_CLR   = new Color(0xDCDCDC);

    // -------------------------------------------------------------------------
    // FONTS
    // -------------------------------------------------------------------------
    private static final Font F_TITLE  = new Font("Segoe UI", Font.BOLD,  22);
    private static final Font F_HEAD   = new Font("Segoe UI", Font.BOLD,  16);
    private static final Font F_LABEL  = new Font("Segoe UI", Font.BOLD,  13);
    private static final Font F_BODY   = new Font("Segoe UI", Font.PLAIN, 14);
    private static final Font F_SMALL  = new Font("Segoe UI", Font.PLAIN, 12);
    private static final Font F_MONO   = new Font("Consolas", Font.PLAIN, 12);
    private static final Font F_NAV    = new Font("Segoe UI", Font.BOLD,  13);

    /** Client-property key stored on JTextFields to enable placeholder logic. */
    private static final String PHKEY  = "placeholder";

    // -------------------------------------------------------------------------
    // INSTANCE FIELDS
    // -------------------------------------------------------------------------
    private final Blockchain blockchain;
    private CardLayout      cardLayout;
    private JPanel          contentPanel;
    private JTextArea       logArea;
    private JLabel          chainStatusLabel;
    private DefaultTableModel ledgerModel;
    private JButton         activeNavBtn;
    private int             nextProductId = 1;   // for SCM-XXXX generation

    // =========================================================================
    // CONSTRUCTOR
    // =========================================================================

    /**
     * Builds the full GUI, launches on the EDT, and redirects System.out to
     * the on-screen log panel so all mining and validation output is visible.
     *
     * @param blockchain The blockchain this GUI will interact with.
     */
    public SupplyChainGUI(Blockchain blockchain) {
        this.blockchain = blockchain;
        setTitle("Blockchain Supply Chain Simulator");
        setSize(1200, 780);
        setMinimumSize(new Dimension(950, 600));
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLocationRelativeTo(null);

        initUI();
        redirectSystemOut();   // must be AFTER logArea is created by initUI()
        setVisible(true);
    }

    // =========================================================================
    // TOP-LEVEL LAYOUT
    // =========================================================================

    private void initUI() {
        setLayout(new BorderLayout(0, 0));
        add(buildHeader(),      BorderLayout.NORTH);
        add(buildSidebar(),     BorderLayout.WEST);
        add(buildContentArea(), BorderLayout.CENTER);
        add(buildLogPanel(),    BorderLayout.SOUTH);
    }

    // =========================================================================
    // HEADER BAR
    // =========================================================================

    private JPanel buildHeader() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(RED_PRIMARY);
        header.setPreferredSize(new Dimension(0, 65));
        header.setBorder(BorderFactory.createEmptyBorder(0, 20, 0, 20));

        // --- Left: icon + title stack ---
        JLabel icon = new JLabel();
        icon.setIcon(uiIcon("FileView.computerIcon", 30));

        JLabel title    = new JLabel("Blockchain Supply Chain Simulator");
        title.setFont(F_TITLE);
        title.setForeground(WHITE);

        JLabel subtitle = new JLabel("Built with Core Java | SHA-256 | Proof of Work | B.Tech CSE Project");
        subtitle.setFont(new Font("Segoe UI", Font.PLAIN, 11));
        subtitle.setForeground(new Color(255, 195, 195));

        JPanel textStack = new JPanel();
        textStack.setOpaque(false);
        textStack.setLayout(new BoxLayout(textStack, BoxLayout.Y_AXIS));
        textStack.add(title);
        textStack.add(subtitle);

        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 12, 10));
        left.setOpaque(false);
        left.add(icon);
        left.add(textStack);

        // --- Right: chain status badge ---
        chainStatusLabel = new JLabel("Chain: " + blockchain.getSize() + " block(s) | VALID");
        chainStatusLabel.setFont(new Font("Segoe UI", Font.BOLD, 12));
        chainStatusLabel.setForeground(new Color(200, 255, 200));
        chainStatusLabel.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(new Color(255, 255, 255, 70), 1),
            BorderFactory.createEmptyBorder(5, 12, 5, 12)
        ));

        header.add(left,             BorderLayout.WEST);
        header.add(chainStatusLabel, BorderLayout.EAST);
        return header;
    }

    // =========================================================================
    // SIDEBAR NAVIGATION
    // =========================================================================

    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel();
        sidebar.setBackground(RED_SIDEBAR);
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setPreferredSize(new Dimension(215, 0));
        sidebar.setBorder(BorderFactory.createEmptyBorder(15, 0, 15, 0));

        JLabel sectionLbl = new JLabel("  NAVIGATION");
        sectionLbl.setFont(new Font("Segoe UI", Font.BOLD, 10));
        sectionLbl.setForeground(new Color(255, 175, 175));
        sectionLbl.setBorder(BorderFactory.createEmptyBorder(5, 15, 10, 5));
        sectionLbl.setAlignmentX(LEFT_ALIGNMENT);
        sidebar.add(sectionLbl);

        String[][] navItems = {
            {"OptionPane.informationIcon", "Dashboard",        "DASHBOARD"},
            {"FileView.directoryIcon",     "Register Product", "REGISTER"},
            {"Tree.openIcon",              "Update Status",    "UPDATE"},
            {"FileView.fileIcon",          "View Ledger",      "LEDGER"},
            {"OptionPane.questionIcon",    "Trace Product",    "TRACE"},
            {"OptionPane.informationIcon", "Verify Integrity", "VERIFY"},
            {"OptionPane.warningIcon",     "Tampering Demo",   "DEMO"}
        };

        JButton firstBtn = null;
        for (String[] item : navItems) {
            JButton btn = createNavButton(item[0], item[1], item[2]);
            if (firstBtn == null) firstBtn = btn;
            sidebar.add(btn);
            sidebar.add(Box.createRigidArea(new Dimension(0, 2)));
        }

        sidebar.add(Box.createVerticalGlue());

        JLabel versionLbl = new JLabel("  2nd Semester | v1.2 Swing Icon Library");
        versionLbl.setFont(new Font("Segoe UI", Font.PLAIN, 10));
        versionLbl.setForeground(new Color(255, 175, 175));
        versionLbl.setAlignmentX(LEFT_ALIGNMENT);
        sidebar.add(versionLbl);

        if (firstBtn != null) activateNav(firstBtn);
        return sidebar;
    }

    private JButton createNavButton(String iconName, String label, String card) {
        JButton btn = new JButton(label);
        btn.setFont(F_NAV);
        btn.setForeground(new Color(255, 225, 225));
        btn.setBackground(RED_SIDEBAR);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setOpaque(true);
        btn.setIcon(uiIcon(iconName, 18));
        btn.setIconTextGap(10);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setBorder(BorderFactory.createEmptyBorder(11, 18, 11, 10));
        btn.setMaximumSize(new Dimension(215, 44));
        btn.setAlignmentX(LEFT_ALIGNMENT);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));

        btn.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) {
                if (btn != activeNavBtn) btn.setBackground(RED_HOVER);
            }
            @Override public void mouseExited(MouseEvent e) {
                if (btn != activeNavBtn) btn.setBackground(RED_SIDEBAR);
            }
        });

        btn.addActionListener(e -> {
            activateNav(btn);
            cardLayout.show(contentPanel, card);
            if (card.equals("LEDGER")) refreshLedger();
        });
        return btn;
    }

    private void activateNav(JButton btn) {
        if (activeNavBtn != null) {
            activeNavBtn.setBackground(RED_SIDEBAR);
            activeNavBtn.setForeground(new Color(255, 225, 225));
        }
        activeNavBtn = btn;
        btn.setBackground(RED_PRIMARY);
        btn.setForeground(WHITE);
    }

    // =========================================================================
    // CONTENT AREA (CardLayout)
    // =========================================================================

    private JPanel buildContentArea() {
        cardLayout   = new CardLayout();
        contentPanel = new JPanel(cardLayout);
        contentPanel.setBackground(OFF_WHITE);

        contentPanel.add(buildDashboard(),  "DASHBOARD");
        contentPanel.add(buildRegister(),   "REGISTER");
        contentPanel.add(buildUpdate(),     "UPDATE");
        contentPanel.add(buildLedger(),     "LEDGER");
        contentPanel.add(buildTrace(),      "TRACE");
        contentPanel.add(buildVerify(),     "VERIFY");
        contentPanel.add(buildDemo(),       "DEMO");

        cardLayout.show(contentPanel, "DASHBOARD");
        return contentPanel;
    }

    // =========================================================================
    // PANEL — DASHBOARD
    // =========================================================================

    private JPanel buildDashboard() {
        JPanel p = panelBase();
        p.add(pageTitle("Dashboard", "Blockchain overview and quick statistics"), BorderLayout.NORTH);

        // --- Stat cards row ---
        JPanel statsRow = new JPanel(new GridLayout(1, 3, 18, 0));
        statsRow.setOpaque(false);
        statsRow.add(statCard("Total Blocks",   String.valueOf(blockchain.getSize()),
                              "Including genesis block", RED_PRIMARY));
        statsRow.add(statCard("Chain Status",   "VALID",
                              "Integrity intact", GREEN_OK));
        statsRow.add(statCard("PoW Difficulty", "2 leading zeros",
                              "SHA-256 target prefix", new Color(0x2980B9)));

        // --- How-It-Works info card ---
        JPanel infoCard = buildCard("How This Blockchain Works");
        JPanel infoContent = new JPanel();
        infoContent.setOpaque(false);
        infoContent.setLayout(new BoxLayout(infoContent, BoxLayout.Y_AXIS));
        infoContent.setBorder(BorderFactory.createEmptyBorder(8, 20, 8, 20));
        String[] bullets = {
            "- Each supply chain event is stored as an immutable Block linked via its predecessor's SHA-256 hash.",
            "- Altering any block's data changes its hash and breaks every downstream previousHash link.",
            "- Proof-of-Work mining forces the miner to find a nonce so the hash starts with '00...'.",
            "- Transactions record Product ID, Location, Handler, Status, and Event Timestamp.",
            "- Use Verify Integrity at any time to run a full cryptographic audit of the chain."
        };
        for (String b : bullets) {
            JLabel lbl = new JLabel("<html>" + b + "</html>");
            lbl.setFont(F_BODY);
            lbl.setForeground(TEXT_DARK);
            lbl.setBorder(BorderFactory.createEmptyBorder(6, 0, 6, 0));
            lbl.setAlignmentX(LEFT_ALIGNMENT);
            infoContent.add(lbl);
        }
        infoCard.add(infoContent, BorderLayout.CENTER);

        JPanel center = new JPanel(new BorderLayout(0, 18));
        center.setOpaque(false);
        center.add(statsRow, BorderLayout.NORTH);
        center.add(infoCard,  BorderLayout.CENTER);
        p.add(center, BorderLayout.CENTER);
        return p;
    }

    private JPanel statCard(String title, String value, String sub, Color accent) {
        JPanel card = new JPanel(new BorderLayout(0, 0));
        card.setBackground(WHITE);
        card.setBorder(BorderFactory.createLineBorder(BORDER_CLR, 1));

        JPanel accentBar = new JPanel();
        accentBar.setBackground(accent);
        accentBar.setPreferredSize(new Dimension(0, 5));

        JPanel body = new JPanel();
        body.setOpaque(false);
        body.setLayout(new BoxLayout(body, BoxLayout.Y_AXIS));
        body.setBorder(BorderFactory.createEmptyBorder(16, 18, 16, 18));

        JLabel t = new JLabel(title.toUpperCase());
        t.setFont(new Font("Segoe UI", Font.BOLD, 11));
        t.setForeground(TEXT_MUTED);

        JLabel v = new JLabel(value);
        v.setFont(new Font("Segoe UI", Font.BOLD, 30));
        v.setForeground(accent);

        JLabel s = new JLabel(sub);
        s.setFont(F_SMALL);
        s.setForeground(TEXT_MUTED);

        body.add(t);
        body.add(Box.createRigidArea(new Dimension(0, 6)));
        body.add(v);
        body.add(s);

        card.add(accentBar, BorderLayout.NORTH);
        card.add(body,      BorderLayout.CENTER);
        return card;
    }

    // =========================================================================
    // PANEL — REGISTER PRODUCT
    // =========================================================================

    private JPanel buildRegister() {
        JPanel p = panelBase();
        p.add(pageTitle("Register New Product",
            "Record a newly manufactured product onto the blockchain"), BorderLayout.NORTH);

        JTextField nameField    = styledField("e.g., Industrial Pump Model A3");
        JTextField originField  = styledField("e.g., Chennai Manufacturing Plant");
        JTextField handlerField = styledField("e.g., Ravi Kumar");
        JTextArea  notesArea    = new JTextArea(3, 30);
        styleTextArea(notesArea);

        JLabel idPreview = new JLabel("Will be assigned: SCM-" + String.format("%04d", nextProductId));
        idPreview.setFont(new Font("Segoe UI", Font.BOLD, 13));
        idPreview.setForeground(RED_PRIMARY);

        // Build the form grid
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        form.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));
        GridBagConstraints gbc = formGbc();

        String[] labels = {"Product Name *", "Origin / Manufacturer *", "Handler / Contact *", "Notes (optional)", "Product ID (auto)"};
        Component[] comps = {nameField, originField, handlerField, scrollWrap(notesArea), idPreview};
        for (int i = 0; i < labels.length; i++) {
            gbc.gridx = 0; gbc.gridy = i; gbc.weightx = 0;
            form.add(formLabel(labels[i]), gbc);
            gbc.gridx = 1; gbc.weightx = 1.0;
            form.add(comps[i], gbc);
        }

        // Button row
        JButton clearBtn  = secondaryBtn("Clear");
        JButton submitBtn = primaryBtn("Register Product  ➜");
        clearBtn.addActionListener(e -> {
            clearField(nameField); clearField(originField); clearField(handlerField); notesArea.setText("");
        });
        submitBtn.addActionListener(e -> {
            String name    = fieldVal(nameField);
            String origin  = fieldVal(originField);
            String handler = fieldVal(handlerField);
            String notes   = notesArea.getText().trim();
            if (name.isEmpty() || origin.isEmpty() || handler.isEmpty()) {
                err(p, "Please fill in all required fields (*)."); return;
            }
            String pid = String.format("SCM-%04d", nextProductId++);
            idPreview.setText("Will be assigned: SCM-" + String.format("%04d", nextProductId));
            Transaction txn = new Transaction(pid, name, origin, handler, ProductStatus.MANUFACTURED, notes);
            submitBtn.setEnabled(false); submitBtn.setText("Mining block...");
            new SwingWorker<Block, Void>() {
                @Override protected Block doInBackground() { return blockchain.addBlock(txn); }
                @Override protected void done() {
                    try {
                        Block b = get();
                        refreshStatus();
                        submitBtn.setEnabled(true); submitBtn.setText("Register Product  ➜");
                        clearBtn.doClick();
                        ok(p, "<html><b>Product Registered!</b><br>ID: <font color='#C0392B'>"
                            + pid + "</font><br>Block #" + b.getIndex() + " mined and sealed.</html>");
                    } catch (Exception ex) {
                        submitBtn.setEnabled(true); submitBtn.setText("Register Product  ➜");
                        err(p, "Failed: " + ex.getMessage());
                    }
                }
            }.execute();
        });

        gbc.gridx = 0; gbc.gridy = labels.length; gbc.gridwidth = 2; gbc.insets = new Insets(20,5,5,5);
        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btnRow.setOpaque(false);
        btnRow.add(clearBtn); btnRow.add(submitBtn);
        form.add(btnRow, gbc);
        gbc.gridy = labels.length + 1; gbc.weighty = 1.0;
        form.add(new JLabel(), gbc);

        JPanel card = buildCard("Product Details");
        card.add(form, BorderLayout.CENTER);
        p.add(card, BorderLayout.CENTER);
        return p;
    }

    // =========================================================================
    // PANEL — UPDATE PRODUCT STATUS
    // =========================================================================

    private JPanel buildUpdate() {
        JPanel p = panelBase();
        p.add(pageTitle("Update Product Status",
            "Append a new supply chain event for an existing product"), BorderLayout.NORTH);

        JTextField pidField      = styledField("e.g., SCM-0001");
        JTextField locationField = styledField("e.g., Mumbai Port");
        JTextField handlerField  = styledField("e.g., Shipping Co. XYZ");
        JTextArea  notesArea     = new JTextArea(3, 30);
        styleTextArea(notesArea);
        JComboBox<ProductStatus> statusCombo = new JComboBox<>(ProductStatus.values());
        statusCombo.setFont(F_BODY);
        statusCombo.setBackground(WHITE);
        statusCombo.setRenderer(new DefaultListCellRenderer() {
            @Override public Component getListCellRendererComponent(JList<?> l, Object v, int i, boolean sel, boolean foc) {
                super.getListCellRendererComponent(l, v, i, sel, foc);
                if (v instanceof ProductStatus s) setText(s.name() + " — " + s.getDescription());
                return this;
            }
        });

        JLabel currentInfo = new JLabel("<html><i>Enter a Product ID above and press Tab to look up its current status.</i></html>");
        currentInfo.setFont(new Font("Segoe UI", Font.ITALIC, 12));
        currentInfo.setForeground(TEXT_MUTED);
        currentInfo.setOpaque(true);
        currentInfo.setBackground(new Color(0xF8F8F8));
        currentInfo.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER_CLR),
            BorderFactory.createEmptyBorder(7, 10, 7, 10)
        ));

        pidField.addFocusListener(new FocusAdapter() {
            @Override public void focusLost(FocusEvent e) {
                String id = fieldVal(pidField).toUpperCase();
                if (id.isEmpty()) return;
                if (blockchain.productExists(id)) {
                    List<Block> hist = blockchain.getBlocksByProductId(id);
                    Transaction t = hist.get(hist.size() - 1).getTransaction();
                    currentInfo.setText("<html><b>" + t.getProductName()
                        + "</b> &nbsp;·&nbsp; Status: <font color='#C0392B'>"
                        + t.getStatus().name() + "</font> &nbsp;·&nbsp; At: " + t.getLocation() + "</html>");
                    currentInfo.setForeground(TEXT_DARK);
                } else {
                    currentInfo.setText("Product ID '" + id + "' not found in blockchain.");
                    currentInfo.setForeground(Color.RED);
                }
            }
        });

        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        form.setBorder(BorderFactory.createEmptyBorder(10, 20, 10, 20));
        GridBagConstraints gbc = formGbc();

        String[] labels = {"Product ID *", "Current Info", "New Location *", "New Handler *", "New Status *", "Notes (optional)"};
        Component[] comps = {pidField, currentInfo, locationField, handlerField, statusCombo, scrollWrap(notesArea)};
        for (int i = 0; i < labels.length; i++) {
            gbc.gridx = 0; gbc.gridy = i; gbc.weightx = 0;
            form.add(formLabel(labels[i]), gbc);
            gbc.gridx = 1; gbc.weightx = 1.0;
            form.add(comps[i], gbc);
        }

        JButton clearBtn  = secondaryBtn("Clear");
        JButton submitBtn = primaryBtn("Submit Update  ➜");
        clearBtn.addActionListener(e -> {
            clearField(pidField); clearField(locationField); clearField(handlerField); notesArea.setText("");
            currentInfo.setText("<html><i>Enter a Product ID above and press Tab to look up its current status.</i></html>");
            currentInfo.setForeground(TEXT_MUTED);
        });
        submitBtn.addActionListener(e -> {
            String pid      = fieldVal(pidField).toUpperCase();
            String location = fieldVal(locationField);
            String handler  = fieldVal(handlerField);
            String notes    = notesArea.getText().trim();
            ProductStatus status = (ProductStatus) statusCombo.getSelectedItem();
            if (pid.isEmpty() || location.isEmpty() || handler.isEmpty()) {
                err(p, "Please fill in all required fields (*)."); return;
            }
            if (!blockchain.productExists(pid)) {
                err(p, "Product ID '" + pid + "' does not exist. Register it first."); return;
            }
            List<Block> hist = blockchain.getBlocksByProductId(pid);
            String productName = hist.get(0).getTransaction().getProductName();
            Transaction txn = new Transaction(pid, productName, location, handler, status, notes);
            submitBtn.setEnabled(false); submitBtn.setText("Mining block...");
            new SwingWorker<Block, Void>() {
                @Override protected Block doInBackground() { return blockchain.addBlock(txn); }
                @Override protected void done() {
                    try {
                        Block b = get();
                        refreshStatus();
                        submitBtn.setEnabled(true); submitBtn.setText("Submit Update  ➜");
                        clearBtn.doClick();
                        ok(p, "<html><b>Status Updated!</b><br><b>" + productName + "</b> (" + pid
                            + ")<br>New Status: <font color='#C0392B'>" + status.name()
                            + "</font><br>Block #" + b.getIndex() + " added to chain.</html>");
                    } catch (Exception ex) {
                        submitBtn.setEnabled(true); submitBtn.setText("Submit Update  ➜");
                        err(p, "Failed: " + ex.getMessage());
                    }
                }
            }.execute();
        });

        gbc.gridx = 0; gbc.gridy = labels.length; gbc.gridwidth = 2; gbc.insets = new Insets(20,5,5,5);
        JPanel btnRow = new JPanel(new FlowLayout(FlowLayout.RIGHT, 10, 0));
        btnRow.setOpaque(false);
        btnRow.add(clearBtn); btnRow.add(submitBtn);
        form.add(btnRow, gbc);
        gbc.gridy = labels.length + 1; gbc.weighty = 1.0;
        form.add(new JLabel(), gbc);

        JPanel card = buildCard("Update Details");
        card.add(form, BorderLayout.CENTER);
        p.add(card, BorderLayout.CENTER);
        return p;
    }

    // =========================================================================
    // PANEL — VIEW LEDGER
    // =========================================================================

    private JPanel buildLedger() {
        JPanel p = panelBase();
        p.add(pageTitle("Full Blockchain Ledger",
            "All blocks in chain order — hover a row to see the full hash"), BorderLayout.NORTH);

        String[] cols = {"#", "Product ID", "Product Name", "Status",
                         "Location", "Handler", "Event Time", "Nonce", "Hash (first 22 chars)"};
        ledgerModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable table = new JTable(ledgerModel);
        styleTable(table);
        int[] widths = {35, 88, 145, 105, 130, 120, 145, 58, 190};
        for (int i = 0; i < widths.length; i++)
            table.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);

        JScrollPane scroll = new JScrollPane(table);
        scroll.setBorder(BorderFactory.createLineBorder(BORDER_CLR));
        scroll.getViewport().setBackground(WHITE);

        JButton refreshBtn = secondaryBtn("↻  Refresh");
        refreshBtn.addActionListener(e -> refreshLedger());

        JPanel topBar = new JPanel(new FlowLayout(FlowLayout.RIGHT, 0, 0));
        topBar.setOpaque(false);
        topBar.setBorder(BorderFactory.createEmptyBorder(0, 0, 8, 0));
        topBar.add(refreshBtn);

        JPanel inner = new JPanel(new BorderLayout(0, 0));
        inner.setOpaque(false);
        inner.setBorder(BorderFactory.createEmptyBorder(10, 20, 15, 20));
        inner.add(topBar,  BorderLayout.NORTH);
        inner.add(scroll,  BorderLayout.CENTER);

        JPanel card = buildCard("Chain Blocks");
        card.add(inner, BorderLayout.CENTER);
        p.add(card, BorderLayout.CENTER);

        refreshLedger();
        return p;
    }

    private void refreshLedger() {
        if (ledgerModel == null) return;
        ledgerModel.setRowCount(0);
        for (Block b : blockchain.getChain()) {
            Transaction t = b.getTransaction();
            ledgerModel.addRow(new Object[]{
                b.getIndex(),
                t.getProductId(),
                t.getProductName(),
                t.getStatus().name(),
                t.getLocation(),
                t.getHandler(),
                t.getTimestamp(),
                b.getNonce(),
                b.getHash().substring(0, 22) + "…"
            });
        }
    }

    // =========================================================================
    // PANEL — TRACE PRODUCT
    // =========================================================================

    private JPanel buildTrace() {
        JPanel p = panelBase();
        p.add(pageTitle("Trace Product History",
            "Filter the blockchain by Product ID for a complete audit trail"), BorderLayout.NORTH);

        JTextField searchField = styledField("e.g., SCM-0001");
        searchField.setPreferredSize(new Dimension(270, 36));
        JButton traceBtn = primaryBtn("Trace  ➜");

        JPanel searchBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        searchBar.setOpaque(false);
        JLabel searchLbl = new JLabel("Product ID:");
        searchLbl.setFont(F_LABEL); searchLbl.setForeground(TEXT_DARK);
        searchBar.add(searchLbl);
        searchBar.add(searchField);
        searchBar.add(traceBtn);

        JLabel resultLbl = new JLabel(" ");
        resultLbl.setFont(new Font("Segoe UI", Font.BOLD, 13));
        resultLbl.setForeground(TEXT_MUTED);
        resultLbl.setBorder(BorderFactory.createEmptyBorder(8, 0, 8, 0));

        String[] cols = {"Event #", "Block #", "Status", "Location", "Handler", "Timestamp", "Notes"};
        DefaultTableModel traceModel = new DefaultTableModel(cols, 0) {
            @Override public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable traceTable = new JTable(traceModel);
        styleTable(traceTable);
        int[] w = {60, 65, 115, 155, 130, 155, 200};
        for (int i = 0; i < w.length; i++)
            traceTable.getColumnModel().getColumn(i).setPreferredWidth(w[i]);

        JScrollPane scroll = new JScrollPane(traceTable);
        scroll.setBorder(BorderFactory.createLineBorder(BORDER_CLR));
        scroll.getViewport().setBackground(WHITE);

        ActionListener doTrace = e -> {
            String pid = fieldVal(searchField).toUpperCase();
            if (pid.isEmpty()) return;
            traceModel.setRowCount(0);
            List<Block> hist = blockchain.getBlocksByProductId(pid);
            if (hist.isEmpty()) {
                resultLbl.setText("No records found for '" + pid + "'.");
                resultLbl.setForeground(Color.RED);
            } else {
                resultLbl.setText("Found " + hist.size() + " event(s) for: "
                    + hist.get(0).getTransaction().getProductName() + "  (" + pid + ")");
                resultLbl.setForeground(GREEN_OK);
                int num = 1;
                for (Block b : hist) {
                    Transaction t = b.getTransaction();
                    traceModel.addRow(new Object[]{num++, b.getIndex(),
                        t.getStatus().name(), t.getLocation(),
                        t.getHandler(), t.getTimestamp(), t.getNotes()});
                }
            }
        };
        traceBtn.addActionListener(doTrace);
        searchField.addActionListener(doTrace);

        JPanel center = new JPanel(new BorderLayout(0, 0));
        center.setOpaque(false);
        center.setBorder(BorderFactory.createEmptyBorder(10, 20, 15, 20));

        JPanel topPart = new JPanel(new BorderLayout(0, 0));
        topPart.setOpaque(false);
        topPart.add(searchBar, BorderLayout.NORTH);
        topPart.add(resultLbl, BorderLayout.SOUTH);

        center.add(topPart, BorderLayout.NORTH);
        center.add(scroll,  BorderLayout.CENTER);

        JPanel card = buildCard("Audit Trail");
        card.add(center, BorderLayout.CENTER);
        p.add(card, BorderLayout.CENTER);
        return p;
    }

    // =========================================================================
    // PANEL — VERIFY INTEGRITY
    // =========================================================================

    private JPanel buildVerify() {
        JPanel p = panelBase();
        p.add(pageTitle("Verify Blockchain Integrity",
            "Run a full cryptographic audit across every block in the chain"), BorderLayout.NORTH);

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(BorderFactory.createEmptyBorder(8, 20, 15, 20));

        JLabel desc = new JLabel("<html>"
            + "Two checks are performed on every block (except Genesis):<br><br>"
            + "<b>① Hash Integrity</b>: Recalculates each block's SHA-256 from scratch and compares to the stored hash.<br>"
            + "&nbsp;&nbsp;&nbsp;A mismatch means the block's data was silently modified after it was mined.<br><br>"
            + "<b>② Chain Linkage</b>: Confirms each block's <code>previousHash</code> matches the prior block's actual hash.<br>"
            + "&nbsp;&nbsp;&nbsp;A mismatch means a block was deleted, reordered, or the chain was forged."
            + "</html>");
        desc.setFont(F_BODY);
        desc.setForeground(TEXT_DARK);
        desc.setAlignmentX(LEFT_ALIGNMENT);
        desc.setBorder(BorderFactory.createEmptyBorder(0, 0, 18, 0));

        JButton runBtn    = primaryBtn("▶   Run Integrity Check");
        runBtn.setAlignmentX(LEFT_ALIGNMENT);

        JLabel resultLbl  = new JLabel(" ");
        resultLbl.setFont(new Font("Segoe UI", Font.BOLD, 21));
        resultLbl.setAlignmentX(LEFT_ALIGNMENT);
        resultLbl.setBorder(BorderFactory.createEmptyBorder(16, 0, 8, 0));

        JTextArea details = new JTextArea(6, 40);
        details.setFont(F_MONO);
        details.setEditable(false);
        details.setBackground(new Color(0xF8F8F8));
        details.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        JScrollPane detailScroll = new JScrollPane(details);
        detailScroll.setAlignmentX(LEFT_ALIGNMENT);
        detailScroll.setMaximumSize(new Dimension(Integer.MAX_VALUE, 160));
        detailScroll.setBorder(BorderFactory.createLineBorder(BORDER_CLR));

        runBtn.addActionListener(e -> {
            runBtn.setEnabled(false); runBtn.setText("Checking...");
            details.setText("");
            new SwingWorker<Boolean, Void>() {
                @Override protected Boolean doInBackground() { return blockchain.isChainValid(); }
                @Override protected void done() {
                    try {
                        boolean valid = get();
                        refreshStatus();
                        int size = blockchain.getSize();
                        if (valid) {
                            resultLbl.setText("✅  BLOCKCHAIN IS VALID");
                            resultLbl.setForeground(GREEN_OK);
                            details.setText("All " + size + " blocks passed hash integrity (SHA-256 recalculation)\n"
                                + "and chain linkage (previousHash matching) checks.\n"
                                + "No tampering has been detected.");
                        } else {
                            resultLbl.setText("❌  INTEGRITY COMPROMISED");
                            resultLbl.setForeground(Color.RED);
                            details.setText("One or more blocks FAILED validation.\n"
                                + "See the System Log panel at the bottom for full details.");
                        }
                    } catch (Exception ex) {
                        resultLbl.setText("Error during validation.");
                        resultLbl.setForeground(Color.RED);
                    }
                    runBtn.setEnabled(true); runBtn.setText("▶   Run Integrity Check");
                }
            }.execute();
        });

        content.add(desc);
        content.add(runBtn);
        content.add(resultLbl);
        content.add(detailScroll);
        content.add(Box.createVerticalGlue());

        JPanel card = buildCard("Integrity Check");
        card.add(content, BorderLayout.CENTER);
        p.add(card, BorderLayout.CENTER);
        return p;
    }

    // =========================================================================
    // PANEL — TAMPERING DEMO
    // =========================================================================

    private JPanel buildDemo() {
        JPanel p = panelBase();
        p.add(pageTitle("⚠  Tampering Attack Demo",
            "Educational demonstration — shows exactly why blockchain is tamper-evident"), BorderLayout.NORTH);

        // Yellow warning bar
        JPanel warnBar = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
        warnBar.setBackground(new Color(0xFFF3CD));
        warnBar.setBorder(BorderFactory.createLineBorder(new Color(0xFFD700), 1));
        JLabel warnLbl = new JLabel(
            "⚠  This injects a fake hash using Java Reflection — modifies in-memory state only. "
            + "Restart the app to restore a clean chain.");
        warnLbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
        warnLbl.setForeground(new Color(0x856404));
        warnBar.add(warnLbl);

        JPanel content = new JPanel();
        content.setOpaque(false);
        content.setLayout(new BoxLayout(content, BoxLayout.Y_AXIS));
        content.setBorder(BorderFactory.createEmptyBorder(8, 20, 15, 20));

        JLabel desc = new JLabel("<html>"
            + "This demo uses Java <b>Reflection</b> to forcibly write a fake hash into the last block,<br>"
            + "bypassing the normal public API — simulating an attacker directly modifying stored data.<br><br>"
            + "After injection, <code>isChainValid()</code> is called. It detects the attack because:<br>"
            + "&nbsp;&nbsp;• The fake hash ≠ <b>SHA-256(block_data)</b> recalculated from actual fields.<br>"
            + "&nbsp;&nbsp;• The NEXT block's <code>previousHash</code> still holds the <i>original</i> real hash."
            + "</html>");
        desc.setFont(F_BODY);
        desc.setForeground(TEXT_DARK);
        desc.setAlignmentX(LEFT_ALIGNMENT);
        desc.setBorder(BorderFactory.createEmptyBorder(0, 0, 18, 0));

        JButton demoBtn = dangerBtn("⚡   Execute Tampering Demo");
        demoBtn.setAlignmentX(LEFT_ALIGNMENT);

        JLabel resultLbl = new JLabel(" ");
        resultLbl.setFont(new Font("Segoe UI", Font.BOLD, 16));
        resultLbl.setAlignmentX(LEFT_ALIGNMENT);
        resultLbl.setBorder(BorderFactory.createEmptyBorder(12, 0, 12, 0));

        JTextArea output = new JTextArea(9, 50);
        output.setFont(F_MONO);
        output.setEditable(false);
        output.setBackground(new Color(0xF8F8F8));
        output.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        JScrollPane outScroll = new JScrollPane(output);
        outScroll.setAlignmentX(LEFT_ALIGNMENT);
        outScroll.setBorder(BorderFactory.createLineBorder(BORDER_CLR));

        demoBtn.addActionListener(e -> {
            List<Block> chain = blockchain.getChain();
            if (chain.size() < 2) {
                output.setText("Please register at least one product first (Register Product panel).");
                resultLbl.setText("Not enough blocks."); resultLbl.setForeground(TEXT_MUTED); return;
            }
            Block target = chain.get(chain.size() - 1);
            StringBuilder sb = new StringBuilder();
            sb.append("=== TARGET BLOCK ===\n");
            sb.append("Index      : ").append(target.getIndex()).append("\n");
            sb.append("Product ID : ").append(target.getTransaction().getProductId()).append("\n");
            sb.append("Real Hash  : ").append(target.getHash()).append("\n\n");

            sb.append("[Step 1] Chain validity BEFORE tampering...\n");
            boolean before = blockchain.isChainValid();
            sb.append("Result : ").append(before ? "VALID ✓" : "INVALID ✗").append("\n\n");

            sb.append("[Step 2] Injecting fake all-zeros hash via Java Reflection...\n");
            try {
                java.lang.reflect.Field f = Block.class.getDeclaredField("hash");
                f.setAccessible(true);
                String fake = "0".repeat(64);
                f.set(target, fake);
                sb.append("Injected   : ").append(fake).append("\n\n");
            } catch (Exception ex) {
                sb.append("Reflection error: ").append(ex.getMessage()).append("\n");
            }

            sb.append("[Step 3] Chain validity AFTER tampering...\n");
            boolean after = blockchain.isChainValid();
            sb.append("Result : ").append(after ? "VALID ✓ (Unexpected!)" : "INVALID ✗  ← TAMPER DETECTED!").append("\n\n");

            if (!after) {
                sb.append("=== CONCLUSION ===\n");
                sb.append("Blockchain successfully detected the tampered hash.\n");
                sb.append("The all-zeros hash does not match SHA-256(block_fields),\n");
                sb.append("and the downstream block's previousHash link is now broken.\n");
                sb.append("Every attempt to silently alter data is cryptographically exposed.");
                resultLbl.setText("✅  Tamper DETECTED — chain integrity compromised (as expected)");
                resultLbl.setForeground(GREEN_OK);
            } else {
                resultLbl.setText("⚠  Tamper was NOT detected — unexpected result.");
                resultLbl.setForeground(Color.RED);
            }

            output.setText(sb.toString());
            appendLog("[DEMO] " + (after ? "NOT detected" : "Tamper detected") + " — see Demo panel output.");
            refreshStatus();
        });

        content.add(desc);
        content.add(demoBtn);
        content.add(resultLbl);
        content.add(outScroll);
        content.add(Box.createVerticalGlue());

        JPanel cardWrapper = new JPanel(new BorderLayout(0, 10));
        cardWrapper.setOpaque(false);
        cardWrapper.add(warnBar, BorderLayout.NORTH);
        JPanel card = buildCard("Demonstration");
        card.add(content, BorderLayout.CENTER);
        cardWrapper.add(card, BorderLayout.CENTER);

        p.add(cardWrapper, BorderLayout.CENTER);
        return p;
    }

    // =========================================================================
    // LOG PANEL (bottom dark console)
    // =========================================================================

    private JPanel buildLogPanel() {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBackground(LOG_BG);
        panel.setPreferredSize(new Dimension(0, 130));
        panel.setBorder(BorderFactory.createMatteBorder(3, 0, 0, 0, RED_PRIMARY));

        JLabel title = new JLabel("   SYSTEM LOG  —  live mining & validation output");
        title.setFont(new Font("Consolas", Font.BOLD, 11));
        title.setForeground(new Color(0xE05050));
        title.setBackground(new Color(0x141414));
        title.setOpaque(true);
        title.setBorder(BorderFactory.createEmptyBorder(4, 5, 4, 5));

        logArea = new JTextArea();
        logArea.setFont(F_MONO);
        logArea.setBackground(LOG_BG);
        logArea.setForeground(LOG_FG);
        logArea.setEditable(false);
        logArea.setCaretColor(WHITE);
        logArea.setBorder(BorderFactory.createEmptyBorder(4, 8, 4, 8));

        JScrollPane scroll = new JScrollPane(logArea);
        scroll.setBorder(null);
        scroll.setBackground(LOG_BG);

        panel.add(title,  BorderLayout.NORTH);
        panel.add(scroll, BorderLayout.CENTER);
        return panel;
    }

    // =========================================================================
    // HELPER — redirect System.out to the log panel
    // =========================================================================

    /**
     * Replaces System.out with a custom PrintStream that appends every line
     * to the on-screen logArea via SwingUtilities.invokeLater().
     *
     * This means ALL blockchain console output (mining progress, validation
     * details) automatically appears in the dark log panel at the bottom.
     * SwingUtilities.invokeLater() ensures thread safety — logArea is only
     * touched from the EDT even though mining runs on a SwingWorker thread.
     */
    private void redirectSystemOut() {
        PrintStream guiStream = new PrintStream(new OutputStream() {
            private final StringBuilder buf = new StringBuilder();
            @Override public void write(int b) {
                char c = (char) b;
                buf.append(c);
                if (c == '\n') {
                    String line = buf.toString(); buf.setLength(0);
                    SwingUtilities.invokeLater(() -> appendLog(line));
                }
            }
            @Override public void write(byte[] bytes, int off, int len) {
                SwingUtilities.invokeLater(() -> appendLog(new String(bytes, off, len)));
            }
        }, true);
        System.setOut(guiStream);
    }

    private void appendLog(String text) {
        if (logArea == null) return;
        logArea.append(text);
        logArea.setCaretPosition(logArea.getDocument().getLength());
    }

    private void refreshStatus() {
        if (chainStatusLabel != null)
            chainStatusLabel.setText("Chain: " + blockchain.getSize() + " block(s) | VALID");
    }

    // =========================================================================
    // COMPONENT FACTORY HELPERS
    // =========================================================================

    /** Creates a base content JPanel (outermost container for each card page). */
    private JPanel panelBase() {
        JPanel p = new JPanel(new BorderLayout(0, 18));
        p.setBackground(OFF_WHITE);
        p.setBorder(BorderFactory.createEmptyBorder(25, 28, 25, 28));
        return p;
    }

    /**
     * Creates a white card panel with a red accent bar + bold title at the top.
     * Returns the OUTER card panel. Callers add their content panel to
     * card.add(contentPanel, BorderLayout.CENTER).
     */
    private JPanel buildCard(String title) {
        JPanel card = new JPanel(new BorderLayout(0, 0));
        card.setBackground(WHITE);
        card.setBorder(BorderFactory.createLineBorder(BORDER_CLR, 1));

        if (title != null && !title.isBlank()) {
            JPanel accent = new JPanel();
            accent.setBackground(RED_PRIMARY);
            accent.setPreferredSize(new Dimension(5, 0));

            JLabel lbl = new JLabel(title);
            lbl.setFont(F_HEAD);
            lbl.setForeground(TEXT_DARK);
            lbl.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 0));

            JPanel titleBar = new JPanel(new BorderLayout());
            titleBar.setBackground(WHITE);
            titleBar.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER_CLR),
                BorderFactory.createEmptyBorder(14, 16, 14, 16)
            ));
            titleBar.add(accent, BorderLayout.WEST);
            titleBar.add(lbl,    BorderLayout.CENTER);
            card.add(titleBar, BorderLayout.NORTH);
        }
        return card;
    }

    /** Two-line page title (large red heading + muted subtitle + divider). */
    private JPanel pageTitle(String title, String subtitle) {
        JPanel panel = new JPanel();
        panel.setOpaque(false);
        panel.setLayout(new BoxLayout(panel, BoxLayout.Y_AXIS));
        panel.setBorder(BorderFactory.createEmptyBorder(0, 0, 12, 0));

        JLabel t = new JLabel(title);
        t.setFont(new Font("Segoe UI", Font.BOLD, 24));
        t.setForeground(RED_PRIMARY);
        t.setAlignmentX(LEFT_ALIGNMENT);

        JSeparator sep = new JSeparator();
        sep.setForeground(RED_PRIMARY);
        sep.setMaximumSize(new Dimension(Integer.MAX_VALUE, 2));
        sep.setAlignmentX(LEFT_ALIGNMENT);

        JLabel s = new JLabel(subtitle);
        s.setFont(F_SMALL);
        s.setForeground(TEXT_MUTED);
        s.setAlignmentX(LEFT_ALIGNMENT);
        s.setBorder(BorderFactory.createEmptyBorder(5, 0, 0, 0));

        panel.add(t); panel.add(sep); panel.add(s);
        return panel;
    }

    /** Styled JTextField with placeholder text. */
    private JTextField styledField(String placeholder) {
        JTextField f = new JTextField();
        f.setFont(F_BODY);
        f.putClientProperty(PHKEY, placeholder);
        f.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER_CLR),
            BorderFactory.createEmptyBorder(6, 9, 6, 9)
        ));
        f.setText(placeholder); f.setForeground(Color.LIGHT_GRAY);
        f.addFocusListener(new FocusAdapter() {
            @Override public void focusGained(FocusEvent e) {
                if (f.getText().equals(placeholder)) { f.setText(""); f.setForeground(TEXT_DARK); }
            }
            @Override public void focusLost(FocusEvent e) {
                if (f.getText().isEmpty())            { f.setText(placeholder); f.setForeground(Color.LIGHT_GRAY); }
            }
        });
        return f;
    }

    /** Clears a placeholder-enabled field back to its placeholder state. */
    private void clearField(JTextField f) {
        String ph = (String) f.getClientProperty(PHKEY);
        if (ph != null) { f.setText(ph); f.setForeground(Color.LIGHT_GRAY); }
        else              { f.setText(""); }
    }

    /** Returns the real text from a placeholder-enabled field (empty string if placeholder showing). */
    private String fieldVal(JTextField f) {
        String ph   = (String) f.getClientProperty(PHKEY);
        String text = f.getText().trim();
        return (ph != null && text.equals(ph)) ? "" : text;
    }

    private void styleTextArea(JTextArea a) {
        a.setFont(F_BODY);
        a.setLineWrap(true); a.setWrapStyleWord(true);
        a.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(BORDER_CLR),
            BorderFactory.createEmptyBorder(6, 9, 6, 9)
        ));
    }

    private JScrollPane scrollWrap(JTextArea a) {
        JScrollPane sp = new JScrollPane(a);
        sp.setBorder(BorderFactory.createLineBorder(BORDER_CLR));
        return sp;
    }

    private GridBagConstraints formGbc() {
        GridBagConstraints g = new GridBagConstraints();
        g.fill    = GridBagConstraints.HORIZONTAL;
        g.insets  = new Insets(8, 5, 8, 5);
        g.gridwidth = 1;
        return g;
    }

    private JLabel formLabel(String text) {
        JLabel l = new JLabel(text);
        l.setFont(F_LABEL); l.setForeground(TEXT_DARK);
        l.setPreferredSize(new Dimension(200, 30));
        return l;
    }

    // -------------------------------------------------------------------------
    // BUTTON FACTORY
    // -------------------------------------------------------------------------

    private JButton primaryBtn(String text) {
        JButton b = new JButton(text);
        b.setFont(new Font("Segoe UI", Font.BOLD, 13));
        b.setBackground(RED_PRIMARY); b.setForeground(WHITE);
        b.setOpaque(true); b.setBorderPainted(false); b.setFocusPainted(false);
        b.setBorder(BorderFactory.createEmptyBorder(10, 22, 10, 22));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        hover(b, RED_PRIMARY, RED_HOVER);
        return b;
    }

    private JButton secondaryBtn(String text) {
        JButton b = new JButton(text);
        b.setFont(new Font("Segoe UI", Font.BOLD, 13));
        b.setBackground(WHITE); b.setForeground(RED_PRIMARY);
        b.setOpaque(true); b.setFocusPainted(false);
        b.setBorder(BorderFactory.createCompoundBorder(
            BorderFactory.createLineBorder(RED_PRIMARY, 1),
            BorderFactory.createEmptyBorder(9, 20, 9, 20)
        ));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        hover(b, WHITE, RED_LIGHT);
        return b;
    }

    private JButton dangerBtn(String text) {
        JButton b = new JButton(text);
        b.setFont(new Font("Segoe UI", Font.BOLD, 13));
        b.setBackground(RED_HOVER); b.setForeground(WHITE);
        b.setOpaque(true); b.setBorderPainted(false); b.setFocusPainted(false);
        b.setBorder(BorderFactory.createEmptyBorder(10, 22, 10, 22));
        b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        hover(b, RED_HOVER, RED_PRIMARY);
        return b;
    }

    private void hover(JButton b, Color normal, Color h) {
        b.addMouseListener(new MouseAdapter() {
            @Override public void mouseEntered(MouseEvent e) { if (b.isEnabled()) b.setBackground(h); }
            @Override public void mouseExited (MouseEvent e) { b.setBackground(normal); }
        });
    }

    // -------------------------------------------------------------------------
    // ICON HELPER (Swing UIManager icon library)
    // -------------------------------------------------------------------------

    private Icon uiIcon(String key, int size) {
        Icon src = UIManager.getIcon(key);
        if (src == null) {
            src = UIManager.getIcon("OptionPane.informationIcon");
        }
        if (src == null) {
            return null;
        }

        int w = Math.max(1, src.getIconWidth());
        int h = Math.max(1, src.getIconHeight());
        BufferedImage original = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = original.createGraphics();
        src.paintIcon(null, g, 0, 0);
        g.dispose();

        Image scaled = original.getScaledInstance(size, size, Image.SCALE_SMOOTH);
        return new ImageIcon(scaled);
    }

    // -------------------------------------------------------------------------
    // TABLE STYLING
    // -------------------------------------------------------------------------

    private void styleTable(JTable t) {
        t.setFont(F_SMALL);
        t.setRowHeight(32);
        t.setGridColor(new Color(0xECECEC));
        t.setSelectionBackground(RED_LIGHT);
        t.setSelectionForeground(TEXT_DARK);
        t.setShowVerticalLines(true);
        t.setFillsViewportHeight(true);
        t.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        t.setIntercellSpacing(new Dimension(0, 0));

        // Red header
        JTableHeader h = t.getTableHeader();
        h.setFont(new Font("Segoe UI", Font.BOLD, 12));
        h.setPreferredSize(new Dimension(0, 36));
        h.setDefaultRenderer(new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(
                    JTable tbl, Object val, boolean sel, boolean foc, int row, int col) {
                JLabel lbl = (JLabel) super.getTableCellRendererComponent(tbl, val, sel, foc, row, col);
                lbl.setBackground(RED_PRIMARY);
                lbl.setForeground(WHITE);
                lbl.setFont(new Font("Segoe UI", Font.BOLD, 12));
                lbl.setOpaque(true);
                lbl.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 0, 1, RED_HOVER),
                    BorderFactory.createEmptyBorder(0, 8, 0, 8)
                ));
                return lbl;
            }
        });

        // Alternating row colours
        t.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override public Component getTableCellRendererComponent(
                    JTable tbl, Object val, boolean sel, boolean foc, int row, int col) {
                super.getTableCellRendererComponent(tbl, val, sel, foc, row, col);
                setBorder(BorderFactory.createEmptyBorder(0, 8, 0, 8));
                if (!sel) {
                    setBackground(row % 2 == 0 ? WHITE : RED_LIGHT);
                    setForeground(TEXT_DARK);
                }
                return this;
            }
        });
    }

    // -------------------------------------------------------------------------
    // DIALOGS
    // -------------------------------------------------------------------------

    private void ok(Component parent, String msg) {
        JOptionPane.showMessageDialog(parent, msg, "Success",
            JOptionPane.INFORMATION_MESSAGE);
    }

    private void err(Component parent, String msg) {
        JOptionPane.showMessageDialog(parent, msg, "Validation Error",
            JOptionPane.ERROR_MESSAGE);
    }
}
