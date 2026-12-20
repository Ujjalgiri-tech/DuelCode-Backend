package DuelCode_backend.controller;

import DuelCode_backend.common.ApiResponse;
import DuelCode_backend.dto.*;
import DuelCode_backend.Enum.LevelStatus;
import DuelCode_backend.Enum.LearningLevel;
import DuelCode_backend.exception.ResourceNotFoundException;
import DuelCode_backend.exception.InvalidRequestException;
import DuelCode_backend.model.UserLevel;
import DuelCode_backend.model.User;
import DuelCode_backend.model.UserSkillProfile;
import DuelCode_backend.model.Submission;
import DuelCode_backend.Enum.Difficulty;
import DuelCode_backend.Enum.Verdict;
import DuelCode_backend.repository.UserLevelRepository;
import DuelCode_backend.service.AdaptiveLearningService;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@RestController
@RequestMapping("/api/levels")
public class LevelController {

    private final UserLevelRepository userLevelRepository;
    private final AdaptiveLearningService learningService;

    public LevelController(UserLevelRepository userLevelRepository, AdaptiveLearningService learningService) {
        this.userLevelRepository = userLevelRepository;
        this.learningService = learningService;
    }

    @GetMapping("/map")
    public ApiResponse<LevelMapDTO> getLevelMap(Authentication authentication) {
        String email = authentication.getName();
        User user = learningService.requireUser(email);

        List<UserLevel> userLevels = userLevelRepository.findByUserIdOrderByLevelNumberAsc(user.getId());

        LevelMapDTO map = new LevelMapDTO();
        map.setUserId(user.getId());

        LearningProfileDTO profile = learningService.getProfile(email);
        if (profile != null && profile.getOverallLevel() != null) {
            map.setOverallLevel(profile.getOverallLevel().name());
        } else {
            map.setOverallLevel("BEGINNER");
        }
        map.setOverallSkillScore(profile != null ? profile.getOverallSkillScore() : 0.0);

        for (UserLevel ul : userLevels) {
            // Convert String difficulty from UserLevel to Enum.Difficulty
            Difficulty diff = Difficulty.EASY;
            if (ul.getDifficulty() != null) {
                try {
                    diff = Difficulty.valueOf(ul.getDifficulty().toUpperCase());
                } catch (IllegalArgumentException e) {
                    diff = Difficulty.EASY;
                }
            }

            // Convert String levelStatus from UserLevel to model.LevelStatus
            DuelCode_backend.model.LevelStatus modelStatus = DuelCode_backend.model.LevelStatus.LOCKED;
            if (ul.getLevelStatus() != null) {
                try {
                    modelStatus = DuelCode_backend.model.LevelStatus.valueOf(ul.getLevelStatus().toUpperCase());
                } catch (IllegalArgumentException e) {
                    modelStatus = DuelCode_backend.model.LevelStatus.LOCKED;
                }
            }

            LevelNodeDTO node = new LevelNodeDTO(
                ul.getLevelNumber(),
                diff,
                modelStatus,
                ul.getQuestion() != null ? ul.getQuestion().getId() : null,
                ul.getRecommendationReason(),
                ul.getScore(),
                ul.getXpEarned(),
                ul.getAssignedAt(),
                ul.getCompletedAt()
            );
            map.getLevels().add(node);
        }

        map.getLevels().sort((a, b) -> Integer.compare(a.getLevelNumber(), b.getLevelNumber()));

        UserLevel activeLevel = userLevelRepository.findActiveLevel(user.getId());
        if (activeLevel != null) {
            map.setCurrentLevelNumber(activeLevel.getLevelNumber());
            map.setCurrentStatus(activeLevel.getLevelStatus());
        }

        return ApiResponse.success(map);
    }

    @GetMapping("/current")
    public ApiResponse<LevelDetailDTO> getCurrentLevel(Authentication authentication) {
        String email = authentication.getName();
        User user = learningService.requireUser(email);

        UserLevel activeLevel = userLevelRepository.findActiveLevel(user.getId());

        LevelDetailDTO detail = new LevelDetailDTO();

        if (activeLevel == null) {
            detail.setStatus(LevelStatus.LOCKED);
            return ApiResponse.success(detail);
        }

        // Convert String difficulty from UserLevel to Enum.Difficulty
        Difficulty diff = Difficulty.EASY;
        if (activeLevel.getDifficulty() != null) {
            try {
                diff = Difficulty.valueOf(activeLevel.getDifficulty().toUpperCase());
            } catch (IllegalArgumentException e) {
                diff = Difficulty.EASY;
            }
        }
        detail.setDifficulty(diff);

        // Convert String levelStatus from UserLevel to model.LevelStatus
        LevelStatus status = LevelStatus.LOCKED;
        if (activeLevel.getLevelStatus() != null) {
            try {
                status = LevelStatus.valueOf(activeLevel.getLevelStatus().toUpperCase());
            } catch (IllegalArgumentException e) {
                status = LevelStatus.LOCKED;
            }
        }
        detail.setStatus(status);

        detail.setLevelNumber(activeLevel.getLevelNumber());
        detail.setQuestionId(activeLevel.getQuestion() != null ? activeLevel.getQuestion().getId() : null);
        detail.setRecommendationReason(activeLevel.getRecommendationReason());
        detail.setScore(activeLevel.getScore());
        detail.setXpEarned(activeLevel.getXpEarned());
        detail.setAssignedAt(activeLevel.getAssignedAt());
        detail.setCompletedAt(activeLevel.getCompletedAt());

        return ApiResponse.success(detail);
    }

    @PostMapping("/start")
    public ApiResponse<AssessmentStartDTO> startLevel(Authentication authentication) {
        String email = authentication.getName();
        return ApiResponse.success(learningService.startAssessment(email));
    }

    @GetMapping("/{levelNumber}")
    public ApiResponse<LevelDetailDTO> getLevelDetails(
            @PathVariable("levelNumber") Integer levelNumber,
            Authentication authentication) {

        String email = authentication.getName();
        User user = learningService.requireUser(email);

        Optional<UserLevel> optional = userLevelRepository.findByUserIdAndLevelNumber(user.getId(), levelNumber);
        UserLevel userLevel = optional.orElseThrow(() -> new ResourceNotFoundException("Level " + levelNumber + " not found for user " + email));

        LevelDetailDTO detail = new LevelDetailDTO();
        detail.setLevelNumber(userLevel.getLevelNumber());

        // Convert String difficulty from UserLevel to Enum.Difficulty
        Difficulty diff = Difficulty.EASY;
        if (userLevel.getDifficulty() != null) {
            try {
                diff = Difficulty.valueOf(userLevel.getDifficulty().toUpperCase());
            } catch (IllegalArgumentException e) {
                diff = Difficulty.EASY;
            }
        }
        detail.setDifficulty(diff);

        // Convert String levelStatus from UserLevel to model.LevelStatus
        LevelStatus status = LevelStatus.LOCKED;
        if (userLevel.getLevelStatus() != null) {
            try {
                status = LevelStatus.valueOf(userLevel.getLevelStatus().toUpperCase());
            } catch (IllegalArgumentException e) {
                status = LevelStatus.LOCKED;
            }
        }
        detail.setStatus(status);

        detail.setQuestionId(userLevel.getQuestion() != null ? userLevel.getQuestion().getId() : null);
        detail.setRecommendationReason(userLevel.getRecommendationReason());
        detail.setScore(userLevel.getScore());
        detail.setXpEarned(userLevel.getXpEarned());
        detail.setAssignedAt(userLevel.getAssignedAt());
        detail.setCompletedAt(userLevel.getCompletedAt());

        return ApiResponse.success(detail);
    }

    @PostMapping("/{levelNumber}/run")
    public ApiResponse<CodeExecutionResponse> runLevelCode(
            @PathVariable("levelNumber") Integer levelNumber,
            @RequestBody CodeExecutionRequest request,
            Authentication authentication) {

        String email = authentication.getName();
        User user = learningService.requireUser(email);

        Optional<UserLevel> optional = userLevelRepository.findByUserIdAndLevelNumber(user.getId(), levelNumber);
        UserLevel userLevel = optional.orElseThrow(() -> new ResourceNotFoundException("Level " + levelNumber + " not found"));

        if (userLevel.getQuestion() == null) {
            throw new InvalidRequestException("Level " + levelNumber + " has no associated question");
        }

        CodeExecutionRequest execRequest = CodeExecutionRequest.builder()
            .sourceCode(request.getSourceCode())
            .languageId(request.getLanguageId())
            .input(request.getInput())
            .timeLimitSeconds(request.getTimeLimitSeconds())
            .memoryLimitMb(request.getMemoryLimitMb())
            .build();

        return ApiResponse.success(CodeExecutionResponse.builder()
            .statusId(0)
            .status("PENDING")
            .build());
    }

    @PostMapping("/{levelNumber}/submit")
    public ApiResponse<SubmissionDTO> submitLevelSolution(
            @PathVariable("levelNumber") Integer levelNumber,
            @RequestBody SubmitSolutionRequest request,
            Authentication authentication) {

        String email = authentication.getName();
        User user = learningService.requireUser(email);

        Optional<UserLevel> optional = userLevelRepository.findByUserIdAndLevelNumber(user.getId(), levelNumber);
        UserLevel userLevel = optional.orElseThrow(() -> new ResourceNotFoundException("Level " + levelNumber + " not found"));

        if (userLevel.getQuestion() == null) {
            throw new InvalidRequestException("Level " + levelNumber + " has no associated question");
        }

        SubmissionDTO submitted = SubmissionDTO.builder()
            .programmingLanguage(request.getProgrammingLanguage())
            .build();

        this.checkLevelProgression(user, userLevel, submitted);

        return ApiResponse.success(submitted);
    }

    @GetMapping("/{levelNumber}/result")
    public ApiResponse<LevelResultDTO> getLevelResult(
            @PathVariable("levelNumber") Integer levelNumber,
            Authentication authentication) {

        String email = authentication.getName();
        User user = learningService.requireUser(email);

        Optional<UserLevel> optional = userLevelRepository.findByUserIdAndLevelNumber(user.getId(), levelNumber);
        UserLevel userLevel = optional.orElseThrow(() -> new ResourceNotFoundException("Level " + levelNumber + " not found"));

        LevelResultDTO result = new LevelResultDTO();
        result.setLevelNumber(userLevel.getLevelNumber());

        // Convert String levelStatus from UserLevel to model.LevelStatus
        LevelStatus rstatus = LevelStatus.LOCKED;
        if (userLevel.getLevelStatus() != null) {
            try {
                rstatus = LevelStatus.valueOf(userLevel.getLevelStatus().toUpperCase());
            } catch (IllegalArgumentException e) {
                rstatus = LevelStatus.LOCKED;
            }
        }
        result.setStatus(rstatus);

        // Convert String difficulty from UserLevel to Enum.Difficulty
        Difficulty rdiff = Difficulty.EASY;
        if (userLevel.getDifficulty() != null) {
            try {
                rdiff = Difficulty.valueOf(userLevel.getDifficulty().toUpperCase());
            } catch (IllegalArgumentException e) {
                rdiff = Difficulty.EASY;
            }
        }
        result.setDifficulty(rdiff);

        result.setQuestionId(userLevel.getQuestion() != null ? userLevel.getQuestion().getId() : null);
        result.setScore(userLevel.getScore());
        result.setXpEarned(userLevel.getXpEarned());
        result.setCompletedAt(userLevel.getCompletedAt());

        return ApiResponse.success(result);
    }

    private void checkLevelProgression(User user, UserLevel completedLevel, SubmissionDTO submission) {
        // 1. Recompute the user's skill profile from the new submission
        UserSkillProfile profile = learningService.recompute(user);

        // 2. Determine the next level based on performance
        LearningLevel newLevel = determineNextLevel(profile, completedLevel.getLevelNumber());

        // 3. Create the next user level assignment
        Integer nextLevelNumber = completedLevel.getLevelNumber() + 1;

        // Check if we should create a new level or if the user already has it
        Optional<UserLevel> existingNext = userLevelRepository.findByUserIdAndLevelNumber(user.getId(), nextLevelNumber);

        if (existingNext.isEmpty()) {
            // Create new level assignment
            UserLevel nextLevel = UserLevel.builder()
                .user(user)
                .levelNumber(nextLevelNumber)
                .difficulty(newLevel != null ? newLevel.name().toLowerCase() : "EASY")
                .levelStatus(LevelStatus.LOCKED.name())
                .recommendationReason(generateRecommendationReason(profile, newLevel))
                .assignedAt(LocalDateTime.now())
                .build();

            userLevelRepository.save(nextLevel);
        } else {
            // Update existing level status if progression criteria are met
            if (shouldUnlockNextLevel(profile, completedLevel.getLevelNumber())) {
                existingNext.get().setLevelStatus(LevelStatus.AVAILABLE.name());
                existingNext.get().setRecommendationReason(generateRecommendationReason(profile, newLevel));
                userLevelRepository.save(existingNext.get());
            }
        }
    }

    private double calculateOptimizationScore(Double executionTime, Integer timeLimit) {
        if (executionTime == null || timeLimit == null || timeLimit <= 0) {
            return 0.5; // neutral
        }
        double ratio = executionTime / timeLimit;
        if (ratio <= 0.1) return 1.0; // Excellent
        if (ratio <= 0.25) return 0.8; // Very good
        if (ratio <= 0.5) return 0.6; // Good
        if (ratio <= 1.0) return 0.4; // Acceptable
        return 0.2; // Poor
    }

    private double calculateAttemptsScore() {
        return 0.8; // default neutral
    }

    private double calculateSolvingTimeScore() {
        return 0.5;
    }

    private double calculateRecentPerformanceScore(User user) {
        List<Submission> subs = learningService.userSubmissions(user.getId());
        List<Submission> done = subs.stream()
            .filter(s -> s.getVerdict() != null &&
                (s.getVerdict() == Verdict.ACCEPTED || s.getVerdict() == Verdict.WRONG_ANSWER))
            .limit(3)
            .collect(Collectors.toList());

        if (done.size() < 2) return 0.3; // not enough data

        long accepted = done.stream().filter(s -> s.getVerdict() == Verdict.ACCEPTED).count();
        return (double) accepted / done.size();
    }

    private LearningLevel determineNextLevel(UserSkillProfile profile, int currentLevelNumber) {
        double score = profile.getOverallSkillScore() != null ? profile.getOverallSkillScore() : 0.0;
        LearningLevel currentLevel = profile.getOverallLevel();

        if (score >= 80.0 && currentLevel.ordinal() >= LearningLevel.INTERMEDIATE.ordinal()) {
            return LearningLevel.ADVANCED;
        } else if (score >= 60.0 && currentLevel.ordinal() < LearningLevel.ADVANCED.ordinal()) {
            return LearningLevel.INTERMEDIATE;
        } else if (score < 40.0) {
            return LearningLevel.BEGINNER;
        }

        return currentLevel;
    }

    private boolean shouldUnlockNextLevel(UserSkillProfile profile, int currentLevelNumber) {
        double score = profile.getOverallSkillScore() != null ? profile.getOverallSkillScore() : 0.0;
        return score >= 65.0;
    }

    private String generateRecommendationReason(UserSkillProfile profile, LearningLevel newLevel) {
        if (newLevel == null) return "Based on your performance, the next level is at a similar difficulty.";

        String levelName = newLevel.name().toLowerCase();
        double accuracy = profile.getOverallAccuracy() != null ? profile.getOverallAccuracy() * 100 : 0.0;
        double skillScore = profile.getOverallSkillScore() != null ? profile.getOverallSkillScore() : 0.0;
        return "Based on your " + (int) accuracy + "% accuracy and " +
            (int) skillScore + " skill score, your next level focuses on " + levelName + " concepts.";
    }
}