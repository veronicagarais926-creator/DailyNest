package dailynest;

import java.time.format.DateTimeFormatter;

/** Builds the plain-text receipt (44 columns, monospaced). */
public final class Receipt {
    private static final int W = 44;

    private Receipt() {}

    public static String format(Sale s) {
        StringBuilder b = new StringBuilder();
        center(b, DataStore.STORE_NAME);
        center(b, "Thank you for shopping with us!");
        rule(b, '=');
        b.append(String.format("Receipt No : %s%n", s.receiptNo()));
        b.append(String.format("Date       : %s%n", s.time.format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss"))));
        b.append(String.format("Cashier    : %s%n", s.cashier));
        if (s.customer != null && !s.customer.isBlank()) b.append(String.format("Customer   : %s%n", s.customer));
        rule(b, '-');
        b.append(String.format("%-17s %4s %9s %11s%n", "Item", "Qty", "Price", "Amount"));
        rule(b, '-');
        for (SaleItem i : s.items) {
            b.append(String.format("%-17.17s %4d %9.2f %11.2f%n", i.name, i.qty, i.unitPrice, i.lineTotal()));
        }
        rule(b, '-');
        line(b, "Subtotal", money(s.subtotal));
        if (s.discountAmt > 0) {
            line(b, "Discount (" + s.discountLabel + ")", "-" + money(s.discountAmt));
        }
        line(b, "TOTAL", money(s.total));
        line(b, "Payment (" + s.method + ")", money(s.payment));
        line(b, "Change", money(s.change));
        rule(b, '=');
        center(b, s.itemCount() + " item(s)");
        return b.toString();
    }

    private static String money(double v) {
        return String.format("%,.2f", v);
    }

    private static void line(StringBuilder b, String left, String right) {
        b.append(String.format("%-" + (W - 14) + "s%14s%n", left, right));
    }

    private static void rule(StringBuilder b, char c) {
        b.append(String.valueOf(c).repeat(W)).append('\n');
    }

    private static void center(StringBuilder b, String t) {
        int pad = Math.max(0, (W - t.length()) / 2);
        b.append(" ".repeat(pad)).append(t).append('\n');
    }
}
