package model;

import exception.InvalidInputException;
import util.JsonUtil;

/**
 * Immutable repayment receipt record composed exclusively inside a {@link Loan}.
 *
 * <p><b>OOP Pillar (Composition &amp; Encapsulation):</b> Instantiated inside
 * {@link Loan#recordRepayment(double, String)} so repayment history cannot exist
 * outside its owning loan or be mutated retroactively.</p>
 */
public class RepaymentRecord {

    private final String receiptNumber;
    private final double amountPaid;
    private final double balanceAfter;
    private final String paymentChannel;
    private final String timestamp;

    /**
     * Constructs an immutable, validated {@code RepaymentRecord}.
     *
     * @param receiptNumber  unique receipt identifier (e.g., {@code RCP-LN-2001-1})
     * @param amountPaid     whole-UGX installment paid (must be {@code > 0})
     * @param balanceAfter   remaining loan balance in UGX after this payment ({@code >= 0})
     * @param paymentChannel payment method ({@code CASH}, {@code MOBILE_MONEY}, or {@code SAVINGS_DEDUCTION})
     * @param timestamp      formatted timestamp of payment
     * @throws InvalidInputException if any invariant is violated
     */
    public RepaymentRecord(
            String receiptNumber,
            double amountPaid,
            double balanceAfter,
            String paymentChannel,
            String timestamp) throws InvalidInputException {
        if (receiptNumber == null || receiptNumber.trim().isEmpty()) {
            throw new InvalidInputException("Receipt number cannot be blank.");
        }
        if (Double.isNaN(amountPaid) || Double.isInfinite(amountPaid) || Math.round(amountPaid) <= 0) {
            throw new InvalidInputException("Repayment amount must be greater than zero UGX.");
        }
        if (Double.isNaN(balanceAfter) || Double.isInfinite(balanceAfter) || Math.round(balanceAfter) < 0) {
            throw new InvalidInputException("Balance after repayment cannot be negative.");
        }
        if (paymentChannel == null || paymentChannel.trim().isEmpty()) {
            throw new InvalidInputException("Payment channel cannot be blank.");
        }
        if (timestamp == null || timestamp.trim().isEmpty()) {
            throw new InvalidInputException("Repayment timestamp cannot be blank.");
        }

        this.receiptNumber = receiptNumber.trim();
        this.amountPaid = (double) Math.round(amountPaid);
        this.balanceAfter = (double) Math.round(balanceAfter);
        this.paymentChannel = paymentChannel.trim().toUpperCase();
        this.timestamp = timestamp.trim();
    }

    public String getReceiptNumber() {
        return receiptNumber;
    }

    public double getAmountPaid() {
        return amountPaid;
    }

    public double getBalanceAfter() {
        return balanceAfter;
    }

    public String getPaymentChannel() {
        return paymentChannel;
    }

    public String getTimestamp() {
        return timestamp;
    }

    /**
     * Serializes this repayment receipt into JSON.
     *
     * @return JSON object string
     */
    public String toJson() {
        return "{"
                + "\"receiptNumber\":" + JsonUtil.quote(receiptNumber) + ","
                + "\"amountPaid\":" + JsonUtil.number(amountPaid) + ","
                + "\"balanceAfter\":" + JsonUtil.number(balanceAfter) + ","
                + "\"paymentChannel\":" + JsonUtil.quote(paymentChannel) + ","
                + "\"timestamp\":" + JsonUtil.quote(timestamp)
                + "}";
    }
}
