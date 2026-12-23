package DuelCode_backend.integration;

import DuelCode_backend.Enum.Difficulty;
import DuelCode_backend.model.Problem;
import DuelCode_backend.model.Role;
import DuelCode_backend.model.TestCase;
import DuelCode_backend.model.User;
import DuelCode_backend.repository.ProblemRepository;
import DuelCode_backend.repository.RoleRepository;
import DuelCode_backend.repository.TestCaseRepository;
import DuelCode_backend.repository.UserRepository;
import DuelCode_backend.security.JwtService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Assumptions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

/**
 * LIVE integration tests against the real OnlineCompiler.io API through the
 * real Spring Boot HTTP stack (security filter, controllers, services, H2 DB).
 * The API key is read from DuelCode_Backend/.env and injected as a property;
 * it is never printed or asserted in output.
 *
 * Run explicitly: ./mvnw.cmd test -Dtest=OnlineCompilerLiveIT
 */
@SpringBootTest(webEnvironment = SpringBootTest.WebEnvironment.RANDOM_PORT)
class OnlineCompilerLiveIT {

    private static final ObjectMapper MAPPER = new ObjectMapper();

    private static String readEnvKey() {
        for (Path p : List.of(Paths.get(".env"), Paths.get("DuelCode_Backend", ".env"))) {
            try {
                if (!Files.exists(p)) continue;
                for (String line : Files.readAllLines(p, StandardCharsets.UTF_8)) {
                    String trimmed = line.trim();
                    if (trimmed.startsWith("#")) continue;
                    if (trimmed.startsWith("ONLINECOMPILER_API_KEY=")) {
                        String v = trimmed.substring("ONLINECOMPILER_API_KEY=".length()).trim();
                        if ((v.startsWith("\"") && v.endsWith("\"")) || (v.startsWith("'") && v.endsWith("'"))) {
                            v = v.substring(1, v.length() - 1);
                        }
                        return v;
                    }
                }
            } catch (Exception ignored) {
                // try next location
            }
        }
        String env = System.getenv("ONLINECOMPILER_API_KEY");
        return env == null ? "" : env.trim();
    }

    private static final String API_KEY = readEnvKey();

    @DynamicPropertySource
    static void onlineCompilerProps(DynamicPropertyRegistry registry) {
        registry.add("onlinecompiler.api-key", () -> API_KEY);
        registry.add("onlinecompiler.required", () -> "false");
    }

    @Autowired TestRestTemplate restTemplate;
    @Autowired JwtService jwtService;
    @Autowired UserRepository userRepository;
    @Autowired RoleRepository roleRepository;
    @Autowired ProblemRepository problemRepository;
    @Autowired TestCaseRepository testCaseRepository;

    private String token;
    private Problem problem;
    private Problem unsolvedProblem;

    @BeforeEach
    void seed() {
        Assumptions.assumeTrue(API_KEY != null && !API_KEY.isBlank(),
            "ONLINECOMPILER_API_KEY is not configured; live tests skipped");

        Role role = roleRepository.findByName("ROLE_USER")
            .orElseGet(() -> roleRepository.save(Role.builder().name("ROLE_USER").build()));
        String suffix = String.valueOf(System.nanoTime());
        User user = userRepository.save(User.builder()
            .email("live-" + suffix + "@example.com")
            .username("live" + suffix)
            .fullName("Live Test")
            .emailVerified(true)
            .roles(new HashSet<>(Set.of(role)))
            .build());
        token = jwtService.generateToken(user.getEmail(), List.of("ROLE_USER"), user.getId());

        problem = problemRepository.save(Problem.builder()
            .title("Live n+10 " + suffix)
            .slug("live-n-plus-10-" + suffix)
            .description("Read n and print n + 10")
            .difficulty(Difficulty.EASY)
            .supportedLanguages("C,CPP,JAVA,PYTHON")
            .timeLimit(3)
            .memoryLimit(256)
            .active(true)
            .tags(new HashSet<>(Set.of("arrays")))
            .build());
        testCaseRepository.save(TestCase.builder().problem(problem).input("5\n").expectedOutput("15\n").isSample(true).build());
        testCaseRepository.save(TestCase.builder().problem(problem).input("0\n").expectedOutput("10\n").isSample(false).build());
        testCaseRepository.save(TestCase.builder().problem(problem).input("-3\n").expectedOutput("7\n").isSample(false).build());

        unsolvedProblem = problemRepository.save(Problem.builder()
            .title("Live unsolved practice " + suffix)
            .slug("live-unsolved-" + suffix)
            .description("unsolved practice")
            .difficulty(Difficulty.EASY)
            .supportedLanguages("PYTHON")
            .timeLimit(2)
            .memoryLimit(256)
            .active(true)
            .tags(new HashSet<>(Set.of("arrays")))
            .build());
        testCaseRepository.save(TestCase.builder().problem(unsolvedProblem).input("1\n").expectedOutput("2\n").isSample(true).build());
    }

    // ------------------------------------------------------------ helpers

    private ResponseEntity<String> postRaw(String path, Object body, boolean auth) {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        if (auth) headers.setBearerAuth(token);
        try {
            return restTemplate.exchange(path, HttpMethod.POST,
                new HttpEntity<>(body, headers), String.class);
        } catch (Exception e) {
            throw new RuntimeException("HTTP call failed for " + path + ": " + e.getMessage(), e);
        }
    }

    private JsonNode postOk(String path, Object body) {
        ResponseEntity<String> res = postRaw(path, body, true);
        assertEquals(200, res.getStatusCode().value(), "HTTP " + res.getStatusCode() + " body=" + res.getBody());
        try {
            JsonNode root = MAPPER.readTree(res.getBody());
            assertTrue(root.path("success").asBoolean(), "success=false body=" + res.getBody());
            return root.path("data");
        } catch (Exception e) {
            throw new RuntimeException("Invalid JSON response", e);
        }
    }

    private JsonNode run(String language, String sourceCode, String input) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("sourceCode", sourceCode);
        body.put("language", language);
        body.put("input", input);
        return postOk("/api/code/run", body);
    }

    private JsonNode submit(String language, String sourceCode) {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("problemId", problem.getId());
        body.put("sourceCode", sourceCode);
        body.put("language", language);
        return postOk("/api/code/submit", body);
    }

    private void assertRun15(JsonNode data, String expectedCompiler) {
        assertTrue(data.path("success").asBoolean(), "run failed: " + data);
        assertEquals("Accepted", data.path("status").asText(), data.toString());
        assertEquals("15", data.path("stdout").asText().trim(), data.toString());
        assertEquals(0, data.path("exitCode").asInt(-1), data.toString());
        assertEquals(expectedCompiler, data.path("compiler").asText(), data.toString());
        assertFalse(data.path("executionTime").isNull(), data.toString());
        assertTrue(data.path("memory").asInt(0) > 0, data.toString());
    }

    // -------------------------------------------------------------- RUN tests

    @Test
    void runPythonReturns15ForInput5() {
        JsonNode data = run("PYTHON", "n = int(input())\nprint(n + 10)", "5");
        assertRun15(data, "python-3.14");
    }

    @Test
    void runJavaReturns15ForInput5() {
        String code = """
            import java.util.Scanner;

            public class Main {
                public static void main(String[] args) {
                    Scanner sc = new Scanner(System.in);
                    int n = sc.nextInt();
                    System.out.println(n + 10);
                }
            }
            """;
        JsonNode data = run("JAVA", code, "5");
        assertRun15(data, "openjdk-25");
    }

    @Test
    void runCReturns15ForInput5() {
        String code = """
            #include <stdio.h>

            int main() {
                int n;
                scanf("%d", &n);
                printf("%d\\n", n + 10);
                return 0;
            }
            """;
        JsonNode data = run("C", code, "5");
        assertRun15(data, "gcc-15");
    }

    @Test
    void runCppReturns15ForInput5() {
        String code = """
            #include <iostream>
            using namespace std;

            int main() {
                int n;
                cin >> n;
                cout << n + 10 << endl;
                return 0;
            }
            """;
        JsonNode data = run("CPP", code, "5");
        assertRun15(data, "g++-15");
    }

    // ----------------------------------------------------------- SUBMIT tests

    @Test
    void submitCorrectPythonPassesAllThreeTestCasesAndUpdatesAnalytics() throws Exception {
        JsonNode data = submit("PYTHON", "n = int(input())\nprint(n + 10)");

        assertEquals("ACCEPTED", data.path("verdict").asText(), data.toString());
        assertEquals(3, data.path("passedTestCases").asInt(), data.toString());
        assertEquals(3, data.path("totalTestCases").asInt(), data.toString());
        assertEquals(100.0, data.path("score").asDouble(), 0.01, data.toString());
        assertEquals("COMPLETED", data.path("executionStatus").asText(), data.toString());
        assertTrue(data.path("submissionId").asLong() > 0, data.toString());

        JsonNode cases = data.path("testCaseResults");
        assertEquals(3, cases.size(), data.toString());
        assertEquals("15", cases.get(0).path("actualOutput").asText().trim());
        // Hidden tests must never expose expected output, input or actual output.
        JsonNode hidden = cases.get(1);
        assertTrue(hidden.path("hidden").asBoolean());
        assertTrue(hidden.path("passed").asBoolean());
        assertTrue(hidden.path("expectedOutput").isNull(), hidden.toString());
        assertTrue(hidden.path("input").isNull(), hidden.toString());
        assertTrue(hidden.path("actualOutput").isNull(), hidden.toString());
        String hiddenJson = hidden.toString();
        assertFalse(hiddenJson.contains("\"10\""));
        assertFalse(hiddenJson.contains("\"0\\n\""));

        // Coding session sync persists true active time and prevents duplicates.
        Map<String, Object> session = new LinkedHashMap<>();
        session.put("problemId", problem.getId());
        session.put("activeSeconds", 65);
        session.put("paused", false);
        session.put("status", "ACTIVE");
        session.put("runCount", 1);
        session.put("submitCount", 1);
        JsonNode synced = postOk("/api/code/sessions/sync", session);
        assertEquals(65, synced.path("activeSeconds").asInt());
        session.put("activeSeconds", 30);
        JsonNode again = postOk("/api/code/sessions/sync", session);
        assertEquals(65, again.path("activeSeconds").asInt(), "active time must not shrink or duplicate");

        ResponseEntity<String> sessionGet = restTemplate.exchange("/api/code/sessions/" + problem.getId(),
            HttpMethod.GET, new HttpEntity<>(authHeaders()), String.class);
        assertEquals(200, sessionGet.getStatusCode().value());
        JsonNode stored = MAPPER.readTree(sessionGet.getBody()).path("data");
        assertEquals(65, stored.path("activeSeconds").asInt());

        // Skill analytics derived from the real judged submission.
        ResponseEntity<String> overviewRes = restTemplate.exchange("/api/skills/overview",
            HttpMethod.GET, new HttpEntity<>(authHeaders()), String.class);
        assertEquals(200, overviewRes.getStatusCode().value(), overviewRes.getBody());
        JsonNode overview = MAPPER.readTree(overviewRes.getBody()).path("data");
        assertEquals(1, overview.path("performance").path("totalOfficialSubmissions").asInt(), overview.toString());
        assertEquals(1, overview.path("performance").path("uniqueProblemsSolved").asInt(), overview.toString());
        assertEquals(100.0, overview.path("performance").path("acceptanceRate").asDouble(), 0.01);
        assertEquals(65, overview.path("performance").path("totalCodingTimeSeconds").asLong());
        JsonNode skills = overview.path("skills");
        assertTrue(skills.size() >= 1, overview.toString());
        boolean foundArrays = false;
        for (JsonNode s : skills) {
            if ("Arrays".equals(s.path("skill").asText())) {
                foundArrays = true;
                assertEquals(100.0, s.path("accuracy").asDouble(), 0.01);
                assertEquals("INSUFFICIENT_DATA", s.path("confidence").asText());
            }
        }
        assertTrue(foundArrays, overview.toString());
        assertTrue(overview.path("recommendations").size() >= 1, overview.toString());
        JsonNode firstRec = overview.path("recommendations").get(0);
        assertTrue(firstRec.path("problemId").asLong() > 0, firstRec.toString());
        assertNotEquals(problem.getId().longValue(), firstRec.path("problemId").asLong(),
            "solved problem must not be recommended back");
        assertEquals("Arrays", firstRec.path("skill").asText(), firstRec.toString());
        assertFalse(firstRec.path("reason").asText().isBlank(), firstRec.toString());
        assertFalse(firstRec.path("objective").asText().isBlank(), firstRec.toString());
    }

    @Test
    void submitWrongAnswerReturnsWrongAnswer() {
        JsonNode data = submit("PYTHON", "print(0)");
        assertEquals("WRONG_ANSWER", data.path("verdict").asText(), data.toString());
        assertEquals(0, data.path("passedTestCases").asInt(), data.toString());
        assertEquals(3, data.path("totalTestCases").asInt(), data.toString());
        assertEquals(0.0, data.path("score").asDouble(), 0.01, data.toString());
    }

    @Test
    void submitInvalidCCodeReturnsCompilationError() {
        JsonNode data = submit("C", "int main( { this is not C code }");
        assertEquals("COMPILATION_ERROR", data.path("verdict").asText(), data.toString());
        assertEquals(0, data.path("passedTestCases").asInt(), data.toString());
        assertFalse(data.path("compilationOutput").isNull(), "compiler output should be returned: " + data);
        assertFalse(data.path("compilationOutput").asText().isBlank());
    }

    @Test
    void submitCrashingPythonReturnsRuntimeError() {
        JsonNode data = submit("PYTHON", "print(1 / 0)");
        assertEquals("RUNTIME_ERROR", data.path("verdict").asText(), data.toString());
        assertEquals(0, data.path("passedTestCases").asInt(), data.toString());
    }

    // --------------------------------------------------------- security tests

    @Test
    void runRequiresAuthentication() {
        Map<String, Object> body = new LinkedHashMap<>();
        body.put("sourceCode", "print(1)");
        body.put("language", "PYTHON");
        body.put("input", "");
        ResponseEntity<String> res = postRaw("/api/code/run", body, false);
        assertEquals(401, res.getStatusCode().value(), res.getBody());
    }

    @Test
    void languagesListReturnsFourConfiguredCompilers() throws Exception {
        ResponseEntity<String> res = restTemplate.exchange("/api/code/languages", HttpMethod.GET,
            new HttpEntity<>(authHeaders()), String.class);
        assertEquals(200, res.getStatusCode().value());
        JsonNode list = MAPPER.readTree(res.getBody()).path("data");
        assertEquals(4, list.size(), list.toString());
        Map<String, String> expected = Map.of(
            "PYTHON", "python-3.14", "JAVA", "openjdk-25", "C", "gcc-15", "CPP", "g++-15");
        for (JsonNode l : list) {
            String key = l.path("canonicalKey").asText();
            assertEquals(expected.get(key), l.path("compiler").asText(), l.toString());
            assertTrue(l.path("available").asBoolean(), l.toString());
        }
    }

    @Test
    void unsupportedLanguageAndEmptyCodeReturnClearErrors() throws Exception {
        Map<String, Object> js = new LinkedHashMap<>();
        js.put("sourceCode", "console.log(1)");
        js.put("language", "JAVASCRIPT");
        js.put("input", "5");
        ResponseEntity<String> res = postRaw("/api/code/run", js, true);
        assertEquals(400, res.getStatusCode().value(), res.getBody());
        JsonNode err = MAPPER.readTree(res.getBody());
        assertFalse(err.path("success").asBoolean());
        assertEquals("Unsupported programming language.", err.path("message").asText());

        Map<String, Object> empty = new LinkedHashMap<>();
        empty.put("sourceCode", "   ");
        empty.put("language", "PYTHON");
        empty.put("input", "5");
        ResponseEntity<String> res2 = postRaw("/api/code/run", empty, true);
        assertEquals(400, res2.getStatusCode().value(), res2.getBody());
        JsonNode err2 = MAPPER.readTree(res2.getBody());
        assertTrue(err2.path("message").asText().toLowerCase().contains("source code"),
            err2.toString());
    }

    private HttpHeaders authHeaders() {
        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        return headers;
    }
}
