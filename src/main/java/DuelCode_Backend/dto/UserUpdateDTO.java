package DuelCode_Backend.dto;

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

    @Size(min = 3, max = 100, message = "Username must be between 3 and 100 characters")
    private String username;

    @Size(max = 200, message = "Full name must not exceed 200 characters")
    private String fullName;

    @Size(max = 1000, message = "Profile picture URL must not exceed 1000 characters")
    private String profilePicture;
}
