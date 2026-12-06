package DuelCode_Backend.service;

import DuelCode_Backend.Enum.AccountStatus;
import DuelCode_Backend.model.Role;
import DuelCode_Backend.model.User;
import DuelCode_Backend.repository.RoleRepository;
import DuelCode_Backend.repository.UserRepository;
import DuelCode_Backend.security.JwtService;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * OAuth2 user registration/authentication, JWT generation and logout.
 * Roles are assigned server-side only; user-supplied roles are never trusted.
 */
@Service
@RequiredArgsConstructor
@Transactional
public class AuthService {

    public static final String ROLE_USER = "ROLE_USER";
    public static final String ROLE_ADMIN = "ROLE_ADMIN";

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final JwtService jwtService;
    private final TokenBlacklistService tokenBlacklistService;
    private final org.springframework.security.crypto.password.PasswordEncoder passwordEncoder;

    /**
     * Registers a new user on first Google login, or authenticates an existing
     * account. New users get ROLE_USER. Existing users keep roles + status
     * (a deactivated/suspended account is NOT silently re-activated).
     */
    public User registerOrGetUser(String googleId, String email, String name, String picture) {
        User existing = null;
        if (googleId != null) {
            existing = userRepository.findByGoogleId(googleId).orElse(null);
        }
        if (existing == null && email != null) {
            existing = userRepository.findByEmail(email).orElse(null);
        }

        if (existing != null) {
            boolean changed = false;
            if (googleId != null && !googleId.equals(existing.getGoogleId())) {
                existing.setGoogleId(googleId);
                changed = true;
            }
            if (name != null && !name.equals(existing.getFullName())) {
                existing.setFullName(name);
                changed = true;
            }
            if (picture != null && !picture.equals(existing.getProfilePicture())) {
                existing.setProfilePicture(picture);
                changed = true;
            }
            if (changed) {
                existing = userRepository.save(existing);
            }
            return reloadWithRoles(existing.getId());
        }

        if (email == null || email.isBlank()) {
            throw new IllegalStateException("Google account did not return an email address");
        }

        Role userRole = roleRepository.findByName(ROLE_USER)
            .orElseThrow(() -> new IllegalStateException("Default role ROLE_USER is not seeded"));

        User newUser = User.builder()
            .googleId(googleId)
            .username(generateUniqueUsername(email))
            .fullName(name)
            .email(email)
            .profilePicture(picture)
            .roles(new HashSet<>(Set.of(userRole)))
            .accountStatus(AccountStatus.ACTIVE)
            .build();

        User saved = userRepository.save(newUser);
        return reloadWithRoles(saved.getId());
    }

    /** Generates a JWT for an authenticated user (user id + roles). */
    @Transactional(readOnly = true)
    public String generateToken(User user) {
        User managed = reloadWithRoles(user.getId());
        List<String> roles = managed.getRoles().stream().map(Role::getName).toList();
        return jwtService.generateToken(managed.getEmail(), roles, managed.getId());
    }

    /**
     * Register a new local user with email + bcrypt-hashed password.
     * Role is assigned server-side ONLY (ROLE_USER); never trusted from input.
     */
    public DuelCode_Backend.dto.AuthResponse register(DuelCode_Backend.dto.RegisterRequest request) {
        String email = request.getEmail().trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new DuelCode_Backend.exception.InvalidRequestException("Email is already in use");
        }
        String username = request.getUsername().trim();
        if (userRepository.existsByUsername(username)) {
            throw new DuelCode_Backend.exception.InvalidRequestException("Username is already taken");
        }
        Role userRole = roleRepository.findByName(ROLE_USER)
            .orElseThrow(() -> new IllegalStateException("Default role ROLE_USER is not seeded"));

        User newUser = User.builder()
            .username(username)
            .fullName(request.getFullName())
            .email(email)
            .password(passwordEncoder.encode(request.getPassword())) // bcrypt; never plaintext
            .roles(new HashSet<>(Set.of(userRole)))
            .accountStatus(AccountStatus.ACTIVE)
            .build();

        User saved = reloadWithRoles(userRepository.save(newUser).getId());
        return buildAuthResponse(saved);
    }

    /**
     * Authenticate with email-or-username + password. Verifies bcrypt hash,
     * checks account is active, issues a JWT.
     */
    @Transactional(readOnly = true)
    public DuelCode_Backend.dto.AuthResponse login(DuelCode_Backend.dto.LoginRequest request) {
        String identifier = request.getIdentifier().trim();
        User user = userRepository.findByEmailOrUsername(identifier, identifier)
            .orElseThrow(() -> new org.springframework.security.authentication.BadCredentialsException("Invalid credentials"));
        if (user.getPassword() == null || !passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new org.springframework.security.authentication.BadCredentialsException("Invalid credentials");
        }
        if (user.getAccountStatus() != AccountStatus.ACTIVE) {
            throw new org.springframework.security.authentication.DisabledException("Account is not active");
        }
        User managed = reloadWithRoles(user.getId());
        return buildAuthResponse(managed);
    }

    private DuelCode_Backend.dto.AuthResponse buildAuthResponse(User user) {
        List<String> roles = user.getRoles().stream().map(Role::getName).toList();
        String token = jwtService.generateToken(user.getEmail(), roles, user.getId());
        return DuelCode_Backend.dto.AuthResponse.builder()
            .token(token)
            .tokenType("Bearer")
            .expiresIn(jwtService.getExpirationMs())
            .user(DuelCode_Backend.dto.UserDTO.from(user))
            .build();
    }

    /** Logout / token invalidation: revoke JWT by blacklisting its JTI. */
    public void logout(String token) {
        if (token == null || token.isBlank()) {
            return;
        }
        try {
            String jti = jwtService.extractJti(token);
            long expiresAt = jwtService.extractExpiration(token).getTime();
            tokenBlacklistService.revoke(jti, expiresAt);
        } catch (Exception ignored) {
            // malformed/expired token needs no revocation; logout still succeeds
        }
    }

    public boolean isTokenRevoked(String token) {
        if (token == null || token.isBlank()) {
            return true;
        }
        try {
            return tokenBlacklistService.isRevoked(jwtService.extractJti(token));
        } catch (Exception e) {
            return true;
        }
    }

    private User reloadWithRoles(Long id) {
        return userRepository.findByIdWithRoles(id)
            .orElseThrow(() -> new IllegalStateException("User not found with id: " + id));
    }

    private String generateUniqueUsername(String email) {
        int at = email.indexOf('@');
        String base = (at > 0 ? email.substring(0, at) : email).replaceAll("[^a-zA-Z0-9._-]", "").trim();
        if (base.length() < 3) {
            base = base + "-" + java.util.UUID.randomUUID().toString().substring(0, 8);
        }
        if (base.isBlank()) {
            base = "user" + java.util.UUID.randomUUID().toString().substring(0, 8);
        }
        String candidate = base;
        int suffix = 1;
        while (userRepository.existsByUsername(candidate)) {
            candidate = base + suffix;
            suffix++;
        }
        return candidate;
    }
}
