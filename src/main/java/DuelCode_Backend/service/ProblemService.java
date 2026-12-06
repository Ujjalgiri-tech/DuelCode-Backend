package DuelCode_Backend.service;

import DuelCode_Backend.dto.ProblemDTO;
import DuelCode_Backend.dto.ProblemRequest;
import DuelCode_Backend.exception.ResourceNotFoundException;
import DuelCode_Backend.Enum.Difficulty;
import DuelCode_Backend.model.Problem;
import DuelCode_Backend.model.User;
import DuelCode_Backend.repository.ProblemRepository;
import DuelCode_Backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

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

    public ProblemDTO getProblem(Long id) {
        return ProblemDTO.from(findEntity(id));
    }

    public Problem findEntity(Long id) {
        return problemRepository.findById(id)
            .orElseThrow(() -> new ResourceNotFoundException("Problem not found with id: " + id));
    }

    @Transactional
    public ProblemDTO createProblem(ProblemRequest request, String createdByEmail) {
        Problem problem = toEntity(request, createdByEmail);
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
        return Problem.builder()
            .title(request.getTitle())
            .description(request.getDescription())
            .difficulty(request.getDifficulty())
            .constraints(request.getConstraints())
            .inputFormat(request.getInputFormat())
            .outputFormat(request.getOutputFormat())
            .examples(request.getExamples())
            .supportedLanguages(join(request.getSupportedLanguages()))
            .timeLimit(request.getTimeLimit())
            .memoryLimit(request.getMemoryLimit())
            .createdBy(createdBy)
            .module(resolveModule(request.getModuleId()))
            .build();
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
