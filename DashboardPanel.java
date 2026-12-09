package dailynest;

import javax.swing.*;
import java.awt.*;
import java.time.LocalDate;
import java.time.format.TextStyle;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

class DashboardPanel extends JPanel implements Refreshable {
    private final DataStore store;
    private final JLabel vSales = new JLabel();
    private final JLabel vTx = new JLabel();
    private final JLabel vItems = new JLabel();
    private final JLabel vLow = new JLabel();
    private final ChartPanel weekChart = new ChartPanel("Sales – last 7 days");
    private final ChartPanel stockChart = new ChartPanel("Inventory – lowest stock levels");

    DashboardPanel(DataStore store) {
        super(new BorderLayout(0, 16));
        this.store = store;
        setOpaque(false);

        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(Theme.label("Dashboard", Theme.H1, Theme.TEXT), BorderLayout.WEST);
        JButton refresh = Theme.outline("Refresh", Theme.PRIMARY);
        refresh.addActionListener(e -> refresh());
        head.add(refresh, BorderLayout.EAST);

        JPanel cards = new JPanel(new GridLayout(1, 4, 16, 0));
        cards.setOpaque(false);
        cards.add(Theme.statCard("TODAY'S SALES", vSales, Theme.PRIMARY));
        cards.add(Theme.statCard("TRANSACTIONS TODAY", vTx, Theme.ACCENT));
        cards.add(Theme.statCard("ITEMS SOLD TODAY", vItems, Theme.WARN));
        cards.add(Theme.statCard("LOW / OUT OF STOCK", vLow, Theme.DANGER));
        cards.setPreferredSize(new Dimension(0, 96));

        JPanel top = new JPanel(new BorderLayout(0, 16));
        top.setOpaque(false);
        top.add(head, BorderLayout.NORTH);
        top.add(cards, BorderLayout.CENTER);

        stockChart.setMoney(false);
        stockChart.setColor(Theme.WARN);
        weekChart.setColor(Theme.PRIMARY);
        JPanel charts = new JPanel(new GridLayout(1, 2, 16, 0));
        charts.setOpaque(false);
        charts.add(weekChart);
        charts.add(stockChart);

        add(top, BorderLayout.NORTH);
        add(charts, BorderLayout.CENTER);
    }

    @Override
    public void refresh() {
        LocalDate today = LocalDate.now();
        List<Sale> todays = store.salesBetween(today.atStartOfDay(), today.plusDays(1).atStartOfDay());
        double total = 0;
        int items = 0;
        for (Sale s : todays) {
            total += s.total;
            items += s.itemCount();
        }
        vSales.setText(Theme.peso(total));
        vTx.setText(String.valueOf(todays.size()));
        vItems.setText(String.valueOf(items));

        List<Product> ps = store.products();
        long low = ps.stream().filter(p -> p.stock <= Product.LOW_STOCK).count();
        vLow.setText(String.valueOf(low));

        List<String> labels = new ArrayList<>();
        List<Double> values = new ArrayList<>();
        for (int i = 6; i >= 0; i--) {
            LocalDate d = today.minusDays(i);
            labels.add(d.getDayOfWeek().getDisplayName(TextStyle.SHORT, Locale.ENGLISH) + " " + d.getDayOfMonth());
            values.add(store.salesBetween(d.atStartOfDay(), d.plusDays(1).atStartOfDay()).stream()
                    .mapToDouble(s -> s.total).sum());
        }
        weekChart.setData(labels, values);

        ps.sort(Comparator.comparingInt((Product p) -> p.stock));
        List<String> sl = new ArrayList<>();
        List<Double> sv = new ArrayList<>();
        for (int i = 0; i < Math.min(10, ps.size()); i++) {
            sl.add(ps.get(i).name);
            sv.add((double) ps.get(i).stock);
        }
        stockChart.setData(sl, sv);
    }
}
