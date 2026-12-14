package DuelCode_backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** POST /api/learning/assessment/start response bundle. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class AssessmentStartDTO {
    private LearningSessionDTO session;
    private RecommendationDTO recommendation;
    private LearningProfileDTO profile;
}
