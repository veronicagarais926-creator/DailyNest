package dailynest;

/** An account that can sign in. Role is either ADMIN or CASHIER. */
public class User {
    public static final String ADMIN = "ADMIN";
    public static final String CASHIER = "CASHIER";

    public int id;
    public String username;
    public String fullName;
    public String role;
    public String salt;
    public String hash;
    public boolean active = true;

    public boolean isAdmin() {
        return ADMIN.equals(role);
    }

    public String roleLabel() {
        return isAdmin() ? "Administrator" : "Cashier";
    }
}
