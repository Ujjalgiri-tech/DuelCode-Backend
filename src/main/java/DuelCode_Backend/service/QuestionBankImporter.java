package DuelCode_Backend.service;

import DuelCode_Backend.dto.QuestionBankEntry;
import DuelCode_Backend.dto.QuestionImportReport;
import DuelCode_Backend.model.Problem;
import DuelCode_Backend.repository.ProblemRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Idempotent, batched question-bank importer.
 *
 * <ul>
 *   <li>Avoids duplicates: skips questions whose slug OR title already exist,
 *       and de-duplicates within the incoming batch.</li>
 *   <li>Preserves existing question records (never overwrites).</li>
 *   <li>Supports batch imports (chunked) for future 1,000+ question datasets.</li>
 *   <li>Reports inserted / skipped / rejected counts + per-question errors.</li>
 *   <li>Rejects invalid records (blank title/statement, &lt;2 examples,
 *       &lt;5 hidden test cases, bad difficulty) without aborting the batch.</li>
 * </ul>
 */
@Service
public class QuestionBankImporter {

    private static final Logger log = LoggerFactory.getLogger(QuestionBankImporter.class);
    public static final int MIN_EXAMPLES = 2;
    public static final int MIN_HIDDEN_TESTS = 5;
    public static final int DEFAULT_BATCH_SIZE = 50;

    private final ProblemRepository problemRepository;
    private final QuestionBankWriter writer;
    private final ObjectMapper objectMapper;

    public QuestionBankImporter(ProblemRepository problemRepository,
                                QuestionBankWriter writer,
                                ObjectMapper objectMapper) {
        this.problemRepository = problemRepository;
        this.writer = writer;
        this.objectMapper = objectMapper;
    }

    /** Parse a JSON array of question-bank entries. */
    public List<QuestionBankEntry> parseJson(String json) {
        try {
            return objectMapper.readValue(json,
                objectMapper.getTypeFactory().constructCollectionType(List.class, QuestionBankEntry.class));
        } catch (Exception e) {
            throw new DuelCode_Backend.exception.InvalidRequestException("Invalid question-bank JSON: " + e.getMessage());
        }
    }

    /** Import parsed entries in batches. */
    public QuestionImportReport importQuestions(List<QuestionBankEntry> entries, int batchSize) {
        int inserted = 0, skipped = 0, rejected = 0, total = 0;
        List<String> errors = new ArrayList<>();
        if (entries == null || entries.isEmpty()) return QuestionImportReport.of(0, 0, 0, 0, errors);

        int effectiveBatch = batchSize <= 0 ? DEFAULT_BATCH_SIZE : batchSize;
        // de-duplicate within incoming batch (by normalized slug + title)
        Set<String> seenSlugs = new HashSet<>();
        Set<String> seenTitles = new HashSet<>();

        List<List<QuestionBankEntry>> batches = chunk(entries, effectiveBatch);
        for (List<QuestionBankEntry> batch : batches) {
            for (QuestionBankEntry e : batch) {
                total++;
                String label = e == null ? "<null>" : (e.getTitle() == null ? "<untitled>" : e.getTitle());
                // validation
                String invalid = validate(e);
                if (invalid != null) {
                    rejected++;
                    errors.add(label + ": " + invalid);
                    continue;
                }
                String slug = slugOf(e);
                String titleKey = e.getTitle().trim().toLowerCase();
                // duplicate within batch
                if (!seenSlugs.add(slug) || !seenTitles.add(titleKey)) {
                    skipped++;
                    continue;
                }
                // duplicate already in DB (preserve existing)
                if (problemRepository.existsBySlug(slug) || problemRepository.existsByTitleIgnoreCase(e.getTitle().trim())) {
                    skipped++;
                    continue;
                }
                try {
                    writer.insert(e);
                    inserted++;
                } catch (Exception ex) {
                    rejected++;
                    errors.add(label + ": " + ex.getClass().getSimpleName() + ": " + ex.getMessage());
                    log.warn("Rejected question '{}': {}", label, ex.getMessage());
                }
            }
        }
        return QuestionImportReport.of(inserted, skipped, rejected, total, errors);
    }

    /** Import a raw JSON array string. */
    public QuestionImportReport importJson(String json, int batchSize) {
        return importQuestions(parseJson(json), batchSize);
    }

    /** Returns an error string if invalid, else null. */
    public String validate(QuestionBankEntry e) {
        if (e == null) return "null entry";
        if (e.getTitle() == null || e.getTitle().isBlank()) return "missing title";
        if (e.resolveStatement() == null || e.resolveStatement().isBlank()) return "missing problem statement";
        if (e.getModule() == null || e.getModule().isBlank()) return "missing module";
        if (e.getDifficulty() != null && !isValidDifficulty(e.getDifficulty())) return "invalid difficulty: " + e.getDifficulty();
        if (e.getExamples() == null || e.getExamples().size() < MIN_EXAMPLES) return "at least " + MIN_EXAMPLES + " public examples required";
        for (QuestionBankEntry.ExampleEntry ex : e.getExamples()) {
            if (ex == null || ex.getOutput() == null) return "example missing output";
        }
        List<QuestionBankEntry.TestCaseEntry> hidden = e.resolveHidden();
        if (hidden.size() < MIN_HIDDEN_TESTS) return "at least " + MIN_HIDDEN_TESTS + " hidden test cases required";
        for (QuestionBankEntry.TestCaseEntry tc : hidden) {
            if (tc == null) return "null hidden test case";
            if (tc.getInput() == null) return "hidden test case missing input";
            if (tc.resolveOutput() == null) return "hidden test case missing expected output";
        }
        if (e.getInputFormat() == null || e.getInputFormat().isBlank()) return "missing input format";
        if (e.getOutputFormat() == null || e.getOutputFormat().isBlank()) return "missing output format";
        return null;
    }

    private boolean isValidDifficulty(String d) {
        try { DuelCode_Backend.Enum.Difficulty.valueOf(d.trim().toUpperCase()); return true; }
        catch (Exception ex) { return false; }
    }

    private String slugOf(QuestionBankEntry e) {
        return (e.getSlug() != null && !e.getSlug().isBlank()) ? e.getSlug() : Problem.slugify(e.getTitle());
    }

    private List<List<QuestionBankEntry>> chunk(List<QuestionBankEntry> list, int size) {
        List<List<QuestionBankEntry>> out = new ArrayList<>();
        for (int i = 0; i < list.size(); i += size) {
            out.add(list.subList(i, Math.min(i + size, list.size())));
        }
        return out;
    }
}
