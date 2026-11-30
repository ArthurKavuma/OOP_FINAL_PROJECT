package service;

import exception.InsufficientBalanceException;
import exception.InvalidInputException;
import exception.InvalidLoanOperationException;
import model.Borrower;
import model.Collateral;
import model.EmergencyMicroLoan;
import model.FlatRateLoan;
import model.Loan;
import model.LoanOfficer;
import model.LoanStatus;
import model.ReducingBalanceLoan;
import model.RepaymentRecord;
import model.SavingsAccount;
import model.Statementable;
import util.JsonUtil;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * Aggregate root and domain service coordinating members, officers, savings,
 * and credit operations for a SaveNest Community SACCO branch.
 *
 * <p><b>OOP Pillars Satisfied:</b></p>
 * <ul>
 *   <li><b>Aggregation ({@code SaccoBranch o--> Borrower, LoanOfficer, Loan}):</b>
 *       Manages collections of domain entities that retain distinct domain identities.</li>
 *   <li><b>Pure Polymorphism (Zero {@code instanceof}):</b> Calculates branch KPIs,
 *       processes lifecycle events, and resolves {@link Statementable} statements
 *       exclusively through abstract methods and interfaces without runtime type checks.</li>
 *   <li><b>Data Integrity:</b> Seeds sample Ugandan data strictly through public
 *       validated domain methods and coordinates atomic savings-funded repayments.</li>
 * </ul>
 */
public class SaccoBranch {

    private final String branchName;
    private final String branchCode;
    private final List<LoanOfficer> officers;
    private final List<Borrower> borrowers;
    private final List<Loan> loans;

    private int nextOfficerSeq;
    private int nextBorrowerSeq;
    private int nextAccountSeq;
    private int nextLoanSeq;
    private int nextCollateralSeq;

    /**
     * Constructs an empty {@code SaccoBranch}.
     *
     * @param branchName human-readable SACCO branch name
     * @param branchCode official branch code
     * @throws InvalidInputException if branch name or code is blank
     */
    public SaccoBranch(String branchName, String branchCode) throws InvalidInputException {
        if (branchName == null || branchName.trim().isEmpty()) {
            throw new InvalidInputException("Branch name cannot be blank.");
        }
        if (branchCode == null || branchCode.trim().isEmpty()) {
            throw new InvalidInputException("Branch code cannot be blank.");
        }
        this.branchName = branchName.trim();
        this.branchCode = branchCode.trim();
        this.officers = new ArrayList<>();
        this.borrowers = new ArrayList<>();
        this.loans = new ArrayList<>();
        resetCounters();
    }

    private void resetCounters() {
        this.nextOfficerSeq = 1;
        this.nextBorrowerSeq = 1;
        this.nextAccountSeq = 1001;
        this.nextLoanSeq = 2001;
        this.nextCollateralSeq = 301;
    }

    /**
     * Clears current in-memory state and preloads realistic Ugandan SACCO data
     * strictly through public validated domain methods (never bypassing encapsulation).
     *
     * @throws InvalidInputException         if any seed input violates validation
     * @throws InsufficientBalanceException  if any seed deduction violates reserve
     * @throws InvalidLoanOperationException if any seed loan transition violates lifecycle rules
     */
    public synchronized void seedRealisticUgandanData()
            throws InvalidInputException, InsufficientBalanceException, InvalidLoanOperationException {
        this.officers.clear();
        this.borrowers.clear();
        this.loans.clear();
        resetCounters();

        // 1. Register 2 Ugandan Loan Officers
        LoanOfficer grace = registerLoanOfficer(
                "Grace Namukasa",
                "+256772410112",
                "CF92014102TG8K",
                "SN-OFF-01",
                "Senior Micro-Credit Officer");
        LoanOfficer daniel = registerLoanOfficer(
                "Daniel Okello",
                "+256701883204",
                "CM89052109PK4D",
                "SN-OFF-02",
                "Community Lending Officer");

        // 2. Register 4 Ugandan Borrowers (each composing a mandatory SavingsAccount in UGX)
        Borrower sarah = registerBorrower(
                "Sarah Nakato",
                "+256774512390",
                "CF95031204MK2A",
                "Market Vendor - Mukono Central Market",
                450_000);
        Borrower moses = registerBorrower(
                "Moses Kato",
                "+256752908144",
                "CM91082201JN7R",
                "Poultry & Maize Farmer - Seeta",
                1_250_000);
        Borrower amina = registerBorrower(
                "Amina Nabirye",
                "+256783667019",
                "CF97110508AB3L",
                "Tailoring Cooperative - Jinja Rd",
                85_000);
        Borrower peter = registerBorrower(
                "Peter Ochieng",
                "+256704331982",
                "CM93041706UG9M",
                "Boda-Boda Stage Chairman - Kauga",
                310_000);

        // 3. Loan 1: FlatRateLoan -> ACTIVE (with Collateral & 2 Repayments)
        Loan flatLoan = applyForLoan(
                sarah.getId(),
                "FLAT_RATE",
                1_200_000,
                15.0,
                12,
                "Commercial Equipment",
                "Market Stall Stock & Chest Freezer",
                1_800_000);
        approveLoan(flatLoan.getLoanId(), grace.getId());
        repayLoan(flatLoan.getLoanId(), 230_000, "MOBILE_MONEY");
        repayLoan(flatLoan.getLoanId(), 115_000, "SAVINGS_DEDUCTION");

        // 4. Loan 2: ReducingBalanceLoan (> UGX 3M with valid <=80% LTV Collateral) -> PENDING
        applyForLoan(
                moses.getId(),
                "REDUCING_BALANCE",
                3_600_000,
                16.0,
                18,
                "Land & Irrigation",
                "Kibuga Land Agreement & Solar Water Pump",
                5_500_000);

        // 5. Loan 3: EmergencyMicroLoan (SDG 1 rapid relief, unsecured) -> COMPLETED
        Loan emergencyLoan = applyForLoan(
                amina.getId(),
                "EMERGENCY_MICRO",
                400_000,
                6.0,
                4,
                null,
                null,
                0);
        approveLoan(emergencyLoan.getLoanId(), daniel.getId());
        repayLoan(emergencyLoan.getLoanId(), 208_000, "MOBILE_MONEY");
        repayLoan(emergencyLoan.getLoanId(), 208_000, "CASH");

        // 6. Loan 4: ReducingBalanceLoan -> REJECTED
        Loan rejectedLoan = applyForLoan(
                peter.getId(),
                "REDUCING_BALANCE",
                2_500_000,
                18.0,
                12,
                null,
                null,
                0);
        rejectLoan(
                rejectedLoan.getLoanId(),
                grace.getId(),
                "Monthly stage cashflow insufficient for UGX 2.5M debt service; advised to reapply at UGX 1.2M.");
    }

    /**
     * Registers a new {@link LoanOfficer} in the branch.
     */
    public synchronized LoanOfficer registerLoanOfficer(
            String fullName,
            String phoneNumber,
            String nationalId,
            String staffCode,
            String title) throws InvalidInputException {
        ensureUniqueNin(nationalId);
        String id = String.format("LO-%03d", nextOfficerSeq++);
        LoanOfficer officer = new LoanOfficer(id, fullName, phoneNumber, nationalId, staffCode, title);
        officers.add(officer);
        return officer;
    }

    /**
     * Registers a new {@link Borrower} and automatically composes their {@link SavingsAccount}.
     */
    public synchronized Borrower registerBorrower(
            String fullName,
            String phoneNumber,
            String nationalId,
            String occupation,
            double initialDeposit) throws InvalidInputException {
        ensureUniqueNin(nationalId);
        String borrowerId = String.format("BR-%03d", nextBorrowerSeq++);
        String accountNo = "SA-" + (nextAccountSeq++);
        Borrower borrower = new Borrower(
                borrowerId,
                fullName,
                phoneNumber,
                nationalId,
                occupation,
                accountNo,
                initialDeposit);
        borrowers.add(borrower);
        return borrower;
    }

    private void ensureUniqueNin(String nationalId) throws InvalidInputException {
        if (nationalId == null) {
            return;
        }
        String normalized = nationalId.trim().toUpperCase();
        for (Borrower b : borrowers) {
            if (b.getNationalId().equalsIgnoreCase(normalized)) {
                throw new InvalidInputException("A SACCO member with NIN " + normalized + " is already registered.");
            }
        }
        for (LoanOfficer o : officers) {
            if (o.getNationalId().equalsIgnoreCase(normalized)) {
                throw new InvalidInputException("A Loan Officer with NIN " + normalized + " is already registered.");
            }
        }
    }

    /**
     * Deposits UGX into a borrower's composed {@link SavingsAccount}.
     */
    public synchronized Borrower depositToSavings(String borrowerId, double amount, String narrative)
            throws InvalidInputException {
        Borrower borrower = findBorrowerById(borrowerId);
        borrower.getSavingsAccount().deposit(amount, narrative);
        return borrower;
    }

    /**
     * Withdraws UGX from a borrower's composed {@link SavingsAccount} while enforcing
     * the mandatory {@code UGX 10,000} reserve.
     */
    public synchronized Borrower withdrawFromSavings(String borrowerId, double amount, String narrative)
            throws InvalidInputException, InsufficientBalanceException {
        Borrower borrower = findBorrowerById(borrowerId);
        borrower.getSavingsAccount().withdraw(amount, narrative);
        return borrower;
    }

    /**
     * Creates a polymorphic {@link Loan} application and optionally composes {@link Collateral}
     * (enforcing the 80% maximum LTV ratio whenever collateral is supplied).
     */
    public synchronized Loan applyForLoan(
            String borrowerId,
            String loanTypeCode,
            double principal,
            double annualInterestRate,
            int termMonths,
            String collateralAssetType,
            String collateralDescription,
            double collateralEstimatedValue)
            throws InvalidInputException, InvalidLoanOperationException {
        Borrower borrower = findBorrowerById(borrowerId);
        if (loanTypeCode == null || loanTypeCode.trim().isEmpty()) {
            throw new InvalidInputException("Loan product type is required.");
        }

        String loanId = "LN-" + (nextLoanSeq++);
        String normalizedType = loanTypeCode.trim().toUpperCase();
        Loan loan;
        switch (normalizedType) {
            case "FLAT_RATE":
                loan = new FlatRateLoan(loanId, borrower, principal, annualInterestRate, termMonths);
                break;
            case "REDUCING_BALANCE":
                loan = new ReducingBalanceLoan(loanId, borrower, principal, annualInterestRate, termMonths);
                break;
            case "EMERGENCY_MICRO":
                loan = new EmergencyMicroLoan(loanId, borrower, principal, annualInterestRate, termMonths);
                break;
            default:
                nextLoanSeq--;
                throw new InvalidInputException(
                        "Unsupported loan product type: " + loanTypeCode
                                + ". Expected FLAT_RATE, REDUCING_BALANCE, or EMERGENCY_MICRO.");
        }

        boolean hasCollateralInput =
                (collateralAssetType != null && !collateralAssetType.trim().isEmpty())
                        || (collateralDescription != null && !collateralDescription.trim().isEmpty())
                        || collateralEstimatedValue > 0;

        if (hasCollateralInput) {
            try {
                String colId = "COL-" + (nextCollateralSeq++);
                Collateral collateral = new Collateral(
                        colId,
                        collateralAssetType,
                        collateralDescription,
                        collateralEstimatedValue);
                loan.attachCollateral(collateral);
            } catch (InvalidInputException | InvalidLoanOperationException ex) {
                nextLoanSeq--;
                nextCollateralSeq--;
                throw ex;
            }
        }

        loans.add(loan);
        return loan;
    }

    /**
     * Attaches collateral to an existing {@code PENDING} loan (used in credit preparation and tests).
     */
    public synchronized Collateral attachCollateralToLoan(
            String loanId,
            String assetType,
            String description,
            double estimatedValueUgx)
            throws InvalidInputException, InvalidLoanOperationException {
        Loan loan = findLoanById(loanId);
        String colId = "COL-" + (nextCollateralSeq++);
        try {
            Collateral collateral = new Collateral(colId, assetType, description, estimatedValueUgx);
            loan.attachCollateral(collateral);
            return collateral;
        } catch (InvalidInputException | InvalidLoanOperationException ex) {
            nextCollateralSeq--;
            throw ex;
        }
    }

    /**
     * Approves a {@code PENDING} loan via a {@link LoanOfficer} and disburses the loan
     * principal directly into the borrower's {@link SavingsAccount}.
     */
    public synchronized Loan approveLoan(String loanId, String officerId)
            throws InvalidInputException, InvalidLoanOperationException {
        Loan loan = findLoanById(loanId);
        LoanOfficer officer = findOfficerById(officerId);
        loan.approve(officer);
        loan.getBorrower().getSavingsAccount().deposit(
                loan.getPrincipal(),
                "Loan disbursement credited for " + loan.getLoanId() + " (" + loan.getLoanTypeLabel() + ")");
        return loan;
    }

    /**
     * Rejects a {@code PENDING} loan with an audited credit reason.
     */
    public synchronized Loan rejectLoan(String loanId, String officerId, String reason)
            throws InvalidInputException, InvalidLoanOperationException {
        Loan loan = findLoanById(loanId);
        LoanOfficer officer = findOfficerById(officerId);
        loan.reject(officer, reason);
        return loan;
    }

    /**
     * Processes a loan repayment via {@code CASH}, {@code MOBILE_MONEY}, or atomic
     * {@code SAVINGS_DEDUCTION}.
     *
     * <p><b>Transactional Data Integrity:</b> When {@code SAVINGS_DEDUCTION} is selected,
     * loan eligibility and overpayment rules are validated <i>before</i> debiting the
     * {@link SavingsAccount}, and reserve limits are verified <i>before</i> recording the
     * {@link RepaymentRecord}, guaranteeing zero partial mutations on failure.</p>
     */
    public synchronized RepaymentRecord repayLoan(String loanId, double amount, String channel)
            throws InvalidInputException, InvalidLoanOperationException, InsufficientBalanceException {
        Loan loan = findLoanById(loanId);
        if (Double.isNaN(amount) || Double.isInfinite(amount) || Math.round(amount) <= 0) {
            throw new InvalidInputException("Repayment amount must be a positive UGX amount.");
        }
        if (channel == null || channel.trim().isEmpty()) {
            throw new InvalidInputException("Payment channel is required.");
        }

        double roundedAmount = (double) Math.round(amount);
        String normalizedChannel = channel.trim().toUpperCase();
        if (!normalizedChannel.equals("CASH")
                && !normalizedChannel.equals("MOBILE_MONEY")
                && !normalizedChannel.equals("SAVINGS_DEDUCTION")) {
            throw new InvalidInputException(
                    "Invalid payment channel '" + channel + "'. Use CASH, MOBILE_MONEY, or SAVINGS_DEDUCTION.");
        }

        // Pre-check loan state & overpayment ceiling before touching savings account
        if (loan.getStatus() != LoanStatus.ACTIVE) {
            throw new InvalidLoanOperationException(
                    "Repayment rejected for " + loan.getLoanId() + ": loan status is " + loan.getStatus()
                            + " (repayments are only accepted on ACTIVE loans).");
        }
        if (roundedAmount > loan.getRemainingBalance()) {
            throw new InvalidLoanOperationException(
                    "Overpayment rejected on " + loan.getLoanId() + ": attempted payment of "
                            + JsonUtil.formatUgx(roundedAmount) + " exceeds remaining balance of "
                            + JsonUtil.formatUgx(loan.getRemainingBalance()) + ".");
        }

        if (normalizedChannel.equals("SAVINGS_DEDUCTION")) {
            loan.getBorrower().getSavingsAccount().withdraw(
                    roundedAmount,
                    "Loan repayment deduction towards " + loan.getLoanId());
        }

        return loan.recordRepayment(roundedAmount, normalizedChannel);
    }

    /**
     * Computes total member savings held across the branch in UGX.
     */
    public synchronized double calculateTotalSavingsPool() {
        double total = 0.0;
        for (Borrower b : borrowers) {
            total += b.getSavingsAccount().getBalance();
        }
        return (double) Math.round(total);
    }

    /**
     * Polymorphically sums remaining balances across all {@link LoanStatus#ACTIVE} loans
     * with zero {@code instanceof} checks.
     */
    public synchronized double calculateActiveLoanPortfolio() {
        double total = 0.0;
        for (Loan loan : loans) {
            if (loan.getStatus() == LoanStatus.ACTIVE) {
                total += loan.getRemainingBalance();
            }
        }
        return (double) Math.round(total);
    }

    /**
     * Polymorphically sums {@link Loan#calculateTotalInterest()} across all non-rejected
     * loans with zero {@code instanceof} checks.
     */
    public synchronized double calculateTotalExpectedInterest() {
        double total = 0.0;
        for (Loan loan : loans) {
            if (loan.getStatus() != LoanStatus.REJECTED) {
                total += loan.calculateTotalInterest();
            }
        }
        return (double) Math.round(total);
    }

    /**
     * Sums all repayments collected across the branch in UGX.
     */
    public synchronized double calculateTotalRepaymentsCollected() {
        double total = 0.0;
        for (Loan loan : loans) {
            total += loan.getAmountPaid();
        }
        return (double) Math.round(total);
    }

    /**
     * Collects every {@link SavingsAccount} and {@link Loan} in the branch into a single
     * polymorphic {@link Statementable} list without type checks.
     */
    public synchronized List<Statementable> getAllStatementables() {
        List<Statementable> items = new ArrayList<>();
        for (Borrower b : borrowers) {
            items.add(b.getSavingsAccount());
        }
        items.addAll(loans);
        return Collections.unmodifiableList(items);
    }

    /**
     * Resolves any {@link Statementable} (savings account or loan) uniformly by reference ID.
     */
    public synchronized Statementable findStatementableById(String refId) throws InvalidInputException {
        if (refId == null || refId.trim().isEmpty()) {
            throw new InvalidInputException("Statement reference ID is required.");
        }
        String target = refId.trim();
        for (Statementable item : getAllStatementables()) {
            if (item.getStatementId().equalsIgnoreCase(target)) {
                return item;
            }
        }
        throw new InvalidInputException("No Savings Account or Loan found with reference ID '" + target + "'.");
    }

    public synchronized Borrower findBorrowerById(String borrowerId) throws InvalidInputException {
        if (borrowerId == null || borrowerId.trim().isEmpty()) {
            throw new InvalidInputException("Borrower ID is required.");
        }
        String target = borrowerId.trim();
        for (Borrower b : borrowers) {
            if (b.getId().equalsIgnoreCase(target)) {
                return b;
            }
        }
        throw new InvalidInputException("Borrower '" + target + "' was not found.");
    }

    public synchronized LoanOfficer findOfficerById(String officerId) throws InvalidInputException {
        if (officerId == null || officerId.trim().isEmpty()) {
            throw new InvalidInputException("Loan Officer ID is required.");
        }
        String target = officerId.trim();
        for (LoanOfficer o : officers) {
            if (o.getId().equalsIgnoreCase(target)) {
                return o;
            }
        }
        throw new InvalidInputException("Loan Officer '" + target + "' was not found.");
    }

    public synchronized Loan findLoanById(String loanId) throws InvalidInputException {
        if (loanId == null || loanId.trim().isEmpty()) {
            throw new InvalidInputException("Loan ID is required.");
        }
        String target = loanId.trim();
        for (Loan l : loans) {
            if (l.getLoanId().equalsIgnoreCase(target)) {
                return l;
            }
        }
        throw new InvalidInputException("Loan '" + target + "' was not found.");
    }

    public synchronized List<LoanOfficer> getOfficers() {
        return Collections.unmodifiableList(officers);
    }

    public synchronized List<Borrower> getBorrowers() {
        return Collections.unmodifiableList(borrowers);
    }

    public synchronized List<Loan> getLoans() {
        return Collections.unmodifiableList(loans);
    }

    public String getBranchName() {
        return branchName;
    }

    public String getBranchCode() {
        return branchCode;
    }

    /**
     * Serializes branch KPIs as a JSON object.
     */
    public synchronized String toKpisJson() {
        int activeCount = 0;
        int pendingCount = 0;
        int completedCount = 0;
        for (Loan l : loans) {
            if (l.getStatus() == LoanStatus.ACTIVE) {
                activeCount++;
            } else if (l.getStatus() == LoanStatus.PENDING) {
                pendingCount++;
            } else if (l.getStatus() == LoanStatus.COMPLETED) {
                completedCount++;
            }
        }
        double expectedInterest = calculateTotalExpectedInterest();
        return "{"
                + "\"totalSavingsPool\":" + JsonUtil.number(calculateTotalSavingsPool()) + ","
                + "\"activeLoanPortfolio\":" + JsonUtil.number(calculateActiveLoanPortfolio()) + ","
                + "\"totalExpectedInterest\":" + JsonUtil.number(Math.round(expectedInterest)) + ","
                + "\"totalRepaymentsCollected\":" + JsonUtil.number(calculateTotalRepaymentsCollected()) + ","
                + "\"memberCount\":" + borrowers.size() + ","
                + "\"activeLoansCount\":" + activeCount + ","
                + "\"pendingLoansCount\":" + pendingCount + ","
                + "\"completedLoansCount\":" + completedCount + ","
                + "\"minimumReserveUgx\":" + JsonUtil.number(SavingsAccount.MINIMUM_RESERVE) + ","
                + "\"maxLtvPercent\":" + JsonUtil.number(Collateral.MAX_LTV_RATIO * 100.0)
                + "}";
    }

    /**
     * Serializes the entire SACCO branch snapshot polymorphically to JSON.
     */
    public synchronized String toDashboardJson() {
        List<String> officerJsons = new ArrayList<>();
        for (LoanOfficer o : officers) {
            officerJsons.add(o.toJson());
        }
        List<String> borrowerJsons = new ArrayList<>();
        for (Borrower b : borrowers) {
            borrowerJsons.add(b.toJson());
        }
        List<String> loanJsons = new ArrayList<>();
        for (Loan l : loans) {
            loanJsons.add(l.toJson());
        }
        return "{"
                + "\"branchName\":" + JsonUtil.quote(branchName) + ","
                + "\"branchCode\":" + JsonUtil.quote(branchCode) + ","
                + "\"kpis\":" + toKpisJson() + ","
                + "\"officers\":" + JsonUtil.toJsonArray(officerJsons) + ","
                + "\"borrowers\":" + JsonUtil.toJsonArray(borrowerJsons) + ","
                + "\"loans\":" + JsonUtil.toJsonArray(loanJsons)
                + "}";
    }
}
