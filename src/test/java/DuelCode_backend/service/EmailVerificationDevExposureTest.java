package DuelCode_backend.service;

import DuelCode_backend.repository.EmailVerificationRepository;
import DuelCode_backend.repository.RoleRepository;
import DuelCode_backend.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.util.ReflectionTestUtils;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class EmailVerificationDevExposureTest {

    private EmailVerificationService service(boolean enabled, String profiles) {
        EmailVerificationService s = new EmailVerificationService(
            mock(EmailVerificationRepository.class),
            mock(UserRepository.class),
            mock(RoleRepository.class),
            mock(PasswordEncoder.class),
            mock(EmailService.class),
            mock(OtpAuditService.class),
            mock(OtpDeliveryService.class));
        ReflectionTestUtils.setField(s, "devExposureEnabled", enabled);
        ReflectionTestUtils.setField(s, "activeProfiles", profiles);
        return s;
    }

    @Test
    void devExposureRequiresOptInAndLocalProfile() {
        assertFalse(service(false, "dev").isDevExposureActive(), "must be off by default");
        assertFalse(service(true, "").isDevExposureActive(), "must require a dev/local profile");
        assertFalse(service(true, "prod").isDevExposureActive(), "must never be active in prod");
        assertTrue(service(true, "dev").isDevExposureActive());
        assertTrue(service(true, "local").isDevExposureActive());
    }
}
