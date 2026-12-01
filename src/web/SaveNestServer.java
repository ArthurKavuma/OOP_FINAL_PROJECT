package web;

import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import exception.InsufficientBalanceException;
import exception.InvalidInputException;
import exception.InvalidLoanOperationException;
import model.Borrower;
import model.Collateral;
import model.Loan;
import model.RepaymentRecord;
import model.Statementable;
import service.SaccoBranch;
import test.SaveNestIntegrityTest;
import util.JsonUtil;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashMap;
import java.util.Map;

/**
 * Lightweight built-in JDK {@link HttpServer} adapter exposing the SaveNest OOP
 * domain model over HTTP on {@code localhost:8080} and serving static frontend assets.
 *
 * <p><b>Separation of Concerns:</b> All HTTP parsing, status-code translation, and
 * static file delivery live exclusively in {@code web.SaveNestServer}, keeping
 * {@code model}, {@code service}, and {@code exception} 100% HTTP-free.</p>
 */
public class SaveNestServer {

    private final SaccoBranch branch;
    private final int port;
    private final Path frontendRoot;
    private HttpServer httpServer;

    /**
     * Constructs a {@code SaveNestServer} bound to a {@link SaccoBranch} instance.
     *
     * @param branch initialized SACCO branch aggregate
     * @param port   TCP port (e.g., {@code 8080})
     */
    public SaveNestServer(SaccoBranch branch, int port) {
        this.branch = branch;
        this.port = port;
        this.frontendRoot = Paths.get("frontend").toAbsolutePath().normalize();
    }

    /**
     * Starts the HTTP server and registers static and JSON API routes.
     *
     * @throws IOException if the port cannot be bound
     */
    public void start() throws IOException {
        httpServer = HttpServer.create(new InetSocketAddress(port), 0);

        httpServer.createContext("/api/dashboard", this::handleDashboard);
        httpServer.createContext("/api/borrowers", this::handleRegisterBorrower);
        httpServer.createContext("/api/savings/deposit", this::handleDeposit);
        httpServer.createContext("/api/savings/withdraw", this::handleWithdraw);
        httpServer.createContext("/api/loans/apply", this::handleApplyLoan);
        httpServer.createContext("/api/loans/collateral", this::handleAttachCollateral);
        httpServer.createContext("/api/loans/approve", this::handleApproveLoan);
        httpServer.createContext("/api/loans/reject", this::handleRejectLoan);
        httpServer.createContext("/api/loans/repay", this::handleRepayLoan);
        httpServer.createContext("/api/statements", this::handleStatement);
        httpServer.createContext("/api/tests/run", this::handleRunTests);
        httpServer.createContext("/api/reset", this::handleReset);
        httpServer.createContext("/", this::handleStaticAsset);

        httpServer.setExecutor(null);
        httpServer.start();
    }

    /**
     * Stops the HTTP server cleanly.
     */
    public void stop() {
        if (httpServer != null) {
            httpServer.stop(0);
        }
    }

    private void handleDashboard(HttpExchange ex) throws IOException {
        if (!requireMethod(ex, "GET")) {
            return;
        }
        sendJson(ex, 200, JsonUtil.successEnvelope("Dashboard loaded.", branch.toDashboardJson()));
    }

    private void handleRegisterBorrower(HttpExchange ex) throws IOException {
        if (!requireMethod(ex, "POST")) {
            return;
        }
        try {
            Map<String, String> form = parseFormBody(ex);
            double initialDeposit = parseDoubleField(form.get("initialDeposit"), "Initial deposit");
            Borrower created = branch.registerBorrower(
                    form.get("fullName"),
                    form.get("phoneNumber"),
                    form.get("nationalId"),
                    form.get("occupation"),
                    initialDeposit);
            String payload = "{\"borrower\":" + created.toJson() + ",\"kpis\":" + branch.toKpisJson() + "}";
            sendJson(ex, 201, JsonUtil.successEnvelope(
                    "Registered member " + created.getFullName() + " with account "
                            + created.getSavingsAccount().getAccountNumber() + ".",
                    payload));
        } catch (Exception err) {
            handleDomainError(ex, err);
        }
    }

    private void handleDeposit(HttpExchange ex) throws IOException {
        if (!requireMethod(ex, "POST")) {
            return;
        }
        try {
            Map<String, String> form = parseFormBody(ex);
            double amount = parseDoubleField(form.get("amount"), "Deposit amount");
            Borrower updated = branch.depositToSavings(
                    form.get("borrowerId"),
                    amount,
                    form.get("narrative"));
            String payload = "{\"borrower\":" + updated.toJson() + ",\"kpis\":" + branch.toKpisJson() + "}";
            sendJson(ex, 200, JsonUtil.successEnvelope(
                    "Deposited " + JsonUtil.formatUgx(amount) + " into "
                            + updated.getSavingsAccount().getAccountNumber() + ".",
                    payload));
        } catch (Exception err) {
            handleDomainError(ex, err);
        }
    }

    private void handleWithdraw(HttpExchange ex) throws IOException {
        if (!requireMethod(ex, "POST")) {
            return;
        }
        try {
            Map<String, String> form = parseFormBody(ex);
            double amount = parseDoubleField(form.get("amount"), "Withdrawal amount");
            Borrower updated = branch.withdrawFromSavings(
                    form.get("borrowerId"),
                    amount,
                    form.get("narrative"));
            String payload = "{\"borrower\":" + updated.toJson() + ",\"kpis\":" + branch.toKpisJson() + "}";
            sendJson(ex, 200, JsonUtil.successEnvelope(
                    "Withdrew " + JsonUtil.formatUgx(amount) + " from "
                            + updated.getSavingsAccount().getAccountNumber() + ".",
                    payload));
        } catch (Exception err) {
            handleDomainError(ex, err);
        }
    }

    private void handleApplyLoan(HttpExchange ex) throws IOException {
        if (!requireMethod(ex, "POST")) {
            return;
        }
        try {
            Map<String, String> form = parseFormBody(ex);
            double principal = parseDoubleField(form.get("principal"), "Loan principal");
            double annualRate = parseDoubleField(form.get("annualInterestRate"), "Annual interest rate");
            int termMonths = parseIntField(form.get("termMonths"), "Term in months");

            String colType = form.get("collateralType");
            String colDesc = form.get("collateralDescription");
            String colValRaw = form.get("collateralValue");
            double colValue = 0.0;
            if (colValRaw != null && !colValRaw.trim().isEmpty()) {
                colValue = parseDoubleField(colValRaw, "Collateral estimated value");
            }

            Loan created = branch.applyForLoan(
                    form.get("borrowerId"),
                    form.get("loanType"),
                    principal,
                    annualRate,
                    termMonths,
                    colType,
                    colDesc,
                    colValue);
            String payload = "{\"loan\":" + created.toJson() + ",\"kpis\":" + branch.toKpisJson() + "}";
            sendJson(ex, 201, JsonUtil.successEnvelope(
                    "Submitted " + created.getLoanTypeLabel() + " application " + created.getLoanId()
                            + " (" + JsonUtil.formatUgx(created.getPrincipal()) + ").",
                    payload));
        } catch (Exception err) {
            handleDomainError(ex, err);
        }
    }

    private void handleAttachCollateral(HttpExchange ex) throws IOException {
        if (!requireMethod(ex, "POST")) {
            return;
        }
        try {
            Map<String, String> form = parseFormBody(ex);
            double colValue = parseDoubleField(form.get("collateralValue"), "Collateral estimated value");
            Collateral col = branch.attachCollateralToLoan(
                    form.get("loanId"),
                    form.get("collateralType"),
                    form.get("collateralDescription"),
                    colValue);
            Loan updatedLoan = branch.findLoanById(form.get("loanId"));
            String payload = "{\"loan\":" + updatedLoan.toJson() + ",\"collateral\":" + col.toJson() + "}";
            sendJson(ex, 200, JsonUtil.successEnvelope(
                    "Attached collateral " + col.getCollateralId() + " to " + updatedLoan.getLoanId() + ".",
                    payload));
        } catch (Exception err) {
            handleDomainError(ex, err);
        }
    }

    private void handleApproveLoan(HttpExchange ex) throws IOException {
        if (!requireMethod(ex, "POST")) {
            return;
        }
        try {
            Map<String, String> form = parseFormBody(ex);
            Loan approved = branch.approveLoan(form.get("loanId"), form.get("officerId"));
            String payload = "{\"loan\":" + approved.toJson() + ",\"kpis\":" + branch.toKpisJson() + "}";
            sendJson(ex, 200, JsonUtil.successEnvelope(
                    "Loan " + approved.getLoanId() + " approved & disbursed ("
                            + JsonUtil.formatUgx(approved.getPrincipal()) + " credited to "
                            + approved.getBorrower().getSavingsAccount().getAccountNumber() + ").",
                    payload));
        } catch (Exception err) {
            handleDomainError(ex, err);
        }
    }

    private void handleRejectLoan(HttpExchange ex) throws IOException {
        if (!requireMethod(ex, "POST")) {
            return;
        }
        try {
            Map<String, String> form = parseFormBody(ex);
            Loan rejected = branch.rejectLoan(
                    form.get("loanId"),
                    form.get("officerId"),
                    form.get("reason"));
            String payload = "{\"loan\":" + rejected.toJson() + ",\"kpis\":" + branch.toKpisJson() + "}";
            sendJson(ex, 200, JsonUtil.successEnvelope(
                    "Loan " + rejected.getLoanId() + " marked as REJECTED.",
                    payload));
        } catch (Exception err) {
            handleDomainError(ex, err);
        }
    }

    private void handleRepayLoan(HttpExchange ex) throws IOException {
        if (!requireMethod(ex, "POST")) {
            return;
        }
        try {
            Map<String, String> form = parseFormBody(ex);
            double amount = parseDoubleField(form.get("amount"), "Repayment amount");
            RepaymentRecord receipt = branch.repayLoan(
                    form.get("loanId"),
                    amount,
                    form.get("channel"));
            Loan updatedLoan = branch.findLoanById(form.get("loanId"));
            String payload = "{\"loan\":" + updatedLoan.toJson()
                    + ",\"receipt\":" + receipt.toJson()
                    + ",\"kpis\":" + branch.toKpisJson() + "}";
            sendJson(ex, 200, JsonUtil.successEnvelope(
                    "Recorded repayment " + receipt.getReceiptNumber() + " of "
                            + JsonUtil.formatUgx(receipt.getAmountPaid())
                            + " (Status: " + updatedLoan.getStatus() + ").",
                    payload));
        } catch (Exception err) {
            handleDomainError(ex, err);
        }
    }

    private void handleStatement(HttpExchange ex) throws IOException {
        if (!requireMethod(ex, "GET")) {
            return;
        }
        try {
            Map<String, String> query = parseQueryString(ex.getRequestURI().getRawQuery());
            Statementable target = branch.findStatementableById(query.get("refId"));
            String data = "{"
                    + "\"statementId\":" + JsonUtil.quote(target.getStatementId()) + ","
                    + "\"ownerName\":" + JsonUtil.quote(target.getOwnerName()) + ","
                    + "\"statementText\":" + JsonUtil.quote(target.generateStatement()) + ","
                    + "\"entity\":" + target.toJson()
                    + "}";
            sendJson(ex, 200, JsonUtil.successEnvelope(
                    "Generated polymorphic statement for " + target.getStatementId() + ".",
                    data));
        } catch (Exception err) {
            handleDomainError(ex, err);
        }
    }

    private void handleRunTests(HttpExchange ex) throws IOException {
        if (!requireMethod(ex, "POST")) {
            return;
        }
        String suiteJson = SaveNestIntegrityTest.runSuiteAsJson();
        sendJson(ex, 200, JsonUtil.successEnvelope(
                "Executed 14 automated integrity scenarios on an isolated SACCO test branch.",
                suiteJson));
    }

    private void handleReset(HttpExchange ex) throws IOException {
        if (!requireMethod(ex, "POST")) {
            return;
        }
        try {
            branch.seedRealisticUgandanData();
            sendJson(ex, 200, JsonUtil.successEnvelope(
                    "SaveNest branch reset to initial Ugandan seed portfolio.",
                    branch.toDashboardJson()));
        } catch (Exception err) {
            handleDomainError(ex, err);
        }
    }

    private void handleStaticAsset(HttpExchange ex) throws IOException {
        if (!requireMethod(ex, "GET")) {
            return;
        }
        String rawPath = ex.getRequestURI().getPath();
        String relPath = (rawPath == null || rawPath.equals("/")) ? "index.html" : rawPath.substring(1);
        Path target = frontendRoot.resolve(relPath).normalize();

        if (!target.startsWith(frontendRoot) || !Files.exists(target) || Files.isDirectory(target)) {
            sendJson(ex, 404, JsonUtil.errorEnvelope("NotFound", "Requested resource not found: " + rawPath));
            return;
        }

        byte[] content = Files.readAllBytes(target);
        ex.getResponseHeaders().set("Content-Type", detectMimeType(target.getFileName().toString()));
        ex.getResponseHeaders().set("Cache-Control", "no-store");
        ex.sendResponseHeaders(200, content.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(content);
        }
    }

    private static String detectMimeType(String fileName) {
        String lower = fileName.toLowerCase();
        if (lower.endsWith(".html")) {
            return "text/html; charset=UTF-8";
        }
        if (lower.endsWith(".css")) {
            return "text/css; charset=UTF-8";
        }
        if (lower.endsWith(".js")) {
            return "application/javascript; charset=UTF-8";
        }
        if (lower.endsWith(".svg")) {
            return "image/svg+xml";
        }
        return "application/octet-stream";
    }

    private static boolean requireMethod(HttpExchange ex, String expected) throws IOException {
        if (!expected.equalsIgnoreCase(ex.getRequestMethod())) {
            sendJson(ex, 405, JsonUtil.errorEnvelope(
                    "MethodNotAllowed",
                    "Expected HTTP " + expected + " for this endpoint."));
            return false;
        }
        return true;
    }

    private static Map<String, String> parseFormBody(HttpExchange ex) throws IOException {
        try (InputStream is = ex.getRequestBody()) {
            String raw = new String(is.readAllBytes(), StandardCharsets.UTF_8);
            return parseQueryString(raw);
        }
    }

    private static Map<String, String> parseQueryString(String raw) {
        Map<String, String> map = new HashMap<>();
        if (raw == null || raw.trim().isEmpty()) {
            return map;
        }
        String[] pairs = raw.split("&");
        for (String pair : pairs) {
            if (pair.isEmpty()) {
                continue;
            }
            int idx = pair.indexOf('=');
            if (idx >= 0) {
                String key = URLDecoder.decode(pair.substring(0, idx), StandardCharsets.UTF_8);
                String val = URLDecoder.decode(pair.substring(idx + 1), StandardCharsets.UTF_8);
                map.put(key, val);
            } else {
                String key = URLDecoder.decode(pair, StandardCharsets.UTF_8);
                map.put(key, "");
            }
        }
        return map;
    }

    private static double parseDoubleField(String raw, String fieldLabel) throws InvalidInputException {
        if (raw == null || raw.trim().isEmpty()) {
            throw new InvalidInputException(fieldLabel + " is required.");
        }
        try {
            return Double.parseDouble(raw.trim().replace(",", ""));
        } catch (NumberFormatException ex) {
            throw new InvalidInputException(fieldLabel + " must be a valid number.");
        }
    }

    private static int parseIntField(String raw, String fieldLabel) throws InvalidInputException {
        if (raw == null || raw.trim().isEmpty()) {
            throw new InvalidInputException(fieldLabel + " is required.");
        }
        try {
            return Integer.parseInt(raw.trim());
        } catch (NumberFormatException ex) {
            throw new InvalidInputException(fieldLabel + " must be a whole integer.");
        }
    }

    private static void handleDomainError(HttpExchange ex, Exception err) throws IOException {
        int statusCode;
        if (err instanceof InvalidInputException) {
            statusCode = 400;
        } else if (err instanceof InsufficientBalanceException) {
            statusCode = 422;
        } else if (err instanceof InvalidLoanOperationException) {
            statusCode = 409;
        } else {
            statusCode = 500;
        }
        sendJson(ex, statusCode, JsonUtil.errorEnvelope(err.getClass().getSimpleName(), err.getMessage()));
    }

    private static void sendJson(HttpExchange ex, int statusCode, String jsonBody) throws IOException {
        byte[] bytes = jsonBody.getBytes(StandardCharsets.UTF_8);
        ex.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        ex.getResponseHeaders().set("Cache-Control", "no-store");
        ex.sendResponseHeaders(statusCode, bytes.length);
        try (OutputStream os = ex.getResponseBody()) {
            os.write(bytes);
        }
    }
}
