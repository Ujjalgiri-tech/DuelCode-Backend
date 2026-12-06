package DuelCode_Backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * Email/username + password login request.
 */
public class LoginRequest {

    @NotBlank(message = "Email or username is required")
    @Size(max = 255)
    private String identifier;   // email or username

    @NotBlank(message = "Password is required")
    @Size(max = 100)
    private String password;

    public String getIdentifier() { return identifier; }
    public void setIdentifier(String identifier) { this.identifier = identifier; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
}
