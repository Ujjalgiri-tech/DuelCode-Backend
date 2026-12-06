package DuelCode_Backend.judge0.dto;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Judge0 submission creation request (POST /submissions).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonInclude(JsonInclude.Include.NON_NULL)
public class Judge0SubmissionRequest {

    @JsonProperty("source_code")
    private String sourceCode;

    @JsonProperty("language_id")
    private Integer languageId;

    @JsonProperty("stdin")
    private String stdin;

    @JsonProperty("expected_output")
    private String expectedOutput; // optional; we compare ourselves

    @JsonProperty("cpu_time_limit")
    private Double cpuTimeLimit;   // seconds

    @JsonProperty("wall_time_limit")
    private Double wallTimeLimit;  // seconds

    @JsonProperty("memory_limit")
    private Integer memoryLimit;   // kilobytes

    @JsonProperty("stack_limit")
    private Integer stackLimit;    // kilobytes

    @JsonProperty("max_processes_and_or_threads")
    private Integer maxProcessesAndOrThreads;

    @JsonProperty("enable_network")
    private Boolean enableNetwork; // always false for safety
}
