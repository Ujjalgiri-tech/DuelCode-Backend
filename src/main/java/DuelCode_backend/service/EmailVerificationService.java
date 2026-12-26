package DuelCode_backend.service;

import DuelCode_backend.Enum.AccountStatus;
import DuelCode_backend.dto.OtpDeliveryDTO;
import DuelCode_backend.exception.InvalidRequestException;
import DuelCode_backend.model.EmailVerification;
import DuelCode_backend.model.OtpVerification;
import DuelCode_backend.model.Role;
import DuelCode_backend.model.User;
import DuelCode_backend.repository.EmailVerificationRepository;
import DuelCode_backend.repository.RoleRepository;
import DuelCode_backend.repository.UserRepository;
import DuelCode_backend.validation.UsernamePolicy;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Set;

/**
 * Generates, stores, verifies and resends purpose-specific OTPs.
 *
 * <p>OTP values are BCrypt-hashed. At most one active challenge is kept per
 * email + purpose. Every verification result is recorded in the separate
 * OtpVerification audit table with no OTP value or hash.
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
    private final OtpAuditService otpAuditService;
    private final OtpDeliveryService otpDeliveryService;

    @Value("${otp.expiration-minutes:5}")
    private int otpExpirationMinutes;

    @Value("${otp.dev-exposure.enabled:false}")
    private boolean devExposureEnabled;

    @Value("${spring.profiles.active:}")
    private String activeProfiles;

    private final SecureRandom random = new SecureRandom();

    /** True only when a local dev/local profile and explicit opt-in are both active. */
    public boolean isDevExposureActive() {
        if (!devExposureEnabled || activeProfiles == null) {
            return false;
        }
        String lower = activeProfiles.toLowerCase(Locale.ROOT);
        return lower.contains("dev") || lower.contains("local");
    }

    public String generateOtp() {
        StringBuilder sb = new StringBuilder(OTP_LENGTH);
        for (int i = 0; i < OTP_LENGTH; i++) {
            sb.append(random.nextInt(10));
        }
        return sb.toString();
    }

    /** Creates an OTP challenge for an existing user record. */
    public void createOtpForUser(Long userId, String email, EmailVerification.Purpose purpose,
                                 String otpHash, LocalDateTime expiresAt) {
        String normalizedEmail = normalize(email);
        verificationRepository.deleteByEmailAndPurpose(normalizedEmail, purpose);
        EmailVerification ev = EmailVerification.builder()
            .userId(userId)
            .email(normalizedEmail)
            .otpHash(otpHash)
            .purpose(purpose)
            .expiresAt(expiresAt)
            .build();
        verificationRepository.save(ev);
    }

    /** Development-only: store the plaintext code for local inspection. */
    public void markDevOtp(String email, EmailVerification.Purpose purpose, String otp) {
        if (!isDevExposureActive() || otp == null) {
            return;
        }
        verificationRepository.findTopByEmailAndPurposeOrderByCreatedAtDesc(normalize(email), purpose)
            .ifPresent(ev -> {
                ev.setDevOtpCode(otp);
                verificationRepository.save(ev);
            });
    }

    /** Creates a registration OTP for a pending unverified account. */
    public void createRegistrationOtp(String fullName, String email, String password) {
        email = normalize(email);
        if (userRepository.existsByEmail(email)) {
            throw new InvalidRequestException("Email is already registered");
        }
        verificationRepository.deleteByEmailAndPurpose(email, EmailVerification.Purpose.REGISTRATION);
        String otp = generateOtp();
        String otpHash = passwordEncoder.encode(otp);
        LocalDateTime expiresAt = LocalDateTime.now().plusMinutes(otpExpirationMinutes);
        User pending = User.builder()
            .fullName(fullName)
            .email(email)
            .password(password)
            .emailVerified(false)
            .build();
        User saved = userRepository.save(pending);
        saveChallenge(saved.getId(), email, EmailVerification.Purpose.REGISTRATION, otp, otpHash, expiresAt);
        emailService.sendOtp(email, otp, "registration", expiresAt);
    }

    public void createLoginOtp(String email) {
        email = normalize(email);
        User user = userRepository.findByEmail(email)
            .orElseThrow(() -> new InvalidRequestException("No account found with this email"));
        if (!user.isActive()) {
            throw new InvalidRequestException("Account is not active. Contact support.");
        }
        enforceCooldown(email, EmailVerification.Purpose.LOGIN, "An OTP was already sent recently. Please wait before requesting another.");
        String otp = generateOtp();
        String otpHash = passwordEncoder.encode(otp);
        LocalDateTime expiresAt = LocalDateTime.now().plusMinutes(otpExpirationMinutes);
        verificationRepository.deleteByEmailAndPurpose(email, EmailVerification.Purpose.LOGIN);
        saveChallenge(user.getId(), email, EmailVerification.Purpose.LOGIN, otp, otpHash, expiresAt);
        emailService.sendOtp(email, otp, "login", expiresAt);
    }

    /**
     * Creates a password-reset OTP when an active account exists. The response
     * is always generic for unknown emails (no account enumeration) and the
     * delivery status is tracked independently so the UI can show accepted,
     * processing, sent or failed without exposing whether the account exists.
     */
    public OtpDeliveryDTO createPasswordResetOtp(String email) {
        email = normalize(email);
        User user = userRepository.findByEmail(email).orElse(null);
        if (user == null || !user.isActive()) {
            return otpDeliveryService.genericAccepted("password-reset",
                "If an account exists for this email, a reset code will be sent. Check your inbox and spam folder.",
                RESEND_COOLDOWN_SECONDS);
        }
        long remaining = cooldownRemaining(email, EmailVerification.Purpose.PASSWORD_RESET);
        if (remaining > 0) {
            return otpDeliveryService.genericAccepted("password-reset",
                "A reset code was already requested recently. Please wait before requesting another.", remaining);
        }
        String otp = generateOtp();
        String otpHash = passwordEncoder.encode(otp);
        LocalDateTime expiresAt = LocalDateTime.now().plusMinutes(otpExpirationMinutes);
        verificationRepository.deleteByEmailAndPurpose(email, EmailVerification.Purpose.PASSWORD_RESET);
        saveChallenge(user.getId(), email, EmailVerification.Purpose.PASSWORD_RESET, otp, otpHash, expiresAt);
        return otpDeliveryService.dispatch(email, otp, "password-reset", expiresAt);
    }

    /**
     * Creates an EMAIL_CHANGE challenge sent to the NEW email address.
     * The challenge belongs to the authenticated user id.
     */
    public void createEmailChangeOtp(Long userId, String newEmail) {
        newEmail = normalize(newEmail);
        enforceCooldown(newEmail, EmailVerification.Purpose.EMAIL_CHANGE,
            "A verification code was sent recently. Please wait before requesting another.");
        String otp = generateOtp();
        String otpHash = passwordEncoder.encode(otp);
        LocalDateTime expiresAt = LocalDateTime.now().plusMinutes(otpExpirationMinutes);
        verificationRepository.deleteByEmailAndPurpose(newEmail, EmailVerification.Purpose.EMAIL_CHANGE);
        saveChallenge(userId, newEmail, EmailVerification.Purpose.EMAIL_CHANGE, otp, otpHash, expiresAt);
        emailService.sendOtp(newEmail, otp, "email-change", expiresAt);
    }

    /** Verifies a password-reset OTP and consumes it. */
    public User verifyPasswordResetOtp(String email, String otp) {
        email = normalize(email);
        EmailVerification ev = requireActiveOtp(email, EmailVerification.Purpose.PASSWORD_RESET);
        verifyCodeOrThrow(ev, otp);
        User user = userRepository.findById(ev.getUserId())
            .orElseThrow(() -> new InvalidRequestException("User account not found"));
        if (!user.isActive()) {
            throw new InvalidRequestException("Account is not active");
        }
        consumeAndAuditSuccess(ev);
        return user;
    }

    /** Verifies a registration OTP and activates the pending account. */
    public User verifyRegistrationOtp(String email, String otp) {
        email = normalize(email);
        EmailVerification ev = requireActiveOtp(email, EmailVerification.Purpose.REGISTRATION);
        verifyCodeOrThrow(ev, otp);
        User user = userRepository.findById(ev.getUserId())
            .orElseThrow(() -> new InvalidRequestException("User account not found"));
        consumeAndAuditSuccess(ev);
        user.setEmailVerified(true);
        user.setAccountStatus(AccountStatus.ACTIVE);
        if (user.getPassword() != null && !isBcrypt(user.getPassword())) {
            user.setPassword(passwordEncoder.encode(user.getPassword()));
        }
        if (user.getUsername() == null || user.getUsername().isBlank()) {
            user.setUsername(generateUsernameFromEmail(email));
        }
        if (user.getRoles() == null || user.getRoles().isEmpty()) {
            Role userRole = roleRepository.findByName("ROLE_USER")
                .orElseThrow(() -> new IllegalStateException("Default role ROLE_USER is not seeded"));
            user.setRoles(new HashSet<>(Set.of(userRole)));
        }
        return userRepository.save(user);
    }

    /** Verifies a login OTP and consumes it. */
    public User verifyLoginOtp(String email, String otp) {
        email = normalize(email);
        EmailVerification ev = requireActiveOtp(email, EmailVerification.Purpose.LOGIN);
        verifyCodeOrThrow(ev, otp);
        User user = userRepository.findById(ev.getUserId())
            .orElseThrow(() -> new InvalidRequestException("User account not found"));
        if (!user.isActive()) {
            throw new InvalidRequestException("Account is not active");
        }
        if (!user.isEmailVerified()) {
            throw new InvalidRequestException("Email is not verified. Please complete registration first.");
        }
        consumeAndAuditSuccess(ev);
        return user;
    }

    /**
     * Verifies an EMAIL_CHANGE OTP for the authenticated user id and updates
     * the user's email only after successful verification.
     */
    public User verifyEmailChangeOtp(Long userId, String newEmail, String otp) {
        newEmail = normalize(newEmail);
        EmailVerification ev = requireActiveOtp(newEmail, EmailVerification.Purpose.EMAIL_CHANGE);
        if (ev.getUserId() == null || !ev.getUserId().equals(userId)) {
            recordAudit(ev, OtpVerification.Status.INCORRECT, "OTP does not belong to this account");
            throw new InvalidRequestException("This verification code is not valid for your account.");
        }
        verifyCodeOrThrow(ev, otp);
        User user = userRepository.findById(userId)
            .orElseThrow(() -> new InvalidRequestException("User account not found"));
        userRepository.findByEmail(newEmail).ifPresent(other -> {
            if (!other.getId().equals(userId)) {
                throw new InvalidRequestException("Email is already in use by another account.");
            }
        });
        consumeAndAuditSuccess(ev);
        user.setEmail(newEmail);
        user.setEmailVerified(true);
        User saved = userRepository.save(user);
        return userRepository.findByIdWithRoles(saved.getId()).orElse(saved);
    }

    /** Resends an OTP for REGISTRATION, LOGIN or PASSWORD_RESET. */
    public OtpDeliveryDTO resendOtp(String email, EmailVerification.Purpose purpose) {
        email = normalize(email);
        if (purpose == EmailVerification.Purpose.EMAIL_CHANGE) {
            throw new InvalidRequestException("Email change codes must be requested from account settings.");
        }
        if (purpose == EmailVerification.Purpose.PASSWORD_RESET) {
            User existing = userRepository.findByEmail(email).orElse(null);
            if (existing == null || !existing.isActive()) {
                return otpDeliveryService.genericAccepted("password-reset",
                    "If an account exists for this email, a reset code will be sent. Check your inbox and spam folder.",
                    RESEND_COOLDOWN_SECONDS);
            }
            long remaining = cooldownRemaining(email, purpose);
            if (remaining > 0) {
                return otpDeliveryService.genericAccepted("password-reset",
                    "A reset code was already requested recently. Please wait before requesting another.", remaining);
            }
            String otp = generateOtp();
            String otpHash = passwordEncoder.encode(otp);
            LocalDateTime expiresAt = LocalDateTime.now().plusMinutes(otpExpirationMinutes);
            verificationRepository.deleteByEmailAndPurpose(email, purpose);
            saveChallenge(existing.getId(), email, purpose, otp, otpHash, expiresAt);
            return otpDeliveryService.dispatch(email, otp, "password-reset", expiresAt);
        }
        if (purpose == EmailVerification.Purpose.REGISTRATION) {
            User existing = userRepository.findByEmail(email).orElse(null);
            if (existing == null) {
                throw new InvalidRequestException("No pending registration found. Please register first.");
            }
            if (existing.isEmailVerified()) {
                throw DuelCode_backend.exception.ConflictException.field("email", "An account with this email already exists. Try signing in instead.", "EMAIL_ALREADY_EXISTS");
            }
        } else if (purpose == EmailVerification.Purpose.LOGIN) {
            if (!userRepository.existsByEmail(email)) {
                throw new InvalidRequestException("No account found with this email");
            }
        }
        enforceCooldown(email, purpose, "Please wait before requesting another OTP.");
        User user = userRepository.findByEmail(email).orElse(null);
        Long userId = user == null ? null : user.getId();
        String otp = generateOtp();
        String otpHash = passwordEncoder.encode(otp);
        LocalDateTime expiresAt = LocalDateTime.now().plusMinutes(otpExpirationMinutes);
        verificationRepository.deleteByEmailAndPurpose(email, purpose);
        saveChallenge(userId, email, purpose, otp, otpHash, expiresAt);
        String purposeText = purpose.name().toLowerCase(Locale.ROOT);
        emailService.sendOtp(email, otp, purposeText, expiresAt);
        return otpDeliveryService.acceptedWithoutTracking(purposeText, "OTP resent. Please check your email.");
    }

    public OtpDeliveryDTO getOtpDeliveryStatus(String requestId) {
        return otpDeliveryService.poll(requestId);
    }

    public List<EmailVerification> listVerificationRecords(String email) {
        return verificationRepository.findByEmailOrderByCreatedAtDesc(normalize(email));
    }

    // ---------- helpers ----------

    private void saveChallenge(Long userId, String email, EmailVerification.Purpose purpose,
                               String otp, String otpHash, LocalDateTime expiresAt) {
        EmailVerification ev = EmailVerification.builder()
            .userId(userId)
            .email(email)
            .otpHash(otpHash)
            .purpose(purpose)
            .expiresAt(expiresAt)
            .devOtpCode(isDevExposureActive() ? otp : null)
            .build();
        verificationRepository.save(ev);
    }

    private long cooldownRemaining(String email, EmailVerification.Purpose purpose) {
        Optional<EmailVerification> latest = verificationRepository
            .findTopByEmailAndPurposeOrderByCreatedAtDesc(email, purpose);
        if (latest.isEmpty() || latest.get().getCreatedAt() == null) return 0;
        long elapsed = Duration.between(latest.get().getCreatedAt(), LocalDateTime.now()).getSeconds();
        return Math.max(0, RESEND_COOLDOWN_SECONDS - elapsed);
    }

    private void enforceCooldown(String email, EmailVerification.Purpose purpose, String message) {
        LocalDateTime cooldownCutoff = LocalDateTime.now().minusSeconds(RESEND_COOLDOWN_SECONDS);
        long recentCount = verificationRepository.countByEmailAndPurposeAndCreatedAtAfter(email, purpose, cooldownCutoff);
        if (recentCount > 0) {
            throw new InvalidRequestException(message);
        }
    }

    private EmailVerification requireActiveOtp(String email, EmailVerification.Purpose purpose) {
        EmailVerification ev =         verificationRepository.findTopByEmailAndPurposeOrderByCreatedAtDesc(email, purpose)
            .orElseThrow(() -> new InvalidRequestException("No active verification code was found. Please request a new one.", "OTP_NOT_FOUND", "otp"));
        if (ev.isConsumed()) {
            recordAudit(ev, OtpVerification.Status.REUSED, "OTP already used");
            throw new InvalidRequestException("This verification code was already used. Request a new one.", "OTP_REUSED", "otp");
        }
        if (ev.isExpired()) {
            recordAudit(ev, OtpVerification.Status.EXPIRED, "OTP expired");
            throw new InvalidRequestException("Your verification code has expired. Request a new one.", "OTP_EXPIRED", "otp");
        }
        if (ev.getAttempts() >= MAX_ATTEMPTS) {
            ev.setConsumedAt(LocalDateTime.now());
            verificationRepository.save(ev);
            recordAudit(ev, OtpVerification.Status.ATTEMPTS_EXCEEDED, "Maximum attempts exceeded");
            throw new InvalidRequestException("Too many incorrect codes. Request a new verification code.", "OTP_ATTEMPTS_EXCEEDED", "otp");
        }
        return ev;
    }

    private void verifyCodeOrThrow(EmailVerification ev, String otp) {
        boolean matches = otp != null && passwordEncoder.matches(otp, ev.getOtpHash());
        if (!matches) {
            ev.setAttempts(ev.getAttempts() + 1);
            verificationRepository.save(ev);
            recordAudit(ev, OtpVerification.Status.INCORRECT, "Incorrect OTP");
            if (ev.getAttempts() >= MAX_ATTEMPTS) {
                ev.setConsumedAt(LocalDateTime.now());
                verificationRepository.save(ev);
                recordAudit(ev, OtpVerification.Status.ATTEMPTS_EXCEEDED, "Maximum attempts exceeded");
                throw new InvalidRequestException("Too many incorrect codes. Request a new verification code.", "OTP_ATTEMPTS_EXCEEDED", "otp");
            }
            throw new InvalidRequestException("The verification code is incorrect.", "INVALID_OTP", "otp");
        }
    }

    private void consumeAndAuditSuccess(EmailVerification ev) {
        LocalDateTime now = LocalDateTime.now();
        ev.setVerifiedAt(now);
        ev.setConsumedAt(now);
        ev.setDevOtpCode(null);
        verificationRepository.save(ev);
        recordAudit(ev, OtpVerification.Status.SUCCESS, null);
    }

    private void recordAudit(EmailVerification ev, OtpVerification.Status status, String reason) {
        otpAuditService.record(ev.getId(), ev.getEmail(), ev.getPurpose(), status, reason,
            status == OtpVerification.Status.SUCCESS ? LocalDateTime.now() : null);
    }

    private String normalize(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    private boolean isBcrypt(String candidate) {
        return candidate != null && candidate.startsWith("$2a$");
    }

    private String generateUsernameFromEmail(String email) {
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
}
