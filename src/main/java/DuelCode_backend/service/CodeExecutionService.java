package DuelCode_backend.service;

import DuelCode_backend.Enum.ProgrammingLanguage;
import DuelCode_backend.config.OnlineCompilerProperties;
import DuelCode_backend.dto.CodeRunRequest;
import DuelCode_backend.dto.CodeRunResponse;
import DuelCode_backend.exception.InvalidRequestException;
import DuelCode_backend.exception.OnlineCompilerException;
import com.fasterxml.jackson.databind.JsonNode;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * "Run Code" service: validates the request, resolves the configured
 * OnlineCompiler compiler id, calls the provider with the user's custom input
 * and maps the response. Never runs hidden test cases and never executes code
 * on this server.
 */
@Service
public class CodeExecutionService {

    /** Languages DuelCode runs through OnlineCompiler.io (in display order). */
    public static final List<ProgrammingLanguage> EXECUTION_LANGUAGES = List.of(
        ProgrammingLanguage.PYTHON,
        ProgrammingLanguage.JAVA,
        ProgrammingLanguage.C,
        ProgrammingLanguage.CPP
    );

    private final OnlineCompilerService onlineCompilerService;
    private final OnlineCompilerProperties props;

    public CodeExecutionService(OnlineCompilerService onlineCompilerService,
                                OnlineCompilerProperties props) {
        this.onlineCompilerService = onlineCompilerService;
        this.props = props;
    }

    /** Language list for GET /api/code/languages. */
    public List<Map<String, Object>> availableLanguages() {
        List<Map<String, Object>> out = new ArrayList<>();
        for (ProgrammingLanguage lang : EXECUTION_LANGUAGES) {
            String compiler = props.compilerFor(lang);
            out.add(Map.of(
                "canonicalKey", lang.canonicalName(),
                "language", lang.canonicalName(),
                "name", lang.getDisplayName(),
                "compiler", compiler == null ? "" : compiler,
                "version", versionOf(compiler),
                "available", props.hasApiKey() && compiler != null
            ));
        }
        return out;
    }

    public CodeRunResponse run(CodeRunRequest request) {
        if (request == null) throw new InvalidRequestException("Request body is required.");
        if (request.getSourceCode() == null || request.getSourceCode().isBlank()) {
            throw new InvalidRequestException("Source code cannot be empty.");
        }
        validateSourceSize(request.getSourceCode());
        validateInputSize(request.getInput());

        ProgrammingLanguage language = resolveLanguage(request.getLanguage());
        String compiler = props.compilerFor(language);
        if (compiler == null) {
            throw new InvalidRequestException("Unsupported programming language.");
        }
        if (!props.hasApiKey()) {
            throw OnlineCompilerException.missingKey();
        }

        double timeLimit = clampTime(request.getTimeLimitSeconds());
        int memoryMb = clampMemory(request.getMemoryLimitMb());

        JsonNode result = onlineCompilerService.runCode(
            compiler, request.getSourceCode(), request.getInput() == null ? "" : request.getInput(),
            timeLimit, memoryMb);

        return toRunResponse(result, language, compiler, timeLimit, memoryMb);
    }

    public ProgrammingLanguage resolveLanguage(String raw) {
        if (raw == null || raw.isBlank()) {
            throw new InvalidRequestException("Unsupported programming language.");
        }
        ProgrammingLanguage lang = ProgrammingLanguage.fromName(raw)
            .orElseThrow(() -> new InvalidRequestException("Unsupported programming language."));
        if (!EXECUTION_LANGUAGES.contains(lang)) {
            throw new InvalidRequestException("Unsupported programming language.");
        }
        return lang;
    }

    public void validateSourceSize(String sourceCode) {
        int bytes = sourceCode == null ? 0 : sourceCode.getBytes(java.nio.charset.StandardCharsets.UTF_8).length;
        int limit = Math.min(props.getMaxSourceBytes(), 100_000);
        if (bytes > limit) {
            throw new InvalidRequestException("Source code is too large (max " + (limit / 1000) + " KB).");
        }
    }

    public void validateInputSize(String input) {
        if (input == null) return;
        int bytes = input.getBytes(java.nio.charset.StandardCharsets.UTF_8).length;
        int limit = Math.min(props.getMaxInputBytes(), 5_000_000);
        if (bytes > limit) {
            throw new InvalidRequestException("Input is too large.");
        }
    }

    public double clampTime(Double requested) {
        double def = props.getDefaultTimeLimitSeconds() > 0 ? props.getDefaultTimeLimitSeconds() : 2.0;
        double max = props.getMaxTimeLimitSeconds() > 0 ? props.getMaxTimeLimitSeconds() : 30.0;
        if (requested == null || requested <= 0) return Math.min(def, max);
        return Math.min(requested, max);
    }

    public int clampMemory(Integer requestedMb) {
        int min = Math.max(16, props.getMinMemoryLimitMb());
        int max = Math.max(min, Math.min(props.getMaxMemoryLimitMb(), 512));
        int def = Math.max(min, Math.min(props.getDefaultMemoryLimitMb(), max));
        if (requestedMb == null || requestedMb <= 0) return def;
        return Math.max(min, Math.min(requestedMb, max));
    }

    CodeRunResponse toRunResponse(JsonNode r, ProgrammingLanguage language, String compiler,
                                  double timeLimit, int memoryMb) {
        String output = text(r, "output");
        String error = text(r, "error");
        String providerStatus = text(r, "status");
        int exitCode = r.hasNonNull("exit_code") ? r.get("exit_code").asInt() : 0;
        double time = parseDouble(r.get("time"), 0.0);
        int memory = (int) Math.round(parseDouble(r.get("memory"), 0.0));
        boolean truncated = r.hasNonNull("truncated") && r.get("truncated").asBoolean(false);

        String statusLabel;
        String stderr = "";
        String compilationOutput = null;
        boolean success = false;

        if (exitCode == 0 && !"error".equalsIgnoreCase(providerStatus)) {
            success = true;
            statusLabel = "Accepted";
        } else if (exitCode == 124) {
            statusLabel = "Time Limit Exceeded";
            stderr = error;
        } else if (exitCode == 137) {
            statusLabel = "Memory Limit Exceeded";
            stderr = error;
        } else if (exitCode == 153) {
            statusLabel = "Output Limit Exceeded";
            stderr = error;
        } else if (looksLikeCompileError(error)) {
            statusLabel = "Compilation Error";
            compilationOutput = error;
        } else if (exitCode == 139 || exitCode == 134 || exitCode == 136) {
            statusLabel = "Runtime Error";
            stderr = error;
        } else {
            statusLabel = "Runtime Error";
            stderr = error;
        }

        String message = success
            ? (truncated ? "Program output was truncated by the execution service." : "Execution completed.")
            : safeMessage(statusLabel, r.hasNonNull("time_limit") ? r.get("time_limit").asDouble() : timeLimit,
                r.hasNonNull("memory_limit") ? r.get("memory_limit").asInt() : memoryMb, truncated);

        return CodeRunResponse.builder()
            .success(success)
            .stdout(output)
            .stderr(stderr)
            .compilationOutput(compilationOutput)
            .message(message)
            .executionTime(time)
            .memory(memory)
            .exitCode(exitCode)
            .status(statusLabel)
            .language(language.canonicalName())
            .compiler(compiler)
            .timeLimitSeconds(r.hasNonNull("time_limit") ? r.get("time_limit").asDouble() : timeLimit)
            .memoryLimitMb(r.hasNonNull("memory_limit") ? r.get("memory_limit").asInt() : memoryMb)
            .truncated(truncated)
            .build();
    }

    private String safeMessage(String statusLabel, double timeLimit, int memoryLimit, boolean truncated) {
        return switch (statusLabel) {
            case "Compilation Error" -> "The program failed to compile. See the compiler output.";
            case "Runtime Error" -> "The program stopped with an error during execution.";
            case "Time Limit Exceeded" -> "Execution exceeded the time limit of " + fmt(timeLimit) + " s.";
            case "Memory Limit Exceeded" -> "Execution exceeded the memory limit of " + memoryLimit + " MB.";
            case "Output Limit Exceeded" -> "Program output exceeded the allowed size.";
            default -> truncated ? "Program output was truncated." : "Execution failed.";
        };
    }

    private static boolean looksLikeCompileError(String error) {
        if (error == null || error.isBlank()) return false;
        String lower = error.toLowerCase(Locale.ROOT);
        return lower.contains("compilation error")
            || lower.contains("compilation terminated")
            || lower.contains("error: expected")
            || lower.contains("error: '")
            || lower.contains("error: cannot find")
            || lower.contains("undefined reference")
            || lower.contains("ld returned")
            || lower.contains("javac:")
            || lower.contains(".java:") && lower.contains("error");
    }

    private static String fmt(double v) {
        return v == Math.rint(v) ? String.valueOf((long) v) : String.valueOf(v);
    }

    static String text(JsonNode node, String field) {
        JsonNode v = node.get(field);
        return (v == null || v.isNull()) ? "" : v.asText("");
    }

    static double parseDouble(JsonNode node, double fallback) {
        if (node == null || node.isNull()) return fallback;
        if (node.isNumber()) return node.asDouble();
        try {
            String s = node.asText("").trim();
            return s.isEmpty() ? fallback : Double.parseDouble(s);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static String versionOf(String compiler) {
        if (compiler == null) return "";
        int dash = compiler.lastIndexOf('-');
        return dash >= 0 ? compiler.substring(dash + 1) : "";
    }
}
