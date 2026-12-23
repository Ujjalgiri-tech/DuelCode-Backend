package DuelCode_backend.dto;

import DuelCode_backend.validation.UsernamePolicy;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Fields a user may update on their own profile. Role/accountStatus/email are
 * NOT updatable here (no trusting user-supplied roles; admin changes elsewhere).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserUpdateDTO {

    @Pattern(regexp = UsernamePolicy.USERNAME_REGEX, message = UsernamePolicy.USERNAME_MESSAGE)
    private String username;

    @Size(max = 200, message = "Full name must not exceed 200 characters")
    @Pattern(regexp = UsernamePolicy.FULL_NAME_REGEX, message = UsernamePolicy.FULL_NAME_MESSAGE)
    private String fullName;

    @Size(max = 1000, message = "Profile picture URL must not exceed 1000 characters")
    private String profilePicture;

    @Size(max = 30, message = "Phone number must not exceed 30 characters")
    @jakarta.validation.constraints.Pattern(regexp = "^$|^[0-9+()\\-\\s]{6,30}$", message = "Enter a valid phone number")
    private String phone;

    @Size(max = 255, message = "Address must not exceed 255 characters")
    private String address;
}
