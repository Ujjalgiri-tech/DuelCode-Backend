package DuelCode_Backend.service;

import DuelCode_Backend.dto.TestCaseRequest;
import DuelCode_Backend.exception.ResourceNotFoundException;
import DuelCode_Backend.model.Problem;
import DuelCode_Backend.model.TestCase;
import DuelCode_Backend.repository.ProblemRepository;
import DuelCode_Backend.repository.TestCaseRepository;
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
class TestCaseServiceTest {

    @Mock TestCaseRepository testCaseRepository;
    @Mock ProblemRepository problemRepository;

    private TestCaseService service() { return new TestCaseService(testCaseRepository, problemRepository); }

    private Problem problem() { return Problem.builder().id(1L).title("t").build(); }

    @Test
    void publicReturnsOnlySampleTestCases() {
        when(problemRepository.existsById(1L)).thenReturn(true);
        when(testCaseRepository.findByProblemIdAndIsSampleTrue(1L)).thenReturn(List.of(
            TestCase.builder().id(1L).problem(problem()).input("i").expectedOutput("o").isSample(true).build()));
        var samples = service().getSampleTestCases(1L);
        assertEquals(1, samples.size());
        assertTrue(samples.get(0).isSample());
    }

    @Test
    void hiddenTestCaseNotReturnedPublicly() {
        TestCase hidden = TestCase.builder().id(9L).problem(problem()).input("secret").expectedOutput("x").isSample(false).build();
        when(testCaseRepository.findById(9L)).thenReturn(Optional.of(hidden));
        // includeHidden=false -> 404
        assertThrows(ResourceNotFoundException.class, () -> service().getTestCase(9L, false));
    }

    @Test
    void hiddenTestCaseAvailableToAdminAndEvaluation() {
        TestCase hidden = TestCase.builder().id(9L).problem(problem()).input("secret").expectedOutput("x").isSample(false).build();
        when(testCaseRepository.findById(9L)).thenReturn(Optional.of(hidden));
        assertNotNull(service().getTestCase(9L, true));
    }

    @Test
    void evaluationIncludesHidden() {
        when(testCaseRepository.findByProblemIdOrderByIdAsc(1L)).thenReturn(List.of(
            TestCase.builder().id(1L).problem(problem()).isSample(true).build(),
            TestCase.builder().id(2L).problem(problem()).isSample(false).build()));
        assertEquals(2, service().getEvaluationTestCases(1L).size());
    }

    @Test
    void createTestCase() {
        when(problemRepository.findById(1L)).thenReturn(Optional.of(problem()));
        when(testCaseRepository.save(any())).thenAnswer(i -> i.getArgument(0));
        var dto = service().createTestCase(TestCaseRequest.builder()
            .problemId(1L).input("in").expectedOutput("out").isSample(true).build());
        assertEquals(1L, dto.getProblemId());
        assertTrue(dto.isSample());
    }

    @Test
    void createTestCaseProblemMustExist() {
        when(problemRepository.findById(99L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service().createTestCase(TestCaseRequest.builder()
            .problemId(99L).input("i").expectedOutput("o").isSample(false).build()));
    }

    @Test
    void deleteTestCase() {
        when(testCaseRepository.existsById(1L)).thenReturn(true);
        service().deleteTestCase(1L);
        verify(testCaseRepository).deleteById(1L);
    }
}
