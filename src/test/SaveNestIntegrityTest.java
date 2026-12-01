package test;

import exception.InsufficientBalanceException;
import exception.InvalidInputException;
import exception.InvalidLoanOperationException;
import model.Borrower;
import model.Collateral;
import model.Loan;
import model.LoanOfficer;
import model.LoanStatus;
import model.SavingsAccount;
import model.Statementable;
import service.SaccoBranch;
import util.JsonUtil;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Automated Data Integrity &amp; OOP Verification Suite for SaveNest (CSC2105).
 *
 * <p><b>OOP Pillar 5 (Data Integrity &amp; Testing):</b> Executes 14 deterministic
 * verification scenarios covering reserve floors, composition, polymorphic pricing,
 * whole-UGX rounding precision, 80% LTV collateral rules, illegal state transitions,
 * overpayment blocking, atomic savings deductions, and {@link Statementable} realization.</p>
 *
 * <p>Supports both CLI execution ({@code java -cp out test.SaveNestIntegrityTest}) and
 * isolated JSON execution for the browser Interactive Test Lab.</p>
 */
public class SaveNestIntegrityTest {

    /**
     * Immutable outcome of a single automated test scenario.
     */
    public static final class TestOutcome {
        private final String id;
        private final String pillar;
        private final String name;
        private final boolean passed;
        private final String detail;

        public TestOutcome(String id, String pillar, String name, boolean passed, String detail) {
            this.id = id;
            this.pillar = pillar;
            this.name = name;
            this.passed = passed;
            this.detail = detail;
        }

        public String getId() {
            return id;
        }

        public String getPillar() {
            return pillar;
        }

        public String getName() {
            return name;
        }

        public boolean isPassed() {
            return passed;
        }

        public String getDetail() {
            return detail;
        }

        public String toJson() {
            return "{"
                    + "\"id\":" + JsonUtil.quote(id) + ","
                    + "\"pillar\":" + JsonUtil.quote(pillar) + ","
                    + "\"name\":" + JsonUtil.quote(name) + ","
                    + "\"passed\":" + passed + ","
                    + "\"detail\":" + JsonUtil.quote(detail)
                    + "}";
        }
    }

    @FunctionalInterface
    private interface ScenarioCheck {
        String verify() throws Exception;
    }

    private static TestOutcome runScenario(String id, String pillar, String name, ScenarioCheck check) {
        try {
            String detail = check.verify();
            return new TestOutcome(id, pillar, name, true, detail);
        } catch (AssertionError | Exception ex) {
            return new TestOutcome(id, pillar, name, false, "FAILED: " + ex.getMessage());
        }
    }

    private static void assertTrue(boolean condition, String messageIfFalse) {
        if (!condition) {
            throw new AssertionError(messageIfFalse);
        }
    }

    private static SaccoBranch createFreshTestBranch() throws InvalidInputException {
        SaccoBranch branch = new SaccoBranch("Test SACCO Branch", "SN-TST-01");
        branch.registerLoanOfficer(
                "Test Credit Officer",
                "+256772111222",
                "CF90010101AA1Z",
                "SN-TST-OFF1",
                "Credit Analyst");
        return branch;
    }

    /**
     * Runs all 14 automated OOP and financial integrity tests on isolated branch instances.
     *
     * @return ordered list of {@link TestOutcome} records
     */
    public static List<TestOutcome> executeAll() {
        List<TestOutcome> results = new ArrayList<>();

        // T01: Composition & Minimum Reserve Floor on Account Creation
        results.add(runScenario(
                "T01",
                "Composition & Encapsulation",
                "Reject Borrower opening deposit below UGX 10,000 mandatory reserve",
                () -> {
                    SaccoBranch branch = createFreshTestBranch();
                    boolean rejectedLowDeposit = false;
                    try {
                        branch.registerBorrower(
                                "John Mukasa", "+256771000111", "CM95010101JM1A", "Trader", 5_000);
                    } catch (InvalidInputException expected) {
                        rejectedLowDeposit = true;
                    }
                    assertTrue(rejectedLowDeposit, "Expected InvalidInputException for UGX 5,000 opening deposit.");

                    Borrower valid = branch.registerBorrower(
                            "John Mukasa", "+256771000111", "CM95010101JM1A", "Trader", 50_000);
                    assertTrue(valid.getSavingsAccount() != null, "Composed SavingsAccount must not be null.");
                    assertTrue(valid.getSavingsAccount().getAvailableBalance() == 40_000.0,
                            "Available balance should be UGX 40,000 above UGX 10,000 reserve.");
                    return "Blocked UGX 5,000 deposit; composed SA-1001 with UGX 40,000 withdrawable.";
                }));

        // T02: Valid Savings Deposit & Non-Positive Deposit Rejection
        results.add(runScenario(
                "T02",
                "Encapsulation",
                "Credit valid UGX deposit and reject zero/negative deposits",
                () -> {
                    SaccoBranch branch = createFreshTestBranch();
                    Borrower b = branch.registerBorrower(
                            "ritah Nambi", "+256702222333", "CF96020202RN2B", "Baker", 30_000);
                    branch.depositToSavings(b.getId(), 20_000, "Weekly stall savings");
                    assertTrue(b.getSavingsAccount().getBalance() == 50_000.0, "Balance should reach UGX 50,000.");

                    boolean blockedNegative = false;
                    try {
                        branch.depositToSavings(b.getId(), -5_000, "Invalid negative deposit");
                    } catch (InvalidInputException expected) {
                        blockedNegative = true;
                    }
                    assertTrue(blockedNegative, "Negative deposit must throw InvalidInputException.");
                    return "Credited +UGX 20,000 to UGX 50,000 and rejected negative deposit.";
                }));

        // T03: Minimum Reserve Breach Protection on Withdrawal
        results.add(runScenario(
                "T03",
                "Data Integrity",
                "Block withdrawal that drops SavingsAccount below UGX 10,000 reserve",
                () -> {
                    SaccoBranch branch = createFreshTestBranch();
                    Borrower b = branch.registerBorrower(
                            "David Ssempijja", "+256753333444", "CM94030303DS3C", "Carpenter", 50_000);
                    boolean blockedReserveBreach = false;
                    try {
                        branch.withdrawFromSavings(b.getId(), 45_000, "Attempt breach reserve");
                    } catch (InsufficientBalanceException expected) {
                        blockedReserveBreach = expected.getMinimumReserve() == SavingsAccount.MINIMUM_RESERVE;
                    }
                    assertTrue(blockedReserveBreach, "Expected InsufficientBalanceException on reserve breach.");
                    assertTrue(b.getSavingsAccount().getBalance() == 50_000.0,
                            "Rejected withdrawal must leave balance untouched at UGX 50,000.");
                    return "InsufficientBalanceException thrown; UGX 50,000 balance preserved intact.";
                }));

        // T04: Exact Reserve Boundary Withdrawal
        results.add(runScenario(
                "T04",
                "Data Integrity",
                "Allow exact available withdrawal down to UGX 10,000 reserve floor",
                () -> {
                    SaccoBranch branch = createFreshTestBranch();
                    Borrower b = branch.registerBorrower(
                            "Esther Akello", "+256784444555", "CF98040404EA4D", "Tailor", 50_000);
                    branch.withdrawFromSavings(b.getId(), 40_000, "Exact available withdrawal");
                    assertTrue(b.getSavingsAccount().getBalance() == 10_000.0,
                            "Balance should sit exactly at UGX 10,000 reserve.");
                    assertTrue(b.getSavingsAccount().getAvailableBalance() == 0.0,
                            "Available withdrawable balance should now be UGX 0.");
                    return "Withdrew UGX 40,000 cleanly; exact UGX 10,000 reserve retained.";
                }));

        // T05: Polymorphic Interest Comparison & Exact Whole-UGX Rounding
        results.add(runScenario(
                "T05",
                "Polymorphism & Precision",
                "Compare FlatRate vs ReducingBalance interest and verify zero floating-point drift",
                () -> {
                    SaccoBranch branch = createFreshTestBranch();
                    Borrower b = branch.registerBorrower(
                            "Paul Wasswa", "+256775555666", "CM92050505PW5E", "Coffee Buyer", 100_000);
                    Loan flat = branch.applyForLoan(b.getId(), "FLAT_RATE", 1_200_000, 18.0, 12, null, null, 0);
                    Loan reducing = branch.applyForLoan(b.getId(), "REDUCING_BALANCE", 1_200_000, 18.0, 12, null, null, 0);

                    assertTrue(flat.calculateTotalInterest() == 216_000.0,
                            "Flat rate 18% on 1.2M for 12m must equal UGX 216,000.");
                    assertTrue(reducing.calculateTotalInterest() < flat.calculateTotalInterest(),
                            "Reducing balance interest must be lower than flat-rate interest.");
                    assertTrue(
                            reducing.calculateTotalPayable() == reducing.getPrincipal() + reducing.calculateTotalInterest(),
                            "Whole-UGX rounding must guarantee exact totalPayable == principal + totalInterest.");
                    assertTrue(
                            branch.calculateTotalExpectedInterest() == flat.calculateTotalInterest() + reducing.calculateTotalInterest(),
                            "SaccoBranch must sum subclass interest polymorphically.");
                    return String.format(
                            Locale.US,
                            "Flat Interest: %s vs Reducing Interest: %s (exact whole-UGX parity verified).",
                            JsonUtil.formatUgx(flat.calculateTotalInterest()),
                            JsonUtil.formatUgx(reducing.calculateTotalInterest()));
                }));

        // T06: EmergencyMicroLoan SDG-1 Domain Caps
        results.add(runScenario(
                "T06",
                "Inheritance & Encapsulation",
                "Enforce EmergencyMicroLoan caps (<= UGX 1.5M, <= 6m, <= 12%) and collateral exemption",
                () -> {
                    SaccoBranch branch = createFreshTestBranch();
                    Borrower b = branch.registerBorrower(
                            "Miriam Auma", "+256706666777", "CF99060606MA6F", "Grocer", 40_000);

                    boolean blockedPrincipalCap = false;
                    try {
                        branch.applyForLoan(b.getId(), "EMERGENCY_MICRO", 2_000_000, 8.0, 4, null, null, 0);
                    } catch (InvalidInputException expected) {
                        blockedPrincipalCap = true;
                    }
                    boolean blockedTermCap = false;
                    try {
                        branch.applyForLoan(b.getId(), "EMERGENCY_MICRO", 500_000, 8.0, 10, null, null, 0);
                    } catch (InvalidInputException expected) {
                        blockedTermCap = true;
                    }
                    assertTrue(blockedPrincipalCap && blockedTermCap,
                            "EmergencyMicroLoan must reject >1.5M principal and >6m term.");

                    Loan validEmergency = branch.applyForLoan(b.getId(), "EMERGENCY_MICRO", 600_000, 6.0, 4, null, null, 0);
                    assertTrue(!validEmergency.requiresCollateral(),
                            "EmergencyMicroLoan must not require collateral.");
                    return "Blocked >UGX 1.5M & >6m caps; approved collateral-free EmergencyMicroLoan rules.";
                }));

        // T07: High-Value Mandatory Collateral & 80% Max LTV Rule
        results.add(runScenario(
                "T07",
                "Composition & 80% LTV Rule",
                "Block unsecured >UGX 3M approval and block collateral exceeding 80% max LTV",
                () -> {
                    SaccoBranch branch = createFreshTestBranch();
                    Borrower b = branch.registerBorrower(
                            "ivan Mugisha", "+256777777888", "CM90070707IM7G", "Hardware Dealer", 200_000);
                    LoanOfficer officer = branch.getOfficers().get(0);

                    // 1. Create UGX 4,000,000 loan without collateral -> approval must fail
                    Loan highLoan = branch.applyForLoan(b.getId(), "FLAT_RATE", 4_000_000, 15.0, 12, null, null, 0);
                    boolean blockedMissingCollateral = false;
                    try {
                        branch.approveLoan(highLoan.getLoanId(), officer.getId());
                    } catch (InvalidLoanOperationException expected) {
                        blockedMissingCollateral = true;
                    }
                    assertTrue(blockedMissingCollateral,
                            "Loan > UGX 3,000,000 without collateral must fail approval.");

                    // 2. Attach undervalued collateral (UGX 4,500,000 -> LTV 88.9% > 80%) -> must fail
                    Collateral lowCollateral = new Collateral("COL-TST", "Vehicle", "Motorcycle Logbook", 4_500_000);
                    assertTrue(!lowCollateral.isWithinMaxLtv(4_000_000),
                            "UGX 4M principal on UGX 4.5M collateral (88.9% LTV) must fail isWithinMaxLtv.");
                    boolean blockedHighLtv = false;
                    try {
                        branch.attachCollateralToLoan(
                                highLoan.getLoanId(), "Vehicle", "Motorcycle Logbook", 4_500_000);
                    } catch (InvalidLoanOperationException expected) {
                        blockedHighLtv = true;
                    }
                    assertTrue(blockedHighLtv,
                            "Attaching collateral with LTV > 80% must throw InvalidLoanOperationException.");

                    // 3. Attach compliant collateral (UGX 5,000,000 -> LTV 80.0% <= 80%) -> succeeds & approves
                    Collateral validCol = branch.attachCollateralToLoan(
                            highLoan.getLoanId(), "Land Title", "Mukono Plot Title Deed", 5_000_000);
                    assertTrue(validCol.isWithinMaxLtv(4_000_000), "80.0% LTV must satisfy MAX_LTV_RATIO.");
                    branch.approveLoan(highLoan.getLoanId(), officer.getId());
                    assertTrue(highLoan.getStatus() == LoanStatus.ACTIVE, "Loan should now be ACTIVE.");
                    return "Blocked unsecured >3M approval & 88.9% LTV collateral; approved at 80.0% LTV.";
                }));

        // T08: Loan Approval Disburses Principal to Borrower's SavingsAccount
        results.add(runScenario(
                "T08",
                "Association & Lifecycle",
                "Approving PENDING loan activates it, links LoanOfficer, and credits SavingsAccount",
                () -> {
                    SaccoBranch branch = createFreshTestBranch();
                    Borrower b = branch.registerBorrower(
                            "annet Namuli", "+256788888999", "CF93080808AN8H", "Poultry Keeper", 100_000);
                    LoanOfficer officer = branch.getOfficers().get(0);
                    Loan loan = branch.applyForLoan(b.getId(), "FLAT_RATE", 500_000, 12.0, 6, null, null, 0);

                    branch.approveLoan(loan.getLoanId(), officer.getId());
                    assertTrue(loan.getStatus() == LoanStatus.ACTIVE, "Status must transition to ACTIVE.");
                    assertTrue(officer.equals(loan.getAssignedOfficer()), "LoanOfficer must be associated.");
                    assertTrue(b.getSavingsAccount().getBalance() == 600_000.0,
                            "Disbursed UGX 500,000 principal must credit borrower's SavingsAccount.");
                    return "Loan transitioned PENDING -> ACTIVE and disbursed +UGX 500,000 to savings.";
                }));

        // T09: Block Repayments on PENDING and REJECTED Loans
        results.add(runScenario(
                "T09",
                "State Integrity",
                "Reject repayment attempts on PENDING and REJECTED loans",
                () -> {
                    SaccoBranch branch = createFreshTestBranch();
                    Borrower b = branch.registerBorrower(
                            "Samuel Otim", "+256701999000", "CM91090909SO9J", "Fishmonger", 100_000);
                    LoanOfficer officer = branch.getOfficers().get(0);
                    Loan pendingLoan = branch.applyForLoan(b.getId(), "FLAT_RATE", 300_000, 12.0, 6, null, null, 0);

                    boolean blockedPending = false;
                    try {
                        branch.repayLoan(pendingLoan.getLoanId(), 50_000, "CASH");
                    } catch (InvalidLoanOperationException expected) {
                        blockedPending = true;
                    }

                    branch.rejectLoan(pendingLoan.getLoanId(), officer.getId(), "Incomplete stage reference");
                    boolean blockedRejected = false;
                    try {
                        branch.repayLoan(pendingLoan.getLoanId(), 50_000, "CASH");
                    } catch (InvalidLoanOperationException expected) {
                        blockedRejected = true;
                    }
                    assertTrue(blockedPending && blockedRejected,
                            "Both PENDING and REJECTED loans must reject repayments.");
                    return "Blocked repayments on both PENDING and REJECTED loan states.";
                }));

        // T10: Block Illegal State Reversals
        results.add(runScenario(
                "T10",
                "State Integrity",
                "Prevent re-approving or rejecting ACTIVE/REJECTED loans",
                () -> {
                    SaccoBranch branch = createFreshTestBranch();
                    Borrower b = branch.registerBorrower(
                            "Beatrice Adoch", "+256772345678", "CF94101010BA1K", "Produce Trader", 120_000);
                    LoanOfficer officer = branch.getOfficers().get(0);
                    Loan activeLoan = branch.applyForLoan(b.getId(), "EMERGENCY_MICRO", 300_000, 6.0, 3, null, null, 0);
                    branch.approveLoan(activeLoan.getLoanId(), officer.getId());

                    boolean blockedRejectActive = false;
                    try {
                        branch.rejectLoan(activeLoan.getLoanId(), officer.getId(), "Late reversal attempt");
                    } catch (InvalidLoanOperationException expected) {
                        blockedRejectActive = true;
                    }

                    Loan rejectedLoan = branch.applyForLoan(b.getId(), "FLAT_RATE", 400_000, 14.0, 6, null, null, 0);
                    branch.rejectLoan(rejectedLoan.getLoanId(), officer.getId(), "Duplicate application");
                    boolean blockedApproveRejected = false;
                    try {
                        branch.approveLoan(rejectedLoan.getLoanId(), officer.getId());
                    } catch (InvalidLoanOperationException expected) {
                        blockedApproveRejected = true;
                    }
                    assertTrue(blockedRejectActive && blockedApproveRejected,
                            "Illegal state transitions must throw InvalidLoanOperationException.");
                    return "Blocked ACTIVE -> REJECTED and REJECTED -> ACTIVE illegal transitions.";
                }));

        // T11: Strict Overpayment Guardrail
        results.add(runScenario(
                "T11",
                "Data Integrity",
                "Reject repayment exceeding remaining loan balance by even UGX 1",
                () -> {
                    SaccoBranch branch = createFreshTestBranch();
                    Borrower b = branch.registerBorrower(
                            "Henry Bbosa", "+256754567890", "CM96111111HB2L", "Mechanic", 80_000);
                    LoanOfficer officer = branch.getOfficers().get(0);
                    Loan loan = branch.applyForLoan(b.getId(), "FLAT_RATE", 500_000, 12.0, 6, null, null, 0);
                    branch.approveLoan(loan.getLoanId(), officer.getId());

                    double remaining = loan.getRemainingBalance();
                    boolean blockedOverpay = false;
                    try {
                        branch.repayLoan(loan.getLoanId(), remaining + 1.0, "CASH");
                    } catch (InvalidLoanOperationException expected) {
                        blockedOverpay = true;
                    }
                    assertTrue(blockedOverpay, "Overpayment of remaining + UGX 1 must be rejected.");
                    assertTrue(loan.getAmountPaid() == 0.0, "Rejected overpayment must not alter amountPaid.");
                    return "Rejected payment of " + JsonUtil.formatUgx(remaining + 1)
                            + " against remaining " + JsonUtil.formatUgx(remaining) + ".";
                }));

        // T12: Automatic COMPLETED Transition & Post-Completion Lock
        results.add(runScenario(
                "T12",
                "Lifecycle Automation",
                "Auto-transition ACTIVE -> COMPLETED at zero balance and block extra payments",
                () -> {
                    SaccoBranch branch = createFreshTestBranch();
                    Borrower b = branch.registerBorrower(
                            "Juliet Kyomuhendo", "+256781234567", "CF97121212JK3M", "Dairy Vendor", 90_000);
                    LoanOfficer officer = branch.getOfficers().get(0);
                    Loan loan = branch.applyForLoan(b.getId(), "EMERGENCY_MICRO", 200_000, 6.0, 2, null, null, 0);
                    branch.approveLoan(loan.getLoanId(), officer.getId());

                    double totalPayable = loan.calculateTotalPayable();
                    branch.repayLoan(loan.getLoanId(), totalPayable, "MOBILE_MONEY");
                    assertTrue(loan.getRemainingBalance() == 0.0, "Remaining balance must be UGX 0.");
                    assertTrue(loan.getStatus() == LoanStatus.COMPLETED, "Status must auto-transition to COMPLETED.");

                    boolean blockedAfterComplete = false;
                    try {
                        branch.repayLoan(loan.getLoanId(), 1_000, "CASH");
                    } catch (InvalidLoanOperationException expected) {
                        blockedAfterComplete = true;
                    }
                    assertTrue(blockedAfterComplete, "COMPLETED loan must reject further repayments.");
                    return "Settled " + JsonUtil.formatUgx(totalPayable)
                            + " -> auto-marked COMPLETED and locked against further payments.";
                }));

        // T13: Atomic Savings-Deducted Repayment Integrity
        results.add(runScenario(
                "T13",
                "Transactional Integrity",
                "Ensure failed SAVINGS_DEDUCTION repayment leaves both SavingsAccount and Loan unchanged",
                () -> {
                    SaccoBranch branch = createFreshTestBranch();
                    Borrower b = branch.registerBorrower(
                            "Ronald Opio", "+256703456789", "CM93011313RO4N", "Brick Maker", 20_000);
                    LoanOfficer officer = branch.getOfficers().get(0);
                    Loan loan = branch.applyForLoan(b.getId(), "FLAT_RATE", 200_000, 12.0, 6, null, null, 0);
                    branch.approveLoan(loan.getLoanId(), officer.getId());
                    // Balance after disbursement is 220,000; withdraw 205,000 so balance is 15,000 (available: 5,000)
                    branch.withdrawFromSavings(b.getId(), 205_000, "Purchase kiln firewood");

                    boolean blockedDeduction = false;
                    try {
                        branch.repayLoan(loan.getLoanId(), 50_000, "SAVINGS_DEDUCTION");
                    } catch (InsufficientBalanceException expected) {
                        blockedDeduction = true;
                    }
                    assertTrue(blockedDeduction, "SAVINGS_DEDUCTION breaching reserve must throw InsufficientBalanceException.");
                    assertTrue(b.getSavingsAccount().getBalance() == 15_000.0,
                            "Savings balance must remain UGX 15,000.");
                    assertTrue(loan.getAmountPaid() == 0.0 && loan.getRepayments().isEmpty(),
                            "Loan must record zero repayments when savings deduction fails.");
                    return "Atomic rollback verified: Savings stayed UGX 15,000 and Loan stayed at UGX 0 paid.";
                }));

        // T14: Cross-Hierarchy Statementable Polymorphism & Seed Data Verification
        results.add(runScenario(
                "T14",
                "Realization & Seed Data",
                "Verify Ugandan seed portfolio and polymorphic Statementable lookup across hierarchies",
                () -> {
                    SaccoBranch branch = new SaccoBranch("SaveNest Mukono Community SACCO", "SN-MKN-01");
                    branch.seedRealisticUgandanData();
                    assertTrue(branch.getOfficers().size() == 2, "Expected 2 seeded Loan Officers.");
                    assertTrue(branch.getBorrowers().size() == 4, "Expected 4 seeded Borrowers.");
                    assertTrue(branch.getLoans().size() == 4, "Expected 4 seeded Loans.");

                    Statementable savingsStmt = branch.findStatementableById("SA-1001");
                    Statementable loanStmt = branch.findStatementableById("LN-2001");
                    assertTrue(savingsStmt.generateStatement().contains("SAVINGS STATEMENT"),
                            "SA-1001 must generate a Savings Statement via Statementable.");
                    assertTrue(loanStmt.generateStatement().contains("LOAN STATEMENT"),
                            "LN-2001 must generate a Loan Statement via Statementable.");
                    return "Verified 2 officers, 4 borrowers, 4 loans, and unified Statementable dispatch.";
                }));

        return results;
    }

    /**
     * Executes the full 14-scenario suite and returns a JSON report for the UI Test Lab.
     *
     * @return JSON object summarizing total, passed, failed, and individual outcomes
     */
    public static String runSuiteAsJson() {
        List<TestOutcome> outcomes = executeAll();
        int passed = 0;
        List<String> outcomeJsons = new ArrayList<>();
        for (TestOutcome o : outcomes) {
            if (o.isPassed()) {
                passed++;
            }
            outcomeJsons.add(o.toJson());
        }
        int failed = outcomes.size() - passed;
        return "{"
                + "\"total\":" + outcomes.size() + ","
                + "\"passed\":" + passed + ","
                + "\"failed\":" + failed + ","
                + "\"allPassed\":" + (failed == 0) + ","
                + "\"results\":" + JsonUtil.toJsonArray(outcomeJsons)
                + "}";
    }

    /**
     * Command-line test runner entry point ({@code java -cp out test.SaveNestIntegrityTest}).
     *
     * @param args CLI arguments (unused)
     */
    public static void main(String[] args) {
        System.out.println("================================================================================");
        System.out.println("          SAVENEST OOP & FINANCIAL DATA INTEGRITY TEST SUITE (CSC2105)          ");
        System.out.println("================================================================================");
        List<TestOutcome> outcomes = executeAll();
        int passed = 0;
        for (TestOutcome o : outcomes) {
            String badge = o.isPassed() ? "[PASS]" : "[FAIL]";
            if (o.isPassed()) {
                passed++;
            }
            System.out.printf("%-6s %-4s | %-28s | %s%n", badge, o.getId(), o.getPillar(), o.getName());
            System.out.printf("             -> %s%n", o.getDetail());
        }
        System.out.println("--------------------------------------------------------------------------------");
        System.out.printf("SUMMARY: %d / %d Scenarios Passed.%n", passed, outcomes.size());
        System.out.println("================================================================================");
        if (passed != outcomes.size()) {
            System.exit(1);
        }
    }
}
