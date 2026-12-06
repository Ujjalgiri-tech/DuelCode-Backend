package DuelCode_Backend.judge0.client;

import DuelCode_Backend.exception.Judge0Exception;
import DuelCode_Backend.judge0.config.Judge0Properties;
import DuelCode_Backend.judge0.dto.Judge0Language;
import DuelCode_Backend.judge0.dto.Judge0SubmissionRequest;
import DuelCode_Backend.judge0.dto.Judge0SubmissionResponse;
import org.springframework.core.ParameterizedTypeReference;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;
import java.util.List;

/**
 * Judge0 REST API client (backend-only). Communicates with Judge0; submitted
 * code is NEVER executed inside this Spring Boot application. API keys are
 * loaded from configuration and never exposed to clients.
 */
@Component
public class Judge0Client {

    private final RestClient restClient;
    private final Judge0Properties properties;

    @org.springframework.beans.factory.annotation.Autowired
    public Judge0Client(Judge0Properties properties, RestClient.Builder builder) {
        this(properties, buildRestClient(properties, builder));
    }

    public Judge0Client(Judge0Properties properties) {
        this(properties, buildRestClient(properties, RestClient.builder()));
    }

    /** Visible for testing with a pre-built/mocked RestClient. */
    public Judge0Client(Judge0Properties properties, RestClient restClient) {
        this.properties = properties;
        this.restClient = restClient;
    }

    private static RestClient buildRestClient(Judge0Properties properties, RestClient.Builder builder) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Duration.ofMillis(properties.getRequestTimeoutMs()));
        factory.setReadTimeout(Duration.ofMillis(properties.getRequestTimeoutMs()));

        builder = builder
            .baseUrl(stripTrailingSlash(properties.getResolvedBaseUrl()))
            .requestFactory(factory)
            .defaultHeader("Content-Type", MediaType.APPLICATION_JSON_VALUE);

        // RapidAPI-hosted Judge0
        if (notBlank(properties.getApiKey())) {
            builder.defaultHeader("X-RapidAPI-Key", properties.getApiKey());
        }
        if (notBlank(properties.getApiHost())) {
            builder.defaultHeader("X-RapidAPI-Host", properties.getApiHost());
        }
        // Self-hosted Judge0 auth
        if (notBlank(properties.getAuthToken())) {
            builder.defaultHeader("X-Auth-Token", properties.getAuthToken());
        }
        if (notBlank(properties.getAuthUser())) {
            builder.defaultHeader("X-Auth-User", properties.getAuthUser());
        }
        return builder.build();
    }

    /** POST /submissions?base64_encoded=false&wait=false -> returns a token. */
    public String createSubmission(Judge0SubmissionRequest request) {
        try {
            Judge0SubmissionResponse resp = restClient.post()
                .uri("/submissions?base64_encoded=false&wait=false")
                .contentType(MediaType.APPLICATION_JSON)
                .body(request)
                .retrieve()
                .onStatus(status -> status.isError(), (req, res) -> {
                    throw new Judge0Exception("Judge0 create submission failed: HTTP " + res.getStatusCode());
                })
                .body(Judge0SubmissionResponse.class);
            if (resp == null || resp.getToken() == null || resp.getToken().isBlank()) {
                throw new Judge0Exception("Judge0 did not return a submission token");
            }
            return resp.getToken();
        } catch (Judge0Exception e) {
            throw e;
        } catch (RestClientException e) {
            throw new Judge0Exception("Judge0 create submission error: " + e.getMessage(), e);
        }
    }

    /** GET /submissions/{token}?base64_encoded=false&fields=* */
    public Judge0SubmissionResponse getSubmission(String token) {
        try {
            Judge0SubmissionResponse resp = restClient.get()
                .uri(uriBuilder -> uriBuilder
                    .path("/submissions/{token}")
                    .queryParam("base64_encoded", "false")
                    .queryParam("fields", "*")
                    .build(token))
                .retrieve()
                .onStatus(status -> status.isError(), (req, res) -> {
                    throw new Judge0Exception("Judge0 get submission failed: HTTP " + res.getStatusCode());
                })
                .body(Judge0SubmissionResponse.class);
            if (resp == null) {
                throw new Judge0Exception("Judge0 returned empty submission for token " + token);
            }
            return resp;
        } catch (Judge0Exception e) {
            throw e;
        } catch (RestClientException e) {
            throw new Judge0Exception("Judge0 get submission error: " + e.getMessage(), e);
        }
    }

    /**
     * POST /submissions/batch -> array of tokens (order preserved).
     * Used when the provider supports batch creation; caller handles fallback.
     */
    public List<String> createSubmissionsBatch(List<Judge0SubmissionRequest> requests) {
        try {
            org.springframework.core.ParameterizedTypeReference<List<Judge0SubmissionResponse>> type =
                new org.springframework.core.ParameterizedTypeReference<>() {};
            List<Judge0SubmissionResponse> resp = restClient.post()
                .uri("/submissions/batch?base64_encoded=false")
                .contentType(MediaType.APPLICATION_JSON)
                .body(java.util.Map.of("submissions", requests))
                .retrieve()
                .onStatus(status -> status.isError(), (req, res) -> {
                    throw new Judge0Exception("Judge0 batch submission failed: HTTP " + res.getStatusCode());
                })
                .body(type);
            if (resp == null) return List.of();
            java.util.List<String> tokens = new java.util.ArrayList<>();
            for (Judge0SubmissionResponse r : resp) {
                if (r != null && r.getToken() != null && !r.getToken().isBlank()) tokens.add(r.getToken());
            }
            return tokens;
        } catch (Judge0Exception e) {
            throw e;
        } catch (RestClientException e) {
            throw new Judge0Exception("Judge0 batch submission error: " + e.getMessage(), e);
        }
    }

    /** GET /languages */
    public List<Judge0Language> getLanguages() {
        try {
            List<Judge0Language> langs = restClient.get()
                .uri("/languages")
                .retrieve()
                .onStatus(status -> status.isError(), (req, res) -> {
                    throw new Judge0Exception("Judge0 get languages failed: HTTP " + res.getStatusCode());
                })
                .body(new ParameterizedTypeReference<List<Judge0Language>>() {});
            return langs == null ? List.of() : langs;
        } catch (Judge0Exception e) {
            throw e;
        } catch (RestClientException e) {
            throw new Judge0Exception("Judge0 get languages error: " + e.getMessage(), e);
        }
    }

    public Judge0Properties getProperties() {
        return properties;
    }

    private static boolean notBlank(String s) {
        return s != null && !s.isBlank();
    }

    private static String stripTrailingSlash(String url) {
        if (url == null) return "";
        return url.endsWith("/") ? url.substring(0, url.length() - 1) : url;
    }
}
