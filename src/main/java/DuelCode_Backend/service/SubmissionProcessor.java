package DuelCode_Backend.service;

import DuelCode_Backend.exception.CodeExecutionException;
import DuelCode_Backend.exception.Judge0Exception;
import DuelCode_Backend.judge0.dto.Judge0Evaluation;
import DuelCode_Backend.judge0.service.Judge0Service;
import DuelCode_Backend.Enum.ExecutionStatus;
import DuelCode_Backend.model.Problem;
import DuelCode_Backend.Enum.ProgrammingLanguage;
import DuelCode_Backend.model.Submission;
import DuelCode_Backend.model.TestCase;
import DuelCode_Backend.Enum.Verdict;
import DuelCode_Backend.repository.SubmissionRepository;
import DuelCode_Backend.repository.TestCaseRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Asynchronous submission evaluation. Runs Judge0 evaluation off the request
 * thread and persists results. Hidden test cases are used only here.
 */
@Service
public class SubmissionProcessor {

    private static final Logger log = LoggerFactory.getLogger(SubmissionProcessor.class);

    private final SubmissionRepository submissionRepository;
    private final TestCaseRepository testCaseRepository;
    private final Judge0Service judge0Service;

    public SubmissionProcessor(SubmissionRepository submissionRepository,
                               TestCaseRepository testCaseRepository,
                               Judge0Service judge0Service) {
        this.submissionRepository = submissionRepository;
        this.testCaseRepository = testCaseRepository;
        this.judge0Service = judge0Service;
    }

    @Async("submissionExecutor")
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void processAsync(Long submissionId) {
        Submission submission = submissionRepository.findById(submissionId).orElse(null);
        if (submission == null) {
            return;
        }
        try {
            submission.setExecutionStatus(ExecutionStatus.PROCESSING);
            submissionRepository.save(submission);

            Problem problem = submission.getProblem();
            List<TestCase> testCases = testCaseRepository.findByProblemIdOrderByIdAsc(problem.getId());

            ProgrammingLanguage language = ProgrammingLanguage.fromName(submission.getProgrammingLanguage())
                .orElseThrow(() -> new IllegalStateException("Unsupported language: " + submission.getProgrammingLanguage()));

            double timeLimitSeconds = problem.getTimeLimit() != null ? problem.getTimeLimit() : 2.0;
            int memoryLimitKb = (problem.getMemoryLimit() != null ? problem.getMemoryLimit() : 256) * 1024;

            Judge0Evaluation evaluation = judge0Service.evaluate(
                submission.getSourceCode(), language, testCases, timeLimitSeconds, memoryLimitKb);

            submission.setVerdict(evaluation.verdict());
            submission.setExecutionTime(evaluation.executionTime());
            submission.setMemoryUsed(evaluation.memoryUsed());
            submission.setJudge0Token(evaluation.judge0Token());
            submission.setExecutionStatus(ExecutionStatus.COMPLETED);
            submissionRepository.save(submission);
        } catch (Judge0Exception | CodeExecutionException e) {
            log.warn("Submission {} evaluation failed: {}", submissionId, e.getMessage());
            submission.setVerdict(Verdict.INTERNAL_ERROR);
            submission.setExecutionStatus(ExecutionStatus.FAILED);
            submissionRepository.save(submission);
        } catch (Exception e) {
            log.error("Unexpected error evaluating submission {}", submissionId, e);
            submission.setVerdict(Verdict.INTERNAL_ERROR);
            submission.setExecutionStatus(ExecutionStatus.INTERNAL_ERROR);
            submissionRepository.save(submission);
        }
    }
}
