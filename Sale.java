package dailynest;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

public class Sale {
    public int id;
    public LocalDateTime time;
    public String cashier;
    public int cashierId;
    public String customer = "";
    public String method = "Cash";
    public List<SaleItem> items = new ArrayList<>();
    public double subtotal;
    public String discountLabel = "None";
    public double discountPct;
    public double discountAmt;
    public double total;
    public double payment;
    public double change;

    public String receiptNo() {
        return String.format("DN-%06d", id);
    }

    public int itemCount() {
        int n = 0;
        for (SaleItem i : items) n += i.qty;
        return n;
    }

    public String itemsSummary() {
        StringBuilder sb = new StringBuilder();
        for (SaleItem i : items) {
            if (sb.length() > 0) sb.append("; ");
            sb.append(i.qty).append("x ").append(i.name);
        }
        return sb.toString();
    }
}
