import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * The SACCO itself. Keeps the register of members and loans and applies the
 * SACCO-wide business rules (unique members, borrowing limit, month-end run).
 */
public class Sacco {

    public static final double LOAN_MULTIPLIER = 3.0;       // borrow up to 3x savings
    public static final double LOAN_INTEREST_RATE = 0.12;   // 12% flat interest

    private final String name;
    private final List<Member> members = new ArrayList<>();
    private final List<Loan> loans = new ArrayList<>();
    private int nextMemberNumber = 1;
    private int monthsProcessed = 0;

    public Sacco(String name) {
        if (name == null || name.trim().isEmpty()) {
            throw new IllegalArgumentException("SACCO name cannot be empty.");
        }
        this.name = name.trim();
    }

    // ------------------------------------------------------------------
    // Members
    // ------------------------------------------------------------------

    public Member registerMember(String fullName, String phoneNumber, String nationalId) {
        String memberId = String.format("SN%03d", nextMemberNumber);
        Member member = new Member(memberId, fullName, phoneNumber, nationalId); // validates input

        for (Member existing : members) {
            if (existing.getNationalId().equals(member.getNationalId())) {
                throw new IllegalStateException("A member with National ID " + member.getNationalId()
                        + " is already registered (" + existing.getMemberId() + ").");
            }
            if (existing.getPhoneNumber().equals(member.getPhoneNumber())) {
                throw new IllegalStateException("Phone number " + member.getPhoneNumber()
                        + " is already used by " + existing.getMemberId() + ".");
            }
        }
        members.add(member);
        nextMemberNumber++;
        return member;
    }

    public Member findMember(String memberId) {
        for (Member member : members) {
            if (member.getMemberId().equalsIgnoreCase(memberId.trim())) {
                return member;
            }
        }
        throw new IllegalArgumentException("No member found with ID '" + memberId + "'.");
    }

    // ------------------------------------------------------------------
    // Accounts
    // ------------------------------------------------------------------

    public Account findAccount(String accountNumber) {
        for (Member member : members) {
            Account account = member.findAccount(accountNumber);
            if (account != null) {
                return account;
            }
        }
        throw new IllegalArgumentException("No account found with number '" + accountNumber + "'.");
    }

    /**
     * POLYMORPHISM: every account is treated simply as an Account. Each object
     * decides for itself how much interest it earns (calculateInterest) and
     * what else happens at month-end. Adding a new account type needs NO change here.
     */
    public void runMonthEnd() {
        monthsProcessed++;
        System.out.println("\n--- Month-end run #" + monthsProcessed + " ---");
        double totalInterest = 0;
        int count = 0;
        for (Member member : members) {
            for (Account account : member.getAccounts()) {
                double interest = account.applyMonthlyInterest();
                totalInterest += interest;
                count++;
                System.out.printf("%-14s %-8s (%s) interest: UGX %,10.0f -> new balance UGX %,.0f%n",
                        account.getAccountType(), account.getAccountNumber(), member.getMemberId(),
                        interest, account.getBalance());
            }
        }
        if (count == 0) {
            System.out.println("No accounts to process.");
        }
        System.out.printf("Total interest paid: UGX %,.0f across %d account(s).%n", totalInterest, count);
    }

    // ------------------------------------------------------------------
    // Loans
    // ------------------------------------------------------------------

    public double getBorrowingLimit(Member member) {
        double limit = member.getTotalSavings() * LOAN_MULTIPLIER - member.getOutstandingLoanBalance();
        return Math.max(0, limit);
    }

    public Loan applyForLoan(String memberId, double amount) {
        Member member = findMember(memberId);
        if (!member.isActive()) {
            throw new IllegalStateException("Suspended members cannot apply for loans.");
        }
        if (member.getTotalSavings() <= 0) {
            throw new IllegalStateException("Member must have savings before applying for a loan.");
        }
        double limit = getBorrowingLimit(member);
        if (amount > limit) {
            throw new IllegalStateException(String.format(
                    "Loan refused: limit is %.0fx savings minus what is already owed. Maximum you can apply for now: UGX %,.0f.",
                    LOAN_MULTIPLIER, limit));
        }
        Loan loan = new Loan(member, amount, LOAN_INTEREST_RATE); // validates amount
        member.addLoan(loan);
        loans.add(loan);
        return loan;
    }

    public Loan findLoan(String loanId) {
        for (Loan loan : loans) {
            if (loan.getLoanId().equalsIgnoreCase(loanId.trim())) {
                return loan;
            }
        }
        throw new IllegalArgumentException("No loan found with ID '" + loanId + "'.");
    }

    // ------------------------------------------------------------------
    // Reports
    // ------------------------------------------------------------------

    public void printMemberStatement(String memberId) {
        Member member = findMember(memberId);
        System.out.println("\n================ MEMBER STATEMENT ================");
        System.out.println("Member ID   : " + member.getMemberId());
        System.out.println("Name        : " + member.getFullName());
        System.out.println("Phone       : " + member.getPhoneNumber());
        System.out.println("National ID : " + member.getNationalId());
        System.out.println("Status      : " + member.getStatus());
        System.out.printf("Total savings: UGX %,.0f | Outstanding loans: UGX %,.0f | Can still borrow: UGX %,.0f%n",
                member.getTotalSavings(), member.getOutstandingLoanBalance(), getBorrowingLimit(member));

        System.out.println("\n-- Accounts --");
        if (member.getAccounts().isEmpty()) {
            System.out.println("(none)");
        }
        for (Account account : member.getAccounts()) {
            System.out.println(account); // polymorphic toString()
            for (Transaction t : account.getTransactionHistory()) {
                System.out.println("    " + t);
            }
        }

        System.out.println("\n-- Loans --");
        if (member.getLoans().isEmpty()) {
            System.out.println("(none)");
        }
        for (Loan loan : member.getLoans()) {
            System.out.println(loan);
            for (Transaction t : loan.getHistory()) {
                System.out.println("    " + t);
            }
        }
        System.out.println("==================================================");
    }

    public void printSummary() {
        double totalSavings = 0;
        double totalOutstanding = 0;
        int accountCount = 0;
        int activeMembers = 0;
        for (Member member : members) {
            totalSavings += member.getTotalSavings();
            totalOutstanding += member.getOutstandingLoanBalance();
            accountCount += member.getAccounts().size();
            if (member.isActive()) {
                activeMembers++;
            }
        }
        System.out.println("\n================ " + name.toUpperCase() + " SUMMARY ================");
        System.out.printf("Members: %d (%d active, %d suspended)%n",
                members.size(), activeMembers, members.size() - activeMembers);
        System.out.println("Accounts: " + accountCount);
        System.out.printf("Total savings held: UGX %,.0f%n", totalSavings);
        System.out.printf("Total owed on open loans: UGX %,.0f%n", totalOutstanding);
        System.out.println("Month-end runs completed: " + monthsProcessed);
        System.out.println("\n-- Loans --");
        if (loans.isEmpty()) {
            System.out.println("(none)");
        }
        for (Loan loan : loans) {
            System.out.println(loan);
        }
        System.out.println("==================================================");
    }

    public void printMembers() {
        System.out.println("\n-- Registered members --");
        if (members.isEmpty()) {
            System.out.println("(none)");
        }
        for (Member member : members) {
            System.out.println(member);
            for (Account account : member.getAccounts()) {
                System.out.println("    " + account);
            }
        }
    }

    public String getName() {
        return name;
    }

    public List<Member> getMembers() {
        return Collections.unmodifiableList(members);
    }

    public List<Loan> getLoans() {
        return Collections.unmodifiableList(loans);
    }
}
