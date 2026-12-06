package DuelCode_Backend.judge0.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@JsonIgnoreProperties(ignoreUnknown = true)
public class Judge0Status {

    @JsonProperty("id")
    private Integer id;

    @JsonProperty("description")
    private String description;

    // Judge0 status ids
    public static final int IN_QUEUE = 1;
    public static final int PROCESSING = 2;
    public static final int ACCEPTED = 3;
    public static final int WRONG_ANSWER = 4;
    public static final int TIME_LIMIT_EXCEEDED = 5;
    public static final int COMPILATION_ERROR = 6;
    public static final int RUNTIME_ERROR_SIGSEGV = 7;
    public static final int RUNTIME_ERROR_SIGXFSZ = 8;
    public static final int RUNTIME_ERROR_SIGFPE = 9;
    public static final int RUNTIME_ERROR_SIGABRT = 10;
    public static final int RUNTIME_ERROR_NZEC = 11;
    public static final int RUNTIME_ERROR_OTHER = 12;
    public static final int INTERNAL_ERROR = 13;
    public static final int EXEC_FORMAT_ERROR = 14;

    public boolean isTerminal() {
        return id == null || (id != IN_QUEUE && id != PROCESSING);
    }

    public boolean isRunning() {
        return id != null && (id == IN_QUEUE || id == PROCESSING);
    }
}
