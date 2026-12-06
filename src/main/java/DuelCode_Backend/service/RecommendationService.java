package DuelCode_Backend.service;

import DuelCode_Backend.Enum.Difficulty;
import DuelCode_Backend.Enum.Verdict;
import DuelCode_Backend.dto.ProblemDTO;
import DuelCode_Backend.model.Problem;
import DuelCode_Backend.model.Submission;
import DuelCode_Backend.model.User;
import DuelCode_Backend.repository.ProblemRepository;
import DuelCode_Backend.repository.SubmissionRepository;
import DuelCode_Backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.*;
import java.util.stream.Collectors;

/**
 * Transparent RULE-BASED adaptive recommendation service (NOT a black-box AI
 * model; we never label a static random pick as AI-powered). Considers skill
 * level, previous submissions, accepted vs rejected answers, module-wise
 * performance, difficulty, repeated mistakes, and topics requiring improvement.
 *
 * Recommendation logic is modular so a real AI model/API can be integrated
 * later behind this interface.
 */
@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class RecommendationService {

    private final UserRepository userRepository;
    private final ProblemRepository problemRepository;
    private final SubmissionRepository submissionRepository;

    public Optional<ProblemDTO> recommendNext(String userEmail) {
        User user = userRepository.findByEmail(userEmail).orElse(null);
        if (user == null) return Optional.empty();

        List<Submission> subs = submissionRepository.findByUserId(user.getId());
        List<Problem> allProblems = problemRepository.findAll();
        if (allProblems.isEmpty()) return Optional.empty();

        Set<Long> solvedProblemIds = subs.stream()
            .filter(s -> s.getVerdict() == Verdict.ACCEPTED)
            .map(s -> s.getProblem() == null ? null : s.getProblem().getId())
            .filter(Objects::nonNull).collect(Collectors.toSet());

        // module-wise performance
        Map<Long, long[]> moduleStats = new HashMap<>(); // [accepted, total]
        for (Submission s : subs) {
            if (s.getProblem() == null || s.getProblem().getModule() == null) continue;
            long moduleId = s.getProblem().getModule().getId();
            long[] arr = moduleStats.computeIfAbsent(moduleId, k -> new long[2]);
            arr[1]++;
            if (s.getVerdict() == Verdict.ACCEPTED) arr[0]++;
        }
        // repeated mistakes: rejected verdicts
        Map<Long, long[]> moduleMistakes = new HashMap<>(); // [mistakes, total]
        for (Submission s : subs) {
            if (s.getProblem() == null || s.getProblem().getModule() == null) continue;
            long moduleId = s.getProblem().getModule().getId();
            long[] arr = moduleMistakes.computeIfAbsent(moduleId, k -> new long[2]);
            arr[1]++;
            if (s.getVerdict() != Verdict.ACCEPTED && s.getVerdict() != Verdict.PENDING) arr[0]++;
        }

        // weakest module = highest mistake rate (needs improvement), with at least 1 attempt
        Long weakModuleId = null;
        double weakest = -1;
        for (Map.Entry<Long, long[]> e : moduleMistakes.entrySet()) {
            long mistakes = e.getValue()[0];
            long total = e.getValue()[1];
            if (total == 0) continue;
            double rate = (double) mistakes / total;
            if (rate > weakest) { weakest = rate; weakModuleId = e.getKey(); }
        }

        // skill level inferred from accepted count
        long accepted = subs.stream().filter(s -> s.getVerdict() == Verdict.ACCEPTED).count();
        Difficulty targetDifficulty = accepted < 3 ? Difficulty.EASY
            : accepted < 10 ? Difficulty.MEDIUM : Difficulty.HARD;

        List<Problem> unsolved = allProblems.stream()
            .filter(p -> !solvedProblemIds.contains(p.getId())).collect(Collectors.toList());
        if (unsolved.isEmpty()) return Optional.of(ProblemDTO.from(allProblems.get(0)));

        // 1) prefer a problem in the weakest module at appropriate difficulty
        final Long weakestModuleId = weakModuleId;
        if (weakestModuleId != null) {
            Optional<Problem> pick = unsolved.stream()
                .filter(p -> p.getModule() != null && p.getModule().getId().equals(weakestModuleId))
                .filter(p -> p.getDifficulty() == targetDifficulty || p.getDifficulty() == Difficulty.EASY)
                .findFirst();
            if (pick.isPresent()) return Optional.of(ProblemDTO.from(pick.get()));
        }

        // 2) prefer appropriate difficulty among unsolved
        Optional<Problem> pick = unsolved.stream().filter(p -> p.getDifficulty() == targetDifficulty).findFirst();
        if (pick.isPresent()) return Optional.of(ProblemDTO.from(pick.get()));

        // 3) first unsolved easy
        Optional<Problem> easy = unsolved.stream().filter(p -> p.getDifficulty() == Difficulty.EASY).findFirst();
        if (easy.isPresent()) return Optional.of(ProblemDTO.from(easy.get()));

        return Optional.of(ProblemDTO.from(unsolved.get(0)));
    }
}
