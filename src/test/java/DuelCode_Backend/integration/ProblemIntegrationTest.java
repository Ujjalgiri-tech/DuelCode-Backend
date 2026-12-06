package DuelCode_Backend.integration;

import DuelCode_Backend.model.Role;
import DuelCode_Backend.model.User;
import DuelCode_Backend.repository.RoleRepository;
import DuelCode_Backend.repository.UserRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.web.servlet.MockMvc;

import java.util.Map;

import static org.hamcrest.Matchers.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
class ProblemIntegrationTest {

    @Autowired MockMvc mockMvc;
    @Autowired ObjectMapper objectMapper;
    @Autowired UserRepository userRepository;
    @Autowired RoleRepository roleRepository;

    @BeforeEach
    void seedAdmin() {
        Role admin = roleRepository.findByName("ROLE_ADMIN")
            .orElseGet(() -> roleRepository.save(Role.builder().name("ROLE_ADMIN").build()));
        if (userRepository.findByEmail("admin@e.com").isEmpty()) {
            userRepository.save(User.builder().email("admin@e.com").username("admin").roles(new java.util.HashSet<>(java.util.Set.of(admin))).build());
        }
    }

    private String problemJson(String title) throws Exception {
        return objectMapper.writeValueAsString(Map.of(
            "title", title, "description", "desc", "difficulty", "EASY",
            "supportedLanguages", java.util.List.of("JAVA", "PYTHON"), "timeLimit", 2, "memoryLimit", 256));
    }

    @Test
    @WithMockUser(username = "admin@e.com", roles = "ADMIN")
    void problemCrud() throws Exception {
        // CREATE
        String body = mockMvc.perform(post("/api/problems").contentType(MediaType.APPLICATION_JSON).content(problemJson("Two Sum")))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.success").value(true))
            .andExpect(jsonPath("$.data.title").value("Two Sum"))
            .andExpect(jsonPath("$.data.difficulty").value("EASY"))
            .andReturn().getResponse().getContentAsString();
        Long id = objectMapper.readTree(body).get("data").get("id").asLong();

        // READ
        mockMvc.perform(get("/api/problems/{id}", id))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.id").value(id));

        // hidden testcases NOT in problem payload
        mockMvc.perform(get("/api/problems/{id}", id)).andExpect(jsonPath("$.data.testCases").doesNotExist());

        // LIST + pagination + filter + sort
        mockMvc.perform(get("/api/problems").param("page", "0").param("size", "10").param("difficulty", "EASY").param("sort", "createdAt,desc"))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.content", hasSize(greaterThanOrEqualTo(1))));
        mockMvc.perform(get("/api/problems").param("title", "two")).andExpect(status().isOk());

        // UPDATE
        mockMvc.perform(put("/api/problems/{id}", id).contentType(MediaType.APPLICATION_JSON).content(problemJson("Two Sum v2")))
            .andExpect(status().isOk()).andExpect(jsonPath("$.data.title").value("Two Sum v2"));

        // DELETE
        mockMvc.perform(delete("/api/problems/{id}", id)).andExpect(status().isNoContent());
        mockMvc.perform(get("/api/problems/{id}", id)).andExpect(status().isNotFound());
    }

    @Test
    @WithMockUser(username = "user@e.com", roles = "USER")
    void nonAdminCannotCreateProblem() throws Exception {
        mockMvc.perform(post("/api/problems").contentType(MediaType.APPLICATION_JSON).content(problemJson("X")))
            .andExpect(status().isForbidden());
    }

    @Test
    void unauthenticatedRejected() throws Exception {
        mockMvc.perform(get("/api/problems")).andExpect(status().isUnauthorized());
    }

    @Test
    @WithMockUser(roles = "ADMIN")
    void invalidRequestRejected() throws Exception {
        mockMvc.perform(post("/api/problems").contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(Map.of("title", "", "description", "d", "difficulty", "EASY"))))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.success").value(false));
    }
}
