package DuelCode_backend.dto;

import DuelCode_backend.model.Example;
import lombok.Builder;

@Builder
public record ExampleDTO(
    Long id,
    Integer ordinal,
    String title,
    String input,
    String output,
    String explanation
) {
    public static ExampleDTO from(Example e) {
        return ExampleDTO.builder()
            .id(e.getId())
            .ordinal(e.getOrdinal())
            .title(e.getTitle())
            .input(e.getInput())
            .output(e.getOutput())
            .explanation(e.getExplanation())
            .build();
    }
}
