package DuelCode_backend.integration;

import DuelCode_backend.dto.AuthResponse;
import DuelCode_backend.dto.EmailChangeVerifyRequest;
import DuelCode_backend.dto.OtpVerifyRequest;
import DuelCode_backend.dto.RegisterRequest;
import DuelCode_backend.dto.UserUpdateDTO;
import DuelCode_backend.exception.InvalidRequestException;
import DuelCode_backend.exception.ConflictException;
import DuelCode_backend.model.EmailVerification;
import DuelCode_backend.model.OtpVerification;
import DuelCode_backend.model.User;
import DuelCode_backend.repository.OtpVerificationRepository;
import DuelCode_backend.repository.UserRepository;
import DuelCode_backend.security.JwtService;
import DuelCode_backend.service.AuthService;
import DuelCode_backend.service.EmailChangeService;
import DuelCode_backend.service.EmailService;
import DuelCode_backend.service.EmailVerificationService;
import DuelCode_backend.service.ProfileImageService;
import DuelCode_backend.service.UserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.TestPropertySource;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.doAnswer;

@SpringBootTest
@TestPropertySource(properties = {
    "app.profile-image.dir=target/test-uploads/profile-images",
    "otp.dev-exposure.enabled=false"
})
class AccountSecurityIntegrationTest {

    @Autowired AuthService authService;
    @Autowired EmailVerificationService emailVerificationService;
    @Autowired EmailChangeService emailChangeService;
    @Autowired UserService userService;
    @Autowired ProfileImageService profileImageService;
    @Autowired UserRepository userRepository;
    @Autowired OtpVerificationRepository otpVerificationRepository;
    @Autowired JwtService jwtService;
    @MockBean EmailService emailService;

    private final Map<String, String> otps = new ConcurrentHashMap<>();

    @BeforeEach
    void captureOtp() {
        otps.clear();
        doAnswer(inv -> {
            otps.put(inv.getArgument(0) + "|" + inv.getArgument(2), inv.getArgument(1));
            return null;
        }).when(emailService).sendOtp(anyString(), anyString(), anyString(), any());
    }

    private RegisterRequest registerReq(String email, String password, String fullName) {
        RegisterRequest req = new RegisterRequest();
        req.setFullName(fullName);
        req.setEmail(email);
        req.setPassword(password);
        return req;
    }

    private User registerAndVerify(String email, String password) {
        authService.register(registerReq(email, password, "Test User"));
        String otp = otps.get(email + "|registration");
        assertNotNull(otp, "registration OTP must be generated");
        OtpVerifyRequest verify = new OtpVerifyRequest();
        verify.setEmail(email);
        verify.setOtp(otp);
        AuthResponse res = authService.completeRegistrationOtp(verify);
        assertNotNull(res.getToken());
        return userRepository.findByEmail(email).orElseThrow();
    }

    @Test
    void pendingRegistrationRetryReusesUserAndSupersedesOldOtp() {
        String email = unique("pending") + "@example.com";
        authService.register(registerReq(email, "Secret@123", "Pending User"));
        Long firstId = userRepository.findByEmail(email).orElseThrow().getId();
        String firstOtp = otps.get(email + "|registration");
        assertNotNull(firstOtp);
        assertFalse(userRepository.findByEmail(email).orElseThrow().isEmailVerified());

        // Retry registration for the same pending email: same row, new OTP only.
        authService.register(registerReq(email, "Secret@456", "Pending User Renamed"));
        assertEquals(firstId, userRepository.findByEmail(email).orElseThrow().getId(),
            "pending retry must not create a duplicate user");
        String secondOtp = otps.get(email + "|registration");
        assertNotNull(secondOtp);
        assertNotEquals(firstOtp, secondOtp, "resend must replace the previous OTP");

        OtpVerifyRequest old = new OtpVerifyRequest();
        old.setEmail(email);
        old.setOtp(firstOtp);
        assertThrows(InvalidRequestException.class, () -> authService.completeRegistrationOtp(old));

        OtpVerifyRequest fresh = new OtpVerifyRequest();
        fresh.setEmail(email);
        fresh.setOtp(secondOtp);
        AuthResponse verified = authService.completeRegistrationOtp(fresh);
        assertNotNull(verified.getToken());
        User active = userRepository.findByEmail(email).orElseThrow();
        assertTrue(active.isEmailVerified());
        assertEquals("Pending User Renamed", active.getFullName());

        // Duplicate registration after verification is rejected (HTTP 409 conflict).
        assertThrows(ConflictException.class,
            () -> authService.register(registerReq(email, "Secret@456", "Again")));

        List<OtpVerification> audit = otpVerificationRepository.findByEmailOrderByAttemptedAtDesc(email);
        assertTrue(audit.stream().anyMatch(a -> a.getStatus() == OtpVerification.Status.SUCCESS));
    }

    @Test
    void otpPurposeSeparationAndAttemptAudit() {
        String email = unique("purpose") + "@example.com";
        authService.register(registerReq(email, "Secret@123", "Purpose User"));
        String regOtp = otps.get(email + "|registration");

        // A registration OTP cannot reset a password.
        DuelCode_backend.dto.ResetPasswordRequest reset = new DuelCode_backend.dto.ResetPasswordRequest();
        reset.setEmail(email);
        reset.setOtp(regOtp);
        reset.setNewPassword("NewSecret@123");
        reset.setConfirmNewPassword("NewSecret@123");
        assertThrows(InvalidRequestException.class, () -> authService.resetPassword(reset));

        // Verify account, request reset code, send wrong code -> attempts + audit.
        OtpVerifyRequest verify = new OtpVerifyRequest();
        verify.setEmail(email);
        verify.setOtp(regOtp);
        authService.completeRegistrationOtp(verify);

        authService.requestPasswordReset(email);
        String resetOtp = otps.get(email + "|password-reset");
        assertNotNull(resetOtp);
        String wrong = "000000".equals(resetOtp) ? "111111" : "000000";
        reset.setOtp(wrong);
        assertThrows(InvalidRequestException.class, () -> authService.resetPassword(reset));

        EmailVerification challenge = emailVerificationService
            .listVerificationRecords(email).stream()
            .filter(r -> r.getPurpose() == EmailVerification.Purpose.PASSWORD_RESET)
            .findFirst().orElseThrow();
        assertEquals(1, challenge.getAttempts(), "wrong reset OTP must persist attempt count");
        List<OtpVerification> audit = otpVerificationRepository.findByEmailOrderByAttemptedAtDesc(email);
        assertTrue(audit.stream().anyMatch(a -> a.getPurpose() == EmailVerification.Purpose.PASSWORD_RESET
            && a.getStatus() == OtpVerification.Status.INCORRECT));

        // Correct reset OTP succeeds and is single-use.
        reset.setOtp(resetOtp);
        assertDoesNotThrow(() -> authService.resetPassword(reset));
        assertThrows(InvalidRequestException.class, () -> authService.resetPassword(reset));
        assertTrue(otpVerificationRepository.findByEmailOrderByAttemptedAtDesc(email).stream()
            .anyMatch(a -> a.getPurpose() == EmailVerification.Purpose.PASSWORD_RESET
                && a.getStatus() == OtpVerification.Status.REUSED));
    }

    @Test
    void emailChangeRequiresNewAddressOtpAndRefreshesIdentity() {
        String oldEmail = unique("old") + "@example.com";
        String newEmail = unique("new") + "@example.com";
        registerAndVerify(oldEmail, "Secret@123");

        emailChangeService.requestEmailChange(oldEmail, newEmail);
        assertTrue(userRepository.findByEmail(oldEmail).isPresent(), "email must not change before verification");
        assertTrue(userRepository.findByEmail(newEmail).isEmpty());
        String otp = otps.get(newEmail + "|email-change");
        assertNotNull(otp, "OTP must be sent to the NEW email");

        String wrong = "000000".equals(otp) ? "111111" : "000000";
        EmailChangeVerifyRequest wrongReq = new EmailChangeVerifyRequest();
        wrongReq.setNewEmail(newEmail);
        wrongReq.setOtp(wrong);
        assertThrows(InvalidRequestException.class,
            () -> emailChangeService.verifyEmailChange(oldEmail, newEmail, wrongReq.getOtp()));

        AuthResponse response = emailChangeService.verifyEmailChange(oldEmail, newEmail, otp);
        assertNotNull(response.getToken());
        assertEquals(newEmail, jwtService.extractUsername(response.getToken()),
            "refreshed JWT must use the new email");
        assertEquals(newEmail, response.getUser().getEmail());
        assertTrue(response.getUser().isEmailVerified());
        assertTrue(userRepository.findByEmail(oldEmail).isEmpty());
        assertTrue(userRepository.findByEmail(newEmail).isPresent());
        List<OtpVerification> audit = otpVerificationRepository.findByEmailOrderByAttemptedAtDesc(newEmail);
        assertTrue(audit.stream().anyMatch(a -> a.getPurpose() == EmailVerification.Purpose.EMAIL_CHANGE
            && a.getStatus() == OtpVerification.Status.SUCCESS));
    }

    @Test
    void emailChangeRejectsTakenEmailAndAnotherUsersOtp() {
        String emailA = unique("usera") + "@example.com";
        String emailB = unique("userb") + "@example.com";
        String target = unique("target") + "@example.com";
        registerAndVerify(emailA, "Secret@123");
        registerAndVerify(emailB, "Secret@123");

        emailChangeService.requestEmailChange(emailA, target);
        String otpForA = otps.get(target + "|email-change");
        assertNotNull(otpForA);
        // User B cannot verify user A's email-change OTP.
        assertThrows(InvalidRequestException.class,
            () -> emailChangeService.verifyEmailChange(emailB, target, otpForA));
        assertTrue(userRepository.findByEmail(target).isEmpty());

        // A verified account email cannot be taken by another account.
        assertThrows(InvalidRequestException.class,
            () -> emailChangeService.requestEmailChange(emailB, emailA));
    }

    @Test
    void profileUpdatesPersistAllEditableFields() {
        String email = unique("profile") + "@example.com";
        registerAndVerify(email, "Secret@123");
        UserUpdateDTO dto = UserUpdateDTO.builder()
            .fullName("Updated Name")
            .phone("+977 9800000000")
            .address("Kathmandu, Nepal")
            .build();
        var updated = userService.updateProfile(email, dto);
        assertEquals("Updated Name", updated.getFullName());
        assertEquals("+977 9800000000", updated.getPhone());
        assertEquals("Kathmandu, Nepal", updated.getAddress());
        User reloaded = userRepository.findByEmail(email).orElseThrow();
        assertEquals("Updated Name", reloaded.getFullName());
        assertEquals("+977 9800000000", reloaded.getPhone());
        assertEquals("Kathmandu, Nepal", reloaded.getAddress());
    }

    @Test
    void avatarUploadValidatesFormatsSizePersistsAndCleansUp() throws Exception {
        String email = unique("avatar") + "@example.com";
        registerAndVerify(email, "Secret@123");

        // Valid JPEG, PNG and WebP uploads.
        MockMultipartFile png = new MockMultipartFile("file", "a.png", "image/png", pngBytes());
        var first = profileImageService.updateAvatar(email, png);
        assertTrue(first.getProfilePicture().startsWith("/uploads/profile-images/"));
        Path firstFile = profileImageService.getStorageDirectory()
            .resolve(first.getProfilePicture().substring("/uploads/profile-images/".length()));
        assertTrue(Files.isRegularFile(firstFile));

        MockMultipartFile jpg = new MockMultipartFile("file", "b.jpg", "image/jpeg", jpegBytes());
        var second = profileImageService.updateAvatar(email, jpg);
        assertNotEquals(first.getProfilePicture(), second.getProfilePicture());
        assertFalse(Files.exists(firstFile), "old image must be cleaned up after replacement");
        assertTrue(second.getProfilePicture().endsWith(".jpg"));

        MockMultipartFile webp = new MockMultipartFile("file", "c.webp", "image/webp", webpBytes());
        var third = profileImageService.updateAvatar(email, webp);
        assertTrue(third.getProfilePicture().endsWith(".webp"));
        assertEquals(third.getProfilePicture(), userRepository.findByEmail(email).orElseThrow().getProfilePicture());

        // Remove avatar deletes the file and clears the reference.
        var cleared = profileImageService.removeAvatar(email);
        assertNull(cleared.getProfilePicture());
        Path webpFile = profileImageService.getStorageDirectory()
            .resolve(third.getProfilePicture().substring("/uploads/profile-images/".length()));
        assertFalse(Files.exists(webpFile));

        // Invalid type, malformed PNG, >10 MB and empty file are rejected.
        MockMultipartFile html = new MockMultipartFile("file", "x.html", "text/html",
            "<html><script>alert(1)</script></html>".getBytes(StandardCharsets.UTF_8));
        assertThrows(InvalidRequestException.class, () -> profileImageService.updateAvatar(email, html));
        byte[] badPng = new byte[]{ (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A, 1, 2, 3, 4 };
        assertThrows(InvalidRequestException.class, () -> profileImageService.updateAvatar(email,
            new MockMultipartFile("file", "bad.png", "image/png", badPng)));
        byte[] tooBig = new byte[10 * 1024 * 1024 + 1];
        tooBig[0] = (byte) 0xFF; tooBig[1] = (byte) 0xD8; tooBig[2] = (byte) 0xFF;
        InvalidRequestException sizeEx = assertThrows(InvalidRequestException.class,
            () -> profileImageService.updateAvatar(email,
                new MockMultipartFile("file", "big.jpg", "image/jpeg", tooBig)));
        assertTrue(sizeEx.getMessage().contains("10 MB"));
        assertThrows(InvalidRequestException.class, () -> profileImageService.updateAvatar(email,
            new MockMultipartFile("file", "empty.png", "image/png", new byte[0])));
    }

    private String unique(String prefix) {
        return prefix + "-" + System.nanoTime();
    }

    private byte[] pngBytes() throws Exception {
        BufferedImage image = new BufferedImage(4, 4, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "png", out);
        return out.toByteArray();
    }

    private byte[] jpegBytes() throws Exception {
        BufferedImage image = new BufferedImage(4, 4, BufferedImage.TYPE_INT_RGB);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        ImageIO.write(image, "jpg", out);
        return out.toByteArray();
    }

    private byte[] webpBytes() {
        byte[] b = new byte[20];
        b[0] = 'R'; b[1] = 'I'; b[2] = 'F'; b[3] = 'F';
        b[4] = 12; b[5] = 0; b[6] = 0; b[7] = 0;
        b[8] = 'W'; b[9] = 'E'; b[10] = 'B'; b[11] = 'P';
        b[12] = 'V'; b[13] = 'P'; b[14] = '8'; b[15] = ' ';
        b[16] = 4; b[17] = 0; b[18] = 0; b[19] = 0;
        return b;
    }
}
