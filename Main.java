package dailynest;

import javax.swing.*;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.Properties;

public class Main {
    public static void main(String[] args) {
        // Settings file can be changed with: java -Ddailynest.config=/path/db.properties ...
        String cfgPath = System.getProperty("dailynest.config", "db.properties");
        SwingUtilities.invokeLater(() -> {
            Theme.install();
            Properties cfg = new Properties();
            try (FileInputStream in = new FileInputStream(cfgPath)) {
                cfg.load(in);
            } catch (IOException e) {
                // fall back to defaults (localhost, root, empty password)
            }
            try {
                new LoginFrame(new DataStore(cfg)).setVisible(true);
            } catch (RuntimeException e) {
                JOptionPane.showMessageDialog(null,
                        "DailyNest could not start.\n\n" + e.getMessage()
                                + "\n\nCheck that MySQL is running and that " + cfgPath + " has the right host, user and password.",
                        "Database connection", JOptionPane.ERROR_MESSAGE);
                System.exit(1);
            }
        });
    }
}
