package dailynest;

import javax.swing.*;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;

/** Reports: Details, Summary and Statistics, grouped Daily / Weekly / Monthly / Yearly. */
class ReportsPanel extends JPanel implements Refreshable {
    private final DataStore store;
    private final Window owner;

    private final JComboBox<Period> periodBox = new JComboBox<>(Period.values());
    private final JSpinner dateSpinner = new JSpinner(new SpinnerDateModel());
    private final JLabel range = Theme.label(" ", Theme.H2, Theme.PRIMARY);
    private final JLabel vTotal = new JLabel(), vTx = new JLabel(), vItems = new JLabel(), vAvg = new JLabel(), vDisc = new JLabel();
    private final JLabel compare = Theme.label(" ", Theme.BASE, Theme.MUTED);

    private final DefaultTableModel detailModel = Theme.model("Receipt", "Date & Time", "Cashier", "Customer", "Items",
            "Qty", "Subtotal", "Discount", "Total", "Paid", "Method", "Change");
    private final JTable detailTable = Theme.table(detailModel, 5, 6, 7, 8, 9, 11);
    private final DefaultTableModel summaryModel = Theme.model("Period", "Transactions", "Items sold", "Discounts", "Sales");
    private final JTable summaryTable = Theme.table(summaryModel, 1, 2, 3, 4);
    private final ChartPanel salesChart = new ChartPanel("Sales");
    private final ChartPanel topChart = new ChartPanel("Top selling products (units)");
    private final JComboBox<String> chartType = new JComboBox<>(new String[]{"Bar chart", "Line chart"});
    private List<Sale> current = new ArrayList<>();

    ReportsPanel(DataStore store, Window owner) {
        super(new BorderLayout(0, 14));
        this.store = store;
        this.owner = owner;
        setOpaque(false);

        dateSpinner.setEditor(new JSpinner.DateEditor(dateSpinner, "yyyy-MM-dd"));
        dateSpinner.setPreferredSize(new Dimension(130, 36));
        periodBox.setPreferredSize(new Dimension(120, 36));
        JButton go = Theme.button("Apply", Theme.PRIMARY);
        JButton today = Theme.outline("Today", Theme.PRIMARY);
        JButton export = Theme.outline("Export to Excel (CSV)", Theme.SUCCESS);
        go.addActionListener(e -> refresh());
        today.addActionListener(e -> {
            dateSpinner.setValue(new Date());
            refresh();
        });
        export.addActionListener(e -> export());
        periodBox.addActionListener(e -> refresh());
        dateSpinner.addChangeListener(e -> refresh());

        JPanel controls = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 0));
        controls.setOpaque(false);
        controls.add(Theme.label("View", Theme.BASE, Theme.MUTED));
        controls.add(periodBox);
        controls.add(Theme.label("Date", Theme.BASE, Theme.MUTED));
        controls.add(dateSpinner);
        controls.add(today);
        controls.add(go);

        JPanel head = new JPanel(new BorderLayout());
        head.setOpaque(false);
        head.add(Theme.label("Reports", Theme.H1, Theme.TEXT), BorderLayout.WEST);
        head.add(export, BorderLayout.EAST);

        JPanel row2 = new JPanel(new BorderLayout());
        row2.setOpaque(false);
        row2.add(controls, BorderLayout.WEST);
        row2.add(range, BorderLayout.EAST);

        JPanel cards = new JPanel(new GridLayout(1, 5, 12, 0));
        cards.setOpaque(false);
        cards.add(Theme.statCard("TOTAL SALES", vTotal, Theme.PRIMARY));
        cards.add(Theme.statCard("TRANSACTIONS", vTx, Theme.ACCENT));
        cards.add(Theme.statCard("ITEMS SOLD", vItems, Theme.WARN));
        cards.add(Theme.statCard("AVG. SALE", vAvg, Theme.SUCCESS));
        cards.add(Theme.statCard("DISCOUNTS GIVEN", vDisc, Theme.DANGER));
        cards.setPreferredSize(new Dimension(0, 92));
        for (JLabel l : new JLabel[]{vTotal, vTx, vItems, vAvg, vDisc}) l.setFont(Theme.BASE.deriveFont(Font.BOLD, 22f));

        JPanel top = new JPanel(new BorderLayout(0, 12));
        top.setOpaque(false);
        JPanel t1 = new JPanel(new BorderLayout(0, 10));
        t1.setOpaque(false);
        t1.add(head, BorderLayout.NORTH);
        t1.add(row2, BorderLayout.SOUTH);
        top.add(t1, BorderLayout.NORTH);
        top.add(cards, BorderLayout.SOUTH);
        add(top, BorderLayout.NORTH);

        JTabbedPane tabs = new JTabbedPane();
        tabs.setFont(Theme.BOLD);
        Theme.sizeColumns(detailTable, 95, 150, 130, 110, 240, 45, 90, 80, 90, 90, 70, 80);
        detailTable.setAutoResizeMode(JTable.AUTO_RESIZE_OFF);
        JPanel details = new JPanel(new BorderLayout(0, 6));
        details.setOpaque(false);
        details.add(Theme.scroll(detailTable), BorderLayout.CENTER);
        details.add(Theme.label("Double-click a row to open the receipt.", Theme.SMALL, Theme.MUTED), BorderLayout.SOUTH);
        detailTable.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int row = detailTable.getSelectedRow();
                if (e.getClickCount() == 2 && row >= 0) new ReceiptDialog(owner, current.get(row)).setVisible(true);
            }
        });
        tabs.addTab("Details", details);
        tabs.addTab("Summary", Theme.scroll(summaryTable));

        topChart.setMoney(false);
        topChart.setColor(Theme.ACCENT);
        chartType.addActionListener(e -> salesChart.setMode(chartType.getSelectedIndex() == 0 ? ChartPanel.Mode.BAR : ChartPanel.Mode.LINE));
        JPanel statsTop = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 4));
        statsTop.setOpaque(false);
        statsTop.add(Theme.label("Chart type", Theme.BASE, Theme.MUTED));
        statsTop.add(chartType);
        statsTop.add(Box.createHorizontalStrut(16));
        statsTop.add(compare);
        JPanel charts = new JPanel(new GridLayout(1, 2, 14, 0));
        charts.setOpaque(false);
        charts.add(salesChart);
        charts.add(topChart);
        JPanel stats = new JPanel(new BorderLayout(0, 6));
        stats.setOpaque(false);
        stats.add(statsTop, BorderLayout.NORTH);
        stats.add(charts, BorderLayout.CENTER);
        tabs.addTab("Statistics", stats);
        add(tabs, BorderLayout.CENTER);
    }

    private LocalDate selectedDate() {
        return ((Date) dateSpinner.getValue()).toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    @Override
    public void refresh() {
        Period p = (Period) periodBox.getSelectedItem();
        LocalDate d = selectedDate();
        LocalDate s = p.start(d), e = p.endExclusive(d);
        current = store.salesBetween(s.atStartOfDay(), e.atStartOfDay());
        range.setText(p.describe(d));

        double total = 0, disc = 0;
        int items = 0;
        for (Sale x : current) {
            total += x.total;
            disc += x.discountAmt;
            items += x.itemCount();
        }
        vTotal.setText(Theme.peso(total));
        vTx.setText(String.valueOf(current.size()));
        vItems.setText(String.valueOf(items));
        vAvg.setText(Theme.peso(current.isEmpty() ? 0 : total / current.size()));
        vDisc.setText(Theme.peso(disc));

        LocalDate pd = p.previous(d);
        double prev = store.salesBetween(p.start(pd).atStartOfDay(), p.endExclusive(pd).atStartOfDay())
                .stream().mapToDouble(x -> x.total).sum();
        String prevName = p.label.toLowerCase();
        if (prev == 0) compare.setText(total == 0 ? "No sales in this or the previous " + prevName + " period"
                : "No sales in the previous " + prevName + " period to compare");
        else compare.setText(String.format("%+.1f%% vs previous %s period (%s)", (total - prev) / prev * 100, prevName, Theme.peso(prev)));

        DateTimeFormatter f = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
        detailModel.setRowCount(0);
        for (Sale x : current) {
            detailModel.addRow(new Object[]{x.receiptNo(), x.time.format(f), x.cashier, x.customer, x.itemsSummary(),
                    x.itemCount(), Theme.peso(x.subtotal), Theme.peso(x.discountAmt), Theme.peso(x.total),
                    Theme.peso(x.payment), x.method, Theme.peso(x.change)});
        }

        List<String> labels = p.bucketLabels(d);
        int n = labels.size();
        double[] amt = new double[n], dc = new double[n];
        int[] tx = new int[n], it = new int[n];
        for (Sale x : current) {
            int i = p.bucketIndex(x.time, d);
            if (i < 0 || i >= n) continue;
            amt[i] += x.total;
            dc[i] += x.discountAmt;
            tx[i]++;
            it[i] += x.itemCount();
        }
        summaryModel.setRowCount(0);
        List<Double> series = new ArrayList<>();
        for (int i = 0; i < n; i++) {
            series.add(amt[i]);
            summaryModel.addRow(new Object[]{labels.get(i), tx[i], it[i], Theme.peso(dc[i]), Theme.peso(amt[i])});
        }
        summaryModel.addRow(new Object[]{"TOTAL", current.size(), items, Theme.peso(disc), Theme.peso(total)});
        salesChart.setTitle("Sales – " + p.label.toLowerCase() + " (" + p.describe(d) + ")");
        salesChart.setData(labels, series);

        Map<String, Integer> qty = new HashMap<>();
        for (Sale x : current) for (SaleItem i : x.items) qty.merge(i.name, i.qty, Integer::sum);
        List<Map.Entry<String, Integer>> top = new ArrayList<>(qty.entrySet());
        top.sort((a, b) -> b.getValue() - a.getValue());
        List<String> tl = new ArrayList<>();
        List<Double> tv = new ArrayList<>();
        for (int i = 0; i < Math.min(8, top.size()); i++) {
            tl.add(top.get(i).getKey());
            tv.add((double) top.get(i).getValue());
        }
        topChart.setData(tl, tv);
    }

    private void export() {
        JFileChooser fc = new JFileChooser();
        Period p = (Period) periodBox.getSelectedItem();
        fc.setSelectedFile(new File("dailynest_sales_" + p.label.toLowerCase() + "_" + selectedDate() + ".csv"));
        if (fc.showSaveDialog(this) != JFileChooser.APPROVE_OPTION) return;
        List<String> lines = new ArrayList<>();
        lines.add("Receipt,Date & Time,Cashier,Customer,Product,Qty,Unit price,Line total,Discount label,Discount,Sale total,Payment,Method,Change");
        for (Sale s : current) {
            for (SaleItem i : s.items) {
                lines.add(Csv.row(s.receiptNo(), s.time, s.cashier, s.customer, i.name, i.qty, i.unitPrice, i.lineTotal(),
                        s.discountLabel, s.discountAmt, s.total, s.payment, s.method, s.change));
            }
        }
        try {
            // UTF-8 BOM so Excel opens it with the right encoding
            Files.write(fc.getSelectedFile().toPath(), ("﻿" + String.join("\r\n", lines) + "\r\n").getBytes(StandardCharsets.UTF_8));
            JOptionPane.showMessageDialog(this, "Saved " + fc.getSelectedFile().getName() + " – open it in Microsoft Excel.",
                    "Export", JOptionPane.INFORMATION_MESSAGE);
        } catch (IOException ex) {
            JOptionPane.showMessageDialog(this, "Could not save: " + ex.getMessage(), "Export", JOptionPane.ERROR_MESSAGE);
        }
    }
}
