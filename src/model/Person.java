package model;

import exception.InvalidInputException;
import util.JsonUtil;

/**
 * Abstract base class representing any human participant in the SaveNest SACCO.
 *
 * <p><b>OOP Pillar (Inheritance, Abstraction &amp; Encapsulation):</b> Serves as the
 * root of a shallow 2-level hierarchy ({@code Person -> Borrower, LoanOfficer}),
 * centralizing shared identity attributes and strict Ugandan phone/NIN validation.</p>
 */
public abstract class Person {

    private final String id;
    private final String fullName;
    private String phoneNumber;
    private final String nationalId;

    /**
     * Constructs a validated {@code Person}.
     *
     * @param id          unique system identifier (e.g., {@code BR-001} or {@code LO-001})
     * @param fullName    member or staff full legal name (minimum 3 characters)
     * @param phoneNumber Ugandan contact number ({@code +256...} or {@code 07...})
     * @param nationalId  Ugandan National ID Number (alphanumeric, 8-20 characters)
     * @throws InvalidInputException if any field fails validation rules
     */
    protected Person(String id, String fullName, String phoneNumber, String nationalId)
            throws InvalidInputException {
        if (id == null || id.trim().isEmpty()) {
            throw new InvalidInputException("Person ID cannot be blank.");
        }
        if (fullName == null || fullName.trim().length() < 3) {
            throw new InvalidInputException("Full name must contain at least 3 characters.");
        }
        validatePhoneNumber(phoneNumber);
        if (nationalId == null || !nationalId.trim().matches("^[A-Za-z0-9]{8,20}$")) {
            throw new InvalidInputException(
                    "National ID (NIN) must be 8 to 20 alphanumeric characters (e.g., CF95031204MK2A).");
        }

        this.id = id.trim();
        this.fullName = fullName.trim();
        this.phoneNumber = phoneNumber.trim();
        this.nationalId = nationalId.trim().toUpperCase();
    }

    private static void validatePhoneNumber(String phone) throws InvalidInputException {
        if (phone == null) {
            throw new InvalidInputException("Phone number is required.");
        }
        String cleaned = phone.trim().replaceAll("[\\s-]", "");
        if (!cleaned.matches("^(\\+256|0)[0-9]{9}$")) {
            throw new InvalidInputException(
                    "Phone number must follow Ugandan format (+2567XXXXXXXX or 07XXXXXXXX).");
        }
    }

    /**
     * Updates the person's phone number after validating format rules.
     *
     * @param newPhoneNumber valid Ugandan phone number
     * @throws InvalidInputException if format is invalid
     */
    public void updatePhoneNumber(String newPhoneNumber) throws InvalidInputException {
        validatePhoneNumber(newPhoneNumber);
        this.phoneNumber = newPhoneNumber.trim();
    }

    public String getId() {
        return id;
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

    /**
     * Returns a concise polymorphic description of this person's role in the SACCO.
     *
     * @return role summary string
     */
    public abstract String getRoleDescription();

    /**
     * Serializes shared {@code Person} fields as JSON key-value pairs for subclasses.
     *
     * @return comma-separated JSON properties without outer braces
     */
    protected String baseJsonFields() {
        return "\"id\":" + JsonUtil.quote(id) + ","
                + "\"fullName\":" + JsonUtil.quote(fullName) + ","
                + "\"phoneNumber\":" + JsonUtil.quote(phoneNumber) + ","
                + "\"nationalId\":" + JsonUtil.quote(nationalId) + ","
                + "\"roleDescription\":" + JsonUtil.quote(getRoleDescription());
    }

    /**
     * Serializes this person polymorphically into JSON.
     *
     * @return valid JSON object string
     */
    public String toJson() {
        return "{" + baseJsonFields() + "}";
    }
}
