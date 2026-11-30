package model;

import exception.InvalidInputException;
import exception.InvalidLoanOperationException;
import util.JsonUtil;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;

/**
 * Abstract base class for all SaveNest microfinance credit products.
 *
 * <p><b>OOP Pillars Satisfied:</b></p>
 * <ul>
 *   <li><b>Inheritance &amp; Polymorphism:</b> Defines a shallow 2-level hierarchy
 *       ({@code Loan -> FlatRateLoan, ReducingBalanceLoan, EmergencyMicroLoan}) with
 *       abstract pricing and collateral rules resolved purely via dynamic dispatch.</li>
 *   <li><b>Milestone 3 — Composition over Inheritance:</b> Composes optional
 *       {@link Collateral} and owned {@link RepaymentRecord} items rather than encoding
 *       security/repayment variations as subclasses. This prevents <i>class explosion</i>
 *       (e.g., avoiding {@code SecuredFlatRateLoan} vs. {@code UnsecuredFlatRateLoan}
 *       for every interest strategy) and avoids the <i>Fragile Base Class</i> hazard
 *       by isolating LTV collateral changes inside {@link Collateral}.</li>
 *   <li><b>Association:</b> Links to an existing {@link Borrower} and reviewing {@link LoanOfficer}.</li>
 *   <li><b>Realization:</b> Implements {@link Statementable} alongside {@link SavingsAccount}.</li>
 *   <li><b>Encapsulation &amp; Integrity:</b> Forbids raw setters ({@code setStatus},
 *       {@code setAmountPaid}); enforces valid state transitions, collateral LTV limits,
 *       and zero-overpayment rules.</li>
 * </ul>
 */
public abstract class Loan implements Statementable {

    /** Minimum loan principal permitted across the SACCO in UGX. */
    public static final double MIN_PRINCIPAL_UGX = 50_000.0;

    /** Maximum annual interest rate cap across all SACCO products (%). */
    public static final double MAX_ANNUAL_INTEREST_RATE = 36.0;

    private static final DateTimeFormatter TS_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final String loanId;
    private final Borrower borrower;
    private LoanOfficer assignedOfficer;
    private final double principal;
    private final double annualInterestRate;
    private final int termMonths;
    private double amountPaid;
    private LoanStatus status;
    private String rejectionReason;
    private final String createdDate;
    private Collateral collateral;
    private final List<RepaymentRecord> repayments;

    /**
     * Constructs a validated {@code Loan} in initial {@link LoanStatus#PENDING} state.
     *
     * @param loanId             unique loan reference code (e.g., {@code LN-2001})
     * @param borrower           associated {@link Borrower} (non-null)
     * @param principal          loan principal in UGX ({@code >= UGX 50,000})
     * @param annualInterestRate annual nominal interest rate % ({@code > 0} and {@code <= 36%})
     * @param termMonths         repayment duration in months ({@code 1..60})
     * @throws InvalidInputException if any parameter violates base loan rules
     */
    protected Loan(
            String loanId,
            Borrower borrower,
            double principal,
            double annualInterestRate,
            int termMonths) throws InvalidInputException {
        if (loanId == null || loanId.trim().isEmpty()) {
            throw new InvalidInputException("Loan ID cannot be blank.");
        }
        if (borrower == null) {
            throw new InvalidInputException("Loan must be associated with a valid Borrower.");
        }
        if (Double.isNaN(principal) || Double.isInfinite(principal) || Math.round(principal) < MIN_PRINCIPAL_UGX) {
            throw new InvalidInputException(
                    "Loan principal must be at least " + JsonUtil.formatUgx(MIN_PRINCIPAL_UGX) + ".");
        }
        if (Double.isNaN(annualInterestRate)
                || Double.isInfinite(annualInterestRate)
                || annualInterestRate <= 0.0
                || annualInterestRate > MAX_ANNUAL_INTEREST_RATE) {
            throw new InvalidInputException(
                    "Annual interest rate must be greater than 0% and at most "
                            + MAX_ANNUAL_INTEREST_RATE + "%.");
        }
        if (termMonths < 1 || termMonths > 60) {
            throw new InvalidInputException("Loan term must be between 1 and 60 months.");
        }

        this.loanId = loanId.trim();
        this.borrower = borrower;
        this.principal = roundUgx(principal);
        this.annualInterestRate = annualInterestRate;
        this.termMonths = termMonths;
        this.amountPaid = 0.0;
        this.status = LoanStatus.PENDING;
        this.rejectionReason = null;
        this.createdDate = LocalDate.now().toString();
        this.collateral = null;
        this.repayments = new ArrayList<>();
    }

    /**
     * Rounds a monetary calculation to the nearest whole Ugandan Shilling (UGX)
     * as an exact IEEE-754 integer {@code double} to prevent decimal penny drift.
     *
     * @param amount raw calculated UGX amount
     * @return exact whole-shilling {@code double}
     */
    protected static double roundUgx(double amount) {
        return (double) Math.round(amount);
    }

    /**
     * Returns the machine-readable product code (e.g., {@code FLAT_RATE}).
     *
     * @return loan product code
     */
    public abstract String getLoanTypeCode();

    /**
     * Returns the human-readable loan product label.
     *
     * @return loan type display label
     */
    public abstract String getLoanTypeLabel();

    /**
     * Polymorphically computes total interest (and any product fees) in whole UGX.
     *
     * @return whole-UGX total interest/fees
     */
    public abstract double calculateTotalInterest();

    /**
     * Polymorphically computes the scheduled monthly installment in whole UGX.
     *
     * @return whole-UGX monthly installment
     */
    public abstract double calculateMonthlyInstallment();

    /**
     * Polymorphically indicates whether this loan product/amount requires pledged {@link Collateral}
     * prior to approval.
     *
     * @return {@code true} if collateral must be attached before approval
     */
    public abstract boolean requiresCollateral();

    /**
     * Template method computing total payable obligation in whole UGX.
     * Guaranteed exact: {@code calculateTotalPayable() == getPrincipal() + calculateTotalInterest()}.
     *
     * @return total payable UGX
     */
    public final double calculateTotalPayable() {
        return roundUgx(principal + calculateTotalInterest());
    }

    /**
     * Returns the remaining unpaid balance in whole UGX ({@code 0} if {@link LoanStatus#REJECTED}).
     *
     * @return remaining unpaid UGX balance
     */
    public final double getRemainingBalance() {
        if (status == LoanStatus.REJECTED) {
            return 0.0;
        }
        return Math.max(0.0, roundUgx(calculateTotalPayable() - amountPaid));
    }

    /**
     * Attaches a {@link Collateral} security object to a {@link LoanStatus#PENDING} loan
     * and enforces the {@code 80%} maximum Loan-to-Value (LTV) rule.
     *
     * <p><b>Data Integrity &amp; Composition Rule:</b> Whenever collateral is attached,
     * {@code principal} must not exceed {@code 80%} of {@code collateral.getEstimatedValueUgx()}.</p>
     *
     * @param collateral non-null collateral object
     * @throws InvalidInputException         if {@code collateral} is null
     * @throws InvalidLoanOperationException if loan is not {@code PENDING} or LTV exceeds 80%
     */
    public void attachCollateral(Collateral collateral)
            throws InvalidInputException, InvalidLoanOperationException {
        if (collateral == null) {
            throw new InvalidInputException("Collateral object cannot be null.");
        }
        if (this.status != LoanStatus.PENDING) {
            throw new InvalidLoanOperationException(
                    "Collateral can only be attached while loan " + loanId + " is PENDING (current: " + status + ").");
        }
        if (!collateral.isWithinMaxLtv(this.principal)) {
            double actualLtvPct = collateral.calculateLtvRatio(this.principal) * 100.0;
            double minCollateralNeeded = Math.ceil(this.principal / Collateral.MAX_LTV_RATIO);
            throw new InvalidLoanOperationException(
                    String.format(
                            Locale.US,
                            "Collateral LTV violation on %s: loan principal (%s) is %.1f%% of collateral value (%s), "
                                    + "exceeding maximum 80.0%% LTV. Minimum collateral required: %s.",
                            loanId,
                            JsonUtil.formatUgx(this.principal),
                            actualLtvPct,
                            JsonUtil.formatUgx(collateral.getEstimatedValueUgx()),
                            JsonUtil.formatUgx(minCollateralNeeded)));
        }
        this.collateral = collateral;
    }

    /**
     * Transitions loan from {@link LoanStatus#PENDING} to {@link LoanStatus#ACTIVE}
     * after verifying officer authorization, mandatory collateral presence, and LTV limits.
     *
     * @param officer approving {@link LoanOfficer}
     * @throws InvalidInputException         if {@code officer} is null
     * @throws InvalidLoanOperationException if loan is not {@code PENDING} or lacks valid collateral
     */
    public void approve(LoanOfficer officer)
            throws InvalidInputException, InvalidLoanOperationException {
        if (officer == null) {
            throw new InvalidInputException("Approving Loan Officer is required.");
        }
        if (this.status != LoanStatus.PENDING) {
            throw new InvalidLoanOperationException(
                    "Cannot approve loan " + loanId + ": status is " + status + " (must be PENDING).");
        }
        if (requiresCollateral() && this.collateral == null) {
            throw new InvalidLoanOperationException(
                    "Approval denied for " + loanId + ": " + getLoanTypeLabel()
                            + " exceeding UGX 3,000,000 requires pledged Collateral.");
        }
        if (this.collateral != null && !this.collateral.isWithinMaxLtv(this.principal)) {
            throw new InvalidLoanOperationException(
                    "Approval denied for " + loanId + ": attached collateral breaches the 80% maximum LTV limit.");
        }

        this.assignedOfficer = officer;
        officer.recordReviewDecision();
        this.status = LoanStatus.ACTIVE;
    }

    /**
     * Transitions loan from {@link LoanStatus#PENDING} to terminal {@link LoanStatus#REJECTED}.
     *
     * @param officer reviewing {@link LoanOfficer}
     * @param reason  mandatory credit rejection explanation
     * @throws InvalidInputException         if {@code officer} is null or {@code reason} is blank
     * @throws InvalidLoanOperationException if loan is not {@code PENDING}
     */
    public void reject(LoanOfficer officer, String reason)
            throws InvalidInputException, InvalidLoanOperationException {
        if (officer == null) {
            throw new InvalidInputException("Reviewing Loan Officer is required.");
        }
        if (reason == null || reason.trim().length() < 3) {
            throw new InvalidInputException("Rejection reason must contain at least 3 characters.");
        }
        if (this.status != LoanStatus.PENDING) {
            throw new InvalidLoanOperationException(
                    "Cannot reject loan " + loanId + ": status is " + status + " (must be PENDING).");
        }

        this.assignedOfficer = officer;
        this.rejectionReason = reason.trim();
        officer.recordReviewDecision();
        this.status = LoanStatus.REJECTED;
    }

    /**
     * Records a validated repayment against an {@link LoanStatus#ACTIVE} loan, creates a
     * composed {@link RepaymentRecord}, blocks overpayments, and automatically transitions
     * the loan to {@link LoanStatus#COMPLETED} once remaining balance reaches zero.
     *
     * @param amount         positive whole-UGX repayment amount
     * @param paymentChannel channel identifier (e.g., {@code CASH}, {@code MOBILE_MONEY}, {@code SAVINGS_DEDUCTION})
     * @return newly created immutable {@link RepaymentRecord}
     * @throws InvalidInputException         if amount is non-positive/non-finite or channel is blank
     * @throws InvalidLoanOperationException if loan is not {@code ACTIVE} or amount exceeds remaining balance
     */
    public RepaymentRecord recordRepayment(double amount, String paymentChannel)
            throws InvalidInputException, InvalidLoanOperationException {
        if (this.status != LoanStatus.ACTIVE) {
            throw new InvalidLoanOperationException(
                    "Repayment rejected for " + loanId + ": loan status is " + status
                            + " (repayments are only accepted on ACTIVE loans).");
        }
        if (Double.isNaN(amount) || Double.isInfinite(amount) || Math.round(amount) <= 0) {
            throw new InvalidInputException("Repayment amount must be a positive UGX amount.");
        }
        if (paymentChannel == null || paymentChannel.trim().isEmpty()) {
            throw new InvalidInputException("Payment channel cannot be blank.");
        }

        double roundedPayment = roundUgx(amount);
        double currentRemaining = getRemainingBalance();
        if (roundedPayment > currentRemaining) {
            throw new InvalidLoanOperationException(
                    "Overpayment rejected on " + loanId + ": attempted payment of "
                            + JsonUtil.formatUgx(roundedPayment)
                            + " exceeds remaining balance of "
                            + JsonUtil.formatUgx(currentRemaining) + ".");
        }

        this.amountPaid = roundUgx(this.amountPaid + roundedPayment);
        double remainingAfter = getRemainingBalance();
        String receiptNo = loanId + "-RCP-" + (repayments.size() + 1);
        RepaymentRecord record = new RepaymentRecord(
                receiptNo,
                roundedPayment,
                remainingAfter,
                paymentChannel,
                LocalDateTime.now().format(TS_FORMAT));
        this.repayments.add(record);

        if (remainingAfter == 0.0) {
            this.status = LoanStatus.COMPLETED;
        }
        return record;
    }

    public String getLoanId() {
        return loanId;
    }

    public Borrower getBorrower() {
        return borrower;
    }

    public LoanOfficer getAssignedOfficer() {
        return assignedOfficer;
    }

    public double getPrincipal() {
        return principal;
    }

    public double getAnnualInterestRate() {
        return annualInterestRate;
    }

    public int getTermMonths() {
        return termMonths;
    }

    public double getAmountPaid() {
        return amountPaid;
    }

    public LoanStatus getStatus() {
        return status;
    }

    public String getRejectionReason() {
        return rejectionReason;
    }

    public String getCreatedDate() {
        return createdDate;
    }

    public Collateral getCollateral() {
        return collateral;
    }

    public List<RepaymentRecord> getRepayments() {
        return Collections.unmodifiableList(repayments);
    }

    /**
     * {@inheritDoc}
     *
     * <p><b>Polymorphism (Statementable):</b> Exposes loan ID uniformly alongside savings accounts.</p>
     */
    @Override
    public String getStatementId() {
        return loanId;
    }

    /**
     * {@inheritDoc}
     *
     * <p><b>Polymorphism (Statementable):</b> Returns associated borrower's full name.</p>
     */
    @Override
    public String getOwnerName() {
        return borrower.getFullName();
    }

    /**
     * {@inheritDoc}
     *
     * <p><b>Polymorphism (Statementable):</b> Generates a complete UGX loan schedule and receipt statement.</p>
     */
    @Override
    public String generateStatement() {
        StringBuilder sb = new StringBuilder();
        sb.append("========================================================================\n");
        sb.append("                SAVENEST COMMUNITY SACCO - LOAN STATEMENT               \n");
        sb.append("========================================================================\n");
        sb.append("Loan Reference    : ").append(loanId).append(" (").append(getLoanTypeLabel()).append(")\n");
        sb.append("Borrower          : ").append(borrower.getFullName()).append(" [").append(borrower.getId()).append("]\n");
        sb.append("Lifecycle Status  : ").append(status.getDisplayName()).append(" (").append(status).append(")\n");
        sb.append("Credit Officer    : ").append(assignedOfficer != null ? assignedOfficer.getFullName() : "Unassigned").append("\n");
        sb.append("Principal         : ").append(JsonUtil.formatUgx(principal)).append("\n");
        sb.append("Interest Rate     : ").append(String.format(Locale.US, "%.1f%% p.a. (%d months)", annualInterestRate, termMonths)).append("\n");
        sb.append("Total Interest/Fee: ").append(JsonUtil.formatUgx(calculateTotalInterest())).append("\n");
        sb.append("Total Payable     : ").append(JsonUtil.formatUgx(calculateTotalPayable())).append("\n");
        sb.append("Monthly Installm. : ").append(JsonUtil.formatUgx(calculateMonthlyInstallment())).append("\n");
        sb.append("Amount Paid       : ").append(JsonUtil.formatUgx(amountPaid)).append("\n");
        sb.append("Remaining Balance : ").append(JsonUtil.formatUgx(getRemainingBalance())).append("\n");
        if (collateral != null) {
            double ltvPct = 0.0;
            try {
                ltvPct = collateral.calculateLtvRatio(principal) * 100.0;
            } catch (InvalidInputException ignored) {
                // Principal is already validated > 0 in constructor
            }
            sb.append("Pledged Collateral: ").append(collateral.getAssetType())
              .append(" - ").append(collateral.getDescription())
              .append(" (Valued ").append(JsonUtil.formatUgx(collateral.getEstimatedValueUgx()))
              .append(String.format(Locale.US, ", LTV %.1f%%)", ltvPct)).append("\n");
        } else {
            sb.append("Pledged Collateral: None (Unsecured)\n");
        }
        if (rejectionReason != null) {
            sb.append("Rejection Reason  : ").append(rejectionReason).append("\n");
        }
        sb.append("------------------------------------------------------------------------\n");
        sb.append("REPAYMENT RECEIPTS (").append(repayments.size()).append(" recorded):\n");
        if (repayments.isEmpty()) {
            sb.append("  No repayments recorded.\n");
        } else {
            for (RepaymentRecord rec : repayments) {
                sb.append(String.format(
                        "  [%s] %-16s | Paid: %14s | Rem: %14s | %s%n",
                        rec.getTimestamp(),
                        rec.getReceiptNumber(),
                        JsonUtil.formatUgx(rec.getAmountPaid()),
                        JsonUtil.formatUgx(rec.getBalanceAfter()),
                        rec.getPaymentChannel()));
            }
        }
        sb.append("========================================================================");
        return sb.toString();
    }

    /**
     * {@inheritDoc}
     *
     * <p><b>Polymorphism:</b> Serializes common and subclass-computed loan figures to JSON.</p>
     */
    @Override
    public String toJson() {
        List<String> repaymentJsons = new ArrayList<>();
        for (RepaymentRecord r : repayments) {
            repaymentJsons.add(r.toJson());
        }
        Double ltvRatio = null;
        if (collateral != null) {
            try {
                ltvRatio = collateral.calculateLtvRatio(principal) * 100.0;
            } catch (InvalidInputException ignored) {
                ltvRatio = 0.0;
            }
        }
        return "{"
                + "\"instrumentKind\":\"LOAN\","
                + "\"loanId\":" + JsonUtil.quote(loanId) + ","
                + "\"loanTypeCode\":" + JsonUtil.quote(getLoanTypeCode()) + ","
                + "\"loanTypeLabel\":" + JsonUtil.quote(getLoanTypeLabel()) + ","
                + "\"borrowerId\":" + JsonUtil.quote(borrower.getId()) + ","
                + "\"borrowerName\":" + JsonUtil.quote(borrower.getFullName()) + ","
                + "\"assignedOfficerId\":" + JsonUtil.quote(assignedOfficer != null ? assignedOfficer.getId() : null) + ","
                + "\"assignedOfficerName\":" + JsonUtil.quote(assignedOfficer != null ? assignedOfficer.getFullName() : null) + ","
                + "\"principal\":" + JsonUtil.number(principal) + ","
                + "\"annualInterestRate\":" + String.format(Locale.US, "%.2f", annualInterestRate) + ","
                + "\"termMonths\":" + termMonths + ","
                + "\"totalInterest\":" + JsonUtil.number(calculateTotalInterest()) + ","
                + "\"totalPayable\":" + JsonUtil.number(calculateTotalPayable()) + ","
                + "\"monthlyInstallment\":" + JsonUtil.number(calculateMonthlyInstallment()) + ","
                + "\"amountPaid\":" + JsonUtil.number(amountPaid) + ","
                + "\"remainingBalance\":" + JsonUtil.number(getRemainingBalance()) + ","
                + "\"status\":" + JsonUtil.quote(status.name()) + ","
                + "\"statusLabel\":" + JsonUtil.quote(status.getDisplayName()) + ","
                + "\"requiresCollateral\":" + requiresCollateral() + ","
                + "\"rejectionReason\":" + JsonUtil.quote(rejectionReason) + ","
                + "\"createdDate\":" + JsonUtil.quote(createdDate) + ","
                + "\"collateral\":" + (collateral != null ? collateral.toJson() : "null") + ","
                + "\"ltvPercent\":" + (ltvRatio != null ? String.format(Locale.US, "%.1f", ltvRatio) : "null") + ","
                + "\"repayments\":" + JsonUtil.toJsonArray(repaymentJsons)
                + "}";
    }
}
