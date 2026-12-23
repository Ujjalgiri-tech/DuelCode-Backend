package DuelCode_backend.dto;

import DuelCode_backend.validation.PasswordPolicy;
import DuelCode_backend.validation.UsernamePolicy;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

/**
 * Email/password registration request. Role is NEVER taken from user input;
 * new users always get ROLE_USER.
 */
public class RegisterRequest {

    @NotBlank(message = "Full name is required")
    @Size(max = 200, message = "Full name must not exceed 200 characters")
    @Pattern(regexp = UsernamePolicy.FULL_NAME_REGEX, message = UsernamePolicy.FULL_NAME_MESSAGE)
    private String fullName;

    /**
     * Optional. When omitted, a unique letters-only username (1-10 chars) is
     * derived from the email. Role is NEVER taken from input.
     */
    @Pattern(regexp = "^$|" + UsernamePolicy.USERNAME_REGEX, message = UsernamePolicy.USERNAME_MESSAGE)
    private String username;

    @NotBlank(message = "Email is required")
    @Email(message = "Enter a valid email")
    @Size(max = 255)
    private String email;

    @NotBlank(message = "Password is required")
    @Pattern(regexp = PasswordPolicy.REGEX, message = PasswordPolicy.MESSAGE)
    private String password;

    @Size(max = 50)
    private String experienceLevel;

    @Size(max = 50)
    private String preferredLanguage;

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getExperienceLevel() { return experienceLevel; }
    public void setExperienceLevel(String experienceLevel) { this.experienceLevel = experienceLevel; }
    public String getPreferredLanguage() { return preferredLanguage; }
    public void setPreferredLanguage(String preferredLanguage) { this.preferredLanguage = preferredLanguage; }
}
