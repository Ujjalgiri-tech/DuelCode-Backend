package DuelCode_backend.service;

import DuelCode_backend.Enum.AccountStatus;
import DuelCode_backend.dto.AuthResponse;
import DuelCode_backend.dto.FirstLoginChangePasswordRequest;
import DuelCode_backend.dto.LoginRequest;
import DuelCode_backend.dto.RegisterRequest;
import DuelCode_backend.exception.InvalidRequestException;
import DuelCode_backend.model.Role;
import DuelCode_backend.model.User;
import DuelCode_backend.repository.RoleRepository;
import DuelCode_backend.repository.UserRepository;
import DuelCode_backend.security.JwtService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import DuelCode_backend.security.SecurityContextProvider;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;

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
    @Mock EmailVerificationService emailVerificationService;
    @Mock EmailService emailService;
    @Mock SecurityContextProvider securityContextProvider;
    @Mock EmailValidationService emailValidationService;

    private AuthService service() {
        return new AuthService(
            userRepository, roleRepository, jwtService, tokenBlacklistService,
            passwordEncoder, emailVerificationService, emailService, securityContextProvider, emailValidationService);
    }

    private Role userRole() {
        return Role.builder().id(1L).name("ROLE_USER").build();
    }

    @Test
    void registersNewUserWithRoleUserOnFirstLogin() {
        when(userRepository.findByGoogleId("google-123")).thenReturn(Optional.empty());
        when(userRepository.findByEmail("new@example.com")).thenReturn(Optional.empty());
        when(roleRepository.findByName("ROLE_USER")).thenReturn(Optional.of(userRole()));
        when(userRepository.existsByUsernameIgnoreCase(anyString())).thenReturn(false);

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
        when(userRepository.save(any(User.class))).thenAnswer(i -> i.getArgument(0));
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

    @Test
    void registerWithoutUsernameDerivesUniqueOneAndSendsOtp() {
        RegisterRequest req = new RegisterRequest();
        req.setFullName("Jane Doe");
        req.setEmail("Jane@Example.com"); // normalized to lowercase by the service
        req.setPassword("Secret@123");
        // username intentionally omitted (email-only registration contract)

        when(emailValidationService.validateForRegistration("Jane@Example.com")).thenReturn("jane@example.com");
        when(userRepository.existsByEmail("jane@example.com")).thenReturn(false);
        when(userRepository.existsByUsernameIgnoreCase(anyString())).thenReturn(false);
        when(roleRepository.findByName("ROLE_USER")).thenReturn(Optional.of(userRole()));
        when(userRepository.save(any(User.class))).thenAnswer(i -> {
            User u = i.getArgument(0);
            u.setId(42L);
            return u;
        });
        when(passwordEncoder.encode(anyString())).thenReturn("$2a$hashed");
        when(emailVerificationService.generateOtp()).thenReturn("123456");

        service().register(req);

        verify(userRepository).save(argThat(u ->
            u.getUsername() != null && u.getUsername().matches("^[A-Za-z]{1,10}$")
                && !u.isEmailVerified()
                && u.getRoles().stream().anyMatch(r -> r.getName().equals("ROLE_USER"))));
        verify(emailVerificationService).createOtpForUser(eq(42L), eq("jane@example.com"),
            eq(DuelCode_backend.model.EmailVerification.Purpose.REGISTRATION), eq("$2a$hashed"), any());
        verify(emailService).sendOtp(eq("jane@example.com"), eq("123456"), eq("registration"), any());
    }

    // ---------- must-change-password (admin bootstrap) flow ----------

    private User mustChangeAdmin() {
        return User.builder().id(1L).username("admin").fullName("Administrator")
            .email("admin@gmail.com").password("$2a$adminhash")
            .roles(new HashSet<>(Set.of(userRole())))
            .accountStatus(AccountStatus.ACTIVE)
            .emailVerified(true)
            .mustChangePassword(true)
            .build();
    }

    private FirstLoginChangePasswordRequest firstLoginRequest(String current, String next, String confirm) {
        FirstLoginChangePasswordRequest req = new FirstLoginChangePasswordRequest();
        req.setIdentifier("admin@gmail.com");
        req.setCurrentPassword(current);
        req.setNewPassword(next);
        req.setConfirmNewPassword(confirm);
        return req;
    }

    @Test
    void passwordLoginBlockedUntilPasswordChanged() {
        User admin = mustChangeAdmin();
        when(userRepository.findByEmailOrUsername("admin@gmail.com", "admin@gmail.com"))
            .thenReturn(Optional.of(admin));
        when(passwordEncoder.matches("admin@123", "$2a$adminhash")).thenReturn(true);

        LoginRequest login = new LoginRequest();
        login.setIdentifier("admin@gmail.com");
        login.setPassword("admin@123");

        assertThrows(DisabledException.class, () -> service().login(login),
            "mustChangePassword accounts must not receive a JWT from password login");
        verify(jwtService, never()).generateToken(anyString(), anyList(), anyLong());
    }

    @Test
    void otpLoginBlockedUntilPasswordChanged() {
        when(emailVerificationService.verifyLoginOtp("admin@gmail.com", "123456"))
            .thenReturn(mustChangeAdmin());

        assertThrows(DisabledException.class,
            () -> service().verifyLoginOtp("admin@gmail.com", "123456"),
            "OTP login must not bypass the forced password rotation");
        verify(jwtService, never()).generateToken(anyString(), anyList(), anyLong());
    }

    @Test
    void firstLoginPasswordChangeRotatesPasswordAndIssuesJwt() {
        User admin = mustChangeAdmin();
        when(userRepository.findByEmailOrUsername("admin@gmail.com", "admin@gmail.com"))
            .thenReturn(Optional.of(admin));
        when(passwordEncoder.matches("admin@123", "$2a$adminhash")).thenReturn(true);
        when(passwordEncoder.encode("BrandNew@1")).thenReturn("$2a$newhash");
        when(userRepository.save(any(User.class))).thenAnswer(i -> i.getArgument(0));
        when(jwtService.generateToken(eq("admin@gmail.com"), anyList(), eq(1L))).thenReturn("fresh-jwt");
        when(jwtService.getExpirationMs()).thenReturn(900000L);

        AuthResponse res = service().changePasswordOnFirstLogin(
            firstLoginRequest("admin@123", "BrandNew@1", "BrandNew@1"));

        assertEquals("fresh-jwt", res.getToken());
        assertFalse(admin.isMustChangePassword(), "flag must be cleared after rotation");
        assertNotNull(admin.getPasswordChangedAt());
        assertNotEquals("$2a$adminhash", admin.getPassword(), "password must be re-hashed");
        verify(userRepository).save(argThat(u -> !u.isMustChangePassword()));
    }

    @Test
    void firstLoginPasswordChangeRejectsWrongCurrentPassword() {
        User admin = mustChangeAdmin();
        when(userRepository.findByEmailOrUsername("admin@gmail.com", "admin@gmail.com"))
            .thenReturn(Optional.of(admin));
        when(passwordEncoder.matches("wrong-password", "$2a$adminhash")).thenReturn(false);

        InvalidRequestException ex = assertThrows(InvalidRequestException.class, () -> service().changePasswordOnFirstLogin(
            firstLoginRequest("wrong-password", "BrandNew@1", "BrandNew@1")),
            "rotation must require the current password");
        assertEquals("currentPassword", ex.getField());
        assertEquals("INVALID_CURRENT_PASSWORD", ex.getErrorCode());
        verify(userRepository, never()).save(any(User.class));
        assertTrue(admin.isMustChangePassword(), "flag must stay set on failure");
    }

    @Test
    void firstLoginPasswordChangeRejectedWhenNotRequired() {
        User user = User.builder().id(2L).username("u").email("u@example.com")
            .password("$2a$hash").roles(new HashSet<>(Set.of(userRole())))
            .accountStatus(AccountStatus.ACTIVE).emailVerified(true).mustChangePassword(false).build();
        when(userRepository.findByEmailOrUsername("u@example.com", "u@example.com"))
            .thenReturn(Optional.of(user));

        FirstLoginChangePasswordRequest req = new FirstLoginChangePasswordRequest();
        req.setIdentifier("u@example.com");
        req.setCurrentPassword("whatever");
        req.setNewPassword("BrandNew@1");
        req.setConfirmNewPassword("BrandNew@1");

        assertThrows(InvalidRequestException.class,
            () -> service().changePasswordOnFirstLogin(req),
            "accounts that do not need rotation must not use this endpoint");
        verify(userRepository, never()).save(any(User.class));
    }

    @Test
    void firstLoginPasswordChangeRejectsMismatchedConfirmation() {
        assertThrows(InvalidRequestException.class,
            () -> service().changePasswordOnFirstLogin(
                firstLoginRequest("admin@123", "BrandNew@1", "Different@1")),
            "mismatched confirmation must fail before any lookup");
        verify(userRepository, never()).findByEmailOrUsername(anyString(), anyString());
    }
}
