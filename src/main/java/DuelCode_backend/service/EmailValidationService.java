package DuelCode_backend.service;

import DuelCode_backend.exception.InvalidRequestException;
import DuelCode_backend.validation.MailRoutingResolver;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Central email validation and normalization for registration and email change.
 *
 * <p>Format checks are always enforced. Optional deliverability checks:
 * domain mail-routing (MX/A) and an optional Gmail-only registration policy.
 * A passed domain check is NOT proof that a mailbox or Google account exists;
 * only OTP delivery to the inbox proves access.
 */
@Service
public class EmailValidationService {

    private static final Pattern EMAIL_PATTERN = Pattern.compile(
        "^[A-Za-z0-9.!#$%&'*+/=?^_`{|}~-]+@[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?"
            + "(?:\\.[A-Za-z0-9](?:[A-Za-z0-9-]{0,61}[A-Za-z0-9])?)+$");

    private final MailRoutingResolver mailRoutingResolver;
    private final boolean validateMailRouting;
    private final boolean gmailOnly;

    public EmailValidationService(
            MailRoutingResolver mailRoutingResolver,
            @Value("${registration.email.validate-mx:true}") boolean validateMailRouting,
            @Value("${registration.email.gmail-only:false}") boolean gmailOnly) {
        this.mailRoutingResolver = mailRoutingResolver;
        this.validateMailRouting = validateMailRouting;
        this.gmailOnly = gmailOnly;
    }

    public String normalize(String email) {
        return email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
    }

    /** Validates an email for registration. Throws InvalidRequestException with a user-safe message. */
    public String validateForRegistration(String rawEmail) {
        String email = normalize(rawEmail);
        validateSyntax(email);
        String domain = domainOf(email);
        if (gmailOnly && !isGmailDomain(domain)) {
            throw InvalidRequestException.field("email",
                "Only valid Gmail addresses are accepted for registration.", "INVALID_EMAIL");
        }
        validateDeliverableDomain(domain);
        return email;
    }

    /** Validates a new account email for the email-change flow. */
    public String validateForEmailChange(String rawEmail) {
        String email = normalize(rawEmail);
        validateSyntax(email);
        validateDeliverableDomain(domainOf(email));
        return email;
    }

    private void validateSyntax(String email) {
        if (email.isEmpty() || email.length() > 254 || !EMAIL_PATTERN.matcher(email).matches()) {
            throw InvalidRequestException.field("email", "Enter a valid email address", "INVALID_EMAIL");
        }
    }

    private void validateDeliverableDomain(String domain) {
        if (!validateMailRouting) return;
        if (domain.equals("localhost")) {
            throw InvalidRequestException.field("email",
                "Email domain cannot receive mail. Enter a deliverable email address.", "INVALID_EMAIL");
        }
        if (mailRoutingResolver == null || !mailRoutingResolver.hasValidMailRouting(domain)) {
            throw InvalidRequestException.field("email",
                "This email domain cannot receive mail. Enter a deliverable email address.", "INVALID_EMAIL");
        }
    }

    private boolean isGmailDomain(String domain) {
        return domain.equals("gmail.com") || domain.equals("googlemail.com");
    }

    private String domainOf(String email) {
        int at = email.lastIndexOf('@');
        return at >= 0 ? email.substring(at + 1) : "";
    }
}
