package DuelCode_Backend.judge0.config;

import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Configuration;

@Configuration
@EnableConfigurationProperties(Judge0Properties.class)
public class Judge0Config {
    // Judge0Client is constructed in its own factory; see Judge0Client.
}
