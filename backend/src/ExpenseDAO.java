import java.io.IOException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * DAO implemented on top of the mysql command-line client (no JDBC driver).
 */
public class ExpenseDAO {
    private final DatabaseConnection db;

    public ExpenseDAO(DatabaseConnection db) {
        this.db = db;
        try {
            ensureSchema();
        } catch (Exception e) {
            System.err.println("Failed to ensure schema: " + e.getMessage());
        }
    }

    private void ensureSchema() throws IOException, InterruptedException {
        String sql = "CREATE TABLE IF NOT EXISTS expenses (" +
                "id INT AUTO_INCREMENT PRIMARY KEY, " +
                "date DATE NOT NULL, " +
                "category VARCHAR(64), " +
                "description TEXT, " +
                "amount DECIMAL(10,2) NOT NULL, " +
                "payment_method VARCHAR(64), " +
                "tag VARCHAR(64), " +
                "created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP" +
                ")";
        db.execute(sql);
    }

    public boolean addExpense(Expense e) {
        String sql = String.format(
                "INSERT INTO expenses(date, category, description, amount, payment_method, tag) " +
                        "VALUES ('%s','%s','%s',%.2f,'%s','%s')",
                e.toDbDate(),
                DatabaseConnection.escape(e.getCategory()),
                DatabaseConnection.escape(e.getDescription()),
                e.getAmount(),
                DatabaseConnection.escape(e.getPaymentMethod()),
                DatabaseConnection.escape(e.getTag()));
        try {
            return db.execute(sql);
        } catch (Exception ex) {
            ex.printStackTrace();
            return false;
        }
    }

    public boolean updateExpense(Expense e) {
        if (e.getId() <= 0) return false;
        String sql = String.format(
                "UPDATE expenses SET date='%s', category='%s', description='%s', amount=%.2f, payment_method='%s', tag='%s' WHERE id=%d",
                e.toDbDate(),
                DatabaseConnection.escape(e.getCategory()),
                DatabaseConnection.escape(e.getDescription()),
                e.getAmount(),
                DatabaseConnection.escape(e.getPaymentMethod()),
                DatabaseConnection.escape(e.getTag()),
                e.getId());
        try {
            return db.execute(sql);
        } catch (Exception ex) {
            ex.printStackTrace();
            return false;
        }
    }

    public boolean deleteExpense(int id) {
        String sql = "DELETE FROM expenses WHERE id=" + id;
        try {
            return db.execute(sql);
        } catch (Exception ex) {
            ex.printStackTrace();
            return false;
        }
    }

    public List<Expense> getAll() {
        String sql = "SELECT id, date, category, description, amount, payment_method, tag FROM expenses ORDER BY date DESC, id DESC";
        return readExpenses(sql);
    }

    public List<Expense> search(String keyword) {
        String esc = DatabaseConnection.escape(keyword);
        String sql = String.format(
                "SELECT id, date, category, description, amount, payment_method, tag FROM expenses " +
                        "WHERE category LIKE '%%%s%%' OR description LIKE '%%%s%%' OR tag LIKE '%%%s%%' " +
                        "ORDER BY date DESC", esc, esc, esc);
        return readExpenses(sql);
    }

    public List<Expense> filterByCategory(String category) {
        String esc = DatabaseConnection.escape(category);
        String sql = String.format(
                "SELECT id, date, category, description, amount, payment_method, tag FROM expenses WHERE category='%s' ORDER BY date DESC",
                esc);
        return readExpenses(sql);
    }

    public double totalSpent() {
        String sql = "SELECT IFNULL(SUM(amount),0) FROM expenses";
        try {
            List<String> lines = db.query(sql);
            if (!lines.isEmpty()) {
                return Double.parseDouble(lines.get(0));
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return 0.0;
    }

    public Map<String, Double> monthlyTotals() {
        String sql = "SELECT DATE_FORMAT(date,'%Y-%m'), IFNULL(SUM(amount),0) FROM expenses GROUP BY 1 ORDER BY 1 DESC";
        Map<String, Double> map = new HashMap<>();
        try {
            for (String line : db.query(sql)) {
                String[] parts = line.split("\t");
                if (parts.length >= 2) {
                    map.put(parts[0], Double.parseDouble(parts[1]));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return map;
    }

    public Map<String, Double> topCategories() {
        String sql = "SELECT category, IFNULL(SUM(amount),0) FROM expenses GROUP BY category ORDER BY 2 DESC LIMIT 5";
        Map<String, Double> map = new HashMap<>();
        try {
            for (String line : db.query(sql)) {
                String[] parts = line.split("\t");
                if (parts.length >= 2) {
                    map.put(parts[0], Double.parseDouble(parts[1]));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return map;
    }

    private List<Expense> readExpenses(String sql) {
        List<Expense> list = new ArrayList<>();
        try {
            for (String line : db.query(sql)) {
                String[] parts = line.split("\t", -1);
                if (parts.length >= 7) {
                    int id = Integer.parseInt(parts[0]);
                    LocalDate date = LocalDate.parse(parts[1]);
                    String category = parts[2];
                    String description = parts[3];
                    double amount = Double.parseDouble(parts[4]);
                    String paymentMethod = parts[5];
                    String tag = parts[6];
                    list.add(new Expense(id, date, category, description, amount, paymentMethod, tag));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
        return list;
    }
}
