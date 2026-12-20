package DuelCode_backend.dto;

import DuelCode_backend.Enum.Difficulty;
import DuelCode_backend.Enum.Verdict;
import DuelCode_backend.Enum.LevelStatus;
import java.time.LocalDateTime;

/**
 * DTO for level execution results.
 */
public class LevelResultDTO {

    private Integer levelNumber;
    
    private LevelStatus status;
    
    private Difficulty difficulty;
    
    private Long questionId;
    
    private Double score;
    
    private Integer xpEarned;
    
    private LocalDateTime completedAt;
    
    private Double correctnessScore;
    
    private Double optimizationScore;
    
    private Double attemptsScore;
    
    private Double solvingTimeScore;
    
    private Double recentPerformanceScore;
    
    private Double finalScore;
    
    private Verdict verdict;
    
    private Integer passedTestCases;
    
    private Integer totalTestCases;
    
    /** Default constructor */
    public LevelResultDTO() {
    }
    
    /** Constructor with parameters */
    public LevelResultDTO(Integer levelNumber, LevelStatus difficulty, Difficulty difficulty2, Long questionId, Double score, Integer xpEarned, LocalDateTime completedAt, Double correctnessScore, Double optimizationScore, Double attemptsScore, Double solvingTimeScore, Double recentPerformanceScore, Double finalScore, Verdict verdict, Integer passedTestCases, Integer totalTestCases) {
        this.levelNumber = levelNumber;
        this.status = difficulty;
        this.difficulty = difficulty2;
        this.questionId = questionId;
        this.score = score;
        this.xpEarned = xpEarned;
        this.completedAt = completedAt;
        this.correctnessScore = correctnessScore;
        this.optimizationScore = optimizationScore;
        this.attemptsScore = attemptsScore;
        this.solvingTimeScore = solvingTimeScore;
        this.recentPerformanceScore = recentPerformanceScore;
        this.finalScore = finalScore;
        this.verdict = verdict;
        this.passedTestCases = passedTestCases;
        this.totalTestCases = totalTestCases;
    }
    
    // Getters and setters
    public Integer getLevelNumber() { return levelNumber; }
    public void setLevelNumber(Integer levelNumber) { this.levelNumber = levelNumber; }
    
    public LevelStatus getStatus() { return status; }
    public void setStatus(LevelStatus status) { this.status = status; }
    
    public Difficulty getDifficulty() { return difficulty; }
    public void setDifficulty(Difficulty difficulty) { this.difficulty = difficulty; }
    
    public Long getQuestionId() { return questionId; }
    public void setQuestionId(Long questionId) { this.questionId = questionId; }
    
    public Double getScore() { return score; }
    public void setScore(Double score) { this.score = score; }
    
    public Integer getXpEarned() { return xpEarned; }
    public void setXpEarned(Integer xpEarned) { this.xpEarned = xpEarned; }
    
    public LocalDateTime getCompletedAt() { return completedAt; }
    public void setCompletedAt(LocalDateTime completedAt) { this.completedAt = completedAt; }
    
    public Double getCorrectnessScore() { return correctnessScore; }
    public void setCorrectnessScore(Double correctnessScore) { this.correctnessScore = correctnessScore; }
    
    public Double getOptimizationScore() { return optimizationScore; }
    public void setOptimizationScore(Double optimizationScore) { this.optimizationScore = optimizationScore; }
    
    public Double getAttemptsScore() { return attemptsScore; }
    public void setAttemptsScore(Double attemptsScore) { this.attemptsScore = attemptsScore; }
    
    public Double getSolvingTimeScore() { return solvingTimeScore; }
    public void setSolvingTimeScore(Double solvingTimeScore) { this.solvingTimeScore = solvingTimeScore; }
    
    public Double getRecentPerformanceScore() { return recentPerformanceScore; }
    public void setRecentPerformanceScore(Double recentPerformanceScore) { this.recentPerformanceScore = recentPerformanceScore; }
    
    public Double getFinalScore() { return finalScore; }
    public void setFinalScore(Double finalScore) { this.finalScore = finalScore; }
    
    public Verdict getVerdict() { return verdict; }
    public void setVerdict(Verdict verdict) { this.verdict = verdict; }
    
    public Integer getPassedTestCases() { return passedTestCases; }
    public void setPassedTestCases(Integer passedTestCases) { this.passedTestCases = passedTestCases; }
    
    public Integer getTotalTestCases() { return totalTestCases; }
    public void setTotalTestCases(Integer totalTestCases) { this.totalTestCases = totalTestCases; }
}