package DuelCode_backend.integration;

import DuelCode_backend.Enum.ContestStatus;
import DuelCode_backend.Enum.Difficulty;
import DuelCode_backend.dto.OtpVerifyRequest;
import DuelCode_backend.dto.RegisterRequest;
import DuelCode_backend.exception.ResourceNotFoundException;
import DuelCode_backend.model.ChallengeInvitation;
import DuelCode_backend.model.Contest;
import DuelCode_backend.model.Problem;
import DuelCode_backend.model.User;
import DuelCode_backend.repository.ChallengeInvitationRepository;
import DuelCode_backend.repository.ContestRepository;
import DuelCode_backend.repository.ProblemRepository;
import DuelCode_backend.repository.UserRepository;
import DuelCode_backend.service.AccountDeletionService;
import DuelCode_backend.service.AuthService;
import DuelCode_backend.service.EmailService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;

import java.time.LocalDateTime;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@SpringBootTest
class AccountDeletionIntegrationTest {

    @Autowired AuthService authService;
    @Autowired AccountDeletionService accountDeletionService;
    @Autowired UserRepository userRepository;
    @Autowired ProblemRepository problemRepository;
    @Autowired ContestRepository contestRepository;
    @Autowired ChallengeInvitationRepository invitationRepository;
    @MockBean EmailService emailService;

    private User registerAndVerify(String prefix, String fullName) {
        String email = prefix + System.nanoTime() + "@example.com";
        RegisterRequest req = new RegisterRequest();
        req.setFullName(fullName);
        req.setEmail(email);
        req.setPassword("Delete@123");
        authService.register(req);
        ArgumentCaptor<String> otp = ArgumentCaptor.forClass(String.class);
        verify(emailService, atLeastOnce()).sendOtp(eq(email), otp.capture(), eq("registration"), any());
        OtpVerifyRequest verify = new OtpVerifyRequest();
        verify.setEmail(email);
        verify.setOtp(otp.getValue());
        authService.completeRegistrationOtp(verify);
        return userRepository.findByEmail(email).orElseThrow();
    }

    @Test
    void deletesOnlyTargetUserPreservesSharedRecordsAndAllowsReRegistration() {
        User target = registerAndVerify("target", "Target User");
        User other = registerAndVerify("other", "Other User");

        Problem sharedProblem = problemRepository.save(Problem.builder()
            .title("Shared Problem " + target.getId())
            .slug("shared-problem-" + target.getId() + "-" + System.nanoTime())
            .difficulty(Difficulty.EASY)
            .active(true)
            .createdBy(target)
            .build());
        Contest sharedContest = contestRepository.save(Contest.builder()
            .title("Shared Contest " + target.getId())
            .description("shared")
            .startTime(LocalDateTime.now().plusDays(1))
            .endTime(LocalDateTime.now().plusDays(2))
            .status(ContestStatus.UPCOMING)
            .createdBy(target)
            .build());
        invitationRepository.save(ChallengeInvitation.builder()
            .inviter(target).invitee(other).title("Duel").build());
        invitationRepository.save(ChallengeInvitation.builder()
            .inviter(other).invitee(target).title("Rematch").build());

        Map<String, Long> preview = accountDeletionService.previewUserDependencies(target.getId());
        assertEquals(1L, preview.get("problemsOwnedDetached"));
        assertEquals(1L, preview.get("contestsOwnedDetached"));
        assertEquals(2L, preview.get("challengeInvitations"));
        assertTrue(preview.get("userRoles") >= 1);

        AccountDeletionService.DeletionResult result = accountDeletionService.deleteUserAccount(target.getId());
        assertTrue(result.userDeleted());

        assertTrue(userRepository.findById(target.getId()).isEmpty(), "target user must be deleted");
        assertTrue(userRepository.findById(other.getId()).isPresent(), "other user must be preserved");
        assertTrue(userRepository.findByIdWithRoles(other.getId()).orElseThrow()
            .getRoles().stream().anyMatch(r -> "ROLE_USER".equals(r.getName())),
            "other user's roles must be preserved");

        Problem reloadedProblem = problemRepository.findById(sharedProblem.getId()).orElseThrow();
        assertNull(reloadedProblem.getCreatedBy(), "shared problem kept, ownership detached");
        Contest reloadedContest = contestRepository.findById(sharedContest.getId()).orElseThrow();
        assertNull(reloadedContest.getCreatedBy(), "shared contest kept, ownership detached");
        assertTrue(invitationRepository.findAll().stream()
            .noneMatch(i -> i.getInviter().getId().equals(target.getId())
                || i.getInvitee().getId().equals(target.getId())),
            "both inviter and invitee invitation sides for the deleted user must be removed");

        assertThrows(ResourceNotFoundException.class,
            () -> accountDeletionService.deleteUserAccount(target.getId()));

        // A previously deleted email can register again.
        RegisterRequest again = new RegisterRequest();
        again.setFullName("New Person");
        again.setEmail(result.email());
        again.setPassword("Delete@123");
        assertDoesNotThrow(() -> authService.register(again));
        assertTrue(userRepository.findByEmail(result.email()).isPresent());
    }
}
