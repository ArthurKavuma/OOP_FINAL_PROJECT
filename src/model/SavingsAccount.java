package model;

import exception.InsufficientBalanceException;
import exception.InvalidInputException;
import util.JsonUtil;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Mandatory SACCO member savings account with strict minimum reserve enforcement.
 *
 * <p><b>OOP Pillars Satisfied:</b></p>
 * <ul>
 *   <li><b>Composition Target:</b> Instantiated and owned exclusively inside {@link Borrower}.</li>
 *   <li><b>Encapsulation &amp; Data Integrity:</b> Exposes zero {@code setBalance} methods;
 *       enforces {@link #MINIMUM_RESERVE} ({@code UGX 10,000}) on opening and withdrawals.</li>
 *   <li><b>Realization:</b> Implements {@link Statementable} for cross-hierarchy polymorphism.</li>
 * </ul>
 */
public class SavingsAccount implements Statementable {

    /** Mandatory SACCO member reserve balance in UGX that cannot be withdrawn. */
    public static final double MINIMUM_RESERVE = 10_000.0;

    private static final DateTimeFormatter TS_FORMAT =
            DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final String accountNumber;
    private final String ownerName;
    private double balance;
    private final List<String> ledgerEntries;

    /**
     * Constructs a new {@code SavingsAccount} with an opening deposit at or above the reserve floor.
     *
     * @param accountNumber unique account code (e.g., {@code SA-1001})
     * @param ownerName     full name of the owning {@link Borrower}
     * @param openingDeposit initial deposit in UGX (must be {@code >= UGX 10,000})
     * @throws InvalidInputException if inputs are blank, non-finite, or below {@link #MINIMUM_RESERVE}
     */
    public SavingsAccount(String accountNumber, String ownerName, double openingDeposit)
            throws InvalidInputException {
        if (accountNumber == null || accountNumber.trim().isEmpty()) {
            throw new InvalidInputException("Savings account number cannot be blank.");
        }
        if (ownerName == null || ownerName.trim().isEmpty()) {
            throw new InvalidInputException("Account owner name cannot be blank.");
        }
        validateFinitePositive(openingDeposit, "Opening deposit");
        double roundedOpening = roundUgx(openingDeposit);
        if (roundedOpening < MINIMUM_RESERVE) {
            throw new InvalidInputException(
                    "Opening deposit (" + JsonUtil.formatUgx(roundedOpening)
                            + ") must be at least the mandatory SACCO reserve of "
                            + JsonUtil.formatUgx(MINIMUM_RESERVE) + ".");
        }

        this.accountNumber = accountNumber.trim();
        this.ownerName = ownerName.trim();
        this.balance = roundedOpening;
        this.ledgerEntries = new ArrayList<>();
        recordLedger("OPENING DEPOSIT", roundedOpening, "Account opened with mandatory reserve secured");
    }

    private static double roundUgx(double amount) {
        return (double) Math.round(amount);
    }

    private static void validateFinitePositive(double amount, String label)
            throws InvalidInputException {
        if (Double.isNaN(amount) || Double.isInfinite(amount) || Math.round(amount) <= 0) {
            throw new InvalidInputException(label + " must be a positive whole UGX amount.");
        }
    }

    private void recordLedger(String action, double amount, String narrative) {
        String note = (narrative == null || narrative.trim().isEmpty()) ? "Standard SACCO transaction" : narrative.trim();
        String entry = String.format(
                "[%s] %-16s %15s | Bal: %15s | %s",
                LocalDateTime.now().format(TS_FORMAT),
                action,
                JsonUtil.formatUgx(amount),
                JsonUtil.formatUgx(balance),
                note);
        ledgerEntries.add(entry);
    }

    /**
     * Credits positive UGX funds into this savings account.
     *
     * <p><b>Encapsulation Rule:</b> Only valid positive deposits can increase {@code balance}.</p>
     *
     * @param amount    positive deposit amount in UGX
     * @param narrative optional description for the audit statement
     * @throws InvalidInputException if {@code amount <= 0} or non-finite
     */
    public void deposit(double amount, String narrative) throws InvalidInputException {
        validateFinitePositive(amount, "Deposit amount");
        double rounded = roundUgx(amount);
        this.balance = roundUgx(this.balance + rounded);
        recordLedger("DEPOSIT (+)", rounded, narrative);
    }

    /**
     * Debits UGX funds while strictly preserving {@link #MINIMUM_RESERVE} ({@code UGX 10,000}).
     *
     * <p><b>Data Integrity Rule:</b> Rejects any withdrawal that leaves less than
     * {@code UGX 10,000} in the account.</p>
     *
     * @param amount    positive withdrawal amount in UGX
     * @param narrative optional description for the audit statement
     * @throws InvalidInputException        if {@code amount <= 0} or non-finite
     * @throws InsufficientBalanceException if {@code balance - amount < MINIMUM_RESERVE}
     */
    public void withdraw(double amount, String narrative)
            throws InvalidInputException, InsufficientBalanceException {
        validateFinitePositive(amount, "Withdrawal amount");
        double rounded = roundUgx(amount);
        if (!canWithdraw(rounded)) {
            throw new InsufficientBalanceException(
                    "Withdrawal denied on " + accountNumber + ": withdrawing "
                            + JsonUtil.formatUgx(rounded) + " from " + JsonUtil.formatUgx(balance)
                            + " breaches the mandatory reserve of " + JsonUtil.formatUgx(MINIMUM_RESERVE)
                            + " (Maximum withdrawable: " + JsonUtil.formatUgx(getAvailableBalance()) + ").",
                    balance,
                    rounded,
                    MINIMUM_RESERVE);
        }
        this.balance = roundUgx(this.balance - rounded);
        recordLedger("WITHDRAWAL (-)", rounded, narrative);
    }

    /**
     * Checks whether a proposed withdrawal preserves the mandatory {@code UGX 10,000} reserve.
     *
     * @param amount proposed amount in UGX
     * @return {@code true} if {@code amount > 0} and {@code balance - amount >= MINIMUM_RESERVE}
     */
    public boolean canWithdraw(double amount) {
        if (Double.isNaN(amount) || Double.isInfinite(amount)) {
            return false;
        }
        double rounded = roundUgx(amount);
        return rounded > 0 && (this.balance - rounded) >= MINIMUM_RESERVE;
    }

    public String getAccountNumber() {
        return accountNumber;
    }

    public double getBalance() {
        return balance;
    }

    /**
     * Returns the portion of the balance currently withdrawable above {@link #MINIMUM_RESERVE}.
     *
     * @return withdrawable amount in UGX
     */
    public double getAvailableBalance() {
        return Math.max(0.0, roundUgx(balance - MINIMUM_RESERVE));
    }

    /**
     * Returns an unmodifiable view of the account ledger to prevent external tampering.
     *
     * @return unmodifiable list of ledger entries
     */
    public List<String> getLedgerEntries() {
        return Collections.unmodifiableList(ledgerEntries);
    }

    /**
     * {@inheritDoc}
     *
     * <p><b>Polymorphism (Statementable):</b> Exposes account number as unified statement ID.</p>
     */
    @Override
    public String getStatementId() {
        return accountNumber;
    }

    /**
     * {@inheritDoc}
     *
     * <p><b>Polymorphism (Statementable):</b> Exposes member full name uniformly.</p>
     */
    @Override
    public String getOwnerName() {
        return ownerName;
    }

    /**
     * {@inheritDoc}
     *
     * <p><b>Polymorphism (Statementable):</b> Produces a formatted SACCO savings statement.</p>
     */
    @Override
    public String generateStatement() {
        StringBuilder sb = new StringBuilder();
        sb.append("========================================================================\n");
        sb.append("               SAVENEST COMMUNITY SACCO - SAVINGS STATEMENT             \n");
        sb.append("========================================================================\n");
        sb.append("Account Number    : ").append(accountNumber).append("\n");
        sb.append("Member Name       : ").append(ownerName).append("\n");
        sb.append("Current Balance   : ").append(JsonUtil.formatUgx(balance)).append("\n");
        sb.append("Mandatory Reserve : ").append(JsonUtil.formatUgx(MINIMUM_RESERVE)).append("\n");
        sb.append("Available to Draw : ").append(JsonUtil.formatUgx(getAvailableBalance())).append("\n");
        sb.append("------------------------------------------------------------------------\n");
        sb.append("TRANSACTION LEDGER (").append(ledgerEntries.size()).append(" entries):\n");
        for (String entry : ledgerEntries) {
            sb.append("  ").append(entry).append("\n");
        }
        sb.append("========================================================================");
        return sb.toString();
    }

    /**
     * {@inheritDoc}
     *
     * <p><b>Polymorphism:</b> Serializes savings state and unmodifiable ledger to JSON.</p>
     */
    @Override
    public String toJson() {
        List<String> jsonEntries = new ArrayList<>();
        for (String entry : ledgerEntries) {
            jsonEntries.add(JsonUtil.quote(entry));
        }
        return "{"
                + "\"instrumentKind\":\"SAVINGS_ACCOUNT\","
                + "\"accountNumber\":" + JsonUtil.quote(accountNumber) + ","
                + "\"ownerName\":" + JsonUtil.quote(ownerName) + ","
                + "\"balance\":" + JsonUtil.number(balance) + ","
                + "\"minimumReserve\":" + JsonUtil.number(MINIMUM_RESERVE) + ","
                + "\"availableBalance\":" + JsonUtil.number(getAvailableBalance()) + ","
                + "\"ledgerEntries\":" + JsonUtil.toJsonArray(jsonEntries)
                + "}";
    }
}
