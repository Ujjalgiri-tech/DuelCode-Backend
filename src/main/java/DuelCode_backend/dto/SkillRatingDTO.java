package DuelCode_backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** Per-skill rating calculated from the sliding window of eligible official attempts. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SkillRatingDTO {

    private String skill;
    /** Recency- and difficulty-weighted accuracy, percent 0..100. */
    private Double accuracy;
    /** Evidence-adjusted mastery 0..100: accuracy * (1 - exp(-n / masteryScale)) * 100. */
    private Double mastery;
    /** INSUFFICIENT_DATA, LOW, MEDIUM or HIGH. */
    private String confidence;
    /** IMPROVING, STABLE, DECLINING, NEEDS_PRACTICE, LEARNING or INSUFFICIENT_DATA. */
    private String trend;
    /** Eligible attempts inside the window after per-problem deduplication. */
    private Integer sampleCount;
    /** Weighted accuracy of the most recent attempts (percent), or null. */
    private Double recentAccuracy;
    /** Weighted accuracy of older attempts in the window (percent), or null. */
    private Double historicalAccuracy;
    private LocalDateTime lastEvaluatedAt;
}
