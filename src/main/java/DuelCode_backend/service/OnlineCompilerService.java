package DuelCode_backend.service;

import DuelCode_backend.config.OnlineCompilerProperties;
import DuelCode_backend.exception.OnlineCompilerException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestClientResponseException;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * OnlineCompiler.io REST client.
 *
 * <ul>
 *   <li>Run: POST /api/run-code-sync/</li>
 *   <li>Judge: POST /api/run-tests/</li>
 * </ul>
 *
 * The Authorization header is attached by {@code onlineCompilerRestClient}.
 * The API key, upstream HTML bodies and stack traces are never logged or
 * returned to callers.
 */
@Service
public class OnlineCompilerService {

    private static final Logger log = LoggerFactory.getLogger(OnlineCompilerService.class);

    public static final String RUN_PATH = "/api/run-code-sync/";
    public static final String RUN_TESTS_PATH = "/api/run-tests/";

    private final RestClient client;
    private final OnlineCompilerProperties props;
    private final ObjectMapper objectMapper;

    public OnlineCompilerService(RestClient onlineCompilerRestClient,
                                 OnlineCompilerProperties props,
                                 ObjectMapper objectMapper) {
        this.client = onlineCompilerRestClient;
        this.props = props;
        this.objectMapper = objectMapper;
    }

    /** Provider test case entry for /api/run-tests/. */
    public record ProviderTest(String input, String expectedOutput, boolean hidden) {}

    /**
     * Execute code once against custom input.
     *
     * @throws OnlineCompilerException for missing key, rate limit, provider outage, invalid response
     */
    public JsonNode runCode(String compiler, String code, String input,
                            Double timeLimitSeconds, Integer memoryLimitMb) {
        requireKey();
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("compiler", compiler);
        body.put("code", code);
        body.put("input", input == null ? "" : input);
        if (timeLimitSeconds != null && timeLimitSeconds > 0) {
            body.put("time_limit", timeLimitSeconds);
        }
        if (memoryLimitMb != null && memoryLimitMb > 0) {
            body.put("memory_limit", memoryLimitMb);
        }
        return post(RUN_PATH, body);
    }

    /**
     * Judge code against ONE chunk of test cases (caller chunks to the plan
     * limit, default 32). Uses the provider's trim checker (ignores trailing
     * whitespace per line and line-ending differences; keeps inner content).
     */
    public JsonNode runTests(String compiler, String code, List<ProviderTest> tests,
                             Double timeLimitSeconds, Integer memoryLimitMb) {
        requireKey();
        if (tests == null || tests.isEmpty()) {
            throw OnlineCompilerException.badRequest("At least one test case is required.");
        }
        List<Map<String, Object>> payloadTests = new ArrayList<>();
        for (ProviderTest t : tests) {
            Map<String, Object> item = new LinkedHashMap<>();
            item.put("input", t.input() == null ? "" : t.input());
            item.put("expected_output", t.expectedOutput() == null ? "" : t.expectedOutput());
            item.put("hidden", t.hidden());
            payloadTests.add(item);
        }
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("compiler", compiler);
        body.put("code", code);
        body.put("tests", payloadTests);
        if (timeLimitSeconds != null && timeLimitSeconds > 0) {
            body.put("time_limit", timeLimitSeconds);
        }
        if (memoryLimitMb != null && memoryLimitMb > 0) {
            body.put("memory_limit", memoryLimitMb);
        }
        // all_or_nothing default scoring; trim checker default in provider.
        body.put("scoring", "all_or_nothing");
        return post(RUN_TESTS_PATH, body);
    }

    private void requireKey() {
        if (!props.hasApiKey()) {
            throw OnlineCompilerException.missingKey();
        }
    }

    private JsonNode post(String path, Map<String, Object> body) {
        try {
            JsonNode response = client.post()
                .uri(path)
                .contentType(MediaType.APPLICATION_JSON)
                .body(body)
                .retrieve()
                .body(JsonNode.class);
            if (response == null || !response.isObject()) {
                throw OnlineCompilerException.internal();
            }
            return response;
        } catch (OnlineCompilerException e) {
            throw e;
        } catch (RestClientResponseException e) {
            throw mapHttpError(e);
        } catch (ResourceAccessException e) {
            log.warn("OnlineCompiler.io network failure: {}", e.getClass().getSimpleName());
            throw OnlineCompilerException.unavailable();
        } catch (RestClientException e) {
            log.warn("OnlineCompiler.io request failed: {}", e.getClass().getSimpleName());
            throw OnlineCompilerException.unavailable();
        }
    }

    private OnlineCompilerException mapHttpError(RestClientResponseException e) {
        HttpStatus status = HttpStatus.resolve(e.getStatusCode().value());
        String providerError = extractError(e.getResponseBodyAsString());
        log.warn("OnlineCompiler.io returned HTTP {} (error={})", e.getStatusCode().value(),
            providerError == null ? "n/a" : truncate(providerError, 120));
        if (e.getStatusCode().value() == 429) {
            return OnlineCompilerException.rateLimited();
        }
        if (e.getStatusCode().value() == 503 || e.getStatusCode().value() >= 500) {
            return OnlineCompilerException.unavailable();
        }
        if (e.getStatusCode().value() == 401 || e.getStatusCode().value() == 403) {
            return OnlineCompilerException.unavailable();
        }
        if (e.getStatusCode().value() == 404) {
            if (providerError != null && providerError.toLowerCase().contains("compiler")) {
                return OnlineCompilerException.compilerUnavailable(providerError);
            }
            return OnlineCompilerException.badRequest("Code execution service endpoint is not available.");
        }
        if (providerError != null && providerError.toLowerCase().contains("compiler")) {
            return OnlineCompilerException.compilerUnavailable("configured compiler");
        }
        String safe = providerError == null ? "The code execution service rejected the request."
            : truncate(providerError, 300);
        if (status == HttpStatus.BAD_REQUEST || status == HttpStatus.UNPROCESSABLE_ENTITY) {
            return OnlineCompilerException.badRequest(safe);
        }
        return OnlineCompilerException.unavailable();
    }

    private String extractError(String body) {
        if (body == null || body.isBlank()) return null;
        try {
            JsonNode node = objectMapper.readTree(body);
            JsonNode err = node.get("error");
            if (err != null && !err.isNull()) return err.asText();
            JsonNode detail = node.get("detail");
            if (detail != null && !detail.isNull()) return truncate(detail.asText(), 300);
        } catch (Exception ignored) {
            // non-JSON error body: never echo arbitrary upstream HTML
        }
        return null;
    }

    private static String truncate(String s, int max) {
        if (s == null || s.length() <= max) return s;
        return s.substring(0, max) + "...";
    }
}
