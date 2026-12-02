import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * A loan taken by a member. It follows a strict life cycle:
 *
 *   PENDING --approve()--> APPROVED --disburse()--> ACTIVE --repay() to zero--> CLEARED
 *      \
 *       --reject()--> REJECTED
 *
 * Any other move (e.g. repaying a PENDING loan) is refused. Overpayment is refused.
 */
public class Loan {

    /** The states a loan can be in. */
    public enum Status {
        PENDING, APPROVED, ACTIVE, CLEARED, REJECTED
    }

    private static int nextId = 1;

    private final String loanId;
    private final Member borrower;
    private final double principal;
    private final double interestRate;
    private final double totalPayable;
    private double amountPaid;
    private Status status;
    private final List<Transaction> history = new ArrayList<>();

    public Loan(Member borrower, double principal, double interestRate) {
        if (borrower == null) {
            throw new IllegalArgumentException("A loan must have a borrower.");
        }
        if (principal <= 0) {
            throw new IllegalArgumentException("Loan amount must be greater than zero.");
        }
        if (principal != Math.floor(principal)) {
            throw new IllegalArgumentException("Loan amount must be in whole shillings (no decimals).");
        }
        if (interestRate < 0 || interestRate > 1) {
            throw new IllegalArgumentException("Interest rate must be between 0% and 100%.");
        }
        this.loanId = String.format("LN%03d", nextId++);
        this.borrower = borrower;
        this.principal = principal;
        this.interestRate = interestRate;
        this.totalPayable = Math.round(principal * (1 + interestRate)); // flat interest
        this.amountPaid = 0;
        this.status = Status.PENDING;
    }

    // ------------------------------------------------------------------
    // Life-cycle transitions
    // ------------------------------------------------------------------

    public void approve() {
        requireStatus(Status.PENDING, "approve");
        if (!borrower.isActive()) {
            throw new IllegalStateException("Cannot approve: borrower " + borrower.getMemberId() + " is suspended.");
        }
        status = Status.APPROVED;
    }

    public void reject() {
        requireStatus(Status.PENDING, "reject");
        status = Status.REJECTED;
    }

    public void disburse() {
        requireStatus(Status.APPROVED, "disburse");
        status = Status.ACTIVE;
        history.add(new Transaction(Transaction.Type.LOAN_DISBURSEMENT, principal, getRemainingBalance()));
    }

    public void repay(double amount) {
        requireStatus(Status.ACTIVE, "repay");
        if (amount <= 0) {
            throw new IllegalArgumentException("Repayment amount must be greater than zero.");
        }
        if (amount != Math.floor(amount)) {
            throw new IllegalArgumentException("Repayment must be in whole shillings (no decimals).");
        }
        if (amount > getRemainingBalance()) {
            throw new IllegalStateException(String.format(
                    "Overpayment refused: only UGX %,.0f is remaining on loan %s.", getRemainingBalance(), loanId));
        }
        amountPaid += amount;
        history.add(new Transaction(Transaction.Type.LOAN_REPAYMENT, amount, getRemainingBalance()));
        if (getRemainingBalance() == 0) {
            status = Status.CLEARED;
        }
    }

    private void requireStatus(Status required, String action) {
        if (status != required) {
            throw new IllegalStateException("Cannot " + action + " loan " + loanId + ": it is " + status
                    + " (must be " + required + ").");
        }
    }

    // ------------------------------------------------------------------
    // Queries
    // ------------------------------------------------------------------

    /** True while the loan still counts against the member's borrowing limit. */
    public boolean isOpen() {
        return status == Status.PENDING || status == Status.APPROVED || status == Status.ACTIVE;
    }

    public double getRemainingBalance() {
        return totalPayable - amountPaid;
    }

    public String getLoanId() {
        return loanId;
    }

    public Member getBorrower() {
        return borrower;
    }

    public double getPrincipal() {
        return principal;
    }

    public double getInterestRate() {
        return interestRate;
    }

    public double getTotalPayable() {
        return totalPayable;
    }

    public double getAmountPaid() {
        return amountPaid;
    }

    public Status getStatus() {
        return status;
    }

    public List<Transaction> getHistory() {
        return Collections.unmodifiableList(history);
    }

    @Override
    public String toString() {
        return String.format("%s | Borrower: %s | Principal: UGX %,.0f | Interest: %.0f%% | "
                        + "Total payable: UGX %,.0f | Paid: UGX %,.0f | Remaining: UGX %,.0f | %s",
                loanId, borrower.getMemberId(), principal, interestRate * 100,
                totalPayable, amountPaid, getRemainingBalance(), status);
    }
}
