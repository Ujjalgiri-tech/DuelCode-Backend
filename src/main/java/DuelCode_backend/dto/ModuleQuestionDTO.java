package DuelCode_backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** One question row on a module detail page, with the signed-in user's solved flag. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ModuleQuestionDTO {
    private Long id;
    private String title;
    private String slug;
    private String difficulty;
    private Integer timeLimit;
    private Boolean solved;
    private java.util.List<String> tags;
}
