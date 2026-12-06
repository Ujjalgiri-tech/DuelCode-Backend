package DuelCode_Backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Authentication response. Contains only the issued application JWT + safe user
 * profile. Never exposes OAuth tokens, passwords, or the JWT signing secret.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AuthResponse {

    private String token;
    private String tokenType;
    private Long expiresIn;
    private UserDTO user;
}
