package DuelCode_Backend.service;

import DuelCode_Backend.model.Module;
import DuelCode_Backend.repository.ModuleRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ModuleService {

    private final ModuleRepository moduleRepository;

    public List<Module> listAll() {
        return moduleRepository.findAll();
    }

    public Module get(Long id) {
        return moduleRepository.findById(id)
            .orElseThrow(() -> new DuelCode_Backend.exception.ResourceNotFoundException("Module not found: " + id));
    }

    @Transactional
    public Module create(String name, String description) {
        if (name == null || name.isBlank()) {
            throw new DuelCode_Backend.exception.InvalidRequestException("Module name is required");
        }
        String trimmed = name.trim();
        if (moduleRepository.existsByName(trimmed)) {
            throw new DuelCode_Backend.exception.InvalidRequestException("Module already exists: " + trimmed);
        }
        return moduleRepository.save(Module.builder().name(trimmed).description(description).build());
    }

    @Transactional
    public Module update(Long id, String name, String description) {
        Module m = get(id);
        if (name != null && !name.isBlank()) {
            String trimmed = name.trim();
            if (!trimmed.equals(m.getName()) && moduleRepository.existsByName(trimmed)) {
                throw new DuelCode_Backend.exception.InvalidRequestException("Module already exists: " + trimmed);
            }
            m.setName(trimmed);
        }
        if (description != null) m.setDescription(description);
        return moduleRepository.save(m);
    }

    @Transactional
    public void delete(Long id) {
        moduleRepository.deleteById(id);
    }
}
