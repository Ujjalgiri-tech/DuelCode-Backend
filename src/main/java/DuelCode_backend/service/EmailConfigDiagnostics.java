package DuelCode_backend.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.List;

/** Logs which SMTP settings are missing at startup (names only, never values). */
@Component
public class EmailConfigDiagnostics implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(EmailConfigDiagnostics.class);
    private final EmailService emailService;

    public EmailConfigDiagnostics(EmailService emailService) {
        this.emailService = emailService;
    }

    @Override
    public void run(ApplicationArguments args) {
        if (emailService.isSmtpConfigured()) {
            log.info("Email delivery: SMTP settings are present.");
        } else {
            List<String> missing = emailService.getMissingSmtpSettings();
            log.warn("Email delivery is not configured. Missing SMTP settings: {}. "
                + "Set them in DuelCode_Backend/.env to deliver OTP emails.", String.join(", ", missing));
        }
    }
}
