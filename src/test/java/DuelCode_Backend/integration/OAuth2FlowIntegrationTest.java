package DuelCode_Backend.integration;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class OAuth2FlowIntegrationTest {

    @Autowired MockMvc mockMvc;

    @Test
    void googleAuthorizationEndpointRedirectsToGoogle() throws Exception {
        mockMvc.perform(get("/oauth2/authorization/google"))
            .andExpect(status().is3xxRedirection())
            .andExpect(header().string("Location", containsString("accounts.google.com")))
            .andExpect(header().string("Location", containsString("client_id=test-google-client-id")))
            .andExpect(header().string("Location", containsString("state="))); // OAuth2 state generated
    }

    @Test
    void protectedEndpointRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/auth/me")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/users/me")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/problems")).andExpect(status().isUnauthorized());
    }

    @Test
    void logoutPermitAll() throws Exception {
        mockMvc.perform(post("/api/auth/logout")).andExpect(status().isOk());
    }
}
