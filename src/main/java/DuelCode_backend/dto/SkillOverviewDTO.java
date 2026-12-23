package DuelCode_backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/** Combined adaptive skill evaluation + analytics payload for the dashboard. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SkillOverviewDTO {

    private List<SkillRatingDTO> skills;
    private CodingPerformanceDTO performance;
    private List<SkillRecommendationDTO> recommendations;
}
