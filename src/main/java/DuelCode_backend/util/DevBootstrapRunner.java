package DuelCode_backend.util;

import DuelCode_backend.service.AuthService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Component;

/**
 * Development-only bootstrap runner.
 *
 * <p>Runs only with the {@code dev} Spring profile. Creates the admin account
 * and optionally the Bipin normal user if they do not already exist. Never
 * overwrites existing accounts or passwords on restart.
 *
 * <p>Credentials are read from environment variables:
 *   ADMIN_EMAIL, ADMIN_BOOTSTRAP_PASSWORD, BIPIN_EMAIL, BIPIN_PASSWORD
 */
@Slf4j
@Component
@Profile("dev")
@RequiredArgsConstructor
public class DevBootstrapRunner implements CommandLineRunner {

    private final AuthService authService;

    @Override
    public void run(String... args) {
        log.info("=== DUELCODE DEV BOOTSTRAP (profile=dev) ===");
        authService.bootstrapAdminIfMissing();
        authService.bootstrapBipinIfMissing();
        log.info("=== DUELCODE DEV BOOTSTRAP COMPLETE ===");
    }
}
