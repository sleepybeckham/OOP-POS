import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.*;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.text.NumberFormat;
import java.util.Locale;

public class POSframe extends JFrame {

    private final DefaultTableModel tableModel;
    private final JTable orderTable;
    private final JTextField txtQuantity;
    private final JTextField txtCash;
    private final JLabel lblSubTotal;
    private final JLabel lblVAT;
    private final JLabel lblTotal;
    private final JLabel lblChange;
    private final JComboBox<String> cbPayment;
    private final NumberFormat currencyFormat = NumberFormat.getCurrencyInstance(new Locale("en", "PH")); // PHP locale-ish

    // Items with prices
    private static class Item {
        final String name;
        final BigDecimal price;
        Item(String n, BigDecimal p) { name = n; price = p; }
    }

    private final Item[] items = new Item[] {
            new Item("Burger", new BigDecimal("55.00")),
            new Item("Chicken", new BigDecimal("96.00")),
            new Item("Iced Coffee", new BigDecimal("79.00")),
            new Item("Spaghetti", new BigDecimal("75.00")),
            new Item("Fries", new BigDecimal("59.00")),
            new Item("Dessert", new BigDecimal("125.00"))
    };

    // VAT rate - change if needed
    private final BigDecimal VAT_RATE = new BigDecimal("0.12");

    public POSframe() {
        setTitle("OOP-POS");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1100, 700);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(8,8));
        JPanel main = new JPanel(new BorderLayout(8,8));
        main.setBorder(new EmptyBorder(10,10,10,10));
        add(main, BorderLayout.CENTER);

        // Left: Order table
        tableModel = new DefaultTableModel(new Object[]{"Product", "Qty", "Price", "Total"}, 0) {
            @Override public boolean isCellEditable(int row, int column) { return false; }
        };
        orderTable = new JTable(tableModel);
        JScrollPane scroll = new JScrollPane(orderTable);
        scroll.setPreferredSize(new Dimension(280, 400));
        JPanel left = new JPanel(new BorderLayout());
        left.add(scroll, BorderLayout.CENTER);

        main.add(left, BorderLayout.WEST);

        // Center: item panel + control buttons
        JPanel center = new JPanel(new BorderLayout(10,10));
        main.add(center, BorderLayout.CENTER);

        // Top control buttons
        JPanel controls = new JPanel(new GridLayout(2,3,10,10));
        JButton btnRemove = new JButton("Remove");
        JButton btnReset  = new JButton("Reset");
        JButton btnPay    = new JButton("Pay");
        JButton btnExit   = new JButton("Exit");
        controls.add(btnRemove);
        controls.add(btnReset);
        controls.add(new JLabel()); // spacer
        controls.add(btnPay);
        controls.add(btnExit);
        center.add(controls, BorderLayout.NORTH);

        // Middle: items grid
        JPanel itemsPanel = new JPanel(new GridLayout(2,3,20,20));
        for (int i=0;i<items.length;i++) {
            Item it = items[i];
            JButton b = new JButton("<html><center>"+it.name+"<br/>" + currencyFormat.format(it.price) + "</center></html>");
            b.setFont(b.getFont().deriveFont(Font.BOLD, 16f));
            b.addActionListener(e -> addItemToOrder(it));
            itemsPanel.add(b);
        }
        center.add(itemsPanel, BorderLayout.CENTER);

        // Right: keypad and payment area
        JPanel right = new JPanel(new BorderLayout(8,8));
        main.add(right, BorderLayout.EAST);

        // Numeric keypad
        JPanel keypad = new JPanel(new GridLayout(4,3,8,8));
        String[] keys = {"7","8","9","4","5","6","1","2","3","0",".","C"};
        for (String k : keys) {
            JButton kb = new JButton(k);
            kb.setFont(kb.getFont().deriveFont(Font.BOLD, 20f));
            kb.addActionListener(e -> onKeypadPress(k));
            keypad.add(kb);
        }
        right.add(keypad, BorderLayout.CENTER);

        // Bottom of right: Payment details
        JPanel paymentPanel = new JPanel(new GridLayout(6,2,6,6));
        paymentPanel.setBorder(BorderFactory.createTitledBorder("Payment"));

        paymentPanel.add(new JLabel("Payment Method"));
        cbPayment = new JComboBox<>(new String[]{"Cash","Card"});
        paymentPanel.add(cbPayment);

        paymentPanel.add(new JLabel("Cash"));
        txtCash = new JTextField();
        paymentPanel.add(txtCash);

        paymentPanel.add(new JLabel("Change"));
        lblChange = new JLabel(" ");
        paymentPanel.add(lblChange);

        paymentPanel.add(new JLabel("Quantity"));
        txtQuantity = new JTextField();
        paymentPanel.add(txtQuantity);

        // Add Subtotal/VAT/Total area at left-bottom
        JPanel totals = new JPanel(new GridLayout(3,2,6,6));
        totals.setBorder(BorderFactory.createTitledBorder("Totals Summary"));
        totals.add(new JLabel("SubTotal"));
        lblSubTotal = new JLabel(currencyFormat.format(BigDecimal.ZERO));
        totals.add(lblSubTotal);
        totals.add(new JLabel("VAT (12%)"));
        lblVAT = new JLabel(currencyFormat.format(BigDecimal.ZERO));
        totals.add(lblVAT);
        totals.add(new JLabel("Total"));
        lblTotal = new JLabel(currencyFormat.format(BigDecimal.ZERO));
        totals.add(lblTotal);

        // Compose right-bottom area
        JPanel rightBottom = new JPanel(new BorderLayout(8,8));
        rightBottom.add(paymentPanel, BorderLayout.NORTH);
        rightBottom.add(totals, BorderLayout.SOUTH);
        right.add(rightBottom, BorderLayout.SOUTH);

        // Listeners & button actions
        btnRemove.addActionListener(e -> removeSelectedItem());
        btnReset.addActionListener(e -> resetAll());
        btnExit.addActionListener(e -> {
            int r = JOptionPane.showConfirmDialog(this, "Exit application?", "Confirm", JOptionPane.YES_NO_OPTION);
            if (r==JOptionPane.YES_OPTION) System.exit(0);
        });
        btnPay.addActionListener(e -> performPayment());

        // when payment method changes
        cbPayment.addActionListener(e -> {
            String method = (String)cbPayment.getSelectedItem();
            if ("Card".equals(method)) {
                txtCash.setText("");
                txtCash.setEnabled(false);
                lblChange.setText(currencyFormat.format(BigDecimal.ZERO));
            } else {
                txtCash.setEnabled(true);
            }
        });

        // If cash typed, compute change live
        txtCash.addKeyListener(new KeyAdapter() {
            public void keyReleased(KeyEvent e) {
                computeChange();
            }
        });

        // Focus behavior: numeric keypad types into Quantity if Quantity focused, else into Cash
        txtQuantity.addFocusListener(new FocusAdapter() {
            public void focusGained(FocusEvent e) {
                // nothing special
            }
        });

        // initial UI state
        cbPayment.setSelectedIndex(0);
        txtCash.setEnabled(true);

        // Add table selection listener to show quantity in txtQuantity
        orderTable.getSelectionModel().addListSelectionListener(e -> {
            int sel = orderTable.getSelectedRow();
            if (sel >= 0) {
                String qty = orderTable.getValueAt(sel,1).toString();
                txtQuantity.setText(qty);
            }
        });

        // Place totals panel to left bottom
        left.add(totals, BorderLayout.SOUTH);

        // pack and show
        setVisible(true);
    }

    private void onKeypadPress(String key) {
        // Determine which field currently has focus: Quantity or Cash.
        Component focused = KeyboardFocusManager.getCurrentKeyboardFocusManager().getFocusOwner();
        JTextField target;
        if (focused == txtQuantity) target = txtQuantity;
        else target = txtCash; // default target
        if (key.equals("C")) {
            target.setText("");
        } else {
            target.setText(target.getText() + key);
        }
        // update change if needed
        computeChange();
    }

    private void addItemToOrder(Item item) {
        BigDecimal qty = parseBigDecimal(txtQuantity.getText(), BigDecimal.ONE); // default 1
        if (qty.compareTo(BigDecimal.ZERO) <= 0) {
            JOptionPane.showMessageDialog(this, "Quantity must be greater than zero.", "Invalid quantity", JOptionPane.WARNING_MESSAGE);
            return;
        }

        // check if product already in table -> increase qty
        int foundRow = -1;
        for (int r = 0; r < tableModel.getRowCount(); r++) {
            if (tableModel.getValueAt(r,0).equals(item.name)) {
                foundRow = r;
                break;
            }
        }

        if (foundRow >= 0) {
            BigDecimal existingQty = parseBigDecimal(tableModel.getValueAt(foundRow,1).toString(), BigDecimal.ONE);
            BigDecimal newQty = existingQty.add(qty);
            BigDecimal total = item.price.multiply(newQty).setScale(2, RoundingMode.HALF_UP);
            tableModel.setValueAt(newQty.toPlainString(), foundRow, 1);
            tableModel.setValueAt(currencyFormat.format(item.price), foundRow, 2);
            tableModel.setValueAt(currencyFormat.format(total), foundRow, 3);
        } else {
            BigDecimal total = item.price.multiply(qty).setScale(2,RoundingMode.HALF_UP);
            tableModel.addRow(new Object[] {item.name, qty.toPlainString(), currencyFormat.format(item.price), currencyFormat.format(total)});
        }
        // reset qty to 1
        txtQuantity.setText("");
        recalcTotals();
    }

    private void removeSelectedItem() {
        int sel = orderTable.getSelectedRow();
        if (sel >= 0) {
            tableModel.removeRow(sel);
            recalcTotals();
        } else {
            JOptionPane.showMessageDialog(this, "Select an item to remove.", "No selection", JOptionPane.INFORMATION_MESSAGE);
        }
    }

    private void resetAll() {
        tableModel.setRowCount(0);
        txtQuantity.setText("");
        txtCash.setText("");
        lblSubTotal.setText(currencyFormat.format(BigDecimal.ZERO));
        lblVAT.setText(currencyFormat.format(BigDecimal.ZERO));
        lblTotal.setText(currencyFormat.format(BigDecimal.ZERO));
        lblChange.setText("");
    }

    private void performPayment() {
        if (tableModel.getRowCount() == 0) {
            JOptionPane.showMessageDialog(this, "No items to pay.", "Empty order", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        BigDecimal total = getTotal();
        String method = (String)cbPayment.getSelectedItem();
        if ("Cash".equals(method)) {
            BigDecimal cash = parseBigDecimal(txtCash.getText(), BigDecimal.ZERO);
            if (cash.compareTo(total) < 0) {
                JOptionPane.showMessageDialog(this, "Insufficient cash. Please enter amount >= total.", "Payment error", JOptionPane.ERROR_MESSAGE);
                return;
            }
            BigDecimal change = cash.subtract(total).setScale(2, RoundingMode.HALF_UP);
            lblChange.setText(currencyFormat.format(change));
        } else {
            // card
            lblChange.setText(currencyFormat.format(BigDecimal.ZERO));
        }

        int r = JOptionPane.showConfirmDialog(this, "Confirm payment of " + currencyFormat.format(total) + " ?", "Confirm Pay", JOptionPane.YES_NO_OPTION);
        if (r == JOptionPane.YES_OPTION) {
            JOptionPane.showMessageDialog(this, "Payment successful. Thank you!");
            resetAll();
        }
    }

    private void computeChange() {
        if (!"Cash".equals(cbPayment.getSelectedItem())) return;
        BigDecimal total = getTotal();
        BigDecimal cash = parseBigDecimal(txtCash.getText(), BigDecimal.ZERO);
        if (cash.compareTo(total) >= 0) {
            BigDecimal change = cash.subtract(total).setScale(2,RoundingMode.HALF_UP);
            lblChange.setText(currencyFormat.format(change));
        } else {
            lblChange.setText(currencyFormat.format(BigDecimal.ZERO));
        }
    }

    // returns the current subtotal (sum of item totals), sets labels as well
    private void recalcTotals() {
        BigDecimal subtotal = BigDecimal.ZERO;
        for (int r = 0; r < tableModel.getRowCount(); r++) {
            // price column 3 is formatted; parse the numeric by reading qty & price
            String priceStr = tableModel.getValueAt(r,2).toString(); // formatted currency
            BigDecimal price = parseCurrencyFormatted(priceStr);
            BigDecimal qty = parseBigDecimal(tableModel.getValueAt(r,1).toString(), BigDecimal.ONE);
            subtotal = subtotal.add(price.multiply(qty));
        }
        subtotal = subtotal.setScale(2, RoundingMode.HALF_UP);
        BigDecimal vat = subtotal.multiply(VAT_RATE).setScale(2, RoundingMode.HALF_UP);
        BigDecimal total = subtotal.add(vat).setScale(2, RoundingMode.HALF_UP);

        lblSubTotal.setText(currencyFormat.format(subtotal));
        lblVAT.setText(currencyFormat.format(vat));
        lblTotal.setText(currencyFormat.format(total));
        computeChange();
    }

    // get total as BigDecimal (subtotal + vat)
    private BigDecimal getTotal() {
        String t = lblTotal.getText();
        return parseCurrencyFormatted(t);
    }

    private BigDecimal parseCurrencyFormatted(String formatted) {
        if (formatted == null || formatted.trim().isEmpty()) return BigDecimal.ZERO;
        // Remove currency symbols and grouping separators, keep dot
        String cleaned = formatted.replaceAll("[^0-9\\.-]", "");
        try {
            return new BigDecimal(cleaned).setScale(2, RoundingMode.HALF_UP);
        } catch (Exception ex) {
            return BigDecimal.ZERO;
        }
    }

    private BigDecimal parseBigDecimal(String s, BigDecimal fallback) {
        if (s == null) return fallback;
        s = s.trim();
        if (s.isEmpty()) return fallback;
        try {
            // allow comma separators
            String cleaned = s.replaceAll("[^0-9\\.-]", "");
            return new BigDecimal(cleaned);
        } catch (Exception ex) {
            return fallback;
        }
    }

    public static void main(String[] args) {
        // set look and feel
        try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); } catch (Exception ignored) {}
        SwingUtilities.invokeLater(POSframe::new);
    }
}
