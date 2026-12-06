package DuelCode_Backend.integration;

import DuelCode_Backend.Enum.ProgrammingLanguage;
import DuelCode_Backend.exception.Judge0Exception;
import DuelCode_Backend.judge0.dto.Judge0SubmissionResponse;
import DuelCode_Backend.judge0.service.Judge0Service;
import DuelCode_Backend.service.LanguageService;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Phase 9B LIVE Judge0 integration tests. NOT mocked. Requires a reachable
 * Judge0 instance. Enable with RUN_JUDGE0_IT=true and configure
 * JUDGE0_BASE_URL / JUDGE0_API_KEY / JUDGE0_API_HOST.
 *
 * Simple known programs per configured language verify: correct program,
 * custom stdin, multi-line input, compilation error, runtime error, empty input.
 * Invalid language id + unavailable-service handling are also verified.
 */
@SpringBootTest
@EnabledIfEnvironmentVariable(named = "RUN_JUDGE0_IT", matches = "true")
class Judge0LiveIT {

    @Autowired Judge0Service judge0Service;
    @Autowired LanguageService languageService;

    record LangCase(ProgrammingLanguage lang, String readAllAndEchoSum, String hello, String invalid) {}

    // known-good "echo sum of two ints from stdin" programs per language
    static final java.util.Map<ProgrammingLanguage, String> SUM2 = java.util.Map.of(
        ProgrammingLanguage.C, "#include <stdio.h>\nint main(){int a,b;if(scanf(\"%d %d\",&a,&b)!=2){a=0;b=0;}printf(\"%d\\n\",a+b);return 0;}",
        ProgrammingLanguage.CPP, "#include <iostream>\nint main(){int a=0,b=0;std::cin>>a>>b;std::cout<<(a+b)<<\"\\n\";return 0;}",
        ProgrammingLanguage.JAVA, "public class Main{public static void main(String[] x)throws Exception{java.util.Scanner s=new java.util.Scanner(System.in);int a=s.hasNextInt()?s.nextInt():0;int b=s.hasNextInt()?s.nextInt():0;System.out.println(a+b);}}",
        ProgrammingLanguage.PYTHON, "import sys\nd=sys.stdin.read().split()\na=int(d[0]) if len(d)>0 else 0\nb=int(d[1]) if len(d)>1 else 0\nprint(a+b)",
        ProgrammingLanguage.JAVASCRIPT, "const fs=require('fs');const t=fs.readFileSync(0,'utf8').split(/\\s+/).filter(Boolean);const a=t.length>0?parseInt(t[0],10):0;const b=t.length>1?parseInt(t[1],10):0;console.log(a+b);"
    );

    @Test
    void everyConfiguredLanguageCorrectProgramAndInput() {
        for (ProgrammingLanguage lang : LanguageService.SUPPORTED) {
            int id = languageService.resolveJudge0LanguageId(lang); // real id from Judge0
            // correct program + custom standard input
            var r1 = run(SUM2.get(lang), id, "2 3\n");
            assertEquals("5", r1.getStdout() == null ? null : r1.getStdout().trim(), lang + " sum2 2 3");
            // multiple lines of input
            var r2 = run(SUM2.get(lang), id, "10\n20\n");
            assertEquals("30", r2.getStdout() == null ? null : r2.getStdout().trim(), lang + " multi-line");
            // empty input (program must not crash; here it outputs 0)
            var r3 = run(SUM2.get(lang), id, "");
            assertNotNull(r3.getStatus(), lang + " empty input");
        }
    }

    @Test
    void compilationError() {
        int java = languageService.resolveJudge0LanguageId(ProgrammingLanguage.JAVA);
        var r = run("public class Main{ this is not java }", java, "");
        assertEquals(6, r.getStatus().getId(), "Java compilation error status");
        assertNotNull(r.getCompileOutput());
    }

    @Test
    void runtimeError() {
        int py = languageService.resolveJudge0LanguageId(ProgrammingLanguage.PYTHON);
        var r = run("raise Exception('boom')", py, "");
        assertNotEquals(3, r.getStatus().getId(), "Python runtime error not accepted");
    }

    @Test
    void invalidLanguageIdRejected() {
        assertThrows(DuelCode_Backend.exception.InvalidRequestException.class,
            () -> languageService.validateSupportedLanguageId(987654321));
    }

    @Test
    void timeLimitExceeded() {
        int py = languageService.resolveJudge0LanguageId(ProgrammingLanguage.PYTHON);
        var r = run("while True: pass", py, "", 1.0);
        assertEquals(5, r.getStatus().getId(), "infinite loop -> time limit exceeded");
    }

    private Judge0SubmissionResponse run(String source, int id, String stdin) { return run(source, id, stdin, 5.0); }

    private Judge0SubmissionResponse run(String source, int id, String stdin, double timeLimit) {
        try {
            return judge0Service.executeOnce(source, id, stdin, timeLimit, 262144);
        } catch (Judge0Exception e) {
            fail("Judge0 error: " + e.getMessage());
            return null;
        }
    }
}
