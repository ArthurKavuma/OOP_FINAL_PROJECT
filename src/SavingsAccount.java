/**
 * A flexible savings account. Money can be withdrawn at any time, as long as
 * a minimum balance is always left in the account.
 */
public class SavingsAccount extends Account {

    public static final double MINIMUM_BALANCE = 10_000;
    private static final double ANNUAL_INTEREST_RATE = 0.05; // 5% per year

    public SavingsAccount(Member owner, double openingDeposit) {
        // The opening deposit is checked BEFORE the parent constructor runs,
        // so no account number is used up by an invalid attempt.
        super(owner, checkOpeningDeposit(openingDeposit));
        deposit(openingDeposit);
    }

    private static String checkOpeningDeposit(double openingDeposit) {
        if (openingDeposit < MINIMUM_BALANCE) {
            throw new IllegalArgumentException(String.format(
                    "Opening deposit for a Savings account must be at least UGX %,.0f.", MINIMUM_BALANCE));
        }
        return "SA"; // account number prefix
    }

    @Override
    public double calculateInterest() {
        return getBalance() * ANNUAL_INTEREST_RATE / 12;
    }

    @Override
    public String getAccountType() {
        return "Savings";
    }

    @Override
    protected boolean canWithdraw(double amount) {
        return getBalance() - amount >= MINIMUM_BALANCE;
    }

    @Override
    protected String getWithdrawalRule() {
        return String.format("Withdrawal refused: a Savings account must keep a minimum balance of UGX %,.0f. "
                + "You can withdraw at most UGX %,.0f.", MINIMUM_BALANCE, getBalance() - MINIMUM_BALANCE);
    }

    @Override
    protected String getExtraDetails() {
        return String.format(" | Rate: %.0f%% p.a. | Min balance: UGX %,.0f",
                ANNUAL_INTEREST_RATE * 100, MINIMUM_BALANCE);
    }
}
