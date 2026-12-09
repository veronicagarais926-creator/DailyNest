package dailynest;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import javax.crypto.spec.PBEKeySpec;
import javax.crypto.SecretKeyFactory;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Properties;

/**
 * MySQL-backed data layer (plain JDBC). On first start it creates the database, the tables
 * and a few starter records (admin / cashier accounts and sample products).
 *
 * Connection settings come from db.properties: db.host, db.port, db.name, db.user, db.password.
 */
public final class DataStore {
    public static final String STORE_NAME = "DailyNest Mini Convenience Store";

    private final String serverUrl;
    private final String dbUrl;
    private final String user;
    private final String password;

    public DataStore(Properties cfg) {
        String host = cfg.getProperty("db.host", "localhost");
        String port = cfg.getProperty("db.port", "3306");
        String name = cfg.getProperty("db.name", "dailynest");
        String opts = "?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC&useUnicode=true&characterEncoding=utf8";
        this.serverUrl = "jdbc:mysql://" + host + ":" + port + "/" + opts;
        this.dbUrl = "jdbc:mysql://" + host + ":" + port + "/" + name + opts;
        this.user = cfg.getProperty("db.user", "root");
        this.password = cfg.getProperty("db.password", "");
        try {
            Class.forName("com.mysql.cj.jdbc.Driver");
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("MySQL JDBC driver not found. Put mysql-connector-j-*.jar in the lib/ folder.");
        }
        createSchema(name);
        seedIfEmpty();
    }

    // ------------------------------------------------------------------ plumbing

    private Connection conn() throws SQLException {
        return DriverManager.getConnection(dbUrl, user, password);
    }

    private static IllegalStateException dbError(SQLException e) {
        return new IllegalStateException("Database error: " + e.getMessage(), e);
    }

    private void createSchema(String dbName) {
        if (!dbName.matches("[A-Za-z0-9_]+")) throw new IllegalStateException("Invalid database name: " + dbName);
        try (Connection c = DriverManager.getConnection(serverUrl, user, password); Statement st = c.createStatement()) {
            st.execute("CREATE DATABASE IF NOT EXISTS `" + dbName + "` CHARACTER SET utf8mb4");
        } catch (SQLException e) {
            throw new IllegalStateException("Cannot connect to MySQL at " + serverUrl + "\n" + e.getMessage(), e);
        }
        try (Connection c = conn(); Statement st = c.createStatement()) {
            st.execute("CREATE TABLE IF NOT EXISTS users ("
                    + "id INT AUTO_INCREMENT PRIMARY KEY,"
                    + "username VARCHAR(50) NOT NULL UNIQUE,"
                    + "full_name VARCHAR(100) NOT NULL,"
                    + "role VARCHAR(10) NOT NULL,"
                    + "salt VARCHAR(40) NOT NULL,"
                    + "hash VARCHAR(80) NOT NULL,"
                    + "active TINYINT(1) NOT NULL DEFAULT 1)");
            st.execute("CREATE TABLE IF NOT EXISTS products ("
                    + "id INT AUTO_INCREMENT PRIMARY KEY,"
                    + "code VARCHAR(40) NOT NULL UNIQUE,"
                    + "name VARCHAR(120) NOT NULL,"
                    + "category VARCHAR(60) NOT NULL,"
                    + "price DECIMAL(10,2) NOT NULL,"
                    + "stock INT NOT NULL DEFAULT 0)");
            st.execute("CREATE TABLE IF NOT EXISTS sales ("
                    + "id INT AUTO_INCREMENT PRIMARY KEY,"
                    + "sale_time DATETIME NOT NULL,"
                    + "cashier VARCHAR(100) NOT NULL,"
                    + "cashier_id INT NULL,"
                    + "customer VARCHAR(100) NOT NULL DEFAULT '',"
                    + "method VARCHAR(20) NOT NULL,"
                    + "subtotal DECIMAL(10,2) NOT NULL,"
                    + "discount_label VARCHAR(60) NOT NULL,"
                    + "discount_pct DECIMAL(5,2) NOT NULL,"
                    + "discount_amt DECIMAL(10,2) NOT NULL,"
                    + "total DECIMAL(10,2) NOT NULL,"
                    + "payment DECIMAL(10,2) NOT NULL,"
                    + "change_amt DECIMAL(10,2) NOT NULL,"
                    + "INDEX idx_sale_time (sale_time))");
            st.execute("CREATE TABLE IF NOT EXISTS sale_items ("
                    + "id INT AUTO_INCREMENT PRIMARY KEY,"
                    + "sale_id INT NOT NULL,"
                    + "product_id INT NOT NULL,"
                    + "product_name VARCHAR(120) NOT NULL,"
                    + "unit_price DECIMAL(10,2) NOT NULL,"
                    + "qty INT NOT NULL,"
                    + "FOREIGN KEY (sale_id) REFERENCES sales(id) ON DELETE CASCADE)");
            boolean hasCashierId;
            try (ResultSet cols = st.executeQuery("SHOW COLUMNS FROM sales LIKE 'cashier_id'")) {
                hasCashierId = cols.next();
            }
            if (!hasCashierId) {
                st.execute("ALTER TABLE sales ADD COLUMN cashier_id INT NULL AFTER cashier");
                // Backfill legacy sales only once, and only when a full name maps to one account.
                st.executeUpdate("UPDATE sales s JOIN "
                        + "(SELECT full_name, MIN(id) AS id FROM users GROUP BY full_name HAVING COUNT(*) = 1) u "
                        + "ON u.full_name = s.cashier SET s.cashier_id = u.id WHERE s.cashier_id IS NULL");
            }
            boolean hasCashierIndex;
            try (ResultSet indexes = st.executeQuery("SHOW INDEX FROM sales WHERE Key_name = 'idx_sales_cashier_time'")) {
                hasCashierIndex = indexes.next();
            }
            if (!hasCashierIndex) st.execute("CREATE INDEX idx_sales_cashier_time ON sales(cashier_id, sale_time)");
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    // ------------------------------------------------------------------ security

    private static final int PBKDF2_ITERATIONS = 210_000;
    private static final int PBKDF2_BITS = 256;

    private static String hash(String salt, String password) {
        try {
            PBEKeySpec spec = new PBEKeySpec(password.toCharArray(),
                    Base64.getDecoder().decode(salt), PBKDF2_ITERATIONS, PBKDF2_BITS);
            byte[] derived = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                    .generateSecret(spec).getEncoded();
            spec.clearPassword();
            return "pbkdf2$" + PBKDF2_ITERATIONS + "$" + Base64.getEncoder().encodeToString(derived);
        } catch (Exception e) {
            throw new IllegalStateException("Unable to hash password securely.", e);
        }
    }

    private static String legacyHash(String salt, String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            return Base64.getEncoder().encodeToString(
                    md.digest((salt + password).getBytes(StandardCharsets.UTF_8)));
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }

    private static String newSalt() {
        byte[] b = new byte[16];
        new SecureRandom().nextBytes(b);
        return Base64.getEncoder().encodeToString(b);
    }

    // ------------------------------------------------------------------ users

    private static User readUser(ResultSet rs) throws SQLException {
        User u = new User();
        u.id = rs.getInt("id");
        u.username = rs.getString("username");
        u.fullName = rs.getString("full_name");
        u.role = rs.getString("role");
        u.salt = rs.getString("salt");
        u.hash = rs.getString("hash");
        u.active = rs.getBoolean("active");
        return u;
    }

    public synchronized User findUser(String username) {
        if (username == null || username.isBlank()) return null;
        try (Connection c = conn(); PreparedStatement ps = c.prepareStatement("SELECT * FROM users WHERE username = ?")) {
            ps.setString(1, username.trim());
            try (ResultSet rs = ps.executeQuery()) {
                return rs.next() ? readUser(rs) : null;
            }
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    public synchronized boolean verify(User u, String password) {
        if (u == null || password == null || u.hash == null || u.salt == null) return false;
        try {
            if (u.hash.startsWith("pbkdf2$")) {
                String[] parts = u.hash.split("\\$", 3);
                if (parts.length != 3) return false;
                int iterations = Integer.parseInt(parts[1]);
                if (iterations < 100_000 || iterations > 1_000_000) return false;
                PBEKeySpec spec = new PBEKeySpec(password.toCharArray(),
                        Base64.getDecoder().decode(u.salt), iterations, PBKDF2_BITS);
                byte[] candidate = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256")
                        .generateSecret(spec).getEncoded();
                spec.clearPassword();
                return MessageDigest.isEqual(candidate, Base64.getDecoder().decode(parts[2]));
            }

            // Legacy SHA-256 accounts are upgraded automatically after successful login.
            boolean valid = MessageDigest.isEqual(
                    u.hash.getBytes(StandardCharsets.UTF_8),
                    legacyHash(u.salt, password).getBytes(StandardCharsets.UTF_8));
            if (valid) {
                String salt = newSalt();
                String upgraded = hash(salt, password);
                update("UPDATE users SET salt = ?, hash = ? WHERE id = ?", salt, upgraded, u.id);
                u.salt = salt;
                u.hash = upgraded;
            }
            return valid;
        } catch (Exception e) {
            return false;
        }
    }

    private void requireAdmin(User actor) {
        if (actor == null || !actor.isAdmin())
            throw new SecurityException("Administrator access is required for this operation.");
        try (Connection c = conn(); PreparedStatement ps = c.prepareStatement(
                "SELECT role, active FROM users WHERE id = ?")) {
            ps.setInt(1, actor.id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next() || !User.ADMIN.equals(rs.getString("role")) || !rs.getBoolean("active"))
                    throw new SecurityException("Your administrator account is no longer active.");
            }
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    private void requireActiveCashier(Connection c, User actor) throws SQLException {
        if (actor == null || !User.CASHIER.equals(actor.role))
            throw new SecurityException("An authenticated cashier account is required.");
        try (PreparedStatement ps = c.prepareStatement(
                "SELECT role, active FROM users WHERE id = ? FOR UPDATE")) {
            ps.setInt(1, actor.id);
            try (ResultSet rs = ps.executeQuery()) {
                if (!rs.next() || !User.CASHIER.equals(rs.getString("role")) || !rs.getBoolean("active"))
                    throw new SecurityException("This cashier account is no longer active.");
            }
        }
    }

    public synchronized List<User> users() {
        List<User> out = new ArrayList<>();
        try (Connection c = conn(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM users ORDER BY role, username")) {
            while (rs.next()) out.add(readUser(rs));
        } catch (SQLException e) {
            throw dbError(e);
        }
        return out;
    }

    public synchronized User addUser(User actor, String username, String fullName, String role, String password) {
        requireAdmin(actor);
        username = username == null ? "" : username.trim();
        if (username.isEmpty()) throw new IllegalArgumentException("Username is required.");
        if (username.contains(" ")) throw new IllegalArgumentException("Username cannot contain spaces.");
        if (fullName == null || fullName.isBlank()) throw new IllegalArgumentException("Full name is required.");
        if (!User.ADMIN.equals(role) && !User.CASHIER.equals(role))
            throw new IllegalArgumentException("Select a valid account role.");
        if (findUser(username) != null) throw new IllegalArgumentException("That username is already taken.");
        checkPassword(password);
        String salt = newSalt();
        try (Connection c = conn(); PreparedStatement ps = c.prepareStatement(
                "INSERT INTO users (username, full_name, role, salt, hash, active) VALUES (?,?,?,?,?,1)")) {
            ps.setString(1, username);
            ps.setString(2, fullName.trim());
            ps.setString(3, role);
            ps.setString(4, salt);
            ps.setString(5, hash(salt, password));
            ps.executeUpdate();
        } catch (SQLException e) {
            throw dbError(e);
        }
        return findUser(username);
    }

    public synchronized void resetPassword(User actor, int userId, String password) {
        requireAdmin(actor);
        checkPassword(password);
        String salt = newSalt();
        update("UPDATE users SET salt = ?, hash = ? WHERE id = ?", salt, hash(salt, password), userId);
    }

    public synchronized void setActive(User actor, int userId, boolean active) {
        requireAdmin(actor);
        User u = userById(userId);
        if (!active && u.isAdmin() && u.active && activeAdmins() <= 1)
            throw new IllegalArgumentException("You cannot disable the last active administrator.");
        update("UPDATE users SET active = ? WHERE id = ?", active ? 1 : 0, userId);
    }

    public synchronized void deleteUser(User actor, int userId) {
        requireAdmin(actor);
        User u = userById(userId);
        if (u.isAdmin() && u.active && activeAdmins() <= 1)
            throw new IllegalArgumentException("You cannot delete the last active administrator.");
        update("DELETE FROM users WHERE id = ?", userId);
    }

    private int activeAdmins() {
        int n = 0;
        for (User u : users()) if (u.isAdmin() && u.active) n++;
        return n;
    }

    private User userById(int id) {
        for (User u : users()) if (u.id == id) return u;
        throw new IllegalArgumentException("User not found.");
    }

    private static void checkPassword(String p) {
        if (p == null || p.length() < 6) throw new IllegalArgumentException("Password must be at least 6 characters.");
    }

    private void update(String sql, Object... args) {
        try (Connection c = conn(); PreparedStatement ps = c.prepareStatement(sql)) {
            for (int i = 0; i < args.length; i++) ps.setObject(i + 1, args[i]);
            ps.executeUpdate();
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    // ------------------------------------------------------------------ products

    private static Product readProduct(ResultSet rs) throws SQLException {
        Product p = new Product();
        p.id = rs.getInt("id");
        p.code = rs.getString("code");
        p.name = rs.getString("name");
        p.category = rs.getString("category");
        p.price = rs.getDouble("price");
        p.stock = rs.getInt("stock");
        return p;
    }

    public synchronized List<Product> products() {
        List<Product> out = new ArrayList<>();
        try (Connection c = conn(); Statement st = c.createStatement();
             ResultSet rs = st.executeQuery("SELECT * FROM products ORDER BY name")) {
            while (rs.next()) out.add(readProduct(rs));
        } catch (SQLException e) {
            throw dbError(e);
        }
        return out;
    }

    public synchronized Product addProduct(User actor, String code, String name, String category, double price, int stock) {
        requireAdmin(actor);
        validateProduct(-1, code, name, price, stock);
        update("INSERT INTO products (code, name, category, price, stock) VALUES (?,?,?,?,?)",
                code.trim(), name.trim(), cat(category), round(price), stock);
        for (Product p : products()) if (p.code.equalsIgnoreCase(code.trim())) return p;
        return null;
    }

    public synchronized void updateProduct(User actor, int id, String code, String name, String category, double price, int stock) {
        requireAdmin(actor);
        validateProduct(id, code, name, price, stock);
        update("UPDATE products SET code=?, name=?, category=?, price=?, stock=? WHERE id=?",
                code.trim(), name.trim(), cat(category), round(price), stock, id);
    }

    public synchronized void restock(User actor, int id, int qty) {
        requireAdmin(actor);
        if (qty <= 0) throw new IllegalArgumentException("Quantity must be greater than zero.");
        update("UPDATE products SET stock = stock + ? WHERE id = ?", qty, id);
    }

    public synchronized void deleteProduct(User actor, int id) {
        requireAdmin(actor);
        update("DELETE FROM products WHERE id = ?", id);
    }

    private static String cat(String c) {
        return c == null || c.isBlank() ? "General" : c.trim();
    }

    private void validateProduct(int id, String code, String name, double price, int stock) {
        if (code == null || code.isBlank()) throw new IllegalArgumentException("Product code is required.");
        if (name == null || name.isBlank()) throw new IllegalArgumentException("Product name is required.");
        if (!Double.isFinite(price) || price < 0 || price > 99_999_999.99)
            throw new IllegalArgumentException("Price must be between 0 and 99,999,999.99.");
        if (stock < 0) throw new IllegalArgumentException("Quantity cannot be negative.");
        for (Product p : products())
            if (p.id != id && p.code.equalsIgnoreCase(code.trim()))
                throw new IllegalArgumentException("Another product already uses code " + code.trim() + ".");
    }

    // ------------------------------------------------------------------ sales

    /**
     * Records a sale inside one database transaction: locks and validates stock, deducts inventory,
     * saves the sale and its items. Throws IllegalArgumentException with a friendly message on bad input.
     */
    public synchronized Sale checkout(User cashier, String customer, List<SaleItem> cart, String discountLabel,
                                      double discountPct, String method, double payment) {
        if (cart == null || cart.isEmpty()) throw new IllegalArgumentException("The cart is empty.");
        if (!Double.isFinite(discountPct) || discountPct < 0 || discountPct > 100)
            throw new IllegalArgumentException("Discount must be a valid value between 0 and 100%.");
        if (!Double.isFinite(payment) || payment < 0 || payment > 99_999_999.99)
            throw new IllegalArgumentException("Payment must be between 0 and 99,999,999.99.");
        if (method == null || !List.of("Cash", "GCash", "Card").contains(method))
            throw new IllegalArgumentException("Select a valid payment method.");

        try (Connection c = conn()) {
            c.setAutoCommit(false);
            try {
                requireActiveCashier(c, cashier);
                Sale s = new Sale();
                java.math.BigDecimal subtotalDecimal = java.math.BigDecimal.ZERO.setScale(2);
                Map<Integer, Integer> requestedQty = new java.util.TreeMap<>();
                for (SaleItem item : cart) {
                    if (item == null || item.qty <= 0)
                        throw new IllegalArgumentException("Invalid item or quantity in cart.");
                    requestedQty.merge(item.productId, item.qty, Math::addExact);
                }
                for (Map.Entry<Integer, Integer> requested : requestedQty.entrySet()) {
                    int productId = requested.getKey();
                    int quantity = requested.getValue();
                    try (PreparedStatement ps = c.prepareStatement(
                            "SELECT name, price, stock FROM products WHERE id = ? FOR UPDATE")) {
                        ps.setInt(1, productId);
                        try (ResultSet rs = ps.executeQuery()) {
                            if (!rs.next()) throw new IllegalArgumentException("A product in the cart no longer exists.");
                            String pn = rs.getString("name");
                            if (rs.getInt("stock") < quantity)
                                throw new IllegalArgumentException("Not enough stock for " + pn + " (only " + rs.getInt("stock") + " left).");
                            SaleItem line = new SaleItem(productId, pn, rs.getDouble("price"), quantity);
                            s.items.add(line);
                            subtotalDecimal = subtotalDecimal.add(Money.multiply(line.unitPrice, line.qty));
                        }
                    }
                }
                double subtotal = subtotalDecimal.doubleValue();
                java.math.BigDecimal discountDecimal = Money.percent(subtotalDecimal, discountPct);
                double discAmt = discountDecimal.doubleValue();
                java.math.BigDecimal totalDecimal = subtotalDecimal.subtract(discountDecimal)
                        .setScale(2, java.math.RoundingMode.HALF_UP);
                double total = totalDecimal.doubleValue();
                if (totalDecimal.compareTo(new java.math.BigDecimal("99999999.99")) > 0)
                    throw new IllegalArgumentException("Sale total exceeds the database-supported amount.");
                java.math.BigDecimal paymentDecimal = Money.decimal(payment);
                if (paymentDecimal.compareTo(totalDecimal) < 0)
                    throw new IllegalArgumentException(String.format("Payment (%.2f) is less than the total (%.2f).", payment, total));

                for (SaleItem line : s.items) {
                    try (PreparedStatement ps = c.prepareStatement("UPDATE products SET stock = stock - ? WHERE id = ?")) {
                        ps.setInt(1, line.qty);
                        ps.setInt(2, line.productId);
                        ps.executeUpdate();
                    }
                }

                s.time = LocalDateTime.now().withNano(0);
                s.cashier = cashier.fullName;
                s.customer = customer == null ? "" : customer.trim();
                s.method = method;
                s.subtotal = subtotal;
                s.discountLabel = discountLabel;
                s.discountPct = discountPct;
                s.discountAmt = discAmt;
                s.total = total;
                s.payment = paymentDecimal.doubleValue();
                s.change = paymentDecimal.subtract(totalDecimal).setScale(2, java.math.RoundingMode.HALF_UP).doubleValue();

                try (PreparedStatement ps = c.prepareStatement(
                        "INSERT INTO sales (sale_time, cashier, cashier_id, customer, method, subtotal, discount_label, discount_pct,"
                                + " discount_amt, total, payment, change_amt) VALUES (?,?,?,?,?,?,?,?,?,?,?,?)",
                        Statement.RETURN_GENERATED_KEYS)) {
                    ps.setTimestamp(1, Timestamp.valueOf(s.time));
                    ps.setString(2, s.cashier);
                    ps.setInt(3, cashier.id);
                    ps.setString(4, s.customer);
                    ps.setString(5, s.method);
                    ps.setDouble(6, s.subtotal);
                    ps.setString(7, s.discountLabel);
                    ps.setDouble(8, s.discountPct);
                    ps.setDouble(9, s.discountAmt);
                    ps.setDouble(10, s.total);
                    ps.setDouble(11, s.payment);
                    ps.setDouble(12, s.change);
                    ps.executeUpdate();
                    try (ResultSet keys = ps.getGeneratedKeys()) {
                        keys.next();
                        s.id = keys.getInt(1);
                    }
                }
                for (SaleItem line : s.items) {
                    try (PreparedStatement ps = c.prepareStatement(
                            "INSERT INTO sale_items (sale_id, product_id, product_name, unit_price, qty) VALUES (?,?,?,?,?)")) {
                        ps.setInt(1, s.id);
                        ps.setInt(2, line.productId);
                        ps.setString(3, line.name);
                        ps.setDouble(4, line.unitPrice);
                        ps.setInt(5, line.qty);
                        ps.executeUpdate();
                    }
                }
                c.commit();
                return s;
            } catch (RuntimeException | SQLException e) {
                c.rollback();
                throw e;
            }
        } catch (SQLException e) {
            throw dbError(e);
        }
    }

    public synchronized List<Sale> salesBetween(LocalDateTime from, LocalDateTime toExclusive) {
        List<Sale> out = new ArrayList<>();
        Map<Integer, Sale> byId = new HashMap<>();
        try (Connection c = conn()) {
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT * FROM sales WHERE sale_time >= ? AND sale_time < ? ORDER BY sale_time DESC, id DESC")) {
                ps.setTimestamp(1, Timestamp.valueOf(from));
                ps.setTimestamp(2, Timestamp.valueOf(toExclusive));
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Sale s = new Sale();
                        s.id = rs.getInt("id");
                        s.time = rs.getTimestamp("sale_time").toLocalDateTime();
                        s.cashier = rs.getString("cashier");
                        s.cashierId = rs.getInt("cashier_id");
                        s.customer = rs.getString("customer");
                        s.method = rs.getString("method");
                        s.subtotal = rs.getDouble("subtotal");
                        s.discountLabel = rs.getString("discount_label");
                        s.discountPct = rs.getDouble("discount_pct");
                        s.discountAmt = rs.getDouble("discount_amt");
                        s.total = rs.getDouble("total");
                        s.payment = rs.getDouble("payment");
                        s.change = rs.getDouble("change_amt");
                        out.add(s);
                        byId.put(s.id, s);
                    }
                }
            }
            try (PreparedStatement ps = c.prepareStatement(
                    "SELECT i.* FROM sale_items i JOIN sales s ON s.id = i.sale_id "
                            + "WHERE s.sale_time >= ? AND s.sale_time < ? ORDER BY i.id")) {
                ps.setTimestamp(1, Timestamp.valueOf(from));
                ps.setTimestamp(2, Timestamp.valueOf(toExclusive));
                try (ResultSet rs = ps.executeQuery()) {
                    while (rs.next()) {
                        Sale s = byId.get(rs.getInt("sale_id"));
                        if (s != null) s.items.add(new SaleItem(rs.getInt("product_id"), rs.getString("product_name"),
                                rs.getDouble("unit_price"), rs.getInt("qty")));
                    }
                }
            }
        } catch (SQLException e) {
            throw dbError(e);
        }
        return out;
    }

    private static double round(double v) {
        return Money.round(v);
    }

    private void insertSeedUser(String username, String fullName, String role, String password) {
        String salt = newSalt();
        update("INSERT INTO users (username, full_name, role, salt, hash, active) VALUES (?,?,?,?,?,1)",
                username, fullName, role, salt, hash(salt, password));
    }

    // ------------------------------------------------------------------ seed data

    private void seedIfEmpty() {
        if (users().isEmpty()) {
            insertSeedUser("admin", "Store Administrator", User.ADMIN, "admin123");
            insertSeedUser("cashier", "Front Cashier", User.CASHIER, "cashier123");
        }
        if (products().isEmpty()) {
            Object[][] seed = {
                    {"4800001", "Bottled Water 500ml", "Beverages", 15.0, 120},
                    {"4800002", "Cola 330ml Can", "Beverages", 38.0, 80},
                    {"4800003", "Iced Tea 1L", "Beverages", 55.0, 40},
                    {"4800004", "Instant Noodles Cup", "Food", 28.0, 90},
                    {"4800005", "Potato Chips 60g", "Snacks", 32.0, 70},
                    {"4800006", "Chocolate Bar", "Snacks", 25.0, 60},
                    {"4800007", "Sandwich Bread Loaf", "Bakery", 65.0, 25},
                    {"4800008", "Fresh Milk 1L", "Dairy", 98.0, 30},
                    {"4800009", "Eggs (tray of 6)", "Dairy", 72.0, 20},
                    {"4800010", "Rice 1kg", "Grocery", 62.0, 50},
                    {"4800011", "Canned Tuna 155g", "Grocery", 41.0, 8},
                    {"4800012", "Dishwashing Liquid", "Household", 45.0, 15},
                    {"4800013", "Shampoo Sachet", "Personal Care", 9.0, 200},
                    {"4800014", "Toothpaste 50g", "Personal Care", 58.0, 35},
                    {"4800015", "Tissue Roll", "Household", 18.0, 0},
            };
            for (Object[] item : seed)
                update("INSERT INTO products (code, name, category, price, stock) VALUES (?,?,?,?,?)",
                        item[0], item[1], item[2], item[3], item[4]);
        }
    }
}
