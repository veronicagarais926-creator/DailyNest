package dailynest;

public class Product {
    public static final int LOW_STOCK = 10;

    public int id;
    public String code;
    public String name;
    public String category;
    public double price;
    public int stock;

    public String status() {
        if (stock <= 0) return "Out of stock";
        if (stock <= LOW_STOCK) return "Low stock";
        return "In stock";
    }
}
