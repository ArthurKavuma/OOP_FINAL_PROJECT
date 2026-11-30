package model;

import exception.InvalidInputException;

/**
 * Standard SACCO flat-rate microfinance loan where interest is computed linearly
 * on the original principal across the repayment term.
 *
 * <p><b>OOP Pillar (Inheritance &amp; Polymorphism):</b> Extends {@link Loan} (Level 2)
 * and supplies flat-rate interest, installment, and collateral requirement formulas
 * invoked polymorphically by {@code SaccoBranch}.</p>
 */
public class FlatRateLoan extends Loan {

    /** Loans strictly above UGX 3,000,000 require pledged collateral. */
    public static final double COLLATERAL_THRESHOLD_UGX = 3_000_000.0;

    /** Maximum permitted duration for a flat-rate SACCO loan in months. */
    public static final int MAX_FLAT_TERM_MONTHS = 36;

    /**
     * Constructs a validated {@code FlatRateLoan}.
     *
     * @param loanId             unique loan ID
     * @param borrower           associated {@link Borrower}
     * @param principal          principal in UGX
     * @param annualInterestRate annual interest rate (%)
     * @param termMonths         term in months ({@code 1..36})
     * @throws InvalidInputException if parameters violate base or flat-rate term limits
     */
    public FlatRateLoan(
            String loanId,
            Borrower borrower,
            double principal,
            double annualInterestRate,
            int termMonths) throws InvalidInputException {
        super(loanId, borrower, principal, annualInterestRate, termMonths);
        if (termMonths > MAX_FLAT_TERM_MONTHS) {
            throw new InvalidInputException(
                    "Flat Rate Loan term cannot exceed " + MAX_FLAT_TERM_MONTHS + " months.");
        }
    }

    /** {@inheritDoc} */
    @Override
    public String getLoanTypeCode() {
        return "FLAT_RATE";
    }

    /** {@inheritDoc} */
    @Override
    public String getLoanTypeLabel() {
        return "Flat Rate Loan";
    }

    /**
     * {@inheritDoc}
     *
     * <p><b>Polymorphic Formula:</b> {@code roundUgx(principal * (rate / 100) * (termMonths / 12))}.</p>
     */
    @Override
    public double calculateTotalInterest() {
        double rawInterest = getPrincipal() * (getAnnualInterestRate() / 100.0) * (getTermMonths() / 12.0);
        return roundUgx(rawInterest);
    }

    /**
     * {@inheritDoc}
     *
     * <p><b>Polymorphic Formula:</b> Equal monthly share of {@link #calculateTotalPayable()}.</p>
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
