# SaveNest SACCO System

SaveNest is a simple console-based SACCO (Savings and Credit Cooperative Organization) management application written in Java. It was built for **CSC2105: Object Oriented Programming** to demonstrate core OOP principles—encapsulation, abstraction, inheritance, polymorphism, and data integrity—using 8 clean classes.

## Features
- **Member Management:** Register members with validated names, Ugandan phone numbers (10 digits starting with `0`), and 14-character National IDs (NIN). Suspend or reactivate members.
- **Savings & Fixed Deposit Accounts:**
  - **Savings Account:** Earns 5% annual interest and enforces a minimum balance of UGX 10,000.
  - **Fixed Deposit Account:** Earns 10% annual interest (minimum deposit UGX 100,000) and locks funds for 1–60 months until maturity.
- **Loan Management:** Active members can borrow up to **3× their total savings** (minus any open loans) at 12% flat interest. Loans follow a strict lifecycle: `PENDING → APPROVED → ACTIVE → CLEARED` (or `REJECTED`), and overpayments are blocked.
- **Month-End Processing:** Applies monthly interest across all accounts polymorphically and counts down Fixed Deposit lock periods.
- **Transaction History & Reports:** Every deposit, withdrawal, interest credit, loan disbursement, and repayment is stored as an immutable `Transaction` record. View member statements or a full SACCO summary from the menu.

## Project Structure

| File | Purpose |
|---|---|
| `src/Account.java` | Abstract base class for all accounts. Protects balance with `final` transaction methods and defines abstract hooks for subclasses. |
| `src/SavingsAccount.java` | Subclass of `Account` with a 5% annual rate and UGX 10,000 minimum balance rule. |
| `src/FixedDepositAccount.java` | Subclass of `Account` with a 10% annual rate and lock-period withdrawal rule. |
| `src/Member.java` | Represents a SACCO member, their validation rules, status (`ACTIVE`/`SUSPENDED`), accounts, and loans. |
| `src/Loan.java` | Enforces loan state transitions, calculates flat interest, and prevents overpayment. |
| `src/Transaction.java` | Immutable record (`final` class, no setters) of every financial transaction. |
| `src/Sacco.java` | Manages the member and loan registers, enforces the 3× savings borrowing limit, and runs month-end interest calculation. |
| `src/Main.java` | Interactive console menu (`Scanner`) for running and manually testing the system. |
| `SaveNest_UML.mmd` | Mermaid source code for the UML class diagram. |

## OOP Principles Demonstrated
- **Encapsulation & Abstraction:** All fields are private with validated access. There is no `setBalance()` method; balances only change through validated methods on `Account`.
- **Inheritance & Safe Reuse:** `SavingsAccount` and `FixedDepositAccount` extend `Account`, reusing shared deposit, withdrawal, and history logic. Because `deposit()`, `withdraw()`, and `applyMonthlyInterest()` are `final`, subclasses cannot break core balance rules.
- **Polymorphism:** `Sacco.runMonthEnd()` loops over every `Account` uniformly and calls `applyMonthlyInterest()`, letting each subclass supply its own interest rate and month-end behavior.
- **Data Integrity:** Blocks negative or decimal amounts, duplicate National IDs/phone numbers, withdrawals below minimum balance, early Fixed Deposit withdrawals, illegal loan state transitions, and loan overpayments.

## How to Run

### Using the Terminal
```bash
cd src
javac *.java
java Main
```

### Using VS Code / IntelliJ
Open `src/Main.java` and click **Run** on the `main` method.

When the program starts, you can type `y` to load sample members and accounts for quick testing, or `n` to start with an empty SACCO.
