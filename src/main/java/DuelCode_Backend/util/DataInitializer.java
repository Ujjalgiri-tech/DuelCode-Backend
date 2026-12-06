package DuelCode_Backend.util;

import DuelCode_Backend.model.Role;
import DuelCode_Backend.repository.RoleRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

/**
 * Seeds default roles (ROLE_USER, ROLE_ADMIN) on startup. Roles are assigned
 * server-side only; never trusted from user-supplied input.
 */
@Component
public class DataInitializer implements CommandLineRunner {

    public static final String ROLE_USER = "ROLE_USER";
    public static final String ROLE_ADMIN = "ROLE_ADMIN";

    private final RoleRepository roleRepository;

    public DataInitializer(RoleRepository roleRepository) {
        this.roleRepository = roleRepository;
    }

    @Override
    public void run(String... args) {
        if (roleRepository.findByName(ROLE_USER).isEmpty()) {
            roleRepository.save(Role.builder().name(ROLE_USER).description("Standard platform user").build());
        }
        if (roleRepository.findByName(ROLE_ADMIN).isEmpty()) {
            roleRepository.save(Role.builder().name(ROLE_ADMIN).description("Administrator with full access").build());
        }
    }
}
