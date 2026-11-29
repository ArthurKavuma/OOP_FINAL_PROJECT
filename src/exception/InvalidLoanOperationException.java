package exception;

/**
 * Checked domain exception thrown when an operation violates loan lifecycle
 * transitions, overpayment guardrails, or collateral/LTV security requirements.
 *
 * <p><b>OOP Pillar (State Encapsulation &amp; Data Integrity):</b> Replaces raw
 * state setters ({@code setStatus}, {@code setAmountPaid}) with guarded domain
 * transitions so illegal loan operations are rejected deterministically.</p>
 */
public class InvalidLoanOperationException extends Exception {

    /**
     * Constructs a new {@code InvalidLoanOperationException} with a detailed message.
     *
     * @param message description of the violated loan lifecycle or security rule
     */
    public InvalidLoanOperationException(String message) {
        super(message);
    }
}
