package dailynest;

import javax.swing.*;
import java.awt.*;

/** Login screen with separate Administrator and Cashier portals. */
public class LoginFrame extends JFrame {
    private final DataStore store;
    private final JToggleButton adminTab = tab("Administrator");
    private final JToggleButton cashierTab = tab("Cashier");
    private final JTextField userField = Theme.style(new JTextField());
    private final JPasswordField passField = Theme.style(new JPasswordField());
    private final JLabel error = Theme.label(" ", Theme.SMALL, Theme.DANGER);
    private final JLabel hint = Theme.label(" ", Theme.SMALL, Theme.MUTED);

    public LoginFrame(DataStore store) {
        super("DailyNest – Sign in");
        this.store = store;
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        JPanel root = new JPanel(new GridLayout(1, 2));
        root.add(brandPanel());
        root.add(formPanel());
        setContentPane(root);
        setSize(900, 560);
        setMinimumSize(new Dimension(820, 520));
        setLocationRelativeTo(null);
        selectRole(true);
    }

    private static JToggleButton tab(String text) {
        return new JToggleButton(text) {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setColor(isSelected() ? Theme.PRIMARY : new Color(0xF1F5F9));
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                g2.dispose();
                super.paintComponent(g);
            }
        };
    }

    private JPanel brandPanel() {
        JPanel p = new JPanel() {
            @Override
            protected void paintComponent(Graphics g) {
                Graphics2D g2 = (Graphics2D) g.create();
                g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g2.setPaint(new GradientPaint(0, 0, new Color(0x4F46E5), getWidth(), getHeight(), new Color(0x0F172A)));
                g2.fillRect(0, 0, getWidth(), getHeight());
                g2.setColor(new Color(255, 255, 255, 25));
                g2.fillOval(-80, getHeight() - 220, 320, 320);
                g2.fillOval(getWidth() - 160, -90, 260, 260);
                g2.dispose();
            }
        };
        p.setLayout(new GridBagLayout());
        JPanel box = new JPanel();
        box.setOpaque(false);
        box.setLayout(new BoxLayout(box, BoxLayout.Y_AXIS));
        JLabel logo = Theme.label("DailyNest", Theme.BASE.deriveFont(Font.BOLD, 40f), Color.WHITE);
        JLabel sub = Theme.label("Mini Convenience Store Cashier System", Theme.BASE.deriveFont(15f), new Color(0xC7D2FE));
        JLabel f1 = Theme.label("•  Fast checkout with automatic totals & change", Theme.BASE, Color.WHITE);
        JLabel f2 = Theme.label("•  Live inventory tracking", Theme.BASE, Color.WHITE);
        JLabel f3 = Theme.label("•  Sales reports & graphs", Theme.BASE, Color.WHITE);
        box.add(logo);
        box.add(Box.createVerticalStrut(6));
        box.add(sub);
        box.add(Box.createVerticalStrut(36));
        box.add(f1);
        box.add(Box.createVerticalStrut(10));
        box.add(f2);
        box.add(Box.createVerticalStrut(10));
        box.add(f3);
        p.add(box);
        return p;
    }

    private JPanel formPanel() {
        JPanel outer = new JPanel(new GridBagLayout());
        outer.setBackground(Color.WHITE);

        JPanel form = new JPanel();
        form.setOpaque(false);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setPreferredSize(new Dimension(340, 400));

        JLabel title = Theme.label("Welcome back", Theme.H1, Theme.TEXT);
        JLabel sub = Theme.label("Choose your portal and sign in", Theme.BASE, Theme.MUTED);

        ButtonGroup bg = new ButtonGroup();
        bg.add(adminTab);
        bg.add(cashierTab);
        for (JToggleButton b : new JToggleButton[]{adminTab, cashierTab}) {
            b.setFocusPainted(false);
            b.setFont(Theme.BOLD);
            b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            b.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
            b.setContentAreaFilled(false);
            b.setOpaque(false);
        }
        adminTab.addActionListener(e -> selectRole(true));
        cashierTab.addActionListener(e -> selectRole(false));
        JPanel tabs = new JPanel(new GridLayout(1, 2, 8, 0));
        tabs.setOpaque(false);
        tabs.add(adminTab);
        tabs.add(cashierTab);

        JButton login = Theme.button("Sign in", Theme.PRIMARY);
        login.setFont(Theme.BOLD.deriveFont(15f));
        login.addActionListener(e -> doLogin());
        passField.addActionListener(e -> doLogin());
        userField.addActionListener(e -> passField.requestFocusInWindow());

        JCheckBox show = new JCheckBox("Show password");
        show.setOpaque(false);
        show.setFont(Theme.SMALL);
        char echo = passField.getEchoChar();
        show.addActionListener(e -> passField.setEchoChar(show.isSelected() ? (char) 0 : echo));

        for (JComponent c : new JComponent[]{title, sub, tabs, userField, passField, show, error, login, hint}) {
            c.setAlignmentX(Component.LEFT_ALIGNMENT);
        }
        login.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
        tabs.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        userField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        passField.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));

        form.add(title);
        form.add(Box.createVerticalStrut(4));
        form.add(sub);
        form.add(Box.createVerticalStrut(22));
        form.add(tabs);
        form.add(Box.createVerticalStrut(18));
        form.add(Theme.label("Username", Theme.SMALL, Theme.MUTED));
        form.add(Box.createVerticalStrut(4));
        form.add(userField);
        form.add(Box.createVerticalStrut(12));
        form.add(Theme.label("Password", Theme.SMALL, Theme.MUTED));
        form.add(Box.createVerticalStrut(4));
        form.add(passField);
        form.add(Box.createVerticalStrut(6));
        form.add(show);
        form.add(Box.createVerticalStrut(6));
        form.add(error);
        form.add(Box.createVerticalStrut(8));
        form.add(login);
        form.add(Box.createVerticalStrut(14));
        form.add(hint);
        outer.add(form);
        return outer;
    }

    private void selectRole(boolean admin) {
        adminTab.setSelected(admin);
        cashierTab.setSelected(!admin);
        paintTab(adminTab, admin);
        paintTab(cashierTab, !admin);
        error.setText(" ");
        hint.setText(admin ? "Admins manage products, users and reports." : "Cashiers process sales and print receipts.");
        userField.requestFocusInWindow();
    }

    private static void paintTab(JToggleButton b, boolean on) {
        b.setForeground(on ? Color.WHITE : Theme.MUTED);
    }

    private void doLogin() {
        boolean wantAdmin = adminTab.isSelected();
        User u = store.findUser(userField.getText());
        String pw = new String(passField.getPassword());
        if (u == null || !store.verify(u, pw)) {
            fail("Invalid username or password.");
            return;
        }
        if (!u.active) {
            fail("This account has been disabled. Contact an administrator.");
            return;
        }
        if (u.isAdmin() != wantAdmin) {
            fail(u.isAdmin() ? "This is an administrator account. Use the Administrator tab."
                    : "This is a cashier account. Use the Cashier tab.");
            return;
        }
        dispose();
        JFrame next = u.isAdmin() ? new AdminFrame(store, u) : new CashierFrame(store, u);
        next.setVisible(true);
    }

    private void fail(String msg) {
        error.setText(msg);
        passField.setText("");
        passField.requestFocusInWindow();
    }
}
