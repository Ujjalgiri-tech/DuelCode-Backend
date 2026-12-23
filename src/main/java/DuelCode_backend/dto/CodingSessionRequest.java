package DuelCode_backend.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** Timer/session sync payload from the coding workspace (client-measured active time). */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CodingSessionRequest {

    @NotNull(message = "problemId is required.")
    private Long problemId;

    private LocalDateTime startedAt;
    private LocalDateTime firstEditAt;
    private LocalDateTime lastActivityAt;

    @Min(value = 0, message = "activeSeconds must be >= 0")
    @Max(value = 86_400, message = "activeSeconds is too large")
    private Integer activeSeconds;

    private Boolean paused;
    private String status;
    private Integer runCount;
    private Integer submitCount;
    private Integer pauseSeconds;
}
