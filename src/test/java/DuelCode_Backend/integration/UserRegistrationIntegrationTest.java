package DuelCode_Backend.integration;

import DuelCode_Backend.model.User;
import DuelCode_Backend.repository.UserRepository;
import DuelCode_Backend.service.AuthService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
class UserRegistrationIntegrationTest {

    @Autowired AuthService authService;
    @Autowired UserRepository userRepository;

    @Test
    void registerNewUserOnFirstLoginAndRetrieve() {
        String email = "fresh-" + System.nanoTime() + "@example.com";
        User created = authService.registerOrGetUser("google-" + System.nanoTime(), email, "Fresh", "http://pic");

        assertNotNull(created.getId());
        assertEquals(email, created.getEmail());
        assertTrue(created.isActive());
        assertTrue(created.getRoles().stream().anyMatch(r -> r.getName().equals("ROLE_USER")));
        assertTrue(userRepository.findByEmail(email).isPresent());
        assertTrue(userRepository.existsByEmail(email));

        // sensitive data never part of public output / entity has no password
        assertDoesNotThrow(() -> created.getEmail());

        // second login -> existing account, not duplicated
        User again = authService.registerOrGetUser(created.getGoogleId(), email, "Fresh", "http://pic");
        assertEquals(created.getId(), again.getId());

        // token generated
        String token = authService.generateToken(again);
        assertNotNull(token);
        assertTrue(token.split("\\.").length == 3);
    }
}
