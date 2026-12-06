package DuelCode_Backend.service;

import DuelCode_Backend.Enum.AccountStatus;
import DuelCode_Backend.model.Role;
import DuelCode_Backend.model.User;
import DuelCode_Backend.repository.RoleRepository;
import DuelCode_Backend.repository.UserRepository;
import DuelCode_Backend.security.JwtService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.HashSet;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthServiceTest {

    @Mock UserRepository userRepository;
    @Mock RoleRepository roleRepository;
    @Mock JwtService jwtService;
    @Mock TokenBlacklistService tokenBlacklistService;
    @Mock org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;

    private AuthService service() {
        return new AuthService(userRepository, roleRepository, jwtService, tokenBlacklistService, passwordEncoder);
    }

    private Role userRole() {
        return Role.builder().id(1L).name("ROLE_USER").build();
    }

    @Test
    void registersNewUserWithRoleUserOnFirstLogin() {
        when(userRepository.findByGoogleId("google-123")).thenReturn(Optional.empty());
        when(userRepository.findByEmail("new@example.com")).thenReturn(Optional.empty());
        when(roleRepository.findByName("ROLE_USER")).thenReturn(Optional.of(userRole()));
        when(userRepository.existsByUsername(anyString())).thenReturn(false);

        User saved = User.builder().id(10L).googleId("google-123").email("new@example.com")
            .username("new").roles(new HashSet<>(Set.of(userRole()))).accountStatus(AccountStatus.ACTIVE).build();
        when(userRepository.save(any(User.class))).thenReturn(saved);
        when(userRepository.findByIdWithRoles(10L)).thenReturn(Optional.of(saved));

        User result = service().registerOrGetUser("google-123", "new@example.com", "New User", "http://pic");

        assertEquals(10L, result.getId());
        assertEquals(AccountStatus.ACTIVE, result.getAccountStatus());
        assertTrue(result.getRoles().stream().anyMatch(r -> r.getName().equals("ROLE_USER")));
        assertFalse(result.getRoles().stream().anyMatch(r -> r.getName().equals("ROLE_ADMIN")),
            "user-supplied roles must not be trusted; only ROLE_USER assigned");
        verify(userRepository).save(argThat(u ->
            u.getGoogleId().equals("google-123") && u.getEmail().equals("new@example.com")
                && u.getRoles().size() == 1 && u.getRoles().iterator().next().getName().equals("ROLE_USER")));
    }

    @Test
    void authenticatesExistingUserByGoogleIdAndDoesNotReactivate() {
        User existing = User.builder().id(5L).googleId("g").email("e@example.com").username("e")
            .roles(new HashSet<>(Set.of(userRole()))).accountStatus(AccountStatus.DEACTIVATED).build();
        when(userRepository.findByGoogleId("g")).thenReturn(Optional.of(existing));
        when(userRepository.findByIdWithRoles(5L)).thenReturn(Optional.of(existing));

        User result = service().registerOrGetUser("g", "e@example.com", null, null);

        assertEquals(AccountStatus.DEACTIVATED, result.getAccountStatus(),
            "must not silently re-activate deactivated accounts");
        verify(roleRepository, never()).findByName(anyString());
    }

    @Test
    void findsExistingUserByEmailWhenGoogleIdAbsent() {
        User existing = User.builder().id(7L).email("e@example.com").username("e")
            .roles(new HashSet<>(Set.of(userRole()))).accountStatus(AccountStatus.ACTIVE).build();
        when(userRepository.findByGoogleId("new-google")).thenReturn(Optional.empty());
        when(userRepository.findByEmail("e@example.com")).thenReturn(Optional.of(existing));
        when(userRepository.findByIdWithRoles(7L)).thenReturn(Optional.of(existing));
        when(userRepository.save(any(User.class))).thenAnswer(i -> i.getArgument(0));

        User result = service().registerOrGetUser("new-google", "e@example.com", "E", null);
        assertEquals(7L, result.getId());
        assertEquals("new-google", result.getGoogleId());
    }

    @Test
    void generateTokenIncludesUserIdAndRoles() {
        User u = User.builder().id(3L).email("u@e.com").username("u")
            .roles(new HashSet<>(Set.of(userRole(), Role.builder().name("ROLE_ADMIN").build()))).build();
        when(userRepository.findByIdWithRoles(3L)).thenReturn(Optional.of(u));
        when(jwtService.generateToken(eq("u@e.com"), anyList(), eq(3L))).thenReturn("jwt-token");

        String token = service().generateToken(u);
        assertEquals("jwt-token", token);
    }

    @Test
    void logoutRevokesJti() {
        when(jwtService.extractJti("tok")).thenReturn("jti-1");
        when(jwtService.extractExpiration("tok")).thenReturn(new java.util.Date(123456L));
        service().logout("tok");
        verify(tokenBlacklistService).revoke("jti-1", 123456L);
    }

    @Test
    void logoutIgnoresBlankAndMalformed() {
        service().logout(null);
        service().logout(" ");
        service().logout("malformed"); // extractJti will throw -> swallowed
        verify(tokenBlacklistService, never()).revoke(anyString(), anyLong());
    }

    @Test
    void isTokenRevokedChecksBlacklist() {
        when(jwtService.extractJti("tok")).thenReturn("jti-1");
        when(tokenBlacklistService.isRevoked("jti-1")).thenReturn(true);
        assertTrue(service().isTokenRevoked("tok"));
    }

    @Test
    void nullEmailRejected() {
        when(userRepository.findByGoogleId("g")).thenReturn(Optional.empty());
        assertThrows(IllegalStateException.class, () -> service().registerOrGetUser("g", null, null, null));
    }
}

