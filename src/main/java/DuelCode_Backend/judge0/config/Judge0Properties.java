package DuelCode_Backend.judge0.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Judge0 configuration, bound from environment variables via application.properties.
 * API key is backend-only and never exposed to the frontend.
 */
@ConfigurationProperties(prefix = "judge0")
public class Judge0Properties {

    /** Judge0 base URL. RapidAPI-hosted or self-hosted. */
    private String apiUrl = "https://judge0-ce.p.rapidapi.com";

    /** RapidAPI key (X-RapidAPI-Key). Never expose to frontend. Empty for self-hosted. */
    private String apiKey = "";

    /** RapidAPI host header. */
    private String apiHost = "judge0-ce.p.rapidapi.com";

    /** Self-hosted Judge0 X-Auth-Token (optional). */
    private String authToken = "";

    /** Self-hosted Judge0 X-Auth-User (optional). */
    private String authUser = "";

    private long pollIntervalMs = 1000;
    private int maxPollAttempts = 60;
    private long requestTimeoutMs = 15000;

    public String getApiUrl() { return apiUrl; }
    public void setApiUrl(String apiUrl) { this.apiUrl = apiUrl; }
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
    public int getMaxPollAttempts() { return maxPollAttempts; }
    public void setMaxPollAttempts(int maxPollAttempts) { this.maxPollAttempts = maxPollAttempts; }
    public long getRequestTimeoutMs() { return requestTimeoutMs; }
    public void setRequestTimeoutMs(long requestTimeoutMs) { this.requestTimeoutMs = requestTimeoutMs; }
}
