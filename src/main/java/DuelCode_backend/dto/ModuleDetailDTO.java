package DuelCode_backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.List;

/** Module detail page payload: card metadata plus only this module's questions grouped by difficulty. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class ModuleDetailDTO {
    private ModuleCardDTO module;
    private List<ModuleQuestionDTO> easyQuestions;
    private List<ModuleQuestionDTO> mediumQuestions;
    private List<ModuleQuestionDTO> hardQuestions;
}
