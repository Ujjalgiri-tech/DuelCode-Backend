package DuelCode_Backend.controller;

import DuelCode_Backend.common.ApiResponse;
import DuelCode_Backend.service.ModuleService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

/**
 * Admin-only endpoints. Admin authorization enforced via Spring Security
 * (ROLE_ADMIN), NOT merely hidden navigation.
 */
@RequestMapping("/api/admin")
@RestController
@RequiredArgsConstructor
@PreAuthorize("hasRole('ADMIN')")
public class AdminController {

    private final DuelCode_Backend.repository.UserRepository userRepository;
    private final DuelCode_Backend.repository.ProblemRepository problemRepository;
    private final DuelCode_Backend.repository.SubmissionRepository submissionRepository;
    private final DuelCode_Backend.repository.ContestRepository contestRepository;
    private final ModuleService moduleService;
    private final DuelCode_Backend.service.QuestionBankImporter questionBankImporter;

    @GetMapping("/stats")
    public ApiResponse<java.util.Map<String, Object>> stats() {
        java.util.Map<String, Object> m = new java.util.HashMap<>();
        long totalUsers = userRepository.count();
        long activeUsers = userRepository.findAll().stream().filter(DuelCode_Backend.model.User::isActive).count();
        long adminUsers = userRepository.findAllWithRoles().stream()
            .filter(u -> u.getRoles().stream().anyMatch(r -> r.getName().equals("ROLE_ADMIN"))).count();
        long totalQuestions = problemRepository.count();
        long totalSubmissions = submissionRepository.count();
        long acceptedSubmissions = submissionRepository.countByVerdict(DuelCode_Backend.Enum.Verdict.ACCEPTED);
        long totalContests = contestRepository.count();

        java.time.LocalDateTime now = java.time.LocalDateTime.now();
        long activeContests = contestRepository.findAll().stream()
            .filter(c -> c.effectiveStatus(now) == DuelCode_Backend.Enum.ContestStatus.RUNNING).count();
        long upcomingContests = contestRepository.findAll().stream()
            .filter(c -> c.effectiveStatus(now) == DuelCode_Backend.Enum.ContestStatus.UPCOMING).count();
        long endedContests = contestRepository.findAll().stream()
            .filter(c -> c.effectiveStatus(now) == DuelCode_Backend.Enum.ContestStatus.ENDED).count();
        long cancelledContests = contestRepository.findAll().stream()
            .filter(c -> c.effectiveStatus(now) == DuelCode_Backend.Enum.ContestStatus.CANCELLED).count();

        m.put("totalUsers", totalUsers);
        m.put("activeUsers", activeUsers);
        m.put("adminUsers", adminUsers);
        m.put("totalQuestions", totalQuestions);
        m.put("totalSubmissions", totalSubmissions);
        m.put("acceptedSubmissions", acceptedSubmissions);
        m.put("totalContests", totalContests);
        m.put("activeContests", activeContests);
        m.put("upcomingContests", upcomingContests);
        m.put("endedContests", endedContests);
        m.put("cancelledContests", cancelledContests);
        return ApiResponse.success(m);
    }

    @GetMapping("/recent-activity")
    public ApiResponse<java.util.List<DuelCode_Backend.dto.SubmissionDTO>> recentActivity() {
        java.util.List<DuelCode_Backend.dto.SubmissionDTO> list = submissionRepository
            .findAll(org.springframework.data.domain.Sort.by(org.springframework.data.domain.Sort.Direction.DESC, "submittedAt"))
            .stream().limit(20).map(s -> DuelCode_Backend.dto.SubmissionDTO.from(s, false)).toList();
        return ApiResponse.success(list);
    }

    // --- Question-bank import ---\n    @PostMapping("/questions/import")\n    public ApiResponse<DuelCode_Backend.dto.QuestionImportReport> importQuestions(\n            @RequestBody java.util.List<DuelCode_Backend.dto.QuestionBankEntry> entries,\n            @RequestParam(defaultValue = "50") int batchSize) {\n        return ApiResponse.success(questionBankImporter.importQuestions(entries, batchSize));\n    }\n\n    // --- Module management ---
    @GetMapping("/modules")
    public ApiResponse<java.util.List<DuelCode_Backend.model.Module>> listModules() {
        return ApiResponse.success(moduleService.listAll());
    }

    @PostMapping("/modules")
    @ResponseStatus(HttpStatus.CREATED)
    public ApiResponse<DuelCode_Backend.model.Module> createModule(@RequestBody java.util.Map<String, String> body) {
        return ApiResponse.success(HttpStatus.CREATED.value(),
            moduleService.create(body.get("name"), body.get("description")), "Module created");
    }

    @PutMapping("/modules/{id}")
    public ApiResponse<DuelCode_Backend.model.Module> updateModule(@PathVariable Long id, @RequestBody java.util.Map<String, String> body) {
        return ApiResponse.success(moduleService.update(id, body.get("name"), body.get("description")));
    }

    @DeleteMapping("/modules/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteModule(@PathVariable Long id) {
        moduleService.delete(id);
    }
}



