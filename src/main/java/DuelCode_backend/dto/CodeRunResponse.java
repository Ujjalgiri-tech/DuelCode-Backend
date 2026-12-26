package DuelCode_backend.dto;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Result of running code once through OnlineCompiler.io (custom input only). */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class CodeRunResponse {

    private boolean success;
    private String stdout;
    private String stderr;
    /** Compiler output when the provider reported a compilation failure. */
    private String compilationOutput;
    private String message;
    /** Execution wall time in seconds (provider "time"). */
    private Double executionTime;
    /** Peak memory in kilobytes (provider "memory"). */
    private Integer memory;
    private Integer exitCode;
    /** Human readable status: Accepted, Compilation Error, Runtime Error, Time Limit Exceeded, Memory Limit Exceeded. */
    private String status;
    private String language;
    private String compiler;
    private Double timeLimitSeconds;
    private Integer memoryLimitMb;
    /** True when provider cut output/error at its size cap. */
    private Boolean truncated;
    /** True when stdout matched a public sample expected output for the same input. */
    private Boolean matchesExpectedOutput;
}
