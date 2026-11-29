package exception;

/**
 * Checked domain exception thrown when user or caller input violates basic
 * structural, format, or numeric range invariants.
 *
 * <p><b>OOP Pillar (Encapsulation &amp; Data Integrity):</b> Protects object
 * invariants inside constructors and mutator methods so invalid domain objects
 * can never be instantiated or placed into a corrupted state.</p>
 */
public class InvalidInputException extends Exception {

    /**
     * Constructs a new {@code InvalidInputException} with a descriptive validation message.
     *
     * @param message human-readable explanation of which input rule failed
     */
    public InvalidInputException(String message) {
        super(message);
    }
}
