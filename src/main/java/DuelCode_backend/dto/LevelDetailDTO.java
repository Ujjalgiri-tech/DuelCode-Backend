package DuelCode_backend.dto;

import DuelCode_backend.Enum.Difficulty;
import DuelCode_backend.model.LevelStatus;
import java.time.LocalDateTime;
import java.util.List;

/**
 * DTO for detailed level information: level overview (catalog content) plus
 * the user's personalized status, assigned question and progression metadata.
 */
public class LevelDetailDTO {

    private Integer levelNumber;
    private Difficulty difficulty;
    private LevelStatus status;
    private Long questionId;
    private String recommendationReason;
    private Double score;
    private Integer xpEarned;
    private LocalDateTime assignedAt;
    private LocalDateTime completedAt;

    private String title;
    private String description;
    private List<String> learningObjectives;
    private List<String> requiredSkills;
    private Integer xpReward;
    private Integer stars;
    private Integer availableChallenges;
    private String moduleName;
    private String questionTitle;
    private Difficulty questionDifficulty;
    private String questionModuleName;
    private String unlockRequirement;
    private Integer nextLevelNumber;
    private String nextLevelTitle;

    public LevelDetailDTO() {
    }

    /** Backward-compatible constructor. */
    public LevelDetailDTO(Integer levelNumber, Difficulty difficulty, LevelStatus status, Long questionId,
                          String recommendationReason, Double score, Integer xpEarned,
                          LocalDateTime assignedAt, LocalDateTime completedAt) {
        this.levelNumber = levelNumber;
        this.difficulty = difficulty;
        this.status = status;
        this.questionId = questionId;
        this.recommendationReason = recommendationReason;
        this.score = score;
        this.xpEarned = xpEarned;
        this.assignedAt = assignedAt;
        this.completedAt = completedAt;
    }

    public Integer getLevelNumber() { return levelNumber; }
    public void setLevelNumber(Integer levelNumber) { this.levelNumber = levelNumber; }

    public Difficulty getDifficulty() { return difficulty; }
    public void setDifficulty(Difficulty difficulty) { this.difficulty = difficulty; }

    public LevelStatus getStatus() { return status; }
    public void setStatus(LevelStatus status) { this.status = status; }

    public Long getQuestionId() { return questionId; }
    public void setQuestionId(Long questionId) { this.questionId = questionId; }

    public String getRecommendationReason() { return recommendationReason; }
    public void setRecommendationReason(String recommendationReason) { this.recommendationReason = recommendationReason; }

    public Double getScore() { return score; }
    public void setScore(Double score) { this.score = score; }

    public Integer getXpEarned() { return xpEarned; }
    public void setXpEarned(Integer xpEarned) { this.xpEarned = xpEarned; }

    public LocalDateTime getAssignedAt() { return assignedAt; }
    public void setAssignedAt(LocalDateTime assignedAt) { this.assignedAt = assignedAt; }

    public LocalDateTime getCompletedAt() { return completedAt; }
    public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }

    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public List<String> getLearningObjectives() { return learningObjectives; }
    public void setLearningObjectives(List<String> learningObjectives) { this.learningObjectives = learningObjectives; }

    public List<String> getRequiredSkills() { return requiredSkills; }
    public void setRequiredSkills(List<String> requiredSkills) { this.requiredSkills = requiredSkills; }

    public Integer getXpReward() { return xpReward; }
    public void setXpReward(Integer xpReward) { this.xpReward = xpReward; }

    public Integer getStars() { return stars; }
    public void setStars(Integer stars) { this.stars = stars; }

    public Integer getAvailableChallenges() { return availableChallenges; }
    public void setAvailableChallenges(Integer availableChallenges) { this.availableChallenges = availableChallenges; }

    public String getModuleName() { return moduleName; }
    public void setModuleName(String moduleName) { this.moduleName = moduleName; }

    public String getQuestionTitle() { return questionTitle; }
    public void setQuestionTitle(String questionTitle) { this.questionTitle = questionTitle; }

    public Difficulty getQuestionDifficulty() { return questionDifficulty; }
    public void setQuestionDifficulty(Difficulty questionDifficulty) { this.questionDifficulty = questionDifficulty; }

    public String getQuestionModuleName() { return questionModuleName; }
    public void setQuestionModuleName(String questionModuleName) { this.questionModuleName = questionModuleName; }

    public String getUnlockRequirement() { return unlockRequirement; }
    public void setUnlockRequirement(String unlockRequirement) { this.unlockRequirement = unlockRequirement; }

    public Integer getNextLevelNumber() { return nextLevelNumber; }
    public void setNextLevelNumber(Integer nextLevelNumber) { this.nextLevelNumber = nextLevelNumber; }

    public String getNextLevelTitle() { return nextLevelTitle; }
    public void setNextLevelTitle(String nextLevelTitle) { this.nextLevelTitle = nextLevelTitle; }

    public String getStatusDisplay() {
        return status != null ? status.name() : "Not started";
    }

    public String getStatusClass() {
        if (status == null) return "unknown";
        return switch (status) {
            case LOCKED -> "locked";
            case AVAILABLE -> "available";
            case IN_PROGRESS -> "in-progress";
            case COMPLETED -> "completed";
            case MASTERED -> "mastered";
            default -> "unknown";
        };
    }

    public boolean canStart() {
        return status == LevelStatus.AVAILABLE || status == LevelStatus.IN_PROGRESS;
    }

    public boolean isCompleted() {
        return status == LevelStatus.COMPLETED || status == LevelStatus.MASTERED;
    }

    public boolean isMastered() {
        return LevelStatus.MASTERED.equals(status);
    }
}
