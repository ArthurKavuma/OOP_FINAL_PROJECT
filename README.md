# SaveNest — Microfinance & Community Savings System

**SaveNest** is a simple Microfinance and Community Savings System built in pure Java (JDK 17+) for **CSC2105 (Object-Oriented Programming)**, aligned with **UN Sustainable Development Goal 1 (No Poverty)**.

It models how a Ugandan community SACCO helps members save money safely in **UGX** and access fair, transparent loans without relying on predatory lenders.

---

## Features

- **Member Savings Vault:** Every registered borrower gets a mandatory savings account with a protected **UGX 10,000** minimum reserve.
- **Three Loan Products:**
  - `FlatRateLoan` — standard linear interest for group and trade credit.
  - `ReducingBalanceLoan` — declining-balance amortization for enterprise and farming loans.
  - `EmergencyMicroLoan` — rapid, collateral-free relief capped at **UGX 1,500,000** and **6 months**.
- **Collateral & LTV Rules:** Loans above **UGX 3,000,000** require collateral, and any pledged collateral enforces an **80% maximum Loan-to-Value (LTV)** ratio.
- **Loan Lifecycle & Repayments:** Supports Loan Officer approval/rejection, Cash, Mobile Money, and direct Savings Deduction repayments, while blocking overpayments and invalid state changes.
- **Web Dashboard & Test Lab:** Built-in Java HTTP server (`localhost:8080`) with preloaded Ugandan sample data, printable statements, and 14 automated integrity tests.

---

## OOP Principles Demonstrated

1. **Encapsulation:** Private fields, strict input validation, custom checked exceptions, and no raw financial/status setters.
2. **Inheritance & Abstraction:** Shallow 2-level hierarchies (`Person -> Borrower, LoanOfficer` and `Loan -> FlatRateLoan, ReducingBalanceLoan, EmergencyMicroLoan`).
3. **Composition over Inheritance:** `Borrower` composes `SavingsAccount`; `Loan` composes optional `Collateral` and `RepaymentRecord` receipts to avoid class explosion.
4. **Polymorphism & Realization:** `SavingsAccount` and `Loan` both implement `Statementable`, and `SaccoBranch` calculates totals with zero `instanceof` checks.
5. **Data Integrity & Testing:** 14 automated test cases in `SaveNestIntegrityTest`.

---

## Project Structure

```text
SaveNest/
├── src/
│   ├── exception/   # Checked domain exceptions
│   ├── model/       # Core OOP classes, enums, and interfaces
│   ├── service/     # SaccoBranch aggregate and Ugandan seed data
│   ├── util/        # JSON formatting helper
│   ├── web/         # Built-in Java HttpServer routes
│   └── test/        # Automated integrity test runner
├── frontend/        # HTML, CSS, and Vanilla JS interface
└── Main.java        # Server entry point (http://localhost:8080)
```

---

## How to Run

Open a terminal in the project folder and run:

### 1. Compile
```powershell
javac -encoding UTF-8 -d out -sourcepath src Main.java src\test\SaveNestIntegrityTest.java
```

### 2. Run Automated Tests
```powershell
java -cp out test.SaveNestIntegrityTest
```

### 3. Start the Web App
```powershell
java -cp out Main
```

Then open **http://localhost:8080** in your browser.
