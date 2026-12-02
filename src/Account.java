import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Abstract base class for every SaveNest account.
 *
 * Encapsulation: the balance is private and has NO setter. It can only change
 * through deposit(), withdraw() and applyMonthlyInterest(), which all validate.
 *
 * Inheritance risk avoided: deposit(), withdraw() and applyMonthlyInterest() are
 * final (Template Method pattern). Subclasses cannot break the balance rules;
 * they only fill in the "hooks" below (calculateInterest, canWithdraw, ...).
 */
public abstract class Account {

    private static int nextNumber = 1001;

    private final String accountNumber;
    private final Member owner;
    private final LocalDate dateOpened;
    private final List<Transaction> transactions = new ArrayList<>();
    private double balance;

    protected Account(Member owner, String prefix) {
        if (owner == null) {
            throw new IllegalArgumentException("An account must have an owner.");
        }
        this.owner = owner;
        this.accountNumber = prefix + nextNumber++;
        this.dateOpened = LocalDate.now();
        this.balance = 0;
    }

    // ------------------------------------------------------------------
    // Public interface (same for every type of account)
    // ------------------------------------------------------------------

    public final void deposit(double amount) {
        validateAmount(amount);
        balance += amount;
        transactions.add(new Transaction(Transaction.Type.DEPOSIT, amount, balance));
    }

    public final void withdraw(double amount) {
        validateAmount(amount);
        if (amount > balance) {
            throw new IllegalStateException(String.format(
                    "Insufficient funds. Available balance is UGX %,.0f.", balance));
        }
        if (!canWithdraw(amount)) {
            throw new IllegalStateException(getWithdrawalRule());
        }
        balance -= amount;
        transactions.add(new Transaction(Transaction.Type.WITHDRAWAL, amount, balance));
    }

    /**
     * Runs the month-end process for this account. The interest amount comes from
     * the subclass (polymorphism), but the way it is credited is fixed here.
     *
     * @return the interest credited this month
     */
    public final double applyMonthlyInterest() {
        double interest = Math.round(calculateInterest());
        if (interest > 0) {
            balance += interest;
            transactions.add(new Transaction(Transaction.Type.INTEREST, interest, balance));
        }
        onMonthEnd();
        return interest;
    }

    public double getBalance() {
        return balance;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public Member getOwner() {
        return owner;
    }

    public LocalDate getDateOpened() {
        return dateOpened;
    }

    /** Returns a read-only view, so outside code cannot add or remove transactions. */
    public List<Transaction> getTransactionHistory() {
        return Collections.unmodifiableList(transactions);
    }

    // ------------------------------------------------------------------
    // Hooks that each subclass must / may provide (polymorphic behaviour)
    // ------------------------------------------------------------------

    /** Interest earned for one month on the current balance. */
    public abstract double calculateInterest();

    /** Human-readable account type, e.g. "Savings". */
    public abstract String getAccountType();

    /** Subclass-specific rule deciding whether a withdrawal is allowed. */
    protected abstract boolean canWithdraw(double amount);

    /** Message explaining the withdrawal rule when canWithdraw() says no. */
    protected abstract String getWithdrawalRule();

    /** Optional extra month-end work. Does nothing by default. */
    protected void onMonthEnd() {
    }

    /** Extra details shown in statements. Subclasses may add more. */
    protected String getExtraDetails() {
        return "";
    }

    // ------------------------------------------------------------------
    // Internal helpers (hidden implementation details)
    // ------------------------------------------------------------------

    private void validateAmount(double amount) {
        if (Double.isNaN(amount) || Double.isInfinite(amount)) {
            throw new IllegalArgumentException("Amount must be a real number.");
        }
        if (amount <= 0) {
            throw new IllegalArgumentException("Amount must be greater than zero.");
        }
        if (amount != Math.floor(amount)) {
            throw new IllegalArgumentException("Amount must be in whole shillings (no decimals).");
        }
    }

    @Override
    public String toString() {
        return String.format("[%s] %s | Balance: UGX %,.0f | Opened: %s%s",
                getAccountType(), accountNumber, balance, dateOpened, getExtraDetails());
    }
}
