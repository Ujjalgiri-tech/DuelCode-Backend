package DuelCode_backend.service;

import DuelCode_backend.exception.AdaptiveEngineException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.io.OutputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Thin bridge to DuelCode_AI&Data/adaptive_engine.py. Spring sends one user's
 * module-scoped performance payload over stdin as JSON and reads the Python
 * decision from stdout. The engine uses only the Python standard library.
 * No user credentials or hidden test data are sent.
 */
@Component
public class PythonAdaptiveLearningClient {

    private static final Logger log = LoggerFactory.getLogger(PythonAdaptiveLearningClient.class);
    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {};

    private final ObjectMapper objectMapper;
    private final String pythonExecutable;
    private final String script;
    private final long timeoutMs;
    private final int recentWindowSize;
    private final int slidingWindowMinAttempts;
    private final boolean enabled;

    public PythonAdaptiveLearningClient(
            ObjectMapper objectMapper,
            @Value("${adaptive.python.enabled:true}") boolean enabled,
            @Value("${adaptive.python.executable:python}") String pythonExecutable,
            @Value("${adaptive.python.script:}") String script,
            @Value("${adaptive.python.timeout-ms:5000}") long timeoutMs,
            @Value("${adaptive.python.recent-window-size:3}") int recentWindowSize,
            @Value("${adaptive.python.sliding-window-min-attempts:5}") int slidingWindowMinAttempts) {
        this.objectMapper = objectMapper;
        this.enabled = enabled;
        this.pythonExecutable = pythonExecutable == null || pythonExecutable.isBlank() ? "python" : pythonExecutable;
        this.script = script;
        this.timeoutMs = Math.max(500, timeoutMs);
        this.recentWindowSize = Math.max(1, recentWindowSize);
        this.slidingWindowMinAttempts = Math.max(1, slidingWindowMinAttempts);
    }

    public int getRecentWindowSize() {
        return recentWindowSize;
    }

    public int getSlidingWindowMinAttempts() {
        return slidingWindowMinAttempts;
    }

    public boolean isEnabled() {
        return enabled;
    }

    /** Runs one decision and returns the parsed JSON object from Python. */
    public Map<String, Object> decide(Map<String, Object> payload) {
        if (!enabled) {
            throw new AdaptiveEngineException("Python adaptive engine is disabled");
        }
        Path scriptPath = resolveScript();
        Process process = null;
        try {
            ProcessBuilder builder = new ProcessBuilder(List.of(pythonExecutable, scriptPath.toString()));
            builder.redirectErrorStream(false);
            process = builder.start();

            try (OutputStream os = process.getOutputStream()) {
                os.write(objectMapper.writeValueAsBytes(payload));
            }

            // Read both pipes before waiting to avoid any pipe-buffer deadlock.
            final Process started = process;
            final byte[][] streams = new byte[2][];
            Thread errReader = new Thread(() -> {
                try {
                    streams[1] = started.getErrorStream().readAllBytes();
                } catch (Exception ignored) {
                    streams[1] = new byte[0];
                }
            }, "adaptive-python-stderr");
            errReader.setDaemon(true);
            errReader.start();
            streams[0] = process.getInputStream().readAllBytes();
            boolean finished = process.waitFor(timeoutMs, TimeUnit.MILLISECONDS);
            if (!finished) {
                process.destroyForcibly();
                throw new AdaptiveEngineException("Python adaptive engine timed out");
            }
            errReader.join(500);
            byte[] errBytes = streams[1] == null ? new byte[0] : streams[1];
            String stderr = new String(errBytes, StandardCharsets.UTF_8).trim();

            if (process.exitValue() != 0) {
                log.warn("Python adaptive engine exited with status {} ({})", process.exitValue(),
                    stderr.isEmpty() ? "no stderr" : "see engine stderr");
                throw new AdaptiveEngineException("Python adaptive engine failed");
            }
            if (streams[0] == null || streams[0].length == 0) {
                throw new AdaptiveEngineException("Python adaptive engine returned no output");
            }
            Map<String, Object> result = objectMapper.readValue(streams[0], MAP_TYPE);
            if (result == null) {
                throw new AdaptiveEngineException("Python adaptive engine returned an empty decision");
            }
            return result;
        } catch (AdaptiveEngineException e) {
            throw e;
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new AdaptiveEngineException("Python adaptive engine was interrupted", e);
        } catch (Exception e) {
            if (process != null && process.isAlive()) process.destroyForcibly();
            log.warn("Python adaptive engine invocation failed: {}", e.getClass().getSimpleName());
            throw new AdaptiveEngineException("Python adaptive engine could not be started", e);
        }
    }

    private Path resolveScript() {
        Path configured = script == null || script.isBlank() ? null : Paths.get(script);
        if (configured != null && Files.isRegularFile(configured)) return configured.toAbsolutePath().normalize();

        Path cwd = Paths.get("").toAbsolutePath();
        List<Path> candidates = List.of(
            cwd.resolve("DuelCode_AI&Data").resolve("adaptive_engine.py"),
            cwd.resolve("..").resolve("DuelCode_AI&Data").resolve("adaptive_engine.py"),
            cwd.resolve("..").resolve("..").resolve("DuelCode_AI&Data").resolve("adaptive_engine.py")
        );
        for (Path p : candidates) {
            if (Files.isRegularFile(p)) return p.normalize();
        }
        throw new AdaptiveEngineException("Python adaptive engine script was not found");
    }
}
