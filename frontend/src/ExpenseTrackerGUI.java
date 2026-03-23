import javax.swing.*;
import javax.swing.border.EmptyBorder;
import javax.swing.table.DefaultTableModel;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.FileWriter;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;

public class ExpenseTrackerGUI extends JFrame {
    private final ExpenseDAO dao;
    private final DefaultTableModel model;
    private final JTable table;

    private final JFormattedTextField dateField;
    private final JTextField categoryField;
    private final JTextArea descriptionArea;
    private final JFormattedTextField amountField;
    private final JComboBox<String> paymentBox;
    private final JTextField tagField;
    private final JTextField searchField;
    private final JLabel totalLabel;
    private final JLabel topCatLabel;
    private final JLabel statusLabel;

    private static final DateTimeFormatter DATE_FMT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    public ExpenseTrackerGUI() {
        // Update DB credentials here if needed.
        DatabaseConnection db = new DatabaseConnection("localhost", "expense_tracker", "root", "Gandhar@13");
        this.dao = new ExpenseDAO(db);

        setTitle("Aura Expense Studio");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1050, 700);
        setLocationRelativeTo(null);

        GradientPanel content = new GradientPanel();
        content.setLayout(new BorderLayout(12, 12));
        content.setBorder(new EmptyBorder(12, 12, 12, 12));
        setContentPane(content);

        // ===== Left form =====
        JPanel formPanel = new JPanel();
        formPanel.setOpaque(false);
        formPanel.setLayout(new BoxLayout(formPanel, BoxLayout.Y_AXIS));
        formPanel.setBorder(new RoundedBorder(12, new Color(255, 255, 255, 60)));

        dateField = new JFormattedTextField(DATE_FMT.toFormat());
        dateField.setValue(LocalDate.now());
        categoryField = new JTextField();
        descriptionArea = new JTextArea(4, 20);
        descriptionArea.setLineWrap(true);
        amountField = new JFormattedTextField();
        paymentBox = new JComboBox<>(new String[]{"Cash", "Card", "UPI", "Bank", "Other"});
        tagField = new JTextField();

        formPanel.add(makeLabeled("Date (yyyy-MM-dd)", dateField));
        formPanel.add(makeLabeled("Category", categoryField));
        formPanel.add(makeLabeled("Description", new JScrollPane(descriptionArea)));
        formPanel.add(makeLabeled("Amount", amountField));
        formPanel.add(makeLabeled("Payment", paymentBox));
        formPanel.add(makeLabeled("Tag", tagField));

        JPanel formButtons = new JPanel(new GridLayout(2, 3, 8, 8));
        formButtons.setOpaque(false);
        JButton addBtn = new RoundedButton("Add");
        JButton updateBtn = new RoundedButton("Update");
        JButton deleteBtn = new RoundedButton("Delete");
        JButton clearBtn = new RoundedButton("Clear");
        JButton exportBtn = new RoundedButton("Export CSV");
        JButton refreshBtn = new RoundedButton("Refresh");
        formButtons.add(addBtn);
        formButtons.add(updateBtn);
        formButtons.add(deleteBtn);
        formButtons.add(clearBtn);
        formButtons.add(exportBtn);
        formButtons.add(refreshBtn);
        formPanel.add(Box.createVerticalStrut(8));
        formPanel.add(formButtons);

        // ===== Center table =====
        String[] cols = {"ID", "Date", "Category", "Description", "Amount", "Payment", "Tag"};
        model = new DefaultTableModel(cols, 0) {
            @Override
            public boolean isCellEditable(int row, int column) { return false; }
        };
        table = new JTable(model);
        table.setRowHeight(26);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                int row = table.getSelectedRow();
                if (row >= 0) {
                    loadRowToForm(row);
                }
            }
        });
        JScrollPane tableScroll = new JScrollPane(table);
        tableScroll.setBorder(new RoundedBorder(10, new Color(255, 255, 255, 50)));

        // ===== Top stats & search =====
        JPanel topPanel = new JPanel(new BorderLayout(10, 10));
        topPanel.setOpaque(false);
        totalLabel = new JLabel("Rs 0.00");
        topCatLabel = new JLabel("-");
        JPanel stats = new JPanel(new GridLayout(1, 2, 8, 8));
        stats.setOpaque(false);
        stats.add(makeStatCard("Total Spent", totalLabel));
        stats.add(makeStatCard("Top Category", topCatLabel));

        JPanel searchPanel = new JPanel(new BorderLayout(8, 8));
        searchPanel.setOpaque(false);
        searchField = new JTextField();
        JButton searchBtn = new RoundedButton("Search");
        JButton allBtn = new RoundedButton("Show All");
        searchBtn.addActionListener(e -> applySearch());
        allBtn.addActionListener(e -> loadTable());
        searchPanel.add(new JLabel("Search keyword (category/description/tag):"), BorderLayout.NORTH);
        JPanel searchBtns = new JPanel(new GridLayout(1,2,6,6));
        searchBtns.setOpaque(false);
        searchBtns.add(searchBtn);
        searchBtns.add(allBtn);
        searchPanel.add(searchField, BorderLayout.CENTER);
        searchPanel.add(searchBtns, BorderLayout.EAST);

        topPanel.add(stats, BorderLayout.CENTER);
        topPanel.add(searchPanel, BorderLayout.SOUTH);

        // ===== Status bar =====
        statusLabel = new JLabel("Ready");
        statusLabel.setForeground(Color.WHITE);
        JPanel statusBar = new JPanel(new BorderLayout());
        statusBar.setOpaque(false);
        statusBar.setBorder(new EmptyBorder(4, 6, 4, 6));
        statusBar.add(statusLabel, BorderLayout.WEST);

        // ===== Layout =====
        content.add(topPanel, BorderLayout.NORTH);
        content.add(formPanel, BorderLayout.WEST);
        content.add(tableScroll, BorderLayout.CENTER);
        content.add(statusBar, BorderLayout.SOUTH);

        // ===== Listeners =====
        addBtn.addActionListener(this::handleAdd);
        updateBtn.addActionListener(this::handleUpdate);
        deleteBtn.addActionListener(this::handleDelete);
        clearBtn.addActionListener(e -> clearForm());
        refreshBtn.addActionListener(e -> loadTable());
        exportBtn.addActionListener(e -> exportCsv());

        loadTable();
    }

    private JPanel makeStatCard(String title, JLabel valueLabel) {
        JPanel p = new JPanel(new BorderLayout());
        p.setOpaque(false);
        p.setBorder(new RoundedBorder(12, new Color(0,0,0,40)));
        JLabel t = new JLabel(title);
        t.setForeground(Color.WHITE);
        t.setFont(t.getFont().deriveFont(Font.BOLD, 13f));
        valueLabel.setForeground(new Color(255, 235, 200));
        valueLabel.setFont(valueLabel.getFont().deriveFont(Font.BOLD, 18f));
        p.add(t, BorderLayout.NORTH);
        p.add(valueLabel, BorderLayout.CENTER);
        return p;
    }

    private JPanel makeLabeled(String label, Component field) {
        JPanel p = new JPanel();
        p.setOpaque(false);
        p.setLayout(new BorderLayout(6, 4));
        JLabel l = new JLabel(label);
        l.setForeground(Color.WHITE);
        p.add(l, BorderLayout.NORTH);
        p.add(field, BorderLayout.CENTER);
        return p;
    }

    private void loadRowToForm(int row) {
        dateField.setText(model.getValueAt(row, 1).toString());
        categoryField.setText(model.getValueAt(row, 2).toString());
        descriptionArea.setText(model.getValueAt(row, 3).toString());
        amountField.setText(model.getValueAt(row, 4).toString());
        paymentBox.setSelectedItem(model.getValueAt(row, 5).toString());
        tagField.setText(model.getValueAt(row, 6).toString());
    }

    private Expense readForm(boolean requireId) {
        try {
            String dateText = dateField.getText().trim();
            LocalDate date = LocalDate.parse(dateText, DATE_FMT);
            double amount = Double.parseDouble(amountField.getText().trim());
            if (amount < 0) throw new IllegalArgumentException("Amount must be positive");
            String category = categoryField.getText().trim();
            String desc = descriptionArea.getText().trim();
            String payment = (String) paymentBox.getSelectedItem();
            String tag = tagField.getText().trim();
            int id = -1;
            if (requireId) {
                int row = table.getSelectedRow();
                if (row < 0) throw new IllegalArgumentException("Select a row first");
                id = Integer.parseInt(model.getValueAt(row, 0).toString());
            }
            return new Expense(id, date, category, desc, amount, payment, tag);
        } catch (Exception ex) {
            JOptionPane.showMessageDialog(this, "Invalid input: " + ex.getMessage(), "Validation", JOptionPane.WARNING_MESSAGE);
            return null;
        }
    }

    private void handleAdd(ActionEvent e) {
        Expense exp = readForm(false);
        if (exp != null && dao.addExpense(exp)) {
            loadTable();
            clearForm();
        } else {
            statusLabel.setText("Add failed. Check MySQL connection.");
        }
    }

    private void handleUpdate(ActionEvent e) {
        Expense exp = readForm(true);
        if (exp != null && dao.updateExpense(exp)) {
            loadTable();
        } else {
            statusLabel.setText("Update failed. Check MySQL connection.");
        }
    }

    private void handleDelete(ActionEvent e) {
        int row = table.getSelectedRow();
        if (row < 0) {
            JOptionPane.showMessageDialog(this, "Select a row to delete", "Delete", JOptionPane.INFORMATION_MESSAGE);
            return;
        }
        int id = Integer.parseInt(model.getValueAt(row, 0).toString());
        int confirm = JOptionPane.showConfirmDialog(this, "Delete expense #" + id + "?", "Confirm", JOptionPane.YES_NO_OPTION);
        if (confirm == JOptionPane.YES_OPTION && dao.deleteExpense(id)) {
            loadTable();
            clearForm();
        } else if (confirm == JOptionPane.YES_OPTION) {
            statusLabel.setText("Delete failed. Check MySQL connection.");
        }
    }

    private void loadTable() {
        model.setRowCount(0);
        List<Expense> expenses = dao.getAll();
        for (Expense e : expenses) {
            model.addRow(new Object[]{e.getId(), e.toDbDate(), e.getCategory(), e.getDescription(), e.getAmount(), e.getPaymentMethod(), e.getTag()});
        }
        updateStats();
        statusLabel.setText("Loaded " + expenses.size() + " rows");
        if (expenses.isEmpty()) {
            statusLabel.setText("No data. If unexpected, check DB credentials / MySQL availability.");
        }
    }

    private void applySearch() {
        String key = searchField.getText().trim();
        if (key.isEmpty()) {
            loadTable();
            return;
        }
        model.setRowCount(0);
        List<Expense> results = dao.search(key);
        for (Expense e : results) {
            model.addRow(new Object[]{e.getId(), e.toDbDate(), e.getCategory(), e.getDescription(), e.getAmount(), e.getPaymentMethod(), e.getTag()});
        }
        updateStats();
        statusLabel.setText("Search returned " + results.size() + " rows");
    }

    private void updateStats() {
        double total = dao.totalSpent();
        // Fallback: compute from the visible table if CLI query fails silently.
        if (total <= 0 && model.getRowCount() > 0) {
            double calc = 0;
            for (int i = 0; i < model.getRowCount(); i++) {
                Object v = model.getValueAt(i, 4);
                if (v != null) {
                    try { calc += Double.parseDouble(v.toString()); } catch (NumberFormatException ignored) {}
                }
            }
            total = calc;
        }
        totalLabel.setText(String.format("Rs %.2f", total));

        Map<String, Double> top = dao.topCategories();
        String label = top.isEmpty() ? "-" : top.entrySet().iterator().next().getKey();
        topCatLabel.setText(label);
    }

    private void clearForm() {
        dateField.setText(LocalDate.now().format(DATE_FMT));
        categoryField.setText("");
        descriptionArea.setText("");
        amountField.setText("");
        paymentBox.setSelectedIndex(0);
        tagField.setText("");
        table.clearSelection();
    }

    private void exportCsv() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle("Save expenses as CSV");
        int res = chooser.showSaveDialog(this);
        if (res == JFileChooser.APPROVE_OPTION) {
            try (FileWriter fw = new FileWriter(chooser.getSelectedFile())) {
                fw.write("id,date,category,description,amount,payment,tag\n");
                for (int i = 0; i < model.getRowCount(); i++) {
                    fw.write(model.getValueAt(i,0)+","+model.getValueAt(i,1)+","+
                            escapeCsv(model.getValueAt(i,2))+","+
                            escapeCsv(model.getValueAt(i,3))+","+
                            model.getValueAt(i,4)+","+
                            model.getValueAt(i,5)+","+
                            escapeCsv(model.getValueAt(i,6))+"\n");
                }
                JOptionPane.showMessageDialog(this, "Exported successfully");
            } catch (IOException ex) {
                JOptionPane.showMessageDialog(this, "Failed: " + ex.getMessage());
            }
        }
    }

    private String escapeCsv(Object v) {
        String s = v == null ? "" : v.toString();
        if (s.contains(",") || s.contains("\n")) {
            return '"' + s.replace("\"", "\"\"") + '"';
        }
        return s;
    }

    // === Painting helpers ===
    private static class GradientPanel extends JPanel {
        @Override
        protected void paintComponent(Graphics g) {
            super.paintComponent(g);
            Graphics2D g2 = (Graphics2D) g;
            GradientPaint gp = new GradientPaint(0, 0, new Color(24, 44, 68), getWidth(), getHeight(), new Color(43, 108, 119));
            g2.setPaint(gp);
            g2.fillRect(0, 0, getWidth(), getHeight());
        }
    }

    private static class RoundedBorder extends EmptyBorder {
        private final int radius;
        private final Color color;
        public RoundedBorder(int radius, Color color) {
            super(10,10,10,10);
            this.radius = radius;
            this.color = color;
        }
        @Override
        public void paintBorder(Component c, Graphics g, int x, int y, int width, int height) {
            Graphics2D g2 = (Graphics2D) g;
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(color);
            g2.drawRoundRect(x, y, width-1, height-1, radius, radius);
        }
    }

    private static class RoundedButton extends JButton {
        public RoundedButton(String text) {
            super(text);
            setFocusPainted(false);
            setForeground(Color.WHITE);
            setBackground(new Color(255, 140, 66));
            setBorder(BorderFactory.createEmptyBorder(8, 12, 8, 12));
            setContentAreaFilled(false);
        }
        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D g2 = (Graphics2D) g.create();
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            g2.setColor(getModel().isPressed() ? getBackground().darker() : getBackground());
            g2.fillRoundRect(0,0,getWidth(),getHeight(),14,14);
            g2.setColor(Color.WHITE);
            g2.drawString(getText(), 12, getHeight()/2 + 4);
            g2.dispose();
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new ExpenseTrackerGUI().setVisible(true));
    }
}
