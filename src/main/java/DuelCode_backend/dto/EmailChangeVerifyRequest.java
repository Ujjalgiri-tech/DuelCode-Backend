package DuelCode_backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/** Verify a new account email address with the OTP sent to that address. */
public class EmailChangeVerifyRequest {

    @NotBlank(message = "New email is required")
    @Email(message = "Enter a valid email")
    @Size(max = 255, message = "Email must not exceed 255 characters")
    private String newEmail;

    @NotBlank(message = "OTP is required")
    @Pattern(regexp = "\\d{6}", message = "OTP must be 6 digits")
    private String otp;

    public String getNewEmail() { return newEmail; }
    public void setNewEmail(String newEmail) { this.newEmail = newEmail; }
    public String getOtp() { return otp; }
    public void setOtp(String otp) { this.otp = otp; }
}
