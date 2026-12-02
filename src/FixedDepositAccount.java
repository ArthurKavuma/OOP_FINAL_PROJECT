/**
 * A fixed deposit account. It earns a higher interest rate, but money is
 * locked for a number of months. Each month-end run reduces the lock by one
 * month; withdrawals are only allowed once the account has matured.
 */
public class FixedDepositAccount extends Account {

    public static final double MINIMUM_DEPOSIT = 100_000;
    public static final int MAX_LOCK_MONTHS = 60;
    private static final double ANNUAL_INTEREST_RATE = 0.10; // 10% per year

    private final int lockPeriodMonths;
    private int remainingLockMonths;

    public FixedDepositAccount(Member owner, double amount, int lockPeriodMonths) {
        // Inputs are checked BEFORE the parent constructor runs,
        // so no account number is used up by an invalid attempt.
        super(owner, checkInputs(amount, lockPeriodMonths));
        this.lockPeriodMonths = lockPeriodMonths;
        this.remainingLockMonths = lockPeriodMonths;
        deposit(amount);
    }

    private static String checkInputs(double amount, int lockPeriodMonths) {
        if (lockPeriodMonths < 1 || lockPeriodMonths > MAX_LOCK_MONTHS) {
            throw new IllegalArgumentException(
                    "Lock period must be between 1 and " + MAX_LOCK_MONTHS + " months.");
        }
        if (amount < MINIMUM_DEPOSIT) {
            throw new IllegalArgumentException(String.format(
                    "A Fixed Deposit must be at least UGX %,.0f.", MINIMUM_DEPOSIT));
        }
        return "FD"; // account number prefix
    }

    public boolean isMatured() {
        return remainingLockMonths == 0;
    }

    public int getLockPeriodMonths() {
        return lockPeriodMonths;
    }

    public int getRemainingLockMonths() {
        return remainingLockMonths;
    }

    @Override
    public double calculateInterest() {
        return getBalance() * ANNUAL_INTEREST_RATE / 12;
    }

    @Override
    public String getAccountType() {
        return "Fixed Deposit";
    }

    @Override
    protected boolean canWithdraw(double amount) {
        return isMatured();
    }

    @Override
    protected String getWithdrawalRule() {
        return "Withdrawal refused: this Fixed Deposit is locked for " + remainingLockMonths
                + " more month(s).";
    }

    @Override
    protected void onMonthEnd() {
        if (remainingLockMonths > 0) {
            remainingLockMonths--;
        }
    }

    @Override
    protected String getExtraDetails() {
        String state = isMatured() ? "MATURED" : remainingLockMonths + " month(s) left";
        return String.format(" | Rate: %.0f%% p.a. | Lock: %d month(s), %s",
                ANNUAL_INTEREST_RATE * 100, lockPeriodMonths, state);
    }
}
