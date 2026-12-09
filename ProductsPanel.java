package dailynest;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.TreeSet;

/** Product management (add / edit / delete / restock) and inventory status. */
class ProductsPanel extends JPanel implements Refreshable {
    private final DataStore store;
    private final User admin;
    private final DefaultTableModel model = Theme.model("Code", "Product", "Category", "Price", "Stock", "Status");
    private final JTable table = Theme.table(model, 3, 4);
    private final JTextField search = Theme.style(new JTextField());
    private final JLabel count = Theme.label(" ", Theme.SMALL, Theme.MUTED);
    private List<Product> shown = new ArrayList<>();

    ProductsPanel(DataStore store, User admin) {
        super(new BorderLayout(0, 14));
        this.store = store;
        this.admin = admin;
        setOpaque(false);

        JButton add = Theme.button("+ Add Product", Theme.PRIMARY);
        JButton edit = Theme.outline("Edit", Theme.PRIMARY);
        JButton restock = Theme.outline("Restock", Theme.SUCCESS);
        JButton delete = Theme.outline("Delete", Theme.DANGER);
        add.addActionListener(e -> form(null));
        edit.addActionListener(e -> editSelected());
        restock.addActionListener(e -> restockSelected());
        delete.addActionListener(e -> deleteSelected());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(restock);
        buttons.add(edit);
        buttons.add(delete);
        buttons.add(add);

        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(Theme.label("Products & Inventory", Theme.H1, Theme.TEXT), BorderLayout.WEST);
        head.add(buttons, BorderLayout.EAST);

        JPanel bar = new JPanel(new BorderLayout(12, 0));
        bar.setOpaque(false);
        search.setPreferredSize(new Dimension(320, 38));
        search.setToolTipText("Search by code, name or category");
        JPanel sp = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        sp.setOpaque(false);
        sp.add(search);
        bar.add(sp, BorderLayout.WEST);
        bar.add(count, BorderLayout.EAST);

        JPanel top = new JPanel(new BorderLayout(0, 12));
        top.setOpaque(false);
        top.add(head, BorderLayout.NORTH);
        top.add(bar, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);

        Theme.sizeColumns(table, 110, 260, 140, 100, 80, 120);
        add(Theme.scroll(table), BorderLayout.CENTER);

        search.getDocument().addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) { refresh(); }
            public void removeUpdate(DocumentEvent e) { refresh(); }
            public void changedUpdate(DocumentEvent e) { refresh(); }
        });
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2) editSelected();
            }
        });
    }

    @Override
    public void refresh() {
        String q = search.getText().trim().toLowerCase();
        shown = new ArrayList<>();
        model.setRowCount(0);
        int low = 0;
        for (Product p : store.products()) {
            if (!q.isEmpty() && !(p.name.toLowerCase().contains(q) || p.code.toLowerCase().contains(q)
                    || p.category.toLowerCase().contains(q))) continue;
            shown.add(p);
            if (p.stock <= Product.LOW_STOCK) low++;
            model.addRow(new Object[]{p.code, p.name, p.category, Theme.peso(p.price), p.stock, p.status()});
        }
        count.setText(shown.size() + " product(s)  •  " + low + " need restocking");
    }

    private Product selected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a product first.", "Products", JOptionPane.INFORMATION_MESSAGE);
            return null;
        }
        return shown.get(row);
    }

    private void editSelected() {
        Product p = selected();
        if (p != null) form(p);
    }

    private void restockSelected() {
        Product p = selected();
        if (p == null) return;
        String in = JOptionPane.showInputDialog(this, "Add how many units to \"" + p.name + "\"? (current stock: " + p.stock + ")",
                "Restock", JOptionPane.PLAIN_MESSAGE);
        if (in == null) return;
        try {
            store.restock(admin, p.id, Integer.parseInt(in.trim()));
            refresh();
        } catch (NumberFormatException ex) {
            error("Enter a whole number.");
        } catch (IllegalArgumentException ex) {
            error(ex.getMessage());
        }
    }

    private void deleteSelected() {
        Product p = selected();
        if (p == null) return;
        if (JOptionPane.showConfirmDialog(this, "Delete \"" + p.name + "\"? Past sales keep their records.",
                "Delete product", JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) == JOptionPane.YES_OPTION) {
            store.deleteProduct(admin, p.id);
            refresh();
        }
    }

    private void form(Product existing) {
        JTextField code = Theme.style(new JTextField(existing == null ? "" : existing.code, 18));
        JTextField name = Theme.style(new JTextField(existing == null ? "" : existing.name, 18));
        TreeSet<String> cats = new TreeSet<>(List.of("Beverages", "Snacks", "Food", "Grocery", "Household", "Personal Care"));
        for (Product p : store.products()) cats.add(p.category);
        JComboBox<String> cat = new JComboBox<>(cats.toArray(new String[0]));
        cat.setEditable(true);
        cat.setSelectedItem(existing == null ? "Grocery" : existing.category);
        JTextField price = Theme.style(new JTextField(existing == null ? "" : String.valueOf(existing.price), 18));
        JTextField stock = Theme.style(new JTextField(existing == null ? "0" : String.valueOf(existing.stock), 18));

        JPanel p = new JPanel(new GridLayout(0, 2, 10, 10));
        p.add(new JLabel("Product code"));
        p.add(code);
        p.add(new JLabel("Product name"));
        p.add(name);
        p.add(new JLabel("Category"));
        p.add(cat);
        p.add(new JLabel("Price (₱)"));
        p.add(price);
        p.add(new JLabel("Quantity in stock"));
        p.add(stock);

        while (true) {
            int r = JOptionPane.showConfirmDialog(this, p, existing == null ? "Add Product" : "Edit Product",
                    JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
            if (r != JOptionPane.OK_OPTION) return;
            try {
                double pr = Double.parseDouble(price.getText().trim());
                int st = Integer.parseInt(stock.getText().trim());
                String c = String.valueOf(cat.getSelectedItem());
                if (existing == null) store.addProduct(admin, code.getText(), name.getText(), c, pr, st);
                else store.updateProduct(admin, existing.id, code.getText(), name.getText(), c, pr, st);
                refresh();
                return;
            } catch (NumberFormatException ex) {
                error("Price must be a number and quantity a whole number.");
            } catch (IllegalArgumentException ex) {
                error(ex.getMessage());
            }
        }
    }

    private void error(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Products", JOptionPane.WARNING_MESSAGE);
    }
}
