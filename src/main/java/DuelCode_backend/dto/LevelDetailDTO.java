package DuelCode_backend.dto;

import DuelCode_backend.Enum.Difficulty;
import DuelCode_backend.Enum.LevelStatus;
import java.time.LocalDateTime;

/**
 * DTO for detailed level information.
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
    
    /** Default constructor */
    public LevelDetailDTO() {
    }
    
    /** Constructor with parameters */
    public LevelDetailDTO(Integer levelNumber, Difficulty difficulty, LevelStatus status, Long questionId, String recommendationReason, Double score, Integer xpEarned, LocalDateTime assignedAt, LocalDateTime completedAt) {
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
    
    // Getters and setters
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
    
    /** Helper method to get display text for the status. */
    public String getStatusDisplay() {
        return status != null ? status.name() : "Not started";
    }
    
    /** Helper method to get color class for the status. */
    public String getStatusClass() {
        if (status == null) return "unknown";
        switch (status) {
            case LOCKED: return "locked";
            case AVAILABLE: return "available";
            case IN_PROGRESS: return "in-progress";
            case COMPLETED: return "completed";
            case MASTERED: return "mastered";
            default: return "unknown";
        }
    }
    
    /** Helper method to check if the level can be started. */
    public boolean canStart() {
        if (status == LevelStatus.LOCKED) return false;
        if (status == LevelStatus.IN_PROGRESS) return true;
        if (status == LevelStatus.AVAILABLE) return true;
        if (status == LevelStatus.COMPLETED) return false;
        if (status == LevelStatus.MASTERED) return false;
        return false;
    }
    
    /** Helper method to check if the level is completed. */
    public boolean isCompleted() {
        return LevelStatus.COMPLETED.equals(status);
    }
    
    /** Helper method to check if the level is mastered. */
    public boolean isMastered() {
        return LevelStatus.MASTERED.equals(status);
    }
}