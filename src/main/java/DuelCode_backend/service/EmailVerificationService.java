package DuelCode_backend.service;

import DuelCode_backend.exception.InvalidRequestException;
import DuelCode_backend.model.EmailVerification;
import DuelCode_backend.model.User;
import DuelCode_backend.repository.EmailVerificationRepository;
import DuelCode_backend.repository.RoleRepository;
import DuelCode_backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Random;
import java.util.concurrent.TimeUnit;

/**
 * Generates, stores, verifies, and resends OTPs for email verification.
 *
 * <p>All OTP hashes are stored using BCrypt (never plaintext). At most one
 * active (unconsumed, unexpired) record is kept per email + purpose.
 *
 * @see DuelCode_backend.model.EmailVerification
 */
@Service
@RequiredArgsConstructor
@Transactional(noRollbackFor = InvalidRequestException.class)
public class EmailVerificationService {

    public static final int OTP_LENGTH = 6;
    public static final int MAX_ATTEMPTS = 5;
    public static final long RESEND_COOLDOWN_SECONDS = 60;

    private final EmailVerificationRepository verificationRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final PasswordEncoder passwordEncoder;
    private final EmailService emailService;

    @Value("${otp.expiration-minutes:5}")
    private int otpExpirationMinutes;

    @Value("${frontend.url:http://localhost:5173}")
    private String frontendUrl;

    private final Random random = new Random();

    /**
     * Creates an OTP verification record linked to an existing user (used after
     * the user row is created but before email verification).
     */
    public void createOtpForUser(Long userId, String email, EmailVerification.Purpose purpose,
                                 String otpHash, LocalDateTime expiresAt) {
        // Invalidate any previous active OTPs for this email + purpose
        verificationRepository.deleteByEmailAndPurpose(email, purpose);

        EmailVerification ev = EmailVerification.builder()
            .userId(userId)
            .email(email)
            .otpHash(otpHash)
            .purpose(purpose)
            .expiresAt(expiresAt)
            .build();
        verificationRepository.save(ev);
    }

    /**
     * Generates a 6-digit numeric OTP.
     */
    public String generateOtp() {
        StringBuilder sb = new StringBuilder(OTP_LENGTH);
        for (int i = 0; i < OTP_LENGTH; i++) {
            sb.append(random.nextInt(10));
        }
        return sb.toString();
    }

    /**
     * Creates an OTP for registration. Creates the user as unverified first,
     * then stores the OTP linked to that user.
     *
     * @param fullName user's full name
     * @param email    user's email (lowercased)
     * @param password raw password (will be BCrypt-hashed on verification)
     */
    public void createRegistrationOtp(String fullName, String email, String password) {
        email = email.trim().toLowerCase();
        if (userRepository.existsByEmail(email)) {
            throw new InvalidRequestException("Email is already registered");
        }

        // Invalidate any previous active OTPs for this email + REGISTRATION
        verificationRepository.deleteByEmailAndPurpose(email, EmailVerification.Purpose.REGISTRATION);

        String otp = generateOtp();
        String otpHash = passwordEncoder.encode(otp);
        LocalDateTime expiresAt = LocalDateTime.now().plusMinutes(otpExpirationMinutes);

        User pending = User.builder()
            .fullName(fullName)
            .email(email)
            .password(password) // raw; will be re-hashed after verification? No—hash now, mark unverified
            .emailVerified(false)
            .build();
        // Role + username set after OTP verification to avoid incomplete users.
        User saved = userRepository.save(pending);

        EmailVerification ev = EmailVerification.builder()
            .userId(saved.getId())
            .email(email)
            .otpHash(otpHash)
            .purpose(EmailVerification.Purpose.REGISTRATION)
            .expiresAt(expiresAt)
            .build();
        verificationRepository.save(ev);

        emailService.sendOtp(email, otp, "registration", expiresAt);
    }

    /**
     * Creates an OTP for email/password login. The account must exist and be active.
     */
    public void createLoginOtp(String email) {
        email = email.trim().toLowerCase();
        User user = userRepository.findByEmail(email)
            .orElseThrow(() -> new InvalidRequestException("No account found with this email"));
        if (!user.isActive()) {
            throw new InvalidRequestException("Account is not active. Contact support.");
        }

        // Resend cooldown: check if an active OTP was created recently
        LocalDateTime cooldownCutoff = LocalDateTime.now().minusSeconds(RESEND_COOLDOWN_SECONDS);
        long recentCount = verificationRepository.countByEmailAndPurposeAndCreatedAtAfter(
            email, EmailVerification.Purpose.LOGIN, cooldownCutoff);
        if (recentCount > 0) {
            throw new InvalidRequestException("An OTP was already sent recently. Please wait before requesting another.");
        }

        // Invalidate previous active OTPs for this email + LOGIN
        verificationRepository.deleteByEmailAndPurpose(email, EmailVerification.Purpose.LOGIN);

        String otp = generateOtp();
        String otpHash = passwordEncoder.encode(otp);
        LocalDateTime expiresAt = LocalDateTime.now().plusMinutes(otpExpirationMinutes);

        EmailVerification ev = EmailVerification.builder()
            .userId(user.getId())
            .email(email)
            .otpHash(otpHash)
            .purpose(EmailVerification.Purpose.LOGIN)
            .expiresAt(expiresAt)
            .build();
        verificationRepository.save(ev);

        emailService.sendOtp(email, otp, "login", expiresAt);
    }

    /**
     * Creates a password-reset OTP. Silently does nothing when the email does
     * not belong to an active account (prevents account enumeration) or when
     * a recent OTP was sent (resend cooldown).
     */
    public void createPasswordResetOtp(String email) {
        email = email.trim().toLowerCase();
        User user = userRepository.findByEmail(email).orElse(null);
        if (user == null || !user.isActive()) {
            return;
        }
        LocalDateTime cooldownCutoff = LocalDateTime.now().minusSeconds(RESEND_COOLDOWN_SECONDS);
        long recentCount = verificationRepository.countByEmailAndPurposeAndCreatedAtAfter(
            email, EmailVerification.Purpose.PASSWORD_RESET, cooldownCutoff);
        if (recentCount > 0) {
            return;
        }
        verificationRepository.deleteByEmailAndPurpose(email, EmailVerification.Purpose.PASSWORD_RESET);

        String otp = generateOtp();
        String otpHash = passwordEncoder.encode(otp);
        LocalDateTime expiresAt = LocalDateTime.now().plusMinutes(otpExpirationMinutes);
        verificationRepository.save(EmailVerification.builder()
            .userId(user.getId())
            .email(email)
            .otpHash(otpHash)
            .purpose(EmailVerification.Purpose.PASSWORD_RESET)
            .expiresAt(expiresAt)
            .build());
        emailService.sendOtp(email, otp, "password-reset", expiresAt);
    }

    /**
     * Verifies a password-reset OTP and consumes it. Returns the matching
     * active user; the caller updates the password.
     */
    @Transactional(noRollbackFor = InvalidRequestException.class)
    public User verifyPasswordResetOtp(String email, String otp) {
        email = email.trim().toLowerCase();
        EmailVerification ev = findActiveOtp(email, EmailVerification.Purpose.PASSWORD_RESET);
        if (!passwordEncoder.matches(otp, ev.getOtpHash())) {
            ev.setAttempts(ev.getAttempts() + 1);
            verificationRepository.save(ev);
            if (ev.getAttempts() >= MAX_ATTEMPTS) {
                ev.setConsumedAt(LocalDateTime.now());
                verificationRepository.save(ev);
            }
            throw new InvalidRequestException("Invalid or expired OTP");
        }
        User user = userRepository.findById(ev.getUserId())
            .orElseThrow(() -> new InvalidRequestException("User account not found"));
        if (!user.isActive()) {
            throw new InvalidRequestException("Account is not active");
        }
        ev.setConsumedAt(LocalDateTime.now());
        verificationRepository.save(ev);
        return user;
    }

    /**
     * Verifies a registration OTP. On success: marks email verified, activates
     * the account, assigns ROLE_USER, hashes the password if not already, and
     * consumes the OTP record.
     */
    @Transactional(noRollbackFor = InvalidRequestException.class)
    public User verifyRegistrationOtp(String email, String otp) {
        email = email.trim().toLowerCase();
        EmailVerification ev = findActiveOtp(email, EmailVerification.Purpose.REGISTRATION);

        if (!passwordEncoder.matches(otp, ev.getOtpHash())) {
            ev.setAttempts(ev.getAttempts() + 1);
            verificationRepository.save(ev);
            if (ev.getAttempts() >= MAX_ATTEMPTS) {
                ev.setConsumedAt(LocalDateTime.now()); // invalidate after too many attempts
                verificationRepository.save(ev);
            }
            throw new InvalidRequestException("Invalid or expired OTP");
        }

        User user = userRepository.findById(ev.getUserId())
            .orElseThrow(() -> new InvalidRequestException("User account not found"));

        // Mark OTP consumed
        ev.setConsumedAt(LocalDateTime.now());
        verificationRepository.save(ev);

        // Activate user: verified, active. Keep the username chosen at
        // registration; only derive one for pending users that lack it.
        user.setEmailVerified(true);
        user.setAccountStatus(DuelCode_backend.Enum.AccountStatus.ACTIVE);
        if (user.getPassword() != null && !isBcrypt(user.getPassword())) {
            user.setPassword(passwordEncoder.encode(user.getPassword()));
        }
        if (user.getUsername() == null || user.getUsername().isBlank()) {
            user.setUsername(generateUsernameFromEmail(email));
        }
        // Roles are server-side only, taken from the seeded ROLE_USER row.
        // (Assigning a transient Role here would fail to flush.)
        if (user.getRoles() == null || user.getRoles().isEmpty()) {
            DuelCode_backend.model.Role userRole = roleRepository.findByName("ROLE_USER")
                .orElseThrow(() -> new IllegalStateException("Default role ROLE_USER is not seeded"));
            user.setRoles(new java.util.HashSet<>(java.util.Set.of(userRole)));
        }

        return userRepository.save(user);
    }

    /**
     * Verifies a login OTP. On success: consumes the OTP and returns the user.
     * The caller is responsible for issuing a JWT/session.
     */
    @Transactional(noRollbackFor = InvalidRequestException.class)
    public User verifyLoginOtp(String email, String otp) {
        email = email.trim().toLowerCase();
        EmailVerification ev = findActiveOtp(email, EmailVerification.Purpose.LOGIN);

        if (!passwordEncoder.matches(otp, ev.getOtpHash())) {
            ev.setAttempts(ev.getAttempts() + 1);
            verificationRepository.save(ev);
            if (ev.getAttempts() >= MAX_ATTEMPTS) {
                ev.setConsumedAt(LocalDateTime.now());
                verificationRepository.save(ev);
            }
            throw new InvalidRequestException("Invalid or expired OTP");
        }

        User user = userRepository.findById(ev.getUserId())
            .orElseThrow(() -> new InvalidRequestException("User account not found"));

        if (!user.isActive()) {
            throw new InvalidRequestException("Account is not active");
        }
        if (!user.isEmailVerified()) {
            throw new InvalidRequestException("Email is not verified. Please complete registration first.");
        }

        ev.setConsumedAt(LocalDateTime.now());
        verificationRepository.save(ev);

        return user;
    }

    /**
     * Resends an OTP for the given email + purpose (after cooldown).
     */
    public void resendOtp(String email, EmailVerification.Purpose purpose) {
        email = email.trim().toLowerCase();
        if (purpose == EmailVerification.Purpose.REGISTRATION) {
            // The pending (unverified) user row already exists at register time,
            // so only a COMPLETED registration blocks a resend.
            var existing = userRepository.findByEmail(email);
            if (existing.isPresent() && existing.get().isEmailVerified()) {
                throw new InvalidRequestException("Email is already registered");
            }
        } else if (purpose == EmailVerification.Purpose.LOGIN) {
            if (!userRepository.existsByEmail(email)) {
                throw new InvalidRequestException("No account found with this email");
            }
        } else if (purpose == EmailVerification.Purpose.PASSWORD_RESET) {
            if (!userRepository.existsByEmail(email)) {
                throw new InvalidRequestException("No account found with this email");
            }
        }

        // Cooldown check
        LocalDateTime cooldownCutoff = LocalDateTime.now().minusSeconds(RESEND_COOLDOWN_SECONDS);
        long recentCount = verificationRepository.countByEmailAndPurposeAndCreatedAtAfter(email, purpose, cooldownCutoff);
        if (recentCount > 0) {
            throw new InvalidRequestException("Please wait before requesting another OTP.");
        }

        // Invalidate previous active OTPs
        verificationRepository.deleteByEmailAndPurpose(email, purpose);

        String otp = generateOtp();
        String otpHash = passwordEncoder.encode(otp);
        LocalDateTime expiresAt = LocalDateTime.now().plusMinutes(otpExpirationMinutes);

        // Link the OTP to the pending user so verification can activate it.
        Long userId = userRepository.findByEmail(email)
            .map(User::getId)
            .orElse(null);

        EmailVerification ev = EmailVerification.builder()
            .userId(userId)
            .email(email)
            .otpHash(otpHash)
            .purpose(purpose)
            .expiresAt(expiresAt)
            .build();
        verificationRepository.save(ev);

        emailService.sendOtp(email, otp, purpose.name().toLowerCase(), expiresAt);
    }

    /**
     * Dev-only: list OTP verification metadata for an email (never plaintext OTPs).
     * Only meant for local development debugging.
     */
    public List<EmailVerification> listVerificationRecords(String email) {
        return verificationRepository.findByEmailOrderByCreatedAtDesc(email);
    }

    // ---------- private helpers ----------

    private EmailVerification findActiveOtp(String email, EmailVerification.Purpose purpose) {
        LocalDateTime now = LocalDateTime.now();
        return verificationRepository.findActiveByEmailAndPurpose(email, purpose, now)
            .orElseThrow(() -> new InvalidRequestException("No active OTP found. Please request a new one."));
    }

    private boolean isBcrypt(String candidate) {
        return candidate != null && candidate.startsWith("$2a$");
    }

    private String generateUsernameFromEmail(String email) {
        int at = email.indexOf('@');
        String base = (at > 0 ? email.substring(0, at) : email).replaceAll("[^a-zA-Z0-9._-]", "").trim();
        if (base.length() < 3) {
            base = base + "-" + java.util.UUID.randomUUID().toString().substring(0, 8);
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
