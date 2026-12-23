package DuelCode_backend.integration;

import DuelCode_backend.Enum.Difficulty;
import DuelCode_backend.dto.CodeRunResponse;
import DuelCode_backend.model.Problem;
import DuelCode_backend.model.TestCase;
import DuelCode_backend.repository.ProblemRepository;
import DuelCode_backend.repository.TestCaseRepository;
import DuelCode_backend.service.CodeExecutionService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;

import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Public landing endpoints and guest Level 1 execution boundaries:
 * - catalog, Level 1 problem, public samples and executable languages are public;
 * - guest run is public (custom input only) and never creates a submission;
 * - official submit and authenticated question APIs stay protected.
 */
@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
    "spring.datasource.url=jdbc:h2:mem:publicapi;DB_CLOSE_DELAY=-1;MODE=MySQL;DATABASE_TO_LOWER=TRUE;NON_KEYWORDS=YEAR",
    "duelcode.question-bank.import-on-startup=false"
})
class PublicApiIntegrationTest {

    @Autowired MockMvc mockMvc;
    @Autowired ProblemRepository problemRepository;
    @Autowired TestCaseRepository testCaseRepository;
    @MockBean CodeExecutionService executionService;

    private Problem problem;

    @BeforeEach
    void seedProblem() {
        testCaseRepository.deleteAll();
        problemRepository.deleteAll();
        problem = problemRepository.save(Problem.builder()
            .title("Public Sum Preview")
            .slug("public-sum-preview")
            .description("Read two numbers and print their sum.")
            .difficulty(Difficulty.EASY)
            .inputFormat("Two integers separated by a space.")
            .outputFormat("Their sum.")
            .supportedLanguages("PYTHON,JAVA,C,CPP")
            .timeLimit(2)
            .memoryLimit(256)
            .active(true)
            .build());
        testCaseRepository.save(TestCase.builder()
            .problem(problem).input("1 2").expectedOutput("3").isSample(true).build());
        testCaseRepository.save(TestCase.builder()
            .problem(problem).input("40 2").expectedOutput("42-secret-output").isSample(false).build());
    }

    @Test
    void publicLevelCatalogIsReadableWithoutAuth() throws Exception {
        mockMvc.perform(get("/api/public/levels"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.length()").value(10))
            .andExpect(jsonPath("$.data[0].levelNumber").value(1))
            .andExpect(jsonPath("$.data[0].title").value("Coding Initiation"))
            .andExpect(jsonPath("$.data[0].xpReward").value(100));
    }

    @Test
    void publicLevelOneReturnsRealProblemAndOnlySampleTests() throws Exception {
        mockMvc.perform(get("/api/public/level-1"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.levelNumber").value(1))
            .andExpect(jsonPath("$.data.problem.title").value("Public Sum Preview"))
            .andExpect(jsonPath("$.data.sampleTestCases.length()").value(1))
            .andExpect(jsonPath("$.data.sampleTestCases[0].input").value("1 2"))
            .andExpect(jsonPath("$.data.sampleTestCases[0].expectedOutput").value("3"))
            .andExpect(content().string(not(containsString("42-secret-output"))));
    }

    @Test
    void executionLanguagesAreReadableWithoutAuth() throws Exception {
        mockMvc.perform(get("/api/code/languages"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data").isArray());
    }

    @Test
    void guestRunWorksWithoutAuthAndReturnsRealServiceResult() throws Exception {
        when(executionService.run(any())).thenReturn(CodeRunResponse.builder()
            .success(true).stdout("3\n").status("Accepted").exitCode(0).language("PYTHON").build());

        mockMvc.perform(post("/api/code/guest/run")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"sourceCode\":\"print(3)\",\"language\":\"PYTHON\",\"input\":\"1 2\"}"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.data.success").value(true))
            .andExpect(jsonPath("$.data.stdout").value("3\n"));
    }

    @Test
    void officialSubmitStillRequiresAuthentication() throws Exception {
        mockMvc.perform(post("/api/code/submit")
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"problemId\":1,\"sourceCode\":\"print(1)\",\"language\":\"PYTHON\"}"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void questionBankStillRequiresAuthentication() throws Exception {
        mockMvc.perform(get("/api/questions"))
            .andExpect(status().isUnauthorized());
    }
}
