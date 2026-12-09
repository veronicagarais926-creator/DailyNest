package dailynest;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;

/** Admin-only account management: create cashier/admin accounts, reset passwords, enable/disable. */
class UsersPanel extends JPanel implements Refreshable {
    private final DataStore store;
    private final User me;
    private final DefaultTableModel model = Theme.model("Username", "Full name", "Role", "Status");
    private final JTable table = Theme.table(model);
    private List<User> shown = new ArrayList<>();

    UsersPanel(DataStore store, User me) {
        super(new BorderLayout(0, 14));
        this.store = store;
        this.me = me;
        setOpaque(false);

        JButton add = Theme.button("+ New Account", Theme.PRIMARY);
        JButton reset = Theme.outline("Reset Password", Theme.PRIMARY);
        JButton toggle = Theme.outline("Enable / Disable", Theme.WARN);
        JButton delete = Theme.outline("Delete", Theme.DANGER);
        add.addActionListener(e -> create());
        reset.addActionListener(e -> resetPw());
        toggle.addActionListener(e -> toggle());
        delete.addActionListener(e -> delete());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        buttons.setOpaque(false);
        buttons.add(reset);
        buttons.add(toggle);
        buttons.add(delete);
        buttons.add(add);

        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(Theme.label("User Accounts", Theme.H1, Theme.TEXT), BorderLayout.WEST);
        head.add(buttons, BorderLayout.EAST);
        add(head, BorderLayout.NORTH);
        Theme.sizeColumns(table, 160, 260, 140, 120);
        add(Theme.scroll(table), BorderLayout.CENTER);
        add(Theme.label("Administrators sign in on the Administrator tab; cashiers sign in on the Cashier tab.",
                Theme.SMALL, Theme.MUTED), BorderLayout.SOUTH);
    }

    @Override
    public void refresh() {
        shown = store.users();
        model.setRowCount(0);
        for (User u : shown)
            model.addRow(new Object[]{u.username, u.fullName, u.roleLabel(), u.active ? "Active" : "Disabled"});
    }

    private User selected() {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select an account first.", "Users", JOptionPane.INFORMATION_MESSAGE);
            return null;
        }
        return shown.get(row);
    }

    private void create() {
        JTextField username = Theme.style(new JTextField(16));
        JTextField full = Theme.style(new JTextField(16));
        JComboBox<String> role = new JComboBox<>(new String[]{"Cashier", "Administrator"});
        JPasswordField pw = Theme.style(new JPasswordField(16));
        JPanel p = new JPanel(new GridLayout(0, 2, 10, 10));
        p.add(new JLabel("Username"));
        p.add(username);
        p.add(new JLabel("Full name"));
        p.add(full);
        p.add(new JLabel("Role"));
        p.add(role);
        p.add(new JLabel("Password (min 6)"));
        p.add(pw);
        while (true) {
            if (JOptionPane.showConfirmDialog(this, p, "New Account", JOptionPane.OK_CANCEL_OPTION,
                    JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return;
            try {
                store.addUser(me, username.getText(), full.getText(),
                        role.getSelectedIndex() == 0 ? User.CASHIER : User.ADMIN, new String(pw.getPassword()));
                refresh();
                return;
            } catch (IllegalArgumentException ex) {
                JOptionPane.showMessageDialog(this, ex.getMessage(), "Users", JOptionPane.WARNING_MESSAGE);
            }
        }
    }

    private void resetPw() {
        User u = selected();
        if (u == null) return;
        JPasswordField pw = Theme.style(new JPasswordField(16));
        JPanel p = new JPanel(new GridLayout(0, 1, 6, 6));
        p.add(new JLabel("New password for " + u.username + " (min 6 characters):"));
        p.add(pw);
        if (JOptionPane.showConfirmDialog(this, p, "Reset Password", JOptionPane.OK_CANCEL_OPTION,
                JOptionPane.PLAIN_MESSAGE) != JOptionPane.OK_OPTION) return;
        try {
            store.resetPassword(me, u.id, new String(pw.getPassword()));
            JOptionPane.showMessageDialog(this, "Password updated.", "Users", JOptionPane.INFORMATION_MESSAGE);
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Users", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void toggle() {
        User u = selected();
        if (u == null) return;
        if (u.id == me.id) {
            JOptionPane.showMessageDialog(this, "You cannot disable your own account.", "Users", JOptionPane.WARNING_MESSAGE);
            return;
        }
        try {
            store.setActive(me, u.id, !u.active);
            refresh();
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Users", JOptionPane.WARNING_MESSAGE);
        }
    }

    private void delete() {
        User u = selected();
        if (u == null) return;
        if (u.id == me.id) {
            JOptionPane.showMessageDialog(this, "You cannot delete your own account.", "Users", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (JOptionPane.showConfirmDialog(this, "Delete account \"" + u.username + "\"?", "Delete account",
                JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) != JOptionPane.YES_OPTION) return;
        try {
            store.deleteUser(me, u.id);
            refresh();
        } catch (IllegalArgumentException ex) {
            JOptionPane.showMessageDialog(this, ex.getMessage(), "Users", JOptionPane.WARNING_MESSAGE);
        }
    }
}
