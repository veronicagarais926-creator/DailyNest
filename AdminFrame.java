package dailynest;

import javax.swing.*;
import java.awt.*;
import java.util.LinkedHashMap;
import java.util.Map;

/** Administrator workspace: dashboard, products & inventory, reports, user accounts. */
public class AdminFrame extends JFrame {
    private final DataStore store;
    private final User user;
    private final CardLayout cards = new CardLayout();
    private final JPanel content = new JPanel(cards);
    private final Map<String, JToggleButton> navButtons = new LinkedHashMap<>();
    private final Map<String, Refreshable> panels = new LinkedHashMap<>();

    public AdminFrame(DataStore store, User user) {
        super("DailyNest – Administrator");
        this.store = store;
        this.user = user;
        setDefaultCloseOperation(EXIT_ON_CLOSE);

        register("Dashboard", new DashboardPanel(store));
        register("Products & Inventory", new ProductsPanel(store, user));
        register("Reports", new ReportsPanel(store, this));
        register("Users", new UsersPanel(store, user));

        JPanel root = new JPanel(new BorderLayout());
        root.add(sidebar(), BorderLayout.WEST);
        content.setBackground(Theme.BG);
        root.add(content, BorderLayout.CENTER);
        setContentPane(root);

        show("Dashboard");
        setSize(1280, 780);
        setMinimumSize(new Dimension(1100, 680));
        setLocationRelativeTo(null);
    }

    private void register(String name, JPanel panel) {
        JPanel wrap = new JPanel(new BorderLayout());
        wrap.setBackground(Theme.BG);
        wrap.setBorder(BorderFactory.createEmptyBorder(22, 24, 22, 24));
        wrap.add(panel, BorderLayout.CENTER);
        content.add(wrap, name);
        panels.put(name, (Refreshable) panel);
    }

    private void show(String name) {
        panels.get(name).refresh();
        cards.show(content, name);
        navButtons.forEach((k, b) -> b.setSelected(k.equals(name)));
    }

    private JPanel sidebar() {
        JPanel s = new JPanel();
        s.setBackground(Theme.SIDEBAR);
        s.setLayout(new BoxLayout(s, BoxLayout.Y_AXIS));
        s.setPreferredSize(new Dimension(230, 0));
        s.setBorder(BorderFactory.createEmptyBorder(22, 14, 18, 14));

        JLabel brand = Theme.label("DailyNest", Theme.BASE.deriveFont(Font.BOLD, 26f), Color.WHITE);
        JLabel sub = Theme.label("Admin Console", Theme.SMALL, new Color(0xA5B4FC));
        brand.setAlignmentX(LEFT_ALIGNMENT);
        sub.setAlignmentX(LEFT_ALIGNMENT);
        s.add(brand);
        s.add(sub);
        s.add(Box.createVerticalStrut(28));

        ButtonGroup group = new ButtonGroup();
        for (String name : panels.keySet()) {
            JToggleButton b = new JToggleButton(name) {
                @Override
                protected void paintComponent(Graphics g) {
                    Graphics2D g2 = (Graphics2D) g.create();
                    g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                    if (isSelected()) {
                        g2.setColor(Theme.PRIMARY);
                        g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                    } else if (getModel().isRollover()) {
                        g2.setColor(new Color(255, 255, 255, 20));
                        g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
                    }
                    g2.dispose();
                    super.paintComponent(g);
                }
            };
            b.setContentAreaFilled(false);
            b.setBorderPainted(false);
            b.setFocusPainted(false);
            b.setRolloverEnabled(true);
            b.setOpaque(false);
            b.setFont(Theme.BOLD);
            b.setForeground(Color.WHITE);
            b.setHorizontalAlignment(SwingConstants.LEFT);
            b.setBorder(BorderFactory.createEmptyBorder(11, 16, 11, 16));
            b.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            b.setAlignmentX(LEFT_ALIGNMENT);
            b.setMaximumSize(new Dimension(Integer.MAX_VALUE, 44));
            b.addActionListener(e -> show(name));
            group.add(b);
            navButtons.put(name, b);
            s.add(b);
            s.add(Box.createVerticalStrut(4));
        }

        s.add(Box.createVerticalGlue());
        JLabel who = Theme.label(user.fullName, Theme.BOLD, Color.WHITE);
        JLabel role = Theme.label(user.roleLabel() + " • @" + user.username, Theme.SMALL, new Color(0x94A3B8));
        who.setAlignmentX(LEFT_ALIGNMENT);
        role.setAlignmentX(LEFT_ALIGNMENT);
        JButton logout = Theme.outline("Log out", Theme.DANGER);
        logout.setAlignmentX(LEFT_ALIGNMENT);
        logout.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        logout.addActionListener(e -> {
            dispose();
            new LoginFrame(store).setVisible(true);
        });
        s.add(who);
        s.add(role);
        s.add(Box.createVerticalStrut(12));
        s.add(logout);
        return s;
    }
}
