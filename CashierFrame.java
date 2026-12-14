package dailynest;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** Cashier workspace: take a sale, apply discounts, accept payment, print receipt. */
public class CashierFrame extends JFrame {
    private static final String[] DISCOUNT_LABELS = {"No discount", "Senior / PWD", "Promo", "Custom"};
    private static final double[] DISCOUNT_PCTS = {0, 20, 10, 0};

    private final DataStore store;
    private final User user;

    // catalog
    private final DefaultTableModel catalogModel = Theme.model("Code", "Product", "Price", "Stock");
    private final JTable catalogTable = Theme.table(catalogModel, 2, 3);
    private final JTextField search = Theme.style(new JTextField());
    private final JSpinner qtySpinner = new JSpinner(new SpinnerNumberModel(1, 1, 999, 1));
    private List<Product> shown = new ArrayList<>();

    // cart
    private final List<SaleItem> cart = new ArrayList<>();
    private final DefaultTableModel cartModel = Theme.model("Item", "Price", "Qty", "Total");
    private final JTable cartTable = Theme.table(cartModel, 1, 2, 3);
    private final JTextField customer = Theme.style(new JTextField());
    private final JComboBox<String> discountBox = new JComboBox<>(new String[]{
            "No discount (0%)", "Senior / PWD (20%)", "Promo (10%)", "Custom %…"});
    private final JComboBox<String> methodBox = new JComboBox<>(new String[]{"Cash", "GCash", "Card"});
    private final JTextField payField = Theme.style(new JTextField());
    private final JLabel lblSub = Theme.label("₱0.00", Theme.BASE, Theme.TEXT);
    private final JLabel lblDisc = Theme.label("-₱0.00", Theme.BASE, Theme.DANGER);
    private final JLabel lblTotal = Theme.label("₱0.00", Theme.BIG, Theme.PRIMARY);
    private final JLabel lblChange = Theme.label("₱0.00", Theme.H2, Theme.SUCCESS);
    private final JButton checkout = Theme.button("Complete Sale  (F9)", Theme.SUCCESS);
    private double discPct = 0;
    private String discLabel = "None";

    // my transactions
    private final DefaultTableModel txModel = Theme.model("Receipt", "Time", "Customer", "Items", "Total", "Paid", "Change");
    private final JTable txTable = Theme.table(txModel, 4, 5, 6);
    private final JLabel txSummary = Theme.label(" ", Theme.H2, Theme.TEXT);
    private List<Sale> myToday = new ArrayList<>();

    public CashierFrame(DataStore store, User user) {
        super("DailyNest – Cashier");
        this.store = store;
        this.user = user;
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(Theme.BOLD);
        tabs.addTab("New Sale", salePanel());
        tabs.addTab("My Transactions Today", transactionsPanel());
        tabs.addChangeListener(e -> {
            if (tabs.getSelectedIndex() == 1) refreshTransactions();
        });

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.BG);
        root.add(header(), BorderLayout.NORTH);
        root.add(tabs, BorderLayout.CENTER);
        setContentPane(root);

        // F9 = complete sale
        getRootPane().getInputMap(JComponent.WHEN_IN_FOCUSED_WINDOW).put(KeyStroke.getKeyStroke("F9"), "pay");
        getRootPane().getActionMap().put("pay", new AbstractAction() {
            @Override
            public void actionPerformed(java.awt.event.ActionEvent e) {
                doCheckout();
            }
        });

        refreshCatalog();
        recalc();
        setSize(1200, 760);
        setMinimumSize(new Dimension(1050, 650));
        setLocationRelativeTo(null);
    }

    // ------------------------------------------------------------------ header

    private JPanel header() {
        JPanel h = new JPanel(new BorderLayout());
        h.setBackground(Theme.SIDEBAR);
        h.setBorder(BorderFactory.createEmptyBorder(12, 20, 12, 20));
        JLabel brand = Theme.label("DailyNest", Theme.H1.deriveFont(22f), Color.WHITE);
        JLabel role = Theme.label("  Cashier Terminal", Theme.BASE, new Color(0xA5B4FC));
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        left.setOpaque(false);
        left.add(brand);
        left.add(role);

        JLabel clock = Theme.label("", Theme.BASE, new Color(0xCBD5E1));
        DateTimeFormatter f = DateTimeFormatter.ofPattern("EEE, MMM d  HH:mm:ss");
        Timer t = new Timer(1000, e -> clock.setText(java.time.LocalDateTime.now().format(f)));
        t.setInitialDelay(0);
        t.start();
        JLabel who = Theme.label(user.fullName, Theme.BOLD, Color.WHITE);
        JButton logout = Theme.outline("Log out", Theme.DANGER);
        logout.addActionListener(e -> logout());

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 18, 0));
        right.setOpaque(false);
        right.add(clock);
        right.add(who);
        right.add(logout);
        h.add(left, BorderLayout.WEST);
        h.add(right, BorderLayout.EAST);
        return h;
    }

    private void logout() {
        if (!cart.isEmpty()
                && JOptionPane.showConfirmDialog(this, "The cart has items that will be discarded. Log out anyway?",
                "Log out", JOptionPane.YES_NO_OPTION) != JOptionPane.YES_OPTION) return;
        dispose();
        new LoginFrame(store).setVisible(true);
    }

    // ------------------------------------------------------------------ sale tab

    private JPanel salePanel() {
        JPanel p = new JPanel(new GridLayout(1, 2, 16, 0));
        p.setBackground(Theme.BG);
        p.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        p.add(catalogCard());
        p.add(cartCard());
        return p;
    }

    private JPanel catalogCard() {
        Theme.RoundPanel c = Theme.card();
        c.setLayout(new BorderLayout(0, 10));
        search.putClientProperty("JTextField.placeholderText", "Search name or scan / type code, then Enter");
        search.setToolTipText("Type a product name to filter, or a product code and press Enter to add it.");

        JPanel top = new JPanel(new BorderLayout(0, 6));
        top.setOpaque(false);
        top.add(Theme.label("Products", Theme.H2, Theme.TEXT), BorderLayout.NORTH);
        top.add(search, BorderLayout.CENTER);
        top.add(Theme.label("Search by name, or type a product code and press Enter. Double-click a row to add it.",
                Theme.SMALL, Theme.MUTED), BorderLayout.SOUTH);
        c.add(top, BorderLayout.NORTH);

        Theme.sizeColumns(catalogTable, 90, 220, 80, 60);
        c.add(Theme.scroll(catalogTable), BorderLayout.CENTER);

        JButton add = Theme.button("Add to cart", Theme.PRIMARY);
        add.addActionListener(e -> addSelected());
        JPanel bottom = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        bottom.setOpaque(false);
        qtySpinner.setPreferredSize(new Dimension(80, 36));
        bottom.add(Theme.label("Qty", Theme.BASE, Theme.MUTED));
        bottom.add(qtySpinner);
        bottom.add(add);
        c.add(bottom, BorderLayout.SOUTH);

        search.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) { refreshCatalog(); }
            @Override
            public void removeUpdate(DocumentEvent e) { refreshCatalog(); }
            @Override
            public void changedUpdate(DocumentEvent e) { refreshCatalog(); }
        });
        search.addActionListener(e -> addFromSearch());
        catalogTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) addSelected();
            }
        });
        return c;
    }

    private JPanel cartCard() {
        Theme.RoundPanel c = Theme.card();
        c.setLayout(new BorderLayout(0, 10));
        c.add(Theme.label("Current Sale", Theme.H2, Theme.TEXT), BorderLayout.NORTH);

        Theme.sizeColumns(cartTable, 200, 80, 50, 90);

        JButton plus = Theme.outline("+", Theme.PRIMARY);
        JButton minus = Theme.outline("−", Theme.PRIMARY);
        JButton remove = Theme.outline("Remove", Theme.DANGER);
        JButton clear = Theme.outline("Clear", Theme.MUTED);
        plus.addActionListener(e -> changeQty(1));
        minus.addActionListener(e -> changeQty(-1));
        remove.addActionListener(e -> removeSelected());
        clear.addActionListener(e -> newSale());
        JPanel cartButtons = new JPanel(new FlowLayout(FlowLayout.LEFT, 8, 0));
        cartButtons.setOpaque(false);
        cartButtons.add(plus);
        cartButtons.add(minus);
        cartButtons.add(remove);
        cartButtons.add(clear);

        JPanel mid = new JPanel(new BorderLayout(0, 8));
        mid.setOpaque(false);
        mid.add(Theme.scroll(cartTable), BorderLayout.CENTER);
        mid.add(cartButtons, BorderLayout.SOUTH);
        c.add(mid, BorderLayout.CENTER);

        // checkout form
        JPanel form = new JPanel(new GridBagLayout());
        form.setOpaque(false);
        GridBagConstraints g = new GridBagConstraints();
        g.insets = new Insets(4, 4, 4, 4);
        g.fill = GridBagConstraints.HORIZONTAL;

        int r = 0;
        addRow(form, g, r++, "Customer (optional)", customer);
        addRow(form, g, r++, "Discount", discountBox);
        addRow(form, g, r++, "Subtotal", lblSub);
        addRow(form, g, r++, "Discount amount", lblDisc);
        addRow(form, g, r++, "TOTAL", lblTotal);
        addRow(form, g, r++, "Payment method", methodBox);

        JPanel payRow = new JPanel(new BorderLayout(6, 0));
        payRow.setOpaque(false);
        payRow.add(payField, BorderLayout.CENTER);
        JPanel quick = new JPanel(new FlowLayout(FlowLayout.LEFT, 4, 0));
        quick.setOpaque(false);
        JButton exact = Theme.outline("Exact", Theme.PRIMARY);
        exact.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
        exact.addActionListener(e -> payField.setText(String.format("%.2f", currentTotal())));
        quick.add(exact);
        for (int amt : new int[]{100, 500, 1000}) {
            JButton b = Theme.outline("" + amt, Theme.PRIMARY);
            b.setBorder(BorderFactory.createEmptyBorder(6, 10, 6, 10));
            b.addActionListener(e -> payField.setText(String.valueOf(amt)));
            quick.add(b);
        }
        payRow.add(quick, BorderLayout.EAST);
        addRow(form, g, r++, "Amount received", payRow);
        addRow(form, g, r++, "CHANGE", lblChange);

        checkout.setFont(Theme.BOLD.deriveFont(16f));
        checkout.setBorder(BorderFactory.createEmptyBorder(13, 18, 13, 18));
        checkout.addActionListener(e -> doCheckout());
        g.gridx = 0;
        g.gridy = r;
        g.gridwidth = 2;
        g.insets = new Insets(10, 4, 0, 4);
        form.add(checkout, g);
        c.add(form, BorderLayout.SOUTH);

        discountBox.addActionListener(e -> onDiscountChanged());
        methodBox.addActionListener(e -> recalc());
        payField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) { updateChange(); }
            @Override
            public void removeUpdate(DocumentEvent e) { updateChange(); }
            @Override
            public void changedUpdate(DocumentEvent e) { updateChange(); }
        });
        return c;
    }

    private static void addRow(JPanel p, GridBagConstraints g, int row, String label, JComponent comp) {
        g.gridy = row;
        g.gridwidth = 1;
        g.gridx = 0;
        g.weightx = 0;
        p.add(Theme.label(label, Theme.BASE, Theme.MUTED), g);
        g.gridx = 1;
        g.weightx = 1;
        p.add(comp, g);
        if (comp instanceof JLabel componentLabel) componentLabel.setHorizontalAlignment(SwingConstants.RIGHT);
    }

    // ------------------------------------------------------------------ catalog logic

    private void refreshCatalog() {
        String q = search.getText().trim().toLowerCase();
        shown = new ArrayList<>();
        catalogModel.setRowCount(0);
        for (Product p : store.products()) {
            if (q.isEmpty() || p.name.toLowerCase().contains(q) || p.code.toLowerCase().contains(q)
                    || p.category.toLowerCase().contains(q)) {
                shown.add(p);
                catalogModel.addRow(new Object[]{p.code, p.name, Theme.peso(p.price), p.stock});
            }
        }
    }

    private void addSelected() {
        int row = catalogTable.getSelectedRow();
        if (row < 0) {
            toast("Select a product first.");
            return;
        }
        addToCart(shown.get(row), (Integer) qtySpinner.getValue());
    }

    private void addFromSearch() {
        String q = search.getText().trim();
        if (q.isEmpty()) return;
        Product match = null;
        for (Product p : shown) if (p.code.equalsIgnoreCase(q)) match = p;
        if (match == null && shown.size() == 1) match = shown.get(0);
        if (match == null) {
            toast("No single product matches \"" + q + "\".");
            return;
        }
        addToCart(match, (Integer) qtySpinner.getValue());
        search.setText("");
        qtySpinner.setValue(1);
    }

    private void addToCart(Product p, int qty) {
        SaleItem existing = null;
        for (SaleItem i : cart) if (i.productId == p.id) existing = i;
        int already = existing == null ? 0 : existing.qty;
        if (p.stock <= 0) {
            toast(p.name + " is out of stock.");
            return;
        }
        if (already + qty > p.stock) {
            toast("Only " + p.stock + " of " + p.name + " in stock (" + already + " already in cart).");
            return;
        }
        if (existing == null) cart.add(new SaleItem(p.id, p.name, p.price, qty));
        else existing.qty += qty;
        qtySpinner.setValue(1);
        refreshCart();
    }

    // ------------------------------------------------------------------ cart logic

    private void refreshCart() {
        int sel = cartTable.getSelectedRow();
        cartModel.setRowCount(0);
        for (SaleItem i : cart) cartModel.addRow(new Object[]{i.name, Theme.peso(i.unitPrice), i.qty, Theme.peso(i.lineTotal())});
        if (sel >= 0 && sel < cart.size()) cartTable.setRowSelectionInterval(sel, sel);
        recalc();
    }

    private void changeQty(int delta) {
        int row = cartTable.getSelectedRow();
        if (row < 0) {
            toast("Select an item in the cart.");
            return;
        }
        SaleItem i = cart.get(row);
        int stock = 0;
        for (Product p : store.products()) if (p.id == i.productId) stock = p.stock;
        int nq = i.qty + delta;
        if (nq <= 0) {
            cart.remove(row);
        } else if (nq > stock) {
            toast("Only " + stock + " in stock.");
            return;
        } else {
            i.qty = nq;
        }
        refreshCart();
    }

    private void removeSelected() {
        int row = cartTable.getSelectedRow();
        if (row < 0) {
            toast("Select an item in the cart.");
            return;
        }
        cart.remove(row);
        refreshCart();
    }

    private void newSale() {
        cart.clear();
        customer.setText("");
        payField.setText("");
        discountBox.setSelectedIndex(0);
        methodBox.setSelectedIndex(0);
        discPct = 0;
        discLabel = "None";
        refreshCart();
        refreshCatalog();
    }

    private void onDiscountChanged() {
        int i = discountBox.getSelectedIndex();
        if (i == 3) {
            String in = JOptionPane.showInputDialog(this, "Enter discount percentage (0 – 100):", "Custom discount",
                    JOptionPane.PLAIN_MESSAGE);
            try {
                double v = Double.parseDouble(in == null ? "" : in.trim());
                if (!Double.isFinite(v) || v < 0 || v > 100) throw new NumberFormatException();
                discPct = v;
                discLabel = "Custom " + trim(v) + "%";
            } catch (NumberFormatException ex) {
                discountBox.setSelectedIndex(0);
                return;
            }
        } else {
            discPct = DISCOUNT_PCTS[i];
            discLabel = i == 0 ? "None" : DISCOUNT_LABELS[i] + " " + trim(discPct) + "%";
        }
        recalc();
    }

    private static String trim(double v) {
        return v == Math.rint(v) ? String.valueOf((long) v) : String.valueOf(v);
    }

    private double subtotal() {
        java.math.BigDecimal total = java.math.BigDecimal.ZERO.setScale(2);
        for (SaleItem item : cart)
            total = total.add(Money.multiply(item.unitPrice, item.qty));
        return total.doubleValue();
    }

    private double discountAmount() {
        return Money.percent(java.math.BigDecimal.valueOf(subtotal()), discPct).doubleValue();
    }

    private double currentTotal() {
        return java.math.BigDecimal.valueOf(subtotal())
                .subtract(java.math.BigDecimal.valueOf(discountAmount()))
                .setScale(2, java.math.RoundingMode.HALF_UP).doubleValue();
    }

    private boolean isCash() {
        return "Cash".equals(methodBox.getSelectedItem());
    }

    private void recalc() {
        lblSub.setText(Theme.peso(subtotal()));
        lblDisc.setText("-" + Theme.peso(discountAmount()));
        lblTotal.setText(Theme.peso(currentTotal()));
        payField.setEnabled(isCash());
        if (!isCash()) payField.setText(String.format("%.2f", currentTotal()));
        updateChange();
        checkout.setEnabled(!cart.isEmpty());
    }

    private void updateChange() {
        double pay = parsePayment();
        double change = pay - currentTotal();
        if (!Double.isFinite(pay) || change < 0 || cart.isEmpty()) {
            lblChange.setText("₱0.00");
            lblChange.setForeground(Theme.MUTED);
        } else {
            lblChange.setText(Theme.peso(change));
            lblChange.setForeground(Theme.SUCCESS);
        }
    }

    private double parsePayment() {
        try {
            return Double.parseDouble(payField.getText().trim().replace(",", ""));
        } catch (NumberFormatException e) {
            return Double.NaN;
        }
    }

    private void doCheckout() {
        if (cart.isEmpty()) return;
        double pay = isCash() ? parsePayment() : currentTotal();
        if (!Double.isFinite(pay) || pay < 0) {
            toast("Enter the amount received.");
            payField.requestFocusInWindow();
            return;
        }
        try {
            Sale s = store.checkout(user, customer.getText(), new ArrayList<>(cart), discLabel, discPct,
                    (String) methodBox.getSelectedItem(), pay);
            newSale();
            new ReceiptDialog(this, s).setVisible(true);
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Cannot complete sale", JOptionPane.WARNING_MESSAGE);
            refreshCatalog();
        }
    }

    private void toast(String msg) {
        JOptionPane.showMessageDialog(this, msg, "DailyNest", JOptionPane.INFORMATION_MESSAGE);
    }

    // ------------------------------------------------------------------ transactions tab

    private JPanel transactionsPanel() {
        JPanel p = new JPanel(new BorderLayout(0, 12));
        p.setBackground(Theme.BG);
        p.setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        Theme.RoundPanel c = Theme.card();
        c.setLayout(new BorderLayout(0, 10));
        c.add(txSummary, BorderLayout.NORTH);
        Theme.sizeColumns(txTable, 100, 80, 150, 300, 100, 100, 100);
        c.add(Theme.scroll(txTable), BorderLayout.CENTER);
        c.add(Theme.label("Double-click a transaction to view or reprint its receipt.", Theme.SMALL, Theme.MUTED),
                BorderLayout.SOUTH);
        txTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int row = txTable.getSelectedRow();
                if (e.getClickCount() == 2 && row >= 0) new ReceiptDialog(CashierFrame.this, myToday.get(row)).setVisible(true);
            }
        });
        p.add(c, BorderLayout.CENTER);
        return p;
    }

    private void refreshTransactions() {
        LocalDate today = LocalDate.now();
        myToday = new ArrayList<>();
        for (Sale s : store.salesBetween(today.atStartOfDay(), today.plusDays(1).atStartOfDay()))
            if (s.cashierId == user.id) myToday.add(s);
        txModel.setRowCount(0);
        double total = 0;
        for (Sale s : myToday) {
            total += s.total;
            txModel.addRow(new Object[]{s.receiptNo(), s.time.toLocalTime(), s.customer, s.itemsSummary(),
                    Theme.peso(s.total), Theme.peso(s.payment), Theme.peso(s.change)});
        }
        txSummary.setText(myToday.size() + " transaction(s) today  •  " + Theme.peso(total));
    }
}
