package DuelCode_backend.dto;

import jakarta.validation.constraints.NotBlank;

/** Exchanges a single-use OAuth2 handoff code for an application JWT. */
public class OAuth2ExchangeRequest {

    @NotBlank(message = "code is required")
    private String code;

    public String getCode() { return code; }
    public void setCode(String code) { this.code = code; }
}
