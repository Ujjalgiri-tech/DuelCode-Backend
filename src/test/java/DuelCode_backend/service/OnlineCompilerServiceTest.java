package DuelCode_backend.service;

import DuelCode_backend.config.OnlineCompilerProperties;
import DuelCode_backend.exception.OnlineCompilerException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.*;
import static org.springframework.test.web.client.response.MockRestResponseCreators.*;

class OnlineCompilerServiceTest {

    private OnlineCompilerProperties props;
    private MockRestServiceServer server;
    private OnlineCompilerService service;
    private final ObjectMapper mapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        props = new OnlineCompilerProperties();
        props.setApiKey("test-api-key");
        RestClient.Builder builder = RestClient.builder()
            .baseUrl("https://api.onlinecompiler.io")
            .defaultHeader("Content-Type", "application/json")
            .defaultRequest(req -> req.header("Authorization", props.getApiKey()));
        server = MockRestServiceServer.bindTo(builder).build();
        service = new OnlineCompilerService(builder.build(), props, mapper);
    }

    @Test
    void runCodePostsProviderSchemaAndParsesResponse() throws Exception {
        String response = """
            {"output":"15\\n","error":"","status":"success","exit_code":0,"signal":null,
             "truncated":false,"time":"0.0213","total":"0.03","memory":"8192",
             "time_limit":5,"memory_limit":256}
            """;
        server.expect(requestTo("https://api.onlinecompiler.io/api/run-code-sync/"))
            .andExpect(method(HttpMethod.POST))
            .andExpect(header("Authorization", "test-api-key"))
            .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_JSON))
            .andExpect(jsonPath("$.compiler").value("python-3.14"))
            .andExpect(jsonPath("$.code").value("n = int(input())\nprint(n + 10)"))
            .andExpect(jsonPath("$.input").value("5"))
            .andExpect(jsonPath("$.time_limit").value(5.0))
            .andExpect(jsonPath("$.memory_limit").value(256))
            .andRespond(withSuccess(response, MediaType.APPLICATION_JSON));

        JsonNode result = service.runCode("python-3.14", "n = int(input())\nprint(n + 10)", "5", 5.0, 256);

        assertEquals("15\n", result.get("output").asText());
        assertEquals(0, result.get("exit_code").asInt());
        server.verify();
    }

    @Test
    void runTestsSendsHiddenFlagAndExpectedOutput() throws Exception {
        String response = """
            {"verdict":"accepted","score":100.0,"passed":2,"total":2,
             "time_limit":2,"memory_limit":512,"compile_error":null,
             "tests":[{"verdict":"accepted","hidden":false,"time":"0.02","memory":"9000",
                       "exit_code":0,"signal":null,"output":"15\\n","error":"","truncated":false},
                      {"verdict":"accepted","hidden":true}],
             "summary":"2 of 2 tests passed."}
            """;
        server.expect(requestTo("https://api.onlinecompiler.io/api/run-tests/"))
            .andExpect(method(HttpMethod.POST))
            .andExpect(jsonPath("$.compiler").value("python-3.14"))
            .andExpect(jsonPath("$.tests[0].input").value("5\n"))
            .andExpect(jsonPath("$.tests[0].expected_output").value("15\n"))
            .andExpect(jsonPath("$.tests[0].hidden").value(false))
            .andExpect(jsonPath("$.tests[1].hidden").value(true))
            .andExpect(jsonPath("$.time_limit").value(2.0))
            .andExpect(jsonPath("$.memory_limit").value(256))
            .andRespond(withSuccess(response, MediaType.APPLICATION_JSON));

        JsonNode result = service.runTests("python-3.14", "code", List.of(
            new OnlineCompilerService.ProviderTest("5\n", "15\n", false),
            new OnlineCompilerService.ProviderTest("-5 10\n", "5\n", true)), 2.0, 256);

        assertEquals("accepted", result.get("verdict").asText());
        assertEquals(2, result.get("tests").size());
        server.verify();
    }

    @Test
    void rateLimitMapsTo429WithSafeMessage() {
        server.expect(requestTo("https://api.onlinecompiler.io/api/run-code-sync/"))
            .andRespond(withStatus(HttpStatus.TOO_MANY_REQUESTS)
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"error\":\"rate limit reached for key test-api-key\"}"));

        OnlineCompilerException ex = assertThrows(OnlineCompilerException.class,
            () -> service.runCode("python-3.14", "print(1)", "5", null, null));
        assertEquals(429, ex.getStatus().value());
        assertEquals("Execution limit reached. Please try again later.", ex.getMessage());
        assertFalse(ex.getMessage().contains("test-api-key"));
    }

    @Test
    void serviceUnavailableMapsTo503() {
        server.expect(requestTo("https://api.onlinecompiler.io/api/run-tests/"))
            .andRespond(withStatus(HttpStatus.SERVICE_UNAVAILABLE)
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"error\":\"Execution queue unavailable\"}"));

        OnlineCompilerException ex = assertThrows(OnlineCompilerException.class,
            () -> service.runTests("python-3.14", "print(1)",
                List.of(new OnlineCompilerService.ProviderTest("5", "15", false)), null, null));
        assertEquals(503, ex.getStatus().value());
        assertEquals("Code execution service is temporarily unavailable.", ex.getMessage());
    }

    @Test
    void missingKeyFailsBeforeAnyHttpCall() {
        props.setApiKey("");
        OnlineCompilerException ex = assertThrows(OnlineCompilerException.class,
            () -> service.runCode("python-3.14", "print(1)", "5", null, null));
        assertEquals(503, ex.getStatus().value());
        assertEquals("OnlineCompiler API key is not configured.", ex.getMessage());
    }

    @Test
    void badRequestIncludesSafeProviderError() {
        server.expect(requestTo("https://api.onlinecompiler.io/api/run-code-sync/"))
            .andRespond(withBadRequest()
                .contentType(MediaType.APPLICATION_JSON)
                .body("{\"error\":\"memory_limit above 512 needs a paid plan\"}"));

        OnlineCompilerException ex = assertThrows(OnlineCompilerException.class,
            () -> service.runCode("python-3.14", "print(1)", "5", 2.0, 1024));
        assertEquals(400, ex.getStatus().value());
        assertTrue(ex.getMessage().contains("memory_limit"));
        assertFalse(ex.getMessage().contains("test-api-key"));
    }
}
