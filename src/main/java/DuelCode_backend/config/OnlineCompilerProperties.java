package DuelCode_backend.config;

import DuelCode_backend.Enum.ProgrammingLanguage;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Configuration for the OnlineCompiler.io integration. All values come from
 * {@code onlinecompiler.*} in application.properties (env-overridable). The API
 * key is never logged and never sent to the frontend.
 */
@ConfigurationProperties(prefix = "onlinecompiler")
public class OnlineCompilerProperties {

    private String baseUrl = "https://api.onlinecompiler.io";
    private String apiKey = "";
    /** Fail application startup when the key is missing (default: warn only). */
    private boolean required = false;
    private int connectTimeoutMs = 5000;
    private int readTimeoutMs = 35000;

    /** Provider compiler ids. Update here if provider versions change. */
    private String compilerPython = "python-3.14";
    private String compilerJava = "openjdk-25";
    private String compilerC = "gcc-15";
    private String compilerCpp = "g++-15";

    /** Provider request limits. */
    private int maxSourceBytes = 100_000;
    private int maxInputBytes = 1_000_000;
    private int maxTestsPerRequest = 32;
    private double maxTimeLimitSeconds = 30.0;
    private double defaultTimeLimitSeconds = 2.0;
    /** Provider Free plan refuses memory_limit above 512 MB. */
    private int maxMemoryLimitMb = 512;
    private int minMemoryLimitMb = 16;
    private int defaultMemoryLimitMb = 512;

    public boolean hasApiKey() {
        return apiKey != null && !apiKey.isBlank();
    }

    public String compilerFor(ProgrammingLanguage language) {
        if (language == null) return null;
        return switch (language) {
            case PYTHON -> blankToNull(compilerPython);
            case JAVA -> blankToNull(compilerJava);
            case C -> blankToNull(compilerC);
            case CPP -> blankToNull(compilerCpp);
            default -> null;
        };
    }

    private static String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }

    public String getBaseUrl() { return baseUrl; }
    public void setBaseUrl(String baseUrl) { this.baseUrl = baseUrl; }
    public String getApiKey() { return apiKey; }
    public void setApiKey(String apiKey) { this.apiKey = apiKey; }
    public boolean isRequired() { return required; }
    public void setRequired(boolean required) { this.required = required; }
    public int getConnectTimeoutMs() { return connectTimeoutMs; }
    public void setConnectTimeoutMs(int connectTimeoutMs) { this.connectTimeoutMs = connectTimeoutMs; }
    public int getReadTimeoutMs() { return readTimeoutMs; }
    public void setReadTimeoutMs(int readTimeoutMs) { this.readTimeoutMs = readTimeoutMs; }
    public String getCompilerPython() { return compilerPython; }
    public void setCompilerPython(String compilerPython) { this.compilerPython = compilerPython; }
    public String getCompilerJava() { return compilerJava; }
    public void setCompilerJava(String compilerJava) { this.compilerJava = compilerJava; }
    public String getCompilerC() { return compilerC; }
    public void setCompilerC(String compilerC) { this.compilerC = compilerC; }
    public String getCompilerCpp() { return compilerCpp; }
    public void setCompilerCpp(String compilerCpp) { this.compilerCpp = compilerCpp; }
    public int getMaxSourceBytes() { return maxSourceBytes; }
    public void setMaxSourceBytes(int maxSourceBytes) { this.maxSourceBytes = maxSourceBytes; }
    public int getMaxInputBytes() { return maxInputBytes; }
    public void setMaxInputBytes(int maxInputBytes) { this.maxInputBytes = maxInputBytes; }
    public int getMaxTestsPerRequest() { return maxTestsPerRequest; }
    public void setMaxTestsPerRequest(int maxTestsPerRequest) { this.maxTestsPerRequest = maxTestsPerRequest; }
    public double getMaxTimeLimitSeconds() { return maxTimeLimitSeconds; }
    public void setMaxTimeLimitSeconds(double maxTimeLimitSeconds) { this.maxTimeLimitSeconds = maxTimeLimitSeconds; }
    public double getDefaultTimeLimitSeconds() { return defaultTimeLimitSeconds; }
    public void setDefaultTimeLimitSeconds(double defaultTimeLimitSeconds) { this.defaultTimeLimitSeconds = defaultTimeLimitSeconds; }
    public int getMaxMemoryLimitMb() { return maxMemoryLimitMb; }
    public void setMaxMemoryLimitMb(int maxMemoryLimitMb) { this.maxMemoryLimitMb = maxMemoryLimitMb; }
    public int getMinMemoryLimitMb() { return minMemoryLimitMb; }
    public void setMinMemoryLimitMb(int minMemoryLimitMb) { this.minMemoryLimitMb = minMemoryLimitMb; }
    public int getDefaultMemoryLimitMb() { return defaultMemoryLimitMb; }
    public void setDefaultMemoryLimitMb(int defaultMemoryLimitMb) { this.defaultMemoryLimitMb = defaultMemoryLimitMb; }
}
