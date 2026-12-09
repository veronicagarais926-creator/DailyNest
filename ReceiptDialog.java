package dailynest;

import javax.swing.*;
import java.awt.*;
import java.awt.print.PrinterException;

/** Shows a generated receipt and lets the cashier print it. */
class ReceiptDialog extends JDialog {
    ReceiptDialog(Window owner, Sale sale) {
        super(owner, "Receipt " + sale.receiptNo(), ModalityType.APPLICATION_MODAL);
        JTextArea area = new JTextArea(Receipt.format(sale));
        area.setFont(Theme.MONO);
        area.setEditable(false);
        area.setBorder(BorderFactory.createEmptyBorder(16, 20, 16, 20));
        area.setBackground(new Color(0xFFFEF7));

        JButton print = Theme.button("Print", Theme.PRIMARY);
        print.addActionListener(e -> {
            try {
                area.print();
            } catch (PrinterException ex) {
                JOptionPane.showMessageDialog(this, "Could not print: " + ex.getMessage(), "Print", JOptionPane.ERROR_MESSAGE);
            }
        });
        JButton close = Theme.outline("Close", Theme.MUTED);
        close.addActionListener(e -> dispose());

        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 10));
        buttons.add(close);
        buttons.add(print);

        JPanel root = new JPanel(new BorderLayout());
        root.add(new JScrollPane(area), BorderLayout.CENTER);
        root.add(buttons, BorderLayout.SOUTH);
        setContentPane(root);
        getRootPane().setDefaultButton(print);
        pack();
        setSize(Math.max(getWidth(), 460), Math.min(Math.max(getHeight(), 420), 720));
        setLocationRelativeTo(owner);
    }
}
