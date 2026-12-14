package dailynest;
    
import javax.swing.*;
import java.awt.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Administrator workspace for dashboard, inventory, reports and account management. */
public class AdminFrame extends JFrame {
    private final DataStore store;
    private final User user;

    public AdminFrame(DataStore store, User user) {
        super("DailyNest - Administrator");
        this.store = store;
        this.user = user;

        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1100, 700);
        setLocationRelativeTo(null);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(Theme.BOLD);

        DashboardPanel dashboard = new DashboardPanel(store);
        ProductsPanel products = new ProductsPanel(store, user);
        ReportsPanel reports = new ReportsPanel(store, this);
        UsersPanel users = new UsersPanel(store, user);

        tabs.addTab("Dashboard", dashboard);
        tabs.addTab("Products", products);
        tabs.addTab("Reports", reports);
        tabs.addTab("Users", users);
        tabs.addChangeListener(e -> {
            Component selected = tabs.getSelectedComponent();
            if (selected instanceof Refreshable) {
                ((Refreshable) selected).refresh();
            }
        });

        JPanel root = new JPanel(new BorderLayout());
        root.setBackground(Theme.BG);
        root.add(header(), BorderLayout.NORTH);
        root.add(tabs, BorderLayout.CENTER);
        setContentPane(root);

        dashboard.refresh();
    }

    private JPanel header() {
        JPanel header = new JPanel(new BorderLayout());
        header.setBackground(Theme.SIDEBAR);
        header.setBorder(BorderFactory.createEmptyBorder(12, 20, 12, 20));

        JLabel brand = Theme.label("DailyNest", Theme.H1.deriveFont(22f), Color.WHITE);
        JLabel role = Theme.label("  Administrator", Theme.BASE, new Color(0xA5B4FC));
        JPanel left = new JPanel(new FlowLayout(FlowLayout.LEFT, 0, 0));
        left.setOpaque(false);
        left.add(brand);
        left.add(role);

        JLabel clock = Theme.label("", Theme.BASE, new Color(0xCBD5E1));
        DateTimeFormatter format = DateTimeFormatter.ofPattern("EEE, MMM d  HH:mm:ss");
        Timer timer = new Timer(1000, e ->
                clock.setText(LocalDateTime.now().format(format)));
        timer.setInitialDelay(0);
        timer.start();

        JLabel who = Theme.label(user.fullName, Theme.BOLD, Color.WHITE);
        JButton logout = Theme.outline("Log out", Theme.DANGER);
        logout.addActionListener(e -> logout());

        JPanel right = new JPanel(new FlowLayout(FlowLayout.RIGHT, 18, 0));
        right.setOpaque(false);
        right.add(clock);
        right.add(who);
        right.add(logout);
        header.add(left, BorderLayout.WEST);
        header.add(right, BorderLayout.EAST);
        return header;
    }

    private void logout() {
        dispose();
        new LoginFrame(store).setVisible(true);
    }
}
