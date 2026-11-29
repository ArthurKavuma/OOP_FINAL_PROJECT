package model;

/**
 * Type-safe lifecycle states for a SaveNest SACCO {@link Loan}.
 *
 * <p><b>OOP Pillar (Abstraction &amp; Data Integrity):</b> Constrains loans to four
 * legal states ({@code PENDING -> ACTIVE -> COMPLETED} or {@code PENDING -> REJECTED})
 * and prevents arbitrary string status manipulation.</p>
 */
public enum LoanStatus {
    PENDING("Pending Review", "Submitted application awaiting Loan Officer review"),
    ACTIVE("Active", "Approved and disbursed; open for scheduled repayments"),
    COMPLETED("Completed", "Principal and interest settled in full"),
    REJECTED("Rejected", "Declined during Loan Officer credit review");

    private final String displayName;
    private final String description;

    LoanStatus(String displayName, String description) {
        this.displayName = displayName;
        this.description = description;
    }

    public String getDisplayName() {
        return displayName;
    }

    public String getDescription() {
        return description;
    }
}
