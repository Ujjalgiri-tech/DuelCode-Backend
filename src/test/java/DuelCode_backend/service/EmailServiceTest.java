package DuelCode_backend.service;

import DuelCode_backend.exception.EmailDeliveryException;
import jakarta.mail.Multipart;
import jakarta.mail.Session;
import jakarta.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Properties;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class EmailServiceTest {

    @Mock JavaMailSender mailSender;

    private EmailService service(String host, int port, String username, String password, String from) {
        EmailService s = new EmailService(mailSender);
        ReflectionTestUtils.setField(s, "mailHost", host);
        ReflectionTestUtils.setField(s, "mailPort", port);
        ReflectionTestUtils.setField(s, "mailUsername", username);
        ReflectionTestUtils.setField(s, "mailPassword", password);
        ReflectionTestUtils.setField(s, "mailFrom", from);
        return s;
    }

    @Test
    void missingSmtpSettingsAreReportedByKeyNameAndBlockSending() {
        EmailService s = service("smtp.example.test", 587, "", "", "noreply@example.test");
        assertFalse(s.isSmtpConfigured());
        List<String> missing = s.getMissingSmtpSettings();
        assertTrue(missing.contains("MAIL_USERNAME"));
        assertTrue(missing.contains("MAIL_PASSWORD"));
        assertFalse(missing.contains("MAIL_HOST"));
        EmailDeliveryException ex = assertThrows(EmailDeliveryException.class,
            () -> s.sendOtp("user@example.test", "123456", "registration", LocalDateTime.now().plusMinutes(5)));
        assertTrue(ex.getMessage().contains("MAIL_USERNAME"));
        assertFalse(ex.getMessage().contains("123456"), "error message must not leak the OTP");
        verify(mailSender, never()).send(any(MimeMessage.class));
    }

    @Test
    void configuredSmtpSendsBrandedRegistrationEmail() throws Exception {
        MimeMessage message = new MimeMessage(Session.getInstance(new Properties()));
        when(mailSender.createMimeMessage()).thenReturn(message);
        EmailService s = service("smtp.example.test", 587, "smtp-user", "smtp-pass", "noreply@example.test");
        assertTrue(s.isSmtpConfigured());

        s.sendOtp("user@example.test", "123456", "registration", LocalDateTime.now().plusMinutes(5));

        verify(mailSender).send(any(MimeMessage.class));
        assertEquals("Verify your DuelCode email", message.getSubject());
        assertEquals("user@example.test", message.getAllRecipients()[0].toString());
        String content = allText(message);
        assertTrue(content.contains("DuelCode"));
        assertTrue(content.contains("123456"));
        assertTrue(content.contains("Verify your email address"));
    }

    private String allText(MimeMessage message) throws Exception {
        return extract(message.getContent());
    }

    private String extract(Object content) throws Exception {
        if (content instanceof Multipart multipart) {
            StringBuilder sb = new StringBuilder();
            for (int i = 0; i < multipart.getCount(); i++) {
                sb.append(extract(multipart.getBodyPart(i).getContent()));
            }
            return sb.toString();
        }
        return content == null ? "" : content.toString();
    }

    @Test
    void emailChangePurposeMentionsNewAddressAndPasswordResetStatesRecovery() throws Exception {
        MimeMessage msg1 = new MimeMessage(Session.getInstance(new Properties()));
        MimeMessage msg2 = new MimeMessage(Session.getInstance(new Properties()));
        when(mailSender.createMimeMessage()).thenReturn(msg1, msg2);
        EmailService s = service("smtp.example.test", 587, "smtp-user", "smtp-pass", "noreply@example.test");

        s.sendOtp("new@example.test", "654321", "email-change", LocalDateTime.now().plusMinutes(5));
        assertEquals("Verify your new DuelCode email address", msg1.getSubject());
        assertTrue(allText(msg1).contains("new@example.test"));

        s.sendOtp("user@example.test", "654321", "password-reset", LocalDateTime.now().plusMinutes(5));
        assertEquals("Reset your DuelCode password", msg2.getSubject());
        assertTrue(allText(msg2).toLowerCase().contains("password recovery"));
    }
}
