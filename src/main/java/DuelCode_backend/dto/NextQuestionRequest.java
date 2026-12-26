package DuelCode_backend.dto;

import lombok.Data;

/** Request body for advancing a sequential module session. */
@Data
public class NextQuestionRequest {
    /** The currently assigned question the client believes it is advancing from. */
    private Long currentProblemId;
}
