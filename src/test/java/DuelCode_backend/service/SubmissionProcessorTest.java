package DuelCode_backend.service;

import DuelCode_backend.judge0.dto.Judge0Evaluation;
import DuelCode_backend.judge0.service.Judge0Service;
import DuelCode_backend.model.*;
import DuelCode_backend.Enum.*;
import DuelCode_backend.repository.SubmissionRepository;
import DuelCode_backend.repository.SubmissionResultRepository;
import DuelCode_backend.repository.TestCaseRepository;
import DuelCode_backend.service.AdaptiveLearningService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class SubmissionProcessorTest {

    @Mock SubmissionRepository submissionRepository;
    @Mock TestCaseRepository testCaseRepository;
    @Mock SubmissionResultRepository submissionResultRepository;
    @Mock Judge0Service judge0Service;
    @Mock LanguageService languageService;
    @Mock AdaptiveLearningService adaptiveLearningService;
    @Mock LevelService levelService;

    private SubmissionProcessor processor() {
        return new SubmissionProcessor(submissionRepository, testCaseRepository, submissionResultRepository,
            judge0Service, languageService, adaptiveLearningService, levelService);
    }

    private Submission pending() {
        Problem p = Problem.builder().id(1L).timeLimit(2).memoryLimit(256).build();
        return Submission.builder().id(1L).problem(p).sourceCode("code").programmingLanguage("JAVA")
            .executionStatus(ExecutionStatus.PENDING).verdict(Verdict.PENDING).build();
    }

    private void stubLanguage() {
        when(languageService.toCanonical("JAVA")).thenReturn(Optional.of(ProgrammingLanguage.JAVA));
        when(languageService.resolveJudge0LanguageId(ProgrammingLanguage.JAVA)).thenReturn(62);
    }

    @Test
    void processesAndPersistsAcceptedVerdict() {
        Submission s = pending();
        when(submissionRepository.findById(1L)).thenReturn(Optional.of(s));
        when(testCaseRepository.findByProblemIdOrderByIdAsc(1L)).thenReturn(List.of(TestCase.builder().expectedOutput("o").build()));
        stubLanguage();
        when(judge0Service.evaluate(anyString(), eq(62), anyList(), anyDouble(), anyInt()))
            .thenReturn(Judge0Evaluation.of(Verdict.ACCEPTED, 0.05, 2048, "tok", "accepted"));

        processor().processAsync(1L);

        verify(submissionRepository, atLeastOnce()).save(argThat(sub ->
            sub.getVerdict() == Verdict.ACCEPTED
                && sub.getExecutionStatus() == ExecutionStatus.COMPLETED
                && sub.getJudge0Token().equals("tok")
                && sub.getMemoryUsed() == 2048));
    }

    @Test
    void judge0FailureMarksInternalError() {
        Submission s = pending();
        when(submissionRepository.findById(1L)).thenReturn(Optional.of(s));
        when(testCaseRepository.findByProblemIdOrderByIdAsc(1L)).thenReturn(List.of(TestCase.builder().build()));
        stubLanguage();
        when(judge0Service.evaluate(anyString(), anyInt(), anyList(), anyDouble(), anyInt()))
            .thenThrow(new DuelCode_backend.exception.Judge0Exception("down"));

        processor().processAsync(1L);

        verify(submissionRepository, atLeastOnce()).save(argThat(sub ->
            sub.getVerdict() == Verdict.INTERNAL_ERROR && sub.getExecutionStatus() == ExecutionStatus.FAILED));
    }

    @Test
    void missingSubmissionIsNoOp() {
        when(submissionRepository.findById(99L)).thenReturn(Optional.empty());
        assertDoesNotThrow(() -> processor().processAsync(99L));
        verify(submissionRepository, never()).save(any());
    }

    @Test
    void hiddenTestCasesUsedForEvaluation() {
        Submission s = pending();
        when(submissionRepository.findById(1L)).thenReturn(Optional.of(s));
        List<TestCase> cases = List.of(TestCase.builder().isSample(true).build(), TestCase.builder().isSample(false).build());
        when(testCaseRepository.findByProblemIdOrderByIdAsc(1L)).thenReturn(cases);
        stubLanguage();
        when(judge0Service.evaluate(anyString(), anyInt(), anyList(), anyDouble(), anyInt()))
            .thenReturn(Judge0Evaluation.of(Verdict.WRONG_ANSWER, null, null, null, null));
        processor().processAsync(1L);
        verify(judge0Service).evaluate(anyString(), anyInt(), eq(cases), anyDouble(), anyInt());
    }
}
