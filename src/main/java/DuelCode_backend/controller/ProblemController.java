package DuelCode_backend.controller;

import DuelCode_backend.common.ApiResponse;
import DuelCode_backend.dto.PageResponse;
import DuelCode_backend.dto.ProblemDTO;
import DuelCode_backend.dto.ProblemRequest;
import DuelCode_backend.Enum.Difficulty;
import DuelCode_backend.service.ProblemService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;

@RequestMapping("/api/problems")
@RestController
@RequiredArgsConstructor
public class ProblemController {

    private final ProblemService problemService;

    @GetMapping
    public ApiResponse<PageResponse<ProblemDTO>> getProblems(
        @RequestParam(defaultValue = "0") int page,
        @RequestParam(defaultValue = "20") int size,
        @RequestParam(defaultValue = "createdAt,desc") String sort,
        @RequestParam(required = false) Difficulty difficulty,
        @RequestParam(required = false) String title,
        @RequestParam(required = false) Long moduleId) {
        Pageable pageable = PageRequest.of(page, size, parseSort(sort));
        return ApiResponse.success(PageResponse.from(problemService.getProblems(pageable, difficulty, title, moduleId)));
    }

    @GetMapping("/{id}")
    public ApiResponse<ProblemDTO> getById(@PathVariable Long id) {
        return ApiResponse.success(problemService.getProblem(id));
    }

    @PostMapping
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<ProblemDTO> create(@Valid @RequestBody ProblemRequest request, Authentication authentication) {
        return ApiResponse.success(HttpStatus.CREATED.value(),
            problemService.createProblem(request, authentication.getName()), "Problem created successfully");
    }

    @PutMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    public ApiResponse<ProblemDTO> update(@PathVariable Long id, @Valid @RequestBody ProblemRequest request) {
        return ApiResponse.success(problemService.updateProblem(id, request));
    }

    @DeleteMapping("/{id}")
    @PreAuthorize("hasRole('ADMIN')")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        problemService.deleteProblem(id);
    }

    /** Parses "field,asc|desc" (or just "field"). */
    private Sort parseSort(String sort) {
        if (sort == null || sort.isBlank()) {
            return Sort.by(Sort.Direction.DESC, "createdAt");
        }
        String[] parts = sort.split(",");
        String property = parts[0].trim();
        if (parts.length >= 2) {
            try {
                Sort.Direction dir = Sort.Direction.fromString(parts[1].trim());
                return Sort.by(dir, property);
            } catch (IllegalArgumentException ignored) {
                return Sort.by(property);
            }
        }
        return Sort.by(property);
    }
}
