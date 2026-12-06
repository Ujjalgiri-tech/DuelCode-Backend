package DuelCode_Backend.dto;

import DuelCode_Backend.Enum.AccountStatus;
import DuelCode_Backend.model.User;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

/**
 * Non-sensitive user profile. Never exposes passwords, OAuth tokens, JWT secrets.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserDTO {

    private Long id;
    private String googleId;
    private String username;
    private String fullName;
    private String email;
    private String profilePicture;
    private String role;            // primary role (e.g. ROLE_USER / ROLE_ADMIN)
    private List<String> roles;
    private AccountStatus accountStatus;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static UserDTO from(User user) {
        if (user == null) {
            return null;
        }
        List<String> roleNames = user.getRoles().stream()
            .map(DuelCode_Backend.model.Role::getName)
            .sorted()
            .collect(Collectors.toList());
        // Prefer ROLE_ADMIN as primary if present.
        String primary = roleNames.contains("ROLE_ADMIN") ? "ROLE_ADMIN"
            : (roleNames.isEmpty() ? null : roleNames.get(0));
        return UserDTO.builder()
            .id(user.getId())
            .googleId(user.getGoogleId())
            .username(user.getUsername())
            .fullName(user.getFullName())
            .email(user.getEmail())
            .profilePicture(user.getProfilePicture())
            .role(primary)
            .roles(roleNames)
            .accountStatus(user.getAccountStatus())
            .createdAt(user.getCreatedAt())
            .updatedAt(user.getUpdatedAt())
            .build();
    }

    public static List<UserDTO> from(List<User> users) {
        return users.stream().map(UserDTO::from).collect(Collectors.toList());
    }
}
