package DuelCode_backend.service;

import DuelCode_backend.config.OnlineCompilerProperties;
import DuelCode_backend.dto.CodeRunRequest;
import DuelCode_backend.dto.CodeRunResponse;
import DuelCode_backend.exception.InvalidRequestException;
import DuelCode_backend.exception.OnlineCompilerException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class CodeExecutionServiceTest {

    private OnlineCompilerService provider;
    private OnlineCompilerProperties props;
    private CodeExecutionService service;
    private final ObjectMapper mapper = new ObjectMapper();

    @BeforeEach
    void setUp() {
        provider = mock(OnlineCompilerService.class);
        props = new OnlineCompilerProperties();
        props.setApiKey("test-api-key");
        service = new CodeExecutionService(provider, props);
    }

    @Test
    void pythonRunMapsOutputTimeMemory() throws Exception {
        when(provider.runCode(eq("python-3.14"), anyString(), eq("5"), anyDouble(), anyInt()))
            .thenReturn(mapper.readTree("""
                {"output":"15\\n","error":"","status":"success","exit_code":0,
                 "truncated":false,"time":"0.0248","memory":"8192","time_limit":5,"memory_limit":256}
                """));
        CodeRunResponse r = service.run(CodeRunRequest.builder()
            .sourceCode("n = int(input())\nprint(n + 10)").language("PYTHON").input("5").build());

        assertTrue(r.isSuccess());
        assertEquals("15\n", r.getStdout());
        assertEquals("Accepted", r.getStatus());
        assertEquals(0, r.getExitCode());
        assertEquals(0.0248, r.getExecutionTime());
        assertEquals(8192, r.getMemory());
        assertEquals("python-3.14", r.getCompiler());
        assertEquals("PYTHON", r.getLanguage());
    }

    @Test
    void allFourLanguagesMapToConfiguredCompilers() throws Exception {
        when(provider.runCode(anyString(), anyString(), anyString(), any(), any()))
            .thenReturn(mapper.readTree("{\"output\":\"15\\n\",\"status\":\"success\",\"exit_code\":0,\"time\":\"0.01\",\"memory\":\"1000\"}"));
        for (String lang : new String[]{"PYTHON", "JAVA", "C", "CPP"}) {
            CodeRunResponse r = service.run(CodeRunRequest.builder()
                .sourceCode("code").language(lang).input("5").build());
            assertTrue(r.isSuccess());
        }
        verify(provider).runCode(eq("python-3.14"), anyString(), anyString(), any(), any());
        verify(provider).runCode(eq("openjdk-25"), anyString(), anyString(), any(), any());
        verify(provider).runCode(eq("gcc-15"), anyString(), anyString(), any(), any());
        verify(provider).runCode(eq("g++-15"), anyString(), anyString(), any(), any());
    }

    @Test
    void unsupportedLanguageIsRejected() {
        InvalidRequestException ex = assertThrows(InvalidRequestException.class,
            () -> service.run(CodeRunRequest.builder().sourceCode("x").language("JAVASCRIPT").build()));
        assertEquals("Unsupported programming language.", ex.getMessage());
    }

    @Test
    void blankSourceCodeIsRejected() {
        InvalidRequestException ex = assertThrows(InvalidRequestException.class,
            () -> service.run(CodeRunRequest.builder().sourceCode("   ").language("PYTHON").build()));
        assertEquals("Source code cannot be empty.", ex.getMessage());
    }

    @Test
    void missingKeyIsRejectedBeforeProviderCall() {
        props.setApiKey("");
        OnlineCompilerException ex = assertThrows(OnlineCompilerException.class,
            () -> service.run(CodeRunRequest.builder().sourceCode("print(1)").language("PYTHON").build()));
        assertEquals("OnlineCompiler API key is not configured.", ex.getMessage());
        verifyNoInteractions(provider);
    }

    @Test
    void timeLimitExceededMapsFromExitCode124() throws Exception {
        when(provider.runCode(anyString(), anyString(), anyString(), any(), any()))
            .thenReturn(mapper.readTree("""
                {"output":"","error":"timed out","status":"error","exit_code":124,
                 "signal":null,"truncated":false,"time":"2.0","memory":"9000","time_limit":2,"memory_limit":512}
                """));
        CodeRunResponse r = service.run(CodeRunRequest.builder().sourceCode("while True: pass").language("PYTHON").input("").build());
        assertFalse(r.isSuccess());
        assertEquals("Time Limit Exceeded", r.getStatus());
        assertTrue(r.getMessage().contains("2"));
    }

    @Test
    void memoryLimitExceededMapsFromExitCode137() throws Exception {
        when(provider.runCode(anyString(), anyString(), anyString(), any(), any()))
            .thenReturn(mapper.readTree("""
                {"output":"","error":"Memory limit exceeded","status":"error","exit_code":137,
                 "memory":"9000","time_limit":2,"memory_limit":64}
                """));
        CodeRunResponse r = service.run(CodeRunRequest.builder().sourceCode("x").language("C").input("").memoryLimitMb(64).build());
        assertEquals("Memory Limit Exceeded", r.getStatus());
    }

    @Test
    void compilerDiagnosticsBecomeCompilationOutput() throws Exception {
        when(provider.runCode(anyString(), anyString(), anyString(), any(), any()))
            .thenReturn(mapper.readTree("""
                {"output":"","error":"main.c: In function 'main':\\nmain.c:3:5: error: expected ';' before 'return'",
                 "status":"error","exit_code":1,"time":"0.02","memory":"1000"}
                """));
        CodeRunResponse r = service.run(CodeRunRequest.builder().sourceCode("int main(){}").language("C").input("").build());
        assertFalse(r.isSuccess());
        assertEquals("Compilation Error", r.getStatus());
        assertNotNull(r.getCompilationOutput());
        assertTrue(r.getCompilationOutput().contains("error: expected"));
        assertEquals("", r.getStderr());
    }

    @Test
    void runtimeErrorKeepsErrorTextButNoInternals() throws Exception {
        when(provider.runCode(anyString(), anyString(), anyString(), any(), any()))
            .thenReturn(mapper.readTree("""
                {"output":"","error":"Traceback (most recent call last):\\nZeroDivisionError: division by zero",
                 "status":"error","exit_code":1,"time":"0.02","memory":"1000"}
                """));
        CodeRunResponse r = service.run(CodeRunRequest.builder().sourceCode("print(1/0)").language("PYTHON").input("").build());
        assertEquals("Runtime Error", r.getStatus());
        assertTrue(r.getStderr().contains("ZeroDivisionError"));
        assertFalse(r.getMessage().contains("Exception"));
        assertFalse(r.getMessage().contains("test-api-key"));
    }

    @Test
    void limitsAreClampedToProviderSafeRange() {
        assertEquals(30.0, service.clampTime(99.0));
        assertEquals(2.0, service.clampTime(null));
        assertEquals(30.0, service.clampTime(30.0));
        assertEquals(512, service.clampMemory(4096));
        assertEquals(16, service.clampMemory(1));
        assertEquals(512, service.clampMemory(null));
    }

    @Test
    void oversizedSourceIsRejected() {
        String big = "a".repeat(100_001);
        InvalidRequestException ex = assertThrows(InvalidRequestException.class,
            () -> service.run(CodeRunRequest.builder().sourceCode(big).language("PYTHON").build()));
        assertTrue(ex.getMessage().contains("too large"));
    }
}
