package DuelCode_Backend.judge0.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Judge0 submission result (GET /submissions/{token}).
 */
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class Judge0SubmissionResponse {

    @JsonProperty("token")
    private String token;

    @JsonProperty("stdout")
    private String stdout;

    @JsonProperty("stderr")
    private String stderr;

    @JsonProperty("compile_output")
    private String compileOutput;

    @JsonProperty("message")
    private String message;

    @JsonProperty("time")
    private Double time;        // seconds

    @JsonProperty("memory")
    private Integer memory;     // kilobytes

    @JsonProperty("status")
    private Judge0Status status;

    /** Judge0 echoes language. */
    @JsonProperty("language_id")
    private Integer languageId;
}
