package model;

import exception.InvalidInputException;
import util.JsonUtil;

/**
 * SDG 1 (No Poverty) rapid-response micro-credit product for urgent household needs
 * such as clinic bills, school fees, or crop-input emergencies.
 *
 * <p><b>OOP Pillar (Inheritance, Polymorphism &amp; Domain Encapsulation):</b> Extends
 * {@link Loan} (Level 2) with strict constructor caps ({@code <= UGX 1,500,000},
 * {@code <= 6 months}, {@code <= 12% p.a.}), a subsidized {@code 2%} solidarity fee,
 * and collateral-free access ({@link #requiresCollateral()} returns {@code false}).</p>
 */
public class EmergencyMicroLoan extends Loan {

    /** Maximum principal permitted for an Emergency Micro-Loan (UGX 1,500,000). */
    public static final double MAX_EMERGENCY_PRINCIPAL = 1_500_000.0;

    /** Maximum repayment window in months for emergency relief credit. */
    public static final int MAX_EMERGENCY_TERM_MONTHS = 6;

    /** Maximum subsidized annual interest rate (%) for emergency relief credit. */
    public static final double MAX_EMERGENCY_ANNUAL_RATE = 12.0;

    /** One-time 2% community solidarity processing fee rate on principal. */
    public static final double SOLIDARITY_FEE_RATE = 0.02;

    /**
     * Constructs a validated {@code EmergencyMicroLoan} enforcing SDG 1 protection caps.
     *
     * @param loanId             unique loan ID
     * @param borrower           associated {@link Borrower}
     * @param principal          principal in UGX ({@code <= UGX 1,500,000})
     * @param annualInterestRate subsidized annual rate % ({@code <= 12.0%})
     * @param termMonths         short-term duration ({@code 1..6} months)
     * @throws InvalidInputException if emergency principal, rate, or term caps are exceeded
     */
    public EmergencyMicroLoan(
            String loanId,
            Borrower borrower,
            double principal,
            double annualInterestRate,
            int termMonths) throws InvalidInputException {
        super(loanId, borrower, principal, annualInterestRate, termMonths);
        if (getPrincipal() > MAX_EMERGENCY_PRINCIPAL) {
            throw new InvalidInputException(
                    "Emergency Micro-Loan principal (" + JsonUtil.formatUgx(getPrincipal())
                            + ") cannot exceed cap of " + JsonUtil.formatUgx(MAX_EMERGENCY_PRINCIPAL) + ".");
        }
        if (termMonths > MAX_EMERGENCY_TERM_MONTHS) {
            throw new InvalidInputException(
                    "Emergency Micro-Loan term (" + termMonths
                            + " months) cannot exceed " + MAX_EMERGENCY_TERM_MONTHS + " months.");
        }
        if (annualInterestRate > MAX_EMERGENCY_ANNUAL_RATE) {
            throw new InvalidInputException(
                    "Emergency Micro-Loan annual interest rate (" + annualInterestRate
                            + "%) cannot exceed subsidized cap of " + MAX_EMERGENCY_ANNUAL_RATE + "%.");
        }
    }

    /** {@inheritDoc} */
    @Override
    public String getLoanTypeCode() {
        return "EMERGENCY_MICRO";
    }

    /** {@inheritDoc} */
    @Override
    public String getLoanTypeLabel() {
        return "Emergency Micro-Loan";
    }

    /**
     * {@inheritDoc}
     *
     * <p><b>Polymorphic Formula:</b> 2% community solidarity fee plus subsidized monthly interest.</p>
     */
    @Override
    public double calculateTotalInterest() {
        double solidarityFee = getPrincipal() * SOLIDARITY_FEE_RATE;
        double interestPortion = getPrincipal() * (getAnnualInterestRate() / 100.0) * (getTermMonths() / 12.0);
        return roundUgx(solidarityFee + interestPortion);
    }

    /**
     * {@inheritDoc}
     *
     * <p><b>Polymorphic Formula:</b> Equal monthly installment across the short relief window.</p>
     */
    @Override
    public double calculateMonthlyInstallment() {
        return roundUgx(calculateTotalPayable() / getTermMonths());
    }

    /**
     * {@inheritDoc}
     *
     * <p><b>Polymorphic Security Rule:</b> Emergency micro-credit never requires collateral.</p>
     */
    @Override
    public boolean requiresCollateral() {
        return false;
    }
}
