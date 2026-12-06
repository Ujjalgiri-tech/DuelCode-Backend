package DuelCode_Backend.judge0.config;

import DuelCode_Backend.Enum.EvaluationPolicy;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Judge0 configuration, bound from environment variables via application.properties.
 * API key is backend-only and never exposed to the frontend.
 *
 * Env vars: JUDGE0_BASE_URL (or JUDGE0_API_URL), JUDGE0_API_KEY,
 * JUDGE0_API_HOST, JUDGE0_AUTH_TOKEN, JUDGE0_AUTH_USER.
 */
@ConfigurationProperties(prefix = "judge0")
public class Judge0Properties {

    /** Judge0 base URL (JUDGE0_BASE_URL). RapidAPI-hosted or self-hosted. */
    private String baseUrl = "https://judge0-ce.p.rapidapi.com";

    /** Legacy alias for baseUrl (judge0.api.url / JUDGE0_API_URL). */
    private String apiUrl = "";

    /** RapidAPI key (X-RapidAPI-Key, JUDGE0_API_KEY). Never expose to frontend. Empty for self-hosted. */
    private String apiKey = "";

    /** RapidAPI host header (JUDGE0_API_HOST). */
    private String apiHost = "judge0-ce.p.rapidapi.com";

    /** Self-hosted Judge0 X-Auth-Token (optional). */
    private String authToken = "";

    /** Self-hosted Judge0 X-Auth-User (optional). */
    private String authUser = "";

    private long pollIntervalMs = 500;
    private long maxPollIntervalMs = 5000;
    private int maxPollAttempts = 60;
    private long requestTimeoutMs = 15000;

    /** Evaluation policy: STOP_ON_FIRST_FAILURE or RUN_ALL_TESTS. */
    private EvaluationPolicy evaluationPolicy = EvaluationPolicy.RUN_ALL_TESTS;

    /** Whether to use Judge0 POST /submissions/batch when appropriate. */
    private boolean batchEnabled = true;
    private int batchMaxSize = 50;

    public String getBaseUrl() { return baseUrl; }
    public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }
    public String getApiUrl() { return apiUrl; }
    public void setApiUrl(String apiUrl) { this.apiUrl = apiUrl; }

    /** Effective base URL: explicit apiUrl override wins, else baseUrl. */
    public String getResolvedBaseUrl() {
        if (apiUrl != null && !apiUrl.isBlank()) return apiUrl;
        return baseUrl;
    }

    public String getApiKey() { return apiKey; }
    public void setApiKey(String apiKey) { this.apiKey = apiKey; }
    public String getApiHost() { return apiHost; }
    public void setApiHost(String apiHost) { this.apiHost = apiHost; }
    public String getAuthToken() { return authToken; }
    public void setAuthToken(String authToken) { this.authToken = authToken; }
    public String getAuthUser() { return authUser; }
    public void setAuthUser(String authUser) { this.authUser = authUser; }
    public long getPollIntervalMs() { return pollIntervalMs; }
    public void setPollIntervalMs(long pollIntervalMs) { this.pollIntervalMs = pollIntervalMs; }
    public long getMaxPollIntervalMs() { return maxPollIntervalMs; }
    public void setMaxPollIntervalMs(long maxPollIntervalMs) { this.maxPollIntervalMs = maxPollIntervalMs; }
    public int getMaxPollAttempts() { return maxPollAttempts; }
    public void setMaxPollAttempts(int maxPollAttempts) { this.maxPollAttempts = maxPollAttempts; }
    public long getRequestTimeoutMs() { return requestTimeoutMs; }
    public void setRequestTimeoutMs(long requestTimeoutMs) { this.requestTimeoutMs = requestTimeoutMs; }
    public EvaluationPolicy getEvaluationPolicy() { return evaluationPolicy; }
    public void setEvaluationPolicy(EvaluationPolicy evaluationPolicy) { this.evaluationPolicy = evaluationPolicy; }
    public boolean isBatchEnabled() { return batchEnabled; }
    public void setBatchEnabled(boolean batchEnabled) { this.batchEnabled = batchEnabled; }
    public int getBatchMaxSize() { return batchMaxSize; }
    public void setBatchMaxSize(int batchMaxSize) { this.batchMaxSize = batchMaxSize; }
}
