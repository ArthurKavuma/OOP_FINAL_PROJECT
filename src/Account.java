import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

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

    public List<Transaction> getTransactionHistory() {
        return Collections.unmodifiableList(transactions);
    }

    public abstract double calculateInterest();

    public abstract String getAccountType();

    protected abstract boolean canWithdraw(double amount);

    protected abstract String getWithdrawalRule();

    protected void onMonthEnd() {
    }

    protected String getExtraDetails() {
        return "";
    }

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
