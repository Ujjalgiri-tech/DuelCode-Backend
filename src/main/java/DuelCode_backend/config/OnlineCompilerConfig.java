package DuelCode_backend.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.web.client.RestClient;

/**
 * Reusable RestClient for OnlineCompiler.io. The Authorization header is set
 * once here from the backend-only API key; the key is never logged.
 */
@Configuration
@EnableConfigurationProperties(OnlineCompilerProperties.class)
public class OnlineCompilerConfig {

    private static final Logger log = LoggerFactory.getLogger(OnlineCompilerConfig.class);

    public static final String MISSING_KEY_MESSAGE = "OnlineCompiler API key is not configured.";

    @Bean
    public RestClient onlineCompilerRestClient(OnlineCompilerProperties props) {
        SimpleClientHttpRequestFactory factory = new SimpleClientHttpRequestFactory();
        factory.setConnectTimeout(Math.max(1000, props.getConnectTimeoutMs()));
        factory.setReadTimeout(Math.max(1000, props.getReadTimeoutMs()));

        RestClient.Builder builder = RestClient.builder()
            .baseUrl(props.getBaseUrl())
            .requestFactory(factory)
            .defaultHeader("Content-Type", "application/json");
        if (props.hasApiKey()) {
            builder.defaultRequest(req -> req.header("Authorization", props.getApiKey()));
        }
        return builder.build();
    }

    /**
     * Startup validation: a missing key logs a clear error. When
     * {@code onlinecompiler.required=true}, startup fails with a clear
     * configuration error (without printing any secret).
     */
    @Bean
    public ApplicationRunner onlineCompilerKeyCheck(OnlineCompilerProperties props) {
        return args -> verifyApiKey(props);
    }

    public static void verifyApiKey(OnlineCompilerProperties props) {
        if (!props.hasApiKey()) {
            if (props.isRequired()) {
                throw new IllegalStateException(MISSING_KEY_MESSAGE);
            }
            log.warn("{} Code run and submit endpoints will return an error until ONLINECOMPILER_API_KEY is set.",
                MISSING_KEY_MESSAGE);
        }
    }
}
