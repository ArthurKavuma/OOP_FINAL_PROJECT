import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * An immutable record of a single money movement (on an account or a loan).
 * All fields are final and there are no setters, so history can never be altered.
 */
public final class Transaction {

    /** The kinds of money movement SaveNest records. */
    public enum Type {
        DEPOSIT, WITHDRAWAL, INTEREST, LOAN_DISBURSEMENT, LOAN_REPAYMENT
    }

    private static final DateTimeFormatter FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static int nextId = 1;

    private final String transactionId;
    private final Type type;
    private final double amount;
    private final LocalDateTime timestamp;
    private final double balanceAfter;

    public Transaction(Type type, double amount, double balanceAfter) {
        if (type == null) {
            throw new IllegalArgumentException("Transaction type is required.");
        }
        if (amount <= 0) {
            throw new IllegalArgumentException("Transaction amount must be greater than zero.");
        }
        if (balanceAfter < 0) {
            throw new IllegalArgumentException("Balance after a transaction cannot be negative.");
        }
        this.transactionId = String.format("T%04d", nextId++);
        this.type = type;
        this.amount = amount;
        this.balanceAfter = balanceAfter;
        this.timestamp = LocalDateTime.now();
    }

    public String getTransactionId() {
        return transactionId;
    }

    public Type getType() {
        return type;
    }

    public double getAmount() {
        return amount;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }

    public double getBalanceAfter() {
        return balanceAfter;
    }

    @Override
    public String toString() {
        return String.format("%s | %s | %-17s | UGX %,15.0f | Balance after: UGX %,.0f",
                transactionId, timestamp.format(FORMAT), type, amount, balanceAfter);
    }
}
