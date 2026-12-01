/**
 * SaveNest Frontend Controller (Vanilla ES6, zero external libraries).
 * Sends application/x-www-form-urlencoded POST requests and renders polymorphic JSON.
 */
(function () {
  "use strict";

  let dashboardState = {
    branchName: "",
    branchCode: "",
    kpis: {},
    officers: [],
    borrowers: [],
    loans: []
  };

  const fmtUgx = (val) => "UGX " + Math.round(Number(val || 0)).toLocaleString("en-US");

  const escHtml = (str) =>
    String(str == null ? "" : str)
      .replace(/&/g, "&amp;")
      .replace(/</g, "&lt;")
      .replace(/>/g, "&gt;")
      .replace(/"/g, "&quot;");

  function showAlert(isSuccess, title, message) {
    const banner = document.getElementById("alertBanner");
    const typeEl = document.getElementById("alertType");
    const msgEl = document.getElementById("alertMessage");
    banner.className = "alert-banner " + (isSuccess ? "success" : "error");
    typeEl.textContent = "[" + title + "]";
    msgEl.textContent = message;
    banner.classList.remove("hidden");
  }

  async function postForm(url, paramsObj) {
    const body = new URLSearchParams();
    Object.entries(paramsObj || {}).forEach(([k, v]) => {
      if (v !== undefined && v !== null) {
        body.append(k, String(v));
      }
    });
    const res = await fetch(url, {
      method: "POST",
      headers: { "Content-Type": "application/x-www-form-urlencoded; charset=UTF-8" },
      body: body.toString()
    });
    const json = await res.json();
    return { status: res.status, json };
  }

  async function refreshDashboard() {
    const res = await fetch("/api/dashboard");
    const envelope = await res.json();
    if (!envelope.ok) {
      showAlert(false, envelope.errorType || "Error", envelope.message);
      return;
    }
    dashboardState = envelope.data;
    renderHeaderAndKpis();
    renderLoansAndOfficers();
    renderBorrowersVault();
    populateSelectors();
    updatePolymorphicPreview();
  }

  function renderHeaderAndKpis() {
    const k = dashboardState.kpis || {};
    document.getElementById("branchSubtitle").textContent =
      `${dashboardState.branchName} (${dashboardState.branchCode}) • Ugandan Shillings (UGX)`;

    document.getElementById("kpiSavingsPool").textContent = fmtUgx(k.totalSavingsPool);
    document.getElementById("kpiMembersMeta").textContent =
      `${k.memberCount || 0} registered SACCO members`;

    document.getElementById("kpiActivePortfolio").textContent = fmtUgx(k.activeLoanPortfolio);
    document.getElementById("kpiLoansMeta").textContent =
      `${k.activeLoansCount || 0} active • ${k.pendingLoansCount || 0} pending review`;

    document.getElementById("kpiExpectedInterest").textContent = fmtUgx(k.totalExpectedInterest);
    document.getElementById("kpiCollected").textContent = fmtUgx(k.totalRepaymentsCollected);
    document.getElementById("kpiCompletedMeta").textContent =
      `${k.completedLoansCount || 0} loans settled in full`;
  }

  function renderLoansAndOfficers() {
    const tbody = document.getElementById("loansTableBody");
    tbody.innerHTML = dashboardState.loans
      .map((ln) => {
        const pct =
          ln.totalPayable > 0
            ? Math.min(100, Math.round((ln.amountPaid / ln.totalPayable) * 100))
            : 0;
        const colHtml = ln.collateral
          ? `<div><strong>${escHtml(ln.collateral.assetType)}</strong></div>
             <small class="muted">${fmtUgx(ln.collateral.estimatedValueUgx)} (LTV ${escHtml(ln.ltvPercent)}%)</small>`
          : `<span class="muted">${ln.requiresCollateral ? "Missing (>3M!)" : "Unsecured"}</span>`;

        const actions = [];
        if (ln.status === "PENDING") {
          actions.push(
            `<button type="button" class="btn btn-sm btn-gold" data-action="approve" data-id="${escHtml(ln.loanId)}">Approve</button>`,
            `<button type="button" class="btn btn-sm btn-danger" data-action="reject" data-id="${escHtml(ln.loanId)}">Reject</button>`
          );
          if (!ln.collateral) {
            actions.push(
              `<button type="button" class="btn btn-sm btn-outline" data-action="collateral" data-id="${escHtml(ln.loanId)}">+Collateral</button>`
            );
          }
        } else if (ln.status === "ACTIVE") {
          actions.push(
            `<button type="button" class="btn btn-sm btn-primary" data-action="repay" data-id="${escHtml(ln.loanId)}">Repay</button>`
          );
        }
        actions.push(
          `<button type="button" class="btn btn-sm btn-outline" data-action="statement" data-id="${escHtml(ln.loanId)}">Statement</button>`
        );

        return `<tr>
          <td class="mono"><strong>${escHtml(ln.loanId)}</strong></td>
          <td>
            <strong>${escHtml(ln.borrowerName)}</strong>
            <div class="muted">${escHtml(ln.borrowerId)}</div>
          </td>
          <td>
            <span class="type-badge">${escHtml(ln.loanTypeLabel)}</span>
            <div class="muted">${ln.annualInterestRate}% p.a. &bull; ${ln.termMonths}m</div>
          </td>
          <td class="num">${fmtUgx(ln.principal)}</td>
          <td class="num">
            ${fmtUgx(ln.totalPayable)}
            <div class="muted">Int: ${fmtUgx(ln.totalInterest)}</div>
          </td>
          <td class="num">
            <div>Paid: ${fmtUgx(ln.amountPaid)}</div>
            <div><strong>Rem: ${fmtUgx(ln.remainingBalance)}</strong></div>
            <div class="progress-track"><div class="progress-fill" style="width:${pct}%"></div></div>
          </td>
          <td>${colHtml}</td>
          <td>
            <span class="status-pill status-${escHtml(ln.status)}">${escHtml(ln.status)}</span>
            ${ln.rejectionReason ? `<div class="muted" title="${escHtml(ln.rejectionReason)}">Declined</div>` : ""}
          </td>
          <td><div class="action-btn-group">${actions.join("")}</div></td>
        </tr>`;
      })
      .join("");

    const offBody = document.getElementById("officersTableBody");
    offBody.innerHTML = dashboardState.officers
      .map(
        (o) => `<tr>
          <td class="mono">${escHtml(o.id)}</td>
          <td><strong>${escHtml(o.fullName)}</strong></td>
          <td>${escHtml(o.roleDescription)}</td>
          <td class="mono">${escHtml(o.phoneNumber)}</td>
          <td class="num">${o.loansReviewedCount}</td>
        </tr>`
      )
      .join("");
  }

  function renderBorrowersVault() {
    const tbody = document.getElementById("borrowersTableBody");
    tbody.innerHTML = dashboardState.borrowers
      .map((b) => {
        const sa = b.savingsAccount;
        return `<tr>
          <td class="mono"><strong>${escHtml(b.id)}</strong></td>
          <td><strong>${escHtml(b.fullName)}</strong></td>
          <td>
            <div class="mono">${escHtml(b.nationalId)}</div>
            <div class="muted mono">${escHtml(b.phoneNumber)}</div>
          </td>
          <td>${escHtml(b.occupation)}</td>
          <td class="mono"><strong>${escHtml(sa.accountNumber)}</strong></td>
          <td class="num"><strong>${fmtUgx(sa.balance)}</strong></td>
          <td class="num">${fmtUgx(sa.availableBalance)}</td>
          <td>
            <button type="button" class="btn btn-sm btn-outline" data-action="statement" data-id="${escHtml(sa.accountNumber)}">
              View Statement
            </button>
          </td>
        </tr>`;
      })
      .join("");
  }

  function populateSelectors() {
    const officerSel = document.getElementById("actingOfficerSelect");
    const prevOff = officerSel.value;
    officerSel.innerHTML = dashboardState.officers
      .map((o) => `<option value="${escHtml(o.id)}">${escHtml(o.fullName)} (${escHtml(o.id)})</option>`)
      .join("");
    if (prevOff && dashboardState.officers.some((o) => o.id === prevOff)) {
      officerSel.value = prevOff;
    }

    const borrowerOptions = dashboardState.borrowers
      .map(
        (b) =>
          `<option value="${escHtml(b.id)}">${escHtml(b.fullName)} [${escHtml(b.savingsAccount.accountNumber)} — Avail: ${fmtUgx(b.savingsAccount.availableBalance)}]</option>`
      )
      .join("");

    document.getElementById("savingsBorrowerSelect").innerHTML = borrowerOptions;
    document.getElementById("applyBorrowerSelect").innerHTML = borrowerOptions;

    const stmtSel = document.getElementById("statementRefSelect");
    const prevStmt = stmtSel.value;
    const stmtItems = [];
    dashboardState.borrowers.forEach((b) => {
      stmtItems.push(
        `<option value="${escHtml(b.savingsAccount.accountNumber)}">SavingsAccount: ${escHtml(b.savingsAccount.accountNumber)} (${escHtml(b.fullName)})</option>`
      );
    });
    dashboardState.loans.forEach((ln) => {
      stmtItems.push(
        `<option value="${escHtml(ln.loanId)}">Loan: ${escHtml(ln.loanId)} — ${escHtml(ln.loanTypeLabel)} (${escHtml(ln.borrowerName)})</option>`
      );
    });
    stmtSel.innerHTML = stmtItems.join("");
    if (prevStmt) {
      stmtSel.value = prevStmt;
    }
  }

  function switchTab(tabId) {
    document.querySelectorAll(".tab-btn").forEach((btn) => {
      btn.classList.toggle("active", btn.dataset.tab === tabId);
    });
    document.querySelectorAll(".tab-panel").forEach((panel) => {
      panel.classList.toggle("active", panel.id === "tab-" + tabId);
    });
  }

  async function openStatement(refId) {
    switchTab("statements");
    document.getElementById("statementRefSelect").value = refId;
    const res = await fetch("/api/statements?refId=" + encodeURIComponent(refId));
    const env = await res.json();
    if (!env.ok) {
      showAlert(false, env.errorType || "Error", env.message);
      return;
    }
    document.getElementById("statementOutput").textContent = env.data.statementText;
    document.getElementById("statementJsonOutput").textContent = JSON.stringify(env.data.entity, null, 2);
  }

  function openLoanDrawer(mode, loanId) {
    const loan = dashboardState.loans.find((l) => l.loanId === loanId);
    if (!loan) return;

    const drawer = document.getElementById("loanActionDrawer");
    const title = document.getElementById("drawerTitle");
    const body = document.getElementById("drawerBody");
    drawer.classList.remove("hidden");

    if (mode === "repay") {
      title.textContent = `Record Repayment — ${loan.loanId} (${loan.borrowerName})`;
      body.innerHTML = `
        <form id="drawerRepayForm" class="stack-form">
          <div class="form-row-three">
            <label>Amount to Pay (UGX)
              <input type="number" id="drawerRepayAmount" min="1" max="${Math.round(loan.remainingBalance)}" value="${Math.min(Math.round(loan.monthlyInstallment), Math.round(loan.remainingBalance))}" required />
            </label>
            <label>Payment Channel
              <select id="drawerRepayChannel">
                <option value="MOBILE_MONEY">MOBILE_MONEY (MTN / Airtel)</option>
                <option value="CASH">CASH (Branch Counter)</option>
                <option value="SAVINGS_DEDUCTION">SAVINGS_DEDUCTION (Atomic Vault Debit)</option>
              </select>
            </label>
            <label>Quick Amount Presets
              <div class="action-btn-group">
                <button type="button" class="btn btn-sm btn-outline" id="presetInstallment">1 Installment (${fmtUgx(loan.monthlyInstallment)})</button>
                <button type="button" class="btn btn-sm btn-outline" id="presetFull">Full Remaining (${fmtUgx(loan.remainingBalance)})</button>
              </div>
            </label>
          </div>
          <button type="submit" class="btn btn-gold">Confirm Repayment</button>
        </form>`;

      document.getElementById("presetInstallment").onclick = () => {
        document.getElementById("drawerRepayAmount").value = Math.min(
          Math.round(loan.monthlyInstallment),
          Math.round(loan.remainingBalance)
        );
      };
      document.getElementById("presetFull").onclick = () => {
        document.getElementById("drawerRepayAmount").value = Math.round(loan.remainingBalance);
      };
      document.getElementById("drawerRepayForm").onsubmit = async (e) => {
        e.preventDefault();
        const { json } = await postForm("/api/loans/repay", {
          loanId: loan.loanId,
          amount: document.getElementById("drawerRepayAmount").value,
          channel: document.getElementById("drawerRepayChannel").value
        });
        if (json.ok) {
          drawer.classList.add("hidden");
          showAlert(true, "Repayment Recorded", json.message);
          await refreshDashboard();
        } else {
          showAlert(false, json.errorType, json.message);
        }
      };
    } else if (mode === "reject") {
      title.textContent = `Reject Pending Loan — ${loan.loanId} (${loan.borrowerName})`;
      body.innerHTML = `
        <form id="drawerRejectForm" class="stack-form">
          <label>Credit Rejection Reason
            <input type="text" id="drawerRejectReason" placeholder="e.g., Insufficient monthly cashflow coverage" required />
          </label>
          <button type="submit" class="btn btn-danger">Confirm Rejection</button>
        </form>`;
      document.getElementById("drawerRejectForm").onsubmit = async (e) => {
        e.preventDefault();
        const officerId = document.getElementById("actingOfficerSelect").value;
        const { json } = await postForm("/api/loans/reject", {
          loanId: loan.loanId,
          officerId,
          reason: document.getElementById("drawerRejectReason").value
        });
        if (json.ok) {
          drawer.classList.add("hidden");
          showAlert(true, "Loan Rejected", json.message);
          await refreshDashboard();
        } else {
          showAlert(false, json.errorType, json.message);
        }
      };
    } else if (mode === "collateral") {
      title.textContent = `Attach Composed Collateral — ${loan.loanId} (Principal: ${fmtUgx(loan.principal)})`;
      const minRequired = Math.ceil(loan.principal / 0.8);
      body.innerHTML = `
        <form id="drawerColForm" class="stack-form">
          <div class="form-row-two">
            <label>Asset Type
              <input type="text" id="drawerColType" value="Land Title" required />
            </label>
            <label>Estimated Value (UGX &ge; ${fmtUgx(minRequired)} for 80% LTV)
              <input type="number" id="drawerColValue" value="${minRequired}" required />
            </label>
          </div>
          <label>Asset Description
            <input type="text" id="drawerColDesc" placeholder="e.g., Registered Kibuga Land Plot Agreement" required />
          </label>
          <button type="submit" class="btn btn-gold">Attach Collateral (Verify &le; 80% LTV)</button>
        </form>`;
      document.getElementById("drawerColForm").onsubmit = async (e) => {
        e.preventDefault();
        const { json } = await postForm("/api/loans/collateral", {
          loanId: loan.loanId,
          collateralType: document.getElementById("drawerColType").value,
          collateralDescription: document.getElementById("drawerColDesc").value,
          collateralValue: document.getElementById("drawerColValue").value
        });
        if (json.ok) {
          drawer.classList.add("hidden");
          showAlert(true, "Collateral Attached", json.message);
          await refreshDashboard();
        } else {
          showAlert(false, json.errorType, json.message);
        }
      };
    }
  }

  function updatePolymorphicPreview() {
    const P = Math.max(0, Math.round(Number(document.getElementById("applyPrincipal").value || 0)));
    const r = Math.max(0, Number(document.getElementById("applyRate").value || 0));
    const n = Math.max(1, Math.round(Number(document.getElementById("applyTerm").value || 1)));
    const selectedType = document.getElementById("applyLoanType").value;

    // 1. FlatRateLoan math
    const flatInterest = Math.round(P * (r / 100) * (n / 12));
    const flatTotal = P + flatInterest;
    const flatMonthly = Math.round(flatTotal / n);

    // 2. ReducingBalanceLoan math (whole-UGX consistent)
    let redInterest = 0;
    if (r > 0) {
      const i = r / 100 / 12;
      const factor = Math.pow(1 + i, n);
      const rawEmi = (P * (i * factor)) / (factor - 1);
      const redScheduledTotal = Math.round(rawEmi * n);
      redInterest = Math.max(0, redScheduledTotal - P);
    }
    const redTotal = P + redInterest;
    const redMonthly = Math.round(redTotal / n);

    // 3. EmergencyMicroLoan math
    const emInterest = Math.round(P * 0.02 + P * (r / 100) * (n / 12));
    const emTotal = P + emInterest;
    const emMonthly = Math.round(emTotal / n);
    const emCapWarning =
      P > 1500000 || n > 6 || r > 12
        ? "Exceeds SDG-1 Emergency Cap (<= 1.5M UGX, <= 6m, <= 12%)"
        : "Eligible for collateral-free rapid relief";

    const items = [
      {
        code: "FLAT_RATE",
        title: "FlatRateLoan",
        note: P > 3000000 ? "Requires Collateral (> UGX 3M)" : "Optional Collateral",
        interest: flatInterest,
        total: flatTotal,
        monthly: flatMonthly
      },
      {
        code: "REDUCING_BALANCE",
        title: "ReducingBalanceLoan",
        note: "Declining balance amortization (exact whole-UGX parity)",
        interest: redInterest,
        total: redTotal,
        monthly: redMonthly
      },
      {
        code: "EMERGENCY_MICRO",
        title: "EmergencyMicroLoan",
        note: emCapWarning,
        interest: emInterest,
        total: emTotal,
        monthly: emMonthly
      }
    ];

    document.getElementById("polymorphicPreviewCards").innerHTML = items
      .map(
        (it) => `<div class="preview-item ${it.code === selectedType ? "selected" : ""}">
          <div class="preview-head">
            <span>${escHtml(it.title)}</span>
            <span>${it.code === selectedType ? "Selected" : ""}</span>
          </div>
          <div class="preview-metrics mono">
            <div><small class="muted">Interest/Fee</small><br/><strong>${fmtUgx(it.interest)}</strong></div>
            <div><small class="muted">Total Payable</small><br/><strong>${fmtUgx(it.total)}</strong></div>
            <div><small class="muted">Monthly</small><br/><strong>${fmtUgx(it.monthly)}</strong></div>
          </div>
          <div class="muted" style="margin-top:0.35rem;font-size:0.78rem;">${escHtml(it.note)}</div>
        </div>`
      )
      .join("");

    // Live Collateral LTV Hint
    const colVal = Number(document.getElementById("applyColValue").value || 0);
    const hint = document.getElementById("ltvLiveHint");
    if (colVal > 0 && P > 0) {
      const ltv = (P / colVal) * 100;
      if (ltv <= 80.0001) {
        hint.className = "ltv-hint good";
        hint.textContent = `Valid LTV: ${ltv.toFixed(1)}% (<= 80.0% maximum LTV rule satisfied).`;
      } else {
        hint.className = "ltv-hint warn";
        hint.textContent = `LTV Violation: ${ltv.toFixed(1)}% exceeds 80.0% max LTV! Minimum collateral for ${fmtUgx(P)} is ${fmtUgx(Math.ceil(P / 0.8))}.`;
      }
    } else if (P > 3000000 && selectedType !== "EMERGENCY_MICRO") {
      hint.className = "ltv-hint warn";
      hint.textContent = `Notice: Principal exceeds UGX 3,000,000 — Collateral (>= ${fmtUgx(Math.ceil(P / 0.8))}) will be required before Officer approval.`;
    } else {
      hint.className = "ltv-hint";
      hint.textContent = "No collateral entered (Unsecured).";
    }
  }

  async function runAutomatedTests() {
    const { json } = await postForm("/api/tests/run", {});
    if (!json.ok) {
      showAlert(false, json.errorType || "TestError", json.message);
      return;
    }
    const suite = json.data;
    const banner = document.getElementById("testSummaryBanner");
    banner.classList.remove("hidden");
    banner.textContent = `SUITE RESULT: ${suite.passed} / ${suite.total} Integrity Scenarios PASSED (${suite.failed} failed) — Live Branch State Untouched.`;

    document.getElementById("testResultsBody").innerHTML = suite.results
      .map(
        (r) => `<tr>
          <td class="mono"><strong>${escHtml(r.id)}</strong></td>
          <td><span class="status-pill ${r.passed ? "status-ACTIVE" : "status-REJECTED"}">${r.passed ? "PASS" : "FAIL"}</span></td>
          <td><strong>${escHtml(r.pillar)}</strong></td>
          <td>${escHtml(r.name)}</td>
          <td class="mono">${escHtml(r.detail)}</td>
        </tr>`
      )
      .join("");
  }

  async function runGuardrailProbe(probeKey) {
    const out = document.getElementById("probeConsole");
    out.textContent = "Executing live HTTP guardrail probe...";

    let result;
    const firstBorrower = dashboardState.borrowers[0];
    const firstOfficer = dashboardState.officers[0];

    if (probeKey === "reserve") {
      const target = dashboardState.borrowers[2] || firstBorrower;
      const fullBal = Math.round(target.savingsAccount.balance);
      result = await postForm("/api/savings/withdraw", {
        borrowerId: target.id,
        amount: fullBal,
        narrative: "Probe: attempt full balance withdrawal breaching UGX 10k reserve"
      });
    } else if (probeKey === "overpay") {
      const activeLoan = dashboardState.loans.find((l) => l.status === "ACTIVE");
      if (!activeLoan) {
        out.textContent = "No ACTIVE loan currently available; click 'Reset Seed Portfolio' to restore LN-2001.";
        return;
      }
      result = await postForm("/api/loans/repay", {
        loanId: activeLoan.loanId,
        amount: Math.round(activeLoan.remainingBalance + 500000),
        channel: "CASH"
      });
    } else if (probeKey === "pendingRepay") {
      const nonActive = dashboardState.loans.find((l) => l.status !== "ACTIVE");
      result = await postForm("/api/loans/repay", {
        loanId: nonActive ? nonActive.loanId : "LN-2002",
        amount: 50000,
        channel: "MOBILE_MONEY"
      });
    } else if (probeKey === "emergencyCap") {
      result = await postForm("/api/loans/apply", {
        borrowerId: firstBorrower.id,
        loanType: "EMERGENCY_MICRO",
        principal: 2000000,
        annualInterestRate: 8,
        termMonths: 4
      });
    } else if (probeKey === "ltvBreach") {
      result = await postForm("/api/loans/apply", {
        borrowerId: firstBorrower.id,
        loanType: "FLAT_RATE",
        principal: 2000000,
        annualInterestRate: 15,
        termMonths: 12,
        collateralType: "Equipment",
        collateralDescription: "Undervalued Sewing Machine (90.9% LTV > 80%)",
        collateralValue: 2200000
      });
    } else if (probeKey === "missingCollateral") {
      // Step 1: Create >3M unsecured PENDING loan; Step 2: Attempt approval without collateral
      const created = await postForm("/api/loans/apply", {
        borrowerId: firstBorrower.id,
        loanType: "FLAT_RATE",
        principal: 3500000,
        annualInterestRate: 15,
        termMonths: 12
      });
      if (created.json.ok) {
        const newLoanId = created.json.data.loan.loanId;
        result = await postForm("/api/loans/approve", {
          loanId: newLoanId,
          officerId: firstOfficer.id
        });
        await refreshDashboard();
      } else {
        result = created;
      }
    }

    if (result) {
      showAlert(result.json.ok, result.json.errorType || "Result", result.json.message);
      out.textContent =
        `HTTP Status : ${result.status}\n` +
        `Guardrail   : ${result.json.errorType || "OK"}\n` +
        `Response    :\n` +
        JSON.stringify(result.json, null, 2);
    }
  }

  function wireEvents() {
    document.getElementById("alertClose").onclick = () => {
      document.getElementById("alertBanner").classList.add("hidden");
    };

    document.getElementById("drawerCloseBtn").onclick = () => {
      document.getElementById("loanActionDrawer").classList.add("hidden");
    };

    document.querySelectorAll(".tab-btn").forEach((btn) => {
      btn.addEventListener("click", () => switchTab(btn.dataset.tab));
    });

    document.getElementById("btnResetDemo").onclick = async () => {
      const { json } = await postForm("/api/reset", {});
      if (json.ok) {
        document.getElementById("loanActionDrawer").classList.add("hidden");
        showAlert(true, "Portfolio Reset", json.message);
        await refreshDashboard();
      }
    };

    // Delegated clicks on Loans & Borrowers tables
    document.addEventListener("click", async (e) => {
      const btn = e.target.closest("button[data-action]");
      if (!btn) return;
      const action = btn.dataset.action;
      const id = btn.dataset.id;

      if (action === "statement") {
        await openStatement(id);
      } else if (action === "approve") {
        const officerId = document.getElementById("actingOfficerSelect").value;
        const { json } = await postForm("/api/loans/approve", { loanId: id, officerId });
        if (json.ok) {
          showAlert(true, "Loan Approved & Disbursed", json.message);
          await refreshDashboard();
        } else {
          showAlert(false, json.errorType, json.message);
        }
      } else if (action === "reject" || action === "repay" || action === "collateral") {
        openLoanDrawer(action, id);
      }
    });

    // Register Borrower Form
    document.getElementById("formRegisterBorrower").onsubmit = async (e) => {
      e.preventDefault();
      const fd = new FormData(e.target);
      const { json } = await postForm("/api/borrowers", Object.fromEntries(fd.entries()));
      if (json.ok) {
        e.target.reset();
        showAlert(true, "Member Registered", json.message);
        await refreshDashboard();
      } else {
        showAlert(false, json.errorType, json.message);
      }
    };

    // Savings Deposit / Withdraw Form
    document.getElementById("formSavingsTx").onsubmit = async (e) => {
      e.preventDefault();
      const fd = new FormData(e.target);
      const txType = fd.get("txType");
      const endpoint = txType === "withdraw" ? "/api/savings/withdraw" : "/api/savings/deposit";
      const { json } = await postForm(endpoint, {
        borrowerId: fd.get("borrowerId"),
        amount: fd.get("amount"),
        narrative: fd.get("narrative")
      });
      if (json.ok) {
        showAlert(true, "Savings Updated", json.message);
        await refreshDashboard();
      } else {
        showAlert(false, json.errorType, json.message);
      }
    };

    // Apply Loan Form & Live Polymorphic Calculator
    ["applyLoanType", "applyPrincipal", "applyRate", "applyTerm", "applyColValue"].forEach((id) => {
      document.getElementById(id).addEventListener("input", updatePolymorphicPreview);
      document.getElementById(id).addEventListener("change", updatePolymorphicPreview);
    });

    document.getElementById("formApplyLoan").onsubmit = async (e) => {
      e.preventDefault();
      const fd = new FormData(e.target);
      const { json } = await postForm("/api/loans/apply", Object.fromEntries(fd.entries()));
      if (json.ok) {
        showAlert(true, "Loan Application Submitted", json.message);
        await refreshDashboard();
        switchTab("overview");
      } else {
        showAlert(false, json.errorType, json.message);
      }
    };

    // Statement viewer button
    document.getElementById("btnLoadStatement").onclick = () => {
      const refId = document.getElementById("statementRefSelect").value;
      if (refId) openStatement(refId);
    };

    // Test Lab Runner & Guardrail Probes
    document.getElementById("btnRunTests").onclick = runAutomatedTests;
    document.querySelectorAll(".probe-card").forEach((card) => {
      card.addEventListener("click", () => runGuardrailProbe(card.dataset.probe));
    });
  }

  document.addEventListener("DOMContentLoaded", async () => {
    wireEvents();
    await refreshDashboard();
  });
})();
