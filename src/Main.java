import java.util.Scanner;

/**
 * Entry point of SaveNest. Run this class to start the interactive console menu.
 *
 * This class only handles input and output. All business rules live in the
 * domain classes; when they reject an action, the error message is shown here
 * and the program returns to the menu instead of crashing.
 */
public class Main {

    private static final Scanner input = new Scanner(System.in);
    private static final Sacco sacco = new Sacco("SaveNest SACCO");

    public static void main(String[] args) {
        System.out.println("==================================================");
        System.out.println("        Welcome to SaveNest SACCO System");
        System.out.println("==================================================");

        if (readYesNo("Load sample members and accounts for a quick start? (y/n): ")) {
            loadSampleData();
        }

        boolean running = true;
        while (running) {
            printMenu();
            String choice = readLine("Choose an option: ");
            try {
                switch (choice) {
                    case "1": registerMember(); break;
                    case "2": openAccount(); break;
                    case "3": deposit(); break;
                    case "4": withdraw(); break;
                    case "5": applyForLoan(); break;
                    case "6": manageLoan(); break;
                    case "7": repayLoan(); break;
                    case "8": sacco.runMonthEnd(); break;
                    case "9": changeMemberStatus(); break;
                    case "10": sacco.printMemberStatement(readLine("Member ID: ")); break;
                    case "11": sacco.printSummary(); break;
                    case "12": sacco.printMembers(); break;
                    case "0": running = false; break;
                    default: System.out.println("Invalid option. Please choose a number from the menu.");
                }
            } catch (IllegalArgumentException | IllegalStateException e) {
                System.out.println("ERROR: " + e.getMessage());
            }
        }
        System.out.println("Thank you for using SaveNest. Goodbye!");
    }

    private static void printMenu() {
        System.out.println("\n================ SAVENEST MENU ================");
        System.out.println(" 1. Register member");
        System.out.println(" 2. Open account (Savings / Fixed Deposit)");
        System.out.println(" 3. Deposit");
        System.out.println(" 4. Withdraw");
        System.out.println(" 5. Apply for loan");
        System.out.println(" 6. Approve / reject / disburse loan");
        System.out.println(" 7. Repay loan");
        System.out.println(" 8. Run month-end (interest + lock countdown)");
        System.out.println(" 9. Suspend / activate member");
        System.out.println("10. View member statement");
        System.out.println("11. View SACCO summary");
        System.out.println("12. List all members");
        System.out.println(" 0. Exit");
        System.out.println("===============================================");
    }

    // ------------------------------------------------------------------
    // Menu actions
    // ------------------------------------------------------------------

    private static void registerMember() {
        System.out.println("\n-- Register member --");
        String name = readLine("Full name: ");
        String phone = readLine("Phone number (10 digits, starts with 0): ");
        String nin = readLine("National ID / NIN (14 letters/digits): ");
        Member member = sacco.registerMember(name, phone, nin);
        System.out.println("Member registered successfully. Member ID: " + member.getMemberId());
    }

    private static void openAccount() {
        System.out.println("\n-- Open account --");
        Member member = sacco.findMember(readLine("Member ID: "));
        if (!member.isActive()) {
            throw new IllegalStateException("A suspended member cannot open new accounts.");
        }
        System.out.println("1. Savings account (min opening deposit UGX "
                + String.format("%,.0f", SavingsAccount.MINIMUM_BALANCE) + ")");
        System.out.println("2. Fixed Deposit account (min deposit UGX "
                + String.format("%,.0f", FixedDepositAccount.MINIMUM_DEPOSIT) + ")");
        String type = readLine("Account type: ");

        Account account; // declared as the base type: works for any subclass
        if (type.equals("1")) {
            double amount = readAmount("Opening deposit (UGX): ");
            account = new SavingsAccount(member, amount);
        } else if (type.equals("2")) {
            double amount = readAmount("Deposit amount (UGX): ");
            int months = readInt("Lock period in months (1-" + FixedDepositAccount.MAX_LOCK_MONTHS + "): ");
            account = new FixedDepositAccount(member, amount, months);
        } else {
            throw new IllegalArgumentException("Unknown account type. Choose 1 or 2.");
        }
        member.openAccount(account);
        System.out.println("Account opened: " + account);
    }

    private static void deposit() {
        System.out.println("\n-- Deposit --");
        Account account = sacco.findAccount(readLine("Account number: "));
        double amount = readAmount("Amount to deposit (UGX): ");
        account.deposit(amount);
        System.out.printf("Deposit successful. New balance: UGX %,.0f%n", account.getBalance());
    }

    private static void withdraw() {
        System.out.println("\n-- Withdraw --");
        Account account = sacco.findAccount(readLine("Account number: "));
        double amount = readAmount("Amount to withdraw (UGX): ");
        account.withdraw(amount);
        System.out.printf("Withdrawal successful. New balance: UGX %,.0f%n", account.getBalance());
    }

    private static void applyForLoan() {
        System.out.println("\n-- Apply for loan --");
        Member member = sacco.findMember(readLine("Member ID: "));
        System.out.printf("Savings: UGX %,.0f | Maximum you can apply for: UGX %,.0f | Interest: %.0f%% flat%n",
                member.getTotalSavings(), sacco.getBorrowingLimit(member), Sacco.LOAN_INTEREST_RATE * 100);
        double amount = readAmount("Loan amount (UGX): ");
        Loan loan = sacco.applyForLoan(member.getMemberId(), amount);
        System.out.println("Loan application submitted: " + loan);
    }

    private static void manageLoan() {
        System.out.println("\n-- Manage loan --");
        Loan loan = sacco.findLoan(readLine("Loan ID: "));
        System.out.println("Current: " + loan);
        System.out.println("1. Approve   2. Reject   3. Disburse");
        String action = readLine("Action: ");
        switch (action) {
            case "1": loan.approve(); break;
            case "2": loan.reject(); break;
            case "3": loan.disburse(); break;
            default: throw new IllegalArgumentException("Unknown action. Choose 1, 2 or 3.");
        }
        System.out.println("Done. Loan is now " + loan.getStatus() + ".");
    }

    private static void repayLoan() {
        System.out.println("\n-- Repay loan --");
        Loan loan = sacco.findLoan(readLine("Loan ID: "));
        System.out.printf("Remaining balance: UGX %,.0f (status %s)%n", loan.getRemainingBalance(), loan.getStatus());
        double amount = readAmount("Repayment amount (UGX): ");
        loan.repay(amount);
        System.out.printf("Repayment received. Remaining: UGX %,.0f | Status: %s%n",
                loan.getRemainingBalance(), loan.getStatus());
    }

    private static void changeMemberStatus() {
        System.out.println("\n-- Suspend / activate member --");
        Member member = sacco.findMember(readLine("Member ID: "));
        System.out.println(member.getFullName() + " is currently " + member.getStatus() + ".");
        System.out.println("1. Suspend   2. Activate");
        String action = readLine("Action: ");
        if (action.equals("1")) {
            member.suspend();
        } else if (action.equals("2")) {
            member.activate();
        } else {
            throw new IllegalArgumentException("Unknown action. Choose 1 or 2.");
        }
        System.out.println("Done. " + member.getMemberId() + " is now " + member.getStatus() + ".");
    }

    // ------------------------------------------------------------------
    // Sample data (optional, to save time during the presentation)
    // ------------------------------------------------------------------

    private static void loadSampleData() {
        Member alice = sacco.registerMember("Alice Namukasa", "0772123456", "CM90012345ABCD");
        Member brian = sacco.registerMember("Brian Okello", "0701987654", "CF85067890EFGH");

        Account aliceSavings = new SavingsAccount(alice, 500_000);
        alice.openAccount(aliceSavings);
        alice.openAccount(new FixedDepositAccount(alice, 1_000_000, 2));
        brian.openAccount(new SavingsAccount(brian, 200_000));

        System.out.println("Sample data loaded:");
        sacco.printMembers();
    }

    // ------------------------------------------------------------------
    // Input helpers (re-ask until the user types something valid)
    // ------------------------------------------------------------------

    private static String readLine(String prompt) {
        System.out.print(prompt);
        if (!input.hasNextLine()) {
            System.out.println("\nInput closed. Exiting SaveNest.");
            System.exit(0);
        }
        return input.nextLine().trim();
    }

    private static double readAmount(String prompt) {
        while (true) {
            String text = readLine(prompt).replace(",", "");
            try {
                double value = Double.parseDouble(text);
                if (Double.isNaN(value) || Double.isInfinite(value)) {
                    throw new NumberFormatException();
                }
                return value;
            } catch (NumberFormatException e) {
                System.out.println("Please enter a number (e.g. 50000).");
            }
        }
    }

    private static int readInt(String prompt) {
        while (true) {
            String text = readLine(prompt);
            try {
                return Integer.parseInt(text);
            } catch (NumberFormatException e) {
                System.out.println("Please enter a whole number.");
            }
        }
    }

    private static boolean readYesNo(String prompt) {
        while (true) {
            String answer = readLine(prompt).toLowerCase();
            if (answer.equals("y") || answer.equals("yes")) {
                return true;
            }
            if (answer.equals("n") || answer.equals("no")) {
                return false;
            }
            System.out.println("Please type y or n.");
        }
    }
}
