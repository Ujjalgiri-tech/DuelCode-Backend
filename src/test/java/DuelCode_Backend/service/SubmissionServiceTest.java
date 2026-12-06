package DuelCode_Backend.service;

import DuelCode_Backend.dto.SubmissionRequest;
import DuelCode_Backend.exception.InvalidRequestException;
import DuelCode_Backend.exception.ResourceNotFoundException;
import DuelCode_Backend.model.*;
import DuelCode_Backend.Enum.*;
import DuelCode_Backend.repository.SubmissionRepository;
import DuelCode_Backend.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.security.access.AccessDeniedException;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SubmissionServiceTest {

    @Mock SubmissionRepository submissionRepository;
    @Mock UserRepository userRepository;
    @Mock SubmissionPersister submissionPersister;
    @Mock SubmissionProcessor submissionProcessor;
    @Mock DuelCode_Backend.repository.ProblemRepository problemRepository;
    @Mock DuelCode_Backend.repository.TestCaseRepository testCaseRepository;
    @Mock DuelCode_Backend.repository.SubmissionResultRepository submissionResultRepository;
    @Mock DuelCode_Backend.judge0.service.Judge0Service judge0Service;
    @Mock LanguageService languageService;
    @Mock ExecutionRateLimiter rateLimiter;

    private SubmissionService service() {
        return new SubmissionService(submissionRepository, userRepository, submissionPersister, submissionProcessor,
            problemRepository, testCaseRepository, submissionResultRepository, judge0Service, languageService, rateLimiter);
    }

    private Submission submission(long id, long userId) {
        return Submission.builder().id(id)
            .user(User.builder().id(userId).email("u" + userId + "@e.com").username("u" + userId).build())
            .problem(Problem.builder().id(1L).build()).sourceCode("c").programmingLanguage("JAVA").build();
    }

    @Test
    void submitPersistsAndKicksOffAsync() {
        when(submissionPersister.persistPending(eq("u@e.com"), any())).thenReturn(5L);
        Submission s = submission(5, 1);
        when(submissionRepository.findById(5L)).thenReturn(Optional.of(s));

        var req = SubmissionRequest.builder().problemId(1L).sourceCode("print(1)").programmingLanguage("PYTHON").build();
        var dto = service().submit("u@e.com", req);

        assertEquals(5L, dto.getId());
        verify(submissionPersister).persistPending(eq("u@e.com"), eq(req));
        verify(submissionProcessor).processAsync(5L);
    }

    @Test
    void getSubmissionOwner() {
        when(submissionRepository.findById(1L)).thenReturn(Optional.of(submission(1, 7)));
        assertEquals(1L, service().getSubmission(1L, "u7@e.com", false).getId());
    }

    @Test
    void getSubmissionForbiddenForOtherUser() {
        when(submissionRepository.findById(1L)).thenReturn(Optional.of(submission(1, 7)));
        assertThrows(AccessDeniedException.class, () -> service().getSubmission(1L, "someoneelse@e.com", false));
    }

    @Test
    void getSubmissionAdminCanViewAny() {
        when(submissionRepository.findById(1L)).thenReturn(Optional.of(submission(1, 7)));
        assertEquals(1L, service().getSubmission(1L, "admin@e.com", true).getId());
    }

    @Test
    void getSubmissionNotFound() {
        when(submissionRepository.findById(1L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service().getSubmission(1L, "x@e.com", true));
    }

    @Test
    void userSubmissionsRestrictedToSelfUnlessAdmin() {
        User requester = User.builder().id(7L).email("u7@e.com").username("u7").build();
        when(userRepository.findByEmail("u7@e.com")).thenReturn(Optional.of(requester));
        when(submissionRepository.findByUserId(anyLong(), any())).thenReturn(new PageImpl<>(java.util.List.of()));
        // own -> ok
        service().getUserSubmissions(7L, PageRequest.of(0, 10), false, "u7@e.com");
        // other -> forbidden
        assertThrows(AccessDeniedException.class, () -> service().getUserSubmissions(8L, PageRequest.of(0, 10), false, "u7@e.com"));
        // admin -> ok
        service().getUserSubmissions(8L, PageRequest.of(0, 10), true, "admin@e.com");
    }

    @Test
    void historyForCurrentUser() {
        User u = User.builder().id(7L).email("u7@e.com").username("u7").build();
        when(userRepository.findByEmail("u7@e.com")).thenReturn(Optional.of(u));
        when(submissionRepository.findByUserId(eq(7L), any())).thenReturn(new PageImpl<>(java.util.List.of(submission(1, 7))));
        var page = service().getSubmissionHistory("u7@e.com", PageRequest.of(0, 10));
        assertEquals(1, page.getContent().size());
    }
}
