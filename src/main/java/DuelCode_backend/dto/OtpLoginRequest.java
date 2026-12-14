package DuelCode_backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Request to initiate email OTP login (step 1: send OTP).
 */
public class OtpLoginRequest {

    @NotBlank(message = "Email is required")
    @Email(message = "Enter a valid email")
    @Size(max = 255)
    private String email;

    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
}
