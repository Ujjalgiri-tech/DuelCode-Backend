package DuelCode_backend.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Optional AI debugging provider configuration (OpenAI-compatible chat
 * completions endpoint). No API key is bundled. When URL/key are blank the
 * backend returns deterministic diagnostics from the compiler/runtime output
 * and reports that AI suggestions are not configured.
 */
@ConfigurationProperties(prefix = "ai.debug")
public class AiDebugProperties {

    private boolean enabled = false;
    private String baseUrl = "";
    private String apiKey = "";
    private String model = "gpt-4o-mini";
    private int timeoutMs = 15000;

    public boolean isConfigured() {
        return enabled && baseUrl != null && !baseUrl.isBlank() && apiKey != null && !apiKey.isBlank();
    }

    public boolean isEnabled() { return enabled; }
    public void setEnabled(boolean enabled) { this.enabled = enabled; }
    public String getBaseUrl() { return baseUrl; }
    public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }
    public String getApiKey() { return apiKey; }
    public void setApiKey(String apiKey) { this.apiKey = apiKey; }
    public String getModel() { return model; }
    public void setModel(String model) { this.model = model; }
    public int getTimeoutMs() { return timeoutMs; }
    public void setTimeoutMs(int timeoutMs) { this.timeoutMs = timeoutMs; }
}
