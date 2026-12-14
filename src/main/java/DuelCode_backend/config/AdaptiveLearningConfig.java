package DuelCode_backend.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/**
 * Adaptive-learning thresholds. Every number the recommendation engine uses
 * lives here (bound from `learning.*` in application.properties / env vars),
 * never scattered as literals in service code.
 */
@Configuration
@EnableConfigurationProperties(AdaptiveLearningProperties.class)
public class AdaptiveLearningConfig {
}
