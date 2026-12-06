package DuelCode_Backend.dto;

import DuelCode_Backend.model.Contest;
import DuelCode_Backend.Enum.ContestStatus;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ContestDTO {

    private Long id;
    private String title;
    private String description;
    private LocalDateTime startTime;
    private LocalDateTime endTime;
    private ContestStatus status;          // stored status
    private ContestStatus effectiveStatus; // derived from current time
    private Long createdById;
    private List<Long> problemIds;
    private List<Long> participantIds;
    private int participantCount;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public static ContestDTO from(Contest c) {
        if (c == null) {
            return null;
        }
        List<Long> problemIds = c.getProblems().stream().map(DuelCode_Backend.model.Problem::getId).sorted().toList();
        List<Long> participantIds = c.getParticipants().stream().map(DuelCode_Backend.model.User::getId).sorted().toList();
        return ContestDTO.builder()
            .id(c.getId())
            .title(c.getTitle())
            .description(c.getDescription())
            .startTime(c.getStartTime())
            .endTime(c.getEndTime())
            .status(c.getStatus())
            .effectiveStatus(c.effectiveStatus(LocalDateTime.now()))
            .createdById(c.getCreatedBy() == null ? null : c.getCreatedBy().getId())
            .problemIds(problemIds)
            .participantIds(participantIds)
            .participantCount(participantIds.size())
            .createdAt(c.getCreatedAt())
            .updatedAt(c.getUpdatedAt())
            .build();
    }
}
