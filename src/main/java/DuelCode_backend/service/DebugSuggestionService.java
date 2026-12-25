package DuelCode_backend.service;

import DuelCode_backend.config.AiDebugProperties;
import DuelCode_backend.dto.DebugSuggestionRequest;
import DuelCode_backend.dto.DebugSuggestionResponse;
import DuelCode_backend.exception.InvalidRequestException;
import DuelCode_backend.model.Problem;
import DuelCode_backend.repository.ProblemRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Optional AI-assisted debugging with a deterministic fallback.
 *
 * <p>Input is limited to the user's own source code, the public problem
 * statement and the user's own diagnostics/custom run. Official hidden test
 * cases are never loaded or sent to any provider. Line numbers are extracted
 * only from real compiler/runtime diagnostics; they are never invented.</p>
 *
 * <p>If no optional provider is configured (or it fails), the service returns
 * helpful rule-based guidance built from the actual diagnostics and clearly
 * marks it as a fallback.</p>
 */
@Service
public class DebugSuggestionService {

    private static final Logger log = LoggerFactory.getLogger(DebugSuggestionService.class);
    private static final Pattern DIAG_LINE = Pattern.compile(
        "(?m)(?:^|[\\\\/\\s])(?:Main\\.java|[\\w.-]+\\.(?:java|py|c|cpp|cc|h)|<stdin>|line)\\s*[: ]?\\s*(\\d+)\\s*(?::\\d+)?\\s*:?"
            + "|^\\s*File \"[^\"]+\", line (\\d+)");
    private static final Pattern PY_TRACEBACK_LINE = Pattern.compile("line (\\d+)");
    private static final int MAX_DIAGNOSTICS = 4000;

    private final ProblemRepository problemRepository;
    private final AiDebugProperties aiProperties;
    private final ObjectMapper objectMapper;
    private final HttpClient httpClient;

    public DebugSuggestionService(ProblemRepository problemRepository,
                                  AiDebugProperties aiProperties,
                                  ObjectMapper objectMapper) {
        this.problemRepository = problemRepository;
        this.aiProperties = aiProperties;
        this.objectMapper = objectMapper;
        this.httpClient = HttpClient.newBuilder()
            .connectTimeout(Duration.ofMillis(Math.max(1000, aiProperties.getTimeoutMs())))
            .build();
    }

    public DebugSuggestionResponse suggest(DebugSuggestionRequest request) {
        if (request == null || request.getSourceCode() == null || request.getSourceCode().isBlank()) {
            throw new InvalidRequestException("Source code cannot be empty.");
        }
        String category = resolveCategory(request);
        String diagnostics = safeDiagnostics(request, category);
        Integer line = extractLineNumber(diagnostics);
        DebugSuggestionResponse fallback = ruleBased(request, category, diagnostics, line);

        if (!aiProperties.isConfigured()) {
            fallback.setFallback(true);
            fallback.setFallbackMessage(
                "AI suggestions are not configured on this server. Showing guidance based on your actual diagnostics.");
            return fallback;
        }
        try {
            DebugSuggestionResponse ai = callProvider(request, category, diagnostics, line);
            if (ai != null) {
                ai.setDiagnostics(diagnostics);
                ai.setFallback(false);
                return ai;
            }
        } catch (Exception e) {
            log.warn("Optional AI debugging provider failed: {}", e.getClass().getSimpleName());
        }
        fallback.setFallback(true);
        fallback.setFallbackMessage(
            "AI suggestions are temporarily unavailable. Showing guidance based on your actual diagnostics.");
        return fallback;
    }

    private String resolveCategory(DebugSuggestionRequest r) {
        String verdict = upper(r.getVerdict());
        if (verdict.contains("COMPIL") || verdict.contains("SYNTAX")) return "Compilation Error";
        if (verdict.contains("TIME") && verdict.contains("LIMIT")) return "Time Limit Exceeded";
        if (verdict.contains("MEMORY") && verdict.contains("LIMIT")) return "Memory Limit Exceeded";
        if (verdict.contains("RUNTIME")) return "Runtime Error";
        if (verdict.contains("WRONG")) return "Wrong Answer";
        if (verdict.contains("ACCEPTED")) return "Accepted";
        if (notBlank(r.getCompilationOutput())) return "Compilation Error";
        if (notBlank(r.getStderr())) return "Runtime Error";
        if (verdict.contains("SUBMIT")) return "Wrong Answer";
        return "Runtime Error";
    }

    private String safeDiagnostics(DebugSuggestionRequest r, String category) {
        String raw = "Compilation Error".equals(category) ? r.getCompilationOutput() : r.getStderr();
        if (!notBlank(raw)) raw = notBlank(r.getCompilationOutput()) ? r.getCompilationOutput() : r.getStderr();
        if (!notBlank(raw)) return "";
        String trimmed = raw.trim();
        return trimmed.length() > MAX_DIAGNOSTICS ? trimmed.substring(0, MAX_DIAGNOSTICS) : trimmed;
    }

    /** Extracts a line number only when the real diagnostic contains one. */
    Integer extractLineNumber(String diagnostics) {
        if (!notBlank(diagnostics)) return null;
        Matcher m = DIAG_LINE.matcher(diagnostics);
        while (m.find()) {
            String g = m.group(1) != null ? m.group(1) : m.group(2);
            if (g != null) {
                try {
                    int n = Integer.parseInt(g);
                    if (n > 0) return n;
                } catch (NumberFormatException ignored) { /* continue */ }
            }
        }
        Matcher py = PY_TRACEBACK_LINE.matcher(diagnostics);
        if (py.find()) {
            try {
                int n = Integer.parseInt(py.group(1));
                if (n > 0) return n;
            } catch (NumberFormatException ignored) { /* ignore */ }
        }
        return null;
    }

    private DebugSuggestionResponse ruleBased(DebugSuggestionRequest r, String category,
                                             String diagnostics, Integer line) {
        String lower = diagnostics.toLowerCase(Locale.ROOT);
        String lineRef = line == null ? "" : "Line " + line + ": ";
        String code = r.getSourceCode() == null ? "" : r.getSourceCode();

        return switch (category) {
            case "Accepted" -> DebugSuggestionResponse.builder()
                .category(category)
                .problemExplanation("No error was reported for this run.")
                .suggestedFix("Your code produced the expected result. You can submit it for official evaluation.")
                .learningTip("Before submitting, test edge cases such as empty input, minimum and maximum values.")
                .diagnostics(diagnostics)
                .build();

            case "Compilation Error" -> DebugSuggestionResponse.builder()
                .category(category)
                .lineNumber(line)
                .problemExplanation(line == null
                    ? "The compiler reported a syntax or type error, but it did not provide a reliable line number."
                    : lineRef + "The compiler stopped because the code is not valid syntax or types do not match.")
                .suggestedFix(compilerFix(lower, line))
                .learningTip("Read the first compiler error first. Later errors are often caused by the first one.")
                .diagnostics(diagnostics)
                .suggestedCode(missingSemicolonFix(code, line, lower))
                .build();

            case "Runtime Error" -> runtimeSuggestion(category, lower, lineRef, line, diagnostics, r, code);

            case "Wrong Answer" -> DebugSuggestionResponse.builder()
                .category(category)
                .lineNumber(null)
                .problemExplanation("Possible issue: Your solution ran, but its output did not match the expected result on at least one evaluation check. This guidance uses only your code, the problem statement and your own custom run; hidden test data is not available.")
                .suggestedFix(wrongAnswerFix(code, r))
                .learningTip("Test small inputs, boundary values, empty input and the largest constraints by hand before submitting.")
                .diagnostics(diagnostics)
                .build();

            case "Time Limit Exceeded" -> DebugSuggestionResponse.builder()
                .category(category)
                .problemExplanation("Your program did not finish within the allowed time limit.")
                .suggestedFix("Look for repeated work inside loops. Use a faster data structure, avoid unnecessary input/output operations, or check for an infinite loop.")
                .learningTip("Estimate how many operations your solution needs for the largest input size.")
                .diagnostics(diagnostics)
                .build();

            case "Memory Limit Exceeded" -> DebugSuggestionResponse.builder()
                .category(category)
                .problemExplanation("Your program used more memory than the allowed limit.")
                .suggestedFix("Avoid storing large temporary arrays or copies. Reuse values and choose a data structure with lower memory use.")
                .learningTip("Check the constraints to estimate how much memory your arrays and lists need.")
                .diagnostics(diagnostics)
                .build();

            default -> DebugSuggestionResponse.builder()
                .category(category == null ? "Runtime Error" : category)
                .problemExplanation("Your code did not complete successfully for the reported result.")
                .suggestedFix("Review the output and error details, test with a small input, and run the code again.")
                .learningTip("Make small changes and test each one so you can see which change fixes the issue.")
                .diagnostics(diagnostics)
                .build();
        };
    }

    private DebugSuggestionResponse runtimeSuggestion(String category, String lower, String lineRef,
                                                      Integer line, String diagnostics,
                                                      DebugSuggestionRequest r, String code) {
        String explanation;
        String fix;
        String tip;
        if (lower.contains("indexerror") || lower.contains("index out of bounds") || lower.contains("arrayindexoutofbounds")) {
            explanation = "Your code tried to read a position that is outside the array or string bounds.";
            fix = "Check the loop condition and the index used. In Python, remember the last valid index is length - 1. In Java, use index < array.length.";
            tip = "Trace the index value on the first and last loop iteration.";
        } else if (lower.contains("nullpointer") || lower.contains("null pointer") || lower.contains("nonetype")
                || lower.contains("nullreference")) {
            explanation = "Your code used a value that was null (or None) before it was assigned.";
            fix = "Check where the object or array may be null before using it. Make sure an input value was actually read and initialized.";
            tip = "Find the line in the stack trace and check each variable used on that line.";
        } else if (lower.contains("zerodivision") || lower.contains("division by zero") || lower.contains("divide by zero")
                || lower.contains("arithmeticexception")) {
            explanation = "Your code divided a number by zero.";
            fix = "Check the divisor before dividing. Use a condition to handle the case where the divisor is zero.";
            tip = "List which input values can make the divisor equal zero.";
        } else if (lower.contains("eof") || lower.contains("nosuchelement") || lower.contains("inputmismatch")
                || lower.contains("expected")) {
            explanation = "Your code tried to read more input values than were provided, or an input value had the wrong format.";
            fix = "Check how many values the problem provides and what type they have. In Run mode, enter the exact input your program expects.";
            tip = "Print or trace how many values you read and compare that with the input format.";
        } else if (lower.contains("stackoverflow") || lower.contains("recursionerror") || lower.contains("maximum recursion")) {
            explanation = "Your function called itself too many times without reaching a base case.";
            fix = "Check the recursion base case and make sure every recursive call moves closer to it.";
            tip = "Test the recursive function with the smallest input first.";
        } else if (lower.contains("numberformat") || lower.contains("invalid literal")) {
            explanation = "Your code tried to convert text into a number, but the text was not a valid number.";
            fix = "Check the input parsing and make sure the value contains only digits before converting it.";
            tip = "Look at the custom input and confirm the expected format.";
        } else {
            explanation = line == null
                ? "Your program stopped during execution with a runtime error."
                : lineRef + "Your program stopped during execution with a runtime error.";
            fix = "Read the error message, test with a small input, and check array bounds, null values, division by zero and input parsing.";
            tip = "The first exception in a stack trace is usually the cause.";
        }
        if (line == null && diagnostics != null) {
            Matcher py = PY_TRACEBACK_LINE.matcher(diagnostics);
            if (py.find()) {
                try { line = Integer.parseInt(py.group(1)); } catch (NumberFormatException ignored) { }
            }
        }
        return DebugSuggestionResponse.builder()
            .category(category)
            .lineNumber(line)
            .problemExplanation(explanation)
            .suggestedFix(fix)
            .learningTip(tip)
            .diagnostics(diagnostics)
            .build();
    }

    private String compilerFix(String lower, Integer line) {
        String at = line == null ? "" : " at line " + line;
        if (lower.contains("';'") || lower.contains("expected ';'") || lower.contains("missing semicolon")) {
            return "Check the statement" + at + " and add the required semicolon.";
        }
        if (lower.contains("cannot find symbol") || lower.contains("undefined reference") || lower.contains("was not declared")
                || lower.contains("undeclared") || lower.contains("nameerror")) {
            return "Check the spelling of variable, method and class names" + at + ". Make sure every name is declared before it is used.";
        }
        if (lower.contains("missing return") || lower.contains("return statement")) {
            return "Add a return statement for every path through the function" + at + ".";
        }
        if (lower.contains("bracket") || lower.contains("expected ')'") || lower.contains("expected '}'")
                || lower.contains("unexpected eof") || lower.contains("indentation")) {
            return "Check matching brackets, parentheses and indentation" + at + ".";
        }
        if (lower.contains("incompatible types") || lower.contains("type")) {
            return "Check the data types used in the statement" + at + " and convert values explicitly when needed.";
        }
        return line == null
            ? "Read the first compiler message, fix that syntax or type error, then compile again."
            : "Check the statement at line " + line + " and fix the syntax or type error reported by the compiler.";
    }

    /** Deterministic, reviewable fix for the most common syntax error only. */
    private String missingSemicolonFix(String code, Integer line, String lower) {
        if (line == null || code == null) return null;
        boolean missingSemicolon = lower.contains("';'") || lower.contains("expected ';'") || lower.contains("missing semicolon");
        if (!missingSemicolon) return null;
        String[] lines = code.split("\\R", -1);
        if (line < 1 || line > lines.length) return null;
        String original = lines[line - 1];
        String trimmed = original.stripTrailing();
        if (trimmed.isEmpty() || trimmed.endsWith(";") || trimmed.endsWith("{")) return null;
        if (trimmed.endsWith("}")) {
            String before = trimmed.substring(0, trimmed.length() - 1).stripTrailing();
            if (before.isEmpty() || before.endsWith("{") || before.endsWith(";")) return null;
            lines[line - 1] = before + "; }";
        } else {
            lines[line - 1] = trimmed + ";";
        }
        return String.join("\n", lines);
    }

    private String wrongAnswerFix(String code, DebugSuggestionRequest r) {
        StringBuilder sb = new StringBuilder();
        sb.append("Compare your output with the sample output and check these common causes: ");
        List<String> checks = new ArrayList<>();
        if (code.contains("for") || code.contains("while")) {
            checks.add("loop boundaries (off-by-one)");
        }
        if (code.toLowerCase(Locale.ROOT).contains("input") || code.contains("Scanner") || code.contains("sys.stdin")) {
            checks.add("input parsing and the number of values read");
        }
        checks.add("output formatting (spaces, new lines, uppercase/lowercase)");
        checks.add("edge cases such as empty input, one element, negative numbers and maximum values");
        sb.append(String.join("; ", checks)).append(".");
        if (notBlank(r.getCustomInput()) || notBlank(r.getCustomOutput())) {
            sb.append(" Test your custom input again and compare the printed value with the problem statement.");
        }
        return sb.toString();
    }

    private DebugSuggestionResponse callProvider(DebugSuggestionRequest r, String category,
                                                 String diagnostics, Integer line) throws Exception {
        String problemTitle = "";
        String problemStatement = "";
        if (r.getProblemId() != null) {
            Problem p = problemRepository.findById(r.getProblemId()).orElse(null);
            if (p != null) {
                problemTitle = p.getTitle() == null ? "" : p.getTitle();
                problemStatement = truncate(p.getDescription(), 6000);
            }
        }
        String userPrompt = "Error category: " + category + "\n"
            + "Language: " + r.getLanguage() + "\n"
            + (line == null ? "" : "Compiler/runtime line: " + line + "\n")
            + "Problem title: " + problemTitle + "\n"
            + "Problem statement:\n" + problemStatement + "\n\n"
            + "User source code:\n```" + r.getLanguage().toLowerCase(Locale.ROOT) + "\n" + truncate(r.getSourceCode(), 20000) + "\n```\n"
            + "User's custom input (Run mode, may be empty):\n" + truncate(r.getCustomInput(), 4000) + "\n"
            + "User's custom output (Run mode, may be empty):\n" + truncate(r.getCustomOutput(), 2000) + "\n"
            + "Actual compiler/runtime diagnostics:\n" + diagnostics + "\n\n"
            + "Return ONLY JSON with keys: category, lineNumber (number or null), problemExplanation, suggestedFix, learningTip, suggestedCode (string or null). "
            + "Never invent a line number when diagnostics do not contain one. Use cautious wording for logical mistakes.";

        Map<String, Object> body = new LinkedHashMap<>();
        body.put("model", aiProperties.getModel());
        List<Map<String, String>> messages = new ArrayList<>();
        messages.add(Map.of("role", "system", "content",
            "You are a programming tutor for students. Explain errors clearly and briefly. Never output hidden test data or claim certainty without evidence."));
        messages.add(Map.of("role", "user", "content", userPrompt));
        body.put("messages", messages);
        body.put("temperature", 0.2);

        String endpoint = aiProperties.getBaseUrl().trim();
        if (!endpoint.endsWith("/chat/completions")) {
            endpoint = endpoint.replaceAll("/+$", "") + "/chat/completions";
        }
        HttpRequest httpRequest = HttpRequest.newBuilder(URI.create(endpoint))
            .timeout(Duration.ofMillis(Math.max(1000, aiProperties.getTimeoutMs())))
            .header("Content-Type", "application/json")
            .header("Authorization", "Bearer " + aiProperties.getApiKey())
            .POST(HttpRequest.BodyPublishers.ofString(objectMapper.writeValueAsString(body)))
            .build();
        HttpResponse<String> res = httpClient.send(httpRequest, HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() < 200 || res.statusCode() >= 300) return null;
        JsonNode root = objectMapper.readTree(res.body());
        String content = root.path("choices").path(0).path("message").path("content").asText("");
        content = content.trim();
        if (content.startsWith("```")) {
            content = content.replaceAll("^```(?:json)?\\s*", "").replaceAll("\\s*```$", "");
        }
        JsonNode parsed = objectMapper.readTree(content);
        if (parsed == null || !parsed.isObject()) return null;
        Integer aiLine = parsed.hasNonNull("lineNumber") ? parsed.get("lineNumber").asInt() : line;
        return DebugSuggestionResponse.builder()
            .category(parsed.path("category").asText(category))
            .lineNumber(aiLine)
            .problemExplanation(parsed.path("problemExplanation").asText(""))
            .suggestedFix(parsed.path("suggestedFix").asText(""))
            .learningTip(parsed.path("learningTip").asText(""))
            .suggestedCode(parsed.hasNonNull("suggestedCode") ? parsed.get("suggestedCode").asText(null) : null)
            .diagnostics(diagnostics)
            .aiGenerated(true)
            .fallback(false)
            .build();
    }

    private static String upper(String s) {
        return s == null ? "" : s.trim().toUpperCase(Locale.ROOT);
    }

    private static boolean notBlank(String s) {
        return s != null && !s.trim().isEmpty();
    }

    private static String truncate(String s, int max) {
        if (s == null) return "";
        return s.length() <= max ? s : s.substring(0, max) + "\n...[truncated]";
    }
}
