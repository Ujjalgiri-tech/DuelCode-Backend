package DuelCode_backend.dto;

import DuelCode_backend.model.UserLevel;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Builder;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/**
 * DTO for the user's level progression map.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class LevelMapDTO {

    private Long userId;

    private String overallLevel;

    private Double overallSkillScore;

    /** List of level nodes in the progression map. */
    private List<LevelNodeDTO> levels;

    private Integer currentLevelNumber;

    private String currentStatus;
}