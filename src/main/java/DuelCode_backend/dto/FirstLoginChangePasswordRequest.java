package DuelCode_backend.dto;

import DuelCode_backend.validation.PasswordPolicy;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Request to rotate the password of an account flagged mustChangePassword
 * (e.g. the dev admin bootstrap account) BEFORE its first login.
 *
 * <p>This endpoint is public by design: such accounts cannot obtain a JWT
 * until the password is rotated, so the current password must be presented
 * here instead of a bearer token.
 */
public class FirstLoginChangePasswordRequest {

    @NotBlank(message = "Email or username is required")
    @Size(max = 255)
    private String identifier;   // email or username

    @NotBlank(message = "Current password is required")
    @Size(max = 100)
    private String currentPassword;

    @NotBlank(message = "New password is required")
    @Pattern(regexp = PasswordPolicy.REGEX, message = PasswordPolicy.MESSAGE)
    private String newPassword;

    @NotBlank(message = "Confirm new password is required")
    @Size(max = PasswordPolicy.MAX_LENGTH, message = "Confirm password must not exceed 14 characters")
    private String confirmNewPassword;

    public String getIdentifier() { return identifier; }
    public void setIdentifier(String identifier) { this.identifier = identifier; }
    public String getCurrentPassword() { return currentPassword; }
    public void setCurrentPassword(String currentPassword) { this.currentPassword = currentPassword; }
    public String getNewPassword() { return newPassword; }
    public void setNewPassword(String newPassword) { this.newPassword = newPassword; }
    public String getConfirmNewPassword() { return confirmNewPassword; }
    public void setConfirmNewPassword(String confirmNewPassword) { this.confirmNewPassword = confirmNewPassword; }
}
