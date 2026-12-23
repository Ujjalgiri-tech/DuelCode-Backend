package DuelCode_backend.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

/** Registers the skill-evaluation configuration properties ({@code skills.*}). */
@Configuration
@EnableConfigurationProperties(SkillEvaluationProperties.class)
public class SkillEvaluationConfig {
}
