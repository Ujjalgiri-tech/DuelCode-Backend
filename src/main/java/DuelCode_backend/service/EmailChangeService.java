package DuelCode_backend.service;

import DuelCode_backend.dto.AuthResponse;
import DuelCode_backend.exception.InvalidRequestException;
import DuelCode_backend.exception.ResourceNotFoundException;
import DuelCode_backend.model.User;
import DuelCode_backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Authenticated account email-change flow. A code is sent to the NEW address
 * and the email is updated only after that code is verified.
 */
@Slf4j
@Service
@RequiredArgsConstructor
@Transactional(noRollbackFor = InvalidRequestException.class)
public class EmailChangeService {

    private final UserRepository userRepository;
    private final EmailVerificationService emailVerificationService;
    private final EmailService emailService;
    private final AuthService authService;
    private final EmailValidationService emailValidationService;

    public void requestEmailChange(String currentEmail, String newEmail) {
        User user = currentUser(currentEmail);
        String target = validateNewEmail(user, newEmail);
        emailVerificationService.createEmailChangeOtp(user.getId(), target);
    }

    public void resendEmailChange(String currentEmail, String newEmail) {
        User user = currentUser(currentEmail);
        String target = validateNewEmail(user, newEmail);
        emailVerificationService.createEmailChangeOtp(user.getId(), target);
    }

    public AuthResponse verifyEmailChange(String currentEmail, String newEmail, String otp) {
        User user = currentUser(currentEmail);
        String oldEmail = user.getEmail();
        String target = validateNewEmail(user, newEmail);
        User updated = emailVerificationService.verifyEmailChangeOtp(user.getId(), target, otp);
        AuthResponse response = authService.buildAuthResponseForUser(updated);
        emailService.sendEmailChangeConfirmation(oldEmail, updated.getEmail());
        log.info("User id={} changed account email domain from {} to {}", updated.getId(),
            domainOf(oldEmail), domainOf(updated.getEmail()));
        return response;
    }

    private User currentUser(String currentEmail) {
        return userRepository.findByEmailWithRoles(currentEmail)
            .orElseThrow(() -> new ResourceNotFoundException("User not found"));
    }

    private String validateNewEmail(User user, String newEmail) {
        if (newEmail == null || newEmail.isBlank()) {
            throw new InvalidRequestException("New email is required");
        }
        String normalized = emailValidationService.validateForEmailChange(newEmail);
        if (normalized.length() > 255) {
            throw new InvalidRequestException("Email must not exceed 255 characters");
        }
        if (normalized.equalsIgnoreCase(user.getEmail())) {
            throw new InvalidRequestException("New email must be different from your current email");
        }
        userRepository.findByEmail(normalized).ifPresent(existing -> {
            if (!existing.getId().equals(user.getId())) {
                throw new InvalidRequestException("Email is already in use by another account.");
            }
        });
        return normalized;
    }

    private String domainOf(String email) {
        int at = email == null ? -1 : email.indexOf('@');
        return at >= 0 ? email.substring(at) : "";
    }
}
