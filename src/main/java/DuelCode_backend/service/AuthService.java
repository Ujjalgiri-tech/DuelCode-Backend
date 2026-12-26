package DuelCode_backend.service;

import DuelCode_backend.Enum.AccountStatus;
import DuelCode_backend.dto.AuthResponse;
import DuelCode_backend.dto.ChangePasswordRequest;
import DuelCode_backend.dto.FirstLoginChangePasswordRequest;
import DuelCode_backend.dto.LoginRequest;
import DuelCode_backend.dto.OtpDeliveryDTO;
import DuelCode_backend.dto.OtpVerifyRequest;
import DuelCode_backend.dto.ResetPasswordRequest;
import DuelCode_backend.dto.RegisterRequest;
import DuelCode_backend.dto.UserDTO;
import DuelCode_backend.exception.ConflictException;
import DuelCode_backend.exception.InvalidRequestException;
import DuelCode_backend.model.EmailVerification;
import DuelCode_backend.model.Role;
import DuelCode_backend.model.User;
import DuelCode_backend.repository.RoleRepository;
import DuelCode_backend.repository.UserRepository;
import DuelCode_backend.security.JwtService;
import DuelCode_backend.security.SecurityContextProvider;
import DuelCode_backend.validation.PasswordPolicy;
import DuelCode_backend.validation.UsernamePolicy;
import jakarta.validation.ConstraintViolationException;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.authentication.BadCredentialsException;
import org.springframework.security.authentication.DisabledException;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * OAuth2 user registration/authentication, JWT generation and logout.
 * Roles are assigned server-side only; user-supplied roles are never trusted.
 *
 * <p>Email/password registration now creates an unverified account and sends an
 * OTP. The account can only authenticate after OTP verification.
 * Google OAuth2 users are auto-verified (Google attests the email).
 */
@Service
@RequiredArgsConstructor
// InvalidRequestException is a business rejection (bad OTP, cooldown, ...).
// It must NOT roll back earlier writes in the same transaction — otherwise the
// OTP attempts counter would be lost on every wrong guess and the
// MAX_ATTEMPTS brute-force limit would never persist.
@Transactional(noRollbackFor = InvalidRequestException.class)
public class AuthService {

    public static final String ROLE_USER = "ROLE_USER";
    public static final String ROLE_ADMIN = "ROLE_ADMIN";

    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final JwtService jwtService;
    private final TokenBlacklistService tokenBlacklistService;
    private final PasswordEncoder passwordEncoder;
    private final EmailVerificationService emailVerificationService;
    private final EmailService emailService;

    private final SecurityContextProvider securityContextProvider;
    private final EmailValidationService emailValidationService;

    @Value("${admin.bootstrap.enabled:true}")
    private boolean adminBootstrapEnabled;

    @Value("${admin.bootstrap.email:}")
    private String adminBootstrapEmail;

    @Value("${admin.bootstrap.password:}")
    private String adminBootstrapPassword;

    @Value("${bipin.email:}")
    private String bipinEmail;

    @Value("${bipin.password:}")
    private String bipinPassword;

    /**
     * Registers a new user on first Google login, or authenticates an existing
     * account. New users get ROLE_USER and are auto-verified (Google attests email).
     * Existing users keep roles + status (a deactivated/suspended account is NOT silently re-activated).
     * Never assigns ADMIN via Google login.
     */
    public User registerOrGetUser(String googleId, String email, String name, String picture) {
        // One normalized email identity across password registration and Google OAuth.
        String normalizedEmail = email == null ? null : email.trim().toLowerCase(Locale.ROOT);
        User existing = null;
        if (googleId != null) {
            existing = userRepository.findByGoogleId(googleId).orElse(null);
        }
        if (existing == null && normalizedEmail != null) {
            existing = userRepository.findByEmail(normalizedEmail).orElse(null);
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
            // Google-attested email is always considered verified
            if (!existing.isEmailVerified()) {
                existing.setEmailVerified(true);
                changed = true;
            }
            // Never silently re-activate a deactivated/suspended account
            if (changed) {
                existing = userRepository.save(existing);
            }
            return reloadWithRoles(existing.getId());
        }

        if (normalizedEmail == null || normalizedEmail.isBlank()) {
            throw new IllegalStateException("Google account did not return an email address");
        }

        Role userRole = roleRepository.findByName(ROLE_USER)
            .orElseThrow(() -> new IllegalStateException("Default role ROLE_USER is not seeded"));

        User newUser = User.builder()
            .googleId(googleId)
            .username(generateUniqueUsername(normalizedEmail))
            .fullName(name)
            .email(normalizedEmail)
            .profilePicture(picture)
            .roles(new HashSet<>(Set.of(userRole)))
            .accountStatus(AccountStatus.ACTIVE)
            .emailVerified(true) // Google attests the email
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
     * Register a new local user with email + password.
     * Creates an UNVERIFIED account and sends an OTP via EmailVerificationService.
     * No JWT is returned; the user must verify the OTP first.
     * Role is assigned server-side ONLY (ROLE_USER); never trusted from input.
     * Never creates ADMIN accounts through registration.
     */
    public void register(RegisterRequest request) {
        // Authoritative validation (DTO annotations also enforce these on the controller path).
        String email = emailValidationService.validateForRegistration(request.getEmail());
        String fullName = request.getFullName() == null ? "" : request.getFullName().trim();
        if (!UsernamePolicy.isValidFullName(fullName)) {
            throw new InvalidRequestException(UsernamePolicy.FULL_NAME_MESSAGE);
        }
        String rawUsername = request.getUsername() == null ? "" : request.getUsername().trim();
        if (!rawUsername.isEmpty() && !UsernamePolicy.isValidUsername(rawUsername)) {
            throw InvalidRequestException.field("username", UsernamePolicy.USERNAME_MESSAGE, "INVALID_USERNAME");
        }
        validateNewPassword(request.getPassword(), "password");
        Optional<User> existingOpt = userRepository.findByEmail(email);
        if (existingOpt.isPresent() && existingOpt.get().isEmailVerified()) {
            throw ConflictException.field("email", "An account with this email already exists. Try signing in instead.", "EMAIL_ALREADY_EXISTS");
        }
        if (existingOpt.isPresent() && existingOpt.get().getGoogleId() != null) {
            throw ConflictException.field("email", "This email is already registered with Google. Please sign in with Google instead.", "EMAIL_ALREADY_EXISTS");
        }
        User saved;
        if (existingOpt.isPresent()) {
            // Pending registration continuation: reuse the same row (no duplicate user).
            User pending = existingOpt.get();
            if (!rawUsername.isEmpty() && !rawUsername.equalsIgnoreCase(pending.getUsername())
                    && userRepository.existsByUsernameIgnoreCase(rawUsername)) {
                throw ConflictException.field("username", "This username is already taken. Choose another one.", "USERNAME_ALREADY_TAKEN");
            }
            pending.setFullName(fullName);
            if (!rawUsername.isEmpty()) {
                pending.setUsername(rawUsername);
            } else if (pending.getUsername() == null || pending.getUsername().isBlank()) {
                pending.setUsername(generateUniqueUsername(email));
            }
            pending.setPassword(passwordEncoder.encode(request.getPassword()));
            pending.setEmailVerified(false);
            saved = userRepository.save(pending);
        } else {
            if (userRepository.existsByEmail(email)) {
                throw ConflictException.field("email", "An account with this email already exists. Try signing in instead.", "EMAIL_ALREADY_EXISTS");
            }
            String username;
            if (rawUsername.isEmpty()) {
                username = generateUniqueUsername(email);
            } else {
                if (userRepository.existsByUsernameIgnoreCase(rawUsername)) {
                    throw ConflictException.field("username", "This username is already taken. Choose another one.", "USERNAME_ALREADY_TAKEN");
                }
                username = rawUsername;
            }
            Role userRole = roleRepository.findByName(ROLE_USER)
                .orElseThrow(() -> new IllegalStateException("Default role ROLE_USER is not seeded"));
            User newUser = User.builder()
                .username(username)
                .fullName(fullName)
                .email(email)
                .password(passwordEncoder.encode(request.getPassword()))
                .roles(new HashSet<>(Set.of(userRole)))
                .accountStatus(AccountStatus.ACTIVE)
                .emailVerified(false)
                .build();
            saved = userRepository.save(newUser);
        }

        String otp = emailVerificationService.generateOtp();
        String otpHash = passwordEncoder.encode(otp);
        LocalDateTime expiresAt = LocalDateTime.now().plusMinutes(5);
        emailVerificationService.createOtpForUser(saved.getId(), email, EmailVerification.Purpose.REGISTRATION, otpHash, expiresAt);
        emailVerificationService.markDevOtp(email, EmailVerification.Purpose.REGISTRATION, otp);
        // Synchronous: if delivery fails, the exception rolls back this registration.
        emailService.sendOtp(email, otp, "registration", expiresAt);
    }

    /**
     * Completes OTP-based registration. Verifies the OTP, marks the email as
     * verified, activates the account, and returns a JWT.
     */
    public AuthResponse completeRegistrationOtp(OtpVerifyRequest request) {
        String email = request.getEmail().trim().toLowerCase();
        String otp = request.getOtp();

        User user = emailVerificationService.verifyRegistrationOtp(email, otp);
        return buildAuthResponse(user);
    }

    /**
     * Authenticate with email-or-username + password.
     * Requires the account to be active AND email-verified. Issues a JWT.
     */
    @Transactional(readOnly = true)
    public AuthResponse login(LoginRequest request) {
        String identifier = request.getIdentifier().trim();
        if (identifier.contains("@")) {
            identifier = identifier.toLowerCase(Locale.ROOT);
        }
        User user = userRepository.findByEmailOrUsername(identifier, identifier)
            .orElseThrow(() -> new BadCredentialsException("Invalid credentials"));
        if (user.getPassword() == null || !passwordEncoder.matches(request.getPassword(), user.getPassword())) {
            throw new BadCredentialsException("Invalid credentials");
        }
        if (user.getAccountStatus() != AccountStatus.ACTIVE) {
            throw new DisabledException("Account is not active");
        }
        if (!user.isEmailVerified()) {
            throw new DisabledException("Email is not verified. Please verify your email before logging in.");
        }
        if (user.isMustChangePassword()) {
            throw new DisabledException("You must change your password before continuing.");
        }
        User managed = reloadWithRoles(user.getId());
        return buildAuthResponse(managed);
    }

    /**
     * Step 1 of email OTP login: sends an OTP to the user's registered email.
     * The account must exist, be active, and be email-verified.
     */
    public void requestLoginOtp(String email) {
        emailVerificationService.createLoginOtp(email);
    }

    /**
     * Step 2 of email OTP login: verifies the OTP and returns a JWT.
     * Consumes the OTP record. Accounts flagged mustChangePassword are
     * rejected here too, so OTP login cannot bypass the forced rotation.
     */
    public AuthResponse verifyLoginOtp(String email, String otp) {
        User user = emailVerificationService.verifyLoginOtp(email, otp);
        if (user.isMustChangePassword()) {
            throw new DisabledException("You must change your password before continuing.");
        }
        return buildAuthResponse(user);
    }

    /**
     * Resend an OTP for registration or login (respects cooldown).
     */
    public OtpDeliveryDTO resendOtp(String email, String purpose) {
        if (purpose == null || purpose.isBlank()) {
            throw new InvalidRequestException("OTP purpose is required");
        }
        EmailVerification.Purpose p;
        try {
            p = EmailVerification.Purpose.valueOf(purpose.trim().toUpperCase());
        } catch (IllegalArgumentException ex) {
            throw new InvalidRequestException("Unsupported OTP purpose");
        }
        if (p == EmailVerification.Purpose.EMAIL_CHANGE) {
            throw new InvalidRequestException("Email change codes must be requested from account settings.");
        }
        return emailVerificationService.resendOtp(email, p);
    }

    /**
     * Change the authenticated user's password. Requires current password.
     */
    @Transactional
    public AuthResponse changePassword(String email, ChangePasswordRequest request) {
        if (!request.getNewPassword().equals(request.getConfirmNewPassword())) {
            throw new InvalidRequestException("New password and confirmation do not match");
        }
        validateNewPassword(request.getNewPassword(), "newPassword");
        User user = userRepository.findByEmail(email)
            .orElseThrow(() -> new InvalidRequestException("User not found"));
        if (user.getPassword() == null || !passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
            throw InvalidRequestException.field("currentPassword", "Current password is incorrect.", "INVALID_CURRENT_PASSWORD");
        }
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        user.setPasswordChangedAt(LocalDateTime.now());
        user.setMustChangePassword(false);
        userRepository.save(user);
        return buildAuthResponse(user);
    }

    /**
     * Force password change for accounts that must change password (e.g. admin
     * bootstrap) before their first login. Requires the CURRENT password — the
     * endpoint is public because such accounts cannot obtain a JWT yet.
     * On success clears the flag and issues a JWT.
     */
    @Transactional
    public AuthResponse changePasswordOnFirstLogin(FirstLoginChangePasswordRequest request) {
        if (!request.getNewPassword().equals(request.getConfirmNewPassword())) {
            throw new InvalidRequestException("New password and confirmation do not match");
        }
        validateNewPassword(request.getNewPassword(), "newPassword");
        String identifier = request.getIdentifier().trim();
        if (identifier.contains("@")) {
            identifier = identifier.toLowerCase(Locale.ROOT);
        }
        User user = userRepository.findByEmailOrUsername(identifier, identifier)
            .orElseThrow(() -> new InvalidRequestException("User not found"));
        if (!user.isMustChangePassword()) {
            throw new InvalidRequestException("Password change is not required for this account");
        }
        if (user.getPassword() == null || !passwordEncoder.matches(request.getCurrentPassword(), user.getPassword())) {
            throw InvalidRequestException.field("currentPassword", "Current password is incorrect.", "INVALID_CURRENT_PASSWORD");
        }
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        user.setPasswordChangedAt(LocalDateTime.now());
        user.setMustChangePassword(false);
        userRepository.save(user);
        return buildAuthResponse(user);
    }

    /**
     * Start an email OTP password reset. Always succeeds from the caller's
     * point of view (no account enumeration); an OTP is sent only when an
     * active account exists for the email.
     */
    public OtpDeliveryDTO requestPasswordReset(String email) {
        if (email == null || email.isBlank()) {
            throw new InvalidRequestException("Email is required");
        }
        return emailVerificationService.createPasswordResetOtp(email);
    }

    /** Public delivery status for an opaque OTP request id (no OTP or account data). */
    public OtpDeliveryDTO getOtpDeliveryStatus(String requestId) {
        if (requestId == null || requestId.isBlank()) {
            throw new InvalidRequestException("Delivery request id is required");
        }
        return emailVerificationService.getOtpDeliveryStatus(requestId);
    }

    /**
     * Complete a password reset: verify the emailed OTP, hash and store the
     * new password, clear mustChangePassword, consume the OTP. Does not issue
     * a JWT; the user signs in normally afterwards.
     */
    @Transactional(noRollbackFor = InvalidRequestException.class)
    public void resetPassword(ResetPasswordRequest request) {
        if (!request.getNewPassword().equals(request.getConfirmNewPassword())) {
            throw new InvalidRequestException("New password and confirmation do not match");
        }
        validateNewPassword(request.getNewPassword(), "newPassword");
        User user = emailVerificationService.verifyPasswordResetOtp(request.getEmail(), request.getOtp());
        user.setPassword(passwordEncoder.encode(request.getNewPassword()));
        user.setPasswordChangedAt(LocalDateTime.now());
        user.setMustChangePassword(false);
        userRepository.save(user);
    }

    /**
     * Exchange a validated, single-use OAuth2 handoff JWT for the current
     * user's AuthResponse. The same JWT is returned (never a re-issued one).
     */
    @Transactional(readOnly = true)
    public AuthResponse authenticateOAuth2HandoffToken(String jwt) {
        if (jwt == null || jwt.isBlank() || !jwtService.isTokenValid(jwt) || isTokenRevoked(jwt)) {
            throw new InvalidRequestException("Invalid or expired sign-in code");
        }
        String email = jwtService.extractUsername(jwt);
        User user = userRepository.findByEmailWithRoles(email)
            .orElseThrow(() -> new InvalidRequestException("Invalid or expired sign-in code"));
        if (!user.isActive()) {
            throw new DisabledException("Account is not active");
        }
        return AuthResponse.builder()
            .token(jwt)
            .tokenType("Bearer")
            .expiresIn(jwtService.getExpirationMs())
            .user(UserDTO.from(user))
            .build();
    }

    /**
     * Refresh an access token. Currently re-issues a new access token from the
     * provided refresh token value (treated as the access token for simplicity;
     * refresh-token rotation can be added later).
     */
    @Transactional(readOnly = true)
    public AuthResponse refresh(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            throw new BadCredentialsException("Refresh token is required");
        }
        String email = jwtService.extractUsername(refreshToken);
        User user = userRepository.findByEmail(email)
            .orElseThrow(() -> new BadCredentialsException("Invalid refresh token"));
        if (!jwtService.isTokenValid(refreshToken)) {
            throw new BadCredentialsException("Refresh token is expired or invalid");
        }
        return buildAuthResponse(user);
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

    /**
     * Ensure the configured admin account exists with ADMIN authority and valid
     * credentials. Safe initialization: an existing password hash is kept when
     * it already matches the configured env password; otherwise it is synced to
     * the configured env password so admin login works with .env. Never logs
     * credentials and never stores plaintext.
     */
    public void bootstrapAdminIfMissing() {
        if (!adminBootstrapEnabled) {
            return;
        }
        String email = adminBootstrapEmail == null ? "" : adminBootstrapEmail.trim().toLowerCase(Locale.ROOT);
        String password = adminBootstrapPassword == null ? "" : adminBootstrapPassword.trim();
        if (email.isBlank() || password.isBlank()) {
            logAdminBootstrapSkipped("missing ADMIN_EMAIL or ADMIN_BOOTSTRAP_PASSWORD");
            return;
        }
        Role adminRole = roleRepository.findByName(ROLE_ADMIN)
            .orElseThrow(() -> new IllegalStateException("Default role ROLE_ADMIN is not seeded"));

        Optional<User> existingOpt = userRepository.findByEmailWithRoles(email);
        if (existingOpt.isPresent()) {
            User admin = existingOpt.get();
            boolean changed = false;
            if (admin.getRoles() == null) admin.setRoles(new HashSet<>());
            if (admin.getRoles().stream().noneMatch(r -> ROLE_ADMIN.equals(r.getName()))) {
                admin.getRoles().add(adminRole);
                changed = true;
            }
            if (admin.getAccountStatus() != AccountStatus.ACTIVE) {
                admin.setAccountStatus(AccountStatus.ACTIVE);
                changed = true;
            }
            if (!admin.isEmailVerified()) {
                admin.setEmailVerified(true);
                changed = true;
            }
            if (admin.getUsername() == null || admin.getUsername().isBlank()) {
                admin.setUsername("admin");
                changed = true;
            }
            if (admin.getFullName() == null || admin.getFullName().isBlank()) {
                admin.setFullName("Administrator");
                changed = true;
            }
            boolean passwordMatches = admin.getPassword() != null
                && passwordEncoder.matches(password, admin.getPassword());
            if (!passwordMatches) {
                admin.setPassword(passwordEncoder.encode(password));
                admin.setPasswordChangedAt(LocalDateTime.now());
                admin.setMustChangePassword(false);
                changed = true;
            } else if (admin.isMustChangePassword()) {
                admin.setMustChangePassword(false);
                changed = true;
            }
            if (changed) {
                userRepository.save(admin);
                logAdminBootstrapSkipped("admin account synchronized with configured environment credentials");
            }
            return;
        }

        User admin = User.builder()
            .username("admin")
            .fullName("Administrator")
            .email(email)
            .password(passwordEncoder.encode(password)) // bcrypt; never plaintext
            .roles(new HashSet<>(Set.of(adminRole)))
            .accountStatus(AccountStatus.ACTIVE)
            .emailVerified(true)
            .mustChangePassword(false)
            .build();
        userRepository.save(admin);
        logAdminBootstrapSkipped("admin account created from configured environment credentials");
    }

    /** Bootstrap the Bipin normal user if configured (dev only). */
    public void bootstrapBipinIfMissing() {
        String email = bipinEmail;
        if (email == null || email.isBlank()) {
            logAdminBootstrapSkipped("BIPIN_EMAIL not configured; skipping Bipin account creation");
            return;
        }
        email = email.trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            logAdminBootstrapSkipped("Bipin account already exists: " + email);
            return;
        }
        Role userRole = roleRepository.findByName(ROLE_USER)
            .orElseThrow(() -> new IllegalStateException("Default role ROLE_USER is not seeded"));

        String password = bipinPassword;
        if (password == null || password.isBlank()) {
            password = "DuelCodeBipin@" + java.util.UUID.randomUUID().toString().substring(0, 8);
        }

        User bipin = User.builder()
            .username("bipin")
            .fullName("Bipin")
            .email(email)
            .password(passwordEncoder.encode(password))
            .roles(new HashSet<>(Set.of(userRole)))
            .accountStatus(AccountStatus.ACTIVE)
            .emailVerified(true)
            .build();
        userRepository.save(bipin);
        logAdminBootstrapSkipped("Bipin account created: " + email);
    }

    /** Builds a fresh JWT + user DTO for an already verified/updated user. */
    public AuthResponse buildAuthResponseForUser(User user) {
        return buildAuthResponse(user);
    }

    private AuthResponse buildAuthResponse(User user) {
        List<String> roles = user.getRoles().stream().map(Role::getName).toList();
        String token = jwtService.generateToken(user.getEmail(), roles, user.getId());
        return AuthResponse.builder()
            .token(token)
            .tokenType("Bearer")
            .expiresIn(jwtService.getExpirationMs())
            .user(UserDTO.from(user))
            .build();
    }

    private User reloadWithRoles(Long id) {
        return userRepository.findByIdWithRoles(id)
            .orElseThrow(() -> new IllegalStateException("User not found with id: " + id));
    }

    /** Letters-only username, 1-10 chars, unique (uses letter suffixes, never digits). */
    private String generateUniqueUsername(String email) {
        String base = UsernamePolicy.baseFromEmail(email);
        if (!userRepository.existsByUsernameIgnoreCase(base)) {
            return base;
        }
        for (char a = 'a'; a <= 'z'; a++) {
            for (char b = 'a'; b <= 'z'; b++) {
                String candidate = base + a + b;
                if (candidate.length() <= 10 && !userRepository.existsByUsernameIgnoreCase(candidate)) {
                    return candidate;
                }
            }
        }
        for (int i = 0; i < 100; i++) {
            String candidate = UsernamePolicy.randomLetters(10);
            if (!userRepository.existsByUsernameIgnoreCase(candidate)) {
                return candidate;
            }
        }
        throw new IllegalStateException("Could not generate a unique username");
    }

    private void validateNewPassword(String password, String field) {
        String firstError = PasswordPolicy.firstError(password);
        if (firstError != null) {
            throw InvalidRequestException.field(field, firstError, "PASSWORD_POLICY");
        }
    }

    private void logAdminBootstrapSkipped(String reason) {
        System.out.println("[DUELCODE BOOTSTRAP] " + reason);
    }
}
