package DuelCode_Backend.util;

import DuelCode_Backend.dto.QuestionImportReport;
import DuelCode_Backend.service.ModuleSeeder;
import DuelCode_Backend.service.QuestionBankImporter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;

/**
 * On startup (when {@code duelcode.question-bank.import-on-startup=true}),
 * seeds the 15 core modules and imports the bundled original question bank
 * from {@code classpath:question-bank/questions.json}. Idempotent.
 */
@Component
@Order(100)
public class QuestionBankImportRunner implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(QuestionBankImportRunner.class);

    private final ModuleSeeder moduleSeeder;
    private final QuestionBankImporter importer;
    private final ResourceLoader resourceLoader;
    private final boolean importOnStartup;
    private final int batchSize;
    private final String resourceLocation;

    public QuestionBankImportRunner(ModuleSeeder moduleSeeder,
                                    QuestionBankImporter importer,
                                    ResourceLoader resourceLoader,
                                    @Value("${duelcode.question-bank.import-on-startup:true}") boolean importOnStartup,
                                    @Value("${duelcode.question-bank.batch-size:50}") int batchSize,
                                    @Value("${duelcode.question-bank.resource:classpath:question-bank/questions.json}") String resourceLocation) {
        this.moduleSeeder = moduleSeeder;
        this.importer = importer;
        this.resourceLoader = resourceLoader;
        this.importOnStartup = importOnStartup;
        this.batchSize = batchSize;
        this.resourceLocation = resourceLocation;
    }

    @Override
    public void run(String... args) {
        moduleSeeder.seedCoreModules();
        if (!importOnStartup) {
            log.info("Question-bank startup import disabled (duelcode.question-bank.import-on-startup=false)");
            return;
        }
        try {
            Resource resource = resourceLoader.getResource(resourceLocation);
            if (!resource.exists()) {
                log.warn("Question-bank resource not found: {}", resourceLocation);
                return;
            }
            String json = resource.getContentAsString(StandardCharsets.UTF_8);
            QuestionImportReport report = importer.importJson(json, batchSize);
            log.info("Question-bank import: inserted={} skipped={} rejected={} total={}",
                report.inserted(), report.skipped(), report.rejected(), report.totalProcessed());
            if (report.rejected() > 0) {
                log.warn("Question-bank rejections: {}", report.errors());
            }
        } catch (Exception e) {
            log.error("Question-bank startup import failed: {}", e.getMessage());
        }
    }
}
