package model;

import exception.InvalidInputException;
import util.JsonUtil;

/**
 * Concrete SACCO credit staff member authorized to appraise, approve, or reject loans.
 *
 * <p><b>OOP Pillars Satisfied:</b></p>
 * <ul>
 *   <li><b>Inheritance:</b> Extends {@link Person} in a shallow 2-level hierarchy.</li>
 *   <li><b>Association ({@code Loan --> LoanOfficer}):</b> Referenced by {@link Loan}
 *       records upon credit review without lifecycle ownership.</li>
 * </ul>
 */
public class LoanOfficer extends Person {

    private final String staffCode;
    private final String title;
    private int loansReviewedCount;

    /**
     * Constructs a validated {@code LoanOfficer}.
     *
     * @param id          unique officer ID (e.g., {@code LO-001})
     * @param fullName    officer full name
     * @param phoneNumber Ugandan contact phone
     * @param nationalId  Ugandan National ID (NIN)
     * @param staffCode   employee badge code (e.g., {@code SN-OFF-01})
     * @param title       official SACCO designation
     * @throws InvalidInputException if any parameter is invalid or blank
     */
    public LoanOfficer(
            String id,
            String fullName,
            String phoneNumber,
            String nationalId,
            String staffCode,
            String title) throws InvalidInputException {
        super(id, fullName, phoneNumber, nationalId);
        if (staffCode == null || staffCode.trim().isEmpty()) {
            throw new InvalidInputException("Loan Officer staff code cannot be blank.");
        }
        if (title == null || title.trim().isEmpty()) {
            throw new InvalidInputException("Loan Officer title cannot be blank.");
        }
        this.staffCode = staffCode.trim();
        this.title = title.trim();
        this.loansReviewedCount = 0;
    }

    /**
     * Increments the count of credit decisions completed by this officer.
     *
     * <p><b>Encapsulation:</b> Replaces raw counter setter with domain event method.</p>
     */
    public void recordReviewDecision() {
        this.loansReviewedCount++;
    }

    public String getStaffCode() {
        return staffCode;
    }

    public String getTitle() {
        return title;
    }

    public int getLoansReviewedCount() {
        return loansReviewedCount;
    }

    /**
     * {@inheritDoc}
     *
     * <p><b>Polymorphism:</b> Returns officer designation and staff badge code.</p>
     */
    @Override
    public String getRoleDescription() {
        return title + " [" + staffCode + "]";
    }

    /**
     * {@inheritDoc}
     *
     * <p><b>Polymorphism:</b> Serializes officer profile and credit review count to JSON.</p>
     */
    @Override
    public String toJson() {
        return "{"
                + baseJsonFields() + ","
                + "\"personType\":\"LOAN_OFFICER\","
                + "\"staffCode\":" + JsonUtil.quote(staffCode) + ","
                + "\"title\":" + JsonUtil.quote(title) + ","
                + "\"loansReviewedCount\":" + loansReviewedCount
                + "}";
    }
}
