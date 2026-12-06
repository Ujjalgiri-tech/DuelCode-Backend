package DuelCode_Backend.service;

import DuelCode_Backend.dto.ProblemDTO;
import DuelCode_Backend.dto.ProblemRequest;
import DuelCode_Backend.exception.ResourceNotFoundException;
import DuelCode_Backend.Enum.Difficulty;
import DuelCode_Backend.model.Example;
import DuelCode_Backend.model.Problem;
import DuelCode_Backend.model.User;
import DuelCode_Backend.repository.ProblemRepository;
import DuelCode_Backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProblemService {

    private final ProblemRepository problemRepository;
    private final UserRepository userRepository;
    private final DuelCode_Backend.repository.ModuleRepository moduleRepository;

    public Page<ProblemDTO> getProblems(Pageable pageable, Difficulty difficulty, String title) {
        return getProblems(pageable, difficulty, title, null);
    }

    public Page<ProblemDTO> getProblems(Pageable pageable, Difficulty difficulty, String title, Long moduleId) {
        boolean hasTitle = title != null && !title.isBlank();
        Page<Problem> page;
        if (moduleId != null) {
            if (difficulty != null) {
                page = problemRepository.findByModuleIdAndDifficulty(moduleId, difficulty, pageable);
            } else {
                page = problemRepository.findByModuleId(moduleId, pageable);
            }
        } else if (difficulty != null && hasTitle) {
            page = problemRepository.findByDifficultyAndTitleContainingIgnoreCase(difficulty, title, pageable);
        } else if (difficulty != null) {
            page = problemRepository.findByDifficulty(difficulty, pageable);
        } else if (hasTitle) {
            page = problemRepository.findByTitleContainingIgnoreCase(title, pageable);
        } else {
            page = problemRepository.findAll(pageable);
        }
        return page.map(ProblemDTO::from);
    }

    /** Question-bank listing: only active problems, optional module filter. */
    public Page<ProblemDTO> getQuestions(Pageable pageable, Difficulty difficulty, String title, Long moduleId) {
        boolean hasTitle = title != null && !title.isBlank();
        org.springframework.data.jpa.domain.Specification<Problem> spec =
            (root, query, cb) -> {
                List<jakarta.persistence.criteria.Predicate> preds = new ArrayList<>();
                preds.add(cb.isTrue(root.get("active")));
                if (moduleId != null) preds.add(cb.equal(root.get("module").get("id"), moduleId));
                if (difficulty != null) preds.add(cb.equal(root.get("difficulty"), difficulty));
                if (hasTitle) preds.add(cb.like(cb.lower(root.get("title")), "%" + title.toLowerCase(java.util.Locale.ROOT) + "%"));
                return cb.and(preds.toArray(new jakarta.persistence.criteria.Predicate[0]));
            };
        return problemRepository.findAll(spec, pageable).map(ProblemDTO::from);
    }

    public ProblemDTO getProblem(Long id) {
        return ProblemDTO.from(findEntity(id));
    }

    public ProblemDTO getProblemBySlug(String slug) {
        Problem p = problemRepository.findBySlug(slug)
            .orElseThrow(() -> new ResourceNotFoundException("Problem not found with slug: " + slug));
        return ProblemDTO.from(p);
    }

    public Problem findEntity(Long id) {
        return problemRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Problem not found with id: " + id));
    }

    @Transactional
    public ProblemDTO createProblem(ProblemRequest request, String createdByEmail) {
        Problem problem = toEntity(request, createdByEmail);
        ensureUniqueSlug(problem, null);
        return ProblemDTO.from(problemRepository.save(problem));
    }

    @Transactional
    public ProblemDTO updateProblem(Long id, ProblemRequest request) {
        Problem problem = findEntity(id);
        problem.setTitle(request.getTitle());
        problem.setDescription(request.getDescription());
        problem.setDifficulty(request.getDifficulty());
        problem.setConstraints(request.getConstraints());
        problem.setInputFormat(request.getInputFormat());
        problem.setOutputFormat(request.getOutputFormat());
        problem.setExamples(request.getExamples());
        problem.setSupportedLanguages(join(request.getSupportedLanguages()));
        problem.setTimeLimit(request.getTimeLimit());
        problem.setMemoryLimit(request.getMemoryLimit());
        problem.setModule(resolveModule(request.getModuleId()));
        if (request.getSlug() != null && !request.getSlug().isBlank()) {
            problem.setSlug(request.getSlug());
        } else if (problem.getSlug() == null || problem.getSlug().isBlank()) {
            problem.setSlug(Problem.slugify(request.getTitle()));
        }
        if (request.getEditorial() != null) problem.setEditorial(request.getEditorial());
        if (request.getTags() != null) problem.setTags(new HashSet<>(request.getTags()));
        if (request.getActive() != null) problem.setActive(request.getActive());
        if (request.getStarterCode() != null) problem.setStarterCode(new java.util.HashMap<>(request.getStarterCode()));
        ensureUniqueSlug(problem, problem.getId());
        return ProblemDTO.from(problemRepository.save(problem));
    }

    @Transactional
    public void deleteProblem(Long id) {
        if (!problemRepository.existsById(id)) {
            throw new ResourceNotFoundException("Problem not found with id: " + id);
        }
        problemRepository.deleteById(id);
    }

    private Problem toEntity(ProblemRequest request, String createdByEmail) {
        User createdBy = null;
        if (createdByEmail != null) {
            createdBy = userRepository.findByEmail(createdByEmail).orElse(null);
        }
        String slug = (request.getSlug() != null && !request.getSlug().isBlank())
            ? request.getSlug() : Problem.slugify(request.getTitle());
        Problem p = Problem.builder()
            .title(request.getTitle())
            .slug(slug)
            .description(request.getDescription())
            .difficulty(request.getDifficulty())
            .constraints(request.getConstraints())
            .inputFormat(request.getInputFormat())
            .outputFormat(request.getOutputFormat())
            .examples(request.getExamples())
            .supportedLanguages(join(request.getSupportedLanguages()))
            .starterCode(request.getStarterCode() == null ? new java.util.HashMap<>() : new java.util.HashMap<>(request.getStarterCode()))
            .tags(request.getTags() == null ? new HashSet<>() : new HashSet<>(request.getTags()))
            .editorial(request.getEditorial())
            .active(request.getActive() == null || request.getActive())
            .timeLimit(request.getTimeLimit())
            .memoryLimit(request.getMemoryLimit())
            .createdBy(createdBy)
            .module(resolveModule(request.getModuleId()))
            .exampleList(new ArrayList<>())
            .build();
        // mirror legacy JSON examples field if structured list not provided
        return p;
    }

    private void ensureUniqueSlug(Problem problem, Long selfId) {
        String slug = problem.getSlug();
        problemRepository.findBySlug(slug).ifPresent(existing -> {
            if (selfId == null || !existing.getId().equals(selfId)) {
                throw new DuelCode_Backend.exception.InvalidRequestException("A problem with slug '" + slug + "' already exists");
            }
        });
    }

    private String join(List<String> languages) {
        if (languages == null || languages.isEmpty()) {
            return null;
        }
        return languages.stream().map(String::trim).filter(s -> !s.isEmpty()).collect(Collectors.joining(","));
    }

    private DuelCode_Backend.model.Module resolveModule(Long moduleId) {
        if (moduleId == null) return null;
        return moduleRepository.findById(moduleId).orElse(null);
    }
}
