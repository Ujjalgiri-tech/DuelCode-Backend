package DuelCode_Backend.service;

import DuelCode_Backend.dto.TestCaseDTO;
import DuelCode_Backend.dto.TestCaseRequest;
import DuelCode_Backend.exception.ResourceNotFoundException;
import DuelCode_Backend.model.Problem;
import DuelCode_Backend.model.TestCase;
import DuelCode_Backend.repository.ProblemRepository;
import DuelCode_Backend.repository.TestCaseRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Test case management. Public APIs expose only PUBLIC SAMPLE test cases;
 * hidden test cases are used exclusively by the backend during evaluation and
 * are never returned through public endpoints. Admin endpoints manage all cases.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class TestCaseService {

    private final TestCaseRepository testCaseRepository;
    private final ProblemRepository problemRepository;

    /** PUBLIC: returns only sample test cases for a problem. */
    public List<TestCaseDTO> getSampleTestCases(Long problemId) {
        ensureProblem(problemId);
        return testCaseRepository.findByProblemIdAndIsSampleTrue(problemId).stream()
            .map(TestCaseDTO::from).toList();
    }

    /** ADMIN/internal: returns all test cases including hidden. */
    public List<TestCaseDTO> getAllTestCases(Long problemId) {
        ensureProblem(problemId);
        return testCaseRepository.findByProblemIdOrderByIdAsc(problemId).stream()
            .map(TestCaseDTO::from).toList();
    }

    /** Internal for evaluation (includes hidden). Never exposed publicly. */
    public List<TestCase> getEvaluationTestCases(Long problemId) {
        return testCaseRepository.findByProblemIdOrderByIdAsc(problemId);
    }

    public TestCaseDTO getTestCase(Long id, boolean includeHidden) {
        TestCase tc = testCaseRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Test case not found with id: " + id));
        if (!includeHidden && !tc.isSample()) {
            // Hidden test cases must never be returned through public APIs.
            throw new ResourceNotFoundException("Test case not found with id: " + id);
        }
        return TestCaseDTO.from(tc);
    }

    @Transactional
    public TestCaseDTO createTestCase(TestCaseRequest request) {
        Problem problem = problemRepository.findById(request.getProblemId())
            .orElseThrow(() -> new ResourceNotFoundException("Problem not found with id: " + request.getProblemId()));
        TestCase tc = TestCase.builder()
            .problem(problem)
            .input(request.getInput() == null ? "" : request.getInput())
            .expectedOutput(request.getExpectedOutput() == null ? "" : request.getExpectedOutput())
            .isSample(Boolean.TRUE.equals(request.getIsSample()))
            .build();
        return TestCaseDTO.from(testCaseRepository.save(tc));
    }

    @Transactional
    public TestCaseDTO updateTestCase(Long id, TestCaseRequest request) {
        TestCase tc = testCaseRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Test case not found with id: " + id));
        if (request.getInput() != null) {
            tc.setInput(request.getInput());
        }
        if (request.getExpectedOutput() != null) {
            tc.setExpectedOutput(request.getExpectedOutput());
        }
        if (request.getIsSample() != null) {
            tc.setSample(request.getIsSample());
        }
        if (request.getProblemId() != null && request.getProblemId().equals(tc.getProblem().getId())) {
            // problem unchanged; nothing to do
        }
        return TestCaseDTO.from(testCaseRepository.save(tc));
    }

    @Transactional
    public void deleteTestCase(Long id) {
        if (!testCaseRepository.existsById(id)) {
            throw new ResourceNotFoundException("Test case not found with id: " + id);
        }
        testCaseRepository.deleteById(id);
    }

    private void ensureProblem(Long problemId) {
        if (!problemRepository.existsById(problemId)) {
            throw new ResourceNotFoundException("Problem not found with id: " + problemId);
        }
    }
}
