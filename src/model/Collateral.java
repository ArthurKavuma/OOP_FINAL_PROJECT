package model;

import exception.InvalidInputException;
import util.JsonUtil;

/**
 * Optional pledged asset component composed inside a {@link Loan}.
 *
 * <p><b>OOP Pillar — Milestone 3 (Composition over Inheritance):</b> Modeling
 * security as an optional composed {@code Collateral} object inside {@link Loan}
 * avoids <i>combinatorial class explosion</i> (preventing proliferation into
 * {@code SecuredFlatRateLoan}, {@code UnsecuredFlatRateLoan},
 * {@code SecuredReducingBalanceLoan}, {@code UnsecuredReducingBalanceLoan}, etc.)
 * and eliminates the <i>Fragile Base Class</i> risk because changes to asset
 * valuation or the {@link #MAX_LTV_RATIO} policy stay encapsulated here without
 * rippling through the {@link Loan} subclass hierarchy.</p>
 */
public class Collateral {

    /**
     * Maximum permitted Loan-to-Value (LTV) ratio ({@code 80%}).
     * Whenever collateral is pledged, the loan principal must not exceed 80% of
     * the collateral's estimated UGX value.
     */
    public static final double MAX_LTV_RATIO = 0.80;

    private final String collateralId;
    private final String assetType;
    private final String description;
    private final double estimatedValueUgx;

    /**
     * Constructs an immutable, validated {@code Collateral} asset record.
     *
     * @param collateralId      unique collateral reference ID (e.g., {@code COL-301})
     * @param assetType         category of pledged asset (e.g., {@code Land Agreement}, {@code Equipment})
     * @param description       detailed description of the security item
     * @param estimatedValueUgx appraised market value in UGX (must be {@code > 0})
     * @throws InvalidInputException if any text field is blank or value is non-positive
     */
    public Collateral(
            String collateralId,
            String assetType,
            String description,
            double estimatedValueUgx) throws InvalidInputException {
        if (collateralId == null || collateralId.trim().isEmpty()) {
            throw new InvalidInputException("Collateral ID cannot be blank.");
        }
        if (assetType == null || assetType.trim().isEmpty()) {
            throw new InvalidInputException("Collateral asset type cannot be blank.");
        }
        if (description == null || description.trim().length() < 3) {
            throw new InvalidInputException("Collateral description must contain at least 3 characters.");
        }
        if (Double.isNaN(estimatedValueUgx)
                || Double.isInfinite(estimatedValueUgx)
                || Math.round(estimatedValueUgx) <= 0) {
            throw new InvalidInputException("Collateral estimated value must be a positive UGX amount.");
        }

        this.collateralId = collateralId.trim();
        this.assetType = assetType.trim();
        this.description = description.trim();
        this.estimatedValueUgx = (double) Math.round(estimatedValueUgx);
    }

    /**
     * Computes the Loan-to-Value (LTV) ratio ({@code principal / estimatedValueUgx})
     * for a given loan principal.
     *
     * @param principal loan principal in UGX (must be {@code > 0})
     * @return decimal LTV ratio (e.g., {@code 0.75} for 75%)
     * @throws InvalidInputException if {@code principal <= 0} or non-finite
     */
    public double calculateLtvRatio(double principal) throws InvalidInputException {
        if (Double.isNaN(principal) || Double.isInfinite(principal) || Math.round(principal) <= 0) {
            throw new InvalidInputException("Principal for LTV calculation must be a positive UGX amount.");
        }
        return ((double) Math.round(principal)) / this.estimatedValueUgx;
    }

    /**
     * Verifies whether the given loan principal satisfies {@link #MAX_LTV_RATIO} ({@code <= 80%}
     * of this collateral's estimated value).
     *
     * @param principal loan principal in UGX
     * @return {@code true} if {@code calculateLtvRatio(principal) <= MAX_LTV_RATIO}
     * @throws InvalidInputException if {@code principal <= 0} or non-finite
     */
    public boolean isWithinMaxLtv(double principal) throws InvalidInputException {
        double ratio = calculateLtvRatio(principal);
        return ratio <= MAX_LTV_RATIO + 1e-9;
    }

    public String getCollateralId() {
        return collateralId;
    }

    public String getAssetType() {
        return assetType;
    }

    public String getDescription() {
        return description;
    }

    public double getEstimatedValueUgx() {
        return estimatedValueUgx;
    }

    /**
     * Serializes this collateral asset into a JSON object.
     *
     * @return JSON object string
     */
    public String toJson() {
        return "{"
                + "\"collateralId\":" + JsonUtil.quote(collateralId) + ","
                + "\"assetType\":" + JsonUtil.quote(assetType) + ","
                + "\"description\":" + JsonUtil.quote(description) + ","
                + "\"estimatedValueUgx\":" + JsonUtil.number(estimatedValueUgx) + ","
                + "\"maxLoanSupportedUgx\":" + JsonUtil.number(Math.floor(estimatedValueUgx * MAX_LTV_RATIO))
                + "}";
    }
}
