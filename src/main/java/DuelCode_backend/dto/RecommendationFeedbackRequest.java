package DuelCode_backend.dto;

import jakarta.validation.constraints.Pattern;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** POST /api/learning/recommendation/feedback body. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class RecommendationFeedbackRequest {

    private Long recommendationId;

    /** SKIP = dismiss this recommendation and serve the next one. */
    @Pattern(regexp = "SKIP", message = "Unsupported feedback action")
    private String action;
}
