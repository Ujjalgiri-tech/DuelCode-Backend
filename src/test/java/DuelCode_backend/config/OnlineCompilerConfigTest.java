package DuelCode_backend.config;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class OnlineCompilerConfigTest {

    @Test
    void missingKeyWarnsOnlyWhenNotRequired() {
        OnlineCompilerProperties props = new OnlineCompilerProperties();
        props.setApiKey("");
        props.setRequired(false);
        assertDoesNotThrow(() -> OnlineCompilerConfig.verifyApiKey(props));
    }

    @Test
    void missingKeyFailsStartupWithClearMessageWhenRequired() {
        OnlineCompilerProperties props = new OnlineCompilerProperties();
        props.setApiKey("   ");
        props.setRequired(true);

        IllegalStateException ex = assertThrows(IllegalStateException.class,
            () -> OnlineCompilerConfig.verifyApiKey(props));
        assertEquals("OnlineCompiler API key is not configured.", ex.getMessage());
    }

    @Test
    void presentKeyPassesStartupCheck() {
        OnlineCompilerProperties props = new OnlineCompilerProperties();
        props.setApiKey("test-key-value");
        props.setRequired(true);
        assertDoesNotThrow(() -> OnlineCompilerConfig.verifyApiKey(props));
    }

    @Test
    void compilerMappingUsesConfiguredIdsAndRejectsUnsupported() {
        OnlineCompilerProperties props = new OnlineCompilerProperties();
        assertEquals("python-3.14", props.compilerFor(DuelCode_backend.Enum.ProgrammingLanguage.PYTHON));
        assertEquals("openjdk-25", props.compilerFor(DuelCode_backend.Enum.ProgrammingLanguage.JAVA));
        assertEquals("gcc-15", props.compilerFor(DuelCode_backend.Enum.ProgrammingLanguage.C));
        assertEquals("g++-15", props.compilerFor(DuelCode_backend.Enum.ProgrammingLanguage.CPP));
        assertNull(props.compilerFor(DuelCode_backend.Enum.ProgrammingLanguage.JAVASCRIPT));
    }
}
