package DuelCode_backend.service;

import DuelCode_backend.exception.EmailDeliveryException;
import jakarta.mail.internet.MimeMessage;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Sends DuelCode OTP and account notification emails over SMTP.
 *
 * <p>Configuration is read from the spring.mail.* properties, which are mapped
 * from the MAIL_* entries in DuelCode_Backend/.env by application.properties.
 * Delivery is synchronous for OTP flows so a failed send rolls back the
 * challenge creation and never returns a false success to the caller.
 */
@Slf4j
@Service
public class EmailService {

    private static final DateTimeFormatter EXPIRY_FORMAT = DateTimeFormatter.ofPattern("dd MMM yyyy, HH:mm");

    private final JavaMailSender mailSender;

    @Value("${spring.mail.host:}")
    private String mailHost;

    @Value("${spring.mail.port:0}")
    private int mailPort;

    @Value("${spring.mail.username:}")
    private String mailUsername;

    @Value("${spring.mail.password:}")
    private String mailPassword;

    @Value("${spring.mail.from:${mail.from:noreply@duelcode.local}}")
    private String mailFrom;

    @Value("${spring.application.name:DuelCode}")
    private String appName;

    public EmailService(@Autowired(required = false) JavaMailSender mailSender) {
        this.mailSender = mailSender;
    }

    public boolean isSmtpConfigured() {
        return mailSender != null && getMissingSmtpSettings().isEmpty();
    }

    public List<String> getMissingSmtpSettings() {
        List<String> missing = new ArrayList<>();
        if (mailSender == null) missing.add("JavaMailSender (MAIL_HOST)");
        if (mailHost == null || mailHost.isBlank()) missing.add("MAIL_HOST");
        if (mailPort <= 0) missing.add("MAIL_PORT");
        if (mailUsername == null || mailUsername.isBlank()) missing.add("MAIL_USERNAME");
        if (mailPassword == null || mailPassword.isBlank()) missing.add("MAIL_PASSWORD");
        if (mailFrom == null || mailFrom.isBlank()) missing.add("MAIL_FROM");
        return missing;
    }

    /**
     * Sends a branded 6-digit OTP email. Never logs the OTP value.
     *
     * @param purpose "registration", "password-reset", "login" or "email-change"
     * @throws EmailDeliveryException when SMTP is not configured or sending fails
     */
    public void sendOtp(String email, String otp, String purpose, LocalDateTime expiresAt) {
        if (email == null || email.isBlank()) {
            throw new EmailDeliveryException("A recipient email address is required.");
        }
        if (!isSmtpConfigured()) {
            throw new EmailDeliveryException(
                "Email delivery is not configured. Missing SMTP settings: "
                    + String.join(", ", getMissingSmtpSettings())
                    + ". Set them in DuelCode_Backend/.env and restart the backend.");
        }
        String normalizedPurpose = (purpose == null ? "" : purpose.trim().toLowerCase(Locale.ROOT));
        String subject;
        String heading;
        String intro;
        switch (normalizedPurpose) {
            case "registration":
                subject = "Verify your DuelCode email";
                heading = "Verify your email address";
                intro = "Use this code to finish creating your DuelCode account.";
                break;
            case "password-reset":
            case "password_reset":
                subject = "Reset your DuelCode password";
                heading = "Reset your password";
                intro = "Use this code for password recovery. If you did not request a password reset, ignore this email.";
                break;
            case "email-change":
            case "email_change":
                subject = "Verify your new DuelCode email address";
                heading = "Verify your new email address";
                intro = "Use this code to confirm <strong>" + escapeHtml(email) + "</strong> as your new DuelCode email address.";
                break;
            case "login":
                subject = "Your DuelCode sign-in code";
                heading = "Sign in to DuelCode";
                intro = "Use this code to sign in to your DuelCode account.";
                break;
            default:
                subject = "Your DuelCode verification code";
                heading = "Your verification code";
                intro = "Use this code to continue with your DuelCode account.";
        }
        String expiry = expiresAt == null ? "in a few minutes" : "before " + expiryAt(expiresAt);
        String plain = "DuelCode\n\n" + heading + "\n\n" + stripHtml(intro) + "\n\nYour code: " + otp
            + "\nThis code expires " + expiry + ".\n\n"
            + "Security warning: never share this code with anyone. DuelCode staff will never ask for it.\n"
            + "If you did not request this email, ignore it.";
        String html = buildBrandedHtml(heading, intro, otp, expiry);

        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(mailFrom);
            helper.setTo(email);
            helper.setSubject(subject);
            helper.setText(plain, html);
            mailSender.send(message);
            log.info("OTP email accepted by SMTP provider (purpose={}, recipient domain={})",
                normalizedPurpose, domainOf(email));
        } catch (Exception ex) {
            log.error("OTP email delivery failed (purpose={}, recipient domain={}, error={})",
                normalizedPurpose, domainOf(email), ex.getClass().getSimpleName());
            String reason = "Email delivery failed. Check SMTP settings and try again.";
            if (ex instanceof org.springframework.mail.MailAuthenticationException) {
                reason = "SMTP authentication failed. Check MAIL_USERNAME and MAIL_PASSWORD in DuelCode_Backend/.env.";
            } else if (ex instanceof org.springframework.mail.MailSendException) {
                reason = "The mail server rejected or could not deliver the message. Please try again later.";
            }
            throw new EmailDeliveryException(reason);
        }
    }

    /**
     * Sends a confirmation to the old email after an email change completes.
     * This is best-effort and never rolls back the completed email change.
     */
    public void sendEmailChangeConfirmation(String oldEmail, String newEmail) {
        if (oldEmail == null || oldEmail.isBlank()) {
            return;
        }
        if (!isSmtpConfigured()) {
            log.warn("Email change confirmation not sent: SMTP is not configured (missing: {})",
                String.join(", ", getMissingSmtpSettings()));
            return;
        }
        try {
            MimeMessage message = mailSender.createMimeMessage();
            MimeMessageHelper helper = new MimeMessageHelper(message, true, "UTF-8");
            helper.setFrom(mailFrom);
            helper.setTo(oldEmail);
            helper.setSubject("Your DuelCode email address was changed");
            String plain = "DuelCode\n\nYour account email address was changed to " + newEmail + ".\n"
                + "If you did not make this change, contact support immediately.";
            String html = "<div style=\"font-family:Arial,sans-serif;background:#0f172a;padding:24px;color:#e2e8f0;\">"
                + "<div style=\"max-width:520px;margin:0 auto;background:#111c2e;border:1px solid #26364e;border-radius:12px;padding:24px;\">"
                + "<h2 style=\"margin:0 0 12px;color:#818cf8;\">DuelCode</h2>"
                + "<h3 style=\"margin:0 0 12px;color:#f8fafc;\">Your email address was changed</h3>"
                + "<p style=\"margin:0 0 12px;line-height:1.6;\">Your account email address is now <strong>"
                + escapeHtml(newEmail) + "</strong>.</p>"
                + "<p style=\"margin:0;color:#94a3b8;font-size:13px;\">If you did not make this change, contact support immediately.</p>"
                + "</div></div>";
            helper.setText(plain, html);
            mailSender.send(message);
            log.info("Email change confirmation accepted by SMTP provider (recipient domain={})", domainOf(oldEmail));
        } catch (Exception ex) {
            log.warn("Email change confirmation could not be sent (error={})", ex.getClass().getSimpleName());
        }
    }

    private String buildBrandedHtml(String heading, String intro, String otp, String expiry) {
        String safeHeading = escapeHtml(heading);
        String safeOtp = escapeHtml(otp);
        String safeExpiry = escapeHtml(expiry);
        return "<!doctype html><html><body style=\"margin:0;padding:0;background:#0f172a;font-family:Arial,Helvetica,sans-serif;\">"
            + "<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" style=\"background:#0f172a;padding:24px 12px;\"><tr><td align=\"center\">"
            + "<table role=\"presentation\" width=\"100%\" cellpadding=\"0\" cellspacing=\"0\" style=\"max-width:560px;background:#111c2e;border:1px solid #26364e;border-radius:14px;overflow:hidden;\">"
            + "<tr><td style=\"padding:22px 28px;border-bottom:1px solid #26364e;\">"
            + "<span style=\"font-size:20px;font-weight:800;color:#f8fafc;letter-spacing:0.2px;\">Duel<span style=\"color:#818cf8;\">Code</span></span>"
            + "<div style=\"font-size:11px;color:#94a3b8;margin-top:4px;text-transform:uppercase;letter-spacing:1.4px;\">" + escapeHtml(appName) + " Account Security</div>"
            + "</td></tr>"
            + "<tr><td style=\"padding:28px;\">"
            + "<h1 style=\"margin:0 0 12px;color:#f8fafc;font-size:22px;line-height:1.3;\">" + safeHeading + "</h1>"
            + "<p style=\"margin:0 0 22px;color:#cbd5e1;font-size:15px;line-height:1.65;\">" + intro + "</p>"
            + "<div style=\"background:#0b1322;border:1px dashed #4f46e5;border-radius:12px;padding:18px;text-align:center;margin-bottom:20px;\">"
            + "<div style=\"font-size:12px;color:#94a3b8;letter-spacing:1.2px;text-transform:uppercase;margin-bottom:8px;\">Your 6-digit code</div>"
            + "<div style=\"font-family:'Courier New',monospace;font-size:36px;font-weight:800;letter-spacing:10px;color:#a5b4fc;\">" + safeOtp + "</div>"
            + "</div>"
            + "<p style=\"margin:0 0 18px;color:#cbd5e1;font-size:14px;\">This code expires <strong style=\"color:#f8fafc;\">" + safeExpiry + "</strong>.</p>"
            + "<div style=\"background:#2a1f12;border:1px solid #7c5a1f;border-radius:10px;padding:12px 14px;color:#fcd9a0;font-size:13px;line-height:1.55;\">"
            + "Security warning: never share this code with anyone. DuelCode staff will never ask you for it."
            + "</div>"
            + "<p style=\"margin:18px 0 0;color:#94a3b8;font-size:13px;line-height:1.55;\">If you did not request this email, you can ignore it.</p>"
            + "</td></tr>"
            + "<tr><td style=\"padding:16px 28px;border-top:1px solid #26364e;color:#64748b;font-size:12px;\">This is an automated security email from DuelCode.</td></tr>"
            + "</table></td></tr></table></body></html>";
    }

    private String expiryAt(LocalDateTime expiresAt) {
        return expiresAt.format(EXPIRY_FORMAT) + " (server time)";
    }

    private String domainOf(String email) {
        int at = email.indexOf('@');
        return at >= 0 && at < email.length() - 1 ? email.substring(at + 1) : "unknown";
    }

    private String escapeHtml(String value) {
        if (value == null) return "";
        return value.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
            .replace("\"", "&quot;").replace("'", "&#39;");
    }

    private String stripHtml(String html) {
        return html == null ? "" : html.replaceAll("<[^>]+>", "");
    }
}
