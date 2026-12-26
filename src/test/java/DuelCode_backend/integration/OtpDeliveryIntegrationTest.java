package DuelCode_backend.integration;

import DuelCode_backend.dto.LoginRequest;
import DuelCode_backend.dto.OtpDeliveryDTO;
import DuelCode_backend.dto.RegisterRequest;
import DuelCode_backend.exception.EmailDeliveryException;
import DuelCode_backend.model.EmailVerification;
import DuelCode_backend.repository.EmailVerificationRepository;
import DuelCode_backend.service.AuthService;
import DuelCode_backend.service.EmailService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * OTP delivery state tracking (inline mode in tests): failure is surfaced as
 * a delivery status, the OTP challenge remains valid for its expiry window and
 * polling returns only safe metadata (no OTP, no account data).
 */
@SpringBootTest
class OtpDeliveryIntegrationTest {

    @Autowired AuthService authService;
    @Autowired EmailVerificationRepository verificationRepository;
    @MockBean EmailService emailService;

    @Test
    void failedSmtpDeliveryIsReportedAndChallengeRemainsAvailableForResend() {
        String email = "delivery-" + System.nanoTime() + "@example.com";
        RegisterRequest req = new RegisterRequest();
        req.setFullName("Delivery User");
        req.setEmail(email);
        req.setPassword("OldPass@123");
        authService.register(req);

        LoginRequest login = new LoginRequest();
        login.setIdentifier(email);
        login.setPassword("OldPass@123");
        try { authService.login(login); } catch (Exception ignored) { /* unverified expected */ }
        // Verify with captured registration OTP so the account is active.
        org.mockito.ArgumentCaptor<String> otpCaptor = org.mockito.ArgumentCaptor.forClass(String.class);
        verify(emailService, atLeastOnce()).sendOtp(eq(email), otpCaptor.capture(), eq("registration"), any());
        DuelCode_backend.dto.OtpVerifyRequest verify = new DuelCode_backend.dto.OtpVerifyRequest();
        verify.setEmail(email);
        verify.setOtp(otpCaptor.getValue());
        authService.completeRegistrationOtp(verify);

        doThrow(new EmailDeliveryException("Email delivery is not configured."))
            .when(emailService).sendOtp(eq(email), anyString(), eq("password-reset"), any());

        OtpDeliveryDTO failed = authService.requestPasswordReset(email);
        assertEquals("FAILED", failed.getStatus());
        assertEquals("SMTP_NOT_CONFIGURED", failed.getErrorCode());
        assertNotNull(failed.getRequestId());
        assertFalse(failed.getMessage().toLowerCase().contains("configured successfully"));
        assertFalse(failed.toString().contains(otpCaptor.getValue()));

        // The challenge still exists (valid for the configured expiry) and polling returns safe metadata.
        EmailVerification challenge = verificationRepository
            .findTopByEmailAndPurposeOrderByCreatedAtDesc(email, EmailVerification.Purpose.PASSWORD_RESET)
            .orElseThrow();
        assertFalse(challenge.isExpired());
        assertNotNull(challenge.getOtpHash());
        assertNotEquals(otpCaptor.getValue(), challenge.getOtpHash());

        OtpDeliveryDTO polled = authService.getOtpDeliveryStatus(failed.getRequestId());
        assertEquals("FAILED", polled.getStatus());
        assertEquals(failed.getRequestId(), polled.getRequestId());
        assertFalse(polled.toString().contains(challenge.getOtpHash()));
    }

    @Test
    void unknownEmailReturnsGenericAcceptedWithoutTrackingOrSending() {
        String email = "nobody-" + System.nanoTime() + "@example.com";
        OtpDeliveryDTO dto = authService.requestPasswordReset(email);
        assertEquals("ACCEPTED", dto.getStatus());
        assertNull(dto.getRequestId());
        verify(emailService, never()).sendOtp(eq(email), anyString(), eq("password-reset"), any());
    }
}
