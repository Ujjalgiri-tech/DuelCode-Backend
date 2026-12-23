package DuelCode_backend.service;

import DuelCode_backend.model.EmailVerification;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

/**
 * Sends OTP emails.
 *
 * <p>When SMTP is not configured (MAIL_HOST / MAIL_USERNAME blank), the OTP is
 * written to the application log with a clear "DEV ONLY" warning. This is safe
 * for local development and never reveals OTPs in production because production
 * must always configure SMTP.
 */
@Slf4j
@Service
public class EmailService {

    private final JavaMailSender mailSender;

    @Value("${mail.host:}")
    private String mailHost;

    @Value("${mail.port:0}")
    private int mailPort;

    @Value("${mail.username:}")
    private String mailUsername;

    @Value("${mail.from:noreply@duelcode.local}")
    private String mailFrom;

    @Value("${frontend.url:http://localhost:5173}")
    private String frontendUrl;

    public EmailService(@Autowired(required = false) JavaMailSender mailSender) {
        this.mailSender = mailSender; // may be null if mail starter is not configured
    }

    private boolean smtpConfigured() {
        return mailSender != null && mailHost != null && !mailHost.isBlank() && mailPort > 0;
    }

    /**
     * Sends a 6-digit OTP to the given email address.
     *
     * @param email     recipient address
     * @param otp       the plaintext OTP (only used in dev log / SMTP body)
     * @param purpose   human-readable purpose for the email subject
     * @param expiresAt when the OTP expires
     */
    @Async("mailExecutor")
    public void sendOtp(String email, String otp, String purpose, LocalDateTime expiresAt) {
        if (smtpConfigured()) {
            sendSmtpOtp(email, otp, purpose, expiresAt);
        } else {
            logDevOtp(email, otp, purpose, expiresAt);
        }
    }

    private void sendSmtpOtp(String email, String otp, String purpose, LocalDateTime expiresAt) {
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom(mailFrom);
        message.setTo(email);
        message.setSubject("DuelCode - " + purpose + " OTP");
        message.setText(
            "Your DuelCode " + purpose + " OTP is: " + otp + "\n"
            + "It expires at " + expiresAt + ".\n"
            + "Do not share this code with anyone.\n"
            + "If you did not request this, please ignore this email."
        );
        mailSender.send(message);
        log.info("OTP email sent to {} (purpose={})", email, purpose);
    }

    private void logDevOtp(String email, String otp, String purpose, LocalDateTime expiresAt) {
        log.warn(
            "==============================================================\n"
            + "DEV-ONLY OTP (SMTP not configured)\n"
            + "Email: {}\n"
            + "Purpose: {}\n"
            + "OTP: {}\n"
            + "Expires at: {}\n"
            + "NEVER log OTPs in production. Configure MAIL_HOST/MAIL_PORT/MAIL_USERNAME/MAIL_PASSWORD for real delivery.\n"
            + "==============================================================",
            email, purpose, otp, expiresAt);
    }
}
