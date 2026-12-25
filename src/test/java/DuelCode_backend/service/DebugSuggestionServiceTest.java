package DuelCode_backend.service;

import DuelCode_backend.config.AiDebugProperties;
import DuelCode_backend.dto.DebugSuggestionRequest;
import DuelCode_backend.dto.DebugSuggestionResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.mock;

class DebugSuggestionServiceTest {

    private DebugSuggestionService service() {
        AiDebugProperties props = new AiDebugProperties(); // not configured: deterministic fallback
        return new DebugSuggestionService(mock(DuelCode_backend.repository.ProblemRepository.class), props, new ObjectMapper());
    }

    @Test
    void compilationErrorExtractsRealLineAndExplainsMissingSemicolon() {
        String source = "class Main {\n    public static void main(String[] a) { int x = 1 }\n}";
        DebugSuggestionResponse r = service().suggest(DebugSuggestionRequest.builder()
            .sourceCode(source)
            .language("JAVA")
            .verdict("COMPILATION_ERROR")
            .compilationOutput("Main.java:2: error: ';' expected\n        int x = 1\n                 ^")
            .build());
        assertEquals("Compilation Error", r.getCategory());
        assertEquals(2, r.getLineNumber());
        assertTrue(r.getSuggestedFix().toLowerCase().contains("semicolon"));
        assertTrue(r.isFallback());
        assertFalse(r.isAiGenerated());
        assertNotNull(r.getFallbackMessage());
        assertNotNull(r.getDiagnostics());
        // Deterministic missing-semicolon fix is offered for user review, never applied automatically.
        assertEquals("class Main {\n    public static void main(String[] a) { int x = 1; }\n}", r.getSuggestedCode());
    }

    @Test
    void compilationErrorWithoutLineDoesNotInventLineNumber() {
        DebugSuggestionResponse r = service().suggest(DebugSuggestionRequest.builder()
            .sourceCode("print(")
            .language("PYTHON")
            .verdict("COMPILATION_ERROR")
            .compilationOutput("SyntaxError: unexpected EOF while parsing")
            .build());
        assertEquals("Compilation Error", r.getCategory());
        assertNull(r.getLineNumber());
        assertNull(r.getSuggestedCode());
    }

    @Test
    void runtimeErrorIdentifiesDivisionByZeroAndPythonLine() {
        DebugSuggestionResponse r = service().suggest(DebugSuggestionRequest.builder()
            .sourceCode("print(1/0)")
            .language("PYTHON")
            .verdict("RUNTIME_ERROR")
            .stderr("Traceback (most recent call last):\n  File \"main.py\", line 1, in <module>\n    print(1/0)\nZeroDivisionError: division by zero")
            .build());
        assertEquals("Runtime Error", r.getCategory());
        assertEquals(1, r.getLineNumber());
        assertTrue(r.getProblemExplanation().toLowerCase().contains("zero"));
        assertNotNull(r.getSuggestedFix());
        assertNotNull(r.getLearningTip());
    }

    @Test
    void wrongAnswerUsesCautiousWordingAndNoHiddenData() {
        DebugSuggestionResponse r = service().suggest(DebugSuggestionRequest.builder()
            .sourceCode("for i in range(n - 1): pass")
            .language("PYTHON")
            .problemId(null)
            .verdict("WRONG_ANSWER")
            .customInput("5 10")
            .customOutput("15")
            .build());
        assertEquals("Wrong Answer", r.getCategory());
        assertNull(r.getLineNumber());
        assertTrue(r.getProblemExplanation().startsWith("Possible issue"));
        assertFalse(r.getProblemExplanation().toLowerCase().contains("hidden test input"));
        assertNotNull(r.getDiagnostics());
    }
}
