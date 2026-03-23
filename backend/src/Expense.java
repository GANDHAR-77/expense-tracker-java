import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

/**
 * Simple Expense model used by both backend DAO and Swing UI.
 */
public class Expense {
    private int id;
    private LocalDate date;
    private String category;
    private String description;
    private double amount;
    private String paymentMethod;
    private String tag;

    private static final DateTimeFormatter DB_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    public Expense(int id, LocalDate date, String category, String description,
                   double amount, String paymentMethod, String tag) {
        this.id = id;
        this.date = date;
        this.category = category;
        this.description = description;
        this.amount = amount;
        this.paymentMethod = paymentMethod;
        this.tag = tag;
    }

    public Expense(LocalDate date, String category, String description,
                   double amount, String paymentMethod, String tag) {
        this(-1, date, category, description, amount, paymentMethod, tag);
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public LocalDate getDate() {
        return date;
    }

    public void setDate(LocalDate date) {
        this.date = date;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getDescription() {
        return description;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public double getAmount() {
        return amount;
    }

    public void setAmount(double amount) {
        this.amount = amount;
    }

    public String getPaymentMethod() {
        return paymentMethod;
    }

    public void setPaymentMethod(String paymentMethod) {
        this.paymentMethod = paymentMethod;
    }

    public String getTag() {
        return tag;
    }

    public void setTag(String tag) {
        this.tag = tag;
    }

    public String toDbDate() {
        return date != null ? date.format(DB_FORMAT) : "";
    }

    @Override
    public String toString() {
        return "Expense{" +
                "id=" + id +
                ", date=" + date +
                ", category='" + category + '\'' +
                ", description='" + description + '\'' +
                ", amount=" + amount +
                ", paymentMethod='" + paymentMethod + '\'' +
                ", tag='" + tag + '\'' +
                '}';
    }
}
