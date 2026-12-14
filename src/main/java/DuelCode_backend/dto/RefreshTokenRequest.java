package DuelCode_backend.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * Request to refresh an access token using a refresh token.
 * (Refresh-token rotation is not yet implemented; returns a new access token.)
 */
public class RefreshTokenRequest {

    @NotBlank(message = "Refresh token is required")
    private String refreshToken;

    public String getRefreshToken() { return refreshToken; }
    public void setRefreshToken(String refreshToken) { this.refreshToken = refreshToken; }
}
