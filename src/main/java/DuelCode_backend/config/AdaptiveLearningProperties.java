package DuelCode_backend.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * All tunable thresholds/weights for the adaptive learning engine.
 * Bound from `learning.*` properties (env-overridable in application.properties).
 */
@ConfigurationProperties(prefix = "learning")
public class AdaptiveLearningProperties {

    // ---- Initial assessment ----
    /** Completed submissions required to finish the initial assessment. */
    private int assessmentQuestionCount = 5;
    /** Minimum completed submissions before a non-BEGINNER level may be claimed. */
    private int minSubmissionsForLevel = 3;
    /** Minimum completed submissions before ADVANCED may be claimed. */
    private int minSubmissionsForAdvanced = 8;
    /** Minimum distinct HARD problems solved before EXPERT may be claimed. */
    private int minHardSolvedForExpert = 3;
    /** Minimum completed submissions before EXPERT may be claimed. */
    private int minSubmissionsForExpert = 15;

    // ---- Skill score weights (must roughly sum to 100) ----
    private double weightTestCaseAccuracy = 40.0;
    private double weightAcceptanceRate = 30.0;
    private double weightDifficultySolved = 20.0;
    private double weightErrorAvoidance = 10.0;

    // ---- Level thresholds (skill score lower bounds) ----
    private double levelBasicMinScore = 25.0;
    private double levelIntermediateMinScore = 45.0;
    private double levelAdvancedMinScore = 65.0;
    private double levelExpertMinScore = 82.0;

    // ---- Recommendation behaviour ----
    /** Topic accuracy below this (with evidence) counts as "weak". */
    private double weakTopicAccuracyThreshold = 0.60;
    /** Overall accuracy at/above this with slow execution triggers efficiency practice. */
    private double optimizationAccuracyThreshold = 0.80;
    /** Accepted-run executionTime/timeLimit ratio above this counts as slow. */
    private double slowExecutionTimeRatio = 0.50;
    /** Recent-run acceptance rate that steps difficulty up. */
    private double stepUpAcceptanceRate = 0.80;
    /** Recent-run acceptance rate that steps difficulty down. */
    private double stepDownAcceptanceRate = 0.34;
    /** How many most-recent completed submissions define "recent performance". */
    private int recentWindowSize = 5;
    /** Failed attempts on one problem beyond this deprioritise re-recommending it. */
    private int maxAttemptsBeforeDeprioritise = 3;

    public int getAssessmentQuestionCount() { return assessmentQuestionCount; }
    public void setAssessmentQuestionCount(int assessmentQuestionCount) { this.assessmentQuestionCount = assessmentQuestionCount; }
    public int getMinSubmissionsForLevel() { return minSubmissionsForLevel; }
    public void setMinSubmissionsForLevel(int minSubmissionsForLevel) { this.minSubmissionsForLevel = minSubmissionsForLevel; }
    public int getMinSubmissionsForAdvanced() { return minSubmissionsForAdvanced; }
    public void setMinSubmissionsForAdvanced(int minSubmissionsForAdvanced) { this.minSubmissionsForAdvanced = minSubmissionsForAdvanced; }
    public int getMinHardSolvedForExpert() { return minHardSolvedForExpert; }
    public void setMinHardSolvedForExpert(int minHardSolvedForExpert) { this.minHardSolvedForExpert = minHardSolvedForExpert; }
    public int getMinSubmissionsForExpert() { return minSubmissionsForExpert; }
    public void setMinSubmissionsForExpert(int minSubmissionsForExpert) { this.minSubmissionsForExpert = minSubmissionsForExpert; }

    public double getWeightTestCaseAccuracy() { return weightTestCaseAccuracy; }
    public void setWeightTestCaseAccuracy(double weightTestCaseAccuracy) { this.weightTestCaseAccuracy = weightTestCaseAccuracy; }
    public double getWeightAcceptanceRate() { return weightAcceptanceRate; }
    public void setWeightAcceptanceRate(double weightAcceptanceRate) { this.weightAcceptanceRate = weightAcceptanceRate; }
    public double getWeightDifficultySolved() { return weightDifficultySolved; }
    public void setWeightDifficultySolved(double weightDifficultySolved) { this.weightDifficultySolved = weightDifficultySolved; }
    public double getWeightErrorAvoidance() { return weightErrorAvoidance; }
    public void setWeightErrorAvoidance(double weightErrorAvoidance) { this.weightErrorAvoidance = weightErrorAvoidance; }

    public double getLevelBasicMinScore() { return levelBasicMinScore; }
    public void setLevelBasicMinScore(double levelBasicMinScore) { this.levelBasicMinScore = levelBasicMinScore; }
    public double getLevelIntermediateMinScore() { return levelIntermediateMinScore; }
    public void setLevelIntermediateMinScore(double levelIntermediateMinScore) { this.levelIntermediateMinScore = levelIntermediateMinScore; }
    public double getLevelAdvancedMinScore() { return levelAdvancedMinScore; }
    public void setLevelAdvancedMinScore(double levelAdvancedMinScore) { this.levelAdvancedMinScore = levelAdvancedMinScore; }
    public double getLevelExpertMinScore() { return levelExpertMinScore; }
    public void setLevelExpertMinScore(double levelExpertMinScore) { this.levelExpertMinScore = levelExpertMinScore; }

    public double getWeakTopicAccuracyThreshold() { return weakTopicAccuracyThreshold; }
    public void setWeakTopicAccuracyThreshold(double weakTopicAccuracyThreshold) { this.weakTopicAccuracyThreshold = weakTopicAccuracyThreshold; }
    public double getOptimizationAccuracyThreshold() { return optimizationAccuracyThreshold; }
    public void setOptimizationAccuracyThreshold(double optimizationAccuracyThreshold) { this.optimizationAccuracyThreshold = optimizationAccuracyThreshold; }
    public double getSlowExecutionTimeRatio() { return slowExecutionTimeRatio; }
    public void setSlowExecutionTimeRatio(double slowExecutionTimeRatio) { this.slowExecutionTimeRatio = slowExecutionTimeRatio; }
    public double getStepUpAcceptanceRate() { return stepUpAcceptanceRate; }
    public void setStepUpAcceptanceRate(double stepUpAcceptanceRate) { this.stepUpAcceptanceRate = stepUpAcceptanceRate; }
    public double getStepDownAcceptanceRate() { return stepDownAcceptanceRate; }
    public void setStepDownAcceptanceRate(double stepDownAcceptanceRate) { this.stepDownAcceptanceRate = stepDownAcceptanceRate; }
    public int getRecentWindowSize() { return recentWindowSize; }
    public void setRecentWindowSize(int recentWindowSize) { this.recentWindowSize = recentWindowSize; }
    public int getMaxAttemptsBeforeDeprioritise() { return maxAttemptsBeforeDeprioritise; }
    public void setMaxAttemptsBeforeDeprioritise(int maxAttemptsBeforeDeprioritise) { this.maxAttemptsBeforeDeprioritise = maxAttemptsBeforeDeprioritise; }
}
