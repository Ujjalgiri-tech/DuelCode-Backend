package DuelCode_backend.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Request a verification OTP for a new account email address. */
public class EmailChangeRequest {

    @NotBlank(message = "New email is required")
    @Email(message = "Enter a valid email")
    @Size(max = 255, message = "Email must not exceed 255 characters")
    private String newEmail;

    public String getNewEmail() { return newEmail; }
    public void setNewEmail(String newEmail) { this.newEmail = newEmail; }
}
