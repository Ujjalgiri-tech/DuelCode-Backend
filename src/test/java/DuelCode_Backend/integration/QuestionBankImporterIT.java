package DuelCode_Backend.integration;

import DuelCode_Backend.Enum.Difficulty;
import DuelCode_Backend.dto.QuestionBankEntry;
import DuelCode_Backend.dto.QuestionImportReport;
import DuelCode_Backend.model.Module;
import DuelCode_Backend.model.Problem;
import DuelCode_Backend.model.TestCase;
import DuelCode_Backend.repository.ModuleRepository;
import DuelCode_Backend.repository.ProblemRepository;
import DuelCode_Backend.repository.TestCaseRepository;
import DuelCode_Backend.service.ModuleSeeder;
import DuelCode_Backend.service.QuestionBankImporter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.core.io.ResourceLoader;

import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Phase 9A database tests against a REAL database (H2 in-memory here; the same
 * code runs against MySQL). Verifies counts per module, difficulty
 * distribution, uniqueness, examples/test-case validity, and idempotency.
 */
@SpringBootTest
class QuestionBankImporterIT {

    @Autowired QuestionBankImporter importer;
    @Autowired ModuleSeeder moduleSeeder;
    @Autowired ModuleRepository moduleRepository;
    @Autowired ProblemRepository problemRepository;
    @Autowired TestCaseRepository testCaseRepository;
    @Autowired ResourceLoader resourceLoader;

    private List<QuestionBankEntry> loadBank() throws Exception {
        var res = resourceLoader.getResource("classpath:question-bank/questions.json");
        return importer.parseJson(res.getContentAsString(StandardCharsets.UTF_8));
    }

    @Test
    @org.springframework.transaction.annotation.Transactional
    void importsBankWithCorrectStructureAndIsIdempotent() throws Exception {
        List<QuestionBankEntry> bank = loadBank();
        assertTrue(bank.size() >= 300, "dataset has >=300 questions, got " + bank.size());

        moduleSeeder.seedCoreModules();
        // reset for clean verification
        problemRepository.deleteAll();
        testCaseRepository.deleteAll();

        QuestionImportReport first = importer.importQuestions(bank, 25); // batched
        assertEquals(0, first.rejected(), "no rejects: " + first.errors());
        assertEquals(bank.size(), first.inserted() + first.skipped());
        assertTrue(first.inserted() >= 300, "inserted >=300, got " + first.inserted());

        // modules = 15
        assertTrue(moduleRepository.count() >= 15);

        // counts per module
        Map<String, Long> perModule = problemRepository.findAll().stream()
            .collect(Collectors.groupingBy(p -> p.getModule() == null ? "?" : p.getModule().getName(), Collectors.counting()));
        for (Module m : moduleRepository.findAll()) {
            long c = perModule.getOrDefault(m.getName(), 0L);
            // only core modules seeded from bank need >=20
            if (ModuleSeeder.CORE_MODULES.contains(m.getName())) {
                assertTrue(c >= 20, "module " + m.getName() + " has " + c + " (<20)");
            }
        }

        // difficulty distribution ~40/45/15
        long total = problemRepository.count();
        long easy = problemRepository.findAll().stream().filter(p -> p.getDifficulty() == Difficulty.EASY).count();
        long medium = problemRepository.findAll().stream().filter(p -> p.getDifficulty() == Difficulty.MEDIUM).count();
        long hard = problemRepository.findAll().stream().filter(p -> p.getDifficulty() == Difficulty.HARD).count();
        assertEquals(total, easy + medium + hard);
        assertTrue(easy * 100 / total >= 30 && easy * 100 / total <= 55, "easy% ~40 got " + easy * 100 / total);
        assertTrue(medium * 100 / total >= 30 && medium * 100 / total <= 60, "medium% ~45 got " + medium * 100 / total);
        assertTrue(hard * 100 / total >= 8 && hard * 100 / total <= 25, "hard% ~15 got " + hard * 100 / total);

        // uniqueness
        long distinctTitles = problemRepository.findAll().stream().map(p -> p.getTitle().toLowerCase()).distinct().count();
        assertEquals(total, distinctTitles);
        long distinctSlugs = problemRepository.findAll().stream().map(Problem::getSlug).distinct().count();
        assertEquals(total, distinctSlugs);

        // every question: non-empty statement + fields, >=2 examples, >=5 hidden, starter code, supported langs
        for (Problem p : problemRepository.findAll()) {
            assertNotNull(p.getSlug());
            assertFalse(p.getTitle().isBlank());
            assertNotNull(p.getDescription());
            assertFalse(p.getDescription().isBlank(), p.getTitle());
            assertNotNull(p.getConstraints());
            assertNotNull(p.getInputFormat());
            assertNotNull(p.getOutputFormat());
            assertNotNull(p.getEditorial());
            assertTrue(Boolean.TRUE.equals(p.getActive()));
            assertNotNull(p.getTimeLimit());
            assertNotNull(p.getMemoryLimit());
            assertNotNull(p.getSupportedLanguages());
            assertFalse(p.getStarterCode() == null || p.getStarterCode().isEmpty(), p.getTitle());
            // language-specific starter present
            for (String lang : new String[]{"C", "CPP", "JAVA", "PYTHON", "JAVASCRIPT"}) {
                assertTrue(p.getStarterCode().containsKey(lang), p.getTitle() + " missing starter " + lang);
                assertFalse(p.getStarterCode().get(lang).isBlank());
            }
            long examples = p.getExampleList() == null ? 0 : p.getExampleList().size();
            assertTrue(examples >= 2, p.getTitle() + " examples=" + examples);
            List<TestCase> cases = testCaseRepository.findByProblemId(p.getId());
            long hidden = cases.stream().filter(c -> !c.isSample()).count();
            assertTrue(hidden >= 5, p.getTitle() + " hidden=" + hidden);
            for (TestCase tc : cases) {
                assertNotNull(tc.getInput());
                assertNotNull(tc.getExpectedOutput());
            }
        }

        // ---- idempotency: import twice creates no duplicates; preserves existing ----
        long before = problemRepository.count();
        QuestionImportReport second = importer.importQuestions(bank, 25);
        assertEquals(0, second.inserted(), "second import inserts nothing");
        assertEquals(bank.size(), second.skipped());
        assertEquals(before, problemRepository.count(), "no duplicates after re-import");
    }
}

