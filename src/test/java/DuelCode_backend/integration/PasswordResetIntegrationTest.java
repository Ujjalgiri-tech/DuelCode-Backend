package DuelCode_backend.integration;

import DuelCode_backend.dto.LoginRequest;
import DuelCode_backend.dto.RegisterRequest;
import DuelCode_backend.dto.ResetPasswordRequest;
import DuelCode_backend.exception.InvalidRequestException;
import DuelCode_backend.service.AuthService;
import DuelCode_backend.service.EmailService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * End-to-end password reset via OTP against H2: request reset OTP, reject a
 * wrong OTP, reset password with the correct OTP, then sign in with the new
 * password (old password rejected).
 */
@SpringBootTest
class PasswordResetIntegrationTest {

    @Autowired AuthService authService;
    @MockBean EmailService emailService;

    private RegisterRequest register(String email) {
        RegisterRequest r = new RegisterRequest();
        r.setFullName("Reset User");
        r.setEmail(email);
        r.setPassword("OldPass@123");
        return r;
    }

    private String capturedOtp(String email, String purpose) {
        ArgumentCaptor<String> otp = ArgumentCaptor.forClass(String.class);
        verify(emailService, atLeastOnce()).sendOtp(eq(email), otp.capture(), eq(purpose), any());
        return otp.getValue();
    }

    @Test
    void passwordResetOtpFlowWorksEndToEnd() {
        String email = "reset-" + System.nanoTime() + "@example.com";

        authService.register(register(email));
        String regOtp = capturedOtp(email, "registration");
        DuelCode_backend.dto.OtpVerifyRequest v = new DuelCode_backend.dto.OtpVerifyRequest();
        v.setEmail(email);
        v.setOtp(regOtp);
        authService.completeRegistrationOtp(v);

        // Unknown email must not reveal account existence and must not send mail.
        assertDoesNotThrow(() -> authService.requestPasswordReset("nobody-" + System.nanoTime() + "@example.com"));

        authService.requestPasswordReset(email);
        String resetOtp = capturedOtp(email, "password-reset");

        ResetPasswordRequest wrong = new ResetPasswordRequest();
        wrong.setEmail(email);
        wrong.setOtp("000000".equals(resetOtp) ? "111111" : "000000");
        wrong.setNewPassword("NewPass@456");
        wrong.setConfirmNewPassword("NewPass@456");
        assertThrows(InvalidRequestException.class, () -> authService.resetPassword(wrong));

        ResetPasswordRequest mismatch = new ResetPasswordRequest();
        mismatch.setEmail(email);
        mismatch.setOtp(resetOtp);
        mismatch.setNewPassword("NewPass@456");
        mismatch.setConfirmNewPassword("Different789");
        assertThrows(InvalidRequestException.class, () -> authService.resetPassword(mismatch));

        ResetPasswordRequest ok = new ResetPasswordRequest();
        ok.setEmail(email);
        ok.setOtp(resetOtp);
        ok.setNewPassword("NewPass@456");
        ok.setConfirmNewPassword("NewPass@456");
        assertDoesNotThrow(() -> authService.resetPassword(ok));

        // Reset OTP is single-use.
        assertThrows(InvalidRequestException.class, () -> authService.resetPassword(ok));

        LoginRequest oldLogin = new LoginRequest();
        oldLogin.setIdentifier(email);
        oldLogin.setPassword("OldPass@123");
        assertThrows(Exception.class, () -> authService.login(oldLogin));

        LoginRequest newLogin = new LoginRequest();
        newLogin.setIdentifier(email);
        newLogin.setPassword("NewPass@456");
        assertNotNull(authService.login(newLogin).getToken());
    }
}
