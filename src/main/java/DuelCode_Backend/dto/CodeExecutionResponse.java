package DuelCode_Backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Result of executing code through Judge0. Mirrors the actual sandbox result;
 * no hidden test data is ever included.
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CodeExecutionResponse {

    /** Judge0 submission token. */
    private String token;

    /** Program standard output. */
    private String stdout;

    /** Program standard error. */
    private String stderr;

    /** Compiler output (for compilation errors). */
    private String compileOutput;

    /** Judge0 status id (e.g. 3 accepted, 6 compilation error). */
    private Integer statusId;

    /** Judge0 status description / verdict name. */
    private String status;

    /** Execution time in seconds. */
    private Double time;

    /** Memory used in kilobytes. */
    private Integer memory;

    /** Judge0 numeric language id used. */
    private Integer languageId;

    /** Optional Judge0 message. */
    private String message;
}
