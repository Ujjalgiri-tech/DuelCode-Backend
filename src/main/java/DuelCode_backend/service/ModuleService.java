package DuelCode_backend.service;

import DuelCode_backend.Enum.Verdict;
import DuelCode_backend.dto.ModuleCardDTO;
import DuelCode_backend.dto.ModuleDetailDTO;
import DuelCode_backend.dto.ModuleQuestionDTO;
import DuelCode_backend.model.Module;
import DuelCode_backend.model.Problem;
import DuelCode_backend.model.Submission;
import DuelCode_backend.model.User;
import DuelCode_backend.repository.ModuleRepository;
import DuelCode_backend.repository.ProblemRepository;
import DuelCode_backend.repository.SubmissionRepository;
import DuelCode_backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ModuleService {

    private static final Set<Verdict> EVALUATED = EnumSet.of(
        Verdict.ACCEPTED, Verdict.WRONG_ANSWER, Verdict.COMPILATION_ERROR,
        Verdict.RUNTIME_ERROR, Verdict.TIME_LIMIT_EXCEEDED,
        Verdict.MEMORY_LIMIT_EXCEEDED, Verdict.PRESENTATION_ERROR);

    private final ModuleRepository moduleRepository;
    private final ProblemRepository problemRepository;
    private final SubmissionRepository submissionRepository;
    private final UserRepository userRepository;

    public List<Module> listAll() {
        return moduleRepository.findAll();
    }

    public Module get(Long id) {
        return moduleRepository.findById(id)
            .orElseThrow(() -> new DuelCode_backend.exception.ResourceNotFoundException("Module not found: " + id));
    }

    /**
     * Module cards for the Level page: one card per real database module with
     * active-question counts and the authenticated user's own solved progress.
     */
    public List<ModuleCardDTO> listCards(String email) {
        User user = userRepository.findByEmail(email)
            .orElseThrow(() -> new DuelCode_backend.exception.ResourceNotFoundException("User not found"));
        List<Submission> submissions = submissionRepository.findByUserId(user.getId());

        Set<Long> solvedIds = new HashSet<>();
        Map<Long, long[]> evaluatedByModule = new HashMap<>(); // [accepted, evaluated]
        for (Submission s : submissions) {
            if (s.getProblem() == null || s.getProblem().getModule() == null) continue;
            Long mid = s.getProblem().getModule().getId();
            if (s.getVerdict() == Verdict.ACCEPTED) solvedIds.add(s.getProblem().getId());
            if (s.getVerdict() != null && EVALUATED.contains(s.getVerdict())) {
                long[] acc = evaluatedByModule.computeIfAbsent(mid, k -> new long[2]);
                acc[1]++;
                if (s.getVerdict() == Verdict.ACCEPTED) acc[0]++;
            }
        }

        Map<Long, List<Problem>> activeByModule = new HashMap<>();
        for (Problem p : problemRepository.findByActiveTrue()) {
            if (p.getModule() == null) continue;
            activeByModule.computeIfAbsent(p.getModule().getId(), k -> new ArrayList<>()).add(p);
        }

        List<Module> modules = new ArrayList<>(moduleRepository.findAll());
        modules.sort(Comparator.comparingInt((Module m) -> ModuleMetadata.orderIndex(m.getName()))
            .thenComparing(Module::getId));

        List<ModuleCardDTO> cards = new ArrayList<>();
        for (Module m : modules) {
            List<Problem> problems = activeByModule.getOrDefault(m.getId(), List.of());
            long easy = problems.stream().filter(p -> p.getDifficulty() == DuelCode_backend.Enum.Difficulty.EASY).count();
            long medium = problems.stream().filter(p -> p.getDifficulty() == DuelCode_backend.Enum.Difficulty.MEDIUM).count();
            long hard = problems.stream().filter(p -> p.getDifficulty() == DuelCode_backend.Enum.Difficulty.HARD).count();
            long total = problems.size();
            long solved = problems.stream().filter(p -> solvedIds.contains(p.getId())).count();
            long attempted = problems.stream().filter(p -> {
                return submissions.stream().anyMatch(s -> s.getProblem() != null
                    && s.getProblem().getId().equals(p.getId()));
            }).count();
            int progress = total > 0 ? (int) Math.round(solved * 100.0 / total) : 0;
            long[] acc = evaluatedByModule.get(m.getId());
            Double accuracy = acc == null || acc[1] == 0 ? null : Math.round(acc[0] * 10000.0 / acc[1]) / 100.0;
            ModuleMetadata.Meta meta = ModuleMetadata.forModule(m.getName(), m.getDescription());
            cards.add(ModuleCardDTO.builder()
                .id(m.getId())
                .name(m.getName())
                .displayName(meta.displayName())
                .description(meta.description())
                .icon(meta.icon())
                .tone(meta.tone())
                .totalQuestions(total)
                .easyCount(easy)
                .mediumCount(medium)
                .hardCount(hard)
                .solvedCount(solved)
                .attemptedCount(attempted)
                .progressPercent(progress)
                .overallAccuracy(accuracy)
                .build());
        }
        return cards;
    }

    /**
     * Module detail: the module's own active questions grouped into Easy,
     * Medium and Hard, each marked with whether the current user solved it.
     */
    public ModuleDetailDTO getModuleDetail(String email, Long moduleId) {
        Module module = get(moduleId);
        User user = userRepository.findByEmail(email)
            .orElseThrow(() -> new DuelCode_backend.exception.ResourceNotFoundException("User not found"));
        ModuleCardDTO card = listCards(email).stream()
            .filter(c -> c.getId().equals(moduleId)).findFirst()
            .orElseThrow(() -> new DuelCode_backend.exception.ResourceNotFoundException("Module not found: " + moduleId));

        Set<Long> solvedIds = new HashSet<>();
        for (Submission s : submissionRepository.findByUserId(user.getId())) {
            if (s.getVerdict() == Verdict.ACCEPTED && s.getProblem() != null) {
                solvedIds.add(s.getProblem().getId());
            }
        }

        List<ModuleQuestionDTO> easy = new ArrayList<>();
        List<ModuleQuestionDTO> medium = new ArrayList<>();
        List<ModuleQuestionDTO> hard = new ArrayList<>();
        problemRepository.findByModuleId(moduleId).stream()
            .filter(p -> Boolean.TRUE.equals(p.getActive()))
            .sorted(Comparator.comparing(Problem::getId))
            .forEach(p -> {
                ModuleQuestionDTO row = ModuleQuestionDTO.builder()
                    .id(p.getId())
                    .title(p.getTitle())
                    .slug(p.getSlug())
                    .difficulty(p.getDifficulty() == null ? null : p.getDifficulty().name())
                    .timeLimit(p.getTimeLimit())
                    .solved(solvedIds.contains(p.getId()))
                    .tags(p.getTags() == null ? List.of() : p.getTags().stream().sorted().toList())
                    .build();
                if (p.getDifficulty() == DuelCode_backend.Enum.Difficulty.EASY) easy.add(row);
                else if (p.getDifficulty() == DuelCode_backend.Enum.Difficulty.MEDIUM) medium.add(row);
                else if (p.getDifficulty() == DuelCode_backend.Enum.Difficulty.HARD) hard.add(row);
            });

        return ModuleDetailDTO.builder()
            .module(card)
            .easyQuestions(easy)
            .mediumQuestions(medium)
            .hardQuestions(hard)
            .build();
    }

    @Transactional
    public Module create(String name, String description) {
        if (name == null || name.isBlank()) {
            throw new DuelCode_backend.exception.InvalidRequestException("Module name is required");
        }
        String trimmed = name.trim();
        if (moduleRepository.existsByName(trimmed)) {
            throw new DuelCode_backend.exception.InvalidRequestException("Module already exists: " + trimmed);
        }
        return moduleRepository.save(Module.builder().name(trimmed).description(description).build());
    }

    @Transactional
    public Module update(Long id, String name, String description) {
        Module m = get(id);
        if (name != null && !name.isBlank()) {
            String trimmed = name.trim();
            if (!trimmed.equals(m.getName()) && moduleRepository.existsByName(trimmed)) {
                throw new DuelCode_backend.exception.InvalidRequestException("Module already exists: " + trimmed);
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
