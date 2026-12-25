package DuelCode_backend.integration;

import DuelCode_backend.service.EmailService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * Verifies the backend rejects invalid usernames/passwords even when the
 * frontend is bypassed, and accepts valid values on the real controller path.
 */
@SpringBootTest
@AutoConfigureMockMvc
class RegistrationValidationIntegrationTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @MockBean EmailService emailService;

    private String payload(String fullName, String username, String email, String password) throws Exception {
        Map<String, Object> body = new java.util.HashMap<>();
        body.put("fullName", fullName);
        if (username != null) body.put("username", username);
        body.put("email", email);
        body.put("password", password);
        return objectMapper.writeValueAsString(body);
    }

    @Test
    void rejectsInvalidPasswordsBypassingFrontend() throws Exception {
        String email = "pwtest" + System.nanoTime() + "@example.com";
        for (String bad : new String[]{
                "Abc@123",          // 7 chars
                "Abcdefghij@1234",  // 15 chars
                "abcdefg@1",        // no uppercase
                "ABCDEFG@1",        // no lowercase
                "Abcdefgh@",        // no number
                "Abcdefgh1",        // no special
                "Abcdefgh#1"        // disallowed special
        }) {
            mockMvc.perform(post("/api/auth/register")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(payload("Valid Name", null, email, bad)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.password").exists());
        }
    }

    @Test
    void rejectsInvalidUsernamesAndAcceptsValidOnes() throws Exception {
        for (String bad : new String[]{"1", "12", "123", "Ujjal123", "User_1", "User@123", "Abcdefghijk"}) {
            mockMvc.perform(post("/api/auth/register")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(payload("Valid Name", bad, "user" + System.nanoTime() + "@example.com", "DuelCode@123")))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.fieldErrors.username").exists());
        }

        for (String good : new String[]{"U", "Ujjal", "Bipin"}) {
            String email = "good" + System.nanoTime() + "@example.com";
            String body = mockMvc.perform(post("/api/auth/register")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(payload("Valid Name", good, email, "DuelCode@123")))
                .andExpect(status().isCreated())
                .andReturn().getResponse().getContentAsString();
            JsonNode json = objectMapper.readTree(body);
            org.junit.jupiter.api.Assertions.assertTrue(json.path("success").asBoolean());
        }
    }

    @Test
    void rejectsDigitOnlyFullName() throws Exception {
        mockMvc.perform(post("/api/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload("123", null, "name" + System.nanoTime() + "@example.com", "DuelCode@123")))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.fieldErrors.fullName").exists());
    }
}
