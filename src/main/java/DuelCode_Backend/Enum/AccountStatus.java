package DuelCode_Backend.Enum;

/**
 * Account status for a user. Only ACTIVE accounts can authenticate and submit code.
 */
public enum AccountStatus {
    ACTIVE,
    DEACTIVATED,
    SUSPENDED
}
