package model;

import exception.InvalidInputException;

/**
 * Enterprise &amp; agricultural SACCO loan charging interest only on the declining
 * unpaid principal balance via standard monthly amortization.
 *
 * <p><b>OOP Pillar (Inheritance, Polymorphism &amp; Whole-UGX Integrity):</b> Extends
 * {@link Loan} (Level 2) and computes amortizing interest rounded cleanly to whole UGX
 * so {@code calculateTotalPayable() == getPrincipal() + calculateTotalInterest()} holds
 * with zero IEEE-754 floating-point drift.</p>
 */
public class ReducingBalanceLoan extends Loan {

    /** Loans strictly above UGX 3,000,000 require pledged collateral. */
    public static final double COLLATERAL_THRESHOLD_UGX = 3_000_000.0;

    /** Maximum permitted duration for a reducing-balance SACCO loan in months. */
    public static final int MAX_REDUCING_TERM_MONTHS = 48;

    /**
     * Constructs a validated {@code ReducingBalanceLoan}.
     *
     * @param loanId             unique loan ID
     * @param borrower           associated {@link Borrower}
     * @param principal          principal in UGX
     * @param annualInterestRate annual nominal interest rate (%)
     * @param termMonths         term in months ({@code 1..48})
     * @throws InvalidInputException if parameters violate base or reducing-balance term limits
     */
    public ReducingBalanceLoan(
            String loanId,
            Borrower borrower,
            double principal,
            double annualInterestRate,
            int termMonths) throws InvalidInputException {
        super(loanId, borrower, principal, annualInterestRate, termMonths);
        if (termMonths > MAX_REDUCING_TERM_MONTHS) {
            throw new InvalidInputException(
                    "Reducing Balance Loan term cannot exceed " + MAX_REDUCING_TERM_MONTHS + " months.");
        }
    }

    /**
     * Computes unrounded monthly EMI using {@code P * [i(1+i)^n] / [(1+i)^n - 1]}.
     */
    private double computeUnroundedMonthlyEmi() {
        double monthlyRate = (getAnnualInterestRate() / 100.0) / 12.0;
        double factor = Math.pow(1.0 + monthlyRate, getTermMonths());
        return getPrincipal() * (monthlyRate * factor) / (factor - 1.0);
    }

    /** {@inheritDoc} */
    @Override
    public String getLoanTypeCode() {
        return "REDUCING_BALANCE";
    }

    /** {@inheritDoc} */
    @Override
    public String getLoanTypeLabel() {
        return "Reducing Balance Loan";
    }

    /**
     * {@inheritDoc}
     *
     * <p><b>Polymorphic Formula &amp; Exact Rounding:</b> Rounds the total amortized
     * schedule to whole UGX first and subtracts whole-UGX {@code principal}, ensuring
     * {@code calculateTotalPayable() == getPrincipal() + calculateTotalInterest()} with
     * zero floating-point drift.</p>
     */
    @Override
    public double calculateTotalInterest() {
        double scheduledTotalUgx = roundUgx(computeUnroundedMonthlyEmi() * getTermMonths());
        return Math.max(0.0, roundUgx(scheduledTotalUgx - getPrincipal()));
    }

    /**
     * {@inheritDoc}
     *
     * <p><b>Polymorphic Formula:</b> Whole-UGX monthly installment derived from total payable.</p>
     */
    @Override
    public double calculateMonthlyInstallment() {
        return roundUgx(calculateTotalPayable() / getTermMonths());
    }

    /**
     * {@inheritDoc}
     *
     * <p><b>Polymorphic Security Rule:</b> Mandatory collateral when principal exceeds UGX 3,000,000.</p>
     */
    @Override
    public boolean requiresCollateral() {
        return getPrincipal() > COLLATERAL_THRESHOLD_UGX;
    }
}
