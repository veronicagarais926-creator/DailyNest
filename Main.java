package dailynest;

import javax.swing.*;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            Theme.install();
            Properties cfg = new Properties();
            Path cfgPath;
            try {
                cfgPath = resolveConfigPath();
            } catch (IOException e) {
                JOptionPane.showMessageDialog(null,
                        "Could not locate database settings.\n\n" + e.getMessage(),
                        "Configuration error", JOptionPane.ERROR_MESSAGE);
                System.exit(1);
                return;
            }
            try (FileInputStream in = new FileInputStream(cfgPath.toFile())) {
                cfg.load(in);
            } catch (IOException e) {
                JOptionPane.showMessageDialog(null,
                        "Could not read database settings from " + cfgPath + ".\n\n" + e.getMessage(),
                        "Configuration error", JOptionPane.ERROR_MESSAGE);
                System.exit(1);
                return;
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

    private static Path resolveConfigPath() throws IOException {
        String configuredPath = System.getProperty("dailynest.config");
        if (configuredPath != null && !configuredPath.isBlank()) {
            return Paths.get(configuredPath).toAbsolutePath().normalize();
        }

        Path workingDirectory = Paths.get("").toAbsolutePath();
        Path workingConfig = workingDirectory.resolve("lib").resolve("db.properties");
        if (Files.isRegularFile(workingConfig)) {
            return workingConfig;
        }

        try {
            Path classesPath = Paths.get(Main.class.getProtectionDomain()
                    .getCodeSource().getLocation().toURI()).toAbsolutePath();
            Path directory = Files.isDirectory(classesPath) ? classesPath : classesPath.getParent();
            for (Path current = directory; current != null; current = current.getParent()) {
                Path candidate = current.resolve("lib").resolve("db.properties");
                if (Files.isRegularFile(candidate)) {
                    return candidate;
                }
            }
        } catch (URISyntaxException e) {
            throw new IOException("Unable to resolve the application's location.", e);
        }

        throw new FileNotFoundException("Searched from " + workingDirectory
                + " and the application's class location for lib/db.properties.");
    }
}
