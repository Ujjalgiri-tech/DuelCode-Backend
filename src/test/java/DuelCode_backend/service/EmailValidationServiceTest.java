package DuelCode_backend.service;

import DuelCode_backend.exception.InvalidRequestException;
import DuelCode_backend.validation.MailRoutingResolver;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EmailValidationServiceTest {

    private final MailRoutingResolver resolver = mock(MailRoutingResolver.class);

    @Test
    void normalizesEmailAndRejectsMalformedSyntax() {
        EmailValidationService service = new EmailValidationService(resolver, false, false);
        assertEquals("jane.doe@gmail.com", service.validateForRegistration("  Jane.Doe@Gmail.COM "));
        assertThrows(InvalidRequestException.class, () -> service.validateForRegistration("not-an-email"));
        assertThrows(InvalidRequestException.class, () -> service.validateForRegistration("a@b"));
        assertThrows(InvalidRequestException.class, () -> service.validateForRegistration("a b@gmail.com"));
        assertThrows(InvalidRequestException.class, () -> service.validateForRegistration(""));
        verifyNoInteractions(resolver);
    }

    @Test
    void validatesMailRoutingWhenEnabled() {
        EmailValidationService service = new EmailValidationService(resolver, true, false);
        when(resolver.hasValidMailRouting("gmail.com")).thenReturn(true);
        when(resolver.hasValidMailRouting("no-mail.example")).thenReturn(false);

        assertEquals("user@gmail.com", service.validateForRegistration("USER@gmail.com"));
        InvalidRequestException ex = assertThrows(InvalidRequestException.class,
            () -> service.validateForRegistration("user@no-mail.example"));
        assertTrue(ex.getMessage().toLowerCase().contains("cannot receive mail"));
    }

    @Test
    void optionalGmailOnlyPolicyRejectsOtherDomains() {
        EmailValidationService gmailOnly = new EmailValidationService(resolver, false, true);
        assertDoesNotThrow(() -> gmailOnly.validateForRegistration("user@gmail.com"));
        assertDoesNotThrow(() -> gmailOnly.validateForRegistration("user@googlemail.com"));
        assertThrows(InvalidRequestException.class,
            () -> gmailOnly.validateForRegistration("user@outlook.com"));

        EmailValidationService anyDomain = new EmailValidationService(resolver, false, false);
        assertDoesNotThrow(() -> anyDomain.validateForRegistration("user@outlook.com"));
    }
}
