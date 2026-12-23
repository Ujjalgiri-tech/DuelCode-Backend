package DuelCode_backend.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Tunable parameters for the sliding-window skill evaluation engine
 * ({@code skills.*} in application.properties).
 */
@ConfigurationProperties(prefix = "skills")
public class SkillEvaluationProperties {

    /** Maximum eligible attempts kept per skill window. */
    private int windowSize = 20;
    /** Most recent attempts used for the "recent" window and trend. */
    private int recentWindowSize = 5;
    /** Recency decay lambda per day: recencyWeight = exp(-lambda * ageDays). */
    private double recencyLambda = 0.05;
    /** Minimum attempts before a skill leaves "insufficient data". */
    private int confidenceLowMin = 3;
    /** Minimum attempts for medium confidence. */
    private int confidenceMediumMin = 8;
    /** Minimum attempts for high confidence. */
    private int confidenceHighMin = 15;
    /** Scale in mastery = accuracy * (1 - exp(-n / masteryScale)) * 100. */
    private double masteryScale = 6.0;
    /** Attempt weight per problem difficulty. */
    private double difficultyWeightEasy = 1.0;
    private double difficultyWeightMedium = 1.5;
    private double difficultyWeightHard = 2.0;
    /** Accuracy below this (with enough evidence) marks a skill "needs practice". */
    private double needsPracticeAccuracy = 0.50;
    /** Minimum recent-minus-historical delta to call a skill improving/declining. */
    private double improvingDelta = 0.08;
    /** Maximum learning recommendations returned. */
    private int maxRecommendations = 3;

    public int getWindowSize() { return windowSize; }
    public void setWindowSize(int windowSize) { this.windowSize = windowSize; }
    public int getRecentWindowSize() { return recentWindowSize; }
    public void setRecentWindowSize(int recentWindowSize) { this.recentWindowSize = recentWindowSize; }
    public double getRecencyLambda() { return recencyLambda; }
    public void setRecencyLambda(double recencyLambda) { this.recencyLambda = recencyLambda; }
    public int getConfidenceLowMin() { return confidenceLowMin; }
    public void setConfidenceLowMin(int confidenceLowMin) { this.confidenceLowMin = confidenceLowMin; }
    public int getConfidenceMediumMin() { return confidenceMediumMin; }
    public void setConfidenceMediumMin(int confidenceMediumMin) { this.confidenceMediumMin = confidenceMediumMin; }
    public int getConfidenceHighMin() { return confidenceHighMin; }
    public void setConfidenceHighMin(int confidenceHighMin) { this.confidenceHighMin = confidenceHighMin; }
    public double getMasteryScale() { return masteryScale; }
    public void setMasteryScale(double masteryScale) { this.masteryScale = masteryScale; }
    public double getDifficultyWeightEasy() { return difficultyWeightEasy; }
    public void setDifficultyWeightEasy(double difficultyWeightEasy) { this.difficultyWeightEasy = difficultyWeightEasy; }
    public double getDifficultyWeightMedium() { return difficultyWeightMedium; }
    public void setDifficultyWeightMedium(double difficultyWeightMedium) { this.difficultyWeightMedium = difficultyWeightMedium; }
    public double getDifficultyWeightHard() { return difficultyWeightHard; }
    public void setDifficultyWeightHard(double difficultyWeightHard) { this.difficultyWeightHard = difficultyWeightHard; }
    public double getNeedsPracticeAccuracy() { return needsPracticeAccuracy; }
    public void setNeedsPracticeAccuracy(double needsPracticeAccuracy) { this.needsPracticeAccuracy = needsPracticeAccuracy; }
    public double getImprovingDelta() { return improvingDelta; }
    public void setImprovingDelta(double improvingDelta) { this.improvingDelta = improvingDelta; }
    public int getMaxRecommendations() { return maxRecommendations; }
    public void setMaxRecommendations(int maxRecommendations) { this.maxRecommendations = maxRecommendations; }
}
