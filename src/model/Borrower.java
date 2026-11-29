package model;

import exception.InvalidInputException;
import util.JsonUtil;

/**
 * Concrete SACCO member who saves funds and applies for microfinance credit.
 *
 * <p><b>OOP Pillars Satisfied:</b></p>
 * <ul>
 *   <li><b>Inheritance:</b> Extends {@link Person} in a shallow 2-level hierarchy.</li>
 *   <li><b>Composition ({@code Borrower *--> SavingsAccount}):</b> Instantiates its
 *       mandatory {@link SavingsAccount} internally during construction so the savings
 *       account shares the borrower's lifecycle and cannot exist orphaned.</li>
 * </ul>
 */
public class Borrower extends Person {

    private final String occupation;
    private final SavingsAccount savingsAccount;

    /**
     * Constructs a new {@code Borrower} and composes their mandatory {@link SavingsAccount}.
     *
     * @param id             unique borrower ID (e.g., {@code BR-001})
     * @param fullName       member full name
     * @param phoneNumber    Ugandan phone number
     * @param nationalId     Ugandan National ID (NIN)
     * @param occupation     livelihood or community economic activity (SDG 1 context)
     * @param accountNumber  unique savings account number (e.g., {@code SA-1001})
     * @param initialDeposit opening deposit in UGX (must satisfy {@code >= UGX 10,000} reserve)
     * @throws InvalidInputException if personal details or initial savings deposit are invalid
     */
    public Borrower(
            String id,
            String fullName,
            String phoneNumber,
            String nationalId,
            String occupation,
            String accountNumber,
            double initialDeposit) throws InvalidInputException {
        super(id, fullName, phoneNumber, nationalId);
        if (occupation == null || occupation.trim().length() < 2) {
            throw new InvalidInputException("Borrower occupation/livelihood cannot be blank.");
        }
        this.occupation = occupation.trim();
        // UML Composition: SavingsAccount is created inside Borrower and bound for life
        this.savingsAccount = new SavingsAccount(accountNumber, getFullName(), initialDeposit);
    }

    public String getOccupation() {
        return occupation;
    }

    public SavingsAccount getSavingsAccount() {
        return savingsAccount;
    }

    /**
     * {@inheritDoc}
     *
     * <p><b>Polymorphism:</b> Describes the member's community livelihood role.</p>
     */
    @Override
    public String getRoleDescription() {
        return "SACCO Member & Borrower (" + occupation + ")";
    }

    /**
     * {@inheritDoc}
     *
     * <p><b>Polymorphism:</b> Serializes borrower profile along with composed {@link SavingsAccount}.</p>
     */
    @Override
    public String toJson() {
        return "{"
                + baseJsonFields() + ","
                + "\"personType\":\"BORROWER\","
                + "\"occupation\":" + JsonUtil.quote(occupation) + ","
                + "\"savingsAccount\":" + savingsAccount.toJson()
                + "}";
    }
}
