package dailynest;

import javax.swing.*;
import javax.swing.table.DefaultTableCellRenderer;
import javax.swing.table.DefaultTableModel;
import javax.swing.table.JTableHeader;
import javax.swing.text.JTextComponent;
import java.awt.*;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

/** Colours, fonts and small helpers so every screen shares one modern look. */
final class Theme {
    static final Color BG = new Color(0xF1F5F9);
    static final Color SIDEBAR = new Color(0x0F172A);
    static final Color PRIMARY = new Color(0x4F46E5);
    static final Color ACCENT = new Color(0x14B8A6);
    static final Color DANGER = new Color(0xEF4444);
    static final Color SUCCESS = new Color(0x10B981);
    static final Color WARN = new Color(0xF59E0B);
    static final Color TEXT = new Color(0x0F172A);
    static final Color MUTED = new Color(0x64748B);
    static final Color BORDER = new Color(0xE2E8F0);

    static final Font BASE = new Font("SansSerif", Font.PLAIN, 14);
    static final Font BOLD = BASE.deriveFont(Font.BOLD);
    static final Font H1 = BASE.deriveFont(Font.BOLD, 24f);
    static final Font H2 = BASE.deriveFont(Font.BOLD, 17f);
    static final Font SMALL = BASE.deriveFont(12f);
    static final Font BIG = BASE.deriveFont(Font.BOLD, 28f);
    static final Font MONO = new Font(Font.MONOSPACED, Font.PLAIN, 13);

    private Theme() {}

    static void install() {
        for (Object k : Collections.list(UIManager.getDefaults().keys())) {
            if (k instanceof String s && s.endsWith(".font")) UIManager.put(s, BASE);
        }
        UIManager.put("OptionPane.background", Color.WHITE);
        UIManager.put("Panel.background", Color.WHITE);
        UIManager.put("ToolTip.font", SMALL);
    }

    static String peso(double v) {
        return String.format("₱%,.2f", v);
    }

    static JLabel label(String text, Font font, Color color) {
        JLabel l = new JLabel(text);
        l.setFont(font);
        l.setForeground(color);
        return l;
    }

    static <T extends JTextComponent> T style(T f) {
        f.setFont(BASE);
        f.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createLineBorder(BORDER, 1, true),
                BorderFactory.createEmptyBorder(7, 10, 7, 10)));
        return f;
    }

    static JButton button(String text, Color color) {
        return new RoundButton(text, color, false);
    }

    static JButton outline(String text, Color color) {
        return new RoundButton(text, color, true);
    }

    // ------------------------------------------------------------------ components

    static class RoundButton extends JButton {
        private final Color color;
        private final boolean outline;

        RoundButton(String text, Color color, boolean outline) {
            super(text);
            this.color = color;
            this.outline = outline;
            setContentAreaFilled(false);
            setBorderPainted(false);
            setFocusPainted(false);
            setOpaque(false);
            setRolloverEnabled(true);
            setFont(BOLD);
            setForeground(outline ? color : Color.WHITE);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setBorder(BorderFactory.createEmptyBorder(9, 18, 9, 18));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            Color c = color;
            if (!isEnabled()) c = new Color(0xCBD5E1);
            else if (getModel().isPressed()) c = c.darker();
            else if (getModel().isRollover()) c = outline ? c : c.brighter();
            if (outline) {
                g2.setColor(getModel().isRollover() && isEnabled() ? new Color(0xF8FAFC) : Color.WHITE);
                g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                g2.setColor(c);
                g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 12, 12);
                setForeground(c);
            } else {
                g2.setColor(c);
                g2.fillRoundRect(0, 0, getWidth(), getHeight(), 12, 12);
            }
            g2.dispose();
            super.paintComponent(g);
        }
    }

    static class RoundPanel extends JPanel {
        RoundPanel(LayoutManager layout) {
            super(layout);
            setOpaque(false);
            setBorder(BorderFactory.createEmptyBorder(16, 16, 16, 16));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(Color.WHITE);
            g2.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
            g2.setColor(BORDER);
            g2.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, 16, 16);
            g2.dispose();
            super.paintComponent(g);
        }
    }

    static RoundPanel card() {
        return new RoundPanel(new BorderLayout());
    }

    /** A KPI tile: small caption, big value, coloured accent bar on the left. */
    static JPanel statCard(String caption, JLabel value, Color accent) {
        RoundPanel p = new RoundPanel(new BorderLayout(0, 4));
        p.setBorder(BorderFactory.createEmptyBorder(14, 22, 14, 14));
        value.setFont(BIG);
        value.setForeground(TEXT);
        p.add(label(caption, SMALL, MUTED), BorderLayout.NORTH);
        p.add(value, BorderLayout.CENTER);
        JPanel bar = new JPanel();
        bar.setBackground(accent);
        bar.setPreferredSize(new Dimension(5, 10));
        p.add(bar, BorderLayout.WEST);
        // keep bar flush with the card's left edge
        p.setBorder(BorderFactory.createEmptyBorder(14, 0, 14, 14));
        JPanel inner = new JPanel(new BorderLayout(0, 4));
        inner.setOpaque(false);
        inner.setBorder(BorderFactory.createEmptyBorder(0, 14, 0, 0));
        inner.add(label(caption, SMALL, MUTED), BorderLayout.NORTH);
        inner.add(value, BorderLayout.CENTER);
        p.removeAll();
        p.add(bar, BorderLayout.WEST);
        p.add(inner, BorderLayout.CENTER);
        return p;
    }

    // ------------------------------------------------------------------ tables

    static DefaultTableModel model(String... columns) {
        return new DefaultTableModel(columns, 0) {
            @Override
            public boolean isCellEditable(int r, int c) {
                return false;
            }
        };
    }

    static JTable table(DefaultTableModel m, int... rightAligned) {
        Set<Integer> right = new HashSet<>();
        for (int c : rightAligned) right.add(c);
        JTable t = new JTable(m);
        t.setRowHeight(34);
        t.setShowGrid(false);
        t.setIntercellSpacing(new Dimension(0, 0));
        t.setFillsViewportHeight(true);
        t.setSelectionBackground(new Color(0xE0E7FF));
        t.setSelectionForeground(TEXT);
        t.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        t.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable tb, Object v, boolean sel, boolean foc, int row, int col) {
                JLabel l = (JLabel) super.getTableCellRendererComponent(tb, v, sel, false, row, col);
                l.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));
                l.setHorizontalAlignment(right.contains(col) ? RIGHT : LEFT);
                l.setBackground(sel ? tb.getSelectionBackground() : (row % 2 == 0 ? Color.WHITE : new Color(0xF8FAFC)));
                String s = String.valueOf(v);
                Color fg = TEXT;
                if (s.equals("Out of stock") || s.equals("Disabled")) fg = DANGER;
                else if (s.equals("Low stock")) fg = new Color(0xB45309);
                else if (s.equals("In stock") || s.equals("Active")) fg = new Color(0x047857);
                else if (s.equals("TOTAL")) l.setFont(BOLD);
                l.setForeground(fg);
                return l;
            }
        });
        JTableHeader h = t.getTableHeader();
        h.setReorderingAllowed(false);
        h.setPreferredSize(new Dimension(0, 38));
        h.setDefaultRenderer((tb, v, s, f, r, c) -> {
            JLabel l = new JLabel(String.valueOf(v));
            l.setOpaque(true);
            l.setBackground(BG);
            l.setForeground(MUTED);
            l.setFont(BOLD.deriveFont(12f));
            l.setHorizontalAlignment(right.contains(c) ? SwingConstants.RIGHT : SwingConstants.LEFT);
            l.setBorder(BorderFactory.createCompoundBorder(
                    BorderFactory.createMatteBorder(0, 0, 1, 0, BORDER),
                    BorderFactory.createEmptyBorder(0, 12, 0, 12)));
            return l;
        });
        return t;
    }

    static JScrollPane scroll(JComponent c) {
        JScrollPane sp = new JScrollPane(c);
        sp.setBorder(BorderFactory.createLineBorder(BORDER));
        sp.getViewport().setBackground(Color.WHITE);
        return sp;
    }

    static void sizeColumns(JTable t, int... widths) {
        for (int i = 0; i < widths.length && i < t.getColumnCount(); i++) {
            t.getColumnModel().getColumn(i).setPreferredWidth(widths[i]);
        }
    }
}
