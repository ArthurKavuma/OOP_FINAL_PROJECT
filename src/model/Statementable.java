package model;

/**
 * Contract for domain entities capable of producing auditable financial statements
 * and polymorphic JSON representations.
 *
 * <p><b>OOP Pillar (Realization &amp; Polymorphism):</b> Implemented across distinct
 * class hierarchies ({@link SavingsAccount} and {@link Loan}) so {@code SaccoBranch}
 * can audit, display, and serialize heterogeneous financial instruments uniformly
 * without {@code instanceof} checks.</p>
 */
public interface Statementable {

    /**
     * Returns the unique reference identifier of this financial instrument
     * (e.g., {@code SA-1001} or {@code LN-2001}).
     *
     * @return unique statement reference ID
     */
    String getStatementId();

    /**
     * Returns the full name of the SACCO member who holds this account or loan.
     *
     * @return account or loan holder full name
     */
    String getOwnerName();

    /**
     * Generates a formatted, human-readable financial statement denominated in UGX.
     *
     * @return plain-text financial statement
     */
    String generateStatement();

    /**
     * Serializes this domain entity polymorphically into a valid JSON object string.
     *
     * @return JSON object string
     */
    String toJson();
}
