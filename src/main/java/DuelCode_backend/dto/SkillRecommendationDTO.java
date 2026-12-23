package DuelCode_backend.dto;

import DuelCode_backend.Enum.Difficulty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** "Your Next Best Challenge" entry derived from real skill evaluation data. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SkillRecommendationDTO {

    private Long problemId;
    private String title;
    private Difficulty difficulty;
    private String skill;
    private String reason;
    private String objective;
    /** Skill mastery (0..100) used to pick this problem, or null for a baseline pick. */
    private Double mastery;
    /** Skill recent accuracy (0..100), or null. */
    private Double accuracy;
}
