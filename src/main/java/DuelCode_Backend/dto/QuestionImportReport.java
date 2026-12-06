package DuelCode_Backend.dto;

import lombok.Builder;

import java.util.ArrayList;
import java.util.List;

/**
 * Result of a question-bank import run.
 *
 * @param inserted number of new questions created
 * @param skipped number of questions skipped (already present / duplicate slug+title in batch)
 * @param rejected number of questions rejected (invalid data)
 * @param errors per-question rejection messages (no hidden test data)
 */
@Builder
public record QuestionImportReport(
    int inserted,
    int skipped,
    int rejected,
    int totalProcessed,
    List<String> errors
) {
    public static QuestionImportReport of(int inserted, int skipped, int rejected, int totalProcessed, List<String> errors) {
        return new QuestionImportReport(inserted, skipped, rejected, totalProcessed,
            errors == null ? new ArrayList<>() : errors);
    }
}
