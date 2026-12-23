package DuelCode_backend.dto;

import DuelCode_backend.model.CodingSession;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CodingSessionDTO {

    private Long id;
    private Long problemId;
    private LocalDateTime startedAt;
    private LocalDateTime firstEditAt;
    private LocalDateTime lastActivityAt;
    private Integer activeSeconds;
    private Boolean paused;
    private String status;
    private Integer runCount;
    private Integer submitCount;
    private Integer pauseSeconds;
    private LocalDateTime updatedAt;

    public static CodingSessionDTO from(CodingSession s) {
        if (s == null) return null;
        return CodingSessionDTO.builder()
            .id(s.getId())
            .problemId(s.getProblem() == null ? null : s.getProblem().getId())
            .startedAt(s.getStartedAt())
            .firstEditAt(s.getFirstEditAt())
            .lastActivityAt(s.getLastActivityAt())
            .activeSeconds(s.getActiveSeconds())
            .paused(s.getPaused())
            .status(s.getStatus())
            .runCount(s.getRunCount())
            .submitCount(s.getSubmitCount())
            .pauseSeconds(s.getPauseSeconds())
            .updatedAt(s.getUpdatedAt())
            .build();
    }
}
