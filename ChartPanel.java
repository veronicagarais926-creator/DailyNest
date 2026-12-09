package dailynest;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Path2D;
import java.util.ArrayList;
import java.util.List;

/** Dependency-free bar / line chart used for the Graph and Reports Statistics features. */
class ChartPanel extends JPanel {
    enum Mode { BAR, LINE }

    private String title;
    private List<String> labels = new ArrayList<>();
    private List<Double> values = new ArrayList<>();
    private Mode mode = Mode.BAR;
    private boolean money = true;
    private Color color = Theme.PRIMARY;
    private int hover = -1;
    private final Rectangle plot = new Rectangle();

    ChartPanel(String title) {
        this.title = title;
        setOpaque(false);
        setPreferredSize(new Dimension(400, 280));
        ToolTipManager.sharedInstance().registerComponent(this);
        addMouseMotionListener(new MouseAdapter() {
            @Override
            public void mouseMoved(MouseEvent e) {
                int idx = indexAt(e.getX(), e.getY());
                if (idx != hover) {
                    hover = idx;
                    setToolTipText(idx < 0 ? null : labels.get(idx) + ": " + fmt(values.get(idx)));
                    repaint();
                }
            }

            @Override
            public void mouseExited(MouseEvent e) {
                hover = -1;
                repaint();
            }
        });
    }

    void setTitle(String t) {
        title = t;
        repaint();
    }

    void setMode(Mode m) {
        mode = m;
        repaint();
    }

    void setMoney(boolean m) {
        money = m;
    }

    void setColor(Color c) {
        color = c;
    }

    void setData(List<String> labels, List<Double> values) {
        this.labels = new ArrayList<>(labels);
        this.values = new ArrayList<>(values);
        hover = -1;
        repaint();
    }

    private String fmt(double v) {
        return money ? String.format("₱%,.2f", v) : String.format("%,.0f", v);
    }

    private String axisFmt(double v) {
        if (money) return v >= 1000 ? String.format("₱%,.0f", v) : String.format("₱%.0f", v);
        return String.format("%,.0f", v);
    }

    private int indexAt(int x, int y) {
        int n = values.size();
        if (n == 0 || !plot.contains(x, plot.y + 1) || y < plot.y - 10 || y > plot.y + plot.height + 30) return -1;
        int i = (int) ((x - plot.x) / ((double) plot.width / n));
        return i >= 0 && i < n ? i : -1;
    }

    private static double niceMax(double max) {
        if (max <= 0) return 1;
        double exp = Math.pow(10, Math.floor(Math.log10(max)));
        double f = max / exp;
        double nf = f <= 1 ? 1 : f <= 2 ? 2 : f <= 2.5 ? 2.5 : f <= 5 ? 5 : 10;
        return nf * exp;
    }

    @Override
    protected void paintComponent(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);
        int w = getWidth(), h = getHeight();

        g2.setColor(Color.WHITE);
        g2.fillRoundRect(0, 0, w - 1, h - 1, 16, 16);
        g2.setColor(Theme.BORDER);
        g2.drawRoundRect(0, 0, w - 1, h - 1, 16, 16);

        g2.setFont(Theme.H2);
        g2.setColor(Theme.TEXT);
        g2.drawString(title, 18, 30);

        int n = values.size();
        if (n == 0) {
            g2.setFont(Theme.BASE);
            g2.setColor(Theme.MUTED);
            g2.drawString("No data to display", 18, h / 2);
            g2.dispose();
            return;
        }

        g2.setFont(Theme.SMALL);
        FontMetrics fm = g2.getFontMetrics();
        double max = niceMax(values.stream().mapToDouble(Double::doubleValue).max().orElse(1));
        int left = fm.stringWidth(axisFmt(max)) + 18;
        plot.setBounds(left + 10, 50, Math.max(40, w - left - 32), Math.max(40, h - 50 - 42));

        // grid + y labels
        for (int i = 0; i <= 4; i++) {
            int y = plot.y + plot.height - (int) Math.round(plot.height * i / 4.0);
            g2.setColor(i == 0 ? new Color(0xCBD5E1) : new Color(0xEEF2F7));
            g2.drawLine(plot.x, y, plot.x + plot.width, y);
            g2.setColor(Theme.MUTED);
            String s = axisFmt(max * i / 4.0);
            g2.drawString(s, plot.x - 8 - fm.stringWidth(s), y + 4);
        }

        double slot = (double) plot.width / n;
        if (mode == Mode.BAR) {
            double bw = Math.min(slot * 0.62, 56);
            for (int i = 0; i < n; i++) {
                double bh = values.get(i) / max * plot.height;
                int x = (int) (plot.x + slot * i + (slot - bw) / 2);
                int y = (int) (plot.y + plot.height - bh);
                g2.setColor(i == hover ? color.darker() : color);
                if (bh >= 1) g2.fillRoundRect(x, y, (int) bw, (int) bh + 1, 8, 8);
                if (bh > 8) g2.fillRect(x, (int) (plot.y + plot.height - Math.min(bh, 8)), (int) bw, (int) Math.min(bh, 8));
            }
        } else {
            Path2D line = new Path2D.Double();
            Path2D area = new Path2D.Double();
            double[] px = new double[n], py = new double[n];
            for (int i = 0; i < n; i++) {
                px[i] = plot.x + slot * i + slot / 2;
                py[i] = plot.y + plot.height - values.get(i) / max * plot.height;
                if (i == 0) {
                    line.moveTo(px[i], py[i]);
                    area.moveTo(px[i], plot.y + plot.height);
                    area.lineTo(px[i], py[i]);
                } else {
                    line.lineTo(px[i], py[i]);
                    area.lineTo(px[i], py[i]);
                }
            }
            area.lineTo(px[n - 1], plot.y + plot.height);
            area.closePath();
            g2.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), 40));
            g2.fill(area);
            g2.setColor(color);
            g2.setStroke(new BasicStroke(2.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
            g2.draw(line);
            g2.setStroke(new BasicStroke(1f));
            for (int i = 0; i < n; i++) {
                int r = i == hover ? 6 : 4;
                g2.setColor(Color.WHITE);
                g2.fillOval((int) px[i] - r, (int) py[i] - r, r * 2, r * 2);
                g2.setColor(color);
                g2.drawOval((int) px[i] - r, (int) py[i] - r, r * 2, r * 2);
            }
        }

        // x labels (skip some when crowded)
        g2.setColor(Theme.MUTED);
        int maxLabelW = 0;
        for (String l : labels) maxLabelW = Math.max(maxLabelW, fm.stringWidth(l));
        int step = Math.max(1, (int) Math.ceil((maxLabelW + 10) / slot));
        for (int i = 0; i < n; i += step) {
            String l = labels.get(i);
            if (l.length() > 14) l = l.substring(0, 13) + "…";
            int cx = (int) (plot.x + slot * i + slot / 2);
            g2.drawString(l, cx - fm.stringWidth(l) / 2, plot.y + plot.height + 20);
        }

        // value badge on hover
        if (hover >= 0) {
            String s = fmt(values.get(hover));
            int bw = fm.stringWidth(s) + 16;
            int cx = (int) (plot.x + slot * hover + slot / 2);
            double v = values.get(hover) / max * plot.height;
            int by = Math.max(plot.y - 4, (int) (plot.y + plot.height - v) - 30);
            int bx = Math.min(Math.max(cx - bw / 2, 4), w - bw - 4);
            g2.setColor(Theme.SIDEBAR);
            g2.fillRoundRect(bx, by, bw, 22, 8, 8);
            g2.setColor(Color.WHITE);
            g2.drawString(s, bx + 8, by + 15);
        }
        g2.dispose();
    }
}
