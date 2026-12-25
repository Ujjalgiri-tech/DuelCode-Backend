package DuelCode_backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Structured debugging guidance. Never contains hidden test-case data. */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class DebugSuggestionResponse {

    /** Compilation Error, Runtime Error, Wrong Answer, Time Limit Exceeded, etc. */
    private String category;
    /** Line number from actual diagnostics only; null when not reliably available. */
    private Integer lineNumber;
    private String problemExplanation;
    private String suggestedFix;
    private String learningTip;
    /** Raw diagnostics that were available to the user (compiler/runtime output). */
    private String diagnostics;
    /** Optional complete replacement code; only present when a provider returns one. */
    private String suggestedCode;
    private boolean aiGenerated;
    private boolean fallback;
    private String fallbackMessage;
}
