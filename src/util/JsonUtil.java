package util;

import java.text.NumberFormat;
import java.util.List;
import java.util.Locale;

/**
 * Lightweight, zero-dependency JSON escaping and currency formatting utility.
 *
 * <p><b>Architectural Separation:</b> Placed in {@code src/util/} with zero HTTP
 * or web imports so {@code model} and {@code service} classes can serialize
 * themselves polymorphically via {@code toJson()} without depending on {@code web}.</p>
 */
public final class JsonUtil {

    private JsonUtil() {
        // Utility class; prevent instantiation
    }

    /**
     * Escapes special characters in a string according to RFC 8259 JSON rules.
     *
     * @param raw input string (nullable)
     * @return escaped string content without surrounding quotes
     */
    public static String escape(String raw) {
        if (raw == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder(raw.length() + 16);
        for (int i = 0; i < raw.length(); i++) {
            char c = raw.charAt(i);
            switch (c) {
                case '"':
                    sb.append("\\\"");
                    break;
                case '\\':
                    sb.append("\\\\");
                    break;
                case '\b':
                    sb.append("\\b");
                    break;
                case '\f':
                    sb.append("\\f");
                    break;
                case '\n':
                    sb.append("\\n");
                    break;
                case '\r':
                    sb.append("\\r");
                    break;
                case '\t':
                    sb.append("\\t");
                    break;
                default:
                    if (c < 0x20) {
                        sb.append(String.format("\\u%04x", (int) c));
                    } else {
                        sb.append(c);
                    }
                    break;
            }
        }
        return sb.toString();
    }

    /**
     * Wraps a string in JSON double quotes, or returns {@code null} literal if null.
     *
     * @param raw input string (nullable)
     * @return valid JSON string literal or {@code "null"}
     */
    public static String quote(String raw) {
        if (raw == null) {
            return "null";
        }
        return "\"" + escape(raw) + "\"";
    }

    /**
     * Formats a whole-shilling numeric value cleanly for JSON output without scientific notation.
     *
     * @param amount monetary or numeric value
     * @return plain numeric literal (e.g., {@code "1200000"} or {@code "15.5"})
     */
    public static String number(double amount) {
        if (Double.isNaN(amount) || Double.isInfinite(amount)) {
            return "0";
        }
        long rounded = Math.round(amount);
        if (Math.abs(amount - rounded) < 1e-9) {
            return Long.toString(rounded);
        }
        return String.format(Locale.US, "%.2f", amount);
    }

    /**
     * Formats a whole-UGX amount into human-readable Ugandan Shillings (e.g., {@code "UGX 1,200,000"}).
     *
     * @param amount amount in UGX
     * @return formatted UGX string
     */
    public static String formatUgx(double amount) {
        long wholeUgx = Math.round(amount);
        NumberFormat nf = NumberFormat.getIntegerInstance(Locale.US);
        return "UGX " + nf.format(wholeUgx);
    }

    /**
     * Joins pre-serialized JSON element strings into a JSON array {@code [...]}.
     *
     * @param jsonElements list of valid JSON expressions
     * @return JSON array string
     */
    public static String toJsonArray(List<String> jsonElements) {
        if (jsonElements == null || jsonElements.isEmpty()) {
            return "[]";
        }
        StringBuilder sb = new StringBuilder("[");
        for (int i = 0; i < jsonElements.size(); i++) {
            if (i > 0) {
                sb.append(",");
            }
            sb.append(jsonElements.get(i));
        }
        sb.append("]");
        return sb.toString();
    }

    /**
     * Builds a standard success JSON envelope.
     *
     * @param message human-readable confirmation message
     * @param dataJson raw JSON object/array payload for the {@code data} field
     * @return JSON envelope string
     */
    public static String successEnvelope(String message, String dataJson) {
        return "{"
                + "\"ok\":true,"
                + "\"message\":" + quote(message) + ","
                + "\"data\":" + (dataJson == null ? "null" : dataJson)
                + "}";
    }

    /**
     * Builds a standard error JSON envelope for domain or request exceptions.
     *
     * @param errorType simple exception class name
     * @param message   detailed validation or guardrail message
     * @return JSON error envelope string
     */
    public static String errorEnvelope(String errorType, String message) {
        return "{"
                + "\"ok\":false,"
                + "\"errorType\":" + quote(errorType) + ","
                + "\"message\":" + quote(message)
                + "}";
    }
}
