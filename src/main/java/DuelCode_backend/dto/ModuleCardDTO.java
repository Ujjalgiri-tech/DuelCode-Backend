package DuelCode_backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * A learning module card on the redesigned Level page. Every count comes from
 * the active question bank and the authenticated user's evaluated submissions.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ModuleCardDTO {
    private Long id;
    private String name;
    private String displayName;
    private String description;
    private String icon;
    private String tone;
    private long totalQuestions;
    private long easyCount;
    private long mediumCount;
    private long hardCount;
    private long solvedCount;
    private long attemptedCount;
    private int progressPercent;
    private Double overallAccuracy;
}
