package dailynest;

public class SaleItem {
    public int productId;
    public String name;
    public double unitPrice;
    public int qty;

    public SaleItem() {}

    public SaleItem(int productId, String name, double unitPrice, int qty) {
        this.productId = productId;
        this.name = name;
        this.unitPrice = unitPrice;
        this.qty = qty;
    }

    public double lineTotal() {
        return Money.multiply(unitPrice, qty).doubleValue();
    }
}
