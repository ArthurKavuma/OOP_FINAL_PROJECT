package exception;

/**
 * Checked domain exception thrown when a withdrawal or savings-deducted loan
 * repayment would drop a {@code SavingsAccount} below its mandatory reserve floor.
 *
 * <p><b>OOP Pillar (Data Integrity &amp; Encapsulation):</b> Enforces the SACCO
 * minimum reserve rule ({@code UGX 10,000}) at the domain boundary and carries
 * structured diagnostic balances for clear reporting.</p>
 */
public class InsufficientBalanceException extends Exception {

    private final double currentBalance;
    private final double requestedAmount;
    private final double minimumReserve;

    /**
     * Constructs an {@code InsufficientBalanceException} with balance context.
     *
     * @param message         human-readable explanation of the reserve violation
     * @param currentBalance  current account balance in UGX before the rejected operation
     * @param requestedAmount requested withdrawal/deduction amount in UGX
     * @param minimumReserve  mandatory reserve floor in UGX that must remain untouched
     */
    public InsufficientBalanceException(
            String message,
            double currentBalance,
            double requestedAmount,
            double minimumReserve) {
        super(message);
        this.currentBalance = currentBalance;
        this.requestedAmount = requestedAmount;
        this.minimumReserve = minimumReserve;
    }

    public double getCurrentBalance() {
        return currentBalance;
    }

    public double getRequestedAmount() {
        return requestedAmount;
    }

    public double getMinimumReserve() {
        return minimumReserve;
    }
}
