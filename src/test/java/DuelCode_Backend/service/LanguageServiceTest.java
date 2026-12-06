package DuelCode_Backend.service;

import DuelCode_Backend.Enum.ProgrammingLanguage;
import DuelCode_Backend.exception.InvalidRequestException;
import DuelCode_Backend.judge0.client.Judge0Client;
import DuelCode_Backend.judge0.dto.Judge0Language;
import DuelCode_Backend.repository.SupportedLanguageRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Verifies NO Judge0 ids are hardcoded: ids are read from GET /languages.
 * Uses a mocked Judge0Client returning realistic Judge0 CE metadata.
 */
@ExtendWith(MockitoExtension.class)
class LanguageServiceTest {

    @Mock Judge0Client judge0Client;
    @Mock SupportedLanguageRepository repository;

    LanguageService service;

    @BeforeEach
    void setup() {
        service = new LanguageService(judge0Client, repository, 600_000);
        // realistic Judge0 CE language names; ids intentionally arbitrary in test
        lenient().when(judge0Client.getLanguages()).thenReturn(List.of(
            Judge0Language.builder().id(11).name("C (GCC 9.2.0)").build(),
            Judge0Language.builder().id(12).name("C (Clang 7.0.1)").build(),
            Judge0Language.builder().id(21).name("C++ (GCC 9.2.0)").build(),
            Judge0Language.builder().id(31).name("Java (OpenJDK 13.0.1)").build(),
            Judge0Language.builder().id(41).name("Python (3.8.1)").build(),
            Judge0Language.builder().id(42).name("Python (2.7.17)").build(),
            Judge0Language.builder().id(51).name("JavaScript (Node.js 12.14.0)").build(),
            Judge0Language.builder().id(99).name("TypeScript (3.7.4)").build()
        ));
    }

    @Test
    void resolvesIdsFromJudge0NotHardcoded() {
        // note ids here are NOT Judge0's real ones; proves we read them dynamically
        assertEquals(11, service.resolveJudge0LanguageId(ProgrammingLanguage.C));
        assertEquals(21, service.resolveJudge0LanguageId(ProgrammingLanguage.CPP));
        assertEquals(31, service.resolveJudge0LanguageId(ProgrammingLanguage.JAVA));
        assertEquals(41, service.resolveJudge0LanguageId(ProgrammingLanguage.PYTHON)); // prefers Python 3
        assertEquals(51, service.resolveJudge0LanguageId(ProgrammingLanguage.JAVASCRIPT));
    }

    @Test
    void supportedLanguagesListsFiveCanonical() {
        var langs = service.getSupportedLanguages();
        assertEquals(5, langs.size());
        assertTrue(langs.stream().anyMatch(l -> l.canonicalKey().equals("C")));
        assertTrue(langs.stream().anyMatch(l -> l.canonicalKey().equals("CPP")));
        assertTrue(langs.stream().anyMatch(l -> l.canonicalKey().equals("JAVA")));
        assertTrue(langs.stream().anyMatch(l -> l.canonicalKey().equals("PYTHON")));
        assertTrue(langs.stream().anyMatch(l -> l.canonicalKey().equals("JAVASCRIPT")));
        // TypeScript is NOT a DuelCode-supported language
        assertFalse(langs.stream().anyMatch(l -> "TypeScript".equals(l.canonicalKey())));
    }

    @Test
    void validateSupportedLanguageIdRejectsUnknown() {
        assertThrows(InvalidRequestException.class, () -> service.validateSupportedLanguageId(99)); // TypeScript id
        assertThrows(InvalidRequestException.class, () -> service.validateSupportedLanguageId(99999));
        assertEquals(41, service.validateSupportedLanguageId(41));
    }

    @Test
    void canonicalNameMatching() {
        assertEquals(ProgrammingLanguage.CPP, service.canonicalFor("C++ (GCC 9.2.0)").orElseThrow());
        assertEquals(ProgrammingLanguage.C, service.canonicalFor("C (GCC 9.2.0)").orElseThrow());
        assertEquals(ProgrammingLanguage.JAVA, service.canonicalFor("Java (OpenJDK 13.0.1)").orElseThrow());
        assertEquals(ProgrammingLanguage.JAVASCRIPT, service.canonicalFor("JavaScript (Node.js 12.14.0)").orElseThrow());
        assertFalse(service.canonicalFor("JavaScript").orElseThrow() == ProgrammingLanguage.JAVA);
        assertTrue(ProgrammingLanguage.fromName("python3").isPresent());
        assertTrue(ProgrammingLanguage.fromName("c++").isPresent());
    }
}
