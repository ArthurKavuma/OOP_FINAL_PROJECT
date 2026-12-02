import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Member {

    public enum Status {
        ACTIVE, SUSPENDED
    }

    private final String memberId;
    private final String nationalId;
    private String fullName;
    private String phoneNumber;
    private Status status;
    private final List<Account> accounts = new ArrayList<>();
    private final List<Loan> loans = new ArrayList<>();

    public Member(String memberId, String fullName, String phoneNumber, String nationalId) {
        if (memberId == null || memberId.trim().isEmpty()) {
            throw new IllegalArgumentException("Member ID cannot be empty.");
        }
        this.memberId = memberId;
        setFullName(fullName);
        setPhoneNumber(phoneNumber);
        this.nationalId = validateNationalId(nationalId);
        this.status = Status.ACTIVE;
    }

    public void setFullName(String fullName) {
        if (fullName == null || fullName.trim().isEmpty()) {
            throw new IllegalArgumentException("Name cannot be empty.");
        }
        String cleaned = fullName.trim().replaceAll("\\s+", " ");
        if (!cleaned.matches("[A-Za-z][A-Za-z '\\-]*[A-Za-z]")) {
            throw new IllegalArgumentException(
                    "Name must contain only letters, spaces, apostrophes or hyphens (at least 2 letters).");
        }
        this.fullName = cleaned;
    }

    public void setPhoneNumber(String phoneNumber) {
        if (phoneNumber == null || !phoneNumber.trim().matches("0\\d{9}")) {
            throw new IllegalArgumentException("Phone number must be 10 digits and start with 0 (e.g. 0772123456).");
        }
        this.phoneNumber = phoneNumber.trim();
    }

    private static String validateNationalId(String nationalId) {
        if (nationalId == null || nationalId.trim().isEmpty()) {
            throw new IllegalArgumentException("National ID cannot be empty.");
        }
        String cleaned = nationalId.trim().toUpperCase();
        if (!cleaned.matches("[A-Z0-9]{14}")) {
            throw new IllegalArgumentException("National ID (NIN) must be exactly 14 letters/digits.");
        }
        return cleaned;
    }

    public void suspend() {
        if (status == Status.SUSPENDED) {
            throw new IllegalStateException("Member " + memberId + " is already suspended.");
        }
        status = Status.SUSPENDED;
    }

    public void activate() {
        if (status == Status.ACTIVE) {
            throw new IllegalStateException("Member " + memberId + " is already active.");
        }
        status = Status.ACTIVE;
    }

    public boolean isActive() {
        return status == Status.ACTIVE;
    }

    public void openAccount(Account account) {
        if (account == null) {
            throw new IllegalArgumentException("Account cannot be null.");
        }
        if (account.getOwner() != this) {
            throw new IllegalArgumentException("This account belongs to a different member.");
        }
        if (!isActive()) {
            throw new IllegalStateException("A suspended member cannot open new accounts.");
        }
        accounts.add(account);
    }

    public void addLoan(Loan loan) {
        if (loan == null || loan.getBorrower() != this) {
            throw new IllegalArgumentException("This loan does not belong to member " + memberId + ".");
        }
        loans.add(loan);
    }

    public Account findAccount(String accountNumber) {
        for (Account account : accounts) {
            if (account.getAccountNumber().equalsIgnoreCase(accountNumber.trim())) {
                return account;
            }
        }
        return null;
    }

    public double getTotalSavings() {
        double total = 0;
        for (Account account : accounts) {
            total += account.getBalance();
        }
        return total;
    }

    public double getOutstandingLoanBalance() {
        double total = 0;
        for (Loan loan : loans) {
            if (loan.isOpen()) {
                total += loan.getRemainingBalance();
            }
        }
        return total;
    }

    public String getMemberId() {
        return memberId;
    }

    public String getFullName() {
        return fullName;
    }

    public String getPhoneNumber() {
        return phoneNumber;
    }

    public String getNationalId() {
        return nationalId;
    }

    public Status getStatus() {
        return status;
    }

    public List<Account> getAccounts() {
        return Collections.unmodifiableList(accounts);
    }

    public List<Loan> getLoans() {
        return Collections.unmodifiableList(loans);
    }

    @Override
    public String toString() {
        return String.format("%s | %-22s | %s | NIN: %s | %s | Savings: UGX %,.0f | Owes: UGX %,.0f",
                memberId, fullName, phoneNumber, nationalId, status,
                getTotalSavings(), getOutstandingLoanBalance());
    }
}
