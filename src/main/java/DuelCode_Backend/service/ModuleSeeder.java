package DuelCode_Backend.service;

import DuelCode_Backend.model.Module;
import DuelCode_Backend.repository.ModuleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Seeds the 15 core question-bank modules idempotently (by unique name).
 */
@Service
public class ModuleSeeder {

    public static final List<String> CORE_MODULES = List.of(
        "Arrays", "Strings", "Linked Lists", "Stack", "Queue", "Searching", "Sorting",
        "Recursion", "Binary Trees", "Graphs", "Dynamic Programming", "Greedy Algorithms",
        "Hashing", "Two Pointers", "Sliding Window"
    );

    private final ModuleRepository moduleRepository;

    public ModuleSeeder(ModuleRepository moduleRepository) {
        this.moduleRepository = moduleRepository;
    }

    @Transactional
    public void seedCoreModules() {
        for (String name : CORE_MODULES) {
            if (!moduleRepository.existsByName(name)) {
                moduleRepository.save(Module.builder().name(name).description("").build());
            }
        }
    }
}
